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
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.HyperPushPreferences

class HyperPushService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            cancelHeartbeatAlarm(this)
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

        scheduleNextHeartbeatAlarm(this)
        return START_STICKY
    }

    override fun onDestroy() {
        cancelHeartbeatAlarm(this)
        super.onDestroy()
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
            cancelHeartbeatAlarm(context)
            runCatching {
                val intent = Intent(context, HyperPushService::class.java).apply {
                    action = ACTION_STOP
                }
                context.stopService(intent)
            }
        }

        fun scheduleNextHeartbeatAlarm(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val intervalMinutes = HyperPushPreferences(context).getHeartbeatIntervalMinutes()
            val triggerAt = SystemClock.elapsedRealtime() + intervalMinutes * 60_000L
            val pendingIntent = heartbeatPendingIntent(context)

            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
            } else {
                true
            }

            try {
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                }
            } catch (_: SecurityException) {
                runCatching {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                }
            } catch (_: Throwable) {
                // Ignore alarm scheduling failures on restricted ROMs
            }
        }

        fun cancelHeartbeatAlarm(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            runCatching {
                alarmManager.cancel(heartbeatPendingIntent(context))
            }
        }

        private fun heartbeatPendingIntent(context: Context): PendingIntent {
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
