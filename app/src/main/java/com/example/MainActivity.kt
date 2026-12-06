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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
        handleUpdateNotificationIntent(intent)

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
                HyperPushAppShell(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateNotificationIntent(intent)
    }

    private fun handleUpdateNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATE_DIALOG, false) == true) {
            intent.removeExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATE_DIALOG)
            viewModel.checkForUpdates(manual = true)
        }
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
}

@Composable
private fun HyperPushAppShell(
    viewModel: HyperPushViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = HyperPushTheme.colors
    val context = LocalContext.current

    var selectedTab by rememberSaveable { mutableStateOf(HyperTab.HOME) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showDebloaterSheet by remember { mutableStateOf(false) }
    var activeFeaturePicker by remember { mutableStateOf<FeaturePickerType?>(null) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var isDockOverDarkCard by remember { mutableStateOf(false) }
    var dockBoundsY by remember { mutableStateOf(0f to 0f) }

    LaunchedEffect(selectedTab) {
        if (selectedTab != HyperTab.HOME) {
            isDockOverDarkCard = false
        }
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
        selectedTab = HyperTab.HOME
    }

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val screenContentPadding = PaddingValues(bottom = navBottomInset)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) {
                Crossfade(
                    targetState = if (showSettings) null else selectedTab,
                    animationSpec = tween(durationMillis = 180),
                    label = "root_navigation_crossfade"
                ) { activeTab ->
                    if (activeTab == null) {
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
                            onSleepScheduleEnabledChange = viewModel::setSleepScheduleEnabled,
                            onSleepStartHourChange = viewModel::setSleepStartHour,
                            onSleepEndHourChange = viewModel::setSleepEndHour,
                            onLowBatteryPauseChange = viewModel::setLowBatteryPauseEnabled,
                            onWifiAlwaysOnChange = viewModel::setWifiAlwaysOnEnabled,
                            onAutoReapplyChange = viewModel::setAutoReapplyOnShizuku,
                            onGoogleFcmLockChange = viewModel::setGoogleFcmLock,
                            onDozeModeTypeChange = viewModel::setDozeModeType,
                            onRamTuningChange = viewModel::setRamTuningEnabled,
                            onDisableAppStandbyChange = viewModel::setDisableAppStandbyEnabled,
                            onBypassPhantomKillerChange = viewModel::setBypassPhantomKillerEnabled,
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
                        when (activeTab) {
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
                                            (uiState.pushMode == PushMode.NORMAL ||
                                                uiState.pushMode == PushMode.MAX_PK_OFF ||
                                                uiState.heartbeatPing4m)
                                        if (needsNotif) {
                                            runWithNotificationPermissionCheck {
                                                viewModel.toggleEngineActive()
                                            }
                                        } else {
                                            viewModel.toggleEngineActive()
                                        }
                                    },
                                    onSelectPushMode = { mode ->
                                        val needsNotif = (mode == PushMode.NORMAL && uiState.isEngineActive) ||
                                            (mode == PushMode.MAX_PK_OFF && uiState.isPowerKeeperDisabled)
                                        if (needsNotif) {
                                            runWithNotificationPermissionCheck {
                                                viewModel.selectPushMode(mode)
                                            }
                                        } else {
                                            viewModel.selectPushMode(mode)
                                        }
                                    },
                                    onConfirmDisablePowerKeeper = {
                                        runWithNotificationPermissionCheck {
                                            viewModel.confirmDisablePowerKeeper()
                                        }
                                    },
                                    onDismissPowerKeeperDialog = viewModel::dismissPowerKeeperDialog,
                                    onNavigateToApps = { selectedTab = HyperTab.APPS },
                                    onCheckFcmPort = viewModel::checkFcmPortReachability,
                                    onProbeLatencyNow = { viewModel.probeFcmLatencyNow(logToConsole = true) },
                                    onSelectSmartProfile = viewModel::selectSmartProfile,
                                    onSelectCustomProfile = viewModel::selectCustomProfile,
                                    onRunEngineNow = {
                                        if (uiState.pushMode == PushMode.NORMAL ||
                                            uiState.pushMode == PushMode.MAX_PK_OFF ||
                                            uiState.heartbeatPing4m
                                        ) {
                                            runWithNotificationPermissionCheck {
                                                viewModel.runDiagnosticsNow()
                                            }
                                        } else {
                                            viewModel.runDiagnosticsNow()
                                        }
                                    },
                                    dockBoundsY = dockBoundsY,
                                    onDarkCardDockOverlapChange = { overlapping ->
                                        isDockOverDarkCard = overlapping
                                    },
                                    contentPadding = screenContentPadding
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
                                    contentPadding = screenContentPadding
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
                                        HyperOsIntentHelper.openNotificationHistory(context)
                                    },
                                    onOpenDefaultApps = {
                                        HyperOsIntentHelper.openDefaultAppsSettings(context)
                                    },
                                    onCheckPowerKeeperStatus = viewModel::refreshPowerKeeperStatus,
                                    onRestorePowerKeeper = viewModel::restorePowerKeeperNow,
                                    onRunPushDiagnostic = viewModel::runPushStackDiagnostic,
                                    onOpenNotificationListenerSettings = {
                                        HyperOsIntentHelper.openNotificationListenerSettings(context)
                                    },
                                    contentPadding = screenContentPadding
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subtle non-clickable bottom fade scrim + Adaptive Liquid Glass 3-Tab Pill Dock
        val dockOverDarkInLight = !colors.isDark && isDockOverDarkCard
        val scrimAlpha by animateFloatAsState(
            targetValue = if (dockOverDarkInLight) 0f else 0.88f,
            animationSpec = tween(durationMillis = 240),
            label = "bottom_scrim_alpha"
        )
        AnimatedVisibility(
            visible = !showSettings,
            enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp + navBottomInset)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background.copy(alpha = scrimAlpha)
                                )
                            )
                        )
                )

                HyperBottomNavBar(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    overDarkSurface = dockOverDarkInLight,
                    onBoundsChanged = { top, bottom ->
                        if (dockBoundsY.first != top || dockBoundsY.second != bottom) {
                            dockBoundsY = top to bottom
                        }
                    }
                )
            }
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
