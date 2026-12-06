package com.example.core

import android.content.Context
import com.example.data.AppTargetKey
import com.example.data.DebloatAppItem
import com.example.data.DebloatCategory
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import com.example.service.CallWakeReapplyWorker
import com.example.service.HeartbeatReceiver
import com.example.service.HyperPushService
import com.example.service.SleepScheduleReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PushMode {
    SHIZUKU,
    NORMAL,
    MAX_PK_OFF;

    val isShizukuBacked: Boolean
        get() = this == SHIZUKU || this == MAX_PK_OFF
}

data class PushEngineConfig(
    val isActive: Boolean,
    val mode: PushMode,
    val disableDeepDoze: Boolean,
    val googleFcmLock: Boolean,
    val heartbeatPing4m: Boolean,
    val protectedPackages: Set<String>
)

data class EngineActionResult(
    val success: Boolean,
    val message: String
)

data class CallWakeActionResult(
    val actionResult: EngineActionResult,
    val blockedAppKeys: Set<String> = emptySet(),
    val miuiLockScreenGranted: Boolean = false
)

/**
 * Coordinates the real Shizuku privileged shell executor (including PowerKeeper, CN Debloater,
 * and per-feature China-to-Global rules) and the Normal Mode keep-alive + FCM heartbeat service.
 */
class PushEngineController(context: Context) {

    private val appContext = context.applicationContext
    private val preferences = HyperPushPreferences(appContext)

    suspend fun applyEngineConfig(
        config: PushEngineConfig,
        wasPowerKeeperMode: Boolean = false
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!config.isActive) {
            preferences.setSleepingNow(false)
            preferences.setLowBatteryPaused(false)
            HyperPushService.stop(appContext)
            if (ShizukuShellExecutor.isShizukuReady()) {
                val pkWasDisabled = wasPowerKeeperMode ||
                    ShizukuShellExecutor.isPowerKeeperDisabled(preferences)
                var pkRestored = false
                if (pkWasDisabled) {
                    val enableRes = ShizukuShellExecutor.enablePowerKeeper(preferences)
                    pkRestored = enableRes.success
                }
                ShizukuShellExecutor.enableDoze(preferences)
                return@withContext EngineActionResult(
                    success = true,
                    message = if (pkRestored) {
                        "PowerKeeper restored"
                    } else {
                        "HyperPush paused • Doze restored"
                    }
                )
            }
            return@withContext EngineActionResult(
                success = true,
                message = "HyperPush paused"
            )
        }

        preferences.setSleepingNow(false)
        preferences.setLowBatteryPaused(false)
        if (preferences.isSleepScheduleEnabled()) {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        }

        val autoEnableHeartbeat = config.mode == PushMode.MAX_PK_OFF
        if (autoEnableHeartbeat && !config.heartbeatPing4m) {
            preferences.setHeartbeatPing4m(true)
        }
        val effectiveHeartbeat = config.heartbeatPing4m || autoEnableHeartbeat
        val needsKeepAliveService = config.mode == PushMode.NORMAL || effectiveHeartbeat
        if (needsKeepAliveService) {
            HyperPushService.start(appContext)
        } else {
            HyperPushService.stop(appContext)
        }

