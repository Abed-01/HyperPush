package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HourlyUptimeSlot
import com.example.data.HourlyUptimeState
import com.example.data.HyperPushPreferences
import com.example.ui.theme.HyperPushTheme
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DIAL_MIN_MINUTES = HyperPushPreferences.MIN_HEARTBEAT_INTERVAL_MINUTES // 4
private const val DIAL_MAX_MINUTES = HyperPushPreferences.MAX_HEARTBEAT_INTERVAL_MINUTES // 16
private const val DIAL_TICK_COUNT = 31
private const val DIAL_START_ANGLE_DEG = 135f
private const val DIAL_SWEEP_ANGLE_DEG = 270f

private val DialEmerald = Color(0xFF10B981)
private val DialLightCoreObsidian = Color(0xFF0D0F14)
private val DialDarkCoreCeramic = Color(0xFFF4F6FA)
private val DialDarkCoreInk = Color(0xFF0B0D12)
private val DialLightHaloInk = Color(0xFF111318)

private val UptimeActiveGreen = Color(0xFF10B981)
private val UptimePausedAmber = Color(0xFFF59E0B)
private val UptimeErrorRed = Color(0xFFEF4444)

@Composable
fun HeartbeatDialPanel(
    intervalMinutes: Int,
    heartbeatEnabled: Boolean,
    sleepScheduleEnabled: Boolean,
    sleepStartHour: Int,
    sleepEndHour: Int,
    lowBatteryPauseEnabled: Boolean,
    lowBatteryThresholdPercent: Int = HyperPushPreferences.DEFAULT_LOW_BATTERY_THRESHOLD,
    hourlyUptime: List<HourlyUptimeSlot> = remember { (0..23).map { HourlyUptimeSlot(hour = it) } },
    onIntervalChange: (Int) -> Unit,
    onHeartbeatToggle: (Boolean) -> Unit,
    onNightDozeToggle: (Boolean) -> Unit,
    onLowBatteryPauseToggle: (Boolean) -> Unit,
    onNightDozeCardClick: () -> Unit = { onNightDozeToggle(!sleepScheduleEnabled) },
    parallaxDirection: Int = 1,
    parallaxTriggerKey: Any = Unit,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val haptic = LocalHapticFeedback.current
    val clamped = intervalMinutes.coerceIn(DIAL_MIN_MINUTES, DIAL_MAX_MINUTES)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Precision 31-tick Heartbeat Dial Card
        HyperCard(
            modifier = Modifier
                .fillMaxWidth()
                .parallaxDeckItem(
                    index = 0,
                    direction = parallaxDirection,
                    triggerKey = parallaxTriggerKey
                ),
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.heartbeat_dial_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        Text(
                            text = stringResource(R.string.heartbeat_dial_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                    MonochromeSwitch(
                        checked = heartbeatEnabled,
                        onCheckedChange = onHeartbeatToggle,
                        contentDescriptionText = stringResource(R.string.heartbeat_dial_title),
                        testTag = "switch_heartbeat_dial_enabled"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                PrecisionTickDial(
                    intervalMinutes = clamped,
                    heartbeatEnabled = heartbeatEnabled,
                    onIntervalChange = onIntervalChange,
                    modifier = Modifier
                        .size(238.dp)
                        .testTag("heartbeat_precision_dial")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom stepper row: Automatic | - | +
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isAutoActive = clamped == HyperPushPreferences.DEFAULT_HEARTBEAT_INTERVAL_MINUTES
                    val autoContainerColor = if (isAutoActive) {
                        colors.pillSelectedBg
                    } else {
                        if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF18181E) else androidx.compose.ui.graphics.Color(0xFFFFFFFF)
                    }
                    val autoContentColor = if (isAutoActive) {
                        colors.pillSelectedText
                    } else {
                        colors.primaryText
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isAutoActive) {
                                    Modifier
                                } else {
                                    Modifier.sculptedCard(
                                        cornerRadius = 999.dp,
                                        isDark = colors.isDark,
                                        style = SculptedStyle.COMPACT
                                    )
                                }
                            )
                    ) {
                        MonochromePillButton(
                            text = stringResource(R.string.heartbeat_automatic),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onIntervalChange(HyperPushPreferences.DEFAULT_HEARTBEAT_INTERVAL_MINUTES)
                            },
                            filled = isAutoActive,
                            containerColor = autoContainerColor,
                            contentColor = autoContentColor,
                            borderColor = if (isAutoActive) null else Color.Transparent,
                            leadingIcon = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("heartbeat_automatic_button"),
                            height = 44.dp
                        )
                    }

                    DialStepperButton(
                        icon = HyperIcons.MinusBold,
                        contentDescription = stringResource(R.string.cd_decrease_heartbeat),
                        enabled = clamped > DIAL_MIN_MINUTES,
                        onClick = { onIntervalChange((clamped - 1).coerceAtLeast(DIAL_MIN_MINUTES)) },
                        testTag = "heartbeat_minus_button"
                    )

                    DialStepperButton(
                        icon = HyperIcons.PlusBold,
                        contentDescription = stringResource(R.string.cd_increase_heartbeat),
                        enabled = clamped < DIAL_MAX_MINUTES,
                        onClick = { onIntervalChange((clamped + 1).coerceAtMost(DIAL_MAX_MINUTES)) },
                        testTag = "heartbeat_plus_button"
                    )
                }
            }
        }

        // Compact sculpted 24h Uptime Strip directly below the Hero Twin Dial
        Uptime24hCard(
            slots = hourlyUptime,
            modifier = Modifier.parallaxDeckItem(
                index = 1,
                direction = parallaxDirection,
                triggerKey = parallaxTriggerKey
            )
        )

        // Side-by-side sculpted Night Doze & Low Pause cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .parallaxDeckItem(
                    index = 2,
                    direction = parallaxDirection,
                    triggerKey = parallaxTriggerKey
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HyperCard(
                modifier = Modifier
                    .weight(1f)
                    .testTag("heartbeat_night_doze_card"),
                cornerRadius = 22.dp,
                style = SculptedStyle.COMPACT,
                contentPadding = PaddingValues(16.dp),
                onClick = onNightDozeCardClick
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SculptedIconWell(
                            icon = HyperIcons.NightDoze,
                            active = sleepScheduleEnabled,
                            size = 38.dp,
                            iconSize = 19.dp
                        )
                        MonochromeSwitch(
                            checked = sleepScheduleEnabled,
                            onCheckedChange = onNightDozeToggle,
                            contentDescriptionText = stringResource(R.string.heartbeat_night_doze_title),
                            testTag = "switch_heartbeat_night_doze"
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.heartbeat_night_doze_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = "${formatDialHour(sleepStartHour)} – ${formatDialHour(sleepEndHour)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                }
            }

            HyperCard(
                modifier = Modifier
                    .weight(1f)
                    .testTag("heartbeat_low_pause_card"),
                cornerRadius = 22.dp,
                style = SculptedStyle.COMPACT,
                contentPadding = PaddingValues(16.dp),
                onClick = { onLowBatteryPauseToggle(!lowBatteryPauseEnabled) }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SculptedIconWell(
                            icon = HyperIcons.LowBatteryPause,
                            active = lowBatteryPauseEnabled,
                            size = 38.dp,
                            iconSize = 19.dp
                        )
                        MonochromeSwitch(
                            checked = lowBatteryPauseEnabled,
                            onCheckedChange = onLowBatteryPauseToggle,
                            contentDescriptionText = stringResource(R.string.heartbeat_low_pause_title),
                            testTag = "switch_heartbeat_low_pause"
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.heartbeat_low_pause_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = "<${lowBatteryThresholdPercent}% Auto-Pause",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Uptime24hCard(
    slots: List<HourlyUptimeSlot>,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val haptic = LocalHapticFeedback.current
    val normalizedSlots = remember(slots) {
        val byHour = slots.associateBy { it.hour }
        (0..23).map { hour -> byHour[hour] ?: HourlyUptimeSlot(hour = hour) }
    }
    val currentHour = remember {
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
    }
    var selectedHour by remember { mutableIntStateOf(currentHour) }

    val recordedSlots = remember(normalizedSlots) {
        normalizedSlots.filter { it.state != HourlyUptimeState.NONE }
    }
    val healthyPercent = remember(recordedSlots) {
        if (recordedSlots.isEmpty()) {
            null
        } else {
            val activeCount = recordedSlots.count { it.state == HourlyUptimeState.ACTIVE }
            ((activeCount * 100f) / recordedSlots.size.toFloat()).roundToInt().coerceIn(0, 100)
        }
    }

    val selectedSlot = normalizedSlots[selectedHour.coerceIn(0, 23)]
    val statusLabel = when (selectedSlot.state) {
        HourlyUptimeState.ACTIVE -> stringResource(R.string.uptime_status_active)
        HourlyUptimeState.PAUSED -> stringResource(R.string.uptime_status_paused)
        HourlyUptimeState.ERROR -> stringResource(R.string.uptime_status_error)
        HourlyUptimeState.NONE -> stringResource(R.string.uptime_status_none)
    }
    val statusTint = when (selectedSlot.state) {
        HourlyUptimeState.ACTIVE -> UptimeActiveGreen
        HourlyUptimeState.PAUSED -> UptimePausedAmber
        HourlyUptimeState.ERROR -> UptimeErrorRed
        HourlyUptimeState.NONE -> colors.mutedText
    }
    val hourText = String.format(Locale.US, "%02d:00", selectedSlot.hour)
    val summaryLine = if (selectedSlot.avgMs != null && selectedSlot.avgMs > 0L && selectedSlot.state != HourlyUptimeState.NONE) {
        "$hourText · $statusLabel · ${selectedSlot.avgMs} ms avg"
    } else {
        "$hourText · $statusLabel"
    }

    HyperCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("heartbeat_24h_uptime_card"),
        cornerRadius = 24.dp,
        style = SculptedStyle.COMPACT,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.uptime_24h_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.primaryText
                )
                Text(
                    text = if (healthyPercent != null) {
                        stringResource(R.string.uptime_24h_healthy_fmt, healthyPercent)
                    } else {
                        stringResource(R.string.uptime_24h_no_data)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    ),
                    color = when {
                        healthyPercent == null -> colors.mutedText
                        healthyPercent >= 80 -> UptimeActiveGreen
                        healthyPercent >= 50 -> UptimePausedAmber
                        else -> UptimeErrorRed
                    }
                )
            }

            // 24 slim rounded vertical bars (00:00 - 23:00)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                normalizedSlots.forEach { slot ->
                    val isSelected = slot.hour == selectedHour
                    val barColor = when (slot.state) {
                        HourlyUptimeState.ACTIVE -> UptimeActiveGreen
                        HourlyUptimeState.PAUSED -> UptimePausedAmber
                        HourlyUptimeState.ERROR -> UptimeErrorRed
                        HourlyUptimeState.NONE -> colors.chartTrack
                    }
                    val barHeight = when {
                        isSelected -> 28.dp
                        slot.state == HourlyUptimeState.NONE -> 18.dp
                        else -> 22.dp
                    }
                    val barCd = String.format(Locale.US, "%02d:00", slot.hour)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("uptime_bar_${slot.hour}")
                            .semantics { contentDescription = barCd }
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) {
                                if (selectedHour != slot.hour) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedHour = slot.hour
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeight)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isSelected) barColor else barColor.copy(alpha = if (slot.state == HourlyUptimeState.NONE) 1f else 0.78f)
                                )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 3.dp else 0.dp)
                                .clip(CircleShape)
                                .background(colors.primaryText)
                        )
                    }
                }
            }

            // Compact selected hour summary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusTint)
                    )
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("uptime_24h_selected_summary")
                    )
                }
                Text(
                    text = "00–23h",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp
                    ),
                    color = colors.mutedText
                )
            }
        }
    }
}

