package com.example.core

import android.content.Context
import com.example.data.HyperPushPreferences
import com.example.service.HeartbeatReceiver
import com.example.service.HyperPushService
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

/**
 * Coordinates the real Shizuku privileged shell executor (including PowerKeeper controls)
 * and the Normal Mode foreground keep-alive + FCM heartbeat service.
 */
class PushEngineController(context: Context) {

    private val appContext = context.applicationContext
    private val preferences = HyperPushPreferences(appContext)

    suspend fun applyEngineConfig(
        config: PushEngineConfig,
        wasPowerKeeperMode: Boolean = false
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!config.isActive) {
            HyperPushService.stop(appContext)
            if (ShizukuShellExecutor.isShizukuReady()) {
                val pkWasDisabled = wasPowerKeeperMode ||
                    ShizukuShellExecutor.isPowerKeeperDisabled(preferences)
                var pkRestored = false
                if (pkWasDisabled) {
                    val enableRes = ShizukuShellExecutor.enablePowerKeeper(preferences)
                    pkRestored = enableRes.success
                }
                ShizukuShellExecutor.enableDeepDoze(preferences)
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

        val needsKeepAliveService = config.mode == PushMode.NORMAL || config.heartbeatPing4m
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

                val msg = if (pkRestored) {
                    "PowerKeeper restored"
                } else {
                    batch.summary
                }
                EngineActionResult(
                    success = batch.allSucceeded,
                    message = msg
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
                val batch = ShizukuShellExecutor.applyAllProtections(
                    context = appContext,
                    packages = config.protectedPackages,
                    disableDoze = config.disableDeepDoze,
                    lockGms = config.googleFcmLock
                )
                val pkResult = ShizukuShellExecutor.disablePowerKeeper(preferences)
                if (config.heartbeatPing4m) {
                    HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
                }
                val summary = if (pkResult.success) {
                    "PowerKeeper OFF • ${batch.summary}"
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
                message = if (enabled) "Deep Doze bypass saved" else "Deep Doze default saved"
            )
        }
        val res = if (enabled) {
            ShizukuShellExecutor.disableDeepDoze(preferences)
        } else {
            ShizukuShellExecutor.enableDeepDoze(preferences)
        }
        if (res.success) {
            EngineActionResult(
                success = true,
                message = if (enabled) "Deep Doze disabled" else "Deep Doze re-enabled"
            )
        } else {
            EngineActionResult(
                success = false,
                message = res.error.ifBlank { "Shizuku command failed" }
            )
        }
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
        val results = ShizukuShellExecutor.lockGoogleFcm(preferences)
        val ok = results.all { it.success }
        EngineActionResult(
            success = ok,
            message = if (ok) {
                "Google Play Services (FCM) locked"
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
        if (!isEngineActive) {
            return@withContext EngineActionResult(
                success = true,
                message = if (enabled) "Heartbeat 4m enabled for next start" else "Heartbeat 4m disabled"
            )
        }
        val keepAliveNeeded = mode == PushMode.NORMAL || enabled
        if (keepAliveNeeded) {
            HyperPushService.start(appContext)
        } else {
            HyperPushService.stop(appContext)
        }

        if (enabled) {
            HeartbeatReceiver.sendFcmHeartbeat(appContext, logToActivity = true)
            EngineActionResult(
                success = true,
                message = "Heartbeat 4m active • FCM ping sent"
            )
        } else {
            EngineActionResult(
                success = true,
                message = if (mode == PushMode.NORMAL) {
                    "Normal Mode keep-alive stays active"
                } else {
                    "Heartbeat 4m stopped"
                }
            )
        }
    }

    suspend fun applyAppProtectionChange(
        packageName: String,
        protect: Boolean,
        isEngineActive: Boolean,
        mode: PushMode
    ): EngineActionResult = withContext(Dispatchers.IO) {
        if (!isEngineActive || !mode.isShizukuBacked) {
            return@withContext EngineActionResult(
                success = true,
                message = if (protect) "Added to protected list" else "Removed from protected list"
            )
        }
        if (protect) {
            val results = ShizukuShellExecutor.protectApp(packageName, preferences)
            val ok = results.all { it.success }
            EngineActionResult(
                success = ok,
                message = if (ok) {
                    "Whitelisted & Active Bucket locked"
                } else {
                    results.firstOrNull { !it.success }?.error?.ifBlank { "Shizuku not linked" }
                        ?: "Shizuku not linked"
                }
            )
        } else {
            val result = ShizukuShellExecutor.unprotectApp(packageName, preferences)
            EngineActionResult(
                success = result.success,
                message = if (result.success) {
                    "Removed from Doze whitelist"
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
                    ShizukuShellExecutor.disablePowerKeeper(preferences).success
                } else {
                    true
                }
                if (config.heartbeatPing4m) {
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
        if (res.success) {
            EngineActionResult(
                success = true,
                message = "PowerKeeper restored"
            )
        } else {
            EngineActionResult(
                success = false,
                message = res.error.ifBlank { "Failed to restore PowerKeeper" }
            )
        }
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
}
