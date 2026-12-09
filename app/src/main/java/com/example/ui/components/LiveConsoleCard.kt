package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EngineCommandLog
import com.example.ui.theme.HyperPushTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val PitchOledBlack = Color(0xFF05070B)
private val ConsoleEmerald = Color(0xFF10B981)
private val ConsoleErrRed = Color(0xFFEF4444)
private val ConsoleHudFill = Color(0x08FFFFFF)       // White @ 3%
private val ConsoleHudBorder = Color(0x17FFFFFF)     // White @ 9%
private val ConsoleHudDivider = Color(0x14FFFFFF)    // White @ 8%
private val ConsoleCardBorder = Color(0x1FFFFFFF)    // White @ 12%
private val ConsoleTextPrimary = Color(0xFFFFFFFF)
private val ConsoleTextSecondary = Color(0xFF9A9CA8)
private val ConsoleTextMuted = Color(0xFF6B6E7D)
private val ConsoleOlderDot = Color(0xFF4B4E5C)
private val ConsoleInkDark = Color(0xFF0B0B0D)
private val LightShadowSlate = Color(0xFF0F172A)

private enum class ConsoleLogFilter {
    ALL,
    HEALS,
    ERRORS
}

@Composable
fun LiveConsoleCard(
    lastPingTimestamp: Long,
    totalPingsToday: Int,
    dozeStatusLabel: String,
    fcmPortReachable: Boolean?,
    fcmPort: Int = 5228,
    fcmLatencyMs: Long? = null,
    logs: List<EngineCommandLog>,
    isExecuting: Boolean,
    onRunNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val cardShape = RoundedCornerShape(30.dp)

    val pulseTransition = rememberInfiniteTransition(label = "console_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "console_live_dot"
    )
    val ecgPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "console_ecg_trace_phase"
    )

    var cursorVisible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(550L)
            cursorVisible = !cursorVisible
        }
    }

    val lastPingShort = remember(lastPingTimestamp) {
        if (lastPingTimestamp <= 0L) {
            "--"
        } else {
            val diffSec = ((System.currentTimeMillis() - lastPingTimestamp) / 1000L).coerceAtLeast(0L)
            when {
                diffSec < 60L -> "${diffSec}s"
                diffSec < 3600L -> "${diffSec / 60L}m"
                else -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastPingTimestamp))
            }
        }
    }

    val compactDozeLabel = remember(dozeStatusLabel) {
        when (dozeStatusLabel.uppercase(Locale.US)) {
            "DEEP OFF", "DISABLED" -> "DEEP OFF"
            "ALL OFF" -> "ALL OFF"
            "ON", "ENABLED" -> "ON"
            else -> "UNK"
        }
    }
    val isDozeProtected = compactDozeLabel == "DEEP OFF" || compactDozeLabel == "ALL OFF"

    val socketValueText = when {
        fcmPortReachable == false -> "OFF"
        fcmLatencyMs != null && fcmLatencyMs > 0L -> "${fcmLatencyMs}ms"
        fcmPortReachable == true -> "OK"
        else -> "--ms"
    }
    val signalBarsActive = when {
        fcmPortReachable == false -> 0
        fcmLatencyMs == null -> if (fcmPortReachable == true) 3 else 0
        fcmLatencyMs < 80L -> 4
        fcmLatencyMs < 160L -> 3
        fcmLatencyMs < 300L -> 2
        else -> 1
    }

    val context = LocalContext.current
    val runInteraction = remember { MutableInteractionSource() }
    var selectedFilter by remember { mutableStateOf(ConsoleLogFilter.ALL) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var copyFeedbackVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(copyFeedbackVersion) {
        if (copyFeedbackVersion > 0) {
            copiedFeedback = true
            delay(1_500L)
            copiedFeedback = false
        }
    }

    val filteredLogs = remember(logs, selectedFilter) {
        when (selectedFilter) {
            ConsoleLogFilter.ALL -> logs
            ConsoleLogFilter.HEALS -> logs.filter { entry ->
                val haystack = "${entry.command} ${entry.detail}".lowercase(Locale.US)
                haystack.contains("heal") ||
                    haystack.contains("re-apply") ||
                    haystack.contains("reapply") ||
                    haystack.contains("resume") ||
                    haystack.contains("whitelist") ||
                    haystack.contains("exempt") ||
                    haystack.contains("lock")
            }
            ConsoleLogFilter.ERRORS -> logs.filter { entry ->
                val haystack = "${entry.command} ${entry.detail}".lowercase(Locale.US)
                !entry.success ||
                    haystack.contains("fail") ||
                    haystack.contains("error") ||
                    haystack.contains("timeout") ||
                    haystack.contains("kill") ||
                    haystack.contains("dropped") ||
                    haystack.contains("unreachable") ||
                    haystack.contains("offline")
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_live_console_card")
            .shadow(
                elevation = if (colors.isDark) 20.dp else 18.dp,
                shape = cardShape,
                clip = false,
                ambientColor = if (colors.isDark) Color.Black else LightShadowSlate.copy(alpha = 0.28f),
                spotColor = if (colors.isDark) Color.Black else LightShadowSlate.copy(alpha = 0.36f)
            )
            .clip(cardShape)
            .background(PitchOledBlack, cardShape)
            .drawBehind {
                // Subtle top-center radial white sheen (White @ 5% -> Transparent, ZERO dot matrix)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.width * 0.68f
                    )
                )
            }
            .border(1.dp, ConsoleCardBorder, cardShape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header Row: Pulsing emerald dot + LIVE CONSOLE on left; All / Heals / Errors / Copy pills on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(ConsoleEmerald)
                    )
                    Text(
                        text = stringResource(R.string.live_console_title),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ConsoleTextPrimary,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ConsoleHeaderPill(
                        label = stringResource(R.string.console_filter_all),
                        selected = selectedFilter == ConsoleLogFilter.ALL,
                        testTag = "console_filter_all",
                        onClick = { selectedFilter = ConsoleLogFilter.ALL }
                    )
                    ConsoleHeaderPill(
                        label = stringResource(R.string.console_filter_heals),
                        selected = selectedFilter == ConsoleLogFilter.HEALS,
                        testTag = "console_filter_heals",
                        onClick = { selectedFilter = ConsoleLogFilter.HEALS }
                    )
                    ConsoleHeaderPill(
                        label = stringResource(R.string.console_filter_errors),
                        selected = selectedFilter == ConsoleLogFilter.ERRORS,
                        testTag = "console_filter_errors",
                        onClick = { selectedFilter = ConsoleLogFilter.ERRORS }
                    )
                    ConsoleHeaderPill(
                        label = if (copiedFeedback) {
                            stringResource(R.string.console_copied)
                        } else {
                            stringResource(R.string.console_copy)
                        },
                        selected = copiedFeedback,
                        accentTint = if (copiedFeedback) ConsoleEmerald else null,
                        testTag = "console_copy_button",
                        onClick = {
                            val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                            val clipboardText = if (filteredLogs.isEmpty()) {
                                "mtalk4.google.com:$fcmPort · no matching logs"
                            } else {
                                filteredLogs.joinToString(separator = "\n") { entry ->
                                    val ts = if (entry.timestampMs > 0L) {
                                        timeFmt.format(Date(entry.timestampMs))
                                    } else {
                                        "--:--:--"
                                    }
                                    val detailSuffix = if (entry.detail.isNotBlank()) " — ${entry.detail}" else ""
                                    "[$ts] ${entry.command}$detailSuffix"
                                }
                            }
                            runCatching {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("HyperPush Logs", clipboardText))
                            }
                            copyFeedbackVersion += 1
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Split-Hairline HUD Strip: single 16dp container with 1dp vertical hairlines
            val hudShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(hudShape)
                    .background(ConsoleHudFill, hudShape)
                    .border(1.dp, ConsoleHudBorder, hudShape),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column 1: SOCKET + 4-bar emerald signal bars
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("live_console_port_5228")
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "SOCKET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.1.sp
                        ),
                        color = ConsoleTextMuted,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = socketValueText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (fcmPortReachable == false) ConsoleErrRed else ConsoleTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        SignalStrengthBars(activeBars = signalBarsActive)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .width(1.dp)
                        .background(ConsoleHudDivider)
                )

                // Column 2: PINGS -> "${pingCount} · ${lastPingAgo}"
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PINGS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.1.sp
                        ),
                        color = ConsoleTextMuted,
                        maxLines = 1
                    )
                    Text(
                        text = "$totalPingsToday · $lastPingShort",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ConsoleTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .width(1.dp)
                        .background(ConsoleHudDivider)
                )

                // Column 3: DOZE -> emerald when DEEP OFF / ALL OFF
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "DOZE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.1.sp
                        ),
                        color = ConsoleTextMuted,
                        maxLines = 1
                    )
                    Text(
                        text = compactDozeLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isDozeProtected) ConsoleEmerald else ConsoleTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Glowing Node Timeline Stream (last 4 filtered commands)
            val recentLogs = filteredLogs.take(4)
            val topEntry = recentLogs.firstOrNull()
            val topEntryKey = topEntry?.let { "${it.timestampMs}_${it.command}_${it.detail}" }

            var initializedTop by remember { mutableStateOf(false) }
            var previousTopKey by remember { mutableStateOf<String?>(null) }
            var newlyLoggedTopKey by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(topEntryKey) {
                if (!initializedTop) {
                    initializedTop = true
                    previousTopKey = topEntryKey
                } else if (topEntryKey != null && topEntryKey != previousTopKey) {
                    previousTopKey = topEntryKey
                    newlyLoggedTopKey = topEntryKey
                }
            }

            if (recentLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ConsoleHudFill)
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = if (selectedFilter == ConsoleLogFilter.ALL) {
                            stringResource(R.string.monitor_log_empty)
                        } else {
                            stringResource(R.string.console_filter_empty)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp
                        ),
                        color = ConsoleTextMuted
                    )
                }
            } else {
                val railBrush = remember {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x9910B981),
                            Color.White.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            // Vertical hairline rail passing cleanly through timeline node dot centers (7.dp from left)
                            val railX = 7.dp.toPx()
                            val startY = 10.dp.toPx()
                            val endY = size.height
                            if (endY > startY) {
                                drawLine(
                                    brush = railBrush,
                                    start = Offset(railX, startY),
                                    end = Offset(railX, endY),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentLogs.forEachIndexed { idx, entry ->
                            val entryKey = "${entry.timestampMs}_${entry.command}_${entry.detail}"
                            key(entryKey) {
                                TimelineLogRow(
                                    entry = entry,
                                    isNewest = idx == 0,
                                    animateSlideAndFlash = idx == 0 && entryKey == newlyLoggedTopKey
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom live prompt line + blinking emerald cursor on left; Mini ECG + bouncy ▶ Run pill on right
            val statusWord = if (fcmPortReachable == false) "offline" else "live"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (fcmPortReachable == false) ConsoleErrRed else ConsoleEmerald
                    )
                    Text(
                        text = "mtalk4.google.com:$fcmPort $statusWord",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.8.sp,
                            letterSpacing = 0.3.sp
                        ),
                        color = ConsoleTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(11.dp)
                            .alpha(if (cursorVisible) 1f else 0f)
                            .background(
                                color = if (fcmPortReachable == false) ConsoleErrRed else ConsoleEmerald,
                                shape = RoundedCornerShape(1.5.dp)
                            )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniEcgOscilloscope(
                        phase = ecgPhase,
                        active = fcmPortReachable != false,
                        modifier = Modifier.size(width = 36.dp, height = 14.dp)
                    )

                    Row(
                        modifier = Modifier
                            .testTag("live_console_run_button")
                            .bouncyPillPress(runInteraction)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(
                                enabled = !isExecuting,
                                interactionSource = runInteraction,
                                indication = null,
                                onClick = onRunNowClick
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isExecuting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(11.dp),
                                strokeWidth = 1.6.dp,
                                color = ConsoleInkDark
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = ConsoleInkDark,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.live_console_run),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = ConsoleInkDark,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleHeaderPill(
    label: String,
    selected: Boolean,
    testTag: String,
    accentTint: Color? = null,
    onClick: () -> Unit
) {
    val bgColor = when {
        accentTint != null -> accentTint.copy(alpha = 0.22f)
        selected -> Color.White.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.05f)
    }
    val borderColor = when {
        accentTint != null -> accentTint.copy(alpha = 0.55f)
        selected -> Color.White.copy(alpha = 0.34f)
        else -> Color.White.copy(alpha = 0.11f)
    }
    val textColor = when {
        accentTint != null -> accentTint
        selected -> ConsoleTextPrimary
        else -> ConsoleTextSecondary
    }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .testTag(testTag)
            .bouncyPillPress(interaction)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 7.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.8.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                letterSpacing = 0.1.sp
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniEcgOscilloscope(
    phase: Float,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val traceColor = if (active) ConsoleEmerald else ConsoleErrRed
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h * 0.56f
        val strokePx = 1.5.dp.toPx()

        // Smooth scrolling ECG waveform sampling P-QRS-T heartbeat spike across 46dp x 14dp
        val samples = 44
        val path = Path()
        for (i in 0..samples) {
            val xNorm = i.toFloat() / samples.toFloat()
            // Shift waveform smoothly left-to-right via phase
            val wavePos = ((xNorm - phase) % 1f + 1f) % 1f
            val yOffset = ecgWaveformOffset(wavePos) * (h * 0.46f)
            val x = xNorm * w
            val y = (midY - yOffset).coerceIn(strokePx, h - strokePx)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    traceColor.copy(alpha = 0.20f),
                    traceColor.copy(alpha = 0.85f),
                    traceColor
                )
            ),
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

private fun ecgWaveformOffset(t: Float): Float {
    return when {
        t in 0.14f..0.22f -> {
            // Soft P wave
            val u = (t - 0.14f) / 0.08f
            kotlin.math.sin(u * Math.PI).toFloat() * 0.22f
        }
        t in 0.28f..0.32f -> {
            // Sharp Q dip
            val u = (t - 0.28f) / 0.04f
            -kotlin.math.sin(u * Math.PI).toFloat() * 0.30f
        }
        t in 0.32f..0.38f -> {
            // Tall R spike
            val u = (t - 0.32f) / 0.06f
            kotlin.math.sin(u * Math.PI).toFloat() * 1.0f
        }
        t in 0.38f..0.43f -> {
            // Deep S dip
            val u = (t - 0.38f) / 0.05f
            -kotlin.math.sin(u * Math.PI).toFloat() * 0.42f
        }
        t in 0.50f..0.62f -> {
            // Rounded T recovery wave
            val u = (t - 0.50f) / 0.12f
            kotlin.math.sin(u * Math.PI).toFloat() * 0.32f
        }
        else -> 0f
    }
}

@Composable
private fun SignalStrengthBars(activeBars: Int) {
    val heights = remember { listOf(4.dp, 6.dp, 8.dp, 10.dp) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(1.8.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.padding(bottom = 2.dp)
    ) {
        heights.forEachIndexed { index, barHeight ->
            val filled = index < activeBars
            Box(
                modifier = Modifier
                    .width(2.2.dp)
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(
                        if (filled) ConsoleEmerald else Color.White.copy(alpha = 0.14f)
                    )
            )
        }
    }
}

@Composable
private fun TimelineLogRow(
    entry: EngineCommandLog,
    isNewest: Boolean,
    animateSlideAndFlash: Boolean
) {
    val timeText = remember(entry.timestampMs) {
        if (entry.timestampMs <= 0L) "--:--"
        else SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestampMs))
    }

    val slideProgress = remember { Animatable(if (animateSlideAndFlash) 0f else 1f) }
    val flashAlpha = remember { Animatable(if (animateSlideAndFlash) 0.18f else 0f) }
    val slideDistancePx = with(LocalDensity.current) { 12.dp.toPx() }

    LaunchedEffect(animateSlideAndFlash) {
        if (animateSlideAndFlash) {
            launch {
                slideProgress.snapTo(0f)
                slideProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
            }
            launch {
                flashAlpha.snapTo(0.18f)
                flashAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val nodeColor = when {
        !entry.success -> ConsoleErrRed
        isNewest -> ConsoleEmerald
        else -> ConsoleOlderDot
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = slideProgress.value
                translationY = -(1f - slideProgress.value) * slideDistancePx
            }
            .clip(RoundedCornerShape(10.dp))
            .background(ConsoleEmerald.copy(alpha = flashAlpha.value))
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Timeline Node Dot centered at 7.dp from left
        Box(
            modifier = Modifier.size(14.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isNewest) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(nodeColor.copy(alpha = 0.24f))
                )
            }
            Box(
                modifier = Modifier
                    .size(if (isNewest) 8.dp else 5.5.dp)
                    .clip(CircleShape)
                    .background(nodeColor)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.command,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (isNewest) 11.sp else 10.5.sp,
                    fontWeight = if (isNewest) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isNewest) ConsoleTextPrimary else ConsoleTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isNewest && entry.detail.isNotBlank()) {
                Text(
                    text = entry.detail,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp
                    ),
                    color = ConsoleTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = timeText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp
            ),
            color = ConsoleTextMuted,
            maxLines = 1
        )
    }
}
