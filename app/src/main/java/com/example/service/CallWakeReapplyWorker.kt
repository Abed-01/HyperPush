package com.example.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.ShizukuShellExecutor
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Lightweight 6-hour periodic worker that silently re-enforces anti-freeze, standby exemption,
 * and lock-screen Incoming Call Wake appops so HyperOS overnight cleanup never breaks WhatsApp
 * or VoIP lock-screen call popups.
 */
class CallWakeReapplyWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val prefs = HyperPushPreferences(applicationContext)
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext Result.success()
            }
            val callWakeApps = prefs.getCallWakeApps()
            if (prefs.isCallWakeFixEnabled() && callWakeApps.isNotEmpty()) {
                ShizukuShellExecutor.applyCallWakeFix(
                    enabled = true,
                    selectedAppKeys = callWakeApps,
                    preferences = prefs,
                    silentReapply = true,
                    context = applicationContext
                )
            }
            if (prefs.isEngineActive()) {
                val protectedApps = prefs.getProtectedPackages()
                if (protectedApps.isNotEmpty()) {
                    ShizukuShellExecutor.healDriftedProtectedApps(
                        context = applicationContext,
                        protectedKeys = protectedApps,
                        preferences = prefs
                    )
                }
                if (prefs.isDownloadGuardEnabled()) {
                    ShizukuShellExecutor.applyDownloadGuard(
                        context = applicationContext,
                        enabled = true,
                        selectedAppKeys = prefs.getDownloadGuardApps(),
                        preferences = null
                    )
                }
                if (prefs.isPreventAppFreezeEnabled()) {
                    ShizukuShellExecutor.applyAntiFreeze(
                        context = applicationContext,
                        enabled = true,
                        selectedAppKeys = prefs.getAntiFreezeApps(),
                        preferences = null
                    )
                }
            }
        } catch (_: Throwable) {
            // Silent fail to keep background execution zero-battery and crash-free
        }
        Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "hyperpush_call_wake_reapply"

        fun schedulePeriodicReapply(context: Context) {
            runCatching {
                val workRequest = PeriodicWorkRequestBuilder<CallWakeReapplyWorker>(
                    6,
                    TimeUnit.HOURS
                ).build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    workRequest
                )
            }
        }

        fun cancelPeriodicReapply(context: Context) {
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .cancelUniqueWork(UNIQUE_WORK_NAME)
            }
        }

        fun syncSchedule(context: Context) {
            val prefs = HyperPushPreferences(context.applicationContext)
            if (prefs.isEngineActive() || prefs.isCallWakeFixEnabled()) {
                schedulePeriodicReapply(context)
            } else {
                cancelPeriodicReapply(context)
            }
        }
    }
}
