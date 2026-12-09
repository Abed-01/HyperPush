package com.example.ui

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.core.EngineActionResult
import com.example.core.PushDiagnosticResult
import com.example.core.PushEngineConfig
import com.example.core.PushEngineController
import com.example.core.PushLatencyProber
import com.example.core.PushMode
import com.example.core.ReleaseUpdateInfo
import com.example.core.RomDetector
import com.example.core.RomProfile
import com.example.core.RomType
import com.example.core.ShizukuHelper
import com.example.core.ShizukuShellExecutor
import com.example.core.ShizukuState
import com.example.core.SmartProfile
import com.example.core.SmartProfileManager
import com.example.core.UpdateChecker
import com.example.data.AppTargetKey
import com.example.data.CnDebloaterRepository
import com.example.data.DebloatAppItem
import com.example.data.EngineCommandLog
import com.example.data.HourlyUptimeSlot
import com.example.data.HyperPushPreferences
import com.example.data.InstalledAppInfo
import com.example.data.InstalledAppRepository
import com.example.service.CallWakeReapplyWorker
import com.example.service.PushNotificationListener
import com.example.service.SleepScheduleReceiver
import com.example.ui.components.FeaturePickerType
import com.example.widget.HyperPushWidgetProvider
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext

enum class AppsFilter {
    ALL,
    PROTECTED,
    DUAL
}

private val SUGGESTED_CRITICAL_PACKAGES = listOf(
    "org.telegram.messenger",
    "com.whatsapp",
    "com.facebook.orca",
    "org.thoughtcrime.securesms",
    "com.discord",
    "com.viber.voip",
    "com.Slack",
    "com.bKash.customerapp",
    "com.konasl.nagad",
    "com.dbbl.nexus.pay"
)

enum class AppPresetCategory(
    val labelResId: Int,
    val displayName: String,
    val packages: Set<String>
) {
    MESSAGING(
        labelResId = R.string.preset_messaging,
        displayName = "Messaging",
        packages = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.facebook.orca",
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.thunderdog.challegram",
            "com.viber.voip",
            "org.thoughtcrime.securesms",
            "com.discord",
            "com.google.android.gm",
            "com.microsoft.office.outlook",
            "com.tencent.mm",
            "com.tencent.mobileqq",
            "jp.naver.line.android",
            "com.instagram.android",
            "com.snapchat.android"
        )
    ),
    DOWNLOADS(
        labelResId = R.string.preset_downloads,
        displayName = "Downloads",
        packages = setOf(
            "com.android.chrome",
            "com.brave.browser",
            "com.microsoft.emmx",
            "org.mozilla.firefox",
            "com.opera.browser",
            "com.dv.adm",
            "com.dv.get",
            "idm.internet.download.manager",
            "idm.internet.download.manager.plus",
            "com.android.providers.downloads",
            "com.android.providers.downloads.ui"
        )
    ),
    VPN(
        labelResId = R.string.preset_vpn,
        displayName = "VPN",
        packages = setOf(
            "com.cloudflare.onedotonedotonedotone",
            "ch.protonvpn.android",
            "com.adguard.android",
            "moe.nb4a",
            "com.v2ray.ang",
            "com.wireguard.android",
            "com.tailscale.ipn",
            "net.openvpn.openvpn"
        )
    ),
    WATCH(
        labelResId = R.string.preset_watch,
        displayName = "Watch",
        packages = setOf(
            "com.huami.watch.hmwatchmanager",
            "com.xiaomi.wearable",
            "com.mi.health",
            "com.samsung.android.app.watchmanager",
            "com.huawei.health",
            "nodomain.freeyourgadget.gadgetbridge",
            "com.google.android.apps.fitness"
        )
    )
}

data class WeeklyDeliveryPoint(
    val dayLabel: String,
    val score: Float,
    val hasData: Boolean = false,
    val isToday: Boolean = false
)

data class ReadinessCheckItem(
    val id: String,
    val label: String,
    val passed: Boolean
)

enum class CheckBadgeStatus {
    PASS,
    WARN,
    FAIL
}

data class SystemDiagnosticRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val status: CheckBadgeStatus
)

