package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BedtimeOff
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PushDiagnosticResult
import com.example.core.RomType
import com.example.service.HyperPushService
import com.example.service.WakeTestReceiver
import com.example.ui.HyperPushUiState
import com.example.ui.ReadinessCheckItem
import com.example.ui.WeeklyDeliveryPoint
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.HyperCard
import com.example.ui.components.HyperIcons
import com.example.ui.components.MonochromePillButton
import com.example.ui.components.SculptedIconWell
import com.example.ui.components.SculptedStyle
import com.example.ui.components.SetupCardShareSheet
import com.example.ui.components.dropDownReveal
import com.example.ui.theme.HyperPushTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BadgeOkGreen = Color(0xFF16A34A)
private val BadgeOkGreenDark = Color(0xFF22C55E)
private val BadgeErrColor = Color(0xFFDC2626)
private val BadgeErrColorDark = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen(
    uiState: HyperPushUiState,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOptimizeGlobalReadiness: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBatteryNoRestrictions: () -> Unit,
    onOpenSleepStandby: () -> Unit,
    onOpenNotificationHistory: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onCheckPowerKeeperStatus: () -> Unit,
    onRestorePowerKeeper: () -> Unit,
    onRunPushDiagnostic: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    var showRecentsGuideSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onCheckPowerKeeperStatus()
        onRunPushDiagnostic()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 130.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "monitor_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.monitor_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (uiState.romType == RomType.CHINA) {
                            stringResource(R.string.monitor_subtitle)
                        } else {
                            stringResource(R.string.monitor_subtitle_global)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val themeIconRotation by animateFloatAsState(
                    targetValue = if (uiState.isDarkTheme) 180f else 0f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
                    label = "monitor_theme_icon_spin"
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderCircleIconButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.cd_share_setup_card),
                        onClick = { showShareSheet = true },
                        testTag = "monitor_share_button"
                    )
                    HeaderCircleIconButton(
                        icon = if (uiState.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        onClick = onToggleTheme,
                        testTag = "monitor_theme_toggle_button",
                        iconRotationDegrees = themeIconRotation
                    )
                    HeaderCircleIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        onClick = onOpenSettings,
                        testTag = "monitor_settings_button"
                    )
                }
            }
        }

        item(key = "global_readiness_score") {
            Box(modifier = Modifier.fillMaxWidth().dropDownReveal(0)) {
                GlobalReadinessScoreCard(
                    scorePercent = uiState.readinessScorePercent,
                    checks = uiState.readinessChecks,
                    romType = uiState.romType,
                    isOptimizing = uiState.isExecutingEngine,
                    onOptimizeClick = onOptimizeGlobalReadiness
                )
            }
        }

        item(key = "push_stack_diagnostic") {
            Box(modifier = Modifier.fillMaxWidth().dropDownReveal(1)) {
                PushStackDiagnosticCard(
                    diagnostic = uiState.pushDiagnostic,
                    fcmPort = uiState.fcmPort,
                    isChecking = uiState.isRunningDiagnostic,
                    screenOffPushCountToday = uiState.screenOffPushCountToday,
                    isNotificationListenerEnabled = uiState.isNotificationListenerEnabled,
                    onCheckClick = onRunPushDiagnostic,
                    onOpenNotificationListenerSettings = onOpenNotificationListenerSettings
                )
            }
        }

        item(key = "lock_screen_wake_test") {
            Box(modifier = Modifier.fillMaxWidth().dropDownReveal(2)) {
                LockScreenWakeTestCard()
            }
        }

        item(key = "weekly_delivery_chart") {
            Box(modifier = Modifier.fillMaxWidth().dropDownReveal(3)) {
                WeeklyDeliveryChartCard(
                    points = uiState.weeklyDelivery,
                    isEngineActive = uiState.isEngineActive
                )
            }
        }

        item(key = "powerkeeper_status") {
            Box(modifier = Modifier.fillMaxWidth().dropDownReveal(4)) {
                PowerKeeperStatusCard(
                    isDisabled = uiState.isPowerKeeperDisabled,
                    isExecuting = uiState.isExecutingEngine,
                    onRestoreClick = onRestorePowerKeeper
                )
            }
        }

        item(key = "hyperos_checklist") {
            Box(modifier = Modifier.fillMaxWidth().dropDownReveal(5)) {
                HyperOsChecklistCard(
                    romType = uiState.romType,
                    onOpenAutostart = onOpenAutostart,
                    onOpenBatteryNoRestrictions = onOpenBatteryNoRestrictions,
                    onOpenSleepStandby = onOpenSleepStandby,
                    onOpenRecentsGuide = { showRecentsGuideSheet = true },
                    onOpenNotificationHistory = onOpenNotificationHistory,
                    onOpenDefaultApps = onOpenDefaultApps
                )
            }
        }
    }

    if (showRecentsGuideSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRecentsGuideSheet = false },
            sheetState = sheetState,
            containerColor = colors.card,
            contentColor = colors.primaryText,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            LockInRecentsSheetContent(
                onDismiss = { showRecentsGuideSheet = false }
            )
        }
    }

    if (showShareSheet) {
        SetupCardShareSheet(
            uiState = uiState,
            onDismiss = { showShareSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalReadinessScoreCard(
    scorePercent: Int,
    checks: List<ReadinessCheckItem>,
    romType: RomType,
    isOptimizing: Boolean,
    onOptimizeClick: () -> Unit
) {
    val colors = HyperPushTheme.colors
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        entered = true
    }
    val animatedProgress by animateFloatAsState(
        targetValue = if (entered) (scorePercent / 100f).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "global_readiness_ring"
    )
    val passedCount = checks.count { it.passed }
    val missingChecks = checks.filter { !it.passed }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("global_readiness_card"),
        style = SculptedStyle.MAJOR,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(76.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 6.5.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = colors.chartTrack,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (animatedProgress > 0f) {
                        drawArc(
                            color = colors.primaryText,
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                val animatedScore by animateIntAsState(
                    targetValue = scorePercent,
                    animationSpec = tween(durationMillis = 550),
                    label = "global_readiness_score_counter"
                )
                Text(
                    text = "$animatedScore%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    ),
                    color = colors.primaryText
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (romType == RomType.CHINA) {
                            stringResource(R.string.monitor_readiness_title)
                        } else {
                            stringResource(R.string.monitor_readiness_title_global)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.subtleSurface)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = romType.badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                letterSpacing = 0.5.sp
                            ),
                            color = colors.primaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(
                        R.string.monitor_readiness_subtitle_fmt,
                        passedCount,
                        checks.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (missingChecks.isEmpty()) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.subtleSurface)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colors.primaryText,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.monitor_readiness_all_passed),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.primaryText
                )
            }
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                missingChecks.forEach { item ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.subtleSurface)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.mutedText.copy(alpha = 0.65f))
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp
                            ),
                            color = colors.primaryText
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        MonochromePillButton(
            text = if (isOptimizing) {
                stringResource(R.string.monitor_readiness_optimizing_btn)
            } else {
                stringResource(R.string.monitor_readiness_optimize_btn)
            },
            onClick = { if (!isOptimizing) onOptimizeClick() },
            filled = true,
            leadingIcon = Icons.Rounded.Bolt,
            height = 46.dp,
            horizontalPadding = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("monitor_optimize_now_button")
        )
    }
}