        return@withContext when (config.mode) {
            PushMode.SHIZUKU -> {
                var pkRestored = false
                if (ShizukuShellExecutor.isShizukuReady()) {
                    val pkWasDisabled = wasPowerKeeperMode ||
                        ShizukuShellExecutor.isPowerKeeperDisabled(preferences)
                    if (pkWasDisabled) {
                        val restoreRes = ShizukuShellExecutor.enablePowerKeeper(preferences)
                        pkRestored = restoreRes.success
                    }
                }

                val batch = ShizukuShellExecutor.applyAllProtections(
                    context = appContext,
                    packages = config.protectedPackages,
                    disableDoze = config.disableDeepDoze,
                    lockGms = config.googleFcmLock
                )
                if (config.heartbeatPing4m) {
                    HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
                }

                EngineActionResult(
                    success = batch.allSucceeded,
                    message = if (pkRestored) "PowerKeeper restored" else batch.summary
                )
            }

            PushMode.NORMAL -> {
                var pkRestored = false
                if (ShizukuShellExecutor.isShizukuReady()) {
                    val pkWasDisabled = wasPowerKeeperMode ||
                        ShizukuShellExecutor.isPowerKeeperDisabled(preferences)
                    if (pkWasDisabled) {
                        val restoreRes = ShizukuShellExecutor.enablePowerKeeper(preferences)
                        pkRestored = restoreRes.success
                    }
                }
                HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
                EngineActionResult(
                    success = true,
                    message = if (pkRestored) {
                        "PowerKeeper restored"
                    } else {
                        "Normal Keep-Alive active • FCM heartbeat sent"
                    }
                )
            }

            PushMode.MAX_PK_OFF -> {
                if (!preferences.isHeartbeatPing4m()) {
                    preferences.setHeartbeatPing4m(true)
                }
                HyperPushService.start(appContext)
                val batch = ShizukuShellExecutor.applyAllProtections(
                    context = appContext,
                    packages = config.protectedPackages,
                    disableDoze = config.disableDeepDoze,
                    lockGms = config.googleFcmLock
                )
                val pkResult = ShizukuShellExecutor.disablePowerKeeper(preferences)
                HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
                val intervalMin = preferences.getHeartbeatIntervalMinutes()
                val summary = if (pkResult.success) {
                    "PowerKeeper OFF • Heartbeat ${intervalMin}m ON • ${batch.summary}"
                } else {
                    pkResult.error.ifBlank { "Failed to disable PowerKeeper" }
                }
                EngineActionResult(
                    success = batch.allSucceeded && pkResult.success,
                    message = summary
                )
            }
        }
    }

    suspend fun applyDeepDozeToggle(
        enabled: Boolean,
        isEngineActive: Boolean,
        mode: PushMode
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!isEngineActive || !mode.isShizukuBacked) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "Doze blocker saved" else "Doze default saved"
            )
        }
        val res = if (enabled) {
            ShizukuShellExecutor.disableDoze(preferences)
        } else {
            ShizukuShellExecutor.enableDoze(preferences)
        }
        if (res.success) {
            val modeLabel = if (preferences.getDozeModeType() == HyperPushPreferences.DOZE_MODE_ALL) {
                "All Doze"
            } else {
                "Deep Doze"
            }
            EngineActionResult(
                success = true,
                message = if (enabled) "$modeLabel disabled" else "Doze restored"
            )
        } else {
            EngineActionResult(
                success = false,
                message = res.error.ifBlank { "Shizuku command failed" }
            )
        }
    }

    suspend fun applyDozeModeChange(
        isEngineActive: Boolean,
        mode: PushMode,
        dozeBlockerEnabled: Boolean
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val label = if (preferences.getDozeModeType() == HyperPushPreferences.DOZE_MODE_ALL) {
            "All Doze"
        } else {
            "Deep Only"
        }
        if (!isEngineActive || !mode.isShizukuBacked || !dozeBlockerEnabled) {
            return@withContext EngineActionResult(
                success = true,
                message = "Doze mode set to $label"
            )
        }
        if (preferences.getDozeModeType() == HyperPushPreferences.DOZE_MODE_DEEP_ONLY) {
            ShizukuShellExecutor.exec("dumpsys deviceidle enable light", preferences, recordLog = false)
        }
        val res = ShizukuShellExecutor.disableDoze(preferences)
        EngineActionResult(
            success = res.success,
            message = if (res.success) {
                "Doze mode applied ($label)"
            } else {
                res.error.ifBlank { "Shizuku command failed" }
            }
        )
    }

    suspend fun applyHeartbeatIntervalChange(
        intervalMinutes: Int,
        isEngineActive: Boolean,
        mode: PushMode,
        heartbeatEnabled: Boolean
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val keepAliveActive = isEngineActive &&
            (mode == PushMode.NORMAL || mode == PushMode.MAX_PK_OFF || heartbeatEnabled)
        if (keepAliveActive) {
            HyperPushService.scheduleNextHeartbeatAlarm(appContext)
        }
        EngineActionResult(
            success = true,
            message = "Heartbeat interval set to ${intervalMinutes}m"
        )
    }

    suspend fun applyGoogleFcmLockToggle(
        enabled: Boolean,
        isEngineActive: Boolean,
        mode: PushMode
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!isEngineActive || !mode.isShizukuBacked) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "Google FCM Lock saved" else "Google FCM Lock disabled"
            )
        }
        if (!enabled) {
            return@withContext EngineActionResult(
                success = true,
                message = "Google FCM priority lock disabled"
            )
        }
        val results = ShizukuShellExecutor.lockGms(appContext, preferences)
        val ok = results.all { it.success }
        EngineActionResult(
            success = ok,
            message = if (ok) {
                "Google Push stack (GMS/GSF/Play) locked"
            } else {
                results.firstOrNull { !it.success }?.error?.ifBlank { "GMS lock failed" }
                    ?: "GMS lock failed"
            }
        )
    }

    suspend fun applyHeartbeatToggle(
        enabled: Boolean,
        isEngineActive: Boolean,
        mode: PushMode
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val interval = preferences.getHeartbeatIntervalMinutes()
        if (!isEngineActive) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "Heartbeat ${interval}m enabled for next start" else "Heartbeat disabled"
            )
        }
        val keepAliveNeeded = mode == PushMode.NORMAL || mode == PushMode.MAX_PK_OFF || enabled
        if (keepAliveNeeded) {
            HyperPushService.start(appContext)
        } else {
            HyperPushService.stop(appContext)
        }

        if (enabled) {
            HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
            EngineActionResult(
                success = true,
                message = "Heartbeat ${interval}m active • FCM ping sent"
            )
        } else {
            EngineActionResult(
                success = true,
                message = when (mode) {
                    PushMode.NORMAL -> "Normal Mode keep-alive stays active"
                    PushMode.MAX_PK_OFF -> "Max (PK Off) keep-alive stays active"
                    PushMode.SHIZUKU -> "Heartbeat stopped"
                }
            )
        }
    }

    suspend fun applyAppProtectionChange(
        appKey: String,
        protect: Boolean,
        isEngineActive: Boolean,
        mode: PushMode,
        remainingProtectedKeys: Set<String> = emptySet()
    ): EngineActionResult = withContext(Dispatchers.IO) {
        val (userId, packageName) = AppTargetKey.parse(appKey)
        val isDual = userId == AppTargetKey.USER_DUAL

        if (!isEngineActive || !mode.isShizukuBacked) {
            return@withContext EngineActionResult(
                success = true,
                message = if (protect) {
                    if (isDual) "Added Dual App to protected list" else "Added to protected list"
                } else {
                    if (isDual) "Removed Dual App from protected list" else "Removed from protected list"
                }
            )
        }
        if (protect) {
            val results = ShizukuShellExecutor.protectApp(
                context = appContext,
                pkg = packageName,
                userId = userId,
                preferences = preferences
            )
            val ok = results.all { it.success }
            EngineActionResult(
                success = ok,
                message = if (ok) {
                    if (isDual) {
                        "Dual App (User 999) Push Protection locked"
                    } else {
                        "Deep Push Protection & NetPolicy locked"
                    }
                } else {
                    results.firstOrNull { !it.success }?.error?.ifBlank { "Shizuku not linked" }
                        ?: "Shizuku not linked"
                }
            )
        } else {
            val otherUserStillProtected = remainingProtectedKeys.any { key ->
                val (otherUserId, otherPkg) = AppTargetKey.parse(key)
                otherPkg == packageName && otherUserId != userId
            }
            val result = ShizukuShellExecutor.unprotectApp(
                context = appContext,
                pkg = packageName,
                userId = userId,
                preferences = preferences,
                keepDeviceIdleWhitelist = otherUserStillProtected
            )
            EngineActionResult(
                success = result.success,
                message = if (result.success) {
                    if (isDual) {
                        "Dual App (User 999) removed from protection"
                    } else {
                        "Removed from Doze & NetPolicy whitelist"
                    }
                } else {
                    result.error.ifBlank { "Shizuku not linked" }
                }
            )
        }
    }

    suspend fun applyAllProtectedApps(config: PushEngineConfig): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (config.mode.isShizukuBacked) {
                val batch = ShizukuShellExecutor.applyAllProtections(
                    context = appContext,
                    packages = config.protectedPackages,
                    disableDoze = config.disableDeepDoze,
                    lockGms = config.googleFcmLock
                )
                EngineActionResult(
                    success = batch.allSucceeded,
                    message = batch.summary
                )
            } else {
                if (config.isActive) {
                    HyperPushService.start(appContext)
                    HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
                }
                val count = config.protectedPackages.size
                EngineActionResult(
                    success = true,
                    message = "Saved $count protected ${if (count == 1) "app" else "apps"} (Normal Mode)"
                )
            }
        }

    suspend fun runDiagnosticsNow(config: PushEngineConfig): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (config.mode.isShizukuBacked) {
                val batch = ShizukuShellExecutor.applyAllProtections(
                    context = appContext,
                    packages = config.protectedPackages,
                    disableDoze = config.disableDeepDoze,
                    lockGms = config.googleFcmLock
                )
                val pkOk = if (config.mode == PushMode.MAX_PK_OFF) {
                    if (config.isActive) {
                        if (!preferences.isHeartbeatPing4m()) {
                            preferences.setHeartbeatPing4m(true)
                        }
                        HyperPushService.start(appContext)
                    }
                    ShizukuShellExecutor.disablePowerKeeper(preferences).success
                } else {
                    true
                }
                if (config.heartbeatPing4m || config.mode == PushMode.MAX_PK_OFF) {
                    HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
                }
                EngineActionResult(
                    success = batch.allSucceeded && pkOk,
                    message = if (config.mode == PushMode.MAX_PK_OFF && pkOk) {
                        "PowerKeeper OFF • ${batch.summary}"
                    } else {
                        batch.summary
                    }
                )
            } else {
                if (config.isActive) {
                    HyperPushService.start(appContext)
                }
                val (count, _) = HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
                if (ShizukuShellExecutor.isShizukuReady()) {
                    ShizukuShellExecutor.checkDozeStatus(preferences)
                    ShizukuShellExecutor.isPowerKeeperDisabled(preferences)
                }
                EngineActionResult(
                    success = true,
                    message = "Heartbeat ping #$count sent"
                )
            }
        }

    suspend fun restorePowerKeeperNow(): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(
                success = false,
                message = "Shizuku not linked — grant access first"
            )
        }
        val res = ShizukuShellExecutor.enablePowerKeeper(preferences)
        EngineActionResult(
            success = res.success,
            message = if (res.success) "PowerKeeper restored" else res.error.ifBlank { "Failed to restore PowerKeeper" }
        )
    }

    suspend fun refreshDozeStatusIfLinked(): String = withContext(Dispatchers.IO) {
        if (ShizukuShellExecutor.isShizukuReady()) {
            ShizukuShellExecutor.checkDozeStatus(preferences, recordLog = false)
        } else {
            preferences.getDozeStatusLabel()
        }
    }

    suspend fun refreshPowerKeeperStatus(): Boolean = withContext(Dispatchers.IO) {
        if (ShizukuShellExecutor.isShizukuReady()) {
            ShizukuShellExecutor.isPowerKeeperDisabled(preferences)
        } else {
            preferences.isPowerKeeperDisabled()
        }
    }

    suspend fun applyActiveState(wasPowerKeeperMode: Boolean = false): EngineActionResult {
        val config = PushEngineConfig(
            isActive = preferences.isEngineActive(),
            mode = preferences.getPushMode(),
            disableDeepDoze = preferences.isDisableDeepDoze(),
            googleFcmLock = preferences.isGoogleFcmLock(),
            heartbeatPing4m = preferences.isHeartbeatPing4m(),
            protectedPackages = preferences.getProtectedPackages()
        )
        val result = applyEngineConfig(
            config = config,
            wasPowerKeeperMode = wasPowerKeeperMode
        )
        if (config.isActive && !config.mode.isShizukuBacked && ShizukuShellExecutor.isShizukuReady()) {
            if (preferences.isDisableAppStandbyEnabled()) {
                ShizukuShellExecutor.applyDisableAppStandby(enabled = true, preferences = preferences)
            }
            if (preferences.isBypassPhantomKillerEnabled()) {
                ShizukuShellExecutor.applyBypassPhantomKiller(enabled = true, preferences = preferences)
            }
        }
        return result
    }

    suspend fun checkFcmSocketReachable(): Boolean =
        ShizukuShellExecutor.checkFcmSocketReachable(preferences)

    suspend fun applyDownloadGuardToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "Download Guard saved" else "Download Guard disabled"
            )
        }
        ShizukuShellExecutor.applyDownloadGuard(appContext, enabled, selectedAppKeys, preferences)
        EngineActionResult(
            success = true,
            message = if (enabled) "Download Guard applied (${selectedAppKeys.size} apps)" else "Download Guard removed"
        )
    }

    suspend fun applyCallWakeFixToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): CallWakeActionResult = withContext(Dispatchers.IO) {
        if (!enabled) {
            CallWakeReapplyWorker.cancelPeriodicReapply(appContext)
            if (ShizukuShellExecutor.isShizukuReady() && selectedAppKeys.isNotEmpty()) {
                ShizukuShellExecutor.applyCallWakeFix(false, selectedAppKeys, preferences)
            }
            return@withContext CallWakeActionResult(
                actionResult = EngineActionResult(
                    success = true,
                    message = if (ShizukuShellExecutor.isShizukuReady() && selectedAppKeys.isNotEmpty()) {
                        "Call Wake reset"
                    } else {
                        "Incoming Call Wake disabled"
                    }
                ),
                blockedAppKeys = emptySet(),
                miuiLockScreenGranted = false
            )
        }

        if (selectedAppKeys.isEmpty()) {
            CallWakeReapplyWorker.cancelPeriodicReapply(appContext)
            return@withContext CallWakeActionResult(
                actionResult = EngineActionResult(
                    success = true,
                    message = "Call Wake enabled — select apps to apply"
                ),
                blockedAppKeys = emptySet(),
                miuiLockScreenGranted = true
            )
        }

        CallWakeReapplyWorker.schedulePeriodicReapply(appContext)

        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext CallWakeActionResult(
                actionResult = EngineActionResult(
                    success = true,
                    message = "Tap Permissions ↗ if HyperOS blocks auto-grant"
                ),
                blockedAppKeys = selectedAppKeys,
                miuiLockScreenGranted = false
            )
        }

        val batch = ShizukuShellExecutor.applyCallWakeFix(true, selectedAppKeys, preferences)
        val blockedKeys = batch.perAppResults
            .filterValues { !it.miuiLockScreenGranted }
            .keys
            .toSet()

        if (batch.allMiuiLockScreenGranted) {
            CallWakeActionResult(
                actionResult = EngineActionResult(
                    success = true,
                    message = "Lock-screen call popup enabled automatically"
                ),
                blockedAppKeys = emptySet(),
                miuiLockScreenGranted = true
            )
        } else {
            CallWakeActionResult(
                actionResult = EngineActionResult(
                    success = true,
                    message = "Tap Permissions ↗ if HyperOS blocks auto-grant"
                ),
                blockedAppKeys = blockedKeys.ifEmpty { selectedAppKeys },
                miuiLockScreenGranted = false
            )
        }
    }

    suspend fun reapplyCallWakeSilently() = withContext(Dispatchers.IO) {
        val apps = preferences.getCallWakeApps()
        if (preferences.isCallWakeFixEnabled() && apps.isNotEmpty() && ShizukuShellExecutor.isShizukuReady()) {
            ShizukuShellExecutor.applyCallWakeFix(
                enabled = true,
                selectedAppKeys = apps,
                preferences = preferences,
                silentReapply = true
            )
        }
    }

    suspend fun applyAntiFreezeToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "Prevent App Freeze saved" else "Prevent App Freeze disabled"
            )
        }
        ShizukuShellExecutor.applyAntiFreeze(appContext, enabled, selectedAppKeys, preferences)
        EngineActionResult(
            success = true,
            message = if (enabled) {
                if (selectedAppKeys.isEmpty()) "Anti-Freeze ON — select apps to keep unfrozen"
                else "Anti-Freeze locked (${selectedAppKeys.size} apps)"
            } else {
                "Per-app Anti-Freeze cleared"
            }
        )
    }

    suspend fun applyCloudBackupToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "Photos & Drive Sync saved" else "Photos & Drive Sync disabled"
            )
        }
        ShizukuShellExecutor.applyCloudBackupSync(appContext, enabled, selectedAppKeys, preferences)
        EngineActionResult(
            success = true,
            message = if (enabled) "Cloud Backup Sync applied (${selectedAppKeys.size} apps)" else "Cloud Backup Sync cleared"
        )
    }

    suspend fun applyContactsSyncGuardToggle(
        enabled: Boolean,
        selectedAppKeys: Set<String>
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "On-Demand Contacts Guard saved" else "On-Demand Contacts Guard disabled"
            )
        }
        ShizukuShellExecutor.applyContactsSyncGuard(appContext, enabled, selectedAppKeys, preferences)
        EngineActionResult(
            success = true,
            message = if (enabled) "Contacts Sync Guard applied (${selectedAppKeys.size} apps)" else "Contacts Sync Guard removed"
        )
    }

    suspend fun applyGboardInPasswordsToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(
                    success = true,
                    message = if (enabled) "Gboard in Passwords saved" else "MIUI Secure Keyboard restored"
                )
            }
            val res = ShizukuShellExecutor.applyGboardInPasswords(enabled, preferences)
            EngineActionResult(
                success = res.success,
                message = if (res.success) {
                    if (enabled) "Gboard enabled in password fields" else "MIUI Secure Keyboard restored"
                } else {
                    res.error.ifBlank { "Shizuku command failed" }
                }
            )
        }

    suspend fun applySmsOtpAutoFillToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(
                    success = true,
                    message = if (enabled) "SMS OTP Auto-Fill saved" else "SMS OTP Auto-Fill reset"
                )
            }
            val res = ShizukuShellExecutor.applySmsOtpAutoFill(appContext, enabled, preferences)
            EngineActionResult(
                success = res.success,
                message = if (enabled) "SMS OTP Auto-Fill allowed" else "SMS OTP Auto-Fill reset"
            )
        }

    suspend fun applyWifiAlwaysOnToggle(
        enabled: Boolean,
        isEngineActive: Boolean,
        mode: PushMode
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!isEngineActive || !mode.isShizukuBacked || !ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "Wi-Fi Always-On saved" else "Wi-Fi Sleep Policy default saved"
            )
        }
        val res = ShizukuShellExecutor.applyWifiSleepPolicy(enabled, preferences)
        EngineActionResult(
            success = res.success,
            message = if (res.success) {
                if (enabled) "Wi-Fi sleep policy set to Always-On" else "Wi-Fi sleep policy restored"
            } else {
                res.error.ifBlank { "Shizuku command failed" }
            }
        )
    }

    suspend fun applyRamTuningToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(
                    success = true,
                    message = if (enabled) "RAM Killer Tuning (64 cached) saved" else "RAM Killer Tuning reset saved"
                )
            }
            val res = ShizukuShellExecutor.applyRamTuning(enabled, preferences)
            EngineActionResult(
                success = res.success,
                message = if (res.success) {
                    if (enabled) "Max cached processes set to 64" else "Max cached processes restored to default"
                } else {
                    res.error.ifBlank { "Shizuku command failed" }
                }
            )
        }

    suspend fun applyDisableAppStandbyToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(
                    success = true,
                    message = if (enabled) "Disable App Standby saved" else "App Standby default saved"
                )
            }
            val res = ShizukuShellExecutor.applyDisableAppStandby(enabled, preferences)
            EngineActionResult(
                success = res.success,
                message = if (res.success) {
                    if (enabled) "App Standby engine disabled" else "App Standby restored to default"
                } else {
                    res.error.ifBlank { "Shizuku command failed" }
                }
            )
        }

    suspend fun applyBypassPhantomKillerToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(
                    success = true,
                    message = if (enabled) "Bypass Phantom Killer saved" else "Phantom Killer default saved"
                )
            }
            val res = ShizukuShellExecutor.applyBypassPhantomKiller(enabled, preferences)
            EngineActionResult(
                success = res.success,
                message = if (res.success) {
                    if (enabled) "Phantom Process Killer bypassed" else "Phantom Process Killer restored"
                } else {
                    res.error.ifBlank { "Shizuku command failed" }
                }
            )
        }

    suspend fun removeBloatPackage(pkg: String): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(false, "Shizuku not linked — grant access first")
        }
        val res = ShizukuShellExecutor.removeBloatPackage(pkg, preferences)
        EngineActionResult(
            success = res.success,
            message = if (res.success) "Removed $pkg" else res.error.ifBlank { "Failed to remove $pkg" }
        )
    }

    suspend fun restoreBloatPackage(pkg: String): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(false, "Shizuku not linked — grant access first")
        }
        val res = ShizukuShellExecutor.restoreBloatPackage(pkg, preferences)
        EngineActionResult(
            success = res.success,
            message = if (res.success) "Restored $pkg" else res.error.ifBlank { "Failed to restore $pkg" }
        )
    }

    suspend fun cleanSafeBloatware(
        items: List<DebloatAppItem>,
        hasAlternativeKeyboard: Boolean
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(false, "Shizuku not linked — grant access first")
        }
        val targets = items.filter { item ->
            !item.isRemoved &&
                (item.category != DebloatCategory.KEYBOARDS || hasAlternativeKeyboard)
        }
        var removedCount = 0
        for (item in targets) {
            if (ShizukuShellExecutor.removeBloatPackage(item.packageName, preferences).success) {
                removedCount++
            }
        }
        EngineActionResult(
            success = true,
            message = if (removedCount > 0) "Cleaned $removedCount CN bloatware packages" else "All safe CN bloatware already cleaned"
        )
    }

    suspend fun restoreAllBloatware(items: List<DebloatAppItem>): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(false, "Shizuku not linked — grant access first")
            }
            val targets = items.filter { it.isRemoved }
            var restoredCount = 0
            for (item in targets) {
                if (ShizukuShellExecutor.restoreBloatPackage(item.packageName, preferences).success) {
                    restoredCount++
                }
            }
            EngineActionResult(
                success = true,
                message = if (restoredCount > 0) "Restored $restoredCount packages" else "No removed packages to restore"
            )
        }

    suspend fun recleanSavedBloatware(
        items: List<DebloatAppItem>,
        savedPackages: Set<String>,
        hasAlternativeKeyboard: Boolean
    ): Pair<EngineActionResult, Set<String>> = withContext(Dispatchers.IO) {
        if (!ShizukuShellExecutor.isShizukuReady()) {
            return@withContext EngineActionResult(false, "Shizuku not linked — grant access first") to emptySet()
        }
        val targets = items.filter { item ->
            !item.isRemoved &&
                item.packageName in savedPackages &&
                (item.category != DebloatCategory.KEYBOARDS || hasAlternativeKeyboard)
        }
        val cleaned = LinkedHashSet<String>()
        for (item in targets) {
            if (ShizukuShellExecutor.removeBloatPackage(item.packageName, preferences).success) {
                cleaned.add(item.packageName)
            }
        }
        val msg = if (cleaned.isNotEmpty()) {
            "Re-cleaned ${cleaned.size} saved bloatware ${if (cleaned.size == 1) "package" else "packages"}"
        } else {
            "No saved bloatware packages needed re-cleaning"
        }
        EngineActionResult(success = true, message = msg) to cleaned
    }

    suspend fun runPushDiagnostic(): PushDiagnosticResult =
        ShizukuShellExecutor.runPushDiagnostic(appContext, preferences)

    suspend fun fetchStandbyBuckets(packages: Set<String>): Map<String, String> =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady() || packages.isEmpty()) {
                return@withContext emptyMap()
            }
            val result = mutableMapOf<String, String>()
            for (rawKey in packages) {
                val (userId, pkg) = AppTargetKey.parse(rawKey)
                val bucket = ShizukuShellExecutor.getStandbyBucket(pkg, userId)
                result[rawKey] = bucket
            }
            result
        }

    suspend fun autoReapplyOnShizukuStart(): EngineActionResult = withContext(Dispatchers.IO) {
        val res = applyActiveState()
        preferences.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = "auto-reapply --shizuku-ready",
                success = res.success,
                detail = "Auto-reapplied on Shizuku start"
            )
        )
        EngineActionResult(
            success = res.success,
            message = "Auto-reapplied on Shizuku start"
        )
    }

    suspend fun triggerContactsSyncNow(): EngineActionResult = withContext(Dispatchers.IO) {
        ShizukuShellExecutor.triggerContactsSyncNow(appContext, preferences)
        EngineActionResult(
            success = true,
            message = "Contacts sync triggered"
        )
    }
}
