package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.AppTargetKey
import com.example.data.HyperPushPreferences

/**
 * Passive notification listener that:
 * 1. Records screen-off push delivery events for protected apps when the display is off (`!pm.isInteractive`).
 * 2. [DEMO 4] Force-wakes the lock screen via 3s WakeLock + `fullScreenIntent.send()` for incoming VoIP/messaging
 *    calls AND clock/alarm alerts (`Notification.CATEGORY_ALARM` or `com.google.android.deskclock`,
 *    `com.android.deskclock`, `com.miui.deskclock`) when `Call & Alarm Lock Wake` is enabled.
 * Never reads or stores notification text, titles, or personal content.
 */
class PushNotificationListener : NotificationListenerService() {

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

            // [DEMO 4] Call & Alarm Lock Wake: wake display for incoming VoIP calls AND clock alarms
            if (prefs.isCallWakeFixEnabled()) {
                val notif = sbn.notification
                val isAlarmPackage = pkg in ALARM_PACKAGES
                val isCallWakeTarget = isAlarmPackage || prefs.getCallWakeApps().any { key ->
                    AppTargetKey.parse(key).second == pkg
                }

                if (isCallWakeTarget && notif != null) {
                    val isIncomingCall = notif.category == Notification.CATEGORY_CALL ||
                        notif.fullScreenIntent != null
                    val isAlarmAlert = notif.category == Notification.CATEGORY_ALARM ||
                        (isAlarmPackage && (notif.fullScreenIntent != null || notif.priority >= Notification.PRIORITY_HIGH))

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
        }
    }

    companion object {
        // [DEMO 4] Supported Google, AOSP, and Xiaomi clock/alarm packages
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
