package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.core.PushMode
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class EngineCommandLog(
    val timestampMs: Long,
    val command: String,
    val success: Boolean,
    val detail: String
)

data class DailyDeliveryStat(
    val dayLabel: String,
    val score: Float,
    val hasData: Boolean,
    val isToday: Boolean
)

enum class HourlyUptimeState(val code: Int) {
    NONE(0),
    ACTIVE(1),
    PAUSED(2),
    ERROR(3);

    companion object {
        fun fromCode(code: Int): HourlyUptimeState =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

data class HourlyUptimeSlot(
    val hour: Int,
    val state: HourlyUptimeState = HourlyUptimeState.NONE,
    val avgMs: Long? = null,
    val sampleCount: Int = 0
)

class HyperPushPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    // Theme & Master Engine State
    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)
    fun setDarkTheme(dark: Boolean) = prefs.edit().putBoolean(KEY_DARK_THEME, dark).apply()

    fun isEngineActive(): Boolean = prefs.getBoolean(KEY_ENGINE_ACTIVE, true)
    fun isEngineEnabled(): Boolean = isEngineActive()
    fun setEngineActive(active: Boolean) {
        prefs.edit().putBoolean(KEY_ENGINE_ACTIVE, active).apply()
        if (!active) {
            recordHourlyUptime(HourlyUptimeState.PAUSED)
        }
    }
    fun setEngineEnabled(enabled: Boolean) = setEngineActive(enabled)

    fun getPushMode(): PushMode {
        val raw = prefs.getString(KEY_PUSH_MODE, PushMode.SHIZUKU.name) ?: PushMode.SHIZUKU.name
        return runCatching { PushMode.valueOf(raw) }.getOrDefault(PushMode.SHIZUKU)
    }

    fun setPushMode(mode: PushMode) {
        prefs.edit().putString(KEY_PUSH_MODE, mode.name).apply()
    }

    // Core Engine Switches
    fun isDisableDeepDoze(): Boolean = prefs.getBoolean(KEY_DISABLE_DEEP_DOZE, true)
    fun setDisableDeepDoze(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_DISABLE_DEEP_DOZE, enabled).apply()

    fun isGoogleFcmLock(): Boolean = prefs.getBoolean(KEY_GOOGLE_FCM_LOCK, true)
    fun setGoogleFcmLock(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_GOOGLE_FCM_LOCK, enabled).apply()

    fun isHeartbeatPing4m(): Boolean = prefs.getBoolean(KEY_HEARTBEAT_PING_4M, false)
    fun setHeartbeatPing4m(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_HEARTBEAT_PING_4M, enabled).apply()

    fun getHeartbeatIntervalMinutes(): Int =
        prefs.getInt(KEY_HEARTBEAT_INTERVAL_MIN, DEFAULT_HEARTBEAT_INTERVAL_MINUTES)
            .coerceIn(MIN_HEARTBEAT_INTERVAL_MINUTES, MAX_HEARTBEAT_INTERVAL_MINUTES)

    fun setHeartbeatIntervalMinutes(minutes: Int) {
        prefs.edit()
            .putInt(
                KEY_HEARTBEAT_INTERVAL_MIN,
                minutes.coerceIn(MIN_HEARTBEAT_INTERVAL_MINUTES, MAX_HEARTBEAT_INTERVAL_MINUTES)
            )
            .apply()
    }

    fun getDozeModeType(): String =
        prefs.getString(KEY_DOZE_MODE_TYPE, DOZE_MODE_DEEP_ONLY) ?: DOZE_MODE_DEEP_ONLY

    fun setDozeModeType(modeType: String) {
        val normalized = if (modeType == DOZE_MODE_ALL) DOZE_MODE_ALL else DOZE_MODE_DEEP_ONLY
        prefs.edit().putString(KEY_DOZE_MODE_TYPE, normalized).apply()
    }

    // Protected Packages (supports userId:packageName format via AppTargetKey)
    fun getProtectedPackages(): Set<String> {
        val raw = prefs.getStringSet(KEY_PROTECTED_PACKAGES, null) ?: DEFAULT_PROTECTED_PACKAGES
        return raw.map { AppTargetKey.normalize(it) }.toSet()
    }

    fun setProtectedPackages(packages: Set<String>) {
        val normalized = packages.map { AppTargetKey.normalize(it) }.toSet()
        prefs.edit().putStringSet(KEY_PROTECTED_PACKAGES, normalized).apply()
    }

    fun getProtectedApps(): Set<String> = getProtectedPackages()
    fun setProtectedApps(keys: Set<String>) = setProtectedPackages(keys)

    fun addProtectedPackage(pkg: String, userId: Int = AppTargetKey.USER_PRIMARY) {
        val targetKey = AppTargetKey.of(pkg, userId)
        val updatedProtected = getProtectedPackages().toMutableSet().apply { add(targetKey) }
        setProtectedPackages(updatedProtected)
        val updatedAntiFreeze = getAntiFreezeApps().toMutableSet().apply { add(targetKey) }
        setAntiFreezeApps(updatedAntiFreeze)
        if (!isPreventAppFreezeEnabled()) {
            setPreventAppFreezeEnabled(true)
        }
    }

    // PowerKeeper legacy flag (kept for backward compatibility in ShizukuShellExecutor)
    fun isPowerKeeperDisabled(): Boolean = prefs.getBoolean(KEY_POWERKEEPER_DISABLED, false)
    fun setPowerKeeperDisabled(disabled: Boolean) =
        prefs.edit().putBoolean(KEY_POWERKEEPER_DISABLED, disabled).apply()

