package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.HyperOsIntentHelper
import com.example.core.PushMode
import com.example.core.ShizukuHelper
import com.example.core.ShizukuState
import com.example.service.CallWakeReapplyWorker
import com.example.service.HyperPushService
import com.example.service.UpdateCheckWorker
import com.example.ui.HyperPushViewModel
import com.example.ui.components.CnDebloaterSheet
import com.example.ui.components.FeatureAppPickerSheet
import com.example.ui.components.FeaturePickerType
import com.example.ui.components.HyperBottomNavBar
import com.example.ui.components.HyperTab
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.AppsGuardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MonitorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.HyperPushTheme
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val viewModel: HyperPushViewModel by viewModels()
    private val pendingShortcutEvent = mutableStateOf<ShortcutEvent?>(null)
    private var shortcutEventCounter = 0

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
            if (requestCode == ShizukuHelper.SHIZUKU_PERMISSION_REQUEST_CODE) {
                viewModel.refreshShizukuState()
            }
        }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        viewModel.onShizukuBinderReceived()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        viewModel.onShizukuBinderDead()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        UpdateCheckWorker.schedulePeriodicCheck(applicationContext)
        CallWakeReapplyWorker.syncSchedule(applicationContext)
        ShizukuHelper.addPermissionListener(shizukuPermissionListener)
        ShizukuHelper.addBinderListeners(binderReceivedListener, binderDeadListener)
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.isDarkTheme) {
                if (uiState.isDarkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        )
                    )
                }
            }

            HyperPushTheme(darkTheme = uiState.isDarkTheme) {
                HyperPushAppShell(
                    viewModel = viewModel,
                    shortcutEvent = pendingShortcutEvent.value,
                    onConsumeShortcutEvent = { eventId ->
                        if (pendingShortcutEvent.value?.id == eventId) {
                            pendingShortcutEvent.value = null
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATE_DIALOG, false)) {
            intent.removeExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATE_DIALOG)
            viewModel.checkForUpdates(manual = true)
        }
        when (intent.action) {
            ACTION_SHORTCUT_TOGGLE_HEARTBEAT -> {
                intent.action = null
                val willActivate = !viewModel.uiState.value.isEngineActive
                viewModel.toggleEngineActive()
                val msgRes = if (willActivate) {
                    R.string.shortcut_heartbeat_resumed_toast
                } else {
                    R.string.shortcut_heartbeat_paused_toast
                }
                Toast.makeText(applicationContext, getString(msgRes), Toast.LENGTH_SHORT).show()
                emitShortcutEvent(ShortcutActionType.GO_HOME)
            }
            ACTION_SHORTCUT_FORCE_PULSE -> {
                intent.action = null
                viewModel.probeFcmLatencyNow(logToConsole = true, showProbingState = true)
                Toast.makeText(
                    applicationContext,
                    getString(R.string.shortcut_force_pulse_toast),
                    Toast.LENGTH_SHORT
                ).show()
                emitShortcutEvent(ShortcutActionType.GO_HOME)
            }
            ACTION_SHORTCUT_LIVE_CONSOLE -> {
                intent.action = null
                emitShortcutEvent(ShortcutActionType.SCROLL_LIVE_CONSOLE)
            }
        }
    }

    private fun emitShortcutEvent(type: ShortcutActionType) {
        shortcutEventCounter += 1
        pendingShortcutEvent.value = ShortcutEvent(id = shortcutEventCounter, type = type)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshShizukuState()
    }

    override fun onDestroy() {
        super.onDestroy()
        ShizukuHelper.removePermissionListener(shizukuPermissionListener)
        ShizukuHelper.removeBinderListeners(binderReceivedListener, binderDeadListener)
    }

    companion object {
        const val ACTION_SHORTCUT_TOGGLE_HEARTBEAT = "com.hyperpush.app.SHORTCUT_TOGGLE_HEARTBEAT"
        const val ACTION_SHORTCUT_FORCE_PULSE = "com.hyperpush.app.SHORTCUT_FORCE_PULSE"
        const val ACTION_SHORTCUT_LIVE_CONSOLE = "com.hyperpush.app.SHORTCUT_LIVE_CONSOLE"
    }
}

private enum class ShortcutActionType {
    GO_HOME,
    SCROLL_LIVE_CONSOLE
}

