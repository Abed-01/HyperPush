package com.example

import android.Manifest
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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.HyperOsIntentHelper
import com.example.core.PushMode
import com.example.core.ShizukuHelper
import com.example.core.ShizukuState
import com.example.service.HyperPushService
import com.example.ui.HyperPushViewModel
import com.example.ui.components.HyperBottomNavBar
import com.example.ui.components.HyperTab
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.AppsGuardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MonitorScreen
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
        viewModel.refreshShizukuState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        viewModel.refreshShizukuState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ShizukuHelper.addPermissionListener(shizukuPermissionListener)
        ShizukuHelper.addBinderListeners(binderReceivedListener, binderDeadListener)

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
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Execute pending action gracefully whether granted or denied (never crash on HyperOS)
        val action = pendingNotificationAction
        pendingNotificationAction = null
        action?.invoke()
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

    BackHandler(enabled = selectedTab != HyperTab.HOME) {
        selectedTab = HyperTab.HOME
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            HyperBottomNavBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        val screenContentPadding = PaddingValues(
            bottom = innerPadding.calculateBottomPadding()
        )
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
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(durationMillis = 180),
                    label = "tab_crossfade"
                ) { tab ->
                    when (tab) {
                        HyperTab.HOME -> {
                            HomeScreen(
                                uiState = uiState,
                                onToggleTheme = viewModel::toggleTheme,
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
                                onDisableDeepDozeChange = viewModel::setDisableDeepDoze,
                                onGoogleFcmLockChange = viewModel::setGoogleFcmLock,
                                onHeartbeatPingChange = { enabled ->
                                    if (enabled && uiState.isEngineActive) {
                                        runWithNotificationPermissionCheck {
                                            viewModel.setHeartbeatPing4m(true)
                                        }
                                    } else {
                                        viewModel.setHeartbeatPing4m(enabled)
                                    }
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
                                onApplyAllClick = viewModel::applyAllProtectedApps,
                                contentPadding = screenContentPadding
                            )
                        }

                        HyperTab.MONITOR -> {
                            MonitorScreen(
                                uiState = uiState,
                                onOpenAutostart = {
                                    HyperOsIntentHelper.openAutostartSettings(context)
                                },
                                onOpenBatteryNoRestrictions = {
                                    HyperOsIntentHelper.openBatteryNoRestrictions(context)
                                },
                                onOpenSleepStandby = {
                                    HyperOsIntentHelper.openSleepStandbySettings(context)
                                },
                                onCheckPowerKeeperStatus = viewModel::refreshPowerKeeperStatus,
                                onCheckFcmPort = viewModel::checkFcmPortReachability,
                                onRestorePowerKeeper = viewModel::restorePowerKeeperNow,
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
                                onCheckUpdates = {
                                    viewModel.checkForUpdates(manual = true)
                                },
                                contentPadding = screenContentPadding
                            )
                        }
                    }
                }
            }
        }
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