@Composable
private fun LockScreenWakeTestCard() {
    val colors = HyperPushTheme.colors
    val context = LocalContext.current
    var remainingSec by remember { mutableIntStateOf(0) }
    var testRunId by remember { mutableIntStateOf(0) }
    val isRunning = remainingSec > 0

    fun startWakeTest() {
        WakeTestReceiver.schedule10sTest(context)
        remainingSec = 10
        testRunId++
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        startWakeTest()
    }

    LaunchedEffect(testRunId) {
        if (testRunId == 0) return@LaunchedEffect
        for (sec in 10 downTo 1) {
            remainingSec = sec
            delay(1000L)
        }
        remainingSec = 0
    }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lock_screen_wake_test_card"),
        cornerRadius = 28.dp,
        style = SculptedStyle.MAJOR,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                SculptedIconWell(
                    icon = HyperIcons.LockedPush,
                    active = true,
                    size = 38.dp,
                    iconSize = 19.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.monitor_wake_test_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isRunning) {
                            stringResource(R.string.monitor_wake_test_sub_running_fmt, remainingSec)
                        } else {
                            stringResource(R.string.monitor_wake_test_sub_idle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isRunning) colors.primaryText else colors.mutedText,
                        fontWeight = if (isRunning) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            MonochromePillButton(
                text = if (isRunning) {
                    stringResource(R.string.monitor_wake_test_btn_running_fmt, remainingSec)
                } else {
                    stringResource(R.string.monitor_wake_test_btn_idle)
                },
                onClick = {
                    if (!isRunning) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !HyperPushService.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            startWakeTest()
                        }
                    }
                },
                modifier = Modifier.testTag("monitor_wake_test_button"),
                horizontalPadding = 16.dp
            )
        }
    }
}

