package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PushMode
import com.example.core.ShizukuState
import com.example.data.InstalledAppInfo
import com.example.ui.HyperPushUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.HyperCard
import com.example.ui.components.MonochromePillButton
import com.example.ui.components.MonochromeSwitch
import com.example.ui.theme.HeroPillSurface
import com.example.ui.theme.HeroSheen
import com.example.ui.theme.HeroTextMuted
import com.example.ui.theme.HeroTextPrimary
import com.example.ui.theme.HeroTrack
import com.example.ui.theme.HyperPushTheme
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun HomeScreen(
    uiState: HyperPushUiState,
    onToggleTheme: () -> Unit,
    onShizukuAction: (ShizukuState) -> Unit,
    onToggleEngineActive: () -> Unit,
    onSelectPushMode: (PushMode) -> Unit,
    onConfirmDisablePowerKeeper: () -> Unit,
    onDismissPowerKeeperDialog: () -> Unit,
    onNavigateToApps: () -> Unit,
    onDisableDeepDozeChange: (Boolean) -> Unit,
    onGoogleFcmLockChange: (Boolean) -> Unit,
    onHeartbeatPingChange: (Boolean) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "home_header") {
            HomeHeader(
                shizukuState = uiState.shizukuState,
                isDarkTheme = uiState.isDarkTheme,
                onToggleTheme = onToggleTheme
            )
        }

        item(key = "shizuku_banner") {
            AnimatedVisibility(
                visible = uiState.shizukuState != ShizukuState.LINKED,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(180)) + shrinkVertically()
            ) {
                ShizukuStatusBanner(
                    state = uiState.shizukuState,
                    onActionClick = { onShizukuAction(uiState.shizukuState) }
                )
            }
        }

        item(key = "hero_card") {
            ObsidianHeroCard(
                isEngineActive = uiState.isEngineActive,
                pushMode = uiState.pushMode,
                pushHealthPercent = uiState.pushHealthPercent,
                onToggleEngineActive = onToggleEngineActive,
                onSelectPushMode = onSelectPushMode
            )
        }

        item(key = "bento_row") {
            BentoMetricsRow(
                fcmBars = uiState.fcmPulseBars,
                pushHealthPercent = uiState.pushHealthPercent,
                protectedCount = uiState.activeProtectedCount,
                isEngineActive = uiState.isEngineActive
            )
        }

        item(key = "protected_apps_preview") {
            ProtectedAppsPreviewCard(
                previewApps = uiState.protectedPreviewApps,
                totalProtectedCount = uiState.activeProtectedCount,
                onManageClick = onNavigateToApps
            )
        }

        item(key = "core_engine_toggles") {
            CoreEngineCard(
                disableDeepDoze = uiState.disableDeepDoze,
                googleFcmLock = uiState.googleFcmLock,
                heartbeatPing4m = uiState.heartbeatPing4m,
                onDisableDeepDozeChange = onDisableDeepDozeChange,
                onGoogleFcmLockChange = onGoogleFcmLockChange,
                onHeartbeatPingChange = onHeartbeatPingChange
            )
        }
    }

    if (uiState.showPowerKeeperConfirmDialog) {
        PowerKeeperConfirmDialog(
            onConfirm = onConfirmDisablePowerKeeper,
            onDismiss = onDismissPowerKeeperDialog
        )
    }
}

@Composable
private fun HomeHeader(
    shizukuState: ShizukuState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val shizukuSubtitle = when (shizukuState) {
        ShizukuState.LINKED -> stringResource(R.string.shizuku_status_linked)
        ShizukuState.NOT_INSTALLED -> stringResource(R.string.shizuku_status_not_installed)
        ShizukuState.STOPPED -> stringResource(R.string.shizuku_status_stopped)
        ShizukuState.NO_PERMISSION -> stringResource(R.string.shizuku_status_permission)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (shizukuState == ShizukuState.LINKED) colors.primaryText
                            else colors.mutedText.copy(alpha = 0.6f)
                        )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${stringResource(R.string.header_region_prefix)} • $shizukuSubtitle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            onClick = onToggleTheme,
            modifier = Modifier
                .testTag("theme_toggle_button")
                .minimumInteractiveComponentSize()
                .size(44.dp),
            shape = CircleShape,
            color = colors.card,
            contentColor = colors.primaryText,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.cardBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ShizukuStatusBanner(
    state: ShizukuState,
    onActionClick: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val (titleRes, descRes, actionRes, icon) = when (state) {
        ShizukuState.NOT_INSTALLED -> Quad(
            R.string.shizuku_banner_required_title,
            R.string.shizuku_banner_required_desc,
            R.string.shizuku_banner_download,
            Icons.Rounded.Download
        )
        ShizukuState.STOPPED -> Quad(
            R.string.shizuku_banner_stopped_title,
            R.string.shizuku_banner_stopped_desc,
            R.string.shizuku_banner_open,
            Icons.Rounded.PlayArrow
        )
        ShizukuState.NO_PERMISSION -> Quad(
            R.string.shizuku_banner_permission_title,
            R.string.shizuku_banner_permission_desc,
            R.string.shizuku_banner_allow,
            Icons.Rounded.Key
        )
        ShizukuState.LINKED -> return
    }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shizuku_status_banner"),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.subtleSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primaryText,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            MonochromePillButton(
                text = stringResource(actionRes),
                onClick = onActionClick,
                modifier = Modifier.testTag("shizuku_banner_action_button"),
                horizontalPadding = 14.dp
            )
        }
    }
}

