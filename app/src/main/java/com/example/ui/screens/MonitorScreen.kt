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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BedtimeOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import com.example.BuildConfig
import com.example.R
import com.example.data.EngineCommandLog
import com.example.ui.HyperPushUiState
import com.example.ui.WeeklyDeliveryPoint
import com.example.ui.components.HyperCard
import com.example.ui.components.MonochromePillButton
import com.example.ui.theme.HyperPushTheme
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val BadgeOkGreen = Color(0xFF16A34A)
private val BadgeOkGreenDark = Color(0xFF22C55E)
private val BadgeErrColor = Color(0xFFDC2626)
private val BadgeErrColorDark = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen(
    uiState: HyperPushUiState,
    onOpenAutostart: () -> Unit,
    onOpenBatteryNoRestrictions: () -> Unit,
    onOpenSleepStandby: () -> Unit,
    onCheckPowerKeeperStatus: () -> Unit,
    onCheckFcmPort: () -> Unit,
    onRestorePowerKeeper: () -> Unit,
    onRunEngineNow: () -> Unit,
    onCheckUpdates: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    var showRecentsGuideSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onCheckPowerKeeperStatus()
        onCheckFcmPort()
    }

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
        item(key = "monitor_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.monitor_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.monitor_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText
                )
            }
        }

        item(key = "weekly_delivery_chart") {
            WeeklyDeliveryChartCard(
                points = uiState.weeklyDelivery,
                isEngineActive = uiState.isEngineActive
            )
        }

        item(key = "hyperos_checklist") {
            HyperOsChecklistCard(
                onOpenAutostart = onOpenAutostart,
                onOpenBatteryNoRestrictions = onOpenBatteryNoRestrictions,
                onOpenSleepStandby = onOpenSleepStandby,
                onOpenRecentsGuide = { showRecentsGuideSheet = true }
            )
        }

        item(key = "powerkeeper_status") {
            PowerKeeperStatusCard(
                isDisabled = uiState.isPowerKeeperDisabled,
                isExecuting = uiState.isExecutingEngine,
                onRestoreClick = onRestorePowerKeeper
            )
        }

        item(key = "engine_activity_log") {
            EngineActivityLogCard(
                lastPingTimestamp = uiState.lastPingTimestamp,
                totalPingsToday = uiState.totalPingsToday,
                dozeStatusLabel = uiState.dozeStatusLabel,
                fcmPortReachable = uiState.fcmPortReachable,
                logs = uiState.recentCommandLogs.take(5),
                isExecuting = uiState.isExecutingEngine,
                onRunNowClick = onRunEngineNow
            )
        }

        item(key = "app_updates") {
            AppUpdatesCard(
                isChecking = uiState.isCheckingForUpdate,
                onCheckUpdatesClick = onCheckUpdates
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
private fun AppUpdatesCard(
    isChecking: Boolean,
    onCheckUpdatesClick: () -> Unit
) {
    val colors = HyperPushTheme.colors

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monitor_app_updates_card"),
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
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = colors.primaryText,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.monitor_updates_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            R.string.monitor_updates_version_fmt,
                            BuildConfig.VERSION_NAME
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily
                        ),
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (isChecking) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.subtleSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 2.dp,
                        color = colors.primaryText
                    )
                    Text(
                        text = stringResource(R.string.monitor_checking_updates_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                MonochromePillButton(
                    text = stringResource(R.string.monitor_check_updates_btn),
                    onClick = onCheckUpdatesClick,
                    modifier = Modifier.testTag("monitor_check_updates_button"),
                    containerColor = colors.subtleSurface,
                    contentColor = colors.primaryText,
                    borderColor = colors.cardBorder,
                    horizontalPadding = 14.dp
                )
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
                    .testTag("powerkeeper_status_badge")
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
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeTextColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        MonochromePillButton(
            text = stringResource(R.string.monitor_pk_restore_btn),
            onClick = { if (!isExecuting) onRestoreClick() },
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .testTag("restore_powerkeeper_button"),
            containerColor = if (isDisabled) colors.pillSelectedBg else colors.subtleSurface,
            contentColor = if (isDisabled) colors.pillSelectedText else colors.primaryText,
            leadingIcon = Icons.Rounded.Restore
        )
    }
}

@Composable
private fun EngineActivityLogCard(
    lastPingTimestamp: Long,
    totalPingsToday: Int,
    dozeStatusLabel: String,
    fcmPortReachable: Boolean?,
    logs: List<EngineCommandLog>,
    isExecuting: Boolean,
    onRunNowClick: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val neverText = stringResource(R.string.monitor_stat_never)
    val lastPingFormatted = remember(lastPingTimestamp, neverText) {
        if (lastPingTimestamp <= 0L) {
            neverText
        } else {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastPingTimestamp))
        }
    }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("engine_activity_log_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = colors.primaryText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.monitor_log_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FcmPortStatusPill(reachable = fcmPortReachable)

                Surface(
                    onClick = { if (!isExecuting) onRunNowClick() },
                    modifier = Modifier
                        .testTag("engine_run_now_button")
                        .height(36.dp),
                    shape = CircleShape,
                    color = colors.pillSelectedBg,
                    contentColor = colors.pillSelectedText
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isExecuting) {
                            CircularProgressIndicator(
                                color = colors.pillSelectedText,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.monitor_log_running),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.monitor_log_run_now),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live 3-Column Telemetry Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryMiniTile(
                label = stringResource(R.string.monitor_stat_last_ping),
                value = lastPingFormatted,
                modifier = Modifier.weight(1f)
            )
            TelemetryMiniTile(
                label = stringResource(R.string.monitor_stat_pings_today),
                value = totalPingsToday.toString(),
                modifier = Modifier.weight(1f)
            )
            TelemetryMiniTile(
                label = stringResource(R.string.monitor_stat_doze),
                value = dozeStatusLabel,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.subtleSurface.copy(alpha = 0.6f))
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Text(
                    text = stringResource(R.string.monitor_log_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.subtleSurface.copy(alpha = 0.55f))
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                logs.forEachIndexed { index, entry ->
                    CommandLogRow(entry = entry)
                    if (index < logs.lastIndex) {
                        HorizontalDivider(
                            color = colors.divider,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FcmPortStatusPill(reachable: Boolean?) {
    val colors = HyperPushTheme.colors
    val label = when (reachable) {
        true -> stringResource(R.string.port_5228_ok)
        false -> stringResource(R.string.port_5228_blocked)
        null -> stringResource(R.string.port_5228_checking)
    }
    val textColor = when (reachable) {
        true -> colors.primaryText
        false -> colors.mutedText
        null -> colors.mutedText
    }
    val dotColor = when (reachable) {
        true -> colors.primaryText
        false -> colors.mutedText.copy(alpha = 0.45f)
        null -> colors.mutedText.copy(alpha = 0.6f)
    }

    Row(
        modifier = Modifier
            .testTag("fcm_port_5228_pill")
            .clip(CircleShape)
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .padding(horizontal = 8.dp, vertical = 5.dp),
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
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun TelemetryMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CommandLogRow(entry: EngineCommandLog) {
    val colors = HyperPushTheme.colors
    val timeText = remember(entry.timestampMs) {
        if (entry.timestampMs <= 0L) "--:--"
        else SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestampMs))
    }

    val okBg = if (colors.isDark) BadgeOkGreenDark.copy(alpha = 0.20f) else BadgeOkGreen.copy(alpha = 0.14f)
    val okText = if (colors.isDark) Color.White else BadgeOkGreen
    val errBg = if (colors.isDark) BadgeErrColorDark.copy(alpha = 0.22f) else BadgeErrColor.copy(alpha = 0.14f)
    val errText = if (colors.isDark) BadgeErrColorDark else BadgeErrColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (entry.success) okBg else errBg)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (entry.success) {
                    stringResource(R.string.badge_ok)
                } else {
                    stringResource(R.string.badge_err)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.success) okText else errText,
                fontWeight = FontWeight.Bold
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.command,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFamily
                ),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.detail.isNotBlank()) {
                Text(
                    text = entry.detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = timeText,
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedText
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
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFamily
                    ),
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
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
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
                        fontWeight = if (point.isToday) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun HyperOsChecklistCard(
    onOpenAutostart: () -> Unit,
    onOpenBatteryNoRestrictions: () -> Unit,
    onOpenSleepStandby: () -> Unit,
    onOpenRecentsGuide: () -> Unit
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
            description = stringResource(R.string.fix_autostart_desc),
            onClick = onOpenAutostart,
            testTag = "checklist_autostart"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 6.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.BatteryChargingFull,
            title = stringResource(R.string.fix_battery_title),
            description = stringResource(R.string.fix_battery_desc),
            onClick = onOpenBatteryNoRestrictions,
            testTag = "checklist_battery_no_restrictions"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 6.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.BedtimeOff,
            title = stringResource(R.string.fix_sleep_title),
            description = stringResource(R.string.fix_sleep_desc),
            onClick = onOpenSleepStandby,
            testTag = "checklist_sleep_standby"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 6.dp))

        ChecklistActionRow(
            icon = Icons.Rounded.Lock,
            title = stringResource(R.string.fix_recents_title),
            description = stringResource(R.string.fix_recents_desc),
            onClick = onOpenRecentsGuide,
            testTag = "checklist_lock_recents"
        )
    }
}

@Composable
private fun ChecklistActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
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
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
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
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .testTag("lock_recents_bottom_sheet")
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

        GuideStepCard(
            stepNumber = "01",
            title = stringResource(R.string.sheet_recents_step1_title),
            description = stringResource(R.string.sheet_recents_step1_desc)
        )
        Spacer(modifier = Modifier.height(12.dp))
        GuideStepCard(
            stepNumber = "02",
            title = stringResource(R.string.sheet_recents_step2_title),
            description = stringResource(R.string.sheet_recents_step2_desc)
        )

        Spacer(modifier = Modifier.height(22.dp))

        MonochromePillButton(
            text = stringResource(R.string.sheet_recents_done),
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("lock_recents_done_button")
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun GuideStepCard(
    stepNumber: String,
    title: String,
    description: String
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.pillSelectedBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.pillSelectedText
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
        }
    }
}