private data class ShortcutEvent(
    val id: Int,
    val type: ShortcutActionType
)

@Composable
private fun HyperPushAppShell(
    viewModel: HyperPushViewModel,
    shortcutEvent: ShortcutEvent?,
    onConsumeShortcutEvent: (Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = HyperPushTheme.colors
    val context = LocalContext.current

    var selectedTab by rememberSaveable { mutableStateOf(HyperTab.HOME) }
    var navDirection by remember { mutableIntStateOf(1) }
    var navTriggerKey by remember { mutableIntStateOf(0) }
    var liveConsoleScrollTrigger by remember { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showDebloaterSheet by remember { mutableStateOf(false) }
    var activeFeaturePicker by remember { mutableStateOf<FeaturePickerType?>(null) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun selectTab(target: HyperTab) {
        if (target != selectedTab) {
            navDirection = if (target.ordinal > selectedTab.ordinal) 1 else -1
            navTriggerKey += 1
            selectedTab = target
        }
    }

    LaunchedEffect(shortcutEvent?.id) {
        val event = shortcutEvent ?: return@LaunchedEffect
        showSettings = false
        showDebloaterSheet = false
        activeFeaturePicker = null
        selectTab(HyperTab.HOME)
        if (event.type == ShortcutActionType.SCROLL_LIVE_CONSOLE) {
            liveConsoleScrollTrigger += 1
        }
        onConsumeShortcutEvent(event.id)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        action?.invoke()
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val json = viewModel.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            viewModel.notifyBackupExportResult(ok)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val rawJson = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                }
            }.getOrNull()
            if (!rawJson.isNullOrBlank()) {
                viewModel.importBackupJson(rawJson)
            } else {
                viewModel.importBackupJson("")
            }
        }
    }

    fun runWithNotificationPermissionCheck(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !HyperPushService.hasNotificationPermission(context)
        ) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    BackHandler(enabled = !showSettings && selectedTab != HyperTab.HOME) {
        selectTab(HyperTab.HOME)
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val screenContentPadding = PaddingValues(bottom = navBottomInset)
    val backdropLayer = rememberGraphicsLayer()
    var contentRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { contentRootCoords = it }
                .drawWithContent {
                    backdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(backdropLayer)
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvas)
                    .statusBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                ) {
                if (showSettings) {
                    SettingsScreen(
                        uiState = uiState,
                        onNavigateBack = { showSettings = false },
                        onOpenDebloater = {
                            showDebloaterSheet = true
                            viewModel.scanDebloatPackages()
                        },
                        onOpenFeatureAppPicker = { pickerType ->
                            activeFeaturePicker = pickerType
                        },
                        onDownloadGuardChange = viewModel::setDownloadGuardEnabled,
                        onCallWakeFixChange = viewModel::setCallWakeFixEnabled,
                        onPreventAppFreezeChange = viewModel::setPreventAppFreezeEnabled,
                        onContactsSyncGuardChange = viewModel::setContactsSyncGuardEnabled,
                        onTriggerContactsSyncNow = viewModel::triggerContactsSyncNow,
                        onCloudBackupSyncChange = viewModel::setCloudBackupSyncEnabled,
                        onGboardInPasswordsChange = viewModel::setGboardInPasswordsEnabled,
                        onSmsOtpAutoFillChange = viewModel::setSmsOtpAutoFillEnabled,
                        // [DEMO 4]
                        onSilenceCnSpamChange = viewModel::setSilenceCnSpamEnabled,
                        // [DEMO 7]
                        onFixLinkHijackChange = viewModel::setFixLinkHijackEnabled,
                        onSleepScheduleEnabledChange = viewModel::setSleepScheduleEnabled,
                        onSleepStartHourChange = viewModel::setSleepStartHour,
                        onSleepEndHourChange = viewModel::setSleepEndHour,
                        onLowBatteryPauseChange = viewModel::setLowBatteryPauseEnabled,
                        onAutoReapplyChange = viewModel::setAutoReapplyOnShizuku,
                        onGoogleFcmLockChange = viewModel::setGoogleFcmLock,
                        onDozeModeTypeChange = viewModel::setDozeModeType,
                        onDisableAppStandbyChange = viewModel::setDisableAppStandbyEnabled,
                        onBypassPhantomKillerChange = viewModel::setBypassPhantomKillerEnabled,
                        onIdleScanGuardChange = viewModel::setIdleScanGuardEnabled,
                        onHeartbeatPingChange = { enabled ->
                            if (enabled && uiState.isEngineActive) {
                                runWithNotificationPermissionCheck {
                                    viewModel.setHeartbeatPing4m(true)
                                }
                            } else {
                                viewModel.setHeartbeatPing4m(enabled)
                            }
                        },
                        onHeartbeatIntervalChange = viewModel::setHeartbeatIntervalMinutes,
                        onToggleTheme = viewModel::toggleTheme,
                        onExportConfigClick = {
                            exportBackupLauncher.launch("hyperpush_backup.json")
                        },
                        onImportConfigClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
                        contentPadding = screenContentPadding
                    )
                } else {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            (EnterTransition.None togetherWith ExitTransition.None)
                                .using(SizeTransform(clip = false))
                        },
                        label = "main_tab_parallax_swap"
                    ) { tab ->
                        when (tab) {
                            HyperTab.HOME -> {
                                HomeScreen(
                                    uiState = uiState,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onOpenSettings = { showSettings = true },
                                    onShizukuAction = { state ->
                                        when (state) {
                                            ShizukuState.NOT_INSTALLED ->
                                                ShizukuHelper.openDownloadShizuku(context)
                                            ShizukuState.STOPPED ->
                                                ShizukuHelper.openShizukuApp(context)
                                            ShizukuState.NO_PERMISSION ->
                                                ShizukuHelper.requestShizukuPermission()
                                            ShizukuState.LINKED -> Unit
                                        }
                                    },
                                    onToggleEngineActive = {
                                        val willActivate = !uiState.isEngineActive
                                        val needsNotif = willActivate &&
                                            (uiState.pushMode == PushMode.NORMAL || uiState.heartbeatPing4m)
                                        if (needsNotif) {
                                            runWithNotificationPermissionCheck {
                                                viewModel.toggleEngineActive()
                                            }
                                        } else {
                                            viewModel.toggleEngineActive()
                                        }
                                    },
                                    onSelectPushMode = { mode ->
                                        val needsNotif = mode == PushMode.NORMAL && uiState.isEngineActive
                                        if (needsNotif) {
                                            runWithNotificationPermissionCheck {
                                                viewModel.selectPushMode(mode)
                                            }
                                        } else {
                                            viewModel.selectPushMode(mode)
                                        }
                                    },
                                    onNavigateToApps = { selectTab(HyperTab.APPS) },
                                    onCheckFcmPort = viewModel::checkFcmPortReachability,
                                    onProbeLatencyNow = { viewModel.probeFcmLatencyNow(logToConsole = true) },
                                    onSelectSmartProfile = viewModel::selectSmartProfile,
                                    onSelectCustomProfile = viewModel::selectCustomProfile,
                                    onRunEngineNow = {
                                        if (uiState.pushMode == PushMode.NORMAL || uiState.heartbeatPing4m) {
                                            runWithNotificationPermissionCheck {
                                                viewModel.runDiagnosticsNow()
                                            }
                                        } else {
                                            viewModel.runDiagnosticsNow()
                                        }
                                    },
                                    contentPadding = screenContentPadding,
                                    parallaxDirection = navDirection,
                                    parallaxTriggerKey = navTriggerKey,
                                    scrollToLiveConsoleTrigger = liveConsoleScrollTrigger
                                )
                            }

                            HyperTab.APPS -> {
                                AppsGuardScreen(
                                    uiState = uiState,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onFilterChange = viewModel::selectAppsFilter,
                                    onToggleAppProtected = viewModel::toggleAppProtected,
                                    onApplyPreset = viewModel::applyPresetCategory,
                                    onApplyAllClick = viewModel::applyAllProtectedApps,
                                    onAcceptSuggestedApp = viewModel::acceptSuggestedApp,
                                    onDismissSuggestedApp = viewModel::dismissSuggestedApp,
                                    onInspectApp = viewModel::openAppXRay,
                                    onFixXRayNow = viewModel::fixAppXRayNow,
                                    onDismissXRay = viewModel::dismissAppXRay,
                                    onBuildXRayDebugInfo = viewModel::buildXRayDebugSummary,
                                    contentPadding = screenContentPadding,
                                    parallaxDirection = navDirection,
                                    parallaxTriggerKey = navTriggerKey
                                )
                            }

                            HyperTab.MONITOR -> {
                                MonitorScreen(
                                    uiState = uiState,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onOpenSettings = { showSettings = true },
                                    onOptimizeGlobalReadiness = viewModel::optimizeGlobalReadiness,
                                    onOpenAutostart = {
                                        HyperOsIntentHelper.openAutostartSettings(context)
                                    },
                                    onOpenBatteryNoRestrictions = {
                                        HyperOsIntentHelper.openBatteryNoRestrictions(context)
                                    },
                                    onOpenSleepStandby = {
                                        HyperOsIntentHelper.openSleepStandbySettings(context)
                                    },
                                    onOpenNotificationHistory = {
                                        HyperOsIntentHelper.openNotificationListenerSettings(context)
                                    },
                                    onOpenDefaultApps = {
                                        HyperOsIntentHelper.openDefaultAppsSettings(context)
                                    },
                                    onRunPushDiagnostic = viewModel::runPushStackDiagnostic,
                                    contentPadding = screenContentPadding,
                                    parallaxDirection = navDirection,
                                    parallaxTriggerKey = navTriggerKey
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // True real-time GPU Liquid Glass Floating Dock
        AnimatedVisibility(
            visible = !showSettings,
            enter = slideInVertically(tween(220)) { it },
            exit = slideOutVertically(tween(180)) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            HyperBottomNavBar(
                selectedTab = selectedTab,
                onTabSelected = ::selectTab,
                backdropLayer = backdropLayer,
                backdropRootCoords = contentRootCoords
            )
        }
    }

    if (showDebloaterSheet) {
        CnDebloaterSheet(
            items = uiState.debloatItems,
            isScanning = uiState.isScanningDebloat,
            isRunningAction = uiState.isRunningDebloat,
            hasAlternativeKeyboard = uiState.hasAlternativeKeyboard,
            shizukuLinked = uiState.shizukuState == ShizukuState.LINKED,
            savedCleanedBloatPackages = uiState.savedCleanedBloatPackages,
            onTogglePackage = viewModel::toggleBloatPackage,
            onCleanSafeAll = viewModel::cleanSafeBloatware,
            onRecleanSaved = viewModel::recleanSavedBloatware,
            onRestoreAll = viewModel::restoreAllBloatware,
            onDismiss = { showDebloaterSheet = false }
        )
    }

    val currentPicker = activeFeaturePicker
    if (currentPicker != null) {
        FeatureAppPickerSheet(
            pickerType = currentPicker,
            installedApps = uiState.installedApps,
            initialSelectedKeys = uiState.selectedAppsFor(currentPicker),
            callWakeBlockedApps = uiState.callWakeBlockedApps,
            isApplying = uiState.isExecutingEngine,
            onOpenAppPermissions = { pkg ->
                HyperOsIntentHelper.openMiuiOtherPermissions(context, pkg)
            },
            onConfirmSelection = { selectedKeys ->
                if (currentPicker == FeaturePickerType.CALL_WAKE) {
                    val alreadyShownForSameSelection =
                        selectedKeys == uiState.callWakeApps &&
                            selectedKeys.isNotEmpty() &&
                            selectedKeys.any { it in uiState.callWakeBlockedApps }
                    if (alreadyShownForSameSelection) {
                        activeFeaturePicker = null
                    } else {
                        viewModel.saveFeatureAppSelection(currentPicker, selectedKeys) { miuiGranted ->
                            if (miuiGranted) {
                                activeFeaturePicker = null
                            }
                        }
                    }
                } else {
                    viewModel.saveFeatureAppSelection(currentPicker, selectedKeys)
                    activeFeaturePicker = null
                }
            },
            onDismiss = { activeFeaturePicker = null }
        )
    }

    val availableUpdate = uiState.availableUpdate
    if (availableUpdate != null) {
        UpdateAvailableDialog(
            updateInfo = availableUpdate,
            isDownloading = uiState.isDownloadingUpdate,
            downloadProgress = uiState.updateDownloadProgress,
            onSkip = viewModel::skipAvailableUpdate,
            onLater = viewModel::dismissAvailableUpdate,
            onUpdate = viewModel::startUpdateInstall
        )
    }
}
