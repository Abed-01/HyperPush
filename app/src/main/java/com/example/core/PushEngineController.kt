package com.example.core

import android.content.Context
import com.example.data.AppTargetKey
import com.example.data.DebloatAppItem
import com.example.data.DebloatCategory
import com.example.data.HyperPushPreferences
import com.example.service.CallWakeReapplyWorker
import com.example.service.HeartbeatReceiver
import com.example.service.HyperPushService
import com.example.service.SleepScheduleReceiver
import com.example.widget.HyperPushWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PushMode {
    SHIZUKU,
    NORMAL;

    val isShizukuBacked: Boolean
        get() = this == SHIZUKU
}

data class PushEngineConfig(
    val isActive: Boolean = true,
    val mode: PushMode = PushMode.SHIZUKU,
    val disableDeepDoze: Boolean = true,
    val googleFcmLock: Boolean = true,
    val heartbeatPing4m: Boolean = false,
    val protectedPackages: Set<String> = emptySet()
)

data class EngineActionResult(
    val success: Boolean,
    val summary: String = "",
    val dozeStatusLabel: String = ""
) {
    val message: String
        get() = summary

    constructor(success: Boolean, message: String) : this(
        success = success,
        summary = message,
        dozeStatusLabel = ""
    )
}

data class CallWakeToggleOutcome(
    val actionResult: EngineActionResult,
    val blockedAppKeys: Set<String> = emptySet(),
    val miuiLockScreenGranted: Boolean = true
)