data class FiveLayerCheckState(
    val isRunning: Boolean = false,
    val rows: List<SystemDiagnosticRow> = emptyList(),
    val lastCheckedMs: Long = 0L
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
    val appStandbyBuckets: Map<String, String> = emptyMap(),
    val searchQuery: String = "",
    val appsFilter: AppsFilter = AppsFilter.ALL,
    val totalPingsToday: Int = 0,
    val lastPingTimestamp: Long = 0L,
    val dozeStatusLabel: String = "Unknown",
    val fcmPortReachable: Boolean? = null,
    val pushDiagnostic: PushDiagnosticResult? = null,
    val isRunningDiagnostic: Boolean = false,
    val recentCommandLogs: List<EngineCommandLog> = emptyList(),
    val fcmPulseBars: List<Float> = List(7) { 0f },
    val weeklyDelivery: List<WeeklyDeliveryPoint> = emptyList(),
    val isExecutingEngine: Boolean = false,
    val availableUpdate: ReleaseUpdateInfo? = null,
    val isCheckingForUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float? = null,
    val sleepScheduleEnabled: Boolean = true,
    val sleepStartHour: Int = HyperPushPreferences.DEFAULT_SLEEP_START_HOUR,
    val sleepEndHour: Int = HyperPushPreferences.DEFAULT_SLEEP_END_HOUR,
    val lowBatteryPauseEnabled: Boolean = true,
    val heartbeatIntervalMinutes: Int = HyperPushPreferences.DEFAULT_HEARTBEAT_INTERVAL_MINUTES,
    val dozeModeType: String = HyperPushPreferences.DOZE_MODE_DEEP_ONLY,
    val downloadGuardEnabled: Boolean = true,
    val callWakeFixEnabled: Boolean = true,
    val preventAppFreezeEnabled: Boolean = false,
    val cloudBackupSyncEnabled: Boolean = false,
    val gboardInPasswordsEnabled: Boolean = true,
    val smsOtpAutoFillEnabled: Boolean = true,
    val autoReapplyOnShizuku: Boolean = true,
    val contactsSyncGuardEnabled: Boolean = true,
    // [DEMO 4] Silence Chinese Spam state
    val silenceCnSpamEnabled: Boolean = false,
    // [DEMO 7] Fix Link Hijack state
    val fixLinkHijackEnabled: Boolean = false,
    val downloadGuardApps: Set<String> = emptySet(),
    val callWakeApps: Set<String> = emptySet(),
    val callWakeBlockedApps: Set<String> = emptySet(),
    val miuiLockScreenPermGranted: Boolean = true,
    val antiFreezeApps: Set<String> = emptySet(),
    val cloudBackupApps: Set<String> = emptySet(),
    val contactsGuardApps: Set<String> = emptySet(),
    val debloatItems: List<DebloatAppItem> = emptyList(),
    val isScanningDebloat: Boolean = false,
    val isRunningDebloat: Boolean = false,
    val hasAlternativeKeyboard: Boolean = false,
    val disableAppStandbyEnabled: Boolean = true,
    val bypassPhantomKillerEnabled: Boolean = true,
    val idleScanGuardEnabled: Boolean = false,
    val screenOffPushCountToday: Int = 0,
    val isNotificationListenerEnabled: Boolean = false,
    val savedCleanedBloatPackages: Set<String> = emptySet(),
    val romType: RomType = RomType.CHINA,
    // [DEMO 1] Multi-brand ROM profile
    val romProfile: RomProfile = RomProfile.XIAOMI_HYPEROS_CN,
    val fcmLatencyMs: Long? = null,
    val fcmPort: Int = PushLatencyProber.DEFAULT_PORT,
    val isProbingLatency: Boolean = false,
    val activeProfileId: String = HyperPushPreferences.DEFAULT_ACTIVE_PROFILE,
    val lowBatteryThreshold: Int = HyperPushPreferences.DEFAULT_LOW_BATTERY_THRESHOLD,
    val dismissedSuggestedPackages: Set<String> = emptySet(),
    val isSleepingNow: Boolean = false,
    val isLowBatteryPaused: Boolean = false,
    val hourlyUptime: List<HourlyUptimeSlot> = (0..23).map { HourlyUptimeSlot(hour = it) },
    val fiveLayerCheck: FiveLayerCheckState = FiveLayerCheckState()
) {
    val isCheckingUpdate: Boolean
        get() = isCheckingForUpdate

    val suggestedNewApp: InstalledAppInfo?
        get() {
            if (installedApps.isEmpty()) return null
            val installedByPkg = installedApps
                .sortedBy { it.isDualApp }
                .groupBy { it.packageName }
            for (pkg in SUGGESTED_CRITICAL_PACKAGES) {
                if (pkg in dismissedSuggestedPackages) continue
                val candidates = installedByPkg[pkg] ?: continue
                val unprotected = candidates.firstOrNull { it.uniqueKey !in protectedPackages }
                if (unprotected != null) return unprotected
            }
            return null
        }

    val activeSmartProfile: SmartProfile?
        get() = SmartProfileManager.profileById(activeProfileId)

    val readinessChecks: List<ReadinessCheckItem>
        get() {
            val exemptedOk = protectedPackages.isNotEmpty() && (
                appStandbyBuckets.values.any { it == "EXEMPT" || it == "ACTIVE" } ||
                    (isEngineActive && shizukuState == ShizukuState.LINKED && appStandbyBuckets.isEmpty())
                )
            val base = mutableListOf(
                ReadinessCheckItem("shizuku", "Shizuku Linked", shizukuState == ShizukuState.LINKED),
                ReadinessCheckItem("port_5228", "Port 5228", fcmPortReachable == true),
                ReadinessCheckItem("exempted_apps", "Apps Exempted", exemptedOk),
                ReadinessCheckItem("fcm_lock", "FCM Stack Lock", googleFcmLock && isEngineActive),
                ReadinessCheckItem("app_standby", "App Standby Off", disableAppStandbyEnabled),
                ReadinessCheckItem("phantom_killer", "Phantom Bypass", bypassPhantomKillerEnabled)
            )
            if (romType == RomType.CHINA) {
                val bloatCleaned = debloatItems.any { it.isRemoved } || savedCleanedBloatPackages.isNotEmpty()
                val callWakeReady = callWakeFixEnabled
                base.add(ReadinessCheckItem("cn_bloat", "CN Bloat Cleaned", bloatCleaned))
                base.add(ReadinessCheckItem("call_wake", "Call Wake Ready", callWakeReady))
            }
            return base
        }

    val readinessScorePercent: Int
        get() {
            val checks = readinessChecks
            if (checks.isEmpty()) return 0
            return ((checks.count { it.passed } * 100f) / checks.size.toFloat())
                .roundToInt()
                .coerceIn(0, 100)
        }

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

    fun selectedAppsFor(type: FeaturePickerType): Set<String> = when (type) {
        FeaturePickerType.DOWNLOAD_GUARD -> downloadGuardApps
        FeaturePickerType.CALL_WAKE -> callWakeApps
        FeaturePickerType.ANTI_FREEZE -> antiFreezeApps
        FeaturePickerType.CLOUD_BACKUP -> cloudBackupApps
        FeaturePickerType.CONTACTS_GUARD -> contactsGuardApps
    }
}

class HyperPushViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = HyperPushPreferences(appContext)
    private val appRepository = InstalledAppRepository(appContext)
    private val engineController = PushEngineController(appContext, preferences)
    private val engineMutex = Mutex()
    private var hasScannedDualAppsWithShizuku = false
    private var hasAutoReappliedThisBinderSession = false
    private var pendingManualUpdatePopup = false
    private var hasProbedFcmOnColdStart = false

    private val detectedRomInfo = RomDetector.detect(appContext)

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
            recentCommandLogs = preferences.getRecentCommandLogs(),
            fcmPulseBars = preferences.getRecentPulseCycles(),
            weeklyDelivery = loadWeeklyDeliveryPoints(),
            sleepScheduleEnabled = preferences.isSleepScheduleEnabled(),
            sleepStartHour = preferences.getSleepStartHour(),
            sleepEndHour = preferences.getSleepEndHour(),
            lowBatteryPauseEnabled = preferences.isLowBatteryPauseEnabled(),
            heartbeatIntervalMinutes = preferences.getHeartbeatIntervalMinutes(),
            dozeModeType = preferences.getDozeModeType(),
            downloadGuardEnabled = preferences.isDownloadGuardEnabled(),
            callWakeFixEnabled = preferences.isCallWakeFixEnabled(),
            preventAppFreezeEnabled = preferences.isPreventAppFreezeEnabled(),
            cloudBackupSyncEnabled = preferences.isCloudBackupSyncEnabled(),
            gboardInPasswordsEnabled = preferences.isGboardInPasswordsEnabled(),
            smsOtpAutoFillEnabled = preferences.isSmsOtpAutoFillEnabled(),
            autoReapplyOnShizuku = preferences.isAutoReapplyOnShizuku(),
            contactsSyncGuardEnabled = preferences.isContactsSyncGuardEnabled(),
            // [DEMO 4]
            silenceCnSpamEnabled = preferences.isSilenceCnSpamEnabled(),
            // [DEMO 7]
            fixLinkHijackEnabled = preferences.isFixLinkHijackEnabled(),
            downloadGuardApps = preferences.getDownloadGuardApps(),
            callWakeApps = preferences.getCallWakeApps(),
            antiFreezeApps = preferences.getAntiFreezeApps(),
            cloudBackupApps = preferences.getCloudBackupApps(),
            contactsGuardApps = preferences.getContactsGuardApps(),
            disableAppStandbyEnabled = preferences.isDisableAppStandbyEnabled(),
            bypassPhantomKillerEnabled = preferences.isBypassPhantomKillerEnabled(),
            idleScanGuardEnabled = preferences.isIdleScanGuardEnabled(),
            screenOffPushCountToday = preferences.getScreenOffPushCountToday(),
            isNotificationListenerEnabled = PushNotificationListener.isNotificationAccessGranted(appContext),
            savedCleanedBloatPackages = preferences.getSavedCleanedBloatPackages(),
            romType = detectedRomInfo.type,
            // [DEMO 1]
            romProfile = detectedRomInfo.profile,
            fcmLatencyMs = preferences.getLastFcmLatencyMs(),
            fcmPort = preferences.getLastFcmPort(),
            activeProfileId = preferences.getActiveProfileId(),
            lowBatteryThreshold = preferences.getLowBatteryThreshold(),
            dismissedSuggestedPackages = preferences.getDismissedSuggestedPackages(),
            isSleepingNow = preferences.isSleepingNow(),
            isLowBatteryPaused = preferences.isLowBatteryPaused(),
            hourlyUptime = preferences.getHourlyUptime24h()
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
            key == HyperPushPreferences.KEY_COMMAND_LOGS ||
            key == HyperPushPreferences.KEY_PULSE_CYCLES ||
            key == HyperPushPreferences.KEY_TELEMETRY_UPDATED ||
            key == HyperPushPreferences.KEY_LAST_FCM_LATENCY_MS ||
            key == HyperPushPreferences.KEY_LAST_FCM_PORT ||
            key == HyperPushPreferences.KEY_SCREEN_OFF_PUSH_COUNT_TODAY ||
            key == HyperPushPreferences.KEY_SLEEPING_NOW ||
            key == HyperPushPreferences.KEY_LOW_BATTERY_PAUSED_NOW ||
            key == HyperPushPreferences.KEY_UPTIME_24H_JSON
        ) {
            refreshTelemetryFromPrefs()
        }
    }

    init {
        preferences.registerListener(prefsListener)
        loadInstalledApps()
        refreshSystemStatuses()
        refreshStandbyBuckets()
        checkForUpdates(manual = false)
    }

    override fun onCleared() {
        preferences.unregisterListener(prefsListener)
        super.onCleared()
    }

    fun onShizukuBinderReceived() {
        refreshShizukuState(fromBinderReceived = true)
    }

    fun onShizukuBinderDead() {
        hasAutoReappliedThisBinderSession = false
        refreshShizukuState(fromBinderReceived = false)
    }

    fun refreshShizukuState(fromBinderReceived: Boolean = false) {
        val previous = _uiState.value.shizukuState
        val detected = ShizukuHelper.detectState(appContext)
        _uiState.update { it.copy(shizukuState = detected) }
        refreshTelemetryFromPrefs()
        if (detected == ShizukuState.LINKED && ShizukuShellExecutor.isShizukuReady()) {
            refreshSystemStatuses()
            refreshStandbyBuckets()
            if (previous != ShizukuState.LINKED || !hasScannedDualAppsWithShizuku) {
                loadInstalledApps()
            }
            if (!hasAutoReappliedThisBinderSession &&
                (fromBinderReceived || previous != ShizukuState.LINKED)
            ) {
                hasAutoReappliedThisBinderSession = true
                if (preferences.isAutoReapplyOnShizuku() && preferences.isEngineEnabled()) {
                    runEngineTask {
                        val protectedApps = preferences.getProtectedPackages()
                        if (protectedApps.isNotEmpty()) {
                            ShizukuShellExecutor.healDriftedProtectedApps(
                                context = appContext,
                                protectedKeys = protectedApps,
                                preferences = preferences
                            )
                        }
                        val res = engineController.autoReapplyOnShizukuStart()
                        refreshStandbyBuckets()
                        res
                    }
                } else {
                    viewModelScope.launch {
                        if (preferences.isCallWakeFixEnabled()) {
                            engineController.reapplyCallWakeSilently()
                        }
                        val protectedApps = preferences.getProtectedPackages()
                        if (preferences.isEngineActive() && protectedApps.isNotEmpty()) {
                            val healed = ShizukuShellExecutor.healDriftedProtectedApps(
                                context = appContext,
                                protectedKeys = protectedApps,
                                preferences = preferences
                            )
                            if (healed > 0) {
                                refreshStandbyBuckets()
                                refreshTelemetryFromPrefs()
                            }
                        }
                    }
                }
            }
        } else {
            hasScannedDualAppsWithShizuku = false
            hasAutoReappliedThisBinderSession = false
        }
    }

    fun refreshStandbyBuckets(targetKeys: Set<String> = _uiState.value.protectedPackages) {
        if (!ShizukuShellExecutor.isShizukuReady()) return
        viewModelScope.launch {
            val buckets = engineController.fetchStandbyBuckets(targetKeys)
            _uiState.update { it.copy(appStandbyBuckets = buckets) }
        }
    }

    fun runPushStackDiagnostic() {
        if (_uiState.value.isRunningDiagnostic) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDiagnostic = true) }
            try {
                val diag = engineController.runPushDiagnostic()
                _uiState.update {
                    it.copy(
                        pushDiagnostic = diag,
                        fcmPortReachable = diag.port5228Reachable,
                        fcmLatencyMs = diag.fcmLatencyMs ?: it.fcmLatencyMs,
                        fcmPort = diag.fcmPort,
                        dozeStatusLabel = diag.dozeLabel,
                        fcmPulseBars = preferences.getRecentPulseCycles(),
                        weeklyDelivery = loadWeeklyDeliveryPoints()
                    )
                }
            } finally {
                _uiState.update { it.copy(isRunningDiagnostic = false) }
            }
        }
    }

    fun runFiveLayerDiagnostics() {
        if (_uiState.value.fiveLayerCheck.isRunning) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(fiveLayerCheck = it.fiveLayerCheck.copy(isRunning = true))
            }
            try {
                val (rows, probe, detectedShizuku) = withContext(Dispatchers.IO) {
                    val shizukuDetected = ShizukuHelper.detectState(appContext)
                    val shizukuActive = shizukuDetected == ShizukuState.LINKED &&
                        ShizukuShellExecutor.isShizukuReady()

                    val tcpProbe = PushLatencyProber.probeMtalk5228()
                    preferences.setLastFcmLatencyMs(tcpProbe.latencyMs)
                    preferences.setLastFcmPort(tcpProbe.port)
                    preferences.recordTelemetryCycle(
                        success = tcpProbe.reachable,
                        nowMs = tcpProbe.timestampMs
                    )

                    val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                    val exactAlarmOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching { alarmManager?.canScheduleExactAlarms() == true }.getOrDefault(false)
                    } else {
                        true
                    }
                    val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    val dozeWhitelistOk = runCatching {
                        powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) == true
                    }.getOrDefault(false)

                    val gmsEnabled = ShizukuShellExecutor.isPackageInstalledAndEnabled(
                        appContext,
                        "com.google.android.gms"
                    )
                    val gmsBucket = if (shizukuActive) {
                        ShizukuShellExecutor.getStandbyBucket("com.google.android.gms")
                    } else {
                        null
                    }
                    val gmsPipeActive = when {
                        gmsBucket != null -> gmsBucket == "EXEMPT" || gmsBucket == "ACTIVE"
                        else -> gmsEnabled && preferences.isGoogleFcmLock()
                    }

                    val protectedCount = preferences.getProtectedPackages().size

                    val builtRows = listOf(
                        SystemDiagnosticRow(
                            id = "shizuku_binder",
                            title = appContext.getString(R.string.diag_layer_shizuku),
                            subtitle = if (shizukuActive) {
                                "Privileged shell bridge ready"
                            } else {
                                "Open Shizuku to authorize bridge"
                            },
                            badgeLabel = if (shizukuActive) "Active" else "Disconnected",
                            status = if (shizukuActive) CheckBadgeStatus.PASS else CheckBadgeStatus.FAIL
                        ),
                        SystemDiagnosticRow(
                            id = "tcp_5228",
                            title = appContext.getString(R.string.diag_layer_tcp5228),
                            subtitle = if (tcpProbe.reachable) {
                                "mtalk.google.com:${tcpProbe.port} reachable"
                            } else {
                                "FCM socket probe timed out"
                            },
                            badgeLabel = if (tcpProbe.reachable && tcpProbe.latencyMs != null) {
                                "${tcpProbe.latencyMs} ms"
                            } else {
                                "Timeout"
                            },
                            status = when {
                                !tcpProbe.reachable || tcpProbe.latencyMs == null -> CheckBadgeStatus.FAIL
                                tcpProbe.latencyMs > 250L -> CheckBadgeStatus.WARN
                                else -> CheckBadgeStatus.PASS
                            }
                        ),
                        SystemDiagnosticRow(
                            id = "self_immunity",
                            title = appContext.getString(R.string.diag_layer_self_immunity),
                            subtitle = "Exact Alarm ${if (exactAlarmOk) "OK" else "Off"} · Doze ${if (dozeWhitelistOk) "Exempt" else "Limited"}",
                            badgeLabel = when {
                                exactAlarmOk && dozeWhitelistOk -> "Exempt"
                                exactAlarmOk || dozeWhitelistOk -> "Partial"
                                else -> "Restricted"
                            },
                            status = when {
                                exactAlarmOk && dozeWhitelistOk -> CheckBadgeStatus.PASS
                                exactAlarmOk || dozeWhitelistOk -> CheckBadgeStatus.WARN
                                else -> CheckBadgeStatus.FAIL
                            }
                        ),
                        SystemDiagnosticRow(
                            id = "gms_pipe",
                            title = appContext.getString(R.string.diag_layer_gms_pipe),
                            subtitle = if (gmsBucket != null) {
                                "com.google.android.gms · Bucket $gmsBucket"
                            } else {
                                "com.google.android.gms"
                            },
                            badgeLabel = if (gmsPipeActive) "ACTIVE" else "Restricted",
                            status = if (gmsPipeActive) CheckBadgeStatus.PASS else CheckBadgeStatus.FAIL
                        ),
                        SystemDiagnosticRow(
                            id = "guarded_apps",
                            title = appContext.getString(R.string.diag_layer_guarded_apps),
                            subtitle = if (protectedCount > 0) {
                                "Exempted from OEM background kills"
                            } else {
                                "Add messaging apps in Apps tab"
                            },
                            badgeLabel = "$protectedCount Protected",
                            status = if (protectedCount > 0) CheckBadgeStatus.PASS else CheckBadgeStatus.WARN
                        )
                    )
                    Triple(builtRows, tcpProbe, shizukuDetected)
                }

                HyperPushWidgetProvider.requestUpdate(appContext)
                _uiState.update {
                    it.copy(
                        shizukuState = detectedShizuku,
                        fcmPortReachable = probe.reachable,
                        fcmLatencyMs = probe.latencyMs,
                        fcmPort = probe.port,
                        fcmPulseBars = preferences.getRecentPulseCycles(),
                        weeklyDelivery = loadWeeklyDeliveryPoints(),
                        hourlyUptime = preferences.getHourlyUptime24h(),
                        fiveLayerCheck = FiveLayerCheckState(
                            isRunning = false,
                            rows = rows,
                            lastCheckedMs = System.currentTimeMillis()
                        )
                    )
                }
            } finally {
                _uiState.update {
                    it.copy(fiveLayerCheck = it.fiveLayerCheck.copy(isRunning = false))
                }
            }
        }
    }

    fun checkFcmPortReachability() {
        val current = _uiState.value
        if (hasProbedFcmOnColdStart && current.fcmLatencyMs != null) {
            return
        }
        hasProbedFcmOnColdStart = true
        probeFcmLatencyNow(
            logToConsole = false,
            showProbingState = current.fcmLatencyMs == null
        )
    }

    fun probeFcmLatencyNow(
        logToConsole: Boolean = true,
        showProbingState: Boolean = true
    ) {
        if (_uiState.value.isProbingLatency) return
        hasProbedFcmOnColdStart = true
        viewModelScope.launch {
            if (showProbingState) {
                _uiState.update { it.copy(isProbingLatency = true) }
            }
            try {
                val res = PushLatencyProber.probeMtalk5228()
                preferences.setLastFcmLatencyMs(res.latencyMs)
                preferences.setLastFcmPort(res.port)
                preferences.recordTelemetryCycle(success = res.reachable, nowMs = res.timestampMs)
                if (logToConsole) {
                    preferences.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = res.timestampMs,
                            command = "probe mtalk.google.com:${res.port}",
                            success = res.reachable,
                            detail = res.latencyMs?.let { "TCP connected in $it ms (port ${res.port})" }
                                ?: "FCM ports unreachable"
                        )
                    )
                }
                // [DEMO 7] Update home-screen widget with latest probe latency
                HyperPushWidgetProvider.requestUpdate(appContext)
                _uiState.update {
                    it.copy(
                        fcmPortReachable = res.reachable,
                        fcmLatencyMs = res.latencyMs,
                        fcmPort = res.port,
                        fcmPulseBars = preferences.getRecentPulseCycles(),
                        weeklyDelivery = loadWeeklyDeliveryPoints(),
                        recentCommandLogs = preferences.getRecentCommandLogs()
                    )
                }
            } finally {
                if (showProbingState) {
                    _uiState.update { it.copy(isProbingLatency = false) }
                }
            }
        }
    }

    fun selectSmartProfile(profile: SmartProfile) {
        val currentMode = _uiState.value.pushMode
        SmartProfileManager.applyPresetToPreferences(profile, preferences, currentMode)
        preferences.setActiveProfileId(profile.id)
        if (preferences.isSleepScheduleEnabled()) {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        } else {
            SleepScheduleReceiver.cancelAlarms(appContext)
        }
        _uiState.update {
            it.copy(
                activeProfileId = profile.id,
                dozeModeType = preferences.getDozeModeType(),
                disableDeepDoze = preferences.isDisableDeepDoze(),
                googleFcmLock = preferences.isGoogleFcmLock(),
                sleepScheduleEnabled = preferences.isSleepScheduleEnabled(),
                sleepStartHour = preferences.getSleepStartHour(),
                sleepEndHour = preferences.getSleepEndHour(),
                lowBatteryPauseEnabled = preferences.isLowBatteryPauseEnabled(),
                lowBatteryThreshold = preferences.getLowBatteryThreshold(),
                heartbeatIntervalMinutes = preferences.getHeartbeatIntervalMinutes(),
                heartbeatPing4m = preferences.isHeartbeatPing4m(),
                callWakeFixEnabled = preferences.isCallWakeFixEnabled()
            )
        }
        val state = _uiState.value
        runEngineTask {
            if (state.isEngineActive) {
                engineController.applyEngineConfig(currentConfig())
            }
            refreshStandbyBuckets()
            EngineActionResult(
                success = true,
                message = "Applied ${profile.title} profile"
            )
        }
    }

    fun selectCustomProfile() {
        markCustomProfile()
    }

    private fun markCustomProfile() {
        if (_uiState.value.activeProfileId != SmartProfileManager.CUSTOM_ID) {
            preferences.setActiveProfileId(SmartProfileManager.CUSTOM_ID)
            _uiState.update { it.copy(activeProfileId = SmartProfileManager.CUSTOM_ID) }
        }
    }

    fun optimizeGlobalReadiness() {
        preferences.setGoogleFcmLock(true)
        preferences.setDisableDeepDoze(true)
        preferences.setDisableAppStandbyEnabled(true)
        preferences.setBypassPhantomKillerEnabled(true)
        preferences.setEngineActive(true)
        if (_uiState.value.romType == RomType.CHINA) {
            preferences.setCallWakeFixEnabled(true)
        }
        _uiState.update {
            it.copy(
                isEngineActive = true,
                googleFcmLock = true,
                disableDeepDoze = true,
                disableAppStandbyEnabled = true,
                bypassPhantomKillerEnabled = true,
                callWakeFixEnabled = if (it.romType == RomType.CHINA) true else it.callWakeFixEnabled
            )
        }
        probeFcmLatencyNow(logToConsole = true)
        runEngineTask {
            val res = engineController.applyEngineConfig(currentConfig())
            engineController.applyDisableAppStandbyToggle(true)
            engineController.applyBypassPhantomKillerToggle(true)
            refreshStandbyBuckets()
            runPushStackDiagnostic()
            EngineActionResult(
                success = res.success,
                message = "Global readiness optimized"
            )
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
        val measuredLatency = if (preferences.hasMeasuredFcmLatency()) {
            preferences.getLastFcmLatencyMs()
        } else {
            _uiState.value.fcmLatencyMs
        }
        _uiState.update {
            it.copy(
                isEngineActive = preferences.isEngineActive(),
                heartbeatPing4m = preferences.isHeartbeatPing4m(),
                totalPingsToday = preferences.getTotalPingsToday(),
                lastPingTimestamp = preferences.getLastPingTimestamp(),
                dozeStatusLabel = preferences.getDozeStatusLabel(),
                recentCommandLogs = preferences.getRecentCommandLogs(),
                fcmPulseBars = preferences.getRecentPulseCycles(),
                weeklyDelivery = loadWeeklyDeliveryPoints(),
                fcmLatencyMs = measuredLatency,
                fcmPort = preferences.getLastFcmPort(),
                fcmPortReachable = if (preferences.hasMeasuredFcmLatency()) measuredLatency != null else it.fcmPortReachable,
                screenOffPushCountToday = preferences.getScreenOffPushCountToday(),
                isNotificationListenerEnabled = PushNotificationListener.isNotificationAccessGranted(appContext),
                isSleepingNow = preferences.isSleepingNow(),
                isLowBatteryPaused = preferences.isLowBatteryPaused(),
                hourlyUptime = preferences.getHourlyUptime24h()
            )
        }
    }

    private fun refreshSystemStatuses() {
        viewModelScope.launch {
            val doze = engineController.refreshDozeStatusIfLinked()
            _uiState.update {
                it.copy(
                    dozeStatusLabel = doze,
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

            // Auto-seed per-feature default app lists ONCE on first launch
            var downloadApps = preferences.getDownloadGuardApps()
            if (!preferences.isDownloadGuardSeeded()) {
                val seeded = apps
                    .filter { !it.isDualApp && it.packageName in ShizukuShellExecutor.DEFAULT_DOWNLOAD_BROWSER_PACKAGES }
                    .map { it.uniqueKey }
                    .toSet()
                preferences.setDownloadGuardApps(seeded)
                downloadApps = seeded
            }

            var cloudApps = preferences.getCloudBackupApps()
            if (!preferences.isCloudBackupSeeded()) {
                val seeded = apps
                    .filter { !it.isDualApp && it.packageName in ShizukuShellExecutor.DEFAULT_CLOUD_BACKUP_PACKAGES }
                    .map { it.uniqueKey }
                    .toSet()
                preferences.setCloudBackupApps(seeded)
                cloudApps = seeded
            }

            var contactsApps = preferences.getContactsGuardApps()
            if (!preferences.isContactsGuardSeeded()) {
                val seeded = apps
                    .filter { it.packageName in ShizukuShellExecutor.DEFAULT_CONTACTS_USER_PACKAGES }
                    .map { it.uniqueKey }
                    .toSet()
                preferences.setContactsGuardApps(seeded)
                contactsApps = seeded
            }

            val hasDual = apps.any { it.isDualApp }
            _uiState.update { state ->
                state.copy(
                    installedApps = apps,
                    protectedPackages = cleanedProtected,
                    downloadGuardApps = downloadApps,
                    cloudBackupApps = cloudApps,
                    contactsGuardApps = contactsApps,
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

    // --- CN Bloatware Cleaner ---
    fun scanDebloatPackages() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningDebloat = true) }
            try {
                val result = CnDebloaterRepository.scanDeviceBloatware(appContext)
                _uiState.update {
                    it.copy(
                        debloatItems = result.items,
                        hasAlternativeKeyboard = result.hasAlternativeKeyboard,
                        savedCleanedBloatPackages = preferences.getSavedCleanedBloatPackages()
                    )
                }
            } finally {
                _uiState.update { it.copy(isScanningDebloat = false) }
            }
        }
    }

    fun toggleBloatPackage(item: DebloatAppItem) {
        if (_uiState.value.isRunningDebloat) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDebloat = true) }
            try {
                val res = if (item.isRemoved) {
                    engineController.restoreBloatPackage(item.packageName)
                } else {
                    engineController.removeBloatPackage(item.packageName)
                }
                if (res.success) {
                    if (item.isRemoved) {
                        preferences.removeSavedCleanedBloatPackage(item.packageName)
                    } else {
                        preferences.addSavedCleanedBloatPackages(listOf(item.packageName))
                    }
                }
                if (res.message.isNotBlank()) _toastEvents.tryEmit(res.message)
                val scan = CnDebloaterRepository.scanDeviceBloatware(appContext)
                _uiState.update {
                    it.copy(
                        debloatItems = scan.items,
                        hasAlternativeKeyboard = scan.hasAlternativeKeyboard,
                        savedCleanedBloatPackages = preferences.getSavedCleanedBloatPackages(),
                        recentCommandLogs = preferences.getRecentCommandLogs()
                    )
                }
            } finally {
                _uiState.update { it.copy(isRunningDebloat = false) }
            }
        }
    }

    fun cleanSafeBloatware() {
        if (_uiState.value.isRunningDebloat) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDebloat = true) }
            try {
                val state = _uiState.value
                val previouslyActive = state.debloatItems
                    .filter { !it.isRemoved }
                    .map { it.packageName }
                    .toSet()
                val res = engineController.cleanSafeBloatware(
                    items = state.debloatItems,
                    hasAlternativeKeyboard = state.hasAlternativeKeyboard
                )
                if (res.message.isNotBlank()) _toastEvents.tryEmit(res.message)
                val scan = CnDebloaterRepository.scanDeviceBloatware(appContext)
                val newlyRemoved = scan.items
                    .filter { it.isRemoved && it.packageName in previouslyActive }
                    .map { it.packageName }
                if (newlyRemoved.isNotEmpty()) {
                    preferences.addSavedCleanedBloatPackages(newlyRemoved)
                }
                _uiState.update {
                    it.copy(
                        debloatItems = scan.items,
                        hasAlternativeKeyboard = scan.hasAlternativeKeyboard,
                        savedCleanedBloatPackages = preferences.getSavedCleanedBloatPackages(),
                        recentCommandLogs = preferences.getRecentCommandLogs()
                    )
                }
            } finally {
                _uiState.update { it.copy(isRunningDebloat = false) }
            }
        }
    }

    fun recleanSavedBloatware() {
        if (_uiState.value.isRunningDebloat) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDebloat = true) }
            try {
                val state = _uiState.value
                val (res, _) = engineController.recleanSavedBloatware(
                    items = state.debloatItems,
                    savedPackages = state.savedCleanedBloatPackages,
                    hasAlternativeKeyboard = state.hasAlternativeKeyboard
                )
                if (res.message.isNotBlank()) _toastEvents.tryEmit(res.message)
                val scan = CnDebloaterRepository.scanDeviceBloatware(appContext)
                _uiState.update {
                    it.copy(
                        debloatItems = scan.items,
                        hasAlternativeKeyboard = scan.hasAlternativeKeyboard,
                        savedCleanedBloatPackages = preferences.getSavedCleanedBloatPackages(),
                        recentCommandLogs = preferences.getRecentCommandLogs()
                    )
                }
            } finally {
                _uiState.update { it.copy(isRunningDebloat = false) }
            }
        }
    }

    fun restoreAllBloatware() {
        if (_uiState.value.isRunningDebloat) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningDebloat = true) }
            try {
                val res = engineController.restoreAllBloatware(_uiState.value.debloatItems)
                if (res.success) {
                    preferences.clearSavedCleanedBloatPackages()
                }
                if (res.message.isNotBlank()) _toastEvents.tryEmit(res.message)
                val scan = CnDebloaterRepository.scanDeviceBloatware(appContext)
                _uiState.update {
                    it.copy(
                        debloatItems = scan.items,
                        hasAlternativeKeyboard = scan.hasAlternativeKeyboard,
                        savedCleanedBloatPackages = preferences.getSavedCleanedBloatPackages(),
                        recentCommandLogs = preferences.getRecentCommandLogs()
                    )
                }
            } finally {
                _uiState.update { it.copy(isRunningDebloat = false) }
            }
        }
    }

    // --- Per-Feature App Selection ---
    fun saveFeatureAppSelection(
        type: FeaturePickerType,
        selectedKeys: Set<String>,
        onCallWakeResult: ((miuiLockScreenGranted: Boolean) -> Unit)? = null
    ) {
        when (type) {
            FeaturePickerType.DOWNLOAD_GUARD -> {
                preferences.setDownloadGuardApps(selectedKeys)
                _uiState.update { it.copy(downloadGuardApps = selectedKeys) }
                if (_uiState.value.downloadGuardEnabled) {
                    runEngineTask {
                        engineController.applyDownloadGuardToggle(enabled = true)
                    }
                }
            }
            FeaturePickerType.CALL_WAKE -> {
                preferences.setCallWakeApps(selectedKeys)
                _uiState.update { state ->
                    state.copy(
                        callWakeApps = selectedKeys,
                        callWakeBlockedApps = state.callWakeBlockedApps.intersect(selectedKeys)
                    )
                }
                if (_uiState.value.callWakeFixEnabled) {
                    runEngineTask {
                        val result = engineController.applyCallWakeFixToggle(enabled = true)
                        _uiState.update {
                            it.copy(
                                callWakeBlockedApps = result.blockedAppKeys,
                                miuiLockScreenPermGranted = result.miuiLockScreenGranted
                            )
                        }
                        onCallWakeResult?.invoke(result.miuiLockScreenGranted)
                        result.actionResult
                    }
                } else {
                    onCallWakeResult?.invoke(true)
                }
            }
            FeaturePickerType.ANTI_FREEZE -> {
                preferences.setAntiFreezeApps(selectedKeys)
                _uiState.update { it.copy(antiFreezeApps = selectedKeys) }
                if (_uiState.value.preventAppFreezeEnabled) {
                    runEngineTask {
                        engineController.applyAntiFreezeToggle(enabled = true, selectedAppKeys = selectedKeys)
                    }
                }
            }
            FeaturePickerType.CLOUD_BACKUP -> {
                preferences.setCloudBackupApps(selectedKeys)
                _uiState.update { it.copy(cloudBackupApps = selectedKeys) }
                if (_uiState.value.cloudBackupSyncEnabled) {
                    runEngineTask {
                        engineController.applyCloudBackupToggle(enabled = true)
                    }
                }
            }
            FeaturePickerType.CONTACTS_GUARD -> {
                preferences.setContactsGuardApps(selectedKeys)
                _uiState.update { it.copy(contactsGuardApps = selectedKeys) }
                if (_uiState.value.contactsSyncGuardEnabled) {
                    runEngineTask {
                        engineController.applyContactsSyncGuardToggle(enabled = true)
                    }
                }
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

        preferences.setEngineActive(nextActive)
        CallWakeReapplyWorker.syncSchedule(appContext)
        HyperPushWidgetProvider.requestUpdate(appContext)
        _uiState.update { it.copy(isEngineActive = nextActive) }

        runEngineTask {
            engineController.applyEngineConfig(config = currentConfig())
        }
    }

    fun selectPushMode(mode: PushMode) {
        val currentState = _uiState.value
        if (currentState.pushMode == mode) return

        preferences.setPushMode(mode)
        _uiState.update { it.copy(pushMode = mode) }

        runEngineTask {
            engineController.applyEngineConfig(config = currentConfig())
        }
    }

    fun setGoogleFcmLock(enabled: Boolean) {
        markCustomProfile()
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
        markCustomProfile()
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
        markCustomProfile()
        preferences.setSleepScheduleEnabled(enabled)
        if (!enabled) {
            preferences.setSleepingNow(false)
            SleepScheduleReceiver.cancelAlarms(appContext)
        } else {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        }
        _uiState.update { it.copy(sleepScheduleEnabled = enabled) }
        val msg = if (enabled) {
            "Night Doze active (${String.format("%02d:00", _uiState.value.sleepStartHour)}–${String.format("%02d:00", _uiState.value.sleepEndHour)})"
        } else {
            "Night Doze disabled"
        }
        _toastEvents.tryEmit(msg)
    }

    fun setSleepStartHour(hour: Int) {
        markCustomProfile()
        val safe = hour.coerceIn(0, 23)
        preferences.setSleepStartHour(safe)
        _uiState.update { it.copy(sleepStartHour = safe) }
        if (_uiState.value.sleepScheduleEnabled) {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        }
    }

    fun setSleepEndHour(hour: Int) {
        markCustomProfile()
        val safe = hour.coerceIn(0, 23)
        preferences.setSleepEndHour(safe)
        _uiState.update { it.copy(sleepEndHour = safe) }
        if (_uiState.value.sleepScheduleEnabled) {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        }
    }

    fun setLowBatteryPauseEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setLowBatteryPauseEnabled(enabled)
        if (!enabled) {
            preferences.setLowBatteryPaused(false)
        }
        _uiState.update { it.copy(lowBatteryPauseEnabled = enabled) }
    }

    fun setHeartbeatIntervalMinutes(minutes: Int) {
        markCustomProfile()
        preferences.setHeartbeatIntervalMinutes(minutes)
        val safe = preferences.getHeartbeatIntervalMinutes()
        if (safe == _uiState.value.heartbeatIntervalMinutes) return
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
        markCustomProfile()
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

    fun toggleAppProtected(appKey: String) {
        val normalizedKey = AppTargetKey.normalize(appKey)
        val current = _uiState.value.protectedPackages
        val willProtect = normalizedKey !in current
        val updated = if (willProtect) current + normalizedKey else current - normalizedKey
        preferences.setProtectedPackages(updated)
        CallWakeReapplyWorker.syncSchedule(appContext)
        HyperPushWidgetProvider.requestUpdate(appContext)
        _uiState.update { it.copy(protectedPackages = updated) }
        val state = _uiState.value
        runEngineTask {
            val res = engineController.applyAppProtectionChange(
                appKey = normalizedKey,
                protect = willProtect,
                isEngineActive = state.isEngineActive,
                mode = state.pushMode,
                remainingProtectedKeys = updated
            )
            refreshStandbyBuckets(updated)
            res
        }
    }

    fun acceptSuggestedApp(appKey: String) {
        val normalizedKey = AppTargetKey.normalize(appKey)
        if (normalizedKey !in _uiState.value.protectedPackages) {
            toggleAppProtected(normalizedKey)
        }
    }

    fun dismissSuggestedApp(pkg: String) {
        preferences.addDismissedSuggestedPackage(pkg)
        _uiState.update {
            it.copy(dismissedSuggestedPackages = preferences.getDismissedSuggestedPackages())
        }
    }

    fun applyPresetCategory(category: AppPresetCategory) {
        val state = _uiState.value
        val matchedKeys = state.installedApps
            .filter { it.packageName in category.packages }
            .map { it.uniqueKey }
            .toSet()

        if (matchedKeys.isEmpty()) {
            _toastEvents.tryEmit(
                appContext.getString(R.string.toast_preset_none_fmt, category.displayName)
            )
            return
        }

        val updated = state.protectedPackages + matchedKeys
        preferences.setProtectedPackages(updated)
        CallWakeReapplyWorker.syncSchedule(appContext)
        HyperPushWidgetProvider.requestUpdate(appContext)
        _uiState.update { it.copy(protectedPackages = updated) }

        val count = matchedKeys.size
        val toastMsg = appContext.getString(
            R.string.toast_preset_protected_fmt,
            count,
            category.displayName
        )

        if (state.isEngineActive && state.pushMode.isShizukuBacked && ShizukuShellExecutor.isShizukuReady()) {
            runEngineTask {
                engineController.applyAllProtectedApps(currentConfig())
                refreshStandbyBuckets(updated)
                EngineActionResult(success = true, message = toastMsg)
            }
        } else {
            refreshStandbyBuckets(updated)
            _toastEvents.tryEmit(toastMsg)
        }
    }

    fun applyAllProtectedApps() {
        runEngineTask {
            val res = engineController.applyAllProtectedApps(currentConfig())
            refreshStandbyBuckets()
            res
        }
    }

    fun runDiagnosticsNow() {
        checkFcmPortReachability()
        runEngineTask {
            val res = engineController.runDiagnosticsNow(currentConfig())
            refreshStandbyBuckets()
            res
        }
    }

    fun setDownloadGuardEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setDownloadGuardEnabled(enabled)
        _uiState.update { it.copy(downloadGuardEnabled = enabled) }
        runEngineTask {
            engineController.applyDownloadGuardToggle(enabled = enabled)
        }
    }

    fun setCallWakeFixEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setCallWakeFixEnabled(enabled)
        _uiState.update {
            it.copy(
                callWakeFixEnabled = enabled,
                callWakeBlockedApps = if (enabled) it.callWakeBlockedApps else emptySet()
            )
        }
        runEngineTask {
            val result = engineController.applyCallWakeFixToggle(enabled = enabled)
            _uiState.update {
                it.copy(
                    callWakeBlockedApps = result.blockedAppKeys,
                    miuiLockScreenPermGranted = result.miuiLockScreenGranted
                )
            }
            result.actionResult
        }
    }

    fun setPreventAppFreezeEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setPreventAppFreezeEnabled(enabled)
        _uiState.update { it.copy(preventAppFreezeEnabled = enabled) }
        runEngineTask {
            engineController.applyAntiFreezeToggle(
                enabled = enabled,
                selectedAppKeys = _uiState.value.antiFreezeApps
            )
        }
    }

    fun setCloudBackupSyncEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setCloudBackupSyncEnabled(enabled)
        _uiState.update { it.copy(cloudBackupSyncEnabled = enabled) }
        runEngineTask {
            engineController.applyCloudBackupToggle(enabled = enabled)
        }
    }

    fun setGboardInPasswordsEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setGboardInPasswordsEnabled(enabled)
        _uiState.update { it.copy(gboardInPasswordsEnabled = enabled) }
        runEngineTask {
            engineController.applyGboardInPasswordsToggle(enabled)
        }
    }

    fun setSmsOtpAutoFillEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setSmsOtpAutoFillEnabled(enabled)
        _uiState.update { it.copy(smsOtpAutoFillEnabled = enabled) }
        runEngineTask {
            engineController.applySmsOtpAutoFillToggle(enabled)
        }
    }

    // [DEMO 4] Silence Chinese Spam toggle handler
    fun setSilenceCnSpamEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setSilenceCnSpamEnabled(enabled)
        _uiState.update { it.copy(silenceCnSpamEnabled = enabled) }
        runEngineTask {
            engineController.applySilenceChineseSpam(enabled)
        }
    }

    // [DEMO 7] Fix Link Hijack toggle handler
    fun setFixLinkHijackEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setFixLinkHijackEnabled(enabled)
        _uiState.update { it.copy(fixLinkHijackEnabled = enabled) }
        runEngineTask {
            engineController.applyFixLinkHijack(enabled)
        }
    }

    fun setDisableAppStandbyEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setDisableAppStandbyEnabled(enabled)
        _uiState.update { it.copy(disableAppStandbyEnabled = enabled) }
        runEngineTask {
            engineController.applyDisableAppStandbyToggle(enabled)
        }
    }

    fun setBypassPhantomKillerEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setBypassPhantomKillerEnabled(enabled)
        _uiState.update { it.copy(bypassPhantomKillerEnabled = enabled) }
        runEngineTask {
            engineController.applyBypassPhantomKillerToggle(enabled)
        }
    }

    fun setIdleScanGuardEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setIdleScanGuardEnabled(enabled)
        _uiState.update { it.copy(idleScanGuardEnabled = enabled) }
        runEngineTask {
            engineController.applyIdleScanGuardToggle(enabled)
        }
    }

    fun setAutoReapplyOnShizuku(enabled: Boolean) {
        markCustomProfile()
        preferences.setAutoReapplyOnShizuku(enabled)
        _uiState.update { it.copy(autoReapplyOnShizuku = enabled) }
    }

    fun setContactsSyncGuardEnabled(enabled: Boolean) {
        markCustomProfile()
        preferences.setContactsSyncGuardEnabled(enabled)
        _uiState.update { it.copy(contactsSyncGuardEnabled = enabled) }
        runEngineTask {
            engineController.applyContactsSyncGuardToggle(enabled = enabled)
        }
    }

    fun triggerContactsSyncNow() {
        runEngineTask {
            engineController.triggerContactsSyncNow()
        }
    }

    fun exportBackupJson(): String = preferences.exportBackupJson()

    fun notifyBackupExportResult(success: Boolean) {
        val msg = if (success) {
            appContext.getString(R.string.toast_backup_exported)
        } else {
            appContext.getString(R.string.toast_backup_export_failed)
        }
        _toastEvents.tryEmit(msg)
    }

    fun importBackupJson(rawJson: String) {
        val ok = preferences.importBackupJson(rawJson)
        if (!ok) {
            _toastEvents.tryEmit(appContext.getString(R.string.toast_backup_import_failed))
            return
        }
        if (preferences.isSleepScheduleEnabled()) {
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        } else {
            SleepScheduleReceiver.cancelAlarms(appContext)
        }
        _uiState.update {
            it.copy(
                isDarkTheme = preferences.isDarkTheme(),
                isEngineActive = preferences.isEngineActive(),
                pushMode = preferences.getPushMode(),
                disableDeepDoze = preferences.isDisableDeepDoze(),
                googleFcmLock = preferences.isGoogleFcmLock(),
                heartbeatPing4m = preferences.isHeartbeatPing4m(),
                protectedPackages = preferences.getProtectedPackages(),
                sleepScheduleEnabled = preferences.isSleepScheduleEnabled(),
                sleepStartHour = preferences.getSleepStartHour(),
                sleepEndHour = preferences.getSleepEndHour(),
                lowBatteryPauseEnabled = preferences.isLowBatteryPauseEnabled(),
                heartbeatIntervalMinutes = preferences.getHeartbeatIntervalMinutes(),
                dozeModeType = preferences.getDozeModeType(),
                downloadGuardEnabled = preferences.isDownloadGuardEnabled(),
                callWakeFixEnabled = preferences.isCallWakeFixEnabled(),
                preventAppFreezeEnabled = preferences.isPreventAppFreezeEnabled(),
                cloudBackupSyncEnabled = preferences.isCloudBackupSyncEnabled(),
                gboardInPasswordsEnabled = preferences.isGboardInPasswordsEnabled(),
                smsOtpAutoFillEnabled = preferences.isSmsOtpAutoFillEnabled(),
                autoReapplyOnShizuku = preferences.isAutoReapplyOnShizuku(),
                contactsSyncGuardEnabled = preferences.isContactsSyncGuardEnabled(),
                silenceCnSpamEnabled = preferences.isSilenceCnSpamEnabled(),
                fixLinkHijackEnabled = preferences.isFixLinkHijackEnabled(),
                downloadGuardApps = preferences.getDownloadGuardApps(),
                callWakeApps = preferences.getCallWakeApps(),
                antiFreezeApps = preferences.getAntiFreezeApps(),
                cloudBackupApps = preferences.getCloudBackupApps(),
                contactsGuardApps = preferences.getContactsGuardApps(),
                disableAppStandbyEnabled = preferences.isDisableAppStandbyEnabled(),
                bypassPhantomKillerEnabled = preferences.isBypassPhantomKillerEnabled(),
                idleScanGuardEnabled = preferences.isIdleScanGuardEnabled(),
                savedCleanedBloatPackages = preferences.getSavedCleanedBloatPackages(),
                activeProfileId = preferences.getActiveProfileId(),
                lowBatteryThreshold = preferences.getLowBatteryThreshold()
            )
        }
        HyperPushWidgetProvider.requestUpdate(appContext)
        _toastEvents.tryEmit(appContext.getString(R.string.toast_backup_imported))
        if (preferences.isEngineActive()) {
            runEngineTask {
                val res = engineController.applyEngineConfig(currentConfig())
                refreshStandbyBuckets()
                res
            }
        } else {
            refreshStandbyBuckets()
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
        if (current.isDownloadingUpdate) return
        if (current.isCheckingForUpdate) {
            if (manual) {
                pendingManualUpdatePopup = true
            }
            return
        }

        if (manual) {
            pendingManualUpdatePopup = true
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingForUpdate = true) }
            try {
                val release = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                val forceShow = manual || pendingManualUpdatePopup
                pendingManualUpdatePopup = false
                if (release != null) {
                    val skippedVersion = preferences.getSkippedUpdateVersion()
                    if (forceShow || release.versionName != skippedVersion) {
                        _uiState.update { it.copy(availableUpdate = release) }
                    }
                } else if (forceShow) {
                    _toastEvents.tryEmit(appContext.getString(R.string.update_latest_toast))
                }
            } finally {
                pendingManualUpdatePopup = false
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