@Composable
private fun WeeklyDeliveryChartCard(
    points: List<WeeklyDeliveryPoint>,
    isEngineActive: Boolean
) {
    val colors = HyperPushTheme.colors
    val activeDays = points.filter { it.hasData }
    val avgPercent: Int? = if (activeDays.isEmpty()) {
        null
    } else {
        (activeDays.map { it.score }.average() * 100.0).roundToInt()
    }
    val barScaleAnims = remember(points.size) {
        List(points.size) { Animatable(0f) }
    }
    LaunchedEffect(points.size) {
        barScaleAnims.forEachIndexed { index, anim ->
            launch {
                delay(index * 40L)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_delivery_chart_card"),
        style = SculptedStyle.MAJOR,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.monitor_weekly_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (avgPercent != null) {
                        stringResource(R.string.monitor_weekly_avg_fmt, avgPercent)
                    } else {
                        stringResource(R.string.monitor_weekly_no_data)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = avgPercent?.let { "$it%" } ?: "--",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.primaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Thick rounded monochrome vertical pill bars (real last 7 calendar days)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.56f).coerceIn(14.dp.toPx(), 26.dp.toPx())
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

            points.forEachIndexed { index, point ->
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = colors.chartTrack,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = radius
                )

                if (point.hasData && point.score > 0f) {
                    val clamped = point.score.coerceIn(0.08f, 1f)
                    val waveScale = barScaleAnims.getOrNull(index)?.value ?: 1f
                    val barHeight = size.height * clamped * waveScale
                    if (barHeight > 0.5f) {
                        val top = size.height - barHeight
                        val barColor = when {
                            !isEngineActive -> colors.chartBarMuted
                            point.isToday -> colors.chartBarActive
                            else -> colors.chartBarActive.copy(alpha = 0.72f)
                        }

                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = radius
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { point ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = point.dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (point.isToday) colors.primaryText else colors.mutedText,
                        fontWeight = if (point.isToday) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun PowerKeeperStatusCard(
    isDisabled: Boolean,
    isExecuting: Boolean,
    onRestoreClick: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val badgeBg = if (isDisabled) {
        if (colors.isDark) BadgeErrColorDark.copy(alpha = 0.22f) else BadgeErrColor.copy(alpha = 0.14f)
    } else {
        if (colors.isDark) BadgeOkGreenDark.copy(alpha = 0.20f) else BadgeOkGreen.copy(alpha = 0.14f)
    }
    val badgeTextColor = if (isDisabled) {
        if (colors.isDark) BadgeErrColorDark else BadgeErrColor
    } else {
        if (colors.isDark) Color.White else BadgeOkGreen
    }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("powerkeeper_status_card"),
        style = SculptedStyle.COMPACT,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                SculptedIconWell(
                    icon = Icons.Rounded.Shield,
                    active = !isDisabled,
                    size = 38.dp,
                    iconSize = 19.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.monitor_pk_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.monitor_pk_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isDisabled) {
                        stringResource(R.string.monitor_pk_disabled)
                    } else {
                        stringResource(R.string.monitor_pk_enabled)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = badgeTextColor
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        MonochromePillButton(
            text = stringResource(R.string.monitor_pk_restore_btn),
            onClick = { if (!isExecuting) onRestoreClick() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("monitor_pk_restore_button"),
            containerColor = if (isDisabled) colors.pillSelectedBg else colors.subtleSurface,
            contentColor = if (isDisabled) colors.pillSelectedText else colors.primaryText,
            leadingIcon = Icons.Rounded.Restore,
            horizontalPadding = 16.dp
        )
    }
}

@Composable
private fun PushStackDiagnosticCard(
    diagnostic: PushDiagnosticResult?,
    fcmPort: Int,
    isChecking: Boolean,
    screenOffPushCountToday: Int,
    isNotificationListenerEnabled: Boolean,
    onCheckClick: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val activePort = diagnostic?.fcmPort ?: fcmPort

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("push_stack_diagnostic_card"),
        style = SculptedStyle.MAJOR,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.monitor_diag_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.monitor_diag_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            MonochromePillButton(
                text = stringResource(R.string.monitor_diag_test_btn),
                onClick = { if (!isChecking) onCheckClick() },
                enabled = !isChecking,
                modifier = Modifier.testTag("monitor_diag_check_button"),
                leadingIcon = Icons.Rounded.Refresh,
                iconSize = 14.dp,
                horizontalPadding = 14.dp,
                verticalPadding = 8.dp,
                height = 36.dp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiagnosticStatusPill(
                label = stringResource(R.string.monitor_diag_gms),
                value = when {
                    diagnostic == null -> "--"
                    diagnostic.gmsInstalled -> "OK"
                    else -> "MISS"
                },
                isOk = diagnostic?.gmsInstalled == true,
                modifier = Modifier.weight(1f)
            )
            DiagnosticStatusPill(
                label = stringResource(R.string.monitor_diag_gsf),
                value = when {
                    diagnostic == null -> "--"
                    diagnostic.gsfInstalled -> "OK"
                    else -> "MISS"
                },
                isOk = diagnostic?.gsfInstalled == true,
                modifier = Modifier.weight(1f)
            )
            DiagnosticStatusPill(
                label = activePort.toString(),
                value = when {
                    diagnostic == null -> "--"
                    diagnostic.port5228Reachable -> "OK"
                    else -> "BLOCK"
                },
                isOk = diagnostic?.port5228Reachable == true,
                modifier = Modifier.weight(1f)
            )
            DiagnosticStatusPill(
                label = stringResource(R.string.monitor_diag_doze),
                value = when {
                    diagnostic == null -> "--"
                    diagnostic.dozeDisabled -> "OFF"
                    else -> "ON"
                },
                isOk = diagnostic?.dozeDisabled == true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = colors.divider)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                SculptedIconWell(
                    icon = Icons.Rounded.NotificationsActive,
                    active = isNotificationListenerEnabled,
                    size = 38.dp,
                    iconSize = 19.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.monitor_locked_push_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.monitor_locked_push_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isNotificationListenerEnabled) {
                Box(
                    modifier = Modifier
                        .testTag("monitor_locked_push_count")
                        .clip(CircleShape)
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(
                            R.string.monitor_locked_push_received_fmt,
                            screenOffPushCountToday
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.primaryText,
                        maxLines = 1
                    )
                }
            } else {
                MonochromePillButton(
                    text = stringResource(R.string.monitor_locked_push_enable),
                    onClick = onOpenNotificationListenerSettings,
                    filled = true,
                    modifier = Modifier.testTag("monitor_locked_push_enable"),
                    horizontalPadding = 14.dp,
                    height = 34.dp
                )
            }
        }
    }
}

@Composable
private fun DiagnosticStatusPill(
    label: String,
    value: String,
    isOk: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val dotColor = if (isOk) {
        if (colors.isDark) BadgeOkGreenDark else BadgeOkGreen
    } else {
        colors.mutedText.copy(alpha = 0.55f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.5.sp
            ),
            color = colors.mutedText
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                ),
                color = colors.primaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HyperOsChecklistCard(
    romType: RomType,
    onOpenAutostart: () -> Unit,
    onOpenBatteryNoRestrictions: () -> Unit,
    onOpenSleepStandby: () -> Unit,
    onOpenRecentsGuide: () -> Unit,
    onOpenNotificationHistory: () -> Unit,
    onOpenDefaultApps: () -> Unit
) {
    val colors = HyperPushTheme.colors

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hyperos_checklist_card"),
        style = SculptedStyle.MAJOR,
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = if (romType == RomType.CHINA) {
                stringResource(R.string.monitor_checklist_title)
            } else {
                stringResource(R.string.monitor_checklist_title_global)
            },
            style = MaterialTheme.typography.titleLarge,
            color = colors.primaryText
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.monitor_checklist_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedText
        )

        Spacer(modifier = Modifier.height(14.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.RocketLaunch,
            title = stringResource(R.string.fix_autostart_title),
            subtitle = stringResource(R.string.fix_autostart_desc),
            onClick = onOpenAutostart,
            testTag = "fix_row_autostart"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.BatteryChargingFull,
            title = stringResource(R.string.fix_battery_title),
            subtitle = stringResource(R.string.fix_battery_desc),
            onClick = onOpenBatteryNoRestrictions,
            testTag = "fix_row_battery"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.BedtimeOff,
            title = stringResource(R.string.fix_sleep_title),
            subtitle = stringResource(R.string.fix_sleep_desc),
            onClick = onOpenSleepStandby,
            testTag = "fix_row_sleep_standby"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.Lock,
            title = stringResource(R.string.fix_recents_title),
            subtitle = stringResource(R.string.fix_recents_desc),
            onClick = onOpenRecentsGuide,
            testTag = "fix_row_lock_recents"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.History,
            title = stringResource(R.string.fix_notif_history_title),
            subtitle = stringResource(R.string.fix_notif_history_desc),
            onClick = onOpenNotificationHistory,
            testTag = "fix_row_notification_history"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 4.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.Apps,
            title = stringResource(R.string.fix_default_apps_title),
            subtitle = stringResource(R.string.fix_default_apps_desc),
            onClick = onOpenDefaultApps,
            testTag = "fix_row_default_apps"
        )
    }
}

@Composable
private fun ChecklistActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SculptedIconWell(
            icon = icon,
            active = true,
            size = 38.dp,
            iconSize = 19.dp
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.mutedText,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun LockInRecentsSheetContent(
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = stringResource(R.string.sheet_recents_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.primaryText
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.sheet_recents_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.mutedText
        )

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.subtleSurface)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.card)
                        .border(1.5.dp, colors.primaryText, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(colors.pillSelectedBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.pillSelectedText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.mutedText.copy(alpha = 0.4f))
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sheet_recents_step1_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.sheet_recents_step1_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.sheet_recents_step2_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.sheet_recents_step2_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        MonochromePillButton(
            text = stringResource(R.string.sheet_recents_done),
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sheet_recents_done_button")
        )
    }
}