    // China-to-Global Toggles
    fun isDownloadGuardEnabled(): Boolean = prefs.getBoolean(KEY_DOWNLOAD_GUARD, false)
    fun setDownloadGuardEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_DOWNLOAD_GUARD, enabled).apply()

    fun isCallWakeFixEnabled(): Boolean = prefs.getBoolean(KEY_CALL_WAKE_FIX, false)
    fun setCallWakeFixEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_CALL_WAKE_FIX, enabled).apply()

    fun isPreventAppFreezeEnabled(): Boolean = prefs.getBoolean(KEY_PREVENT_APP_FREEZE, false)
    fun setPreventAppFreezeEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_PREVENT_APP_FREEZE, enabled).apply()

    fun isCloudBackupSyncEnabled(): Boolean = prefs.getBoolean(KEY_CLOUD_BACKUP_SYNC, false)
    fun setCloudBackupSyncEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_CLOUD_BACKUP_SYNC, enabled).apply()

    fun isGboardInPasswordsEnabled(): Boolean = prefs.getBoolean(KEY_GBOARD_IN_PASSWORDS, false)
    fun setGboardInPasswordsEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_GBOARD_IN_PASSWORDS, enabled).apply()

    fun isSmsOtpAutoFillEnabled(): Boolean = prefs.getBoolean(KEY_SMS_OTP_AUTOFILL, false)
    fun setSmsOtpAutoFillEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_SMS_OTP_AUTOFILL, enabled).apply()

    fun isContactsSyncGuardEnabled(): Boolean = prefs.getBoolean(KEY_CONTACTS_SYNC_GUARD, false)
    fun setContactsSyncGuardEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_CONTACTS_SYNC_GUARD, enabled).apply()

    // [DEMO 4] Silence Chinese Spam
    fun isSilenceCnSpamEnabled(): Boolean = prefs.getBoolean(KEY_SILENCE_CN_SPAM, false)
    fun setSilenceCnSpamEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_SILENCE_CN_SPAM, enabled).apply()

    // [DEMO 7] Fix Link Hijack
    fun isFixLinkHijackEnabled(): Boolean = prefs.getBoolean(KEY_FIX_LINK_HIJACK, false)
    fun setFixLinkHijackEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_FIX_LINK_HIJACK, enabled).apply()

    // Battery & Engine Toggles
    fun isWifiAlwaysOnEnabled(): Boolean = prefs.getBoolean(KEY_WIFI_ALWAYS_ON, false)
    fun setWifiAlwaysOnEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_WIFI_ALWAYS_ON, enabled).apply()

    fun isRamTuningEnabled(): Boolean = prefs.getBoolean(KEY_RAM_TUNING, false)
    fun setRamTuningEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_RAM_TUNING, enabled).apply()

    fun isAutoReapplyOnShizuku(): Boolean = prefs.getBoolean(KEY_AUTO_REAPPLY_SHIZUKU, true)
    fun setAutoReapplyOnShizuku(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_AUTO_REAPPLY_SHIZUKU, enabled).apply()

    fun isDisableAppStandbyEnabled(): Boolean = prefs.getBoolean(KEY_DISABLE_APP_STANDBY, false)
    fun setDisableAppStandbyEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_DISABLE_APP_STANDBY, enabled).apply()

    fun isBypassPhantomKillerEnabled(): Boolean = prefs.getBoolean(KEY_BYPASS_PHANTOM_KILLER, false)
    fun setBypassPhantomKillerEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_BYPASS_PHANTOM_KILLER, enabled).apply()

    fun isIdleScanGuardEnabled(): Boolean = prefs.getBoolean(KEY_IDLE_SCAN_GUARD, false)
    fun setIdleScanGuardEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_IDLE_SCAN_GUARD, enabled).apply()

    // Night Doze Sleep Schedule & Low-Battery Guard
    fun isSleepScheduleEnabled(): Boolean = prefs.getBoolean(KEY_SLEEP_SCHEDULE_ENABLED, false)
    fun setSleepScheduleEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_SLEEP_SCHEDULE_ENABLED, enabled).apply()

    fun getSleepStartHour(): Int =
        prefs.getInt(KEY_SLEEP_START_HOUR, DEFAULT_SLEEP_START_HOUR).coerceIn(0, 23)

    fun setSleepStartHour(hour: Int) =
        prefs.edit().putInt(KEY_SLEEP_START_HOUR, hour.coerceIn(0, 23)).apply()

    fun getSleepEndHour(): Int =
        prefs.getInt(KEY_SLEEP_END_HOUR, DEFAULT_SLEEP_END_HOUR).coerceIn(0, 23)

    fun setSleepEndHour(hour: Int) =
        prefs.edit().putInt(KEY_SLEEP_END_HOUR, hour.coerceIn(0, 23)).apply()

    fun isSleepingNow(): Boolean = prefs.getBoolean(KEY_SLEEPING_NOW, false)
    fun setSleepingNow(sleeping: Boolean) {
        prefs.edit().putBoolean(KEY_SLEEPING_NOW, sleeping).apply()
        if (sleeping) {
            recordHourlyUptime(HourlyUptimeState.PAUSED)
        }
    }

    fun isLowBatteryPauseEnabled(): Boolean = prefs.getBoolean(KEY_LOW_BATTERY_PAUSE, true)
    fun setLowBatteryPauseEnabled(enabled: Boolean) =
        prefs.edit().putBoolean(KEY_LOW_BATTERY_PAUSE, enabled).apply()

    fun isPauseOnLowBattery(): Boolean = isLowBatteryPauseEnabled()

    fun isLowBatteryPaused(): Boolean = prefs.getBoolean(KEY_LOW_BATTERY_PAUSED_NOW, false)
    fun setLowBatteryPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_LOW_BATTERY_PAUSED_NOW, paused).apply()
        if (paused) {
            recordHourlyUptime(HourlyUptimeState.PAUSED)
        }
    }

    fun isThermalPaused(): Boolean = prefs.getBoolean(KEY_THERMAL_PAUSED, false)
    fun setThermalPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_THERMAL_PAUSED, paused).apply()
        if (paused) {
            recordHourlyUptime(HourlyUptimeState.PAUSED)
        }
    }

    fun isDndPaused(): Boolean = prefs.getBoolean(KEY_DND_PAUSED, false)
    fun setDndPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_DND_PAUSED, paused).apply()
        if (paused) {
            recordHourlyUptime(HourlyUptimeState.PAUSED)
        }
    }

    fun wasShizukuReady(): Boolean = prefs.getBoolean(KEY_SHIZUKU_WAS_READY, false)
    fun setShizukuWasReady(ready: Boolean) =
        prefs.edit().putBoolean(KEY_SHIZUKU_WAS_READY, ready).apply()

    fun isShizukuDropNotified(): Boolean = prefs.getBoolean(KEY_SHIZUKU_DROP_NOTIFIED, false)
    fun setShizukuDropNotified(notified: Boolean) =
        prefs.edit().putBoolean(KEY_SHIZUKU_DROP_NOTIFIED, notified).apply()

    fun getUnlockBurstPromptedPackages(): Set<String> =
        prefs.getStringSet(KEY_UNLOCK_BURST_PROMPTED_PKGS, emptySet())?.toSet() ?: emptySet()

    fun markUnlockBurstPrompted(pkg: String) {
        val updated = getUnlockBurstPromptedPackages().toMutableSet().apply { add(pkg) }
        prefs.edit().putStringSet(KEY_UNLOCK_BURST_PROMPTED_PKGS, updated).apply()
    }

    fun getLowBatteryThreshold(): Int =
        prefs.getInt(KEY_LOW_BATTERY_THRESHOLD, DEFAULT_LOW_BATTERY_THRESHOLD).coerceIn(5, 50)

    fun setLowBatteryThreshold(threshold: Int) =
        prefs.edit().putInt(KEY_LOW_BATTERY_THRESHOLD, threshold.coerceIn(5, 50)).apply()

    // Scoped App Sets & Seeding Flags
    fun isDownloadGuardSeeded(): Boolean = prefs.getBoolean(KEY_DOWNLOAD_GUARD_SEEDED, false)
    fun getDownloadGuardApps(): Set<String> =
        (prefs.getStringSet(KEY_DOWNLOAD_GUARD_APPS, emptySet()) ?: emptySet())
            .map { AppTargetKey.normalize(it) }.toSet()

    fun setDownloadGuardApps(keys: Set<String>) {
        prefs.edit()
            .putBoolean(KEY_DOWNLOAD_GUARD_SEEDED, true)
            .putStringSet(KEY_DOWNLOAD_GUARD_APPS, keys.map { AppTargetKey.normalize(it) }.toSet())
            .apply()
    }

    fun getCallWakeApps(): Set<String> =
        (prefs.getStringSet(KEY_CALL_WAKE_APPS, emptySet()) ?: emptySet())
            .map { AppTargetKey.normalize(it) }.toSet()

    fun setCallWakeApps(keys: Set<String>) {
        prefs.edit()
            .putStringSet(KEY_CALL_WAKE_APPS, keys.map { AppTargetKey.normalize(it) }.toSet())
            .apply()
    }

    fun getAntiFreezeApps(): Set<String> =
        (prefs.getStringSet(KEY_ANTI_FREEZE_APPS, emptySet()) ?: emptySet())
            .map { AppTargetKey.normalize(it) }.toSet()

    fun setAntiFreezeApps(keys: Set<String>) {
        prefs.edit()
            .putStringSet(KEY_ANTI_FREEZE_APPS, keys.map { AppTargetKey.normalize(it) }.toSet())
            .apply()
    }

    fun isCloudBackupSeeded(): Boolean = prefs.getBoolean(KEY_CLOUD_BACKUP_SEEDED, false)
    fun getCloudBackupApps(): Set<String> =
        (prefs.getStringSet(KEY_CLOUD_BACKUP_APPS, emptySet()) ?: emptySet())
            .map { AppTargetKey.normalize(it) }.toSet()

    fun setCloudBackupApps(keys: Set<String>) {
        prefs.edit()
            .putBoolean(KEY_CLOUD_BACKUP_SEEDED, true)
            .putStringSet(KEY_CLOUD_BACKUP_APPS, keys.map { AppTargetKey.normalize(it) }.toSet())
            .apply()
    }

    fun isContactsGuardSeeded(): Boolean = prefs.getBoolean(KEY_CONTACTS_GUARD_SEEDED, false)
    fun getContactsGuardApps(): Set<String> =
        (prefs.getStringSet(KEY_CONTACTS_GUARD_APPS, emptySet()) ?: emptySet())
            .map { AppTargetKey.normalize(it) }.toSet()

    fun setContactsGuardApps(keys: Set<String>) {
        prefs.edit()
            .putBoolean(KEY_CONTACTS_GUARD_SEEDED, true)
            .putStringSet(KEY_CONTACTS_GUARD_APPS, keys.map { AppTargetKey.normalize(it) }.toSet())
            .apply()
    }

    // Debloater Saved Packages & Smart Profiles
    fun getSavedCleanedBloatPackages(): Set<String> =
        prefs.getStringSet(KEY_SAVED_CLEANED_BLOAT, emptySet())?.toSet() ?: emptySet()

    fun addSavedCleanedBloatPackages(packages: Collection<String>) {
        val updated = getSavedCleanedBloatPackages().toMutableSet().apply { addAll(packages) }
        prefs.edit().putStringSet(KEY_SAVED_CLEANED_BLOAT, updated).apply()
    }

    fun removeSavedCleanedBloatPackage(pkg: String) {
        val updated = getSavedCleanedBloatPackages().toMutableSet().apply { remove(pkg) }
        prefs.edit().putStringSet(KEY_SAVED_CLEANED_BLOAT, updated).apply()
    }

    fun clearSavedCleanedBloatPackages() {
        prefs.edit().putStringSet(KEY_SAVED_CLEANED_BLOAT, emptySet()).apply()
    }

    fun getActiveProfileId(): String =
        prefs.getString(KEY_ACTIVE_PROFILE_ID, DEFAULT_ACTIVE_PROFILE) ?: DEFAULT_ACTIVE_PROFILE

    fun setActiveProfileId(profileId: String) =
        prefs.edit().putString(KEY_ACTIVE_PROFILE_ID, profileId).apply()

    fun getDismissedSuggestedPackages(): Set<String> =
        prefs.getStringSet(KEY_DISMISSED_SUGGESTIONS, emptySet())?.toSet() ?: emptySet()

    fun addDismissedSuggestedPackage(pkg: String) {
        val updated = getDismissedSuggestedPackages().toMutableSet().apply { add(pkg) }
        prefs.edit().putStringSet(KEY_DISMISSED_SUGGESTIONS, updated).apply()
    }

    fun getSkippedUpdateVersion(): String? = prefs.getString(KEY_SKIPPED_UPDATE_VERSION, null)
    fun setSkippedUpdateVersion(version: String) =
        prefs.edit().putString(KEY_SKIPPED_UPDATE_VERSION, version).apply()

    fun getLastNotifiedUpdateTag(): String? =
        prefs.getString(KEY_LAST_NOTIFIED_UPDATE_TAG, null)
            ?: prefs.getString(KEY_LAST_NOTIFIED_UPDATE_VERSION, null)

    fun setLastNotifiedUpdateTag(tag: String) =
        prefs.edit()
            .putString(KEY_LAST_NOTIFIED_UPDATE_TAG, tag)
            .putString(KEY_LAST_NOTIFIED_UPDATE_VERSION, tag)
            .apply()

    fun getLastNotifiedUpdateVersion(): String? = getLastNotifiedUpdateTag()

    fun setLastNotifiedUpdateVersion(version: String) = setLastNotifiedUpdateTag(version)

    // Telemetry, Pings, Latency & Screen-Off Push Counter
    fun getTotalPingsToday(): Int {
        ensureTodayCounterReset()
        return prefs.getInt(KEY_TOTAL_PINGS_TODAY, 0)
    }

    fun getLastPingTimestamp(): Long = prefs.getLong(KEY_LAST_PING_TIMESTAMP, 0L)

    fun getDozeStatusLabel(): String =
        prefs.getString(KEY_DOZE_STATUS, "DEEP OFF") ?: "DEEP OFF"

    fun setDozeStatusLabel(label: String) =
        prefs.edit().putString(KEY_DOZE_STATUS, label).apply()

    fun hasMeasuredFcmLatency(): Boolean = prefs.getBoolean(KEY_HAS_MEASURED_LATENCY, false)

    fun getLastFcmLatencyMs(): Long? {
        if (!hasMeasuredFcmLatency()) return null
        val v = prefs.getLong(KEY_LAST_FCM_LATENCY_MS, -1L)
        return if (v >= 0L) v else null
    }

    fun setLastFcmLatencyMs(latencyMs: Long?) {
        prefs.edit()
            .putBoolean(KEY_HAS_MEASURED_LATENCY, true)
            .putLong(KEY_LAST_FCM_LATENCY_MS, latencyMs ?: -1L)
            .apply()
        val uptimeState = when {
            isSleepingNow() || isLowBatteryPaused() || isThermalPaused() || isDndPaused() || !isEngineActive() ->
                HourlyUptimeState.PAUSED
            latencyMs != null && latencyMs >= 0L -> HourlyUptimeState.ACTIVE
            else -> HourlyUptimeState.ERROR
        }
        recordHourlyUptime(state = uptimeState, latencyMs = latencyMs)
    }

    fun getLastLatencyMs(): Long = prefs.getLong(KEY_LAST_FCM_LATENCY_MS, -1L)
    fun isLastSocketReachable(): Boolean = getLastFcmLatencyMs() != null

    fun getLastFcmPort(): Int = prefs.getInt(KEY_LAST_FCM_PORT, 5228)
    fun setLastFcmPort(port: Int) = prefs.edit().putInt(KEY_LAST_FCM_PORT, port).apply()

    fun recordHeartbeatProbe(epochMs: Long, latencyMs: Long, reachable: Boolean, port: Int = 5228) {
        ensureTodayCounterReset()
        val nextCount = prefs.getInt(KEY_TOTAL_PINGS_TODAY, 0) + 1
        prefs.edit()
            .putInt(KEY_TOTAL_PINGS_TODAY, nextCount)
            .putLong(KEY_LAST_PING_TIMESTAMP, epochMs)
            .putBoolean(KEY_HAS_MEASURED_LATENCY, true)
            .putLong(KEY_LAST_FCM_LATENCY_MS, if (reachable) latencyMs else -1L)
            .putInt(KEY_LAST_FCM_PORT, port)
            .apply()
        recordHourlyUptime(
            state = if (reachable) HourlyUptimeState.ACTIVE else HourlyUptimeState.ERROR,
            latencyMs = if (reachable) latencyMs else null,
            nowMs = epochMs
        )
        recordTelemetryCycle(success = reachable, nowMs = epochMs)
    }

    fun getConsecutive5228Timeouts(): Int =
        prefs.getInt(KEY_CONSECUTIVE_5228_TIMEOUTS, 0).coerceAtLeast(0)

    fun incrementConsecutive5228Timeouts(): Int {
        val next = getConsecutive5228Timeouts() + 1
        prefs.edit().putInt(KEY_CONSECUTIVE_5228_TIMEOUTS, next).apply()
        return next
    }

    fun resetConsecutive5228Timeouts() {
        if (prefs.getInt(KEY_CONSECUTIVE_5228_TIMEOUTS, 0) != 0) {
            prefs.edit().putInt(KEY_CONSECUTIVE_5228_TIMEOUTS, 0).apply()
        }
    }

    fun getLastGmsExitCheckMs(): Long = prefs.getLong(KEY_LAST_GMS_EXIT_CHECK_MS, 0L)
    fun setLastGmsExitCheckMs(timestampMs: Long) =
        prefs.edit().putLong(KEY_LAST_GMS_EXIT_CHECK_MS, timestampMs).apply()

    fun getLastGmsExitTimestampMs(): Long = prefs.getLong(KEY_LAST_GMS_EXIT_TS, 0L)
    fun setLastGmsExitTimestampMs(timestampMs: Long) =
        prefs.edit().putLong(KEY_LAST_GMS_EXIT_TS, timestampMs).apply()

    fun getLastDailyHealDate(): String? = prefs.getString(KEY_LAST_DAILY_HEAL_DATE, null)
    fun setLastDailyHealDate(dateKey: String) =
        prefs.edit().putString(KEY_LAST_DAILY_HEAL_DATE, dateKey).apply()

    fun getScreenOffPushCountToday(): Int {
        ensureTodayCounterReset()
        return prefs.getInt(KEY_SCREEN_OFF_PUSH_COUNT_TODAY, 0)
    }

    fun incrementScreenOffPushCountToday(): Int {
        ensureTodayCounterReset()
        val next = prefs.getInt(KEY_SCREEN_OFF_PUSH_COUNT_TODAY, 0) + 1
        prefs.edit().putInt(KEY_SCREEN_OFF_PUSH_COUNT_TODAY, next).apply()
        return next
    }

    private fun ensureTodayCounterReset() {
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val savedDay = prefs.getString(KEY_COUNTER_DATE, null)
        if (savedDay != todayKey) {
            prefs.edit()
                .putString(KEY_COUNTER_DATE, todayKey)
                .putInt(KEY_TOTAL_PINGS_TODAY, 0)
                .putInt(KEY_SCREEN_OFF_PUSH_COUNT_TODAY, 0)
                .apply()
        }
    }

    // Command Logs (LIVE CONSOLE)
    fun getRecentCommandLogs(): List<EngineCommandLog> = synchronized(PREF_JSON_LOCK) {
        val raw = prefs.getString(KEY_COMMAND_LOGS, null) ?: return@synchronized emptyList()
        runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        EngineCommandLog(
                            timestampMs = obj.optLong("ts", 0L),
                            command = obj.optString("cmd", ""),
                            success = obj.optBoolean("ok", true),
                            detail = obj.optString("dt", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun appendCommandLog(log: EngineCommandLog) = synchronized(PREF_JSON_LOCK) {
        val current = getRecentCommandLogs().toMutableList()
        current.add(0, log)
        val trimmed = current.take(MAX_COMMAND_LOGS)
        val arr = JSONArray()
        for (entry in trimmed) {
            arr.put(
                JSONObject().apply {
                    put("ts", entry.timestampMs)
                    put("cmd", entry.command)
                    put("ok", entry.success)
                    put("dt", entry.detail)
                }
            )
        }
        prefs.edit().putString(KEY_COMMAND_LOGS, arr.toString()).apply()
    }

    // Pulse Cycles & 7-Day Delivery Telemetry
    fun getRecentPulseCycles(): List<Float> = synchronized(PREF_JSON_LOCK) {
        val raw = prefs.getString(KEY_PULSE_CYCLES, null) ?: return@synchronized List(7) { 0.94f }
        runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.optDouble(i, 0.94).toFloat().coerceIn(0.15f, 1.0f))
                }
            }.takeLast(7).ifEmpty { List(7) { 0.94f } }
        }.getOrDefault(List(7) { 0.94f })
    }

    fun recordTelemetryCycle(success: Boolean, nowMs: Long = System.currentTimeMillis()) = synchronized(PREF_JSON_LOCK) {
        ensureTodayCounterReset()
        val currentPulses = getRecentPulseCycles().toMutableList()
        currentPulses.add(if (success) 0.98f else 0.35f)
        val trimmedPulses = currentPulses.takeLast(7)
        val pulseArr = JSONArray()
        trimmedPulses.forEach { pulseArr.put(it.toDouble()) }

        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
        val dayTotalKey = "day_total_$dateKey"
        val dayOkKey = "day_ok_$dateKey"
        val total = prefs.getInt(dayTotalKey, 0) + 1
        val ok = prefs.getInt(dayOkKey, 0) + if (success) 1 else 0

        prefs.edit()
            .putString(KEY_PULSE_CYCLES, pulseArr.toString())
            .putInt(dayTotalKey, total)
            .putInt(dayOkKey, ok)
            .putLong(KEY_LAST_PING_TIMESTAMP, nowMs)
            .putLong(KEY_TELEMETRY_UPDATED, nowMs)
            .apply()
    }

    fun getLast7DaysDelivery(): List<DailyDeliveryStat> {
        val cal = Calendar.getInstance()
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val result = mutableListOf<DailyDeliveryStat>()

        val snapshots = (6 downTo 0).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            Triple(offset == 0, dayFmt.format(c.time).take(1).uppercase(Locale.US), keyFmt.format(c.time))
        }

        for ((isToday, label, dateKey) in snapshots) {
            val total = prefs.getInt("day_total_$dateKey", 0)
            val ok = prefs.getInt("day_ok_$dateKey", 0)
            val hasData = total > 0
            val score = if (hasData) {
                (ok.toFloat() / total.toFloat()).coerceIn(0.15f, 1.0f)
            } else if (isToday && isEngineActive()) {
                0.95f
            } else {
                0.0f
            }
            result.add(
                DailyDeliveryStat(
                    dayLabel = label,
                    score = score,
                    hasData = hasData || (isToday && isEngineActive()),
                    isToday = isToday
                )
            )
        }
        return result
    }

    // 24-Hour Uptime Strip Bucket Summary (hour 0..23 -> state + avgMs)
    fun getHourlyUptime24h(nowMs: Long = System.currentTimeMillis()): List<HourlyUptimeSlot> =
        synchronized(PREF_JSON_LOCK) {
            val raw = prefs.getString(KEY_UPTIME_24H_JSON, null)
            val byHour = HashMap<Int, HourlyUptimeSlot>(24)
            if (!raw.isNullOrBlank()) {
                runCatching {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val hour = obj.optInt("h", -1)
                        if (hour !in 0..23) continue
                        val ts = obj.optLong("ts", 0L)
                        if (ts <= 0L || (nowMs - ts) > 24L * 3_600_000L) continue
                        val state = HourlyUptimeState.fromCode(obj.optInt("st", 0))
                        val cnt = obj.optInt("cnt", 0).coerceAtLeast(0)
                        val sum = obj.optLong("sum", 0L).coerceAtLeast(0L)
                        val avg = if (cnt > 0) sum / cnt else null
                        byHour[hour] = HourlyUptimeSlot(
                            hour = hour,
                            state = state,
                            avgMs = avg,
                            sampleCount = cnt
                        )
                    }
                }
            }
            (0..23).map { hour ->
                byHour[hour] ?: HourlyUptimeSlot(hour = hour, state = HourlyUptimeState.NONE)
            }
        }

    fun recordHourlyUptime(
        state: HourlyUptimeState,
        latencyMs: Long? = null,
        nowMs: Long = System.currentTimeMillis()
    ) = synchronized(PREF_JSON_LOCK) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
        val raw = prefs.getString(KEY_UPTIME_24H_JSON, null)
        val map = LinkedHashMap<Int, JSONObject>(24)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val h = obj.optInt("h", -1)
                    val ts = obj.optLong("ts", 0L)
                    if (h in 0..23 && ts > 0L && (nowMs - ts) <= 24L * 3_600_000L) {
                        map[h] = obj
                    }
                }
            }
        }

        val existing = map[hour]
        val isStaleSameHour = existing == null || (nowMs - existing.optLong("ts", 0L)) > 2L * 3_600_000L
        var sum = if (isStaleSameHour) 0L else existing!!.optLong("sum", 0L).coerceAtLeast(0L)
        var cnt = if (isStaleSameHour) 0 else existing!!.optInt("cnt", 0).coerceAtLeast(0)

        if (latencyMs != null && latencyMs >= 0L) {
            sum += latencyMs
            cnt += 1
        }

        val updated = JSONObject().apply {
            put("h", hour)
            put("st", state.code)
            put("sum", sum)
            put("cnt", cnt)
            put("ts", nowMs)
        }
        map[hour] = updated

        val outArr = JSONArray()
        for (h in 0..23) {
            map[h]?.let { outArr.put(it) }
        }
        prefs.edit().putString(KEY_UPTIME_24H_JSON, outArr.toString()).apply()
    }

    // JSON Backup Export / Import
    fun exportBackupJson(): String {
        val root = JSONObject().apply {
            put("version", 401)
            put(KEY_DARK_THEME, isDarkTheme())
            put(KEY_ENGINE_ACTIVE, isEngineActive())
            put(KEY_PUSH_MODE, getPushMode().name)
            put(KEY_DISABLE_DEEP_DOZE, isDisableDeepDoze())
            put(KEY_GOOGLE_FCM_LOCK, isGoogleFcmLock())
            put(KEY_HEARTBEAT_PING_4M, isHeartbeatPing4m())
            put(KEY_HEARTBEAT_INTERVAL_MIN, getHeartbeatIntervalMinutes())
            put(KEY_DOZE_MODE_TYPE, getDozeModeType())
            put(KEY_PROTECTED_PACKAGES, JSONArray(getProtectedPackages().toList()))
            put(KEY_DOWNLOAD_GUARD, isDownloadGuardEnabled())
            put(KEY_CALL_WAKE_FIX, isCallWakeFixEnabled())
            put(KEY_PREVENT_APP_FREEZE, isPreventAppFreezeEnabled())
            put(KEY_CLOUD_BACKUP_SYNC, isCloudBackupSyncEnabled())
            put(KEY_GBOARD_IN_PASSWORDS, isGboardInPasswordsEnabled())
            put(KEY_SMS_OTP_AUTOFILL, isSmsOtpAutoFillEnabled())
            put(KEY_CONTACTS_SYNC_GUARD, isContactsSyncGuardEnabled())
            put(KEY_SILENCE_CN_SPAM, isSilenceCnSpamEnabled())
            put(KEY_FIX_LINK_HIJACK, isFixLinkHijackEnabled())
            put(KEY_AUTO_REAPPLY_SHIZUKU, isAutoReapplyOnShizuku())
            put(KEY_DISABLE_APP_STANDBY, isDisableAppStandbyEnabled())
            put(KEY_BYPASS_PHANTOM_KILLER, isBypassPhantomKillerEnabled())
            put(KEY_IDLE_SCAN_GUARD, isIdleScanGuardEnabled())
            put(KEY_SLEEP_SCHEDULE_ENABLED, isSleepScheduleEnabled())
            put(KEY_SLEEP_START_HOUR, getSleepStartHour())
            put(KEY_SLEEP_END_HOUR, getSleepEndHour())
            put(KEY_LOW_BATTERY_PAUSE, isLowBatteryPauseEnabled())
        }
        return root.toString(2)
    }

    fun importBackupJson(rawJson: String): Boolean {
        return runCatching {
            val root = JSONObject(rawJson)
            setDarkTheme(root.optBoolean(KEY_DARK_THEME, isDarkTheme()))
            setEngineActive(root.optBoolean(KEY_ENGINE_ACTIVE, isEngineActive()))
            val modeStr = root.optString(KEY_PUSH_MODE, getPushMode().name)
            setPushMode(runCatching { PushMode.valueOf(modeStr) }.getOrDefault(PushMode.SHIZUKU))
            setDisableDeepDoze(root.optBoolean(KEY_DISABLE_DEEP_DOZE, isDisableDeepDoze()))
            setGoogleFcmLock(root.optBoolean(KEY_GOOGLE_FCM_LOCK, isGoogleFcmLock()))
            setHeartbeatPing4m(root.optBoolean(KEY_HEARTBEAT_PING_4M, isHeartbeatPing4m()))
            setHeartbeatIntervalMinutes(root.optInt(KEY_HEARTBEAT_INTERVAL_MIN, getHeartbeatIntervalMinutes()))
            setDozeModeType(root.optString(KEY_DOZE_MODE_TYPE, getDozeModeType()))

            root.optJSONArray(KEY_PROTECTED_PACKAGES)?.let { arr ->
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) set.add(AppTargetKey.normalize(v))
                }
                setProtectedPackages(set)
            }

            setDownloadGuardEnabled(root.optBoolean(KEY_DOWNLOAD_GUARD, isDownloadGuardEnabled()))
            setCallWakeFixEnabled(root.optBoolean(KEY_CALL_WAKE_FIX, isCallWakeFixEnabled()))
            setPreventAppFreezeEnabled(root.optBoolean(KEY_PREVENT_APP_FREEZE, isPreventAppFreezeEnabled()))
            setCloudBackupSyncEnabled(root.optBoolean(KEY_CLOUD_BACKUP_SYNC, isCloudBackupSyncEnabled()))
            setGboardInPasswordsEnabled(root.optBoolean(KEY_GBOARD_IN_PASSWORDS, isGboardInPasswordsEnabled()))
            setSmsOtpAutoFillEnabled(root.optBoolean(KEY_SMS_OTP_AUTOFILL, isSmsOtpAutoFillEnabled()))
            setContactsSyncGuardEnabled(root.optBoolean(KEY_CONTACTS_SYNC_GUARD, isContactsSyncGuardEnabled()))
            setSilenceCnSpamEnabled(root.optBoolean(KEY_SILENCE_CN_SPAM, isSilenceCnSpamEnabled()))
            setFixLinkHijackEnabled(root.optBoolean(KEY_FIX_LINK_HIJACK, isFixLinkHijackEnabled()))
            setAutoReapplyOnShizuku(root.optBoolean(KEY_AUTO_REAPPLY_SHIZUKU, isAutoReapplyOnShizuku()))
            setDisableAppStandbyEnabled(root.optBoolean(KEY_DISABLE_APP_STANDBY, isDisableAppStandbyEnabled()))
            setBypassPhantomKillerEnabled(root.optBoolean(KEY_BYPASS_PHANTOM_KILLER, isBypassPhantomKillerEnabled()))
            setIdleScanGuardEnabled(root.optBoolean(KEY_IDLE_SCAN_GUARD, isIdleScanGuardEnabled()))
            setSleepScheduleEnabled(root.optBoolean(KEY_SLEEP_SCHEDULE_ENABLED, isSleepScheduleEnabled()))
            setSleepStartHour(root.optInt(KEY_SLEEP_START_HOUR, getSleepStartHour()))
            setSleepEndHour(root.optInt(KEY_SLEEP_END_HOUR, getSleepEndHour()))
            setLowBatteryPauseEnabled(root.optBoolean(KEY_LOW_BATTERY_PAUSE, isLowBatteryPauseEnabled()))
            true
        }.getOrDefault(false)
    }

    companion object {
        private val PREF_JSON_LOCK = Any()
        private const val PREFS_NAME = "hyperpush_v4_prefs"
        private const val MAX_COMMAND_LOGS = 40

        const val KEY_DARK_THEME = "dark_theme"
        const val KEY_ENGINE_ACTIVE = "engine_active"
        const val KEY_PUSH_MODE = "push_mode"
        const val KEY_DISABLE_DEEP_DOZE = "disable_deep_doze"
        const val KEY_GOOGLE_FCM_LOCK = "google_fcm_lock"
        const val KEY_HEARTBEAT_PING_4M = "heartbeat_ping_4m"
        const val KEY_HEARTBEAT_INTERVAL_MIN = "heartbeat_interval_min"
        const val KEY_DOZE_MODE_TYPE = "doze_mode_type"
        const val KEY_PROTECTED_PACKAGES = "protected_packages"
        const val KEY_POWERKEEPER_DISABLED = "powerkeeper_disabled"

        const val KEY_TOTAL_PINGS_TODAY = "total_pings_today"
        const val KEY_LAST_PING_TIMESTAMP = "last_ping_timestamp"
        const val KEY_DOZE_STATUS = "doze_status"
        const val KEY_COMMAND_LOGS = "command_logs"
        const val KEY_PULSE_CYCLES = "pulse_cycles"
        const val KEY_TELEMETRY_UPDATED = "telemetry_updated"
        const val KEY_HAS_MEASURED_LATENCY = "has_measured_latency"
        const val KEY_LAST_FCM_LATENCY_MS = "last_fcm_latency_ms"
        const val KEY_LAST_FCM_PORT = "last_fcm_port"
        const val KEY_SCREEN_OFF_PUSH_COUNT_TODAY = "screen_off_push_count_today"
        const val KEY_UPTIME_24H_JSON = "uptime_24h_json"
        const val KEY_CONSECUTIVE_5228_TIMEOUTS = "consecutive_5228_timeouts"
        const val KEY_LAST_GMS_EXIT_CHECK_MS = "last_gms_exit_check_ms"
        const val KEY_LAST_GMS_EXIT_TS = "last_gms_exit_ts"
        const val KEY_LAST_DAILY_HEAL_DATE = "last_daily_heal_date"
        private const val KEY_COUNTER_DATE = "counter_date_yyyy_mm_dd"

        const val KEY_DOWNLOAD_GUARD = "download_guard_enabled"
        const val KEY_CALL_WAKE_FIX = "call_wake_fix_enabled"
        const val KEY_PREVENT_APP_FREEZE = "prevent_app_freeze_enabled"
        const val KEY_CLOUD_BACKUP_SYNC = "cloud_backup_sync_enabled"
        const val KEY_GBOARD_IN_PASSWORDS = "gboard_in_passwords_enabled"
        const val KEY_SMS_OTP_AUTOFILL = "sms_otp_autofill_enabled"
        const val KEY_CONTACTS_SYNC_GUARD = "contacts_sync_guard_enabled"

        // [DEMO 4] Silence Chinese Spam preference key
        const val KEY_SILENCE_CN_SPAM = "silence_cn_spam_enabled"

        // [DEMO 7] Fix Link Hijack preference key
        const val KEY_FIX_LINK_HIJACK = "fix_link_hijack_enabled"

        const val KEY_WIFI_ALWAYS_ON = "wifi_always_on_enabled"
        const val KEY_RAM_TUNING = "ram_tuning_enabled"
        const val KEY_AUTO_REAPPLY_SHIZUKU = "auto_reapply_shizuku"
        const val KEY_DISABLE_APP_STANDBY = "disable_app_standby_enabled"
        const val KEY_BYPASS_PHANTOM_KILLER = "bypass_phantom_killer_enabled"
        const val KEY_IDLE_SCAN_GUARD = "idle_scan_guard_enabled"

        const val KEY_SLEEP_SCHEDULE_ENABLED = "sleep_schedule_enabled"
        const val KEY_SLEEP_START_HOUR = "sleep_start_hour"
        const val KEY_SLEEP_END_HOUR = "sleep_end_hour"
        const val KEY_SLEEPING_NOW = "sleeping_now"
        const val KEY_LOW_BATTERY_PAUSE = "low_battery_pause_enabled"
        const val KEY_LOW_BATTERY_PAUSED_NOW = "low_battery_paused_now"
        const val KEY_LOW_BATTERY_THRESHOLD = "low_battery_threshold"
        const val KEY_THERMAL_PAUSED = "thermal_paused"
        const val KEY_DND_PAUSED = "dnd_paused"
        const val KEY_SHIZUKU_WAS_READY = "shizuku_was_ready"
        const val KEY_SHIZUKU_DROP_NOTIFIED = "shizuku_drop_notified"
        const val KEY_LAST_NOTIFIED_UPDATE_TAG = "last_notified_update_tag"
        private const val KEY_UNLOCK_BURST_PROMPTED_PKGS = "unlock_burst_prompted_pkgs"

        private const val KEY_DOWNLOAD_GUARD_SEEDED = "download_guard_seeded"
        private const val KEY_DOWNLOAD_GUARD_APPS = "download_guard_apps"
        private const val KEY_CALL_WAKE_APPS = "call_wake_apps"
        private const val KEY_ANTI_FREEZE_APPS = "anti_freeze_apps"
        private const val KEY_CLOUD_BACKUP_SEEDED = "cloud_backup_seeded"
        private const val KEY_CLOUD_BACKUP_APPS = "cloud_backup_apps"
        private const val KEY_CONTACTS_GUARD_SEEDED = "contacts_guard_seeded"
        private const val KEY_CONTACTS_GUARD_APPS = "contacts_guard_apps"

        private const val KEY_SAVED_CLEANED_BLOAT = "saved_cleaned_bloat_packages"
        private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
        private const val KEY_DISMISSED_SUGGESTIONS = "dismissed_suggested_packages"
        private const val KEY_SKIPPED_UPDATE_VERSION = "skipped_update_version"
        private const val KEY_LAST_NOTIFIED_UPDATE_VERSION = "last_notified_update_version"

        const val DOZE_MODE_DEEP_ONLY = "DEEP_ONLY"
        const val DOZE_MODE_ALL = "ALL"

        const val DEFAULT_SLEEP_START_HOUR = 0
        const val DEFAULT_SLEEP_END_HOUR = 7

        const val MIN_HEARTBEAT_INTERVAL_MINUTES = 4
        const val MAX_HEARTBEAT_INTERVAL_MINUTES = 16
        const val DEFAULT_HEARTBEAT_INTERVAL_MINUTES = 5

        const val DEFAULT_LOW_BATTERY_THRESHOLD = 15
        const val DEFAULT_ACTIVE_PROFILE = "daily"

        private val DEFAULT_PROTECTED_PACKAGES = setOf(
            "0:com.whatsapp",
            "0:org.telegram.messenger",
            "0:com.discord",
            "0:com.google.android.gm"
        )
    }
}