@Composable
private fun ObsidianHeroCard(
    isEngineActive: Boolean,
    pushMode: PushMode,
    pushHealthPercent: Int,
    onToggleEngineActive: () -> Unit,
    onSelectPushMode: (PushMode) -> Unit
) {
    val colors = HyperPushTheme.colors
    val shape = RoundedCornerShape(28.dp)

    val statusBadge = when {
        !isEngineActive -> stringResource(R.string.hero_badge_paused)
        pushMode == PushMode.MAX_PK_OFF -> stringResource(R.string.hero_badge_max)
        pushMode == PushMode.SHIZUKU -> stringResource(R.string.hero_badge_shizuku)
        else -> stringResource(R.string.hero_badge_normal)
    }

    val speedReadout = when {
        !isEngineActive -> stringResource(R.string.hero_speed_off)
        pushMode == PushMode.SHIZUKU || pushMode == PushMode.MAX_PK_OFF ->
            stringResource(R.string.hero_speed_shizuku)
        else -> stringResource(R.string.hero_speed_normal)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (pushHealthPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "hero_health_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("obsidian_hero_card")
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(colors.heroStart, colors.heroEnd),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 1200f)
                )
            )
            .drawBehind {
                // Glossy top-right radial highlight sheen
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(HeroSheen, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.85f, size.height * 0.08f)
                )
            }
            .border(1.dp, colors.heroBorder, shape)
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Row: Status Pill + Active/Turn On toggle pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(HeroPillSurface)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isEngineActive) HeroTextPrimary else HeroTextMuted
                            )
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = HeroTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                MonochromePillButton(
                    text = if (isEngineActive) {
                        stringResource(R.string.hero_action_active)
                    } else {
                        stringResource(R.string.hero_action_turn_on)
                    },
                    onClick = onToggleEngineActive,
                    modifier = Modifier.testTag("hero_power_toggle_button"),
                    containerColor = if (isEngineActive) HeroTextPrimary else HeroPillSurface,
                    contentColor = if (isEngineActive) Color(0xFF09090B) else HeroTextPrimary,
                    borderColor = if (isEngineActive) null else Color.White.copy(alpha = 0.2f),
                    leadingIcon = Icons.Rounded.Bolt,
                    horizontalPadding = 14.dp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Display Speed Readout + Push Health %
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = speedReadout,
                        style = MaterialTheme.typography.displayLarge,
                        color = HeroTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isEngineActive) "FCM delivery latency" else "Push guard suspended",
                        style = MaterialTheme.typography.bodySmall,
                        color = HeroTextMuted
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$pushHealthPercent%",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFamily
                        ),
                        color = HeroTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.hero_push_health_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = HeroTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Horizontal White Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(HeroTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(HeroTextPrimary)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3-Mode Segmented Monochrome Pill Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HeroModeSegment(
                    label = stringResource(R.string.hero_mode_shizuku_short),
                    selected = pushMode == PushMode.SHIZUKU,
                    onClick = { onSelectPushMode(PushMode.SHIZUKU) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_shizuku_button")
                )
                HeroModeSegment(
                    label = stringResource(R.string.hero_mode_normal_short),
                    selected = pushMode == PushMode.NORMAL,
                    onClick = { onSelectPushMode(PushMode.NORMAL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_normal_button")
                )
                HeroModeSegment(
                    label = stringResource(R.string.hero_mode_max_short),
                    selected = pushMode == PushMode.MAX_PK_OFF,
                    onClick = { onSelectPushMode(PushMode.MAX_PK_OFF) },
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("mode_max_pk_off_button")
                )
            }
        }
    }
}

@Composable
private fun HeroModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) HeroTextPrimary else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "mode_segment_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF09090B) else HeroTextMuted,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "mode_segment_text"
    )

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = textColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PowerKeeperConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("powerkeeper_confirm_dialog"),
        containerColor = colors.card,
        titleContentColor = colors.primaryText,
        textContentColor = colors.mutedText,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.pk_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = stringResource(R.string.pk_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText
            )
        },
        dismissButton = {
            MonochromePillButton(
                text = stringResource(R.string.pk_dialog_cancel),
                onClick = onDismiss,
                modifier = Modifier.testTag("pk_dialog_cancel_button"),
                containerColor = colors.subtleSurface,
                contentColor = colors.primaryText,
                horizontalPadding = 16.dp
            )
        },
        confirmButton = {
            MonochromePillButton(
                text = stringResource(R.string.pk_dialog_confirm),
                onClick = onConfirm,
                modifier = Modifier.testTag("pk_dialog_confirm_button"),
                containerColor = colors.pillSelectedBg,
                contentColor = colors.pillSelectedText,
                horizontalPadding = 16.dp
            )
        }
    )
}