@Composable
private fun PrecisionTickDial(
    intervalMinutes: Int,
    heartbeatEnabled: Boolean,
    onIntervalChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val haptic = LocalHapticFeedback.current
    val latestCallback by rememberUpdatedState(onIntervalChange)
    val latestMinutes by rememberUpdatedState(intervalMinutes)
    val fraction = ((intervalMinutes - DIAL_MIN_MINUTES).toFloat() /
        (DIAL_MAX_MINUTES - DIAL_MIN_MINUTES).toFloat()).coerceIn(0f, 1f)
    val activeTicks = (fraction * (DIAL_TICK_COUNT - 1)).roundToInt()

    val activeDimAlpha by animateFloatAsState(
        targetValue = if (heartbeatEnabled) 1f else 0.34f,
        animationSpec = tween(durationMillis = 240),
        label = "dial_enabled_alpha"
    )

    val orbitAngle: Float = if (heartbeatEnabled) {
        val orbitTransition = rememberInfiniteTransition(label = "heartbeat_emerald_orbit")
        val angle by orbitTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "heartbeat_emerald_orbit_angle"
        )
        angle
    } else {
        0f
    }

    val primaryColor = colors.primaryText
    val activePrimaryColor = primaryColor.copy(alpha = activeDimAlpha)
    val trackColor = colors.primaryText.copy(alpha = if (colors.isDark) 0.16f else 0.14f)
    val orbHaloColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        DialLightHaloInk.copy(alpha = 0.05f)
    }
    val coreBgColor = if (colors.isDark) DialDarkCoreCeramic else DialLightCoreObsidian
    val corePrimaryTextColor = if (colors.isDark) DialDarkCoreInk else Color.White
    val coreSubtextColor = if (colors.isDark) {
        DialDarkCoreInk.copy(alpha = 0.68f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }
    val thumbOuterColor = if (heartbeatEnabled) primaryColor else trackColor.copy(alpha = 0.75f)
    val thumbInnerColor = if (heartbeatEnabled) DialEmerald else colors.card

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val mapped = mapTouchToMinutes(offset, size.width.toFloat(), size.height.toFloat())
                    if (mapped != null && mapped != latestMinutes) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestCallback(mapped)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val mapped = mapTouchToMinutes(change.position, size.width.toFloat(), size.height.toFloat())
                    if (mapped != null && mapped != latestMinutes) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestCallback(mapped)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension * 0.455f
            val innerArcRadius = size.minDimension * 0.355f

            // Soft ambient halo ring tightly framing the 112dp Hero Twin center orb
            drawCircle(
                color = orbHaloColor,
                radius = 61.dp.toPx(),
                center = center
            )

            // Slow-rotating dual-arc Emerald micro-ring orbiting 9dp outside the 112dp core orb
            if (heartbeatEnabled) {
                val orbitRadius = 56.dp.toPx() + 9.dp.toPx()
                val orbitTopLeft = Offset(center.x - orbitRadius, center.y - orbitRadius)
                val orbitSize = Size(orbitRadius * 2f, orbitRadius * 2f)
                val orbitStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = DialEmerald.copy(alpha = 0.75f),
                    startAngle = -90f + orbitAngle,
                    sweepAngle = 68f,
                    useCenter = false,
                    topLeft = orbitTopLeft,
                    size = orbitSize,
                    style = orbitStroke
                )
                drawArc(
                    color = DialEmerald.copy(alpha = 0.35f),
                    startAngle = 90f + orbitAngle,
                    sweepAngle = 68f,
                    useCenter = false,
                    topLeft = orbitTopLeft,
                    size = orbitSize,
                    style = orbitStroke
                )
            }

            // 31 precision radial tick marks sitting directly on the clean card canvas
            for (i in 0 until DIAL_TICK_COUNT) {
                val tickFraction = i.toFloat() / (DIAL_TICK_COUNT - 1).toFloat()
                val angleDeg = DIAL_START_ANGLE_DEG + tickFraction * DIAL_SWEEP_ANGLE_DEG
                val angleRad = angleDeg * PI.toFloat() / 180f
                val isMajor = i % 5 == 0
                val isActive = i <= activeTicks
                val tickLength = if (isMajor) 13.dp.toPx() else 7.5.dp.toPx()
                val startR = outerRadius - tickLength
                val endR = outerRadius

                val start = Offset(
                    x = center.x + startR * cos(angleRad),
                    y = center.y + startR * sin(angleRad)
                )
                val end = Offset(
                    x = center.x + endR * cos(angleRad),
                    y = center.y + endR * sin(angleRad)
                )
                drawLine(
                    color = if (isActive) activePrimaryColor else trackColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.6.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner track arc (5.5dp bold round stroke)
            val arcStrokeWidth = 5.5.dp.toPx()
            val arcTopLeft = Offset(center.x - innerArcRadius, center.y - innerArcRadius)
            val arcSize = Size(innerArcRadius * 2f, innerArcRadius * 2f)
            drawArc(
                color = trackColor,
                startAngle = DIAL_START_ANGLE_DEG,
                sweepAngle = DIAL_SWEEP_ANGLE_DEG,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round)
            )

            // Active progress arc
            val sweep = DIAL_SWEEP_ANGLE_DEG * fraction
            if (sweep > 0.5f) {
                drawArc(
                    color = activePrimaryColor,
                    startAngle = DIAL_START_ANGLE_DEG,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round)
                )
            }

            // Active thumb knob (8.5dp outer + 3.5dp Emerald tip dot)
            val thumbAngleRad = (DIAL_START_ANGLE_DEG + sweep) * PI.toFloat() / 180f
            val thumbCenter = Offset(
                x = center.x + innerArcRadius * cos(thumbAngleRad),
                y = center.y + innerArcRadius * sin(thumbAngleRad)
            )
            drawCircle(
                color = thumbOuterColor,
                radius = 8.5.dp.toPx(),
                center = thumbCenter
            )
            drawCircle(
                color = thumbInnerColor,
                radius = 3.5.dp.toPx(),
                center = thumbCenter
            )
        }

        // Center 112dp Hero Twin Core Orb (Obsidian in Light, Ceramic White in Dark)
        Box(
            modifier = Modifier
                .size(112.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = if (colors.isDark) Color.Black else DialLightCoreObsidian.copy(alpha = 0.28f),
                    spotColor = if (colors.isDark) Color.Black else DialLightCoreObsidian.copy(alpha = 0.34f)
                )
                .background(coreBgColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = intervalMinutes,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInVertically(animationSpec = tween(200)) { it * dir / 2 } +
                            fadeIn(animationSpec = tween(200))) togetherWith
                            (slideOutVertically(animationSpec = tween(150)) { -it * dir / 2 } +
                                fadeOut(animationSpec = tween(150)))
                    },
                    label = "heartbeat_odometer_digit"
                ) { targetMinutes ->
                    Text(
                        text = "${targetMinutes}m",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = corePrimaryTextColor
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (heartbeatEnabled) DialEmerald
                                else coreSubtextColor.copy(alpha = 0.45f)
                            )
                    )
                    Text(
                        text = when {
                            intervalMinutes <= 6 -> stringResource(R.string.heartbeat_profile_fast)
                            intervalMinutes <= 10 -> stringResource(R.string.heartbeat_profile_balanced)
                            else -> stringResource(R.string.heartbeat_profile_eco)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = coreSubtextColor,
                        maxLines = 1
                    )
                }
            }
        }

        // Bottom range markers (4m / 16m) cleanly below arc endpoints
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.64f)
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${DIAL_MIN_MINUTES}m",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = colors.mutedText
            )
            Text(
                text = "${DIAL_MAX_MINUTES}m",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = colors.mutedText
            )
        }
    }
}

