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
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.HyperPushUiState
import com.example.ui.WeeklyDeliveryPoint
import com.example.ui.components.HyperCard
import com.example.ui.components.MonochromePillButton
import com.example.ui.theme.HyperPushTheme
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen(
    uiState: HyperPushUiState,
    onOpenAutostart: () -> Unit,
    onOpenBatteryNoRestrictions: () -> Unit,
    onOpenSleepStandby: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    var showRecentsGuideSheet by remember { mutableStateOf(false) }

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
    val avgPercent = if (points.isEmpty()) 0 else {
        (points.map { it.score }.average() * 100.0).roundToInt()
    }
    val peakIndex = points.indices.maxByOrNull { points[it].score } ?: -1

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
                    text = stringResource(R.string.monitor_weekly_avg_fmt, avgPercent),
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
                    text = "$avgPercent%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.primaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Thick rounded monochrome vertical pill bars (Mon-Sun)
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
                // Full height capsule track
                drawRoundRect(
                    color = colors.chartTrack,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = radius
                )

                // Filled monochrome bar
                val clamped = point.score.coerceIn(0.14f, 1f)
                val barHeight = size.height * clamped
                val top = size.height - barHeight
                val barColor = when {
                    !isEngineActive -> colors.chartBarMuted
                    index == peakIndex -> colors.chartBarActive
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

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { index, point ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = point.dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (index == peakIndex) colors.primaryText else colors.mutedText,
                        fontWeight = if (index == peakIndex) FontWeight.Bold else FontWeight.Medium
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
