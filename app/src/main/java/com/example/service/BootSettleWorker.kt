package com.example.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.PushEngineController
import com.example.core.PushMode
import com.example.core.ShizukuShellExecutor
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import java.util.concurrent.TimeUnit

/**
 * Anti-Boot-Storm Settle Worker:
 * Runs 10 seconds after user unlock/boot so post-boot CPU contention and Shizuku binder startup
 * settle cleanly before running Self-Immunize, service/heartbeat recovery, and Shizuku healing.
 */
class BootSettleWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val appContext = applicationContext
        val prefs = try {
            HyperPushPreferences(appContext)
        } catch (_: Throwable) {
            return Result.success()
        }

        CallWakeReapplyWorker.syncSchedule(appContext)

        if (prefs.isSleepScheduleEnabled()) {
            val inSleepWindow = HeartbeatReceiver.isWithinSleepWindow(
                startHour = prefs.getSleepStartHour(),
                endHour = prefs.getSleepEndHour()
            )
            if (!inSleepWindow && prefs.isSleepingNow()) {
                prefs.setSleepingNow(false)
            }
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        } else if (prefs.isSleepingNow()) {
            prefs.setSleepingNow(false)
        }

        if (!prefs.isEngineActive()) {
            return Result.success()
        }

        val mode = prefs.getPushMode()
        val heartbeatEnabled = prefs.isHeartbeatPing4m()

        if (mode == PushMode.NORMAL || heartbeatEnabled) {
            HeartbeatReceiver.scheduleNextHeartbeat(appContext)
            HyperPushService.start(appContext)
        }

        if (mode == PushMode.SHIZUKU) {
            if (ShizukuShellExecutor.isShizukuReady()) {
                HyperPushService.cancelBootReminderNotification(appContext)
                ShizukuShellExecutor.selfImmunize(prefs, recordLog = false)
                if (prefs.isAutoReapplyOnShizuku()) {
                    PushEngineController(appContext, prefs).autoReapplyOnShizukuStart()
                } else {
                    ShizukuShellExecutor.healDriftedProtectedApps(
                        context = appContext,
                        protectedKeys = prefs.getProtectedPackages(),
                        preferences = prefs
                    )
                }
                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "boot-settle-heal --delay 10s",
                        success = true,
                        detail = "Post-Boot Settle Heal • Self-Immunize & protection verified"
                    )
                )
                HeartbeatReceiver.runSmart5228Watchdog(
                    context = appContext,
                    handoverDetail = "Boot-Settle"
                )
            } else {
                HyperPushService.postBootReminderNotification(appContext)
            }
        }

        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "hyperpush_boot_settle"
        const val BOOT_SETTLE_DELAY_MS = 10_000L

        fun enqueuePostBootSettle(context: Context) {
            val request = OneTimeWorkRequestBuilder<BootSettleWorker>()
                .setInitialDelay(BOOT_SETTLE_DELAY_MS, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
