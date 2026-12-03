package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.PowerManager
import com.example.core.PushMode
import com.example.core.ShizukuShellExecutor
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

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

        // Sleep Schedule guard: stay silent during overnight sleep window
        if (prefs.isSleepScheduleEnabled() && prefs.isSleepingNow()) {
            return
        }

        // 1. Low-Battery Auto-Pause (<15% not charging -> pause & re-enable Doze once; >=20% or charging -> resume)
        if (prefs.isLowBatteryPauseEnabled()) {
            val (capacity, isCharging) = readBatteryState(appContext)
            if (capacity in 0..14 && !isCharging) {
                if (!prefs.isLowBatteryPaused()) {
                    prefs.setLowBatteryPaused(true)
                    prefs.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "low_battery_pause ($capacity%)",
                            success = true,
                            detail = "Paused below 15% • Doze restored"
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
                if (isCharging || capacity >= 20) {
                    prefs.setLowBatteryPaused(false)
                    prefs.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "low_battery_resume ($capacity%)",
                            success = true,
                            detail = if (isCharging) "Charging detected • resumed" else "Battery ≥20% • resumed"
                        )
                    )
                    if (prefs.isDisableDeepDoze() &&
                        mode.isShizukuBacked &&
                        ShizukuShellExecutor.isShizukuReady()
                    ) {
                        val pendingResult = goAsync()
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            try {
                                ShizukuShellExecutor.disableDoze(prefs)
                            } finally {
                                pendingResult.finish()
                            }
                        }
                    }
                } else {
                    // Hysteresis band (15..19% not charging): stay paused until >= 20% or charging
                    HyperPushService.scheduleNextHeartbeatAlarm(appContext)
                    return
                }
            }
        } else if (prefs.isLowBatteryPaused()) {
            prefs.setLowBatteryPaused(false)
        }

        // 2. Network-Aware Heartbeat: skip wake lock & broadcast completely when offline / Airplane mode
        if (!hasValidatedInternet(appContext)) {
            HyperPushService.scheduleNextHeartbeatAlarm(appContext)
            return
        }

        // 3. Screen-Aware Heartbeat: skip wake lock & broadcast while screen is ON
        val powerManager = appContext.getSystemService(PowerManager::class.java)
        val isScreenOn = runCatching { powerManager?.isInteractive == true }.getOrDefault(false)
        if (!isScreenOn) {
            sendFcmHeartbeat(appContext, logToActivity = true)
        }

        // 4. Adaptive Heartbeat Interval (4 / 8 / 12 min)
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
        private const val WAKE_LOCK_TIMEOUT_MS = 2_000L

        fun sendFcmHeartbeat(context: Context, logToActivity: Boolean = true): Pair<Int, Long> {
            val powerManager = context.getSystemService(PowerManager::class.java)
            val wakeLock = runCatching {
                powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)?.apply {
                    setReferenceCounted(false)
                    acquire(WAKE_LOCK_TIMEOUT_MS)
                }
            }.getOrNull()

            var broadcastSuccess = true
            try {
                try {
                    context.sendBroadcast(Intent(ACTION_GTALK_HEARTBEAT))
                } catch (_: Throwable) {
                    broadcastSuccess = false
                }
                try {
                    context.sendBroadcast(Intent(ACTION_MCS_HEARTBEAT))
                } catch (_: Throwable) {
                    broadcastSuccess = false
                }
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
