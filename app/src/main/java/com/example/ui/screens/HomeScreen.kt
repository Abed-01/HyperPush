package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PushMode
import com.example.core.RomProfile
import com.example.core.RomType
import com.example.core.ShizukuState
import com.example.core.SmartProfile
import com.example.data.InstalledAppInfo
import com.example.ui.CheckBadgeStatus
import com.example.ui.FiveLayerCheckState
import com.example.ui.HyperPushUiState
import com.example.ui.SystemDiagnosticRow
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.HyperCard
import com.example.ui.components.HyperIcons
import com.example.ui.components.LiveConsoleCard
import com.example.ui.components.MonochromePillButton
import com.example.ui.components.SculptedStyle
import com.example.ui.components.SlidingSegmentedControl
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateOf
import com.example.ui.components.bouncyPillPress
import com.example.ui.components.parallaxDeckItem
import com.example.ui.components.sculptedCard
import com.example.ui.theme.HeroPillSurface
import com.example.ui.theme.HeroTextMuted
import com.example.ui.theme.HeroTextPrimary
import com.example.ui.theme.HyperPushTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val HeroLiveDotGreen = Color(0xFF22C55E)
private val HeroOfflineAmber = Color(0xFFD97706)

@Composable
fun HomeScreen(
    uiState: HyperPushUiState,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onShizukuAction: (ShizukuState) -> Unit,
    onToggleEngineActive: () -> Unit,
    onSelectPushMode: (PushMode) -> Unit,
    onNavigateToApps: () -> Unit,
    onCheckFcmPort: () -> Unit,
    onProbeLatencyNow: () -> Unit,
    onSelectSmartProfile: (SmartProfile) -> Unit,
    onSelectCustomProfile: () -> Unit,
    onRunEngineNow: () -> Unit,
    onRunFiveLayerCheck: () -> Unit = {},
    contentPadding: PaddingValues,
    parallaxDirection: Int = 1,
    parallaxTriggerKey: Any = Unit,
    modifier: Modifier = Modifier
) {
    var showDiagnosticsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onCheckFcmPort()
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
        item(key = "home_header") {
            HomeHeader(
                romType = uiState.romType,
                romProfile = uiState.romProfile,
                shizukuState = uiState.shizukuState,
                isDarkTheme = uiState.isDarkTheme,
                onRunCheckClick = {
                    showDiagnosticsSheet = true
                    onRunFiveLayerCheck()
                },
                onToggleTheme = onToggleTheme,
                onOpenSettings = onOpenSettings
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .parallaxDeckItem(
                        index = 0,
                        direction = parallaxDirection,
                        triggerKey = parallaxTriggerKey
                    )
            ) {
                ObsidianHeroCard(
                    isEngineActive = uiState.isEngineActive,
                    pushMode = uiState.pushMode,
                    shizukuState = uiState.shizukuState,
                    heartbeatPing4m = uiState.heartbeatPing4m,
                    isSleepingNow = uiState.isSleepingNow,
                    isLowBatteryPaused = uiState.isLowBatteryPaused,
                    fcmLatencyMs = uiState.fcmLatencyMs,
                    fcmPortReachable = uiState.fcmPortReachable,
                    fcmPort = uiState.fcmPort,
                    isProbingLatency = uiState.isProbingLatency,
                    onProbeLatencyNow = onProbeLatencyNow,
                    onToggleEngineActive = onToggleEngineActive,
                    onSelectPushMode = onSelectPushMode
                )
            }
        }

        item(key = "smart_profiles_strip") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .parallaxDeckItem(
                        index = 1,
                        direction = parallaxDirection,
                        triggerKey = parallaxTriggerKey
                    )
            ) {
                SmartProfileSelectorStrip(
                    activeProfile = uiState.activeSmartProfile,
                    onSelectProfile = onSelectSmartProfile,
                    onSelectCustomProfile = onSelectCustomProfile
                )
            }
        }

        item(key = "bento_row") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .parallaxDeckItem(
                        index = 2,
                        direction = parallaxDirection,
                        triggerKey = parallaxTriggerKey
                    )
            ) {
                BentoMetricsRow(
                    fcmBars = uiState.fcmPulseBars,
                    heartbeatIntervalMinutes = uiState.heartbeatIntervalMinutes,
                    pushHealthPercent = uiState.pushHealthPercent,
                    protectedCount = uiState.activeProtectedCount,
                    isEngineActive = uiState.isEngineActive
                )
            }
        }

        item(key = "protected_apps_preview") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .parallaxDeckItem(
                        index = 3,
                        direction = parallaxDirection,
                        triggerKey = parallaxTriggerKey
                    )
            ) {
                ProtectedAppsPreviewCard(
                    previewApps = uiState.protectedPreviewApps,
                    totalProtectedCount = uiState.activeProtectedCount,
                    onManageClick = onNavigateToApps
                )
            }
        }

        item(key = "live_console") {
            LiveConsoleCard(
                lastPingTimestamp = uiState.lastPingTimestamp,
                totalPingsToday = uiState.totalPingsToday,
                dozeStatusLabel = uiState.dozeStatusLabel,
                fcmPortReachable = uiState.fcmPortReachable,
                fcmPort = uiState.fcmPort,
                fcmLatencyMs = uiState.fcmLatencyMs,
                logs = uiState.recentCommandLogs,
                isExecuting = uiState.isExecutingEngine,
                onRunNowClick = onRunEngineNow,
                modifier = Modifier.parallaxDeckItem(
                    index = 4,
                    direction = parallaxDirection,
                    triggerKey = parallaxTriggerKey
                )
            )
        }
    }

    if (showDiagnosticsSheet) {
        SystemDiagnosticsBottomSheet(
            state = uiState.fiveLayerCheck,
            onRerun = onRunFiveLayerCheck,
            onDismiss = { showDiagnosticsSheet = false }
        )
    }
}

