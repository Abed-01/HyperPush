package com.example.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.PushEngineController
import com.example.core.ShizukuShellExecutor
import com.example.data.HyperPushPreferences
import java.util.concurrent.TimeUnit

/**
 * Periodic 6-hour background worker that re-applies `USE_FULL_SCREEN_INTENT` + `SYSTEM_ALERT_WINDOW`
 * + `TURN_SCREEN_ON` appops and `EXEMPT` standby bucket via Shizuku for all auto-detected Call & Alarm
 * Lock Wake target apps (including Dual Apps) and auto-heals drifted protected apps so OEM updates or
 * Security Center scans never silently revoke lock-screen call/alarm wakeup or demote standby buckets.
 */
class CallWakeReapplyWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = HyperPushPreferences(applicationContext)
        if (!prefs.isEngineActive()) {
            return Result.success()
        }
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return Result.success()
        }

        if (prefs.isCallWakeFixEnabled()) {
            val callWakeTargets = PushEngineController.resolveInstalledTargetKeys(
                context = applicationContext,
                candidatePackages = ShizukuShellExecutor.DEFAULT_CALL_WAKE_PACKAGES,
                includeDualApps = true
            )
            ShizukuShellExecutor.applyCallWakeFix(
                enabled = true,
                selectedAppKeys = callWakeTargets,
                preferences = prefs,
                silentReapply = true,
                context = applicationContext
            )
        }

        ShizukuShellExecutor.healDriftedProtectedApps(
            context = applicationContext,
            protectedKeys = prefs.getProtectedPackages(),
            preferences = prefs
        )
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "hyperpush_call_wake_reapply_6h"

        fun syncSchedule(context: Context) {
            val appContext = context.applicationContext
            val prefs = HyperPushPreferences(appContext)
            val wm = WorkManager.getInstance(appContext)

            if (prefs.isEngineActive() || prefs.isCallWakeFixEnabled()) {
                val request = PeriodicWorkRequestBuilder<CallWakeReapplyWorker>(
                    6, TimeUnit.HOURS
                ).build()
                wm.enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } else {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
            }
        }
    }
}
