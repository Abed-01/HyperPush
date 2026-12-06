package com.example.service

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.example.data.AppTargetKey
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences

/**
 * Optional, lightweight notification listener that counts real push notifications delivered
 * to user-protected apps while the device screen is OFF, and wakes the display for incoming
 * VoIP calls on HyperOS China ROM where fullScreenIntent is suppressed while locked.
 */
class PushNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg.isBlank() || pkg == packageName) return

        val powerManager = getSystemService(PowerManager::class.java)
        val isScreenInteractive = runCatching { powerManager?.isInteractive == true }.getOrDefault(true)
        if (isScreenInteractive) return

        val prefs = HyperPushPreferences(applicationContext)
        val protectedPkgs = prefs.getProtectedPackages()
        val isProtected = protectedPkgs.any { key ->
            AppTargetKey.parse(key).second == pkg
        }
        if (isProtected) {
            prefs.incrementScreenOffPushCountToday()
        }

        if (prefs.isCallWakeFixEnabled()) {
            val isCallWakeApp = prefs.getCallWakeApps().any { key ->
                AppTargetKey.parse(key).second == pkg
            }
            if (isCallWakeApp) {
                val notif = sbn.notification
                val isIncomingCall = notif != null && (
                    notif.category == android.app.Notification.CATEGORY_CALL ||
                        notif.fullScreenIntent != null
                    )
                if (isIncomingCall) {
                    @Suppress("DEPRECATION")
                    runCatching {
                        powerManager?.newWakeLock(
                            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                                PowerManager.ON_AFTER_RELEASE,
                            "HyperPush::IncomingCallWake"
                        )?.apply {
                            setReferenceCounted(false)
                            acquire(3_000L)
                        }
                    }
                    runCatching { notif.fullScreenIntent?.send() }
                    prefs.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "call-wake screen-on ($pkg)",
                            success = true,
                            detail = "Display woken & full-screen call popup launched"
                        )
                    )
                }
            }
        }
    }

    companion object {
        fun isNotificationAccessGranted(context: Context): Boolean {
            val enabledViaCompat = runCatching {
                NotificationManagerCompat.getEnabledListenerPackages(context)
                    .contains(context.packageName)
            }.getOrDefault(false)
            if (enabledViaCompat) return true

            return runCatching {
                val flat = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ) ?: return@runCatching false
                flat.contains(context.packageName)
            }.getOrDefault(false)
        }
    }
}
