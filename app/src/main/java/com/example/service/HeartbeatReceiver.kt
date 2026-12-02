package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.core.PushMode
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences

class HeartbeatReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val powerManager = appContext.getSystemService(PowerManager::class.java)
        val isScreenOn = runCatching { powerManager?.isInteractive == true }.getOrDefault(false)

        if (!isScreenOn) {
            sendFcmHeartbeat(appContext, logToActivity = true)
        }

        val prefs = HyperPushPreferences(appContext)
        val mode = prefs.getPushMode()
        val shouldContinue = prefs.isEngineActive() &&
            (mode == PushMode.NORMAL || mode == PushMode.MAX_PK_OFF || prefs.isHeartbeatPing4m())
        if (shouldContinue) {
            HyperPushService.scheduleNextHeartbeatAlarm(appContext)
        }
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
