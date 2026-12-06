package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.PowerManager
import com.example.core.PushLatencyProber
import com.example.core.PushMode
import com.example.core.ShizukuShellExecutor
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

class HeartbeatReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val prefs = HyperPushPreferences(appContext)
        val mode = prefs.getPushMode()
        val shouldContinue = prefs.isEngineActive() &&
            (mode == PushMode.NORMAL || mode == PushMode.MAX_PK_OFF || prefs.isHeartbeatPing4m())

        if (!shouldContinue) {
            return
        }

        // Sleep Schedule guard: stay silent during overnight sleep window, with stale-flag recovery
        if (prefs.isSleepScheduleEnabled() && prefs.isSleepingNow()) {
            val inSleepWindow = isWithinSleepWindow(
                startHour = prefs.getSleepStartHour(),
                endHour = prefs.getSleepEndHour()
            )
            if (inSleepWindow) {
                SleepScheduleReceiver.scheduleNextAlarms(appContext)
                return
            } else {
                prefs.setSleepingNow(false)
            }
        }

        var needsDozeDisableOnResume = false

        // 1. Low-Battery Auto-Pause (<threshold not charging -> pause & re-enable Doze once; >=threshold+5 or charging -> resume)
        if (prefs.isLowBatteryPauseEnabled()) {
            val threshold = prefs.getLowBatteryThreshold()
            val resumeThreshold = (threshold + 5).coerceAtMost(95)
            val (capacity, isCharging) = readBatteryState(appContext)
            if (capacity in 0 until threshold && !isCharging) {
                if (!prefs.isLowBatteryPaused()) {
                    prefs.setLowBatteryPaused(true)
                    prefs.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "low_battery_pause ($capacity%)",
                            success = true,
                            detail = "Paused below $threshold% • Doze restored"
                        )
                    )
                    if (ShizukuShellExecutor.isShizukuReady()) {
                        val pendingResult = goAsync()
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            try {
                                ShizukuShellExecutor.enableDoze(prefs)
                            } finally {
                                pendingResult.finish()
                            }
                        }
                    }
                }
                HyperPushService.scheduleNextHeartbeatAlarm(appContext)
                return
            } else if (prefs.isLowBatteryPaused()) {
                if (isCharging || capacity >= resumeThreshold) {
                    prefs.setLowBatteryPaused(false)
                    prefs.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "low_battery_resume ($capacity%)",
                            success = true,
                            detail = if (isCharging) "Charging detected • resumed" else "Battery >=$resumeThreshold% • resumed"
                        )
                    )
                    if (prefs.isDisableDeepDoze() &&
                        mode.isShizukuBacked &&
                        ShizukuShellExecutor.isShizukuReady()
                    ) {
                        needsDozeDisableOnResume = true
                    }
                } else {
                    HyperPushService.scheduleNextHeartbeatAlarm(appContext)
                    return
                }
            }
        } else if (prefs.isLowBatteryPaused()) {
            prefs.setLowBatteryPaused(false)
        }

        // 2. Network & Screen-Aware Smart 5228 Watchdog (single goAsync() at most per onReceive())
        val powerManager = appContext.getSystemService(PowerManager::class.java)
        val isScreenOn = runCatching { powerManager?.isInteractive == true }.getOrDefault(false)
        val needsWatchdog = !isScreenOn && hasValidatedInternet(appContext)

        if (needsDozeDisableOnResume || needsWatchdog) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    if (needsDozeDisableOnResume) {
                        ShizukuShellExecutor.disableDoze(prefs)
                    }
                    if (needsWatchdog) {
                        runSmart5228Watchdog(appContext, handoverDetail = null)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }

        // 3. Adaptive Heartbeat Interval (4 / 8 / 12 / 16 min)
        HyperPushService.scheduleNextHeartbeatAlarm(appContext)
    }

    private fun readBatteryState(context: Context): Pair<Int, Boolean> {
        val batteryManager = context.getSystemService(BatteryManager::class.java)
        var capacity = runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        }.getOrDefault(-1)

        var isCharging = runCatching {
            batteryManager?.isCharging == true
        }.getOrDefault(false)

        if (capacity !in 0..100) {
            val sticky = runCatching {
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()
            if (sticky != null) {
                val level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    capacity = (level * 100) / scale
                }
                val status = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        return capacity to isCharging
    }

    private fun hasValidatedInternet(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val activeNetwork = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    companion object {
        const val ACTION_HEARTBEAT_TICK = "com.hyperpush.app.action.HEARTBEAT_TICK"
        private const val ACTION_GTALK_HEARTBEAT = "com.google.android.intent.action.GTALK_HEARTBEAT"
        private const val ACTION_MCS_HEARTBEAT = "com.google.android.intent.action.MCS_HEARTBEAT"
        private const val WAKE_LOCK_TAG = "HyperPush::HeartbeatWakeLock"
        private const val WAKE_LOCK_TIMEOUT_MS = 7_000L

        internal fun isWithinSleepWindow(
            startHour: Int,
            endHour: Int,
            currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        ): Boolean {
            return when {
                startHour == endHour -> false
                startHour < endHour -> currentHour in startHour until endHour
                else -> currentHour >= startHour || currentHour < endHour
            }
        }

        suspend fun probeFcmPort5228(): Boolean =
            PushLatencyProber.probeMtalk5228(timeoutMs = PushLatencyProber.DEFAULT_TIMEOUT_MS).reachable

        suspend fun runSmart5228Watchdog(
            context: Context,
            handoverDetail: String? = null
        ): Boolean = kotlinx.coroutines.withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val powerManager = appContext.getSystemService(PowerManager::class.java)
            val wakeLock = runCatching {
                powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)?.apply {
                    setReferenceCounted(false)
                    acquire(WAKE_LOCK_TIMEOUT_MS)
                }
            }.getOrNull()

            try {
                var probe = PushLatencyProber.probeMtalk5228(timeoutMs = PushLatencyProber.DEFAULT_TIMEOUT_MS)
                val isFcmHealthy = probe.reachable
                val broadcastOk = dispatchHeartbeatBroadcasts(appContext)

                if (!isFcmHealthy && ShizukuShellExecutor.isShizukuReady()) {
                    ShizukuShellExecutor.exec(
                        command = "am broadcast -a com.google.android.gcm.CONNECTED",
                        preferences = null,
                        recordLog = false
                    )
                    ShizukuShellExecutor.exec(
                        command = "am broadcast -a com.google.android.intent.action.MCS_HEARTBEAT",
                        preferences = null,
                        recordLog = false
                    )
                    ShizukuShellExecutor.exec(
                        command = "am broadcast -a com.google.android.intent.action.GTALK_HEARTBEAT",
                        preferences = null,
                        recordLog = false
                    )
                    // Re-probe latency right after heal attempt
                    probe = PushLatencyProber.probeMtalk5228(timeoutMs = PushLatencyProber.DEFAULT_TIMEOUT_MS)
                }

                val prefs = HyperPushPreferences(appContext)
                prefs.setLastFcmLatencyMs(probe.latencyMs)
                prefs.setLastFcmPort(probe.port)
                val (count, ts) = prefs.recordHeartbeatPing()
                prefs.recordTelemetryCycle(success = probe.reachable || broadcastOk, nowMs = ts)

                val latencySuffix = probe.latencyMs?.let { "${it} ms" } ?: "Offline"
                val portLabel = probe.port.toString()
                val logCommand = when {
                    !isFcmHealthy -> "FCM Socket Healed ($portLabel)"
                    !handoverDetail.isNullOrBlank() -> "$portLabel Healthy ($handoverDetail)"
                    else -> "$portLabel Healthy · $latencySuffix"
                }
                val logDetail = when {
                    !isFcmHealthy && !handoverDetail.isNullOrBlank() ->
                        "$handoverDetail • Reconnected ($latencySuffix · #$count)"
                    !isFcmHealthy ->
                        "GTALK + MCS + GCM heal ($latencySuffix · #$count)"
                    else ->
                        "Keep-alive ping #$count today ($latencySuffix)"
                }

                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = ts,
                        command = logCommand,
                        success = broadcastOk,
                        detail = logDetail
                    )
                )
                probe.reachable
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
            }
        }

        private fun dispatchHeartbeatBroadcasts(context: Context): Boolean {
            var ok = true
            try {
                context.sendBroadcast(Intent(ACTION_GTALK_HEARTBEAT))
            } catch (_: Throwable) {
                ok = false
            }
            try {
                context.sendBroadcast(Intent(ACTION_MCS_HEARTBEAT))
            } catch (_: Throwable) {
                ok = false
            }
            return ok
        }

        fun sendFcmHeartbeat(context: Context, logToActivity: Boolean = true): Pair<Int, Long> {
            val powerManager = context.getSystemService(PowerManager::class.java)
            val wakeLock = runCatching {
                powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)?.apply {
                    setReferenceCounted(false)
                    acquire(WAKE_LOCK_TIMEOUT_MS)
                }
            }.getOrNull()

            val broadcastSuccess = try {
                dispatchHeartbeatBroadcasts(context)
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
            }

            val prefs = HyperPushPreferences(context)
            val result = prefs.recordHeartbeatPing()
            prefs.recordTelemetryCycle(success = broadcastSuccess, nowMs = result.second)
            if (logToActivity) {
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = result.second,
                        command = "fcm_heartbeat_ping (GTALK + MCS)",
                        success = broadcastSuccess,
                        detail = "Ping #${result.first} today"
                    )
                )
            }
            return result
        }
    }
}
