package com.example.core

import com.example.data.HyperPushPreferences

enum class SmartProfile(
    val id: String,
    val title: String
) {
    DAILY("daily", "Daily"),
    ULTRA_PUSH("ultra", "Ultra Push"),
    ECO("eco", "Eco");

    val displayName: String
        get() = title
}

/**
 * Applies 1-tap preset profiles (Daily, Ultra Push, Eco) cleanly without modifying the user's
 * Protected Apps or China-to-Global per-feature app pickers.
 */
object SmartProfileManager {

    const val CUSTOM_ID = "custom"
    val ALL_PROFILES: List<SmartProfile> = SmartProfile.entries

    fun profileById(id: String?): SmartProfile? =
        SmartProfile.entries.firstOrNull { it.id == id }

    fun detectMatchingProfileId(
        heartbeatPing4m: Boolean,
        heartbeatIntervalMinutes: Int,
        dozeModeType: String,
        sleepScheduleEnabled: Boolean,
        lowBatteryPauseEnabled: Boolean
    ): String {
        return when {
            heartbeatPing4m &&
                heartbeatIntervalMinutes == 4 &&
                dozeModeType == HyperPushPreferences.DOZE_MODE_ALL &&
                !sleepScheduleEnabled &&
                !lowBatteryPauseEnabled -> SmartProfile.ULTRA_PUSH.id

            !heartbeatPing4m &&
                heartbeatIntervalMinutes == 14 &&
                dozeModeType == HyperPushPreferences.DOZE_MODE_DEEP_ONLY &&
                sleepScheduleEnabled &&
                lowBatteryPauseEnabled -> SmartProfile.ECO.id

            heartbeatIntervalMinutes == 8 &&
                dozeModeType == HyperPushPreferences.DOZE_MODE_DEEP_ONLY &&
                lowBatteryPauseEnabled -> SmartProfile.DAILY.id

            else -> CUSTOM_ID
        }
    }

    fun applyPresetToPreferences(
        profile: SmartProfile,
        preferences: HyperPushPreferences,
        currentMode: PushMode
    ) {
        when (profile) {
            SmartProfile.DAILY -> {
                preferences.setDisableDeepDoze(true)
                preferences.setDozeModeType(HyperPushPreferences.DOZE_MODE_DEEP_ONLY)
                preferences.setGoogleFcmLock(true)
                preferences.setSleepScheduleEnabled(true)
                preferences.setSleepStartHour(2)
                preferences.setSleepEndHour(7)
                preferences.setLowBatteryPauseEnabled(true)
                preferences.setHeartbeatIntervalMinutes(8)
                preferences.setHeartbeatPing4m(currentMode == PushMode.NORMAL)
            }

            SmartProfile.ULTRA_PUSH -> {
                preferences.setDisableDeepDoze(true)
                preferences.setDozeModeType(HyperPushPreferences.DOZE_MODE_ALL)
                preferences.setGoogleFcmLock(true)
                preferences.setSleepScheduleEnabled(false)
                preferences.setSleepingNow(false)
                preferences.setLowBatteryPauseEnabled(false)
                preferences.setHeartbeatIntervalMinutes(4)
                preferences.setHeartbeatPing4m(true)
            }

            SmartProfile.ECO -> {
                preferences.setDisableDeepDoze(true)
                preferences.setDozeModeType(HyperPushPreferences.DOZE_MODE_DEEP_ONLY)
                preferences.setGoogleFcmLock(true)
                preferences.setSleepScheduleEnabled(true)
                preferences.setSleepStartHour(1)
                preferences.setSleepEndHour(7)
                preferences.setLowBatteryPauseEnabled(true)
                preferences.setHeartbeatIntervalMinutes(14)
                preferences.setHeartbeatPing4m(false)
            }
        }
    }
}
