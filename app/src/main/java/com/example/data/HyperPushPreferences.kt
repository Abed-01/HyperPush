package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.core.PushMode

class HyperPushPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    }

    fun isEngineActive(): Boolean = prefs.getBoolean(KEY_ENGINE_ACTIVE, true)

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

    fun getProtectedPackages(): Set<String> {
        val stored = prefs.getStringSet(KEY_PROTECTED_PACKAGES, emptySet())
        return stored?.toSet() ?: emptySet()
    }

    fun setProtectedPackages(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_PROTECTED_PACKAGES, packages.toSet()).apply()
    }

    companion object {
        private const val PREFS_NAME = "hyperpush_prefs"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_ENGINE_ACTIVE = "engine_active"
        private const val KEY_PUSH_MODE = "push_mode"
        private const val KEY_DISABLE_DEEP_DOZE = "disable_deep_doze"
        private const val KEY_GOOGLE_FCM_LOCK = "google_fcm_lock"
        private const val KEY_HEARTBEAT_PING_4M = "heartbeat_ping_4m"
        private const val KEY_PROTECTED_PACKAGES = "protected_packages"
    }
}