// Clean Header: HyperPush + compact sculpted ROM badge chip on left; Run Check + Theme + Settings on right
@Composable
private fun HomeHeader(
    @Suppress("UNUSED_PARAMETER") romType: RomType,
    romProfile: RomProfile,
    shizukuState: ShizukuState,
    isDarkTheme: Boolean,
    onRunCheckClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val romChipLabel = when (romProfile) {
        RomProfile.XIAOMI_HYPEROS_CN -> "HyperOS"
        RomProfile.VIVO_ORIGINOS_CN -> "OriginOS"
        RomProfile.OPPO_COLOROS_CN -> "ColorOS"
        RomProfile.HONOR_MAGICOS_CN -> "MagicOS"
        RomProfile.GLOBAL_ANDROID -> "Global"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .testTag("home_rom_badge")
                    .sculptedCard(
                        cornerRadius = 999.dp,
                        isDark = colors.isDark,
                        style = SculptedStyle.COMPACT
                    )
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (shizukuState == ShizukuState.LINKED) HeroLiveDotGreen
                                else colors.mutedText.copy(alpha = 0.55f)
                            )
                    )
                    Text(
                        text = romChipLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = colors.primaryText,
                        maxLines = 1
                    )
                }
            }
        }

        val themeIconRotation by animateFloatAsState(
            targetValue = if (isDarkTheme) 180f else 0f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
            label = "home_theme_icon_spin"
        )
        val runCheckInteraction = remember { MutableInteractionSource() }
        val runCheckCd = stringResource(R.string.cd_run_system_check)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bouncyPillPress(runCheckInteraction)
                    .testTag("home_run_check_pill")
                    .semantics { contentDescription = runCheckCd }
                    .sculptedCard(
                        cornerRadius = 999.dp,
                        isDark = colors.isDark,
                        style = SculptedStyle.COMPACT
                    )
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = runCheckInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onRunCheckClick
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.home_run_check_pill),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp
                    ),
                    color = colors.primaryText,
                    maxLines = 1
                )
            }
            HeaderCircleIconButton(
                icon = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = stringResource(R.string.cd_toggle_theme),
                onClick = onToggleTheme,
                testTag = "theme_toggle_button",
                iconRotationDegrees = themeIconRotation
            )
            HeaderCircleIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_open_settings),
                onClick = onOpenSettings,
                testTag = "home_settings_button"
            )
        }
    }
}

