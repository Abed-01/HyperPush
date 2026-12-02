package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PushEngineConfig
import com.example.core.PushEngineController
import com.example.core.PushMode
import com.example.core.ShizukuHelper
import com.example.core.ShizukuState
import com.example.data.HyperPushPreferences
import com.example.data.InstalledAppInfo
import com.example.data.InstalledAppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppsFilter {
    ALL,
    PROTECTED
}

data class WeeklyDeliveryPoint(
    val dayLabel: String,
    val score: Float // 0f..1f
)

data class HyperPushUiState(
    val isDarkTheme: Boolean = false,
    val shizukuState: ShizukuState = ShizukuState.NOT_INSTALLED,
    val isEngineActive: Boolean = true,
    val pushMode: PushMode = PushMode.SHIZUKU,
    val disableDeepDoze: Boolean = true,
    val googleFcmLock: Boolean = true,
    val heartbeatPing4m: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val protectedPackages: Set<String> = emptySet(),
    val searchQuery: String = "",
    val appsFilter: AppsFilter = AppsFilter.ALL,
    val statusBannerMessage: String? = null
) {
    val activeProtectedCount: Int
        get() = protectedPackages.size

    val pushHealthPercent: Int
        get() {
            if (!isEngineActive) return 0
            var score = when (pushMode) {
                PushMode.SHIZUKU -> if (shizukuState == ShizukuState.LINKED) 84 else 76
                PushMode.NORMAL -> 68
            }
            if (disableDeepDoze) score += 6
            if (googleFcmLock) score += 6
            if (heartbeatPing4m) score += 3
            if (protectedPackages.isNotEmpty()) score += 2
            return score.coerceIn(0, 99)
        }

    val fcmPulseBars: List<Float>
        get() = if (!isEngineActive) {
            listOf(0.18f, 0.14f, 0.22f, 0.16f, 0.12f, 0.20f, 0.15f)
        } else if (pushMode == PushMode.SHIZUKU) {
            listOf(0.76f, 0.92f, 0.84f, 0.98f, 0.89f, 0.95f, 1.0f)
        } else {
            listOf(0.62f, 0.74f, 0.68f, 0.81f, 0.72f, 0.78f, 0.85f)
        }

    val weeklyDelivery: List<WeeklyDeliveryPoint>
        get() {
            val scale = if (!isEngineActive) 0.45f else if (pushMode == PushMode.SHIZUKU) 1.0f else 0.86f
            val base = listOf(
                "Mon" to 0.92f,
                "Tue" to 0.96f,
                "Wed" to 0.88f,
                "Thu" to 0.95f,
                "Fri" to 0.98f,
                "Sat" to 0.91f,
                "Sun" to 0.99f
            )
            return base.map { (day, value) ->
                WeeklyDeliveryPoint(dayLabel = day, score = (value * scale).coerceIn(0.15f, 1f))
            }
        }

    val protectedPreviewApps: List<InstalledAppInfo>
        get() = installedApps.filter { it.packageName in protectedPackages }.take(4)

    val filteredApps: List<InstalledAppInfo>
        get() {
            val query = searchQuery.trim()
            return installedApps.filter { app ->
                val matchesFilter = when (appsFilter) {
                    AppsFilter.ALL -> true
                    AppsFilter.PROTECTED -> app.packageName in protectedPackages
                }
                val matchesQuery = query.isEmpty() ||
                    app.label.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
                matchesFilter && matchesQuery
            }
        }
}

class HyperPushViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = HyperPushPreferences(appContext)
    private val appRepository = InstalledAppRepository(appContext)
    private val engineController = PushEngineController()

    private val _uiState = MutableStateFlow(
        HyperPushUiState(
            isDarkTheme = preferences.isDarkTheme(),
            shizukuState = ShizukuHelper.detectState(appContext),
            isEngineActive = preferences.isEngineActive(),
            pushMode = preferences.getPushMode(),
            disableDeepDoze = preferences.isDisableDeepDoze(),
            googleFcmLock = preferences.isGoogleFcmLock(),
            heartbeatPing4m = preferences.isHeartbeatPing4m(),
            protectedPackages = preferences.getProtectedPackages()
        )
    )
    val uiState: StateFlow<HyperPushUiState> = _uiState.asStateFlow()

    init {
        loadInstalledApps()
        syncEngine()
    }

    fun refreshShizukuState() {
        val detected = ShizukuHelper.detectState(appContext)
        _uiState.update { it.copy(shizukuState = detected) }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = appRepository.loadLaunchableApps()
            val validPackages = apps.map { it.packageName }.toSet()
            val cleanedProtected = _uiState.value.protectedPackages.filter { it in validPackages }.toSet()
            if (cleanedProtected != _uiState.value.protectedPackages) {
                preferences.setProtectedPackages(cleanedProtected)
            }
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    protectedPackages = cleanedProtected,
                    isLoadingApps = false
                )
            }
        }
    }

    fun toggleTheme() {
        val nextDark = !_uiState.value.isDarkTheme
        preferences.setDarkTheme(nextDark)
        _uiState.update { it.copy(isDarkTheme = nextDark) }
    }

    fun toggleEngineActive() {
        val nextActive = !_uiState.value.isEngineActive
        preferences.setEngineActive(nextActive)
        _uiState.update { it.copy(isEngineActive = nextActive) }
        syncEngine()
    }

    fun selectPushMode(mode: PushMode) {
        preferences.setPushMode(mode)
        _uiState.update { it.copy(pushMode = mode) }
        syncEngine()
    }

    fun setDisableDeepDoze(enabled: Boolean) {
        preferences.setDisableDeepDoze(enabled)
        _uiState.update { it.copy(disableDeepDoze = enabled) }
        syncEngine()
    }

    fun setGoogleFcmLock(enabled: Boolean) {
        preferences.setGoogleFcmLock(enabled)
        _uiState.update { it.copy(googleFcmLock = enabled) }
        syncEngine()
    }

    fun setHeartbeatPing4m(enabled: Boolean) {
        preferences.setHeartbeatPing4m(enabled)
        _uiState.update { it.copy(heartbeatPing4m = enabled) }
        syncEngine()
    }

    fun toggleAppProtected(packageName: String) {
        val current = _uiState.value.protectedPackages
        val updated = if (packageName in current) current - packageName else current + packageName
        preferences.setProtectedPackages(updated)
        _uiState.update { it.copy(protectedPackages = updated) }
        if (_uiState.value.isEngineActive) {
            engineController.setAppStandbyBucketActive(
                packageName = packageName,
                useShizuku = _uiState.value.pushMode == PushMode.SHIZUKU
            )
        }
    }

    fun applyAllProtectedApps(): Int {
        val state = _uiState.value
        val count = engineController.applyAppGuardRules(state.protectedPackages, state.pushMode)
        return count
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectAppsFilter(filter: AppsFilter) {
        _uiState.update { it.copy(appsFilter = filter) }
    }

    private fun syncEngine() {
        val state = _uiState.value
        engineController.applyEngineConfig(
            PushEngineConfig(
                isActive = state.isEngineActive,
                mode = state.pushMode,
                disableDeepDoze = state.disableDeepDoze,
                googleFcmLock = state.googleFcmLock,
                heartbeatPing4m = state.heartbeatPing4m,
                protectedPackages = state.protectedPackages
            )
        )
    }
}
