package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.PushMode
import com.example.core.ShizukuHelper
import com.example.core.ShizukuShellExecutor
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import com.example.widget.HyperPushWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HyperPushService : Service() {

    private enum class ActiveTransport {
        WIFI,
        CELLULAR
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var networkCallbackRegistered = false
    private var systemReceiversRegistered = false
    private var binderListenerRegistered = false
    private var thermalListenerRegistered = false
    private var selfImmunizedThisSession = false
    private var thermalStatusListener: Any? = null

    @Volatile
    private var lastTransport: ActiveTransport? = null
    @Volatile
    private var wasOffline: Boolean = false
    @Volatile
    private var lastIsVpn: Boolean? = null
    @Volatile
    private var lastValidated: Boolean? = null
    @Volatile
    private var lastCellularLinkFingerprint: String? = null
    @Volatile
    private var pendingAirplaneExit: Boolean = false
    @Volatile
    private var airplaneExitArmedAtMs: Long = 0L
    @Volatile
    private var lastBinderRecoveryElapsedMs: Long = 0L

    private var handoverHealJob: Job? = null
    private var vpnResumeJob: Job? = null
    private var validatedResumeJob: Job? = null
    private var simSwitchJob: Job? = null

    private val handoverNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            handleNetworkCapabilitiesChanged(networkCapabilities)
        }

        override fun onAvailable(network: Network) {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull() ?: return
            handleNetworkCapabilitiesChanged(caps)
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            handleLinkPropertiesChanged(linkProperties)
        }

        override fun onLost(network: Network) {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            val activeCaps = cm.activeNetwork?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
            if (activeCaps == null || !activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                wasOffline = true
                lastTransport = null
                lastValidated = false
                lastCellularLinkFingerprint = null
            }
        }
    }

    private val systemEventsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                    val airplaneOn = intent.getBooleanExtra("state", false)
                    if (!airplaneOn) {
                        handleAirplaneModeExited()
                    } else {
                        pendingAirplaneExit = false
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    lastScreenUnlockElapsedMs = SystemClock.elapsedRealtime()
                    handleUserUnlockedHeal()
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    handlePowerOrBatterySaverStateChanged(powerConnectedEvent = false)
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    handlePowerOrBatterySaverStateChanged(powerConnectedEvent = true)
                }
                Intent.ACTION_BATTERY_LOW, Intent.ACTION_BATTERY_OKAY -> {
                    handlePowerOrBatterySaverStateChanged(powerConnectedEvent = false)
                }
            }
        }
    }

    private val packageEventsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val pkg = intent.data?.schemeSpecificPart?.trim().orEmpty()
            if (pkg.isEmpty() || pkg == applicationContext.packageName) return

            when (action) {
                Intent.ACTION_PACKAGE_REPLACED -> {
                    if (!PackageUpdateReceiver.markPackageHandledIfFresh(pkg)) return
                    serviceScope.launch {
                        val prefs = HyperPushPreferences(applicationContext)
                        if (!prefs.isEngineActive() || !ShizukuShellExecutor.isShizukuReady()) return@launch
                        ShizukuShellExecutor.reapplyProtectionForPackage(
                            context = applicationContext,
                            pkg = pkg,
                            preferences = prefs
                        )
                    }
                }
                Intent.ACTION_PACKAGE_ADDED -> {
                    val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
                    if (isReplacing) return
                    PackageUpdateReceiver.handleNewPackageAdded(applicationContext, pkg)
                }
            }
        }
    }

    private val shizukuBinderReceivedListener = Shizuku.OnBinderReceivedListener {
        handleZeroTouchShizukuRecovery()
    }

    private val shizukuBinderDeadListener = Shizuku.OnBinderDeadListener {
        handleShizukuBinderDropped()
    }

    override fun onCreate() {
        super.onCreate()
        registerSystemReceivers()
        registerShizukuAutoRecoveryListeners()
        registerThermalStatusListener()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            HeartbeatReceiver.cancelNextHeartbeat(this)
            cancelLegacyAlarm(this)
            cancelThermalAlertNotification(this)
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannels(this)
        val prefs = HyperPushPreferences(applicationContext)
        val notification = if (prefs.isThermalPaused()) {
            buildThermalPausedKeepAliveNotification(this)
        } else {
            buildKeepAliveNotification(this)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID_KEEPALIVE,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID_KEEPALIVE, notification)
            }
        } catch (_: Throwable) {
            stopSelf()
            return START_NOT_STICKY
        }

        registerHandoverCallback()
        verifySelfImmunizeOnce()
        syncCurrentThermalAndPowerState()
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopForegroundCompat()
        stopSelf()
    }

    override fun onDestroy() {
        unregisterHandoverCallback()
        unregisterSystemReceivers()
        unregisterShizukuAutoRecoveryListeners()
        unregisterThermalStatusListener()
        handoverHealJob?.cancel()
        vpnResumeJob?.cancel()
        validatedResumeJob?.cancel()
        simSwitchJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun verifySelfImmunizeOnce() {
        if (selfImmunizedThisSession) return
        serviceScope.launch {
            val prefs = HyperPushPreferences(applicationContext)
            if (ShizukuShellExecutor.isShizukuReady()) {
                selfImmunizedThisSession = true
                prefs.setShizukuWasReady(true)
                cancelShizukuDropNotification(applicationContext)
                ShizukuShellExecutor.selfImmunize(
                    preferences = prefs,
                    recordLog = false
                )
            }
        }
    }

    private fun syncCurrentThermalAndPowerState() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = getSystemService(PowerManager::class.java)
            if (pm != null) {
                handleThermalStatusChanged(pm.currentThermalStatus)
            }
        }
        handlePowerOrBatterySaverStateChanged(powerConnectedEvent = false)
    }

    private fun registerThermalStatusListener() {
        if (thermalListenerRegistered || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        registerThermalStatusListenerApi29()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun registerThermalStatusListenerApi29() {
        val pm = getSystemService(PowerManager::class.java) ?: return
        runCatching {
            val listener = PowerManager.OnThermalStatusChangedListener { status ->
                handleThermalStatusChanged(status)
            }
            pm.addThermalStatusListener(listener)
            thermalStatusListener = listener
            thermalListenerRegistered = true
        }
    }

    private fun unregisterThermalStatusListener() {
        if (!thermalListenerRegistered || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        unregisterThermalStatusListenerApi29()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun unregisterThermalStatusListenerApi29() {
        val pm = getSystemService(PowerManager::class.java)
        val listener = thermalStatusListener as? PowerManager.OnThermalStatusChangedListener
        if (pm != null && listener != null) {
            runCatching { pm.removeThermalStatusListener(listener) }
        }
        thermalStatusListener = null
        thermalListenerRegistered = false
    }

    // Batch 2 #1: Thermal Backoff + Mandatory User Notification
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun handleThermalStatusChanged(status: Int) {
        val prefs = HyperPushPreferences(applicationContext)
        if (!prefs.isEngineActive()) return

        if (status >= PowerManager.THERMAL_STATUS_SEVERE) {
            val newlyPaused = !prefs.isThermalPaused()
            prefs.setThermalPaused(true)
            updateOngoingNotification(buildThermalPausedKeepAliveNotification(this))
            if (newlyPaused) {
                postThermalAlertNotification(applicationContext)
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "thermal-backoff --paused",
                        success = true,
                        detail = "High device temperature • Heartbeat paused until cool"
                    )
                )
                HyperPushWidgetProvider.requestUpdate(applicationContext)
            }
        } else if (status < PowerManager.THERMAL_STATUS_MODERATE) {
            if (prefs.isThermalPaused()) {
                prefs.setThermalPaused(false)
                updateOngoingNotification(buildKeepAliveNotification(this))
                cancelThermalAlertNotification(applicationContext)
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "thermal-backoff --resumed",
                        success = true,
                        detail = "Device cooled down • Heartbeat resumed"
                    )
                )
                HyperPushWidgetProvider.requestUpdate(applicationContext)

                if (canRunWatchdogNow(prefs)) {
                    if (prefs.getPushMode() == PushMode.NORMAL || prefs.isHeartbeatPing4m()) {
                        HeartbeatReceiver.scheduleNextHeartbeat(applicationContext)
                    }
                    serviceScope.launch {
                        HeartbeatReceiver.runSmart5228Watchdog(
                            context = applicationContext,
                            handoverDetail = "Thermal-Resume"
                        )
                    }
                }
            }
        }
    }

    private fun updateOngoingNotification(notification: Notification) {
        if (!hasNotificationPermission(this)) return
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID_KEEPALIVE, notification)
        }
    }

    // Batch 2 #3: Low-Battery / Battery Saver Auto-Chill
    private fun handlePowerOrBatterySaverStateChanged(powerConnectedEvent: Boolean) {
        val prefs = HyperPushPreferences(applicationContext)
        if (!prefs.isEngineActive() || !prefs.isLowBatteryPauseEnabled()) return

        val powerSaveOn = HeartbeatReceiver.isPowerSaveModeActive(applicationContext)
        val lowBatteryUnplugged = !powerConnectedEvent &&
            HeartbeatReceiver.isLowBatteryUnplugged(applicationContext, prefs.getLowBatteryThreshold())
        val shouldPause = powerSaveOn || lowBatteryUnplugged

        if (shouldPause) {
            if (!prefs.isLowBatteryPaused()) {
                prefs.setLowBatteryPaused(true)
                val reason = if (powerSaveOn) {
                    "Battery Saver ON"
                } else {
                    "Battery < ${prefs.getLowBatteryThreshold()}% unplugged"
                }
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "power-chill --paused",
                        success = true,
                        detail = "$reason • Heartbeat paused"
                    )
                )
                HyperPushWidgetProvider.requestUpdate(applicationContext)
            }
        } else {
            if (prefs.isLowBatteryPaused()) {
                prefs.setLowBatteryPaused(false)
                val reason = if (powerConnectedEvent) "Charger connected" else "Battery Saver OFF"
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "power-chill --resumed",
                        success = true,
                        detail = "$reason • Heartbeat resumed"
                    )
                )
                HyperPushWidgetProvider.requestUpdate(applicationContext)

                if (canRunWatchdogNow(prefs)) {
                    if (prefs.getPushMode() == PushMode.NORMAL || prefs.isHeartbeatPing4m()) {
                        HeartbeatReceiver.scheduleNextHeartbeat(applicationContext)
                    }
                    serviceScope.launch {
                        HeartbeatReceiver.runSmart5228Watchdog(
                            context = applicationContext,
                            handoverDetail = "Power-Resume"
                        )
                    }
                }
            }
        }
    }

    private fun registerSystemReceivers() {
        if (systemReceiversRegistered) return
        runCatching {
            val systemFilter = IntentFilter().apply {
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_BATTERY_LOW)
                addAction(Intent.ACTION_BATTERY_OKAY)
            }
            ContextCompat.registerReceiver(
                this,
                systemEventsReceiver,
                systemFilter,
                ContextCompat.RECEIVER_EXPORTED
            )

            val packageFilter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                this,
                packageEventsReceiver,
                packageFilter,
                ContextCompat.RECEIVER_EXPORTED
            )
            systemReceiversRegistered = true
        }
    }

    private fun unregisterSystemReceivers() {
        if (!systemReceiversRegistered) return
        runCatching { unregisterReceiver(systemEventsReceiver) }
        runCatching { unregisterReceiver(packageEventsReceiver) }
        systemReceiversRegistered = false
    }

    private fun registerShizukuAutoRecoveryListeners() {
        if (binderListenerRegistered) return
        runCatching {
            Shizuku.addBinderReceivedListener(shizukuBinderReceivedListener)
            Shizuku.addBinderDeadListener(shizukuBinderDeadListener)
            binderListenerRegistered = true
        }
    }

    private fun unregisterShizukuAutoRecoveryListeners() {
        if (!binderListenerRegistered) return
        runCatching {
            Shizuku.removeBinderReceivedListener(shizukuBinderReceivedListener)
            Shizuku.removeBinderDeadListener(shizukuBinderDeadListener)
        }
        binderListenerRegistered = false
    }

    private fun registerHandoverCallback() {
        if (networkCallbackRegistered) return
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        runCatching {
            val activeNetwork = cm.activeNetwork
            val activeCaps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
            lastTransport = detectTransport(activeCaps)
            wasOffline = (lastTransport == null)
            lastIsVpn = activeCaps?.let { detectIsVpn(it) }
            lastValidated = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ?: false
            if (lastTransport == ActiveTransport.CELLULAR && activeNetwork != null) {
                val lp = runCatching { cm.getLinkProperties(activeNetwork) }.getOrNull()
                lastCellularLinkFingerprint = lp?.let { computeLinkFingerprint(it) }
            }
            cm.registerDefaultNetworkCallback(handoverNetworkCallback)
            networkCallbackRegistered = true
        }
    }

    private fun unregisterHandoverCallback() {
        if (!networkCallbackRegistered) return
        val cm = getSystemService(ConnectivityManager::class.java)
        runCatching { cm?.unregisterNetworkCallback(handoverNetworkCallback) }
        networkCallbackRegistered = false
    }

    private fun detectTransport(caps: NetworkCapabilities?): ActiveTransport? {
        if (caps == null) return null
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return null
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ActiveTransport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ActiveTransport.CELLULAR
            else -> null
        }
    }

    private fun detectIsVpn(caps: NetworkCapabilities): Boolean {
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ||
            !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
    }

    private fun computeLinkFingerprint(linkProperties: LinkProperties): String {
        val iface = linkProperties.interfaceName.orEmpty()
        val addrs = linkProperties.linkAddresses
            .mapNotNull { it.address?.hostAddress }
            .sorted()
            .joinToString(",")
        return "$iface|$addrs"
    }

    private fun canRunWatchdogNow(prefs: HyperPushPreferences): Boolean {
        if (!prefs.isEngineActive()) return false
        if (prefs.isSleepScheduleEnabled() && prefs.isSleepingNow()) return false
        if (prefs.isLowBatteryPauseEnabled() && prefs.isLowBatteryPaused()) return false
        if (prefs.isThermalPaused()) return false
        if (prefs.isDndPaused()) return false
        return true
    }

    private fun handleNetworkCapabilitiesChanged(caps: NetworkCapabilities) {
        val prefs = HyperPushPreferences(applicationContext)

        // VPN Toggle FCM Re-Anchor (3s debounce)
        val currentIsVpn = detectIsVpn(caps)
        val previousIsVpn = lastIsVpn
        lastIsVpn = currentIsVpn
        if (previousIsVpn != null && previousIsVpn != currentIsVpn) {
            if (canRunWatchdogNow(prefs)) {
                vpnResumeJob?.cancel()
                vpnResumeJob = serviceScope.launch {
                    delay(VPN_RESUME_DELAY_MS)
                    HeartbeatReceiver.runSmart5228Watchdog(
                        context = applicationContext,
                        handoverDetail = "VPN-Resume"
                    )
                }
            }
        }

        // Captive Portal / Weak Wi-Fi Validation Guard + Airplane-Exit Backoff-Breaker
        val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val previousValidated = lastValidated
        lastValidated = isValidated
        if (previousValidated == false && isValidated) {
            if (canRunWatchdogNow(prefs)) {
                val isAirplaneExit = pendingAirplaneExit &&
                    (SystemClock.elapsedRealtime() - airplaneExitArmedAtMs) <= AIRPLANE_EXIT_WINDOW_MS
                if (isAirplaneExit) {
                    pendingAirplaneExit = false
                }
                val detail = if (isAirplaneExit) "Airplane-Exit" else "Validated-Resume"
                validatedResumeJob?.cancel()
                validatedResumeJob = serviceScope.launch {
                    delay(HANDOVER_HEAL_DELAY_MS)
                    HeartbeatReceiver.runSmart5228Watchdog(
                        context = applicationContext,
                        handoverDetail = detail
                    )
                }
            }
        }

        // Transport Handover & Online-Resume watchdog
        val current = detectTransport(caps) ?: return
        if (current != ActiveTransport.CELLULAR) {
            lastCellularLinkFingerprint = null
        }

        if (wasOffline) {
            wasOffline = false
            lastTransport = current
            if (!canRunWatchdogNow(prefs)) return
            if (prefs.getPushMode() == PushMode.NORMAL || prefs.isHeartbeatPing4m()) {
                HeartbeatReceiver.scheduleNextHeartbeat(applicationContext)
            }
            val isAirplaneExit = pendingAirplaneExit &&
                (SystemClock.elapsedRealtime() - airplaneExitArmedAtMs) <= AIRPLANE_EXIT_WINDOW_MS
            val detail = if (isAirplaneExit && isValidated) {
                pendingAirplaneExit = false
                "Airplane-Exit"
            } else {
                "Online-Resume"
            }
            handoverHealJob?.cancel()
            handoverHealJob = serviceScope.launch {
                delay(HANDOVER_HEAL_DELAY_MS)
                HeartbeatReceiver.runSmart5228Watchdog(
                    context = applicationContext,
                    handoverDetail = detail
                )
            }
            return
        }

        val previous = lastTransport
        if (previous == null) {
            lastTransport = current
            return
        }
        if (previous == current) return

        // Transport switched (WIFI <-> CELLULAR)
        lastTransport = current
        if (!canRunWatchdogNow(prefs)) return

        val label = if (previous == ActiveTransport.WIFI) "Wi-Fi→Cell" else "Cell→Wi-Fi"
        handoverHealJob?.cancel()
        handoverHealJob = serviceScope.launch {
            delay(HANDOVER_HEAL_DELAY_MS)
            HeartbeatReceiver.runSmart5228Watchdog(
                context = applicationContext,
                handoverDetail = label
            )
        }
    }

    // Dual-SIM Data Switch & IP-Change Re-Anchor (2s debounce while CELLULAR stays active)
    private fun handleLinkPropertiesChanged(linkProperties: LinkProperties) {
        if (lastTransport != ActiveTransport.CELLULAR) return
        val newFingerprint = computeLinkFingerprint(linkProperties)
        if (newFingerprint == "|") return
        val previous = lastCellularLinkFingerprint
        lastCellularLinkFingerprint = newFingerprint
        if (previous == null || previous == newFingerprint) return

        val prefs = HyperPushPreferences(applicationContext)
        if (!canRunWatchdogNow(prefs)) return

        simSwitchJob?.cancel()
        simSwitchJob = serviceScope.launch {
            delay(HANDOVER_HEAL_DELAY_MS)
            HeartbeatReceiver.runSmart5228Watchdog(
                context = applicationContext,
                handoverDetail = "SIM-Switch"
            )
        }
    }

    // Airplane Mode Exit Backoff-Breaker
    private fun handleAirplaneModeExited() {
        val prefs = HyperPushPreferences(applicationContext)
        if (!canRunWatchdogNow(prefs)) return

        val cm = getSystemService(ConnectivityManager::class.java)
        val activeCaps = cm?.activeNetwork?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
        val alreadyValidated = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

        if (alreadyValidated) {
            pendingAirplaneExit = false
            validatedResumeJob?.cancel()
            validatedResumeJob = serviceScope.launch {
                delay(HANDOVER_HEAL_DELAY_MS)
                HeartbeatReceiver.runSmart5228Watchdog(
                    context = applicationContext,
                    handoverDetail = "Airplane-Exit"
                )
            }
        } else {
            pendingAirplaneExit = true
            airplaneExitArmedAtMs = SystemClock.elapsedRealtime()
        }
    }

    // Overnight HyperOS Cleanup Auto-Healer + Screen-on GMS Ghost Kill Watchdog
    private fun handleUserUnlockedHeal() {
        serviceScope.launch {
            val prefs = HyperPushPreferences(applicationContext)
            if (!prefs.isEngineActive() || !ShizukuShellExecutor.isShizukuReady()) return@launch

            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            if (prefs.getLastDailyHealDate() != todayKey) {
                prefs.setLastDailyHealDate(todayKey)
                ShizukuShellExecutor.selfImmunize(prefs, recordLog = false)
                val healed = ShizukuShellExecutor.healDriftedProtectedApps(
                    context = applicationContext,
                    protectedKeys = prefs.getProtectedPackages(),
                    preferences = prefs
                )
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "overnight-auto-heal",
                        success = true,
                        detail = "Overnight Auto-Heal • Self-Immunize verified, $healed drifted app(s) restored"
                    )
                )
            }

            ShizukuShellExecutor.checkGmsGhostKillAndWake(applicationContext, prefs)
        }
    }

    // Batch 2 #4: Shizuku Drop Alert via OnBinderDeadListener (1-time per drop)
    private fun handleShizukuBinderDropped() {
        serviceScope.launch {
            val prefs = HyperPushPreferences(applicationContext)
            if (!prefs.isEngineActive() || prefs.getPushMode() != PushMode.SHIZUKU) return@launch
            prefs.setShizukuWasReady(false)
            if (!prefs.isShizukuDropNotified()) {
                prefs.setShizukuDropNotified(true)
                postShizukuDropNotification(applicationContext)
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "shizuku-drop-alert",
                        success = false,
                        detail = "Shizuku stopped • Tap notification to restart"
                    )
                )
            }
        }
    }

    // Zero-Touch Shizuku Auto-Recovery via OnBinderReceivedListener
    private fun handleZeroTouchShizukuRecovery() {
        val nowElapsed = SystemClock.elapsedRealtime()
        if ((nowElapsed - lastBinderRecoveryElapsedMs) < BINDER_RECOVERY_DEDUPE_MS) return
        lastBinderRecoveryElapsedMs = nowElapsed

        serviceScope.launch {
            if (!ShizukuShellExecutor.isShizukuReady()) return@launch
            cancelBootReminderNotification(applicationContext)
            cancelShizukuDropNotification(applicationContext)
            val prefs = HyperPushPreferences(applicationContext)
            prefs.setShizukuWasReady(true)
            if (!prefs.isEngineActive()) return@launch

            ShizukuShellExecutor.selfImmunize(prefs, recordLog = false)
            val healed = ShizukuShellExecutor.healDriftedProtectedApps(
                context = applicationContext,
                protectedKeys = prefs.getProtectedPackages(),
                preferences = prefs
            )
            prefs.appendCommandLog(
                EngineCommandLog(
                    timestampMs = System.currentTimeMillis(),
                    command = "shizuku-auto-recovery",
                    success = true,
                    detail = "Shizuku Auto-Recovery • Self-Immunize + $healed drifted app(s) healed"
                )
            )
            if (canRunWatchdogNow(prefs)) {
                HeartbeatReceiver.runSmart5228Watchdog(
                    context = applicationContext,
                    handoverDetail = "Shizuku-Recovery"
                )
            }
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    companion object {
        const val ACTION_START = "com.hyperpush.app.action.START_SERVICE"
        const val ACTION_STOP = "com.hyperpush.app.action.STOP_SERVICE"

        const val CHANNEL_KEEPALIVE_ID = "hyperpush_keepalive"
        const val CHANNEL_BOOT_REMINDER_ID = "hyperpush_boot_reminder"
        const val CHANNEL_STATUS_ALERTS_ID = "hyperpush_status_alerts"

        const val NOTIFICATION_ID_KEEPALIVE = 2001
        const val NOTIFICATION_ID_BOOT_REMINDER = 2002
        const val NOTIFICATION_ID_THERMAL_ALERT = 2003
        const val NOTIFICATION_ID_SHIZUKU_DROP = 2004
        const val NOTIFICATION_ID_NEW_APP_GUARD = 2100
        const val NOTIFICATION_ID_UNLOCK_BURST = 2200

        const val HEARTBEAT_INTERVAL_MS = 4 * 60 * 1000L
        private const val HANDOVER_HEAL_DELAY_MS = 2_000L
        private const val VPN_RESUME_DELAY_MS = 3_000L
        private const val AIRPLANE_EXIT_WINDOW_MS = 90_000L
        private const val BINDER_RECOVERY_DEDUPE_MS = 10_000L
        private const val REQUEST_CODE_ALARM = 3001
        private const val REQUEST_CODE_LAUNCH = 3002
        private const val REQUEST_CODE_SHIZUKU_DROP = 3004

        @Volatile
        var lastScreenUnlockElapsedMs: Long = 0L

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun ensureNotificationChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val keepAliveChannel = NotificationChannel(
                CHANNEL_KEEPALIVE_ID,
                context.getString(R.string.notif_channel_keepalive_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_keepalive_desc)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }

            val bootReminderChannel = NotificationChannel(
                CHANNEL_BOOT_REMINDER_ID,
                context.getString(R.string.notif_channel_boot_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_boot_desc)
                enableVibration(true)
            }

            val statusAlertsChannel = NotificationChannel(
                CHANNEL_STATUS_ALERTS_ID,
                context.getString(R.string.notif_channel_status_alerts_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_status_alerts_desc)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }

            manager.createNotificationChannel(keepAliveChannel)
            manager.createNotificationChannel(bootReminderChannel)
            manager.createNotificationChannel(statusAlertsChannel)
        }

        fun buildKeepAliveNotification(context: Context): Notification {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_LAUNCH,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return NotificationCompat.Builder(context, CHANNEL_KEEPALIVE_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
                .setContentTitle(context.getString(R.string.notif_keepalive_title))
                .setContentText(context.getString(R.string.notif_keepalive_text))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(contentIntent)
                .build()
        }

        fun buildThermalPausedKeepAliveNotification(context: Context): Notification {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_LAUNCH,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return NotificationCompat.Builder(context, CHANNEL_KEEPALIVE_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
                .setContentTitle(context.getString(R.string.notif_thermal_paused_title))
                .setContentText(context.getString(R.string.notif_thermal_paused_text))
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(context.getString(R.string.notif_thermal_paused_text))
                )
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(contentIntent)
                .build()
        }

        fun postThermalAlertNotification(context: Context) {
            if (!hasNotificationPermission(context)) return
            ensureNotificationChannels(context)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_LAUNCH + 2,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_STATUS_ALERTS_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
                .setContentTitle(context.getString(R.string.notif_thermal_paused_title))
                .setContentText(context.getString(R.string.notif_thermal_paused_text))
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(context.getString(R.string.notif_thermal_paused_text))
                )
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context)
                    .notify(NOTIFICATION_ID_THERMAL_ALERT, notification)
            }
        }

        fun cancelThermalAlertNotification(context: Context) {
            runCatching {
                NotificationManagerCompat.from(context)
                    .cancel(NOTIFICATION_ID_THERMAL_ALERT)
            }
        }

        fun postBootReminderNotification(context: Context) {
            if (!hasNotificationPermission(context)) return
            ensureNotificationChannels(context)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_LAUNCH + 1,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_BOOT_REMINDER_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(context.getString(R.string.notif_boot_title))
                .setContentText(context.getString(R.string.notif_boot_text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context)
                    .notify(NOTIFICATION_ID_BOOT_REMINDER, notification)
            }
        }

        fun cancelBootReminderNotification(context: Context) {
            runCatching {
                NotificationManagerCompat.from(context)
                    .cancel(NOTIFICATION_ID_BOOT_REMINDER)
            }
        }

        fun postShizukuDropNotification(context: Context) {
            if (!hasNotificationPermission(context)) return
            ensureNotificationChannels(context)

            val openShizukuIntent = ShizukuHelper.buildOpenShizukuIntent(context)
            val contentIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_SHIZUKU_DROP,
                openShizukuIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_BOOT_REMINDER_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(context.getString(R.string.notif_shizuku_drop_title))
                .setContentText(context.getString(R.string.notif_shizuku_drop_text))
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(context.getString(R.string.notif_shizuku_drop_text))
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context)
                    .notify(NOTIFICATION_ID_SHIZUKU_DROP, notification)
            }
        }

        fun cancelShizukuDropNotification(context: Context) {
            runCatching {
                NotificationManagerCompat.from(context)
                    .cancel(NOTIFICATION_ID_SHIZUKU_DROP)
            }
            runCatching {
                HyperPushPreferences(context.applicationContext).setShizukuDropNotified(false)
            }
        }

        fun checkShizukuDropTransition(context: Context) {
            val appContext = context.applicationContext
            val prefs = HyperPushPreferences(appContext)
            if (!prefs.isEngineActive() || prefs.getPushMode() != PushMode.SHIZUKU) return

            val readyNow = ShizukuShellExecutor.isShizukuReady()
            if (readyNow) {
                prefs.setShizukuWasReady(true)
                if (prefs.isShizukuDropNotified()) {
                    cancelShizukuDropNotification(appContext)
                }
            } else {
                if (prefs.wasShizukuReady() && !prefs.isShizukuDropNotified()) {
                    prefs.setShizukuWasReady(false)
                    prefs.setShizukuDropNotified(true)
                    postShizukuDropNotification(appContext)
                    prefs.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "shizuku-drop-alert",
                            success = false,
                            detail = "Shizuku stopped • Tap notification to restart"
                        )
                    )
                }
            }
        }

        fun postNewAppAutoGuardNotification(
            context: Context,
            pkg: String,
            appName: String
        ) {
            if (!hasNotificationPermission(context)) return
            ensureNotificationChannels(context)

            val notifId = NOTIFICATION_ID_NEW_APP_GUARD + (pkg.hashCode() and 0x7FFF)
            val protectIntent = Intent(context, AppGuardActionReceiver::class.java).apply {
                action = AppGuardActionReceiver.ACTION_PROTECT_APP
                putExtra(AppGuardActionReceiver.EXTRA_PACKAGE_NAME, pkg)
                putExtra(AppGuardActionReceiver.EXTRA_APP_NAME, appName)
                putExtra(AppGuardActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                putExtra(AppGuardActionReceiver.EXTRA_SOURCE, "new-app-guard")
            }
            val protectPendingIntent = PendingIntent.getBroadcast(
                context,
                notifId,
                protectIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_STATUS_ALERTS_ID)
                .setSmallIcon(R.drawable.ic_tile_hyperpush)
                .setContentTitle(context.getString(R.string.notif_new_app_guard_title_fmt, appName))
                .setContentText(context.getString(R.string.notif_new_app_guard_text))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setAutoCancel(true)
                .addAction(
                    0,
                    context.getString(R.string.notif_action_protect),
                    protectPendingIntent
                )
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            }
        }

        fun postUnlockBurstSuggestionNotification(
            context: Context,
            pkg: String,
            appName: String
        ) {
            if (!hasNotificationPermission(context)) return
            ensureNotificationChannels(context)

            val notifId = NOTIFICATION_ID_UNLOCK_BURST + (pkg.hashCode() and 0x7FFF)
            val protectIntent = Intent(context, AppGuardActionReceiver::class.java).apply {
                action = AppGuardActionReceiver.ACTION_PROTECT_APP
                putExtra(AppGuardActionReceiver.EXTRA_PACKAGE_NAME, pkg)
                putExtra(AppGuardActionReceiver.EXTRA_APP_NAME, appName)
                putExtra(AppGuardActionReceiver.EXTRA_NOTIFICATION_ID, notifId)
                putExtra(AppGuardActionReceiver.EXTRA_SOURCE, "unlock-burst")
            }
            val protectPendingIntent = PendingIntent.getBroadcast(
                context,
                notifId,
                protectIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val body = context.getString(R.string.notif_unlock_burst_text_fmt, appName)
            val notification = NotificationCompat.Builder(context, CHANNEL_STATUS_ALERTS_ID)
                .setSmallIcon(R.drawable.ic_tile_hyperpush)
                .setContentTitle(context.getString(R.string.notif_unlock_burst_title_fmt, appName))
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setAutoCancel(true)
                .addAction(
                    0,
                    context.getString(R.string.notif_action_protect),
                    protectPendingIntent
                )
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            }
        }

        fun start(context: Context): Boolean {
            val intent = Intent(context, HyperPushService::class.java).apply {
                action = ACTION_START
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun stop(context: Context) {
            HeartbeatReceiver.cancelNextHeartbeat(context)
            cancelLegacyAlarm(context)
            cancelThermalAlertNotification(context)
            runCatching {
                val intent = Intent(context, HyperPushService::class.java).apply {
                    action = ACTION_STOP
                }
                context.stopService(intent)
            }
        }

        private fun cancelLegacyAlarm(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            runCatching {
                alarmManager.cancel(legacyHeartbeatPendingIntent(context))
            }
        }

        private fun legacyHeartbeatPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, HeartbeatReceiver::class.java).apply {
                action = HeartbeatReceiver.ACTION_HEARTBEAT_TICK
            }
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