@Composable
private fun ShizukuStatusBanner(
    state: ShizukuState,
    onActionClick: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val (icon, titleRes, descRes, actionRes) = when (state) {
        ShizukuState.NOT_INSTALLED -> Quad(
            Icons.Rounded.Download,
            R.string.shizuku_banner_required_title,
            R.string.shizuku_banner_required_desc,
            R.string.shizuku_banner_download
        )
        ShizukuState.STOPPED -> Quad(
            Icons.Rounded.PlayArrow,
            R.string.shizuku_banner_stopped_title,
            R.string.shizuku_banner_stopped_desc,
            R.string.shizuku_banner_open
        )
        ShizukuState.NO_PERMISSION -> Quad(
            Icons.Rounded.Key,
            R.string.shizuku_banner_permission_title,
            R.string.shizuku_banner_permission_desc,
            R.string.shizuku_banner_allow
        )
        ShizukuState.LINKED -> return
    }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shizuku_status_banner"),
        cornerRadius = 20.dp,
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

private enum class ConnectionQuality {
    SOLID,
    FLAKY,
    PAUSED
}

@Composable
private fun ObsidianHeroCard(
    isEngineActive: Boolean,
    pushMode: PushMode,
    shizukuState: ShizukuState,
    heartbeatPing4m: Boolean,
    isSleepingNow: Boolean,
    isLowBatteryPaused: Boolean,
    fcmLatencyMs: Long?,
    fcmPortReachable: Boolean?,
    fcmPort: Int = 5228,
    isProbingLatency: Boolean,
    onProbeLatencyNow: () -> Unit,
    onToggleEngineActive: () -> Unit,
    onSelectPushMode: (PushMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val animatedLatencyMs by animateIntAsState(
        targetValue = (fcmLatencyMs ?: 0L).toInt().coerceAtLeast(0),
        animationSpec = tween(durationMillis = 360),
        label = "hero_latency_counter"
    )

    val statusPillLabel = when {
        !isEngineActive -> stringResource(R.string.hero_pill_standby)
        pushMode == PushMode.SHIZUKU -> stringResource(R.string.hero_pill_shizuku)
        else -> stringResource(R.string.hero_pill_normal)
    }

    val connectionQuality = when {
        !isEngineActive ||
            (!heartbeatPing4m && pushMode != PushMode.NORMAL) ||
            isSleepingNow ||
            isLowBatteryPaused ||
            (pushMode == PushMode.SHIZUKU && shizukuState != ShizukuState.LINKED) -> ConnectionQuality.PAUSED
        fcmPortReachable == false || (fcmLatencyMs != null && fcmLatencyMs > 250L) -> ConnectionQuality.FLAKY
        else -> ConnectionQuality.SOLID
    }

    val (qualityLabel, qualityTint) = when (connectionQuality) {
        ConnectionQuality.SOLID -> stringResource(R.string.quality_solid) to Color(0xFF10B981)
        ConnectionQuality.FLAKY -> stringResource(R.string.quality_flaky) to Color(0xFFF59E0B)
        ConnectionQuality.PAUSED -> stringResource(R.string.quality_paused) to Color(0xFFEF4444)
    }

    val latencyPillText = when {
        isProbingLatency -> stringResource(R.string.hero_latency_probing)
        fcmLatencyMs != null && fcmPortReachable != false ->
            stringResource(R.string.hero_latency_ms_port_fmt, animatedLatencyMs.toLong(), fcmPort)
        fcmPortReachable == false -> stringResource(R.string.hero_latency_offline_port_fmt, fcmPort)
        else -> stringResource(R.string.hero_latency_probing)
    }

    val latencyDotColor = when {
        isProbingLatency -> HeroTextMuted
        fcmLatencyMs != null && fcmPortReachable != false -> HeroLiveDotGreen
        fcmPortReachable == false -> HeroOfflineAmber
        else -> HeroTextMuted
    }

    val dotPulseTransition = rememberInfiniteTransition(label = "hero_dot_pulse")
    val dotAlpha by dotPulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_status_dot"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_status_card")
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
                .padding(20.dp)
        ) {
            // Top Row: compact mode status pill on left; Connection Quality pill + clickable live 5228 latency pill on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(HeroPillSurface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .alpha(if (isEngineActive) dotAlpha else 0.5f)
                            .clip(CircleShape)
                            .background(if (isEngineActive) HeroLiveDotGreen else HeroTextMuted)
                    )
                    Text(
                        text = statusPillLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            letterSpacing = 0.6.sp
                        ),
                        color = HeroTextPrimary,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Compact Connection Quality Pill: Solid / Flaky / Paused
                    Row(
                        modifier = Modifier
                            .testTag("hero_connection_quality_pill")
                            .clip(CircleShape)
                            .background(qualityTint.copy(alpha = 0.16f))
                            .border(1.dp, qualityTint.copy(alpha = 0.42f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 5.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.5.dp)
                                .clip(CircleShape)
                                .background(qualityTint)
                        )
                        Text(
                            text = qualityLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.2.sp
                            ),
                            color = qualityTint,
                            maxLines = 1
                        )
                    }

                    val latencyInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .bouncyPillPress(latencyInteraction)
                            .testTag("hero_latency_pill")
                            .clip(CircleShape)
                            .background(HeroPillSurface)
                            .clickable(
                                interactionSource = latencyInteraction,
                                indication = LocalIndication.current,
                                enabled = !isProbingLatency,
                                onClick = onProbeLatencyNow
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(latencyDotColor)
                        )
                        Text(
                            text = latencyPillText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = if (fcmPortReachable == false) HeroTextMuted else HeroTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Centerpiece: Dual-Arc Telemetry Power Core
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                DualArcTelemetryPowerCore(
                    isActive = isEngineActive,
                    onClick = onToggleEngineActive
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // [DEMO 1] Bottom 2-Mode High-Contrast Solid Sliding Pill: Shizuku (Pro) | Normal
            val shizukuLabel = stringResource(R.string.hero_mode_shizuku_short)
            val normalLabel = stringResource(R.string.hero_mode_normal_short)
            val modeLabels = remember(shizukuLabel, normalLabel) {
                listOf(shizukuLabel, normalLabel)
            }
            val modeTags = remember {
                listOf("mode_segment_shizuku", "mode_segment_normal")
            }
            val selectedModeIndex = when (pushMode) {
                PushMode.SHIZUKU -> 0
                PushMode.NORMAL -> 1
            }
            SlidingSegmentedControl(
                options = modeLabels,
                selectedIndex = selectedModeIndex,
                onSelect = { idx ->
                    val chosen = if (idx == 0) PushMode.SHIZUKU else PushMode.NORMAL
                    onSelectPushMode(chosen)
                },
                isDarkTrack = true,
                optionTestTags = modeTags,
                height = 46.dp,
                cornerRadius = 999.dp,
                innerPadding = 4.dp,
                fontSize = 12.sp,
                darkTrackColor = HeroPillSurface
            )
        }
    }
}

