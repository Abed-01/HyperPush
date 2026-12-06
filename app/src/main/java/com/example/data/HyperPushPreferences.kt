package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.core.PushMode
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

data class EngineCommandLog(
    val timestampMs: Long,
    val command: String,
    val success: Boolean,
    val detail: String = ""
)

data class DailyDeliveryStat(
    val isoDate: String,
    val dayLabel: String,
    val okCount: Int,
    val totalCount: Int,
    val isToday: Boolean
) {
    val hasData: Boolean
        get() = totalCount > 0

    val score: Float
        get() = if (totalCount <= 0) 0f else (okCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}

class HyperPushPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    }

    fun isEngineActive(): Boolean = prefs.getBoolean(KEY_ENGINE_ACTIVE, false)

    fun isEngineEnabled(): Boolean = isEngineActive()

    fun setEngineActive(active: Boolean) {
        prefs.edit().putBoolean(KEY_ENGINE_ACTIVE, active).apply()
    }

    fun getPushMode(): PushMode {
        val raw = prefs.getString(KEY_PUSH_MODE, PushMode.SHIZUKU.name)
        return runCatching { PushMode.valueOf(raw ?: PushMode.SHIZUKU.name) }
            .getOrDefault(PushMode.SHIZUKU)
    }

    fun setPushMode(mode: PushMode) {
        prefs.edit().putString(KEY_PUSH_MODE, mode.name).apply()
    }

    fun isDisableDeepDoze(): Boolean = prefs.getBoolean(KEY_DISABLE_DEEP_DOZE, true)

    fun setDisableDeepDoze(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DISABLE_DEEP_DOZE, enabled).apply()
    }

    fun isGoogleFcmLock(): Boolean = prefs.getBoolean(KEY_GOOGLE_FCM_LOCK, true)

    fun setGoogleFcmLock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GOOGLE_FCM_LOCK, enabled).apply()
    }

    fun isHeartbeatPing4m(): Boolean = prefs.getBoolean(KEY_HEARTBEAT_PING_4M, false)

    fun setHeartbeatPing4m(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HEARTBEAT_PING_4M, enabled).apply()
    }

    fun getProtectedPackages(): Set<String> = readNormalizedKeySet(KEY_PROTECTED_PACKAGES)

    fun setProtectedPackages(packages: Set<String>) {
        writeNormalizedKeySet(KEY_PROTECTED_PACKAGES, packages)
    }

    fun getDismissedSuggestedPackages(): Set<String> {
        return prefs.getStringSet(KEY_DISMISSED_SUGGESTED_PACKAGES, emptySet())
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()
    }

    fun addDismissedSuggestedPackage(pkg: String) {
        val clean = pkg.trim()
        if (clean.isEmpty()) return
        val updated = HashSet(getDismissedSuggestedPackages()).apply { add(clean) }
        prefs.edit().putStringSet(KEY_DISMISSED_SUGGESTED_PACKAGES, updated).apply()
    }

    fun getSkippedUpdateVersion(): String? = prefs.getString(KEY_SKIPPED_UPDATE_VERSION, null)

    fun setSkippedUpdateVersion(version: String?) {
        prefs.edit().apply {
            if (version.isNullOrBlank()) {
                remove(KEY_SKIPPED_UPDATE_VERSION)
            } else {
                putString(KEY_SKIPPED_UPDATE_VERSION, version.trim())
            }
        }.apply()
    }

    fun getLastNotifiedUpdateVersion(): String? =
        prefs.getString(KEY_LAST_NOTIFIED_UPDATE_VERSION, null)

    fun setLastNotifiedUpdateVersion(version: String?) {
        prefs.edit().apply {
            if (version.isNullOrBlank()) {
                remove(KEY_LAST_NOTIFIED_UPDATE_VERSION)
            } else {
                putString(KEY_LAST_NOTIFIED_UPDATE_VERSION, version.trim())
            }
        }.apply()
    }

    // Zero-Lag Battery Default: Night Doze ON (1:00 AM -> 7:00 AM)
    fun isSleepScheduleEnabled(): Boolean = prefs.getBoolean(KEY_SLEEP_SCHEDULE_ENABLED, true)

    fun setSleepScheduleEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SLEEP_SCHEDULE_ENABLED, enabled).apply()
    }

    fun getSleepStartHour(): Int = prefs.getInt(KEY_SLEEP_START_HOUR, DEFAULT_SLEEP_START_HOUR).coerceIn(0, 23)

    fun setSleepStartHour(hour: Int) {
        prefs.edit().putInt(KEY_SLEEP_START_HOUR, hour.coerceIn(0, 23)).apply()
    }

    fun getSleepEndHour(): Int = prefs.getInt(KEY_SLEEP_END_HOUR, DEFAULT_SLEEP_END_HOUR).coerceIn(0, 23)

    fun setSleepEndHour(hour: Int) {
        prefs.edit().putInt(KEY_SLEEP_END_HOUR, hour.coerceIn(0, 23)).apply()
    }

    fun isSleepingNow(): Boolean = prefs.getBoolean(KEY_IS_SLEEPING_NOW, false)

    fun setSleepingNow(sleeping: Boolean) {
        prefs.edit().putBoolean(KEY_IS_SLEEPING_NOW, sleeping).apply()
    }

    fun isLowBatteryPauseEnabled(): Boolean = prefs.getBoolean(KEY_LOW_BATTERY_PAUSE_ENABLED, true)

    fun setLowBatteryPauseEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOW_BATTERY_PAUSE_ENABLED, enabled).apply()
    }

    fun isLowBatteryPaused(): Boolean = prefs.getBoolean(KEY_LOW_BATTERY_PAUSED, false)

    fun setLowBatteryPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_LOW_BATTERY_PAUSED, paused).apply()
    }

    fun getLowBatteryThreshold(): Int =
        prefs.getInt(KEY_LOW_BATTERY_THRESHOLD, DEFAULT_LOW_BATTERY_THRESHOLD).coerceIn(10, 30)

    fun setLowBatteryThreshold(thresholdPercent: Int) {
        prefs.edit().putInt(KEY_LOW_BATTERY_THRESHOLD, thresholdPercent.coerceIn(10, 30)).apply()
    }

    fun getActiveProfileId(): String {
        val stored = prefs.getString(KEY_ACTIVE_PROFILE, null)
        if (!stored.isNullOrBlank()) return stored
        // If an existing user already saved customized settings prior to v4.0, highlight Custom
        val hasCustomOverrides =
            prefs.getString(KEY_DOZE_MODE_TYPE, DOZE_MODE_DEEP_ONLY) != DOZE_MODE_DEEP_ONLY ||
                prefs.getInt(KEY_HEARTBEAT_INTERVAL_MINUTES, DEFAULT_HEARTBEAT_INTERVAL_MINUTES) != DEFAULT_HEARTBEAT_INTERVAL_MINUTES ||
                prefs.getBoolean(KEY_RAM_TUNING_ENABLED, false) ||
                !prefs.getBoolean(KEY_SLEEP_SCHEDULE_ENABLED, true) ||
                !prefs.getBoolean(KEY_LOW_BATTERY_PAUSE_ENABLED, true)
        return if (hasCustomOverrides) "custom" else DEFAULT_ACTIVE_PROFILE
    }

    fun setActiveProfileId(profileId: String) {
        prefs.edit().putString(KEY_ACTIVE_PROFILE, profileId).apply()
    }

    fun getLastFcmLatencyMs(): Long? {
        val raw = prefs.getLong(KEY_LAST_FCM_LATENCY_MS, -2L)
        return if (raw > 0L) raw else null
    }

    fun hasMeasuredFcmLatency(): Boolean = prefs.getLong(KEY_LAST_FCM_LATENCY_MS, -2L) != -2L

    fun setLastFcmLatencyMs(latencyMs: Long?) {
        val stored = latencyMs?.coerceAtLeast(1L) ?: -1L
        prefs.edit().putLong(KEY_LAST_FCM_LATENCY_MS, stored).apply()
    }

    fun getLastFcmPort(): Int = prefs.getInt(KEY_LAST_FCM_PORT, 5228)

    fun setLastFcmPort(port: Int) {
        prefs.edit().putInt(KEY_LAST_FCM_PORT, port).apply()
    }

    fun getHeartbeatIntervalMinutes(): Int {
        val raw = prefs.getInt(KEY_HEARTBEAT_INTERVAL_MINUTES, DEFAULT_HEARTBEAT_INTERVAL_MINUTES)
        return raw.coerceIn(MIN_HEARTBEAT_INTERVAL_MINUTES, MAX_HEARTBEAT_INTERVAL_MINUTES)
    }

    fun setHeartbeatIntervalMinutes(minutes: Int) {
        val safe = minutes.coerceIn(MIN_HEARTBEAT_INTERVAL_MINUTES, MAX_HEARTBEAT_INTERVAL_MINUTES)
        prefs.edit().putInt(KEY_HEARTBEAT_INTERVAL_MINUTES, safe).apply()
    }

    fun getDozeModeType(): String {
        val raw = prefs.getString(KEY_DOZE_MODE_TYPE, DOZE_MODE_DEEP_ONLY)
        return if (raw == DOZE_MODE_ALL) DOZE_MODE_ALL else DOZE_MODE_DEEP_ONLY
    }

    fun setDozeModeType(mode: String) {
        val safe = if (mode == DOZE_MODE_ALL) DOZE_MODE_ALL else DOZE_MODE_DEEP_ONLY
        prefs.edit().putString(KEY_DOZE_MODE_TYPE, safe).apply()
    }

    // Legacy global app freezer flag — kept OFF in Zero-Lag v3.0
    fun isDisableAppFreezer(): Boolean = prefs.getBoolean(KEY_DISABLE_APP_FREEZER, false)

    fun setDisableAppFreezer(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DISABLE_APP_FREEZER, enabled).apply()
    }

    fun isDownloadGuardEnabled(): Boolean = prefs.getBoolean(KEY_DOWNLOAD_GUARD_ENABLED, true)

    fun setDownloadGuardEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DOWNLOAD_GUARD_ENABLED, enabled).apply()
    }

    fun isCallWakeFixEnabled(): Boolean = prefs.getBoolean(KEY_CALL_WAKE_FIX_ENABLED, true)

    fun setCallWakeFixEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CALL_WAKE_FIX_ENABLED, enabled).apply()
    }

    fun isWifiAlwaysOnEnabled(): Boolean = prefs.getBoolean(KEY_WIFI_ALWAYS_ON_ENABLED, true)

    fun setWifiAlwaysOnEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WIFI_ALWAYS_ON_ENABLED, enabled).apply()
    }

    fun isRamTuningEnabled(): Boolean = prefs.getBoolean(KEY_RAM_TUNING_ENABLED, false)

    fun setRamTuningEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RAM_TUNING_ENABLED, enabled).apply()
    }

    fun isAutoReapplyOnShizuku(): Boolean = prefs.getBoolean(KEY_AUTO_REAPPLY_ON_SHIZUKU, true)

    fun setAutoReapplyOnShizuku(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_REAPPLY_ON_SHIZUKU, enabled).apply()
    }

    fun isAdCleanerEnabled(): Boolean = prefs.getBoolean(KEY_AD_CLEANER_ENABLED, false)

    fun setAdCleanerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AD_CLEANER_ENABLED, enabled).apply()
    }

    fun isContactsSyncGuardEnabled(): Boolean = prefs.getBoolean(KEY_CONTACTS_SYNC_GUARD_ENABLED, true)

    fun setContactsSyncGuardEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CONTACTS_SYNC_GUARD_ENABLED, enabled).apply()
    }

    // v3.0 Zero-Lag Global Edition toggles
    fun isPreventAppFreezeEnabled(): Boolean = prefs.getBoolean(KEY_PREVENT_APP_FREEZE_ENABLED, false)

    fun setPreventAppFreezeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PREVENT_APP_FREEZE_ENABLED, enabled).apply()
    }

    fun isCloudBackupSyncEnabled(): Boolean = prefs.getBoolean(KEY_CLOUD_BACKUP_SYNC_ENABLED, false)

    fun setCloudBackupSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLOUD_BACKUP_SYNC_ENABLED, enabled).apply()
    }

    fun isGboardInPasswordsEnabled(): Boolean = prefs.getBoolean(KEY_GBOARD_IN_PASSWORDS_ENABLED, true)

    fun setGboardInPasswordsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GBOARD_IN_PASSWORDS_ENABLED, enabled).apply()
    }

    fun isSmsOtpAutoFillEnabled(): Boolean = prefs.getBoolean(KEY_SMS_OTP_AUTOFILL_ENABLED, true)

    fun setSmsOtpAutoFillEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SMS_OTP_AUTOFILL_ENABLED, enabled).apply()
    }

    // v3.2 Pro Engine toggles & post-OTA debloat memory
    fun isDisableAppStandbyEnabled(): Boolean = prefs.getBoolean(KEY_DISABLE_APP_STANDBY_ENABLED, true)

    fun setDisableAppStandbyEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DISABLE_APP_STANDBY_ENABLED, enabled).apply()
    }

    fun isBypassPhantomKillerEnabled(): Boolean = prefs.getBoolean(KEY_BYPASS_PHANTOM_KILLER_ENABLED, true)

    fun setBypassPhantomKillerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BYPASS_PHANTOM_KILLER_ENABLED, enabled).apply()
    }

    fun getSavedCleanedBloatPackages(): Set<String> {
        val stored = prefs.getStringSet(KEY_SAVED_CLEANED_BLOAT_PACKAGES, emptySet())
        return stored?.filterTo(LinkedHashSet()) { it.isNotBlank() } ?: emptySet()
    }

    fun setSavedCleanedBloatPackages(packages: Set<String>) {
        val cleaned = packages.mapNotNullTo(LinkedHashSet()) { pkg ->
            val trimmed = pkg.trim()
            if (trimmed.isNotEmpty()) trimmed else null
        }
        prefs.edit().putStringSet(KEY_SAVED_CLEANED_BLOAT_PACKAGES, cleaned).apply()
    }

    fun addSavedCleanedBloatPackages(packages: Collection<String>) {
        if (packages.isEmpty()) return
        val updated = getSavedCleanedBloatPackages().toMutableSet()
        updated.addAll(packages.map { it.trim() }.filter { it.isNotEmpty() })
        setSavedCleanedBloatPackages(updated)
    }

    fun removeSavedCleanedBloatPackage(pkg: String) {
        val updated = getSavedCleanedBloatPackages().toMutableSet()
        if (updated.remove(pkg.trim())) {
            setSavedCleanedBloatPackages(updated)
        }
    }

    fun clearSavedCleanedBloatPackages() {
        prefs.edit().remove(KEY_SAVED_CLEANED_BLOAT_PACKAGES).apply()
    }

    // Per-feature app target sets ("userId:packageName")
    fun getDownloadGuardApps(): Set<String> = readNormalizedKeySet(KEY_DOWNLOAD_GUARD_APPS)

    fun setDownloadGuardApps(apps: Set<String>) {
        writeNormalizedKeySet(KEY_DOWNLOAD_GUARD_APPS, apps)
        prefs.edit().putBoolean(KEY_DOWNLOAD_GUARD_SEEDED, true).apply()
    }

    fun isDownloadGuardSeeded(): Boolean = prefs.getBoolean(KEY_DOWNLOAD_GUARD_SEEDED, false)

    fun getCallWakeApps(): Set<String> = readNormalizedKeySet(KEY_CALL_WAKE_APPS)

    fun setCallWakeApps(apps: Set<String>) {
        writeNormalizedKeySet(KEY_CALL_WAKE_APPS, apps)
    }

    fun getAntiFreezeApps(): Set<String> = readNormalizedKeySet(KEY_ANTI_FREEZE_APPS)

    fun setAntiFreezeApps(apps: Set<String>) {
        writeNormalizedKeySet(KEY_ANTI_FREEZE_APPS, apps)
    }

    fun getCloudBackupApps(): Set<String> = readNormalizedKeySet(KEY_CLOUD_BACKUP_APPS)

    fun setCloudBackupApps(apps: Set<String>) {
        writeNormalizedKeySet(KEY_CLOUD_BACKUP_APPS, apps)
        prefs.edit().putBoolean(KEY_CLOUD_BACKUP_SEEDED, true).apply()
    }

    fun isCloudBackupSeeded(): Boolean = prefs.getBoolean(KEY_CLOUD_BACKUP_SEEDED, false)

    fun getContactsGuardApps(): Set<String> = readNormalizedKeySet(KEY_CONTACTS_GUARD_APPS)

    fun setContactsGuardApps(apps: Set<String>) {
        writeNormalizedKeySet(KEY_CONTACTS_GUARD_APPS, apps)
        prefs.edit().putBoolean(KEY_CONTACTS_GUARD_SEEDED, true).apply()
    }

    fun isContactsGuardSeeded(): Boolean = prefs.getBoolean(KEY_CONTACTS_GUARD_SEEDED, false)

    private fun readNormalizedKeySet(key: String): Set<String> {
        val stored = prefs.getStringSet(key, emptySet())
        return stored?.mapTo(LinkedHashSet()) { AppTargetKey.normalize(it) } ?: emptySet()
    }

    private fun writeNormalizedKeySet(key: String, values: Set<String>) {
        val normalized = values.mapTo(LinkedHashSet()) { AppTargetKey.normalize(it) }
        prefs.edit().putStringSet(key, normalized).apply()
    }

    fun exportBackupJson(): String {
        val root = JSONObject().apply {
            put("schemaVersion", 4)
            put("exportedAtMs", System.currentTimeMillis())
            put(KEY_DARK_THEME, isDarkTheme())
            put(KEY_ENGINE_ACTIVE, isEngineActive())
            put(KEY_PUSH_MODE, getPushMode().name)
            put(KEY_DISABLE_DEEP_DOZE, isDisableDeepDoze())
            put(KEY_GOOGLE_FCM_LOCK, isGoogleFcmLock())
            put(KEY_HEARTBEAT_PING_4M, isHeartbeatPing4m())
            put(KEY_SLEEP_SCHEDULE_ENABLED, isSleepScheduleEnabled())
            put(KEY_SLEEP_START_HOUR, getSleepStartHour())
            put(KEY_SLEEP_END_HOUR, getSleepEndHour())
            put(KEY_LOW_BATTERY_PAUSE_ENABLED, isLowBatteryPauseEnabled())
            put(KEY_LOW_BATTERY_THRESHOLD, getLowBatteryThreshold())
            put(KEY_ACTIVE_PROFILE, getActiveProfileId())
            put(KEY_HEARTBEAT_INTERVAL_MINUTES, getHeartbeatIntervalMinutes())
            put(KEY_DOZE_MODE_TYPE, getDozeModeType())
            put(KEY_DISABLE_APP_FREEZER, isDisableAppFreezer())
            put(KEY_DOWNLOAD_GUARD_ENABLED, isDownloadGuardEnabled())
            put(KEY_CALL_WAKE_FIX_ENABLED, isCallWakeFixEnabled())
            put(KEY_WIFI_ALWAYS_ON_ENABLED, isWifiAlwaysOnEnabled())
            put(KEY_RAM_TUNING_ENABLED, isRamTuningEnabled())
            put(KEY_AUTO_REAPPLY_ON_SHIZUKU, isAutoReapplyOnShizuku())
            put(KEY_AD_CLEANER_ENABLED, isAdCleanerEnabled())
            put(KEY_CONTACTS_SYNC_GUARD_ENABLED, isContactsSyncGuardEnabled())
            put(KEY_PREVENT_APP_FREEZE_ENABLED, isPreventAppFreezeEnabled())
            put(KEY_CLOUD_BACKUP_SYNC_ENABLED, isCloudBackupSyncEnabled())
            put(KEY_GBOARD_IN_PASSWORDS_ENABLED, isGboardInPasswordsEnabled())
            put(KEY_SMS_OTP_AUTOFILL_ENABLED, isSmsOtpAutoFillEnabled())
            put(KEY_DISABLE_APP_STANDBY_ENABLED, isDisableAppStandbyEnabled())
            put(KEY_BYPASS_PHANTOM_KILLER_ENABLED, isBypassPhantomKillerEnabled())

            put(KEY_PROTECTED_PACKAGES, toJsonArray(getProtectedPackages()))
            put(KEY_DOWNLOAD_GUARD_APPS, toJsonArray(getDownloadGuardApps()))
            put(KEY_CALL_WAKE_APPS, toJsonArray(getCallWakeApps()))
            put(KEY_ANTI_FREEZE_APPS, toJsonArray(getAntiFreezeApps()))
            put(KEY_CLOUD_BACKUP_APPS, toJsonArray(getCloudBackupApps()))
            put(KEY_CONTACTS_GUARD_APPS, toJsonArray(getContactsGuardApps()))
            put(KEY_SAVED_CLEANED_BLOAT_PACKAGES, toJsonArray(getSavedCleanedBloatPackages()))
        }
        return root.toString(2)
    }

    private fun toJsonArray(items: Set<String>): JSONArray {
        val arr = JSONArray()
        items.sorted().forEach { arr.put(it) }
        return arr
    }

    private fun parseJsonKeySet(array: JSONArray): LinkedHashSet<String> {
        val importedSet = LinkedHashSet<String>()
        for (i in 0 until array.length()) {
            val rawKey = array.optString(i, "").trim()
            if (rawKey.isNotEmpty()) {
                importedSet.add(AppTargetKey.normalize(rawKey))
            }
        }
        return importedSet
    }

    fun importBackupJson(rawJson: String): Boolean {
        return runCatching {
            val obj = JSONObject(rawJson)
            if (!obj.has(KEY_PROTECTED_PACKAGES) && !obj.has("schemaVersion") && !obj.has(KEY_PUSH_MODE)) {
                return false
            }
            val editor = prefs.edit()
            if (obj.has(KEY_DARK_THEME)) editor.putBoolean(KEY_DARK_THEME, obj.optBoolean(KEY_DARK_THEME, isDarkTheme()))
            if (obj.has(KEY_ENGINE_ACTIVE)) editor.putBoolean(KEY_ENGINE_ACTIVE, obj.optBoolean(KEY_ENGINE_ACTIVE, isEngineActive()))
            if (obj.has(KEY_PUSH_MODE)) {
                val parsedMode = runCatching { PushMode.valueOf(obj.optString(KEY_PUSH_MODE)) }.getOrNull()
                if (parsedMode != null) editor.putString(KEY_PUSH_MODE, parsedMode.name)
            }
            if (obj.has(KEY_DISABLE_DEEP_DOZE)) editor.putBoolean(KEY_DISABLE_DEEP_DOZE, obj.optBoolean(KEY_DISABLE_DEEP_DOZE, true))
            if (obj.has(KEY_GOOGLE_FCM_LOCK)) editor.putBoolean(KEY_GOOGLE_FCM_LOCK, obj.optBoolean(KEY_GOOGLE_FCM_LOCK, true))
            if (obj.has(KEY_HEARTBEAT_PING_4M)) editor.putBoolean(KEY_HEARTBEAT_PING_4M, obj.optBoolean(KEY_HEARTBEAT_PING_4M, false))
            if (obj.has(KEY_SLEEP_SCHEDULE_ENABLED)) editor.putBoolean(KEY_SLEEP_SCHEDULE_ENABLED, obj.optBoolean(KEY_SLEEP_SCHEDULE_ENABLED, true))
            if (obj.has(KEY_SLEEP_START_HOUR)) editor.putInt(KEY_SLEEP_START_HOUR, obj.optInt(KEY_SLEEP_START_HOUR, DEFAULT_SLEEP_START_HOUR).coerceIn(0, 23))
            if (obj.has(KEY_SLEEP_END_HOUR)) editor.putInt(KEY_SLEEP_END_HOUR, obj.optInt(KEY_SLEEP_END_HOUR, DEFAULT_SLEEP_END_HOUR).coerceIn(0, 23))
            if (obj.has(KEY_LOW_BATTERY_PAUSE_ENABLED)) editor.putBoolean(KEY_LOW_BATTERY_PAUSE_ENABLED, obj.optBoolean(KEY_LOW_BATTERY_PAUSE_ENABLED, true))
            if (obj.has(KEY_LOW_BATTERY_THRESHOLD)) editor.putInt(KEY_LOW_BATTERY_THRESHOLD, obj.optInt(KEY_LOW_BATTERY_THRESHOLD, DEFAULT_LOW_BATTERY_THRESHOLD).coerceIn(10, 30))
            if (obj.has(KEY_ACTIVE_PROFILE)) editor.putString(KEY_ACTIVE_PROFILE, obj.optString(KEY_ACTIVE_PROFILE, DEFAULT_ACTIVE_PROFILE))
            if (obj.has(KEY_HEARTBEAT_INTERVAL_MINUTES)) {
                val interval = obj.optInt(KEY_HEARTBEAT_INTERVAL_MINUTES, DEFAULT_HEARTBEAT_INTERVAL_MINUTES)
                val safeInterval = interval.coerceIn(MIN_HEARTBEAT_INTERVAL_MINUTES, MAX_HEARTBEAT_INTERVAL_MINUTES)
                editor.putInt(KEY_HEARTBEAT_INTERVAL_MINUTES, safeInterval)
            }
            if (obj.has(KEY_DOZE_MODE_TYPE)) {
                val rawDoze = obj.optString(KEY_DOZE_MODE_TYPE, DOZE_MODE_DEEP_ONLY)
                editor.putString(KEY_DOZE_MODE_TYPE, if (rawDoze == DOZE_MODE_ALL) DOZE_MODE_ALL else DOZE_MODE_DEEP_ONLY)
            }
            if (obj.has(KEY_DISABLE_APP_FREEZER)) editor.putBoolean(KEY_DISABLE_APP_FREEZER, obj.optBoolean(KEY_DISABLE_APP_FREEZER, false))
            if (obj.has(KEY_DOWNLOAD_GUARD_ENABLED)) editor.putBoolean(KEY_DOWNLOAD_GUARD_ENABLED, obj.optBoolean(KEY_DOWNLOAD_GUARD_ENABLED, true))
            if (obj.has(KEY_CALL_WAKE_FIX_ENABLED)) editor.putBoolean(KEY_CALL_WAKE_FIX_ENABLED, obj.optBoolean(KEY_CALL_WAKE_FIX_ENABLED, true))
            if (obj.has(KEY_WIFI_ALWAYS_ON_ENABLED)) editor.putBoolean(KEY_WIFI_ALWAYS_ON_ENABLED, obj.optBoolean(KEY_WIFI_ALWAYS_ON_ENABLED, true))
            if (obj.has(KEY_RAM_TUNING_ENABLED)) editor.putBoolean(KEY_RAM_TUNING_ENABLED, obj.optBoolean(KEY_RAM_TUNING_ENABLED, false))
            if (obj.has(KEY_AUTO_REAPPLY_ON_SHIZUKU)) editor.putBoolean(KEY_AUTO_REAPPLY_ON_SHIZUKU, obj.optBoolean(KEY_AUTO_REAPPLY_ON_SHIZUKU, true))
            if (obj.has(KEY_AD_CLEANER_ENABLED)) editor.putBoolean(KEY_AD_CLEANER_ENABLED, obj.optBoolean(KEY_AD_CLEANER_ENABLED, false))
            if (obj.has(KEY_CONTACTS_SYNC_GUARD_ENABLED)) editor.putBoolean(KEY_CONTACTS_SYNC_GUARD_ENABLED, obj.optBoolean(KEY_CONTACTS_SYNC_GUARD_ENABLED, true))
            if (obj.has(KEY_PREVENT_APP_FREEZE_ENABLED)) editor.putBoolean(KEY_PREVENT_APP_FREEZE_ENABLED, obj.optBoolean(KEY_PREVENT_APP_FREEZE_ENABLED, false))
            if (obj.has(KEY_CLOUD_BACKUP_SYNC_ENABLED)) editor.putBoolean(KEY_CLOUD_BACKUP_SYNC_ENABLED, obj.optBoolean(KEY_CLOUD_BACKUP_SYNC_ENABLED, false))
            if (obj.has(KEY_GBOARD_IN_PASSWORDS_ENABLED)) editor.putBoolean(KEY_GBOARD_IN_PASSWORDS_ENABLED, obj.optBoolean(KEY_GBOARD_IN_PASSWORDS_ENABLED, true))
            if (obj.has(KEY_SMS_OTP_AUTOFILL_ENABLED)) editor.putBoolean(KEY_SMS_OTP_AUTOFILL_ENABLED, obj.optBoolean(KEY_SMS_OTP_AUTOFILL_ENABLED, true))
            if (obj.has(KEY_DISABLE_APP_STANDBY_ENABLED)) editor.putBoolean(KEY_DISABLE_APP_STANDBY_ENABLED, obj.optBoolean(KEY_DISABLE_APP_STANDBY_ENABLED, true))
            if (obj.has(KEY_BYPASS_PHANTOM_KILLER_ENABLED)) editor.putBoolean(KEY_BYPASS_PHANTOM_KILLER_ENABLED, obj.optBoolean(KEY_BYPASS_PHANTOM_KILLER_ENABLED, true))

            obj.optJSONArray(KEY_PROTECTED_PACKAGES)?.let {
                editor.putStringSet(KEY_PROTECTED_PACKAGES, parseJsonKeySet(it))
            }
            obj.optJSONArray(KEY_DOWNLOAD_GUARD_APPS)?.let {
                editor.putStringSet(KEY_DOWNLOAD_GUARD_APPS, parseJsonKeySet(it))
                editor.putBoolean(KEY_DOWNLOAD_GUARD_SEEDED, true)
            }
            obj.optJSONArray(KEY_CALL_WAKE_APPS)?.let {
                editor.putStringSet(KEY_CALL_WAKE_APPS, parseJsonKeySet(it))
            }
            obj.optJSONArray(KEY_ANTI_FREEZE_APPS)?.let {
                editor.putStringSet(KEY_ANTI_FREEZE_APPS, parseJsonKeySet(it))
            }
            obj.optJSONArray(KEY_CLOUD_BACKUP_APPS)?.let {
                editor.putStringSet(KEY_CLOUD_BACKUP_APPS, parseJsonKeySet(it))
                editor.putBoolean(KEY_CLOUD_BACKUP_SEEDED, true)
            }
            obj.optJSONArray(KEY_CONTACTS_GUARD_APPS)?.let {
                editor.putStringSet(KEY_CONTACTS_GUARD_APPS, parseJsonKeySet(it))
                editor.putBoolean(KEY_CONTACTS_GUARD_SEEDED, true)
            }
            obj.optJSONArray(KEY_SAVED_CLEANED_BLOAT_PACKAGES)?.let { arr ->
                val bloatSet = LinkedHashSet<String>()
                for (i in 0 until arr.length()) {
                    val pkg = arr.optString(i, "").trim()
                    if (pkg.isNotEmpty() && pkg in CnDebloaterRepository.SAFE_DEBLOAT_ALLOWLIST) {
                        bloatSet.add(pkg)
                    }
                }
                editor.putStringSet(KEY_SAVED_CLEANED_BLOAT_PACKAGES, bloatSet)
            }
            editor.apply()
            true
        }.getOrDefault(false)
    }

    fun getTotalPingsToday(): Int {
        val today = todayDateKey()
        val storedDate = prefs.getString(KEY_PINGS_DATE, null)
        return if (storedDate == today) {
            prefs.getInt(KEY_TOTAL_PINGS_TODAY, 0)
        } else {
            0
        }
    }

    fun getLastPingTimestamp(): Long = prefs.getLong(KEY_LAST_PING_TIMESTAMP, 0L)

    @Synchronized
    fun recordHeartbeatPing(nowMs: Long = System.currentTimeMillis()): Pair<Int, Long> {
        val today = todayDateKey(nowMs)
        val storedDate = prefs.getString(KEY_PINGS_DATE, null)
        val nextCount = if (storedDate == today) {
            prefs.getInt(KEY_TOTAL_PINGS_TODAY, 0) + 1
        } else {
            1
        }
        prefs.edit()
            .putString(KEY_PINGS_DATE, today)
            .putInt(KEY_TOTAL_PINGS_TODAY, nextCount)
            .putLong(KEY_LAST_PING_TIMESTAMP, nowMs)
            .apply()
        return nextCount to nowMs
    }

    fun getScreenOffPushCountToday(): Int {
        val today = todayDateKey()
        val storedDate = prefs.getString(KEY_SCREEN_OFF_PUSH_DATE, null)
        return if (storedDate == today) {
            prefs.getInt(KEY_SCREEN_OFF_PUSH_COUNT_TODAY, 0)
        } else {
            0
        }
    }

    @Synchronized
    fun incrementScreenOffPushCountToday(nowMs: Long = System.currentTimeMillis()): Int {
        val today = todayDateKey(nowMs)
        val storedDate = prefs.getString(KEY_SCREEN_OFF_PUSH_DATE, null)
        val nextCount = if (storedDate == today) {
            prefs.getInt(KEY_SCREEN_OFF_PUSH_COUNT_TODAY, 0) + 1
        } else {
            1
        }
        prefs.edit()
            .putString(KEY_SCREEN_OFF_PUSH_DATE, today)
            .putInt(KEY_SCREEN_OFF_PUSH_COUNT_TODAY, nextCount)
            .apply()
        return nextCount
    }

    fun getDozeStatusLabel(): String =
        prefs.getString(KEY_DOZE_STATUS, "Unknown") ?: "Unknown"

    fun setDozeStatusLabel(status: String) {
        prefs.edit().putString(KEY_DOZE_STATUS, status).apply()
    }

    fun isPowerKeeperDisabled(): Boolean =
        prefs.getBoolean(KEY_POWERKEEPER_DISABLED, false)

    fun setPowerKeeperDisabled(disabled: Boolean) {
        prefs.edit().putBoolean(KEY_POWERKEEPER_DISABLED, disabled).apply()
    }

    @Synchronized
    fun appendCommandLog(entry: EngineCommandLog) {
        val current = getRecentCommandLogs().toMutableList()
        current.add(0, entry)
        val trimmed = current.take(MAX_LOG_ENTRIES)
        saveCommandLogs(trimmed)
    }

    @Synchronized
    fun appendCommandLogs(entries: List<EngineCommandLog>) {
        if (entries.isEmpty()) return
        val current = getRecentCommandLogs().toMutableList()
        entries.forEach { current.add(0, it) }
        val trimmed = current.take(MAX_LOG_ENTRIES)
        saveCommandLogs(trimmed)
    }

    fun getRecentCommandLogs(): List<EngineCommandLog> {
        val raw = prefs.getString(KEY_COMMAND_LOGS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        EngineCommandLog(
                            timestampMs = obj.optLong("ts", 0L),
                            command = obj.optString("cmd", ""),
                            success = obj.optBoolean("ok", false),
                            detail = obj.optString("detail", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCommandLogs(logs: List<EngineCommandLog>) {
        val array = JSONArray()
        logs.forEach { log ->
            val obj = JSONObject().apply {
                put("ts", log.timestampMs)
                put("cmd", log.command)
                put("ok", log.success)
                put("detail", log.detail)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_COMMAND_LOGS, array.toString()).apply()
    }

    @Synchronized
    fun recordTelemetryCycle(success: Boolean, nowMs: Long = System.currentTimeMillis()) {
        val today = LocalDate.now()
        val todayIso = today.format(ISO_DATE_FORMATTER)
        val okKey = KEY_DAILY_OK_PREFIX + todayIso
        val totalKey = KEY_DAILY_TOTAL_PREFIX + todayIso

        val nextTotal = prefs.getInt(totalKey, 0) + 1
        val nextOk = prefs.getInt(okKey, 0) + if (success) 1 else 0

        val cycles = readRawPulseCycles().toMutableList()
        cycles.add(if (success) 1.0f else 0.25f)
        val trimmedCycles = cycles.takeLast(PULSE_CYCLE_COUNT)
        val cyclesJson = JSONArray().apply {
            trimmedCycles.forEach { put(it.toDouble()) }
        }.toString()

        val cutoffDate = today.minusDays(6)
        val editor = prefs.edit()
            .putInt(totalKey, nextTotal)
            .putInt(okKey, nextOk)
            .putString(KEY_PULSE_CYCLES, cyclesJson)
            .putLong(KEY_TELEMETRY_UPDATED, nowMs)

        prefs.all.keys.forEach { key ->
            val datePart = when {
                key.startsWith(KEY_DAILY_OK_PREFIX) -> key.removePrefix(KEY_DAILY_OK_PREFIX)
                key.startsWith(KEY_DAILY_TOTAL_PREFIX) -> key.removePrefix(KEY_DAILY_TOTAL_PREFIX)
                else -> null
            }
            if (datePart != null) {
                val parsed = runCatching { LocalDate.parse(datePart, ISO_DATE_FORMATTER) }.getOrNull()
                if (parsed == null || parsed.isBefore(cutoffDate)) {
                    editor.remove(key)
                }
            }
        }

        editor.apply()
    }

    fun getLast7DaysDelivery(): List<DailyDeliveryStat> {
        val today = LocalDate.now()
        val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
        return (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val iso = date.format(ISO_DATE_FORMATTER)
            val total = prefs.getInt(KEY_DAILY_TOTAL_PREFIX + iso, 0)
            val ok = prefs.getInt(KEY_DAILY_OK_PREFIX + iso, 0).coerceAtMost(total)
            DailyDeliveryStat(
                isoDate = iso,
                dayLabel = date.format(dayFormatter),
                okCount = ok,
                totalCount = total,
                isToday = daysAgo == 0
            )
        }
    }

    fun getRecentPulseCycles(): List<Float> {
        val raw = readRawPulseCycles().takeLast(PULSE_CYCLE_COUNT)
        val padding = List((PULSE_CYCLE_COUNT - raw.size).coerceAtLeast(0)) { 0f }
        return padding + raw
    }

    private fun readRawPulseCycles(): List<Float> {
        val raw = prefs.getString(KEY_PULSE_CYCLES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    add(array.optDouble(i, 0.0).toFloat().coerceIn(0f, 1f))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }

    companion object {
        private const val PREFS_NAME = "hyperpush_prefs"
        private const val MAX_LOG_ENTRIES = 15
        private const val PULSE_CYCLE_COUNT = 7
        private val ISO_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        private const val KEY_DARK_THEME = "dark_theme"
        const val KEY_ENGINE_ACTIVE = "engine_active"
        private const val KEY_PUSH_MODE = "push_mode"
        private const val KEY_DISABLE_DEEP_DOZE = "disable_deep_doze"
        private const val KEY_GOOGLE_FCM_LOCK = "google_fcm_lock"
        private const val KEY_HEARTBEAT_PING_4M = "heartbeat_ping_4m"
        private const val KEY_PROTECTED_PACKAGES = "protected_packages"

        private const val KEY_DAILY_OK_PREFIX = "daily_ok_"
        private const val KEY_DAILY_TOTAL_PREFIX = "daily_total_"

        const val KEY_TOTAL_PINGS_TODAY = "total_pings_today"
        const val KEY_PINGS_DATE = "pings_date"
        const val KEY_LAST_PING_TIMESTAMP = "last_ping_timestamp"
        const val KEY_DOZE_STATUS = "doze_status"
        const val KEY_POWERKEEPER_DISABLED = "powerkeeper_disabled"
        const val KEY_COMMAND_LOGS = "engine_command_logs"
        const val KEY_PULSE_CYCLES = "fcm_pulse_cycles"
        const val KEY_TELEMETRY_UPDATED = "telemetry_updated"
        const val KEY_LAST_FCM_LATENCY_MS = "last_fcm_latency_ms"
        const val KEY_LAST_FCM_PORT = "last_fcm_port"
        const val KEY_SCREEN_OFF_PUSH_COUNT_TODAY = "screen_off_push_count_today"
        private const val KEY_SCREEN_OFF_PUSH_DATE = "screen_off_push_date"
        private const val KEY_SKIPPED_UPDATE_VERSION = "skipped_update_version"
        private const val KEY_LAST_NOTIFIED_UPDATE_VERSION = "last_notified_update_version"

        const val DOZE_MODE_DEEP_ONLY = "DEEP_ONLY"
        const val DOZE_MODE_ALL = "ALL"
        const val DEFAULT_SLEEP_START_HOUR = 2
        const val DEFAULT_SLEEP_END_HOUR = 7
        const val DEFAULT_LOW_BATTERY_THRESHOLD = 15
        const val DEFAULT_ACTIVE_PROFILE = "daily"
        const val MIN_HEARTBEAT_INTERVAL_MINUTES = 4
        const val MAX_HEARTBEAT_INTERVAL_MINUTES = 16
        const val DEFAULT_HEARTBEAT_INTERVAL_MINUTES = 8

        private const val KEY_SLEEP_SCHEDULE_ENABLED = "sleep_schedule_enabled"
        private const val KEY_SLEEP_START_HOUR = "sleep_start_hour"
        private const val KEY_SLEEP_END_HOUR = "sleep_end_hour"
        private const val KEY_IS_SLEEPING_NOW = "is_sleeping_now"
        private const val KEY_LOW_BATTERY_PAUSE_ENABLED = "low_battery_pause_enabled"
        private const val KEY_LOW_BATTERY_PAUSED = "low_battery_paused"
        private const val KEY_LOW_BATTERY_THRESHOLD = "low_battery_threshold"
        private const val KEY_ACTIVE_PROFILE = "active_profile"
        private const val KEY_HEARTBEAT_INTERVAL_MINUTES = "heartbeat_interval_minutes"
        private const val KEY_DOZE_MODE_TYPE = "doze_mode_type"
        private const val KEY_DISABLE_APP_FREEZER = "disable_app_freezer"

        private const val KEY_DOWNLOAD_GUARD_ENABLED = "download_guard_enabled"
        private const val KEY_CALL_WAKE_FIX_ENABLED = "call_wake_fix_enabled"
        private const val KEY_WIFI_ALWAYS_ON_ENABLED = "wifi_always_on_enabled"
        private const val KEY_RAM_TUNING_ENABLED = "ram_tuning_enabled"
        private const val KEY_AUTO_REAPPLY_ON_SHIZUKU = "auto_reapply_on_shizuku"
        private const val KEY_AD_CLEANER_ENABLED = "ad_cleaner_enabled"
        private const val KEY_CONTACTS_SYNC_GUARD_ENABLED = "contacts_sync_guard_enabled"

        private const val KEY_PREVENT_APP_FREEZE_ENABLED = "prevent_app_freeze_enabled"
        private const val KEY_CLOUD_BACKUP_SYNC_ENABLED = "cloud_backup_sync_enabled"
        private const val KEY_GBOARD_IN_PASSWORDS_ENABLED = "gboard_in_passwords_enabled"
        private const val KEY_SMS_OTP_AUTOFILL_ENABLED = "sms_otp_autofill_enabled"
        private const val KEY_DISABLE_APP_STANDBY_ENABLED = "disable_app_standby_enabled"
        private const val KEY_BYPASS_PHANTOM_KILLER_ENABLED = "bypass_phantom_killer_enabled"
        private const val KEY_SAVED_CLEANED_BLOAT_PACKAGES = "saved_cleaned_bloat_packages"

        private const val KEY_DOWNLOAD_GUARD_APPS = "download_guard_apps"
        private const val KEY_DOWNLOAD_GUARD_SEEDED = "download_guard_seeded"
        private const val KEY_CALL_WAKE_APPS = "call_wake_apps"
        private const val KEY_ANTI_FREEZE_APPS = "anti_freeze_apps"
        private const val KEY_CLOUD_BACKUP_APPS = "cloud_backup_apps"
        private const val KEY_CLOUD_BACKUP_SEEDED = "cloud_backup_seeded"
        private const val KEY_CONTACTS_GUARD_APPS = "contacts_guard_apps"
        private const val KEY_CONTACTS_GUARD_SEEDED = "contacts_guard_seeded"
        private const val KEY_DISMISSED_SUGGESTED_PACKAGES = "dismissed_suggested_packages"
    }
}
