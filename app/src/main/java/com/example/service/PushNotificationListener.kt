package com.example.service

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import com.example.core.PushMode
import com.example.core.ShizukuShellExecutor
import com.example.data.AppTargetKey
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import com.example.widget.HyperPushWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Passive notification listener that:
 * 1. Records screen-off push delivery events for protected apps when the display is off (`!pm.isInteractive`).
 * 2. Force-wakes the lock screen via 3s WakeLock + `fullScreenIntent.send()` for incoming VoIP/messaging
 *    calls AND clock/alarm alerts when `Call & Alarm Lock Wake` is enabled.
 * 3. Smart DND / Bedtime Auto-Sync via `onInterruptionFilterChanged`.
 * 4. Unlock-Burst Freeze Detector: detects >= 3 notifications from an unprotected non-system user app
 *    arriving within 3s of screen unlock and suggests 1-tap Prevent App Freeze protection.
 * Never reads or stores notification text, titles, or personal content.
 */
class PushNotificationListener : NotificationListenerService() {

    private val listenerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val unlockBurstTimestamps = ConcurrentHashMap<String, MutableList<Long>>()
    private var unlockReceiverRegistered = false

    private val userPresentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                HyperPushService.lastScreenUnlockElapsedMs = SystemClock.elapsedRealtime()
                unlockBurstTimestamps.clear()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (!unlockReceiverRegistered) {
            runCatching {
                ContextCompat.registerReceiver(
                    this,
                    userPresentReceiver,
                    IntentFilter(Intent.ACTION_USER_PRESENT),
                    ContextCompat.RECEIVER_EXPORTED
                )
                unlockReceiverRegistered = true
            }
        }
    }

    override fun onDestroy() {
        if (unlockReceiverRegistered) {
            runCatching { unregisterReceiver(userPresentReceiver) }
            unlockReceiverRegistered = false
        }
        listenerScope.cancel()
        super.onDestroy()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            onInterruptionFilterChanged(currentInterruptionFilter)
        }
    }

    // Batch 2 #2: Smart DND / Bedtime Auto-Sync
    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        val appContext = applicationContext
        val prefs = runCatching { HyperPushPreferences(appContext) }.getOrNull() ?: return

        when (interruptionFilter) {
            INTERRUPTION_FILTER_PRIORITY,
            INTERRUPTION_FILTER_NONE,
            INTERRUPTION_FILTER_ALARMS -> {
                if (!prefs.isDndPaused()) {
                    prefs.setDndPaused(true)
                    prefs.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "dnd-auto-sync --paused",
                            success = true,
                            detail = "DND / Bedtime active • Heartbeat paused"
                        )
                    )
                    HyperPushWidgetProvider.requestUpdate(appContext)
                }
            }

            INTERRUPTION_FILTER_ALL -> {
                if (prefs.isDndPaused()) {
                    prefs.setDndPaused(false)
                    prefs.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "dnd-auto-sync --resumed",
                            success = true,
                            detail = "DND ended • Heartbeat resumed"
                        )
                    )
                    HyperPushWidgetProvider.requestUpdate(appContext)

                    val canResume = prefs.isEngineActive() &&
                        !(prefs.isSleepScheduleEnabled() && prefs.isSleepingNow()) &&
                        !(prefs.isLowBatteryPauseEnabled() && prefs.isLowBatteryPaused()) &&
                        !prefs.isThermalPaused()
                    if (canResume) {
                        if (prefs.getPushMode() == PushMode.NORMAL || prefs.isHeartbeatPing4m()) {
                            HeartbeatReceiver.scheduleNextHeartbeat(appContext)
                        }
                        listenerScope.launch {
                            HeartbeatReceiver.runSmart5228Watchdog(
                                context = appContext,
                                handoverDetail = "DND-Resume"
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg == packageName) return

        val appContext = applicationContext
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isScreenInteractive = powerManager?.isInteractive ?: true

        if (!isScreenInteractive) {
            val prefs = HyperPushPreferences(appContext)
            val protectedSet = prefs.getProtectedApps()
            val matchesProtected = protectedSet.any { key ->
                val (_, targetPkg) = AppTargetKey.parse(key)
                targetPkg == pkg
            }
            if (matchesProtected) {
                prefs.incrementScreenOffPushCountToday()
            }

            // Call & Alarm Lock Wake: wake display for incoming VoIP calls AND clock alarms
            if (prefs.isCallWakeFixEnabled()) {
                val notif = sbn.notification
                val isAlarmPackage = pkg in ALARM_PACKAGES
                val isCallWakeTarget = isAlarmPackage ||
                    pkg in ShizukuShellExecutor.DEFAULT_CALL_WAKE_PACKAGES

                if (isCallWakeTarget && notif != null) {
                    val isIncomingCall = notif.category == Notification.CATEGORY_CALL ||
                        notif.fullScreenIntent != null
                    val isAlarmAlert = notif.category == Notification.CATEGORY_ALARM ||
                        (isAlarmPackage && notif.fullScreenIntent != null)

                    if (isIncomingCall || isAlarmAlert) {
                        @Suppress("DEPRECATION")
                        runCatching {
                            powerManager?.newWakeLock(
                                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                                    PowerManager.ON_AFTER_RELEASE,
                                "HyperPush:CallWakeLock"
                            )?.acquire(3_000L)
                        }

                        runCatching {
                            notif.fullScreenIntent?.send()
                        }
                    }
                }
            }
            return
        }

        // Batch 2 #6: Unlock-Burst Freeze Detector (3+ notifications within 3s of ACTION_USER_PRESENT)
        checkUnlockBurstFreeze(appContext, pkg)
    }

    private fun checkUnlockBurstFreeze(appContext: Context, pkg: String) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val unlockElapsed = HyperPushService.lastScreenUnlockElapsedMs
        if (unlockElapsed <= 0L) return
        val deltaMs = nowElapsed - unlockElapsed
        if (deltaMs < 0L || deltaMs > UNLOCK_BURST_WINDOW_MS) return

        val prefs = runCatching { HyperPushPreferences(appContext) }.getOrNull() ?: return
        if (!prefs.isEngineActive()) return

        val isProtected = prefs.getProtectedPackages().any { key ->
            AppTargetKey.parse(key).second == pkg
        }
        if (isProtected) return
        if (pkg in prefs.getUnlockBurstPromptedPackages()) return

        val pm = appContext.packageManager
        val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return
        val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        if (isSystemApp) return

        val timestamps = unlockBurstTimestamps.computeIfAbsent(pkg) { mutableListOf() }
        val reachedThreshold = synchronized(timestamps) {
            timestamps.removeAll { it < unlockElapsed || (nowElapsed - it) > UNLOCK_BURST_WINDOW_MS }
            timestamps.add(nowElapsed)
            timestamps.size >= UNLOCK_BURST_THRESHOLD
        }

        if (reachedThreshold) {
            unlockBurstTimestamps.remove(pkg)
            prefs.markUnlockBurstPrompted(pkg)
            val appName = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?: pkg
            HyperPushService.postUnlockBurstSuggestionNotification(
                context = appContext,
                pkg = pkg,
                appName = appName
            )
            prefs.appendCommandLog(
                EngineCommandLog(
                    timestampMs = System.currentTimeMillis(),
                    command = "unlock-burst-detector $pkg",
                    success = true,
                    detail = "Unlock-Burst detected for $appName (3+ notifications in 3s)"
                )
            )
        }
    }

    companion object {
        private const val UNLOCK_BURST_WINDOW_MS = 3_000L
        private const val UNLOCK_BURST_THRESHOLD = 3

        val ALARM_PACKAGES = setOf(
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.miui.deskclock"
        )

        fun isNotificationAccessGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val myComponent = ComponentName(context, PushNotificationListener::class.java)
            return flat.split(":").any { entry ->
                val cn = ComponentName.unflattenFromString(entry)
                cn != null && cn == myComponent
            }
        }
    }
}