private val LeftWingHeights = listOf(10.dp, 18.dp, 28.dp, 36.dp, 22.dp)
private val RightWingHeights = listOf(22.dp, 36.dp, 28.dp, 18.dp, 10.dp)
private val PowerCoreActiveInk = Color(0xFF09090B)

@Composable
private fun DualArcTelemetryPowerCore(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // One-shot expanding crisp white sonar ring on tap (0.85 -> 1.85 scale, 0.75 -> 0 alpha, 650ms)
    var sonarTriggerCount by remember { mutableIntStateOf(0) }
    val sonarProgress = remember { Animatable(0f) }
    LaunchedEffect(sonarTriggerCount) {
        if (sonarTriggerCount > 0) {
            sonarProgress.snapTo(0f)
            sonarProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dual_arc_press_scale"
    )

    val activeFraction by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "dual_arc_active_fraction"
    )

    val arc1Alpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.18f,
        animationSpec = tween(durationMillis = 300),
        label = "dual_arc_1_alpha"
    )
    val arc2Alpha by animateFloatAsState(
        targetValue = if (isActive) 0.55f else 0.18f,
        animationSpec = tween(durationMillis = 300),
        label = "dual_arc_2_alpha"
    )

    val outerAngle: Float
    val innerAngle: Float
    if (isActive) {
        val orbitTransition = rememberInfiniteTransition(label = "dual_arc_orbit")
        val cw by orbitTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6_500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dual_arc_cw"
        )
        val ccw by orbitTransition.animateFloat(
            initialValue = 0f,
            targetValue = -360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dual_arc_ccw"
        )
        outerAngle = cw
        innerAngle = ccw
    } else {
        outerAngle = 0f
        innerAngle = 0f
    }

    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(5f, 12f), 0f) }

    val a11yLabel = if (isActive) {
        stringResource(R.string.cd_power_orb_stop)
    } else {
        stringResource(R.string.cd_power_orb_start)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Signal Wing (staggered outward from center: index 4 nearest orb -> index 0 outermost)
        TelemetrySignalWing(
            baseHeights = LeftWingHeights,
            isActive = isActive,
            activeFraction = activeFraction,
            reverseStagger = true
        )

        // Center Dual-Arc Power Orb (114dp box)
        Box(
            modifier = Modifier
                .size(114.dp)
                .testTag("hero_power_core_orb"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)

                // Outer clockwise rotating pair (radius = 49dp, strokeWidth = 1.8dp)
                val outerRadius = 49.dp.toPx()
                val outerTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                val outerSize = Size(outerRadius * 2f, outerRadius * 2f)
                val outerStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)

                drawArc(
                    color = Color.White.copy(alpha = arc1Alpha),
                    startAngle = -90f + outerAngle,
                    sweepAngle = 65f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = outerStroke
                )
                drawArc(
                    color = Color.White.copy(alpha = arc2Alpha),
                    startAngle = 90f + outerAngle,
                    sweepAngle = 65f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = outerStroke
                )

                // Inner counter-rotating dashed orbit (radius = 43dp, strokeWidth = 1dp)
                val innerRadius = 43.dp.toPx()
                rotate(degrees = innerAngle, pivot = center) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.16f),
                        radius = innerRadius,
                        center = center,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    )
                }
                // One-shot crisp white sonar ripple expanding on tap (zero idle GPU work)
                val sp = sonarProgress.value
                if (sonarTriggerCount > 0 && sp in 0.001f..0.999f) {
                    val sonarScale = 0.85f + 1.00f * sp
                    val sonarAlpha = 0.75f * (1f - sp)
                    val sonarRadius = 37.dp.toPx() * sonarScale
                    drawCircle(
                        color = Color.White.copy(alpha = sonarAlpha),
                        radius = sonarRadius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Tactile Center Core Button (74dp, CircleShape)
            Surface(
                modifier = Modifier
                    .size(74.dp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .semantics { contentDescription = a11yLabel }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Switch,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            sonarTriggerCount += 1
                            onClick()
                        }
                    ),
                shape = CircleShape,
                color = if (isActive) Color.White else Color.White.copy(alpha = 0.06f),
                border = if (isActive) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                shadowElevation = if (isActive) 12.dp else 0.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        tint = if (isActive) PowerCoreActiveInk else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isActive) {
                            stringResource(R.string.hero_orb_live)
                        } else {
                            stringResource(R.string.hero_orb_start)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isActive) PowerCoreActiveInk else Color.White.copy(alpha = 0.82f),
                        maxLines = 1
                    )
                }
            }
        }

        // Right Signal Wing (exact mirror: index 0 nearest orb -> index 4 outermost)
        TelemetrySignalWing(
            baseHeights = RightWingHeights,
            isActive = isActive,
            activeFraction = activeFraction,
            reverseStagger = false
        )
    }
}

