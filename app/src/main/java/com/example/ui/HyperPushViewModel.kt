package com.example.ui

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.core.EngineActionResult
import com.example.core.PushEngineConfig
import com.example.core.PushEngineController
import com.example.core.PushMode
import com.example.core.ReleaseUpdateInfo
import com.example.core.ShizukuHelper
import com.example.core.ShizukuShellExecutor
import com.example.core.ShizukuState
import com.example.core.UpdateChecker
import com.example.data.AppTargetKey
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import com.example.data.InstalledAppInfo
import com.example.data.InstalledAppRepository
import com.example.service.SleepScheduleReceiver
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
    val score: Float, // 0f..1f
    val hasData: Boolean = false,
    val isToday: Boolean = false
)

data class HyperPushUiState(
    val isDarkTheme: Boolean = false,
    val shizukuState: ShizukuState = ShizukuState.NOT_INSTALLED,
    val isEngineActive: Boolean = false,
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
    val fcmPulseBars: List<Float> = List(7) { 0f },
    val weeklyDelivery: List<WeeklyDeliveryPoint> = emptyList(),
    val isExecutingEngine: Boolean = false,
    val availableUpdate: ReleaseUpdateInfo? = null,
    val isCheckingForUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float? = null,
    val sleepScheduleEnabled: Boolean = false,
    val sleepStartHour: Int = HyperPushPreferences.DEFAULT_SLEEP_START_HOUR,
    val sleepEndHour: Int = HyperPushPreferences.DEFAULT_SLEEP_END_HOUR,
    val lowBatteryPauseEnabled: Boolean = true,
    val heartbeatIntervalMinutes: Int = HyperPushPreferences.DEFAULT_HEARTBEAT_INTERVAL_MINUTES,
    val dozeModeType: String = HyperPushPreferences.DOZE_MODE_DEEP_ONLY,
    val disableAppFreezer: Boolean = false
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
            recentCommandLogs = preferences.getRecentCommandLogs(),
            fcmPulseBars = preferences.getRecentPulseCycles(),
            weeklyDelivery = loadWeeklyDeliveryPoints(),
            sleepScheduleEnabled = preferences.isSleepScheduleEnabled(),
            sleepStartHour = preferences.getSleepStartHour(),
            sleepEndHour = preferences.getSleepEndHour(),
            lowBatteryPauseEnabled = preferences.isLowBatteryPauseEnabled(),
            heartbeatIntervalMinutes = preferences.getHeartbeatIntervalMinutes(),
            dozeModeType = preferences.getDozeModeType(),
            disableAppFreezer = preferences.isDisableAppFreezer()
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
            key == HyperPushPreferences.KEY_COMMAND_LOGS ||
            key == HyperPushPreferences.KEY_PULSE_CYCLES ||
            key == HyperPushPreferences.KEY_TELEMETRY_UPDATED
        ) {
            refreshTelemetryFromPrefs()
        }
    }

    init {
        preferences.registerListener(prefsListener)
        loadInstalledApps()
        refreshSystemStatuses()
        checkForUpdates(manual = false)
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
            _uiState.update {
                it.copy(
                    fcmPortReachable = reachable,
                    fcmPulseBars = preferences.getRecentPulseCycles(),
                    weeklyDelivery = loadWeeklyDeliveryPoints()
                )
            }
        }
    }

    private fun loadWeeklyDeliveryPoints(): List<WeeklyDeliveryPoint> {
        return preferences.getLast7DaysDelivery().map { stat ->
            WeeklyDeliveryPoint(
                dayLabel = stat.dayLabel,
                score = stat.score,
                hasData = stat.hasData,
                isToday = stat.isToday
            )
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
                recentCommandLogs = preferences.getRecentCommandLogs(),
                fcmPulseBars = preferences.getRecentPulseCycles(),
                weeklyDelivery = loadWeeklyDeliveryPoints()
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

    fun setSleepScheduleEnabled(enabled: Boolean) {
        preferences.setSleepScheduleEnabled(enabled)
        if (!enabled) {
            preferences.setSleepingNow(false)
            SleepScheduleReceiver.cancelAlarms(appContext)
        } else {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        }
        _uiState.update { it.copy(sleepScheduleEnabled = enabled) }
        val msg = if (enabled) {
            "Sleep Schedule active (${String.format("%02d:00", _uiState.value.sleepStartHour)}–${String.format("%02d:00", _uiState.value.sleepEndHour)})"
        } else {
            "Sleep Schedule disabled"
        }
        _toastEvents.tryEmit(msg)
    }

    fun setSleepStartHour(hour: Int) {
        val safe = hour.coerceIn(0, 23)
        preferences.setSleepStartHour(safe)
        _uiState.update { it.copy(sleepStartHour = safe) }
        if (_uiState.value.sleepScheduleEnabled) {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        }
    }

    fun setSleepEndHour(hour: Int) {
        val safe = hour.coerceIn(0, 23)
        preferences.setSleepEndHour(safe)
        _uiState.update { it.copy(sleepEndHour = safe) }
        if (_uiState.value.sleepScheduleEnabled) {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        }
    }

    fun setLowBatteryPauseEnabled(enabled: Boolean) {
        preferences.setLowBatteryPauseEnabled(enabled)
        if (!enabled) {
            preferences.setLowBatteryPaused(false)
        }
        _uiState.update { it.copy(lowBatteryPauseEnabled = enabled) }
    }

    fun setHeartbeatIntervalMinutes(minutes: Int) {
        preferences.setHeartbeatIntervalMinutes(minutes)
        val safe = preferences.getHeartbeatIntervalMinutes()
        _uiState.update { it.copy(heartbeatIntervalMinutes = safe) }
        val state = _uiState.value
        runEngineTask {
            engineController.applyHeartbeatIntervalChange(
                intervalMinutes = safe,
                isEngineActive = state.isEngineActive,
                mode = state.pushMode,
                heartbeatEnabled = state.heartbeatPing4m
            )
        }
    }

    fun setDozeModeType(mode: String) {
        preferences.setDozeModeType(mode)
        val safe = preferences.getDozeModeType()
        _uiState.update { it.copy(dozeModeType = safe) }
        val state = _uiState.value
        runEngineTask {
            engineController.applyDozeModeChange(
                isEngineActive = state.isEngineActive,
                mode = state.pushMode,
                dozeBlockerEnabled = state.disableDeepDoze
            )
        }
    }

    fun setDisableAppFreezer(enabled: Boolean) {
        preferences.setDisableAppFreezer(enabled)
        _uiState.update { it.copy(disableAppFreezer = enabled) }
        val state = _uiState.value
        runEngineTask {
            engineController.applyAppFreezerChange(
                disableFreezer = enabled,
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

    fun checkForUpdates(manual: Boolean) {
        val current = _uiState.value
        if (current.isCheckingForUpdate || current.isDownloadingUpdate) return

        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingForUpdate = true) }
            try {
                val release = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                if (release != null) {
                    val skippedVersion = preferences.getSkippedUpdateVersion()
                    if (manual || release.versionName != skippedVersion) {
                        _uiState.update { it.copy(availableUpdate = release) }
                    }
                } else if (manual) {
                    _toastEvents.tryEmit(appContext.getString(R.string.update_latest_toast))
                }
            } finally {
                _uiState.update { it.copy(isCheckingForUpdate = false) }
            }
        }
    }

    fun skipAvailableUpdate() {
        val state = _uiState.value
        if (state.isDownloadingUpdate) return
        val version = state.availableUpdate?.versionName
        if (!version.isNullOrBlank()) {
            preferences.setSkippedUpdateVersion(version)
        }
        _uiState.update { it.copy(availableUpdate = null) }
    }

    fun dismissAvailableUpdate() {
        if (_uiState.value.isDownloadingUpdate) return
        _uiState.update { it.copy(availableUpdate = null) }
    }

    fun startUpdateInstall() {
        val state = _uiState.value
        val info = state.availableUpdate ?: return
        if (state.isDownloadingUpdate) return

        if (!info.isApkAsset) {
            UpdateChecker.openReleaseInBrowser(appContext, info.htmlUrl)
            _uiState.update { it.copy(availableUpdate = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateDownloadProgress = null
                )
            }
            try {
                val apkFile = UpdateChecker.downloadApk(
                    context = appContext,
                    downloadUrl = info.downloadUrl,
                    versionName = info.versionName,
                    onProgress = { progress ->
                        _uiState.update { it.copy(updateDownloadProgress = progress) }
                    }
                )
                if (apkFile != null && UpdateChecker.launchApkInstaller(appContext, apkFile)) {
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateDownloadProgress = null,
                            availableUpdate = null
                        )
                    }
                } else {
                    _toastEvents.tryEmit(
                        appContext.getString(R.string.update_fallback_browser_toast)
                    )
                    UpdateChecker.openReleaseInBrowser(appContext, info.htmlUrl)
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateDownloadProgress = null,
                            availableUpdate = null
                        )
                    }
                }
            } catch (_: Throwable) {
                _toastEvents.tryEmit(
                    appContext.getString(R.string.update_fallback_browser_toast)
                )
                UpdateChecker.openReleaseInBrowser(appContext, info.htmlUrl)
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = null,
                        availableUpdate = null
                    )
                }
            }
        }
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
