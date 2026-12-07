package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import com.example.core.PushLatencyProber
import com.example.core.PushMode
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import com.example.widget.HyperPushWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

data class HeartbeatProbeResult(
    val reachable: Boolean,
    val latencyMs: Long,
    val timestampEpochMs: Long,
    val hostUsed: String,
    val pausedForLowBattery: Boolean = false
)

/**
 * Real AlarmManager receiver that executes a TCP socket probe to Google FCM mtalk endpoints
 * using a custom user-configured interval (`1..16` minutes) using `setExactAndAllowWhileIdle`
 * to prevent NAT router tables on China carriers from dropping idle TCP push sockets during
 * screen-off Doze.
 *
 * Uses a single `goAsync()` + 6s WakeLock and refreshes the 4x1 home-screen widget.
 */
class HeartbeatReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val prefs = HyperPushPreferences(appContext)
        val mode = prefs.getPushMode()
        val shouldContinue = prefs.isEngineActive() &&
            (mode == PushMode.NORMAL || prefs.isHeartbeatPing4m())

        if (!shouldContinue) {
            cancelNextHeartbeat(appContext)
            return
        }

        // Schedule next heartbeat cycle exclusively via HeartbeatReceiver
        scheduleNextHeartbeat(appContext)

        // Respect Night Doze sleep window if enabled
        if (prefs.isSleepScheduleEnabled()) {
            val inSleepWindow = isWithinSleepWindow(
                startHour = prefs.getSleepStartHour(),
                endHour = prefs.getSleepEndHour()
            )
            if (inSleepWindow) {
                if (!prefs.isSleepingNow()) {
                    prefs.setSleepingNow(true)
                }
                return
            } else if (prefs.isSleepingNow()) {
                prefs.setSleepingNow(false)
            }
        }

        // Respect Smart Battery Guard (< threshold and unplugged)
        if (prefs.isLowBatteryPauseEnabled() && isLowBatteryUnplugged(appContext, prefs.getLowBatteryThreshold())) {
            prefs.setLowBatteryPaused(true)
            return
        } else if (prefs.isLowBatteryPaused()) {
            prefs.setLowBatteryPaused(false)
        }

        if (!isDeviceOnline(appContext)) return

        val pendingResult = goAsync()
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "HyperPush:HeartbeatWakeLock"
        )?.apply {
            setReferenceCounted(false)
            runCatching { acquire(6_000L) }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runSmart5228Watchdog(appContext, handoverDetail = null)
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
                runCatching { pendingResult.finish() }
            }
        }
    }

    companion object {
        const val ACTION_HEARTBEAT_TICK = "com.hyperpush.app.action.HEARTBEAT_TICK"
        const val ACTION_HEARTBEAT_ALARM = "com.example.hyperpush.ACTION_HEARTBEAT_ALARM"
        private const val REQUEST_CODE_HEARTBEAT = 4204

        fun isDeviceOnline(context: Context): Boolean {
            val cm = context.getSystemService(android.net.ConnectivityManager::class.java) ?: return true
            val active = cm.activeNetwork ?: return false
            val caps = runCatching { cm.getNetworkCapabilities(active) }.getOrNull() ?: return false
            return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }

        fun isLowBatteryUnplugged(
            context: Context,
            thresholdPercent: Int = HyperPushPreferences.DEFAULT_LOW_BATTERY_THRESHOLD
        ): Boolean {
            val batteryStatus = context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            ) ?: return false

            val status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (isCharging) return false

            val level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level < 0 || scale <= 0) return false
            val pct = (level * 100) / scale
            return pct < thresholdPercent
        }

        fun isWithinSleepWindow(
            startHour: Int,
            endHour: Int,
            currentHour: Int = LocalTime.now().hour
        ): Boolean {
            if (startHour == endHour) return false
            return if (startHour < endHour) {
                currentHour in startHour until endHour
            } else {
                currentHour >= startHour || currentHour < endHour
            }
        }

        suspend fun runSmart5228Watchdog(
            context: Context,
            handoverDetail: String? = null
        ): HeartbeatProbeResult = withContext(Dispatchers.IO) {
            val prefs = HyperPushPreferences(context.applicationContext)
            val probe = PushLatencyProber.probeMtalk5228()
            val measuredLatency = probe.latencyMs ?: -1L

            nudgeGmsHeartbeatBroadcast(context)

            prefs.recordHeartbeatProbe(
                epochMs = probe.timestampMs,
                latencyMs = measuredLatency,
                reachable = probe.reachable,
                port = probe.port
            )

            if (handoverDetail != null) {
                val statusText = if (probe.reachable && probe.latencyMs != null) {
                    "$handoverDetail • Port ${probe.port} healed (${probe.latencyMs}ms)"
                } else {
                    "$handoverDetail • FCM reconnect nudge sent"
                }
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = probe.timestampMs,
                        command = "network-handover-heal ($handoverDetail)",
                        success = probe.reachable,
                        detail = statusText
                    )
                )
            }

            // [DEMO 7] Refresh 4x1 home-screen widget with latest probe latency
            HyperPushWidgetProvider.requestUpdate(context)

            HeartbeatProbeResult(
                reachable = probe.reachable,
                latencyMs = measuredLatency,
                timestampEpochMs = probe.timestampMs,
                hostUsed = "${PushLatencyProber.HOST_IPV4}:${probe.port}"
            )
        }

        suspend fun probeMtglSocketNow(
            context: Context,
            preferences: HyperPushPreferences = HyperPushPreferences(context)
        ): HeartbeatProbeResult = runSmart5228Watchdog(context, handoverDetail = null)

        fun nudgeGmsHeartbeatBroadcast(context: Context) {
            val actions = listOf(
                "com.google.android.intent.action.GTALK_HEARTBEAT",
                "com.google.android.intent.action.MCS_HEARTBEAT"
            )
            for (action in actions) {
                try {
                    val intent = Intent(action).apply {
                        setPackage("com.google.android.gms")
                    }
                    context.sendBroadcast(intent)
                } catch (_: Exception) {
                    // Best-effort unprivileged broadcast
                }
            }
        }

        fun scheduleNextHeartbeat(context: Context) {
            val appContext = context.applicationContext
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val prefs = HyperPushPreferences(appContext)
            val intervalMinutes = prefs.getHeartbeatIntervalMinutes()
            val intervalMs = intervalMinutes * 60_000L

            val pendingIntent = buildPendingIntent(appContext)
            val triggerAtElapsed = SystemClock.elapsedRealtime() + intervalMs

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAtElapsed,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAtElapsed,
                        pendingIntent
                    )
                }
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtElapsed,
                    pendingIntent
                )
            }
        }

        fun cancelNextHeartbeat(context: Context) {
            val appContext = context.applicationContext
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(buildPendingIntent(appContext))
        }

        private fun buildPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, HeartbeatReceiver::class.java).apply {
                action = ACTION_HEARTBEAT_ALARM
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getBroadcast(context, REQUEST_CODE_HEARTBEAT, intent, flags)
        }
    }
}