@Composable
private fun TelemetrySignalWing(
    baseHeights: List<Dp>,
    isActive: Boolean,
    activeFraction: Float,
    reverseStagger: Boolean
) {
    val waveTransition = rememberInfiniteTransition(label = "telemetry_wing_wave")

    val barScales = baseHeights.indices.map { index ->
        val distFromCenter = if (reverseStagger) (baseHeights.lastIndex - index) else index
        val phaseOffsetMs = distFromCenter * 185
        val animated by waveTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(
                    offsetMillis = phaseOffsetMs,
                    offsetType = StartOffsetType.FastForward
                )
            ),
            label = "wing_bar_$index"
        )
        if (isActive) animated else 0.35f
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        baseHeights.forEachIndexed { index, baseHeight ->
            val waveScale = barScales[index]
            val activeHeight = baseHeight * waveScale
            val targetHeight = 4.dp + (activeHeight - 4.dp) * activeFraction

            val normalizedWave = ((waveScale - 0.35f) / 0.65f).coerceIn(0f, 1f)
            val activeAlpha = 0.45f + 0.50f * normalizedWave
            val barAlpha = 0.20f + (activeAlpha - 0.20f) * activeFraction

            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(targetHeight.coerceAtLeast(4.dp))
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = barAlpha))
            )
        }
    }
}