@Composable
private fun BentoMetricsRow(
    fcmBars: List<Float>,
    pushHealthPercent: Int,
    protectedCount: Int,
    isEngineActive: Boolean
) {
    val colors = HyperPushTheme.colors
    val animatedRing by animateFloatAsState(
        targetValue = (pushHealthPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "bento_guard_ring"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Card: FCM Pulse (7 rounded vertical pill bars)
        HyperCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("bento_fcm_pulse_card"),
            contentPadding = PaddingValues(16.dp)
        ) {
            Text(
                text = stringResource(R.string.bento_fcm_pulse),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.bento_fcm_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Spacer(modifier = Modifier.height(18.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            ) {
                val count = fcmBars.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.48f).coerceAtMost(12.dp.toPx())
                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                fcmBars.forEachIndexed { index, value ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    // Subtle vertical pill background track
                    drawRoundRect(
                        color = colors.chartTrack,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius
                    )
                    // Active bar pill (empty track when value == 0f / no recorded cycle yet)
                    if (value > 0f) {
                        val clamped = value.coerceIn(0.2f, 1f)
                        val barHeight = size.height * clamped
                        val top = size.height - barHeight
                        val isErrorCycle = value <= 0.3f
                        val barColor = when {
                            isErrorCycle -> colors.chartBarMuted
                            isEngineActive && index == count - 1 -> colors.chartBarActive
                            isEngineActive -> colors.chartBarActive.copy(alpha = 0.72f)
                            else -> colors.chartBarMuted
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

        // Right Card: Guard Circular Ring
        HyperCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("bento_guard_card"),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bento_guard),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = colors.mutedText,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(78.dp)) {
                    val strokePx = 7.dp.toPx()
                    val diameter = size.minDimension - strokePx
                    val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = colors.chartTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = if (isEngineActive) colors.chartBarActive else colors.chartBarMuted,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedRing,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$pushHealthPercent%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.primaryText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.bento_guard_apps_fmt, protectedCount),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun ProtectedAppsPreviewCard(
    previewApps: List<InstalledAppInfo>,
    totalProtectedCount: Int,
    onManageClick: () -> Unit
) {
    val colors = HyperPushTheme.colors

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("protected_apps_preview_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.protected_apps_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.bento_guard_apps_fmt, totalProtectedCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
            }

            MonochromePillButton(
                text = stringResource(R.string.protected_apps_manage),
                onClick = onManageClick,
                modifier = Modifier.testTag("manage_protected_apps_button"),
                containerColor = colors.subtleSurface,
                contentColor = colors.primaryText,
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                horizontalPadding = 14.dp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (previewApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.subtleSurface.copy(alpha = 0.65f))
                    .clickable(onClick = onManageClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = stringResource(R.string.protected_apps_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                previewApps.forEach { app ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.subtleSurface)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AppDrawableIcon(
                                drawable = app.icon,
                                bitmap = app.iconBitmap,
                                contentDescription = app.label,
                                size = 40.dp,
                                cornerRadius = 11.dp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val emptySlots = (4 - previewApps.size).coerceAtLeast(0)
                repeat(emptySlots) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            if (totalProtectedCount > 4) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.protected_apps_more_fmt, totalProtectedCount - 4),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedText
                )
            }
        }
    }
}

@Composable
private fun CoreEngineCard(
    disableDeepDoze: Boolean,
    googleFcmLock: Boolean,
    heartbeatPing4m: Boolean,
    onDisableDeepDozeChange: (Boolean) -> Unit,
    onGoogleFcmLockChange: (Boolean) -> Unit,
    onHeartbeatPingChange: (Boolean) -> Unit
) {
    val colors = HyperPushTheme.colors

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("core_engine_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = stringResource(R.string.engine_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.primaryText
        )
        Spacer(modifier = Modifier.height(12.dp))

        EngineToggleRow(
            title = stringResource(R.string.engine_disable_doze_title),
            subtitle = stringResource(R.string.engine_disable_doze_desc),
            checked = disableDeepDoze,
            onCheckedChange = onDisableDeepDozeChange,
            testTag = "switch_disable_deep_doze"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))
        EngineToggleRow(
            title = stringResource(R.string.engine_fcm_lock_title),
            subtitle = stringResource(R.string.engine_fcm_lock_desc),
            checked = googleFcmLock,
            onCheckedChange = onGoogleFcmLockChange,
            testTag = "switch_google_fcm_lock"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))
        EngineToggleRow(
            title = stringResource(R.string.engine_heartbeat_title),
            subtitle = stringResource(R.string.engine_heartbeat_desc),
            checked = heartbeatPing4m,
            onCheckedChange = onHeartbeatPingChange,
            testTag = "switch_heartbeat_ping"
        )
    }
}

@Composable
private fun EngineToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
        }
        MonochromeSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescriptionText = title,
            testTag = testTag
        )
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
