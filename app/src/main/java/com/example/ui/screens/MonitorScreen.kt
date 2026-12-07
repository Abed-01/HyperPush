package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PushDiagnosticResult
import com.example.core.RomProfile
import com.example.core.RomType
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
import com.example.ui.components.bouncyPillPress
import com.example.ui.components.parallaxDeckItem
import com.example.ui.components.sculptedCard
import com.example.ui.theme.HyperPushTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BadgeOkGreen = Color(0xFF16A34A)
private val BadgeOkGreenDark = Color(0xFF22C55E)

// [DEMO 1] Monitor Screen Lean Cleanup + [DEMO 6] Icon-First Refresh & 2x2 Shortcut Grid
@Composable
fun MonitorScreen(
    uiState: HyperPushUiState,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOptimizeGlobalReadiness: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBatteryNoRestrictions: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenSleepStandby: () -> Unit,
    onOpenNotificationHistory: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onRunPushDiagnostic: () -> Unit,
    contentPadding: PaddingValues,
    parallaxDirection: Int = 1,
    parallaxTriggerKey: Any = Unit,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    var showShareSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .parallaxDeckItem(
                        index = 0,
                        direction = parallaxDirection,
                        triggerKey = parallaxTriggerKey
                    )
            ) {
                GlobalReadinessScoreCard(
                    scorePercent = uiState.readinessScorePercent,
                    checks = uiState.readinessChecks,
                    romType = uiState.romType,
                    romProfile = uiState.romProfile,
                    isOptimizing = uiState.isExecutingEngine,
                    onOptimizeClick = onOptimizeGlobalReadiness
                )
            }
        }

        item(key = "push_stack_diagnostic") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .parallaxDeckItem(
                        index = 1,
                        direction = parallaxDirection,
                        triggerKey = parallaxTriggerKey
                    )
            ) {
                PushStackDiagnosticCard(
                    diagnostic = uiState.pushDiagnostic,
                    fcmPort = uiState.fcmPort,
                    isChecking = uiState.isRunningDiagnostic,
                    onCheckClick = onRunPushDiagnostic
                )
            }
        }

        item(key = "weekly_delivery_chart") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .parallaxDeckItem(
                        index = 2,
                        direction = parallaxDirection,
                        triggerKey = parallaxTriggerKey
                    )
            ) {
                WeeklyDeliveryChartCard(
                    points = uiState.weeklyDelivery,
                    isEngineActive = uiState.isEngineActive
                )
            }
        }

        item(key = "hyperos_checklist") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .parallaxDeckItem(
                        index = 3,
                        direction = parallaxDirection,
                        triggerKey = parallaxTriggerKey
                    )
            ) {
                SystemShortcutsCard(
                    romProfile = uiState.romProfile,
                    onOpenAutostart = onOpenAutostart,
                    onOpenBatteryNoRestrictions = onOpenBatteryNoRestrictions,
                    onOpenNotificationAccess = onOpenNotificationHistory,
                    onOpenDefaultApps = onOpenDefaultApps
                )
            }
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
    romProfile: RomProfile,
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
                            text = romProfile.badgeLabel,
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
private fun PushStackDiagnosticCard(
    diagnostic: PushDiagnosticResult?,
    fcmPort: Int,
    isChecking: Boolean,
    onCheckClick: () -> Unit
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

            // [DEMO 6] Compact 36dp circular sculpted Refresh icon button with 360-degree spin while probing
            val refreshRotation: Float = if (isChecking) {
                val spinTransition = rememberInfiniteTransition(label = "diag_refresh_spin")
                val angle by spinTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 850, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "diag_refresh_spin_angle"
                )
                angle
            } else {
                0f
            }
            val refreshInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bouncyPillPress(refreshInteraction)
                    .size(36.dp)
                    .testTag("monitor_diag_check_button")
                    .sculptedCard(
                        cornerRadius = 999.dp,
                        isDark = colors.isDark,
                        style = SculptedStyle.ELEVATED_CIRCLE
                    )
                    .clip(CircleShape)
                    .clickable(
                        enabled = !isChecking,
                        interactionSource = refreshInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onCheckClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = HyperIcons.RefreshBold,
                    contentDescription = stringResource(R.string.cd_refresh_push_diagnostic),
                    tint = colors.primaryText,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = refreshRotation }
                )
            }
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
private fun SystemShortcutsCard(
    romProfile: RomProfile,
    onOpenAutostart: () -> Unit,
    onOpenBatteryNoRestrictions: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenDefaultApps: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val cardTitle = when (romProfile) {
        RomProfile.XIAOMI_HYPEROS_CN -> stringResource(R.string.monitor_shortcuts_hyperos)
        RomProfile.VIVO_ORIGINOS_CN -> stringResource(R.string.monitor_shortcuts_originos)
        RomProfile.OPPO_COLOROS_CN -> stringResource(R.string.monitor_shortcuts_coloros)
        RomProfile.HONOR_MAGICOS_CN -> stringResource(R.string.monitor_shortcuts_magicos)
        RomProfile.GLOBAL_ANDROID -> stringResource(R.string.monitor_shortcuts_system)
    }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hyperos_checklist_card"),
        style = SculptedStyle.MAJOR,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = cardTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleSurface)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = romProfile.badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = colors.primaryText,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SystemShortcutRow(
            icon = HyperIcons.TileAutostart,
            title = stringResource(R.string.shortcut_autostart_title),
            description = stringResource(R.string.shortcut_autostart_desc),
            onClick = onOpenAutostart,
            testTag = "fix_row_autostart"
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            thickness = 0.75.dp,
            color = colors.divider
        )
        SystemShortcutRow(
            icon = HyperIcons.TileBattery,
            title = stringResource(R.string.shortcut_battery_title),
            description = stringResource(R.string.shortcut_battery_desc),
            onClick = onOpenBatteryNoRestrictions,
            testTag = "fix_row_battery"
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            thickness = 0.75.dp,
            color = colors.divider
        )
        SystemShortcutRow(
            icon = HyperIcons.TileAlerts,
            title = stringResource(R.string.shortcut_notif_access_title),
            description = stringResource(R.string.shortcut_notif_access_desc),
            onClick = onOpenNotificationAccess,
            testTag = "fix_row_notification_history"
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            thickness = 0.75.dp,
            color = colors.divider
        )
        SystemShortcutRow(
            icon = HyperIcons.TileApps,
            title = stringResource(R.string.shortcut_default_apps_title),
            description = stringResource(R.string.shortcut_default_apps_desc),
            onClick = onOpenDefaultApps,
            testTag = "fix_row_default_apps"
        )
    }
}

@Composable
private fun SystemShortcutRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SculptedIconWell(
            icon = icon,
            active = true,
            size = 38.dp,
            iconSize = 19.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = HyperIcons.ChevronRightBold,
            contentDescription = null,
            tint = colors.mutedText.copy(alpha = 0.78f),
            modifier = Modifier.size(16.dp)
        )
    }
}