private fun mapTouchToMinutes(offset: Offset, width: Float, height: Float): Int? {
    val cx = width / 2f
    val cy = height / 2f
    val dx = offset.x - cx
    val dy = offset.y - cy
    val distSq = dx * dx + dy * dy
    if (distSq < 18f * 18f) return null

    var angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
    if (angleDeg < 0f) angleDeg += 360f

    // Shift relative to start angle (135 deg)
    var relative = angleDeg - DIAL_START_ANGLE_DEG
    if (relative < 0f) relative += 360f

    val clampedSweep = if (relative > DIAL_SWEEP_ANGLE_DEG) {
        val deadGap = 360f - DIAL_SWEEP_ANGLE_DEG
        if (relative - DIAL_SWEEP_ANGLE_DEG < deadGap / 2f) DIAL_SWEEP_ANGLE_DEG else 0f
    } else {
        relative
    }

    val fraction = (clampedSweep / DIAL_SWEEP_ANGLE_DEG).coerceIn(0f, 1f)
    return (DIAL_MIN_MINUTES + fraction * (DIAL_MAX_MINUTES - DIAL_MIN_MINUTES))
        .roundToInt()
        .coerceIn(DIAL_MIN_MINUTES, DIAL_MAX_MINUTES)
}

@Composable
private fun DialStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .bouncyPillPress(interactionSource)
            .size(44.dp)
            .sculptedCard(
                cornerRadius = 999.dp,
                isDark = colors.isDark,
                style = SculptedStyle.ELEVATED_CIRCLE
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) colors.primaryText else colors.mutedText.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun formatDialHour(hour: Int): String {
    val safe = hour.coerceIn(0, 23)
    val amPm = if (safe < 12) "AM" else "PM"
    val h12 = when {
        safe == 0 -> 12
        safe > 12 -> safe - 12
        else -> safe
    }
    return "$h12:00 $amPm"
}
