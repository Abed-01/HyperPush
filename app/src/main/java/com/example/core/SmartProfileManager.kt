package com.example.core

import com.example.data.HyperPushPreferences

enum class SmartProfile(
    val id: String,
    val displayName: String
) {
    DAILY("daily", "Daily"),
    ULTRA_PUSH("ultra", "Ultra Push"),
    ECO("eco", "Eco");

    companion object {
        const val CUSTOM_ID = "custom"

        fun fromId(id: String?): SmartProfile? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Applies 1-tap preset profiles (Daily, Ultra Push, Eco) cleanly without modifying the user's
 * Protected Apps or China-to-Global per-feature app pickers.
 */
object SmartProfileManager {

    fun applyProfile(
        profile: SmartProfile,
        preferences: HyperPushPreferences,
        currentMode: PushMode
    ) {
        when (profile) {
            SmartProfile.DAILY -> {
                preferences.setDozeModeType(HyperPushPreferences.DOZE_MODE_DEEP_ONLY)
                preferences.setDisableDeepDoze(true)
                preferences.setGoogleFcmLock(true)
                preferences.setSleepScheduleEnabled(true)
                preferences.setSleepStartHour(2)
                preferences.setSleepEndHour(7)
                preferences.setLowBatteryPauseEnabled(true)
                preferences.setLowBatteryThreshold(15)
                preferences.setHeartbeatIntervalMinutes(8)
                // Automatic heartbeat: active in Normal mode; redundant Shizuku heartbeat OFF
                preferences.setHeartbeatPing4m(currentMode == PushMode.NORMAL)
                preferences.setWifiAlwaysOnEnabled(true)
                preferences.setRamTuningEnabled(false)
            }

            SmartProfile.ULTRA_PUSH -> {
                preferences.setDozeModeType(HyperPushPreferences.DOZE_MODE_ALL)
                preferences.setDisableDeepDoze(true)
                preferences.setGoogleFcmLock(true)
                preferences.setSleepScheduleEnabled(false)
                preferences.setSleepingNow(false)
                preferences.setLowBatteryPauseEnabled(false)
                preferences.setLowBatteryPaused(false)
                preferences.setHeartbeatIntervalMinutes(4)
                preferences.setHeartbeatPing4m(true)
                preferences.setWifiAlwaysOnEnabled(true)
                preferences.setRamTuningEnabled(true)
                preferences.setCallWakeFixEnabled(true)
            }

            SmartProfile.ECO -> {
                preferences.setDozeModeType(HyperPushPreferences.DOZE_MODE_DEEP_ONLY)
                preferences.setDisableDeepDoze(true)
                preferences.setGoogleFcmLock(true)
                preferences.setSleepScheduleEnabled(true)
                preferences.setSleepStartHour(1)
                preferences.setSleepEndHour(7)
                preferences.setLowBatteryPauseEnabled(true)
                preferences.setLowBatteryThreshold(20)
                preferences.setHeartbeatIntervalMinutes(14)
                preferences.setHeartbeatPing4m(false)
                preferences.setWifiAlwaysOnEnabled(false)
                preferences.setRamTuningEnabled(false)
            }
        }
        preferences.setActiveProfileId(profile.id)
    }
}
