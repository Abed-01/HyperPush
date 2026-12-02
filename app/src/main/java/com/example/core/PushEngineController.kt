package com.example.core

import android.util.Log

enum class PushMode {
    SHIZUKU,
    NORMAL
}

data class PushEngineConfig(
    val isActive: Boolean,
    val mode: PushMode,
    val disableDeepDoze: Boolean,
    val googleFcmLock: Boolean,
    val heartbeatPing4m: Boolean,
    val protectedPackages: Set<String>
)

/**
 * Clean engine orchestration controller with isolated execution hooks ready for privileged
 * Shizuku shell / service integration in Step 3.
 */
class PushEngineController {

    companion object {
        private const val TAG = "PushEngineController"
    }

    private var lastAppliedConfig: PushEngineConfig? = null

    fun applyEngineConfig(config: PushEngineConfig) {
        lastAppliedConfig = config
        if (!config.isActive) {
            pauseEngine()
            return
        }

        val useShizuku = config.mode == PushMode.SHIZUKU
        toggleDeepDozeBypass(config.disableDeepDoze, useShizuku)
        toggleGoogleFcmLock(config.googleFcmLock, useShizuku)
        toggleHeartbeatPing(config.heartbeatPing4m)
        applyAppGuardRules(config.protectedPackages, config.mode)
    }

    fun pauseEngine() {
        Log.d(TAG, "Push engine paused; releasing active keep-alive hooks.")
    }

    fun applyAppGuardRules(packages: Set<String>, mode: PushMode): Int {
        val useShizuku = mode == PushMode.SHIZUKU
        packages.forEach { pkg ->
            setAppStandbyBucketActive(pkg, useShizuku)
        }
        Log.d(TAG, "Applied guard rules to ${packages.size} apps via mode=$mode")
        return packages.size
    }

    fun setAppStandbyBucketActive(packageName: String, useShizuku: Boolean) {
        Log.d(
            TAG,
            "Hook[setAppStandbyBucketActive] pkg=$packageName useShizuku=$useShizuku"
        )
    }

    fun toggleDeepDozeBypass(enabled: Boolean, useShizuku: Boolean) {
        Log.d(TAG, "Hook[toggleDeepDozeBypass] enabled=$enabled useShizuku=$useShizuku")
    }

    fun toggleGoogleFcmLock(enabled: Boolean, useShizuku: Boolean) {
        Log.d(TAG, "Hook[toggleGoogleFcmLock] enabled=$enabled useShizuku=$useShizuku")
    }

    fun toggleHeartbeatPing(enabled: Boolean) {
        Log.d(TAG, "Hook[toggleHeartbeatPing] enabled=$enabled intervalMin=4")
    }

    fun getLastAppliedConfig(): PushEngineConfig? = lastAppliedConfig
}
