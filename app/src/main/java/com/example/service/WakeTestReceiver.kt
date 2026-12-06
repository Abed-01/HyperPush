package com.example.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences

/**
 * 10-second Lock-Screen Wake Self-Test receiver.
 * Fires an exact doze-exempt alarm, measures delivery drift in milliseconds,
 * posts a high-priority public lock-screen notification, and records a LIVE CONSOLE entry.
 */
class WakeTestReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val scheduledAtMs = intent?.getLongExtra(EXTRA_SCHEDULED_AT_MS, 0L) ?: 0L
        val nowMs = System.currentTimeMillis()
        val driftMs = if (scheduledAtMs > 0L) {
            (nowMs - scheduledAtMs).coerceAtLeast(0L)
        } else {
            0L
        }

        ensureWakeTestChannel(appContext)
        postWakeVerifiedNotification(appContext, driftMs)

        HyperPushPreferences(appContext).appendCommandLog(
            EngineCommandLog(
                timestampMs = nowMs,
                command = "wake-self-test delivered (${driftMs}ms)",
                success = true,
                detail = "High-priority lock-screen wake verified"
            )
        )
    }

    private fun postWakeVerifiedNotification(context: Context, driftMs: Long) {
        if (!HyperPushService.hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_APP,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_hyperpush)
            .setContentTitle(context.getString(R.string.notif_wake_test_title))
            .setContentText(context.getString(R.string.notif_wake_test_text_fmt, driftMs))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val ACTION_WAKE_SELF_TEST = "com.hyperpush.app.action.WAKE_SELF_TEST"
        const val EXTRA_SCHEDULED_AT_MS = "extra_scheduled_at_ms"
        const val CHANNEL_ID = "hyperpush_wake_test"
        const val NOTIFICATION_ID = 2099
        private const val REQUEST_CODE_ALARM = 2099
        private const val REQUEST_CODE_OPEN_APP = 2100
        const val TEST_DELAY_MS = 10_000L

        fun ensureWakeTestChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_wake_test_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_wake_test_desc)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }

        fun schedule10sTest(context: Context): Long {
            val appContext = context.applicationContext
            ensureWakeTestChannel(appContext)
            val triggerAtMs = System.currentTimeMillis() + TEST_DELAY_MS

            val intent = Intent(appContext, WakeTestReceiver::class.java).apply {
                action = ACTION_WAKE_SELF_TEST
                putExtra(EXTRA_SCHEDULED_AT_MS, triggerAtMs)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                REQUEST_CODE_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return triggerAtMs
            val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()

            if (canUseExact) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMs,
                        pendingIntent
                    )
                } catch (_: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMs,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            }
            return triggerAtMs
        }
    }
}