class PushEngineController(
    context: Context,
    private val preferences: HyperPushPreferences = HyperPushPreferences(context.applicationContext)
) {
    private val appContext: Context = context.applicationContext

    suspend fun applyEngineConfig(config: PushEngineConfig): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!config.isActive) {
                HyperPushService.stop(appContext)
                HeartbeatReceiver.cancelNextHeartbeat(appContext)
                SleepScheduleReceiver.cancelAlarms(appContext)
                val dozeLabel = if (ShizukuShellExecutor.isShizukuReady()) {
                    ShizukuShellExecutor.enableDoze(preferences)
                    ShizukuShellExecutor.checkDozeStatus(preferences, recordLog = false)
                } else {
                    "IDLE"
                }
                preferences.setDozeStatusLabel(dozeLabel)
                HyperPushWidgetProvider.requestUpdate(appContext)
                return@withContext EngineActionResult(
                    success = true,
                    summary = "HyperPush Engine paused • Doze restored",
                    dozeStatusLabel = dozeLabel
                )
            }

            syncHeartbeatAndSleepServices(config)
            CallWakeReapplyWorker.syncSchedule(appContext)

            if (config.mode == PushMode.NORMAL || !ShizukuShellExecutor.isShizukuReady()) {
                val label = if (config.mode == PushMode.NORMAL) "NORMAL GUARD" else "WAIT SHIZUKU"
                preferences.setDozeStatusLabel(label)
                preferences.recordTelemetryCycle(success = true)
                HyperPushWidgetProvider.requestUpdate(appContext)
                return@withContext EngineActionResult(
                    success = true,
                    summary = if (config.mode == PushMode.NORMAL) {
                        "Normal Guard active • FCM Heartbeat scheduled"
                    } else {
                        "Shizuku not linked • Waiting for Shizuku authorization"
                    },
                    dozeStatusLabel = label
                )
            }

            // Shizuku Pro Mode execution
            var allOk = true
            if (config.disableDeepDoze && !preferences.isSleepingNow()) {
                allOk = ShizukuShellExecutor.disableDoze(preferences).success && allOk
            } else {
                ShizukuShellExecutor.enableDoze(preferences)
            }

            if (config.googleFcmLock) {
                val gmsResults = ShizukuShellExecutor.lockGms(appContext, preferences)
                allOk = gmsResults.any { it.success } && allOk
            }

            for (key in config.protectedPackages) {
                val (userId, pkg) = AppTargetKey.parse(key)
                val appRes = ShizukuShellExecutor.protectApp(
                    context = appContext,
                    pkg = pkg,
                    userId = userId,
                    preferences = preferences
                )
                allOk = appRes.any { it.success } && allOk
            }

            val dozeLabel = ShizukuShellExecutor.checkDozeStatus(preferences, recordLog = false)
            preferences.setDozeStatusLabel(dozeLabel)
            preferences.recordTelemetryCycle(success = allOk)
            HyperPushWidgetProvider.requestUpdate(appContext)

            EngineActionResult(
                success = allOk,
                summary = "Shizuku Pro rules applied (${config.protectedPackages.size} apps protected)",
                dozeStatusLabel = dozeLabel
            )
        }

    suspend fun applyActiveState(): EngineActionResult {
        val config = PushEngineConfig(
            isActive = preferences.isEngineActive(),
            mode = preferences.getPushMode(),
            disableDeepDoze = preferences.isDisableDeepDoze(),
            googleFcmLock = preferences.isGoogleFcmLock(),
            heartbeatPing4m = preferences.isHeartbeatPing4m(),
            protectedPackages = preferences.getProtectedPackages()
        )
        return applyEngineConfig(config)
    }

    suspend fun autoReapplyOnShizukuStart(): EngineActionResult = withContext(Dispatchers.IO) {
        val baseResult = applyActiveState()
        if (!ShizukuShellExecutor.isShizukuReady()) return@withContext baseResult

        if (preferences.isDownloadGuardEnabled()) {
            ShizukuShellExecutor.applyDownloadGuard(
                context = appContext,
                enabled = true,
                selectedAppKeys = preferences.getDownloadGuardApps(),
                preferences = preferences
            )
        }
        if (preferences.isCallWakeFixEnabled()) {
            reapplyCallWakeSilently()
        }
        if (preferences.isPreventAppFreezeEnabled()) {
            ShizukuShellExecutor.applyAntiFreeze(
                context = appContext,
                enabled = true,
                selectedAppKeys = preferences.getAntiFreezeApps(),
                preferences = preferences
            )
        }
        if (preferences.isCloudBackupSyncEnabled()) {
            ShizukuShellExecutor.applyCloudBackupSync(
                context = appContext,
                enabled = true,
                selectedAppKeys = preferences.getCloudBackupApps(),
                preferences = preferences
            )
        }
        if (preferences.isContactsSyncGuardEnabled()) {
            ShizukuShellExecutor.applyContactsSyncGuard(
                context = appContext,
                enabled = true,
                selectedAppKeys = preferences.getContactsGuardApps(),
                preferences = preferences
            )
        }
        if (preferences.isGboardInPasswordsEnabled()) {
            ShizukuShellExecutor.applyGboardInPasswords(true, preferences)
        }
        if (preferences.isSmsOtpAutoFillEnabled()) {
            ShizukuShellExecutor.applySmsOtpAutoFill(appContext, true, preferences)
        }
        if (preferences.isDisableAppStandbyEnabled()) {
            ShizukuShellExecutor.applyDisableAppStandby(true, preferences)
        }
        if (preferences.isBypassPhantomKillerEnabled()) {
            ShizukuShellExecutor.applyBypassPhantomKiller(true, preferences)
        }

        // [DEMO 2] Re-apply 120Hz App & Game Unlock on Shizuku start
        if (preferences.isRefreshUnlockEnabled()) {
            applyRefreshUnlock120Hz(
                enabled = true,
                selectedAppKeys = preferences.getRefreshUnlockApps()
            )
        }
        // [DEMO 4] Re-apply Silence Chinese Spam on Shizuku start
        if (preferences.isSilenceCnSpamEnabled()) {
            applySilenceChineseSpam(enabled = true)
        }
        // [DEMO 7] Re-apply Fix Link Hijack on Shizuku start
        if (preferences.isFixLinkHijackEnabled()) {
            applyFixLinkHijack(enabled = true)
        }

        baseResult
    }

    suspend fun reapplyAllAfterBootOrToggle(): EngineActionResult = autoReapplyOnShizukuStart()

    suspend fun reapplyCallWakeSilently() = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady() || !preferences.isCallWakeFixEnabled()) return@withContext
        // [DEMO 4] Also include com.google.android.deskclock if installed
        val targets = preferences.getCallWakeApps().toMutableSet()
        if (RomDetector.isPackageInstalled(appContext, "com.google.android.deskclock")) {
            targets.add(AppTargetKey.of("com.google.android.deskclock", AppTargetKey.USER_PRIMARY))
        }
        ShizukuShellExecutor.applyCallWakeFix(
            enabled = true,
            selectedAppKeys = targets,
            preferences = preferences,
            silentReapply = true,
            context = appContext
        )
    }

    suspend fun fetchStandbyBuckets(targetKeys: Set<String>): Map<String, String> =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady() || targetKeys.isEmpty()) return@withContext emptyMap()
            val result = mutableMapOf<String, String>()
            for (rawKey in targetKeys) {
                val normalized = AppTargetKey.normalize(rawKey)
                val (userId, pkg) = AppTargetKey.parse(normalized)
                result[normalized] = ShizukuShellExecutor.getStandbyBucket(pkg, userId)
            }
            result
        }

    suspend fun runPushDiagnostic(): PushDiagnosticResult =
        withContext(Dispatchers.IO) {
            ShizukuShellExecutor.runPushDiagnostic(appContext, preferences)
        }

    suspend fun applyGoogleFcmLockToggle(
        enabled: Boolean,
        isEngineActive: Boolean,
        mode: PushMode
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val ok = if (ShizukuShellExecutor.isShizukuReady() && enabled) {
            ShizukuShellExecutor.lockGms(appContext, preferences).any { it.success }
        } else {
            true
        }
        val dozeLabel = refreshDozeStatusIfLinked()
        EngineActionResult(
            success = ok,
            summary = if (enabled) "Google FCM Core locked in whitelist" else "Google FCM Core lock disabled",
            dozeStatusLabel = dozeLabel
        )
    }

    suspend fun applyHeartbeatToggle(
        enabled: Boolean,
        isEngineActive: Boolean,
        mode: PushMode
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val config = PushEngineConfig(
            isActive = isEngineActive,
            mode = mode,
            disableDeepDoze = preferences.isDisableDeepDoze(),
            googleFcmLock = preferences.isGoogleFcmLock(),
            heartbeatPing4m = enabled,
            protectedPackages = preferences.getProtectedPackages()
        )
        syncHeartbeatAndSleepServices(config)
        val interval = preferences.getHeartbeatIntervalMinutes()
        val dozeLabel = refreshDozeStatusIfLinked()
        EngineActionResult(
            success = true,
            summary = if (enabled) "FCM Heartbeat active (${interval}m interval)" else "FCM Heartbeat disabled",
            dozeStatusLabel = dozeLabel
        )
    }

    suspend fun applyHeartbeatIntervalChange(
        intervalMinutes: Int,
        isEngineActive: Boolean,
        mode: PushMode,
        heartbeatEnabled: Boolean
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (isEngineActive && (mode == PushMode.NORMAL || heartbeatEnabled)) {
            HeartbeatReceiver.scheduleNextHeartbeat(appContext)
        }
        val dozeLabel = refreshDozeStatusIfLinked()
        EngineActionResult(
            success = true,
            summary = "Heartbeat interval set to ${intervalMinutes}m",
            dozeStatusLabel = dozeLabel
        )
    }

    suspend fun applyDozeModeChange(
        isEngineActive: Boolean,
        mode: PushMode,
        dozeBlockerEnabled: Boolean
    ): EngineActionResult = withContext(Dispatchers.IO) {
        var ok = true
        if (isEngineActive && mode == PushMode.SHIZUKU && ShizukuShellExecutor.isShizukuReady()) {
            ok = if (dozeBlockerEnabled && !preferences.isSleepingNow()) {
                ShizukuShellExecutor.disableDoze(preferences).success
            } else {
                ShizukuShellExecutor.enableDoze(preferences).success
            }
        }
        val dozeLabel = refreshDozeStatusIfLinked()
        EngineActionResult(
            success = ok,
            summary = "Doze mode updated ($dozeLabel)",
            dozeStatusLabel = dozeLabel
        )
    }

    suspend fun applyAppProtectionChange(
        appKey: String,
        protect: Boolean,
        isEngineActive: Boolean,
        mode: PushMode,
        remainingProtectedKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val (userId, pkg) = AppTargetKey.parse(appKey)
        val ok = if (ShizukuShellExecutor.isShizukuReady()) {
            if (protect) {
                ShizukuShellExecutor.protectApp(
                    context = appContext,
                    pkg = pkg,
                    userId = userId,
                    preferences = preferences
                ).any { it.success }
            } else {
                ShizukuShellExecutor.unprotectApp(
                    context = appContext,
                    pkg = pkg,
                    userId = userId,
                    preferences = preferences
                ).success
            }
        } else {
            true
        }
        HyperPushWidgetProvider.requestUpdate(appContext)
        val dozeLabel = refreshDozeStatusIfLinked()
        EngineActionResult(
            success = ok,
            summary = if (protect) "Protected $pkg (EXEMPT + Whitelist)" else "Unprotected $pkg",
            dozeStatusLabel = dozeLabel
        )
    }

    suspend fun applyAllProtectedApps(config: PushEngineConfig): EngineActionResult =
        applyEngineConfig(config)

    suspend fun runDiagnosticsNow(config: PushEngineConfig): EngineActionResult =
        withContext(Dispatchers.IO) {
            val res = applyEngineConfig(config)
            HeartbeatReceiver.runSmart5228Watchdog(appContext, handoverDetail = null)
            res
        }

    suspend fun applyDownloadGuardToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val resList = ShizukuShellExecutor.applyDownloadGuard(
            context = appContext,
            enabled = enabled,
            selectedAppKeys = selectedAppKeys,
            preferences = preferences
        )
        val ok = !ShizukuShellExecutor.isShizukuReady() || resList.isEmpty() || resList.any { it.success }
        EngineActionResult(
            success = ok,
            summary = if (enabled) "Browser & Download Guard enabled" else "Browser & Download Guard restored",
            dozeStatusLabel = refreshDozeStatusIfLinked()
        )
    }

    suspend fun applyCallWakeFixToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): CallWakeToggleOutcome = withContext(Dispatchers.IO) {
        // [DEMO 4] Include com.google.android.deskclock if installed when enabling Call & Alarm Lock Wake
        val targets = selectedAppKeys.toMutableSet()
        if (enabled && RomDetector.isPackageInstalled(appContext, "com.google.android.deskclock")) {
            targets.add(AppTargetKey.of("com.google.android.deskclock", AppTargetKey.USER_PRIMARY))
        }
        val batch = ShizukuShellExecutor.applyCallWakeFix(
            enabled = enabled,
            selectedAppKeys = targets,
            preferences = preferences,
            silentReapply = false,
            context = appContext
        )
        val blockedKeys = batch.perAppResults
            .filterValues { !it.miuiLockScreenGranted }
            .keys
        val anyOk = !enabled || batch.perAppResults.isEmpty() || batch.perAppResults.values.any { it.fullScreenGranted }
        CallWakeReapplyWorker.syncSchedule(appContext)
        CallWakeToggleOutcome(
            actionResult = EngineActionResult(
                success = anyOk,
                summary = if (enabled) {
                    "Call & Alarm Lock Wake enabled (${targets.size} targets)"
                } else {
                    "Call & Alarm Lock Wake disabled"
                },
                dozeStatusLabel = refreshDozeStatusIfLinked()
            ),
            blockedAppKeys = blockedKeys,
            miuiLockScreenGranted = if (enabled && batch.perAppResults.isNotEmpty()) {
                batch.allMiuiLockScreenGranted
            } else {
                true
            }
        )
    }

    suspend fun applyAntiFreezeToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val resList = ShizukuShellExecutor.applyAntiFreeze(
            context = appContext,
            enabled = enabled,
            selectedAppKeys = selectedAppKeys,
            preferences = preferences
        )
        val ok = !ShizukuShellExecutor.isShizukuReady() || resList.isEmpty() || resList.any { it.success }
        EngineActionResult(
            success = ok,
            summary = if (enabled) "Prevent App Freeze enabled" else "Prevent App Freeze disabled",
            dozeStatusLabel = refreshDozeStatusIfLinked()
        )
    }

    suspend fun applyCloudBackupToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val resList = ShizukuShellExecutor.applyCloudBackupSync(
            context = appContext,
            enabled = enabled,
            selectedAppKeys = selectedAppKeys,
            preferences = preferences
        )
        val ok = !ShizukuShellExecutor.isShizukuReady() || resList.isEmpty() || resList.any { it.success }
        EngineActionResult(
            success = ok,
            summary = if (enabled) "Cloud Backup & Photo Sync enabled" else "Cloud Backup & Photo Sync disabled",
            dozeStatusLabel = refreshDozeStatusIfLinked()
        )
    }

    suspend fun applyContactsSyncGuardToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val resList = ShizukuShellExecutor.applyContactsSyncGuard(
            context = appContext,
            enabled = enabled,
            selectedAppKeys = selectedAppKeys,
            preferences = preferences
        )
        val ok = !ShizukuShellExecutor.isShizukuReady() || resList.isEmpty() || resList.any { it.success }
        EngineActionResult(
            success = ok,
            summary = if (enabled) "Contacts & Calendar Sync Guard enabled" else "Contacts & Calendar Sync Guard disabled",
            dozeStatusLabel = refreshDozeStatusIfLinked()
        )
    }

    suspend fun triggerContactsSyncNow(): EngineActionResult = withContext(Dispatchers.IO) {
        val ok = ShizukuShellExecutor.triggerContactsSyncNow(
            context = appContext,
            preferences = preferences
        )
        EngineActionResult(
            success = ok,
            summary = if (ok) "Contacts & Calendar sync broadcast triggered" else "Shizuku required to force sync",
            dozeStatusLabel = refreshDozeStatusIfLinked()
        )
    }

    suspend fun applyGboardInPasswordsToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            val res = ShizukuShellExecutor.applyGboardInPasswords(enabled, preferences)
            EngineActionResult(
                success = res.success,
                summary = if (enabled) "Keep Gboard in Passwords enabled" else "Keep Gboard in Passwords disabled",
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }

    suspend fun applySmsOtpAutoFillToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            val res = ShizukuShellExecutor.applySmsOtpAutoFill(appContext, enabled, preferences)
            EngineActionResult(
                success = res.success,
                summary = if (enabled) "SMS OTP Auto-Fill Fix enabled" else "SMS OTP Auto-Fill Fix disabled",
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }

    suspend fun applyWifiAlwaysOnToggle(
        enabled: Boolean,
        isEngineActive: Boolean = true,
        mode: PushMode = PushMode.SHIZUKU
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val res = ShizukuShellExecutor.applyWifiSleepPolicy(enabled, preferences)
        EngineActionResult(
            success = res.success,
            summary = if (enabled) "Wi-Fi Always-On enabled" else "Wi-Fi sleep policy restored",
            dozeStatusLabel = refreshDozeStatusIfLinked()
        )
    }

    suspend fun applyRamTuningToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            val res = ShizukuShellExecutor.applyRamTuning(enabled, preferences)
            EngineActionResult(
                success = res.success,
                summary = if (enabled) "RAM Killer Tuning applied" else "RAM Killer Tuning restored",
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }

    suspend fun applyDisableAppStandbyToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            val res = ShizukuShellExecutor.applyDisableAppStandby(enabled, preferences)
            EngineActionResult(
                success = res.success,
                summary = if (enabled) "Global App Standby Buckets disabled" else "Global App Standby Buckets restored",
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }

    suspend fun applyBypassPhantomKillerToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            val res = ShizukuShellExecutor.applyBypassPhantomKiller(enabled, preferences)
            EngineActionResult(
                success = res.success,
                summary = if (enabled) "Phantom Process Killer bypassed" else "Phantom Process Killer restored",
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }

    // [DEMO 2] Dedicated modular method for 120Hz App & Game Unlock via Shizuku
    suspend fun applyRefreshUnlock120Hz(
        enabled: Boolean,
        selectedAppKeys: Set<String>,
        previousAppKeys: Set<String> = emptySet()
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(
                success = false,
                summary = "Shizuku not linked • Cannot apply 120Hz unlock",
                dozeStatusLabel = preferences.getDozeStatusLabel()
            )
        }

        if (enabled) {
            val peakRes = ShizukuShellExecutor.exec("settings put system peak_refresh_rate 120", preferences)
            val userRes = ShizukuShellExecutor.exec("settings put system user_refresh_rate 120", preferences)
            val minRes = ShizukuShellExecutor.exec("settings put system min_refresh_rate 120", preferences)
            val sysOk = peakRes.success || userRes.success || minRes.success

            // Reset removed apps back to standard mode & remove game_overlay override
            val removedKeys = previousAppKeys - selectedAppKeys
            for (rawKey in removedKeys) {
                val (_, pkg) = AppTargetKey.parse(rawKey)
                ShizukuShellExecutor.exec("cmd game mode standard $pkg", preferences)
                ShizukuShellExecutor.exec("device_config delete game_overlay $pkg", preferences)
            }

            // Force Android Game Mode Performance + 120fps game_overlay for every selected app
            var appliedApps = 0
            for (rawKey in selectedAppKeys) {
                val (_, pkg) = AppTargetKey.parse(rawKey)
                val gameModeRes = ShizukuShellExecutor.exec("cmd game mode performance $pkg", preferences)
                val overlayRes = ShizukuShellExecutor.exec(
                    "device_config put game_overlay $pkg mode=2,fps=120:mode=3,fps=60",
                    preferences
                )
                if (gameModeRes.success || overlayRes.success) {
                    appliedApps++
                }
            }

            val overallSuccess = sysOk || appliedApps > 0
            val summaryText = when {
                !overallSuccess -> "120Hz unlock command failed on this ROM"
                selectedAppKeys.isEmpty() -> "120Hz system refresh rate active"
                else -> "120Hz Unlock active ($appliedApps/${selectedAppKeys.size} apps in Performance mode)"
            }

            EngineActionResult(
                success = overallSuccess,
                summary = summaryText,
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        } else {
            // Clean adaptive restore
            val delMinRes = ShizukuShellExecutor.exec("settings delete system min_refresh_rate", preferences)
            val peakRes = ShizukuShellExecutor.exec("settings put system peak_refresh_rate 120", preferences)
            val userRes = ShizukuShellExecutor.exec("settings put system user_refresh_rate 120", preferences)

            val allToReset = selectedAppKeys + previousAppKeys
            var resetApps = 0
            for (rawKey in allToReset) {
                val (_, pkg) = AppTargetKey.parse(rawKey)
                val modeRes = ShizukuShellExecutor.exec("cmd game mode standard $pkg", preferences)
                val overlayRes = ShizukuShellExecutor.exec("device_config delete game_overlay $pkg", preferences)
                if (modeRes.success || overlayRes.success) {
                    resetApps++
                }
            }

            val restoreOk = delMinRes.success || peakRes.success || userRes.success || resetApps > 0
            EngineActionResult(
                success = restoreOk,
                summary = "120Hz Unlock disabled • Adaptive refresh rate restored",
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }
    }

    // [DEMO 4] Dedicated modular method for Silencing Chinese ROM System Spam Notifications via Shizuku
    suspend fun applySilenceChineseSpam(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(
                    success = false,
                    summary = "Shizuku not linked • Cannot toggle Chinese Spam filter",
                    dozeStatusLabel = preferences.getDozeStatusLabel()
                )
            }

            val profile = RomDetector.detect(appContext).profile
            val spamPackages = when (profile) {
                RomProfile.XIAOMI_HYPEROS_CN -> listOf(
                    "com.xiaomi.market",
                    "com.miui.systemAdSolution",
                    "com.android.browser",
                    "com.miui.analytics"
                )
                RomProfile.VIVO_ORIGINOS_CN -> listOf(
                    "com.bbk.appstore",
                    "com.vivo.browser"
                )
                RomProfile.OPPO_COLOROS_CN -> listOf(
                    "com.heytap.market",
                    "com.heytap.browser"
                )
                RomProfile.HONOR_MAGICOS_CN -> listOf(
                    "com.hihonor.appmarket",
                    "com.hihonor.browser"
                )
                RomProfile.GLOBAL_ANDROID -> listOf(
                    "com.xiaomi.market",
                    "com.miui.systemAdSolution",
                    "com.android.browser",
                    "com.miui.analytics",
                    "com.bbk.appstore",
                    "com.vivo.browser",
                    "com.heytap.market",
                    "com.heytap.browser",
                    "com.hihonor.appmarket",
                    "com.hihonor.browser"
                )
            }

            val modeArg = if (enabled) "ignore" else "allow"
            var count = 0
            for (pkg in spamPackages) {
                if (RomDetector.isPackageInstalled(appContext, pkg)) {
                    val res = ShizukuShellExecutor.exec(
                        "cmd appops set $pkg POST_NOTIFICATION $modeArg",
                        preferences
                    )
                    if (res.success) count++
                }
            }

            EngineActionResult(
                success = true,
                summary = if (enabled) {
                    "Silenced $count Chinese ROM spam packages"
                } else {
                    "Restored notifications for $count Chinese ROM packages"
                },
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }

    // [DEMO 7] Dedicated modular method for Fixing CN Browser & CN App Store Link Hijacking via Shizuku
    suspend fun applyFixLinkHijack(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(
                    success = false,
                    summary = "Shizuku not linked • Cannot modify app link verification",
                    dozeStatusLabel = preferences.getDozeStatusLabel()
                )
            }

            val hijackPackages = listOf(
                "com.android.browser",
                "com.xiaomi.market",
                "com.bbk.appstore",
                "com.vivo.browser",
                "com.heytap.market",
                "com.heytap.browser",
                "com.hihonor.appmarket",
                "com.hihonor.browser"
            )

            val allowedArg = if (enabled) "false" else "true"
            val linkState = if (enabled) "0" else "1"
            var affected = 0
            for (pkg in hijackPackages) {
                if (RomDetector.isPackageInstalled(appContext, pkg)) {
                    val r1 = ShizukuShellExecutor.exec(
                        "pm set-app-links-allowed --user 0 --package $pkg $allowedArg",
                        preferences
                    )
                    val r2 = ShizukuShellExecutor.exec(
                        "pm set-app-links-user-selection --user 0 --package $pkg $allowedArg all",
                        preferences
                    )
                    val r3 = ShizukuShellExecutor.exec(
                        "pm set-app-links --package $pkg $linkState all",
                        preferences
                    )
                    if (r1.success || r2.success || r3.success) affected++
                }
            }

            EngineActionResult(
                success = true,
                summary = if (enabled) {
                    "Fixed link hijacking on $affected CN browser & store packages"
                } else {
                    "Restored default app links on $affected CN packages"
                },
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }

    suspend fun refreshDozeStatusIfLinked(): String = withContext(Dispatchers.IO) {
        val label = if (ShizukuShellExecutor.isShizukuReady()) {
            ShizukuShellExecutor.checkDozeStatus(preferences, recordLog = false)
        } else if (preferences.getPushMode() == PushMode.NORMAL) {
            "NORMAL GUARD"
        } else {
            preferences.getDozeStatusLabel()
        }
        preferences.setDozeStatusLabel(label)
        label
    }

    // Debloater Actions
    suspend fun removeBloatPackage(pkg: String): EngineActionResult =
        withContext(Dispatchers.IO) {
            val res = ShizukuShellExecutor.removeBloatPackage(pkg, preferences)
            EngineActionResult(
                success = res.success,
                summary = if (res.success) "Disabled $pkg for user 0" else "Failed to disable $pkg",
                dozeStatusLabel = preferences.getDozeStatusLabel()
            )
        }

    suspend fun restoreBloatPackage(pkg: String): EngineActionResult =
        withContext(Dispatchers.IO) {
            val res = ShizukuShellExecutor.restoreBloatPackage(pkg, preferences)
            EngineActionResult(
                success = res.success,
                summary = if (res.success) "Restored $pkg for user 0" else "Failed to restore $pkg",
                dozeStatusLabel = preferences.getDozeStatusLabel()
            )
        }

    suspend fun cleanSafeBloatware(
        items: List<DebloatAppItem>,
        hasAlternativeKeyboard: Boolean
    ): EngineActionResult = withContext(Dispatchers.IO) {
        var count = 0
        for (item in items) {
            if (item.isRemoved) continue
            if (item.category == DebloatCategory.KEYBOARDS && !hasAlternativeKeyboard) continue
            if (ShizukuShellExecutor.removeBloatPackage(item.packageName, preferences).success) {
                count++
            }
        }
        EngineActionResult(
            success = count > 0,
            summary = if (count > 0) "Cleaned $count CN bloatware packages" else "No additional safe packages to clean",
            dozeStatusLabel = preferences.getDozeStatusLabel()
        )
    }

    suspend fun recleanSavedBloatware(
        items: List<DebloatAppItem>,
        savedPackages: Set<String>,
        hasAlternativeKeyboard: Boolean
    ): Pair<EngineActionResult, List<String>> = withContext(Dispatchers.IO) {
        val targetItems = items.filter { it.packageName in savedPackages && !it.isRemoved }
        val cleaned = mutableListOf<String>()
        for (item in targetItems) {
            if (item.category == DebloatCategory.KEYBOARDS && !hasAlternativeKeyboard) {
                continue
            }
            if (ShizukuShellExecutor.removeBloatPackage(item.packageName, preferences).success) {
                cleaned.add(item.packageName)
            }
        }
        val result = EngineActionResult(
            success = cleaned.isNotEmpty(),
            summary = if (cleaned.isNotEmpty()) {
                "Re-cleaned ${cleaned.size} saved bloatware packages"
            } else {
                "All saved bloatware packages are already cleaned"
            },
            dozeStatusLabel = preferences.getDozeStatusLabel()
        )
        result to cleaned
    }

    suspend fun restoreAllBloatware(items: List<DebloatAppItem>): EngineActionResult =
        withContext(Dispatchers.IO) {
            var count = 0
            for (item in items) {
                if (!item.isRemoved) continue
                if (ShizukuShellExecutor.restoreBloatPackage(item.packageName, preferences).success) {
                    count++
                }
            }
            EngineActionResult(
                success = count > 0,
                summary = if (count > 0) "Restored $count CN packages" else "No removed packages to restore",
                dozeStatusLabel = preferences.getDozeStatusLabel()
            )
        }

    private fun syncHeartbeatAndSleepServices(config: PushEngineConfig) {
        if (!config.isActive) {
            HyperPushService.stop(appContext)
            HeartbeatReceiver.cancelNextHeartbeat(appContext)
            SleepScheduleReceiver.cancelAlarms(appContext)
            return
        }

        if (preferences.isSleepScheduleEnabled()) {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        } else {
            SleepScheduleReceiver.cancelAlarms(appContext)
        }

        val needsHeartbeat = config.mode == PushMode.NORMAL || config.heartbeatPing4m
        if (needsHeartbeat) {
            HyperPushService.start(appContext)
            HeartbeatReceiver.scheduleNextHeartbeat(appContext)
        } else {
            HyperPushService.stop(appContext)
            HeartbeatReceiver.cancelNextHeartbeat(appContext)
        }
    }
}
