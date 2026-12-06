package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EngineCommandLog
import com.example.ui.theme.HeroPillSurface
import com.example.ui.theme.HeroTextMuted
import com.example.ui.theme.HeroTextPrimary
import com.example.ui.theme.HyperPushTheme
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private val ConsoleLiveGreen = Color(0xFF22C55E)
private val ConsoleEmeraldFlash = Color(0xFF10B981)
private val ConsoleErrRed = Color(0xFFEF4444)
private val ConsoleTileBg = Color(0x14FFFFFF)
private val ConsoleDivider = Color(0x17FFFFFF)
private val ConsoleInkDark = Color(0xFF0B0B0D)

@Composable
fun LiveConsoleCard(
    lastPingTimestamp: Long,
    totalPingsToday: Int,
    dozeStatusLabel: String,
    fcmPortReachable: Boolean?,
    fcmPort: Int = 5228,
    logs: List<EngineCommandLog>,
    isExecuting: Boolean,
    onRunNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors

    val pulseTransition = rememberInfiniteTransition(label = "console_dot_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "console_live_dot"
    )

    val lastPingText = remember(lastPingTimestamp) {
        if (lastPingTimestamp <= 0L) {
            null
        } else {
            val diffSec = ((System.currentTimeMillis() - lastPingTimestamp) / 1000L).coerceAtLeast(0L)
            when {
                diffSec < 60L -> "${diffSec}s ago"
                diffSec < 3600L -> "${diffSec / 60L}m ago"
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

    val portDotColor = when (fcmPortReachable) {
        true -> ConsoleLiveGreen
        false -> ConsoleErrRed
        null -> HeroTextMuted
    }
    val portLabel = when (fcmPortReachable) {
        true -> stringResource(R.string.port_ok_fmt, fcmPort)
        false -> stringResource(R.string.port_err_fmt, fcmPort)
        null -> stringResource(R.string.port_5228_checking)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_live_console_card")
            .sculptedCard(
                cornerRadius = 30.dp,
                isDark = colors.isDark,
                style = SculptedStyle.OBSIDIAN
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .padding(18.dp)
        ) {
        // Header row: zero text truncation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(dotAlpha)
                        .clip(CircleShape)
                        .background(ConsoleLiveGreen)
                )
                Text(
                    text = stringResource(R.string.live_console_title),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = HeroTextPrimary,
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // ● 5228 OK / ERR chip
                Row(
                    modifier = Modifier
                        .testTag("live_console_port_5228")
                        .clip(CircleShape)
                        .background(HeroPillSurface)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(portDotColor)
                    )
                    Text(
                        text = portLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp
                        ),
                        color = HeroTextPrimary,
                        maxLines = 1
                    )
                }

                // Compact solid white ▶ Run pill
                Row(
                    modifier = Modifier
                        .testTag("live_console_run_button")
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(enabled = !isExecuting, onClick = onRunNowClick)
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
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ConsoleInkDark,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3-tile dark telemetry strip: LAST PING | PINGS | DOZE
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConsoleStatTile(
                label = stringResource(R.string.live_console_stat_last_ping),
                value = lastPingText ?: stringResource(R.string.monitor_stat_never),
                modifier = Modifier.weight(1f)
            )
            ConsoleStatTile(
                label = stringResource(R.string.live_console_stat_pings),
                value = totalPingsToday.toString(),
                modifier = Modifier.weight(1f)
            )
            ConsoleStatTile(
                label = stringResource(R.string.live_console_stat_doze),
                value = compactDozeLabel,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = ConsoleDivider)
        Spacer(modifier = Modifier.height(12.dp))

        // Dark monospace log feed (last 4 commands) with slide-in + 800ms emerald highlight on new OK lines
        val recentLogs = logs.take(4)
        val topEntry = recentLogs.firstOrNull()
        val topEntryKey = topEntry?.let { "${it.timestampMs}_${it.command}_${it.detail}" }

        var initializedTop by remember { mutableStateOf(false) }
        var previousTopKey by remember { mutableStateOf<String?>(null) }
        var newlyLoggedOkKey by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(topEntryKey) {
            if (!initializedTop) {
                initializedTop = true
                previousTopKey = topEntryKey
            } else if (topEntryKey != null && topEntryKey != previousTopKey) {
                previousTopKey = topEntryKey
                if (topEntry?.success == true) {
                    newlyLoggedOkKey = topEntryKey
                }
            }
        }

        if (recentLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ConsoleTileBg)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.monitor_log_empty),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFamily
                    ),
                    color = HeroTextMuted
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                recentLogs.forEachIndexed { idx, entry ->
                    val entryKey = "${entry.timestampMs}_${entry.command}_${entry.detail}"
                    key(entryKey) {
                        ConsoleLogRow(
                            entry = entry,
                            animateSlideAndFlash = idx == 0 && entryKey == newlyLoggedOkKey
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ConsoleStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ConsoleTileBg)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp
            ),
            color = HeroTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = HeroTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ConsoleLogRow(
    entry: EngineCommandLog,
    animateSlideAndFlash: Boolean
) {
    val timeText = remember(entry.timestampMs) {
        if (entry.timestampMs <= 0L) "--:--"
        else SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestampMs))
    }

    val slideProgress = remember { Animatable(if (animateSlideAndFlash) 0f else 1f) }
    val flashAlpha = remember { Animatable(if (animateSlideAndFlash) 0.18f else 0f) }
    val slideDistancePx = with(LocalDensity.current) { 14.dp.toPx() }

    LaunchedEffect(animateSlideAndFlash) {
        if (animateSlideAndFlash) {
            launch {
                slideProgress.snapTo(0f)
                slideProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                )
            }
            launch {
                flashAlpha.snapTo(0.18f)
                flashAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val badgeBg = if (entry.success) {
        ConsoleLiveGreen.copy(alpha = 0.18f)
    } else {
        ConsoleErrRed.copy(alpha = 0.20f)
    }
    val badgeColor = if (entry.success) ConsoleLiveGreen else ConsoleErrRed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = slideProgress.value
                translationY = -(1f - slideProgress.value) * slideDistancePx
            }
            .clip(RoundedCornerShape(10.dp))
            .background(ConsoleEmeraldFlash.copy(alpha = flashAlpha.value))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(badgeBg)
                .padding(horizontal = 7.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (entry.success) {
                    stringResource(R.string.badge_ok)
                } else {
                    stringResource(R.string.badge_err)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = badgeColor
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.command,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp
                ),
                color = HeroTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.detail.isNotBlank()) {
                Text(
                    text = entry.detail,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp
                    ),
                    color = HeroTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp
            ),
            color = HeroTextMuted,
            maxLines = 1
        )
    }
}
