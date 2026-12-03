package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.core.PushEngineController
import com.example.core.ShizukuShellExecutor
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class SleepScheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext
        val prefs = HyperPushPreferences(appContext)

        if (!prefs.isSleepScheduleEnabled()) {
            prefs.setSleepingNow(false)
            cancelAlarms(appContext)
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_SLEEP_START -> {
                        if (prefs.isEngineActive()) {
                            prefs.setSleepingNow(true)
                            HyperPushService.cancelHeartbeatAlarm(appContext)
                            if (ShizukuShellExecutor.isShizukuReady()) {
                                ShizukuShellExecutor.enableDoze(prefs)
                            }
                            val endFormatted = String.format(
                                Locale.US,
                                "%02d:00",
                                prefs.getSleepEndHour()
                            )
                            prefs.appendCommandLog(
                                EngineCommandLog(
                                    timestampMs = System.currentTimeMillis(),
                                    command = "sleep_schedule_pause",
                                    success = true,
                                    detail = "Paused until $endFormatted • Doze ON"
                                )
                            )
                        }
                    }

                    ACTION_SLEEP_END -> {
                        prefs.setSleepingNow(false)
                        if (prefs.isEngineActive()) {
                            PushEngineController(appContext).applyActiveState()
                            prefs.appendCommandLog(
                                EngineCommandLog(
                                    timestampMs = System.currentTimeMillis(),
                                    command = "sleep_schedule_resume",
                                    success = true,
                                    detail = "Resumed active HyperPush protections"
                                )
                            )
                        }
                    }
                }
            } finally {
                scheduleNextAlarms(appContext)
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SLEEP_START = "com.hyperpush.app.action.SLEEP_START"
        const val ACTION_SLEEP_END = "com.hyperpush.app.action.SLEEP_END"

        private const val REQUEST_CODE_SLEEP_START = 4101
        private const val REQUEST_CODE_SLEEP_END = 4102

        fun scheduleNextAlarms(context: Context) {
            val appContext = context.applicationContext
            val prefs = HyperPushPreferences(appContext)
            cancelAlarms(appContext)

            if (!prefs.isSleepScheduleEnabled()) {
                prefs.setSleepingNow(false)
                return
            }

            val startTriggerMs = nextTriggerTimeMillis(prefs.getSleepStartHour())
            val endTriggerMs = nextTriggerTimeMillis(prefs.getSleepEndHour())

            scheduleAlarm(appContext, startTriggerMs, pendingIntentFor(appContext, ACTION_SLEEP_START, REQUEST_CODE_SLEEP_START))
            scheduleAlarm(appContext, endTriggerMs, pendingIntentFor(appContext, ACTION_SLEEP_END, REQUEST_CODE_SLEEP_END))
        }

        fun cancelAlarms(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            runCatching {
                alarmManager.cancel(pendingIntentFor(context, ACTION_SLEEP_START, REQUEST_CODE_SLEEP_START))
            }
            runCatching {
                alarmManager.cancel(pendingIntentFor(context, ACTION_SLEEP_END, REQUEST_CODE_SLEEP_END))
            }
        }

        private fun nextTriggerTimeMillis(targetHour: Int): Long {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(0, 23))
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!target.after(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }

        private fun scheduleAlarm(
            context: Context,
            triggerAtMillis: Long,
            pendingIntent: PendingIntent
        ) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
            } else {
                true
            }
            try {
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } catch (_: SecurityException) {
                runCatching {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } catch (_: Throwable) {
                // Ignore alarm scheduling failures on restricted ROMs
            }
        }

        private fun pendingIntentFor(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, SleepScheduleReceiver::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