@Composable
private fun SmartProfileSelectorStrip(
    activeProfile: SmartProfile?,
    onSelectProfile: (SmartProfile) -> Unit,
    onSelectCustomProfile: () -> Unit
) {
    val dailyLabel = stringResource(R.string.profile_daily)
    val ultraLabel = stringResource(R.string.profile_ultra)
    val ecoLabel = stringResource(R.string.profile_eco)
    val customLabel = stringResource(R.string.profile_custom)

    val profileLabels = remember(dailyLabel, ultraLabel, ecoLabel, customLabel) {
        listOf(dailyLabel, ultraLabel, ecoLabel, customLabel)
    }
    val profileTags = remember {
        listOf(
            "profile_pill_${SmartProfile.DAILY.id}",
            "profile_pill_${SmartProfile.ULTRA_PUSH.id}",
            "profile_pill_${SmartProfile.ECO.id}",
            "profile_pill_custom"
        )
    }

    val selectedIndex = when (activeProfile) {
        SmartProfile.DAILY -> 0
        SmartProfile.ULTRA_PUSH -> 1
        SmartProfile.ECO -> 2
        null -> 3
    }

    SlidingSegmentedControl(
        options = profileLabels,
        selectedIndex = selectedIndex,
        onSelect = { idx ->
            when (idx) {
                0 -> onSelectProfile(SmartProfile.DAILY)
                1 -> onSelectProfile(SmartProfile.ULTRA_PUSH)
                2 -> onSelectProfile(SmartProfile.ECO)
                else -> onSelectCustomProfile()
            }
        },
        isDarkTrack = false,
        modifier = Modifier.testTag("smart_profiles_card"),
        optionTestTags = profileTags,
        height = 48.dp,
        cornerRadius = 22.dp,
        innerPadding = 5.dp,
        fontSize = 12.sp
    )
}

