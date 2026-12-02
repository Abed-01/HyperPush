package com.example.ui

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.EngineActionResult
import com.example.core.PushEngineConfig
import com.example.core.PushEngineController
import com.example.core.PushMode
import com.example.core.ShizukuHelper
import com.example.core.ShizukuShellExecutor
import com.example.core.ShizukuState
import com.example.data.AppTargetKey
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import com.example.data.InstalledAppInfo
import com.example.data.InstalledAppRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class AppsFilter {
    ALL,
    PROTECTED,
    DUAL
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
    val totalPingsToday: Int = 0,
    val lastPingTimestamp: Long = 0L,
    val dozeStatusLabel: String = "Unknown",
    val isPowerKeeperDisabled: Boolean = false,
    val showPowerKeeperConfirmDialog: Boolean = false,
    val fcmPortReachable: Boolean? = null,
    val recentCommandLogs: List<EngineCommandLog> = emptyList(),
    val isExecutingEngine: Boolean = false
) {
    val activeProtectedCount: Int
        get() = protectedPackages.size

    val pushHealthPercent: Int
        get() {
            if (!isEngineActive) return 0
            if (pushMode == PushMode.MAX_PK_OFF) return 99
            var score = when (pushMode) {
                PushMode.SHIZUKU -> if (shizukuState == ShizukuState.LINKED) 84 else 76
                PushMode.NORMAL -> 68
                PushMode.MAX_PK_OFF -> 99
            }
            if (disableDeepDoze) score += 6
            if (googleFcmLock) score += 6
            if (heartbeatPing4m) score += 3
            if (protectedPackages.isNotEmpty()) score += 2
            return score.coerceIn(0, 99)
        }

    val fcmPulseBars: List<Float>
        get() = when {
            !isEngineActive -> listOf(0.18f, 0.14f, 0.22f, 0.16f, 0.12f, 0.20f, 0.15f)
            pushMode == PushMode.MAX_PK_OFF -> listOf(0.92f, 0.96f, 0.95f, 1.0f, 0.97f, 0.99f, 1.0f)
            pushMode == PushMode.SHIZUKU -> listOf(0.76f, 0.92f, 0.84f, 0.98f, 0.89f, 0.95f, 1.0f)
            else -> listOf(0.62f, 0.74f, 0.68f, 0.81f, 0.72f, 0.78f, 0.85f)
        }

    val weeklyDelivery: List<WeeklyDeliveryPoint>
        get() {
            val scale = when {
                !isEngineActive -> 0.45f
                pushMode == PushMode.MAX_PK_OFF -> 1.02f
                pushMode == PushMode.SHIZUKU -> 1.0f
                else -> 0.86f
            }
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

    val dualAppsCount: Int
        get() = installedApps.count { it.isDualApp }

    val hasDualApps: Boolean
        get() = dualAppsCount > 0

    val protectedPreviewApps: List<InstalledAppInfo>
        get() = installedApps.filter { it.uniqueKey in protectedPackages }.take(4)

    val filteredApps: List<InstalledAppInfo>
        get() {
            val query = searchQuery.trim()
            return installedApps.filter { app ->
                val matchesFilter = when (appsFilter) {
                    AppsFilter.ALL -> true
                    AppsFilter.PROTECTED -> app.uniqueKey in protectedPackages
                    AppsFilter.DUAL -> app.isDualApp
                }
                val matchesQuery = query.isEmpty() ||
                    app.label.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true) ||
                    (app.isDualApp && "dual".contains(query, ignoreCase = true))
                matchesFilter && matchesQuery
            }
        }
}

class HyperPushViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = HyperPushPreferences(appContext)
    private val appRepository = InstalledAppRepository(appContext)
    private val engineController = PushEngineController(appContext)
    private val engineMutex = Mutex()
    private var hasScannedDualAppsWithShizuku = false

    private val _uiState = MutableStateFlow(
        HyperPushUiState(
            isDarkTheme = preferences.isDarkTheme(),
            shizukuState = ShizukuHelper.detectState(appContext),
            isEngineActive = preferences.isEngineActive(),
            pushMode = preferences.getPushMode(),
            disableDeepDoze = preferences.isDisableDeepDoze(),
            googleFcmLock = preferences.isGoogleFcmLock(),
            heartbeatPing4m = preferences.isHeartbeatPing4m(),
            protectedPackages = preferences.getProtectedPackages(),
            totalPingsToday = preferences.getTotalPingsToday(),
            lastPingTimestamp = preferences.getLastPingTimestamp(),
            dozeStatusLabel = preferences.getDozeStatusLabel(),
            isPowerKeeperDisabled = preferences.isPowerKeeperDisabled(),
            recentCommandLogs = preferences.getRecentCommandLogs()
        )
    )
    val uiState: StateFlow<HyperPushUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == HyperPushPreferences.KEY_ENGINE_ACTIVE ||
            key == HyperPushPreferences.KEY_TOTAL_PINGS_TODAY ||
            key == HyperPushPreferences.KEY_LAST_PING_TIMESTAMP ||
            key == HyperPushPreferences.KEY_DOZE_STATUS ||
            key == HyperPushPreferences.KEY_POWERKEEPER_DISABLED ||
            key == HyperPushPreferences.KEY_COMMAND_LOGS
        ) {
            refreshTelemetryFromPrefs()
        }
    }

    init {
        preferences.registerListener(prefsListener)
        loadInstalledApps()
        refreshSystemStatuses()
    }

    override fun onCleared() {
        preferences.unregisterListener(prefsListener)
        super.onCleared()
    }

    fun refreshShizukuState() {
        val previous = _uiState.value.shizukuState
        val detected = ShizukuHelper.detectState(appContext)
        _uiState.update { it.copy(shizukuState = detected) }
        refreshTelemetryFromPrefs()
        if (detected == ShizukuState.LINKED) {
            refreshSystemStatuses()
            if (previous != ShizukuState.LINKED || !hasScannedDualAppsWithShizuku) {
                loadInstalledApps()
            }
        } else {
            hasScannedDualAppsWithShizuku = false
        }
    }

    fun refreshPowerKeeperStatus() {
        viewModelScope.launch {
            val disabled = engineController.refreshPowerKeeperStatus()
            _uiState.update {
                it.copy(
                    isPowerKeeperDisabled = disabled,
                    recentCommandLogs = preferences.getRecentCommandLogs()
                )
            }
        }
    }

    fun checkFcmPortReachability() {
        viewModelScope.launch {
            val reachable = engineController.checkFcmSocketReachable()
            _uiState.update { it.copy(fcmPortReachable = reachable) }
        }
    }

    private fun refreshTelemetryFromPrefs() {
        _uiState.update {
            it.copy(
                isEngineActive = preferences.isEngineActive(),
                heartbeatPing4m = preferences.isHeartbeatPing4m(),
                totalPingsToday = preferences.getTotalPingsToday(),
                lastPingTimestamp = preferences.getLastPingTimestamp(),
                dozeStatusLabel = preferences.getDozeStatusLabel(),
                isPowerKeeperDisabled = preferences.isPowerKeeperDisabled(),
                recentCommandLogs = preferences.getRecentCommandLogs()
            )
        }
    }

    private fun refreshSystemStatuses() {
        viewModelScope.launch {
            val doze = engineController.refreshDozeStatusIfLinked()
            val pkDisabled = engineController.refreshPowerKeeperStatus()
            _uiState.update {
                it.copy(
                    dozeStatusLabel = doze,
                    isPowerKeeperDisabled = pkDisabled,
                    recentCommandLogs = preferences.getRecentCommandLogs()
                )
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val shizukuReadyBeforeLoad = ShizukuShellExecutor.isShizukuReady()
            if (shizukuReadyBeforeLoad) {
                hasScannedDualAppsWithShizuku = true
            }
            val apps = appRepository.loadLaunchableApps()
            val validKeys = apps.map { it.uniqueKey }.toSet()
            val cleanedProtected = _uiState.value.protectedPackages.filter { key ->
                val (userId, _) = AppTargetKey.parse(key)
                if (userId == AppTargetKey.USER_DUAL && !shizukuReadyBeforeLoad) {
                    true
                } else {
                    key in validKeys
                }
            }.toSet()
            if (cleanedProtected != _uiState.value.protectedPackages) {
                preferences.setProtectedPackages(cleanedProtected)
            }
            val hasDual = apps.any { it.isDualApp }
            _uiState.update { state ->
                state.copy(
                    installedApps = apps,
                    protectedPackages = cleanedProtected,
                    appsFilter = if (!hasDual && state.appsFilter == AppsFilter.DUAL) {
                        AppsFilter.ALL
                    } else {
                        state.appsFilter
                    },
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
        val currentState = _uiState.value
        val nextActive = !currentState.isEngineActive
        val wasPkMode = currentState.pushMode == PushMode.MAX_PK_OFF || currentState.isPowerKeeperDisabled

        preferences.setEngineActive(nextActive)
        _uiState.update { it.copy(isEngineActive = nextActive) }

        runEngineTask {
            engineController.applyEngineConfig(
                config = currentConfig(),
                wasPowerKeeperMode = wasPkMode
            )
        }
    }

    fun selectPushMode(mode: PushMode) {
        val currentState = _uiState.value
        if (currentState.pushMode == mode) return

        if (mode == PushMode.MAX_PK_OFF) {
            val shizukuDetected = ShizukuHelper.detectState(appContext)
            _uiState.update { it.copy(shizukuState = shizukuDetected) }
            if (shizukuDetected != ShizukuState.LINKED || !ShizukuShellExecutor.isShizukuReady()) {
                _toastEvents.tryEmit(appContext.getString(R.string.toast_connect_shizuku_max))
                return
            }

            if (!currentState.isPowerKeeperDisabled) {
                _uiState.update { it.copy(showPowerKeeperConfirmDialog = true) }
                return
            }

            applyMaxPowerKeeperMode()
            return
        }

        val wasPkMode = currentState.pushMode == PushMode.MAX_PK_OFF || currentState.isPowerKeeperDisabled
        preferences.setPushMode(mode)
        _uiState.update { it.copy(pushMode = mode) }

        runEngineTask {
            engineController.applyEngineConfig(
                config = currentConfig(),
                wasPowerKeeperMode = wasPkMode
            )
        }
    }

    fun confirmDisablePowerKeeper() {
        _uiState.update { it.copy(showPowerKeeperConfirmDialog = false) }
        val shizukuDetected = ShizukuHelper.detectState(appContext)
        _uiState.update { it.copy(shizukuState = shizukuDetected) }
        if (shizukuDetected != ShizukuState.LINKED || !ShizukuShellExecutor.isShizukuReady()) {
            _toastEvents.tryEmit(appContext.getString(R.string.toast_connect_shizuku_max))
            return
        }
        applyMaxPowerKeeperMode()
    }

    fun dismissPowerKeeperDialog() {
        _uiState.update { it.copy(showPowerKeeperConfirmDialog = false) }
    }

    private fun applyMaxPowerKeeperMode() {
        preferences.setPushMode(PushMode.MAX_PK_OFF)
        preferences.setEngineActive(true)
        _uiState.update {
            it.copy(
                pushMode = PushMode.MAX_PK_OFF,
                isEngineActive = true
            )
        }
        runEngineTask {
            engineController.applyEngineConfig(currentConfig())
        }
    }

    fun restorePowerKeeperNow() {
        runEngineTask {
            val result = engineController.restorePowerKeeperNow()
            if (result.success && _uiState.value.pushMode == PushMode.MAX_PK_OFF) {
                preferences.setPushMode(PushMode.SHIZUKU)
                _uiState.update { it.copy(pushMode = PushMode.SHIZUKU) }
            }
            result
        }
    }

    fun setDisableDeepDoze(enabled: Boolean) {
        preferences.setDisableDeepDoze(enabled)
        _uiState.update { it.copy(disableDeepDoze = enabled) }
        val state = _uiState.value
        runEngineTask {
            engineController.applyDeepDozeToggle(
                enabled = enabled,
                isEngineActive = state.isEngineActive,
                mode = state.pushMode
            )
        }
    }

    fun setGoogleFcmLock(enabled: Boolean) {
        preferences.setGoogleFcmLock(enabled)
        _uiState.update { it.copy(googleFcmLock = enabled) }
        val state = _uiState.value
        runEngineTask {
            engineController.applyGoogleFcmLockToggle(
                enabled = enabled,
                isEngineActive = state.isEngineActive,
                mode = state.pushMode
            )
        }
    }

    fun setHeartbeatPing4m(enabled: Boolean) {
        preferences.setHeartbeatPing4m(enabled)
        _uiState.update { it.copy(heartbeatPing4m = enabled) }
        val state = _uiState.value
        runEngineTask {
            engineController.applyHeartbeatToggle(
                enabled = enabled,
                isEngineActive = state.isEngineActive,
                mode = state.pushMode
            )
        }
    }

    fun toggleAppProtected(appKey: String) {
        val normalizedKey = AppTargetKey.normalize(appKey)
        val current = _uiState.value.protectedPackages
        val willProtect = normalizedKey !in current
        val updated = if (willProtect) current + normalizedKey else current - normalizedKey
        preferences.setProtectedPackages(updated)
        _uiState.update { it.copy(protectedPackages = updated) }
        val state = _uiState.value
        runEngineTask {
            engineController.applyAppProtectionChange(
                appKey = normalizedKey,
                protect = willProtect,
                isEngineActive = state.isEngineActive,
                mode = state.pushMode,
                remainingProtectedKeys = updated
            )
        }
    }

    fun applyAllProtectedApps() {
        runEngineTask {
            engineController.applyAllProtectedApps(currentConfig())
        }
    }

    fun runDiagnosticsNow() {
        checkFcmPortReachability()
        runEngineTask {
            engineController.runDiagnosticsNow(currentConfig())
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectAppsFilter(filter: AppsFilter) {
        _uiState.update { it.copy(appsFilter = filter) }
    }

    private fun currentConfig(): PushEngineConfig {
        val state = _uiState.value
        return PushEngineConfig(
            isActive = state.isEngineActive,
            mode = state.pushMode,
            disableDeepDoze = state.disableDeepDoze,
            googleFcmLock = state.googleFcmLock,
            heartbeatPing4m = state.heartbeatPing4m,
            protectedPackages = state.protectedPackages
        )
    }

    private fun runEngineTask(block: suspend () -> EngineActionResult) {
        viewModelScope.launch {
            engineMutex.withLock {
                _uiState.update { it.copy(isExecutingEngine = true) }
                try {
                    val result = block()
                    refreshTelemetryFromPrefs()
                    if (result.message.isNotBlank()) {
                        _toastEvents.tryEmit(result.message)
                    }
                } finally {
                    _uiState.update { it.copy(isExecutingEngine = false) }
                }
            }
        }
    }
}
