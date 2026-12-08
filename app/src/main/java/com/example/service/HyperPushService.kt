package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.PushMode
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class HyperPushService : Service() {

    private enum class ActiveTransport {
        WIFI,
        CELLULAR
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var networkCallbackRegistered = false
    @Volatile
    private var lastTransport: ActiveTransport? = null
    @Volatile
    private var wasOffline: Boolean = false
    private var handoverHealJob: Job? = null

    private val handoverNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            handleNetworkTransportChange(networkCapabilities)
        }

        override fun onAvailable(network: Network) {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull() ?: return
            handleNetworkTransportChange(caps)
        }

        override fun onLost(network: Network) {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            val activeCaps = cm.activeNetwork?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
            if (activeCaps == null || !activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                wasOffline = true
                lastTransport = null
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            HeartbeatReceiver.cancelNextHeartbeat(this)
            cancelLegacyAlarm(this)
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannels(this)
        val notification = buildKeepAliveNotification(this)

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
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopForegroundCompat()
        stopSelf()
    }

    override fun onDestroy() {
        unregisterHandoverCallback()
        handoverHealJob?.cancel()
        serviceScope.cancel()
        HeartbeatReceiver.cancelNextHeartbeat(this)
        cancelLegacyAlarm(this)
        super.onDestroy()
    }

    private fun registerHandoverCallback() {
        if (networkCallbackRegistered) return
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        runCatching {
            val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            lastTransport = detectTransport(activeCaps)
            wasOffline = (lastTransport == null)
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

    private fun handleNetworkTransportChange(caps: NetworkCapabilities) {
        val current = detectTransport(caps) ?: return
        if (wasOffline) {
            wasOffline = false
            lastTransport = current
            val prefs = HyperPushPreferences(applicationContext)
            if (!prefs.isEngineActive()) return
            if (prefs.isSleepScheduleEnabled() && prefs.isSleepingNow()) return
            if (prefs.isLowBatteryPauseEnabled() && prefs.isLowBatteryPaused()) return
            if (prefs.getPushMode() == PushMode.NORMAL || prefs.isHeartbeatPing4m()) {
                HeartbeatReceiver.scheduleNextHeartbeat(applicationContext)
            }
            handoverHealJob?.cancel()
            handoverHealJob = serviceScope.launch {
                delay(HANDOVER_HEAL_DELAY_MS)
                HeartbeatReceiver.runSmart5228Watchdog(
                    context = applicationContext,
                    handoverDetail = "Online-Resume"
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
        val prefs = HyperPushPreferences(applicationContext)
        if (!prefs.isEngineActive()) return
        if (prefs.isSleepScheduleEnabled() && prefs.isSleepingNow()) return
        if (prefs.isLowBatteryPauseEnabled() && prefs.isLowBatteryPaused()) return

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
        const val NOTIFICATION_ID_KEEPALIVE = 2001
        const val NOTIFICATION_ID_BOOT_REMINDER = 2002

        const val HEARTBEAT_INTERVAL_MS = 4 * 60 * 1000L
        private const val HANDOVER_HEAL_DELAY_MS = 2_000L
        private const val REQUEST_CODE_ALARM = 3001
        private const val REQUEST_CODE_LAUNCH = 3002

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

            manager.createNotificationChannel(keepAliveChannel)
            manager.createNotificationChannel(bootReminderChannel)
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