@Composable
private fun BentoMetricsRow(
    fcmBars: List<Float>,
    heartbeatIntervalMinutes: Int,
    pushHealthPercent: Int,
    protectedCount: Int,
    isEngineActive: Boolean
) {
    val colors = HyperPushTheme.colors
    val displayBars = remember(fcmBars) {
        fcmBars.takeLast(7).ifEmpty { List(7) { 0.94f } }
    }

    // Smooth Guard circle ring sweep from 0f -> target on every Home enter
    val ringAnim = remember { Animatable(0f) }
    var ringEntered by remember { mutableStateOf(false) }
    LaunchedEffect(pushHealthPercent) {
        val target = (pushHealthPercent / 100f).coerceIn(0f, 1f)
        if (!ringEntered) {
            ringEntered = true
            ringAnim.snapTo(0f)
            ringAnim.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
            )
        } else {
            ringAnim.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
            )
        }
    }

    // Staggered upward wave for the 7 chunky FCM Pulse bars on every Home enter
    val barScaleAnims = remember(displayBars.size) {
        List(displayBars.size) { Animatable(0f) }
    }
    LaunchedEffect(displayBars.size) {
        barScaleAnims.forEach { it.snapTo(0f) }
        barScaleAnims.forEachIndexed { index, anim ->
            launch {
                delay(index * 45L)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Card: FCM Pulse (7 chunky rounded bars for last 7 cycles + current interval badge)
        HyperCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("bento_fcm_pulse_card"),
            cornerRadius = 22.dp,
            style = SculptedStyle.COMPACT,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bento_fcm_pulse),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.subtleSurface)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${heartbeatIntervalMinutes}m",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp
                        ),
                        color = colors.primaryText
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.bento_fcm_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
            Spacer(modifier = Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            ) {
                val count = displayBars.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.56f).coerceAtMost(14.dp.toPx())
                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                displayBars.forEachIndexed { index, value ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = colors.chartTrack,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius
                    )
                    if (value > 0f) {
                        val clamped = value.coerceIn(0.2f, 1f)
                        val waveScale = barScaleAnims.getOrNull(index)?.value ?: 1f
                        val barHeight = size.height * clamped * waveScale
                        if (barHeight > 0.5f) {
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
        }

        // Right Card: Guard Circular Ring
        HyperCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("bento_guard_card"),
            cornerRadius = 22.dp,
            style = SculptedStyle.COMPACT,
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
                    .height(82.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(74.dp)) {
                    val strokePx = 6.5.dp.toPx()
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
                        sweepAngle = 360f * ringAnim.value,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                val animatedHealthPercent by animateIntAsState(
                    targetValue = pushHealthPercent,
                    animationSpec = tween(durationMillis = 450),
                    label = "bento_guard_percent_counter"
                )
                Text(
                    text = "$animatedHealthPercent%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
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

            // [DEMO 6] 34dp circular sculpted ArrowRight icon button (replaces verbose "Manage" pill)
            val manageInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .bouncyPillPress(manageInteraction)
                    .size(34.dp)
                    .testTag("manage_protected_apps_button")
                    .sculptedCard(
                        cornerRadius = 999.dp,
                        isDark = colors.isDark,
                        style = SculptedStyle.ELEVATED_CIRCLE
                    )
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = manageInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onManageClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = HyperIcons.ArrowRight,
                    contentDescription = stringResource(R.string.cd_manage_protected_apps),
                    tint = colors.primaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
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
                        Box(modifier = Modifier.size(54.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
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
                            if (app.isDualApp) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(colors.pillSelectedBg)
                                        .border(1.5.dp, colors.card, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "2",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.pillSelectedText
                                    )
                                }
                            }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SystemDiagnosticsBottomSheet(
    state: FiveLayerCheckState,
    onRerun: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.primaryText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("system_diagnostics_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.diag_sheet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.diag_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }
                if (state.isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colors.primaryText
                    )
                }
            }

            if (state.rows.isEmpty() && state.isRunning) {
                HyperCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    style = SculptedStyle.COMPACT,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primaryText
                        )
                        Text(
                            text = stringResource(R.string.diag_sheet_running),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    state.rows.forEach { row ->
                        DiagnosticLayerRowCard(row = row)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonochromePillButton(
                    text = stringResource(R.string.diag_sheet_rerun),
                    onClick = onRerun,
                    enabled = !state.isRunning,
                    filled = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("diag_sheet_rerun_button")
                )
                MonochromePillButton(
                    text = stringResource(R.string.diag_sheet_close),
                    onClick = onDismiss,
                    filled = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("diag_sheet_close_button")
                )
            }
        }
    }
}

@Composable
private fun DiagnosticLayerRowCard(
    row: SystemDiagnosticRow
) {
    val colors = HyperPushTheme.colors
    val badgeTint = when (row.status) {
        CheckBadgeStatus.PASS -> Color(0xFF10B981)
        CheckBadgeStatus.WARN -> Color(0xFFF59E0B)
        CheckBadgeStatus.FAIL -> Color(0xFFEF4444)
    }

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diag_row_${row.id}"),
        cornerRadius = 18.dp,
        style = SculptedStyle.COMPACT,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = row.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeTint.copy(alpha = 0.14f))
                    .border(1.dp, badgeTint.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(badgeTint)
                )
                Text(
                    text = row.badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = badgeTint,
                    maxLines = 1
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
