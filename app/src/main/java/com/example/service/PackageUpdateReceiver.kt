package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import com.example.core.PushMode
import com.example.core.ShizukuShellExecutor
import com.example.data.AppTargetKey
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Package lifecycle receiver:
 * - On `ACTION_PACKAGE_REPLACED`: Silent Post-Update Re-Guard for protected packages.
 * - On `ACTION_MY_PACKAGE_REPLACED`: Restores Self-Immunize and background schedules.
 * - On `ACTION_PACKAGE_ADDED` (fresh install, not replacing): New App Auto-Guard silent 1-tap notification.
 */
class PackageUpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext

        when (action) {
            Intent.ACTION_PACKAGE_ADDED -> {
                if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
                val pkg = intent.data?.schemeSpecificPart?.trim().orEmpty()
                if (pkg.isEmpty() || pkg == appContext.packageName) return
                handleNewPackageAdded(appContext, pkg)
            }

            Intent.ACTION_PACKAGE_REPLACED -> {
                val pkg = intent.data?.schemeSpecificPart?.trim().orEmpty()
                if (pkg.isEmpty() || pkg == appContext.packageName) return
                if (!markPackageHandledIfFresh(pkg)) return

                val prefs = runCatching { HyperPushPreferences(appContext) }.getOrNull() ?: return
                if (!prefs.isEngineActive() || !ShizukuShellExecutor.isShizukuReady()) return

                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        ShizukuShellExecutor.reapplyProtectionForPackage(
                            context = appContext,
                            pkg = pkg,
                            preferences = prefs
                        )
                    } finally {
                        runCatching { pendingResult.finish() }
                    }
                }
            }

            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val prefs = runCatching { HyperPushPreferences(appContext) }.getOrNull() ?: return
                CallWakeReapplyWorker.syncSchedule(appContext)
                if (prefs.isSleepScheduleEnabled()) {
                    SleepScheduleReceiver.scheduleNextAlarms(appContext)
                }
                if (!prefs.isEngineActive()) return

                val mode = prefs.getPushMode()
                if (mode == PushMode.NORMAL || prefs.isHeartbeatPing4m()) {
                    HeartbeatReceiver.scheduleNextHeartbeat(appContext)
                    HyperPushService.start(appContext)
                }

                if (ShizukuShellExecutor.isShizukuReady()) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            ShizukuShellExecutor.selfImmunize(prefs, recordLog = false)
                            prefs.appendCommandLog(
                                EngineCommandLog(
                                    timestampMs = System.currentTimeMillis(),
                                    command = "post-update-reguard ${appContext.packageName}",
                                    success = true,
                                    detail = "Post-Update Re-Guard • HyperPush Self-Immunize restored"
                                )
                            )
                        } finally {
                            runCatching { pendingResult.finish() }
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val DEDUPE_WINDOW_MS = 5_000L
        private val recentHandledPackages = ConcurrentHashMap<String, Long>()
        private val recentAddedPackages = ConcurrentHashMap<String, Long>()

        fun markPackageHandledIfFresh(pkg: String): Boolean {
            val now = SystemClock.elapsedRealtime()
            val prev = recentHandledPackages[pkg]
            if (prev != null && (now - prev) < DEDUPE_WINDOW_MS) {
                return false
            }
            recentHandledPackages[pkg] = now
            return true
        }

        private fun markPackageAddedHandledIfFresh(pkg: String): Boolean {
            val now = SystemClock.elapsedRealtime()
            val prev = recentAddedPackages[pkg]
            if (prev != null && (now - prev) < DEDUPE_WINDOW_MS) {
                return false
            }
            recentAddedPackages[pkg] = now
            return true
        }

        fun handleNewPackageAdded(context: Context, pkg: String) {
            val appContext = context.applicationContext
            if (pkg.isBlank() || pkg == appContext.packageName) return
            if (!markPackageAddedHandledIfFresh(pkg)) return

            val prefs = runCatching { HyperPushPreferences(appContext) }.getOrNull() ?: return
            if (!prefs.isEngineActive()) return

            val alreadyProtected = prefs.getProtectedPackages().any { key ->
                AppTargetKey.parse(key).second == pkg
            }
            if (alreadyProtected) return

            val pm = appContext.packageManager
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return
            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            if (isSystemApp) return

            // Target only launchable user apps
            val launchIntent = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull() ?: return
            val appName = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?: pkg

            HyperPushService.postNewAppAutoGuardNotification(
                context = appContext,
                pkg = pkg,
                appName = appName
            )
            prefs.appendCommandLog(
                EngineCommandLog(
                    timestampMs = System.currentTimeMillis(),
                    command = "new-app-auto-guard $pkg",
                    success = true,
                    detail = "Prompted 1-tap freeze protection for $appName"
                )
            )
        }
    }
}
