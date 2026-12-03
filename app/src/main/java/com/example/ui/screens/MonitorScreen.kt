package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PushDiagnosticResult
import com.example.ui.HyperPushUiState
import com.example.ui.WeeklyDeliveryPoint
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.HyperCard
import com.example.ui.components.MonochromePillButton
import com.example.ui.theme.HyperPushTheme
import kotlin.math.roundToInt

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
    onOpenAutostart: () -> Unit,
    onOpenBatteryNoRestrictions: () -> Unit,
    onOpenSleepStandby: () -> Unit,
    onOpenNotificationHistory: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onCheckPowerKeeperStatus: () -> Unit,
    onRestorePowerKeeper: () -> Unit,
    onRunPushDiagnostic: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    var showRecentsGuideSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onCheckPowerKeeperStatus()
        onRunPushDiagnostic()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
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
                        text = stringResource(R.string.monitor_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderCircleIconButton(
                        icon = if (uiState.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        onClick = onToggleTheme,
                        testTag = "monitor_theme_toggle_button"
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

        item(key = "push_stack_diagnostic") {
            PushStackDiagnosticCard(
                diagnostic = uiState.pushDiagnostic,
                isChecking = uiState.isRunningDiagnostic,
                onCheckClick = onRunPushDiagnostic
            )
        }

        item(key = "weekly_delivery_chart") {
            WeeklyDeliveryChartCard(
                points = uiState.weeklyDelivery,
                isEngineActive = uiState.isEngineActive
            )
        }

        item(key = "powerkeeper_status") {
            PowerKeeperStatusCard(
                isDisabled = uiState.isPowerKeeperDisabled,
                isExecuting = uiState.isExecutingEngine,
                onRestoreClick = onRestorePowerKeeper
            )
        }

        item(key = "hyperos_checklist") {
            HyperOsChecklistCard(
                onOpenAutostart = onOpenAutostart,
                onOpenBatteryNoRestrictions = onOpenBatteryNoRestrictions,
                onOpenSleepStandby = onOpenSleepStandby,
                onOpenRecentsGuide = { showRecentsGuideSheet = true },
                onOpenNotificationHistory = onOpenNotificationHistory,
                onOpenDefaultApps = onOpenDefaultApps
            )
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

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_delivery_chart_card"),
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
                    val barHeight = size.height * clamped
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
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.subtleSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = colors.primaryText,
                        modifier = Modifier.size(19.dp)
                    )
                }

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
    isChecking: Boolean,
    onCheckClick: () -> Unit
) {
    val colors = HyperPushTheme.colors

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("push_stack_diagnostic_card"),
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

            MonochromePillButton(
                text = if (isChecking) "..." else stringResource(R.string.monitor_diag_check_btn),
                onClick = { if (!isChecking) onCheckClick() },
                modifier = Modifier.testTag("monitor_diag_check_button"),
                leadingIcon = Icons.Rounded.Refresh,
                horizontalPadding = 14.dp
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
                label = stringResource(R.string.monitor_diag_5228),
                value = when {
                    diagnostic == null -> "--"
                    diagnostic.port5228Reachable -> "OPEN"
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
            .clip(RoundedCornerShape(14.dp))
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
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
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = stringResource(R.string.monitor_checklist_title),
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
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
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
