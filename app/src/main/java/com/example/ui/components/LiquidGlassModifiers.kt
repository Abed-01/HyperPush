package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HyperPushTheme
import kotlin.math.roundToInt

/**
 * Zero-bounce fluid glide spring parameters shared across sliding pill switchers.
 */
const val LIQUID_SPRING_DAMPING_RATIO = 0.82f
const val LIQUID_SPRING_STIFFNESS = 380f

enum class LiquidGlassMode {
    TRACK,
    ACTIVE_LENS,
    ORB
}

/**
 * Zero-flicker native GPU Liquid Glass orb/surface modifier (zero Skia BlurMaskFilter).
 * Uses hardware-accelerated `Modifier.shadow(..., clip = false)` + translucent glass fill +
 * crisp diagonal specular glass rim.
 */
fun Modifier.liquidGlass(
    cornerRadius: Dp,
    isDark: Boolean,
    mode: LiquidGlassMode = LiquidGlassMode.ORB,
    overDarkSurface: Boolean = false,
    drawFloatingShadow: Boolean = mode != LiquidGlassMode.ACTIVE_LENS
): Modifier {
    val shape = if (cornerRadius >= 500.dp) CircleShape else RoundedCornerShape(cornerRadius)
    val darkOptics = isDark || overDarkSurface

    val shadowMod = if (drawFloatingShadow) {
        this.shadow(
            elevation = if (mode == LiquidGlassMode.ORB) 10.dp else 12.dp,
            shape = shape,
            clip = false,
            ambientColor = if (darkOptics) Color.Black.copy(alpha = 0.48f) else Color(0xFF0F172A).copy(alpha = 0.14f),
            spotColor = if (darkOptics) Color.Black.copy(alpha = 0.62f) else Color(0xFF0F172A).copy(alpha = 0.20f)
        )
    } else {
        this
    }

    val fillBrush = when (mode) {
        LiquidGlassMode.TRACK -> if (darkOptics) {
            Brush.linearGradient(
                colors = listOf(Color(0x991C1D24), Color(0x88121318))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xD9FFFFFF), Color(0xCCF3F5FA))
            )
        }

        LiquidGlassMode.ACTIVE_LENS -> if (darkOptics) {
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.18f))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.90f), Color(0xFFF6F7FB).copy(alpha = 0.86f))
            )
        }

        LiquidGlassMode.ORB -> if (darkOptics) {
            Brush.linearGradient(
                colors = listOf(Color(0xD920212A), Color(0xCC16171E))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xEBFFFFFF), Color(0xE0F3F5FA))
            )
        }
    }

    val rimBrush = if (darkOptics) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.20f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.90f),
                Color.White.copy(alpha = 0.20f),
                Color(0xFF0F172A).copy(alpha = 0.08f)
            )
        )
    }

    return shadowMod
        .background(brush = fillBrush, shape = shape)
        .border(width = 1.dp, brush = rimBrush, shape = shape)
}

/**
 * Zero-recomposition scroll overlap tracker for the Floating Liquid Glass Dock.
 * Raw window coordinates are updated inside `onGloballyPositioned` without being read during
 * screen composition. `isOverDark` is computed strictly via `derivedStateOf` with a 24dp exit
 * hysteresis margin so the dock toggles contrast only once when dark cards enter or fully clear it.
 */
@Stable
class DockOverlapTracker(
    private val exitMarginPx: Float
) {
    private var dockTop by mutableFloatStateOf(0f)
    private var dockBottom by mutableFloatStateOf(0f)
    private var heroTop by mutableFloatStateOf(0f)
    private var heroBottom by mutableFloatStateOf(0f)
    private var heroVisible by mutableStateOf(false)
    private var consoleTop by mutableFloatStateOf(0f)
    private var consoleBottom by mutableFloatStateOf(0f)
    private var consoleVisible by mutableStateOf(false)
    private var isHomeScreenActive by mutableStateOf(true)

    private var lastOverDark = false

    val isOverDark: Boolean by derivedStateOf {
        if (!isHomeScreenActive) {
            lastOverDark = false
            return@derivedStateOf false
        }
        val dTop = dockTop
        val dBot = dockBottom
        if (dBot <= dTop) {
            lastOverDark = false
            return@derivedStateOf false
        }
        val exitPad = if (lastOverDark) exitMarginPx else 0f
        val heroHit = heroVisible &&
            heroBottom > (dTop - exitPad) &&
            heroTop < (dBot + exitPad)
        val consoleHit = consoleVisible &&
            consoleBottom > (dTop - exitPad) &&
            consoleTop < (dBot + exitPad)
        val next = heroHit || consoleHit
        lastOverDark = next
        next
    }

    fun setHomeActive(active: Boolean) {
        if (isHomeScreenActive != active) {
            isHomeScreenActive = active
            if (!active) {
                heroVisible = false
                consoleVisible = false
            }
        }
    }

    fun updateDockBounds(top: Float, bottom: Float) {
        if (dockTop != top) dockTop = top
        if (dockBottom != bottom) dockBottom = bottom
    }

    fun updateHeroBounds(top: Float, bottom: Float) {
        heroVisible = true
        if (heroTop != top) heroTop = top
        if (heroBottom != bottom) heroBottom = bottom
    }

    fun clearHero() {
        heroVisible = false
    }

    fun updateConsoleBounds(top: Float, bottom: Float) {
        consoleVisible = true
        if (consoleTop != top) consoleTop = top
        if (consoleBottom != bottom) consoleBottom = bottom
    }

    fun clearConsole() {
        consoleVisible = false
    }
}

data class SlidingPillOption(
    val label: String,
    val testTag: String
)

enum class SlidingPillStyle {
    /** Soft multi-bevel Liquid Glass track + sliding Liquid Glass lens. */
    LIQUID_GLASS,
    /** High-contrast solid sliding pill inside dark Obsidian Hero card. */
    SOLID_OBSIDIAN_HERO,
    /** High-contrast solid #0B0B0D (Light) / #FFFFFF (Dark) sliding pill inside Sculpted porcelain track. */
    SOLID_SCULPTED
}

/**
 * Fluid 400ms zero-bounce sliding segmented switcher with subtle directional scaleX stretch
 * (1f -> 1.08f -> 1f) and light haptic tick on selection change.
 */
@Composable
fun FluidSlidingPillSwitcher(
    options: List<SlidingPillOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    style: SlidingPillStyle,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    cornerRadius: Dp = 999.dp,
    innerPadding: Dp = 4.dp,
    fontSize: TextUnit = 12.5.sp,
    containerBgOverride: Color? = null
) {
    if (options.isEmpty()) return
    val colors = HyperPushTheme.colors
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)

    var previousIndex by remember { mutableIntStateOf(safeIndex) }
    var stretchOriginX by remember { mutableIntStateOf(0) } // 0 = left, 1 = right
    val stretchAnim = remember { Animatable(1f) }

    val animatedIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = LIQUID_SPRING_DAMPING_RATIO,
            stiffness = LIQUID_SPRING_STIFFNESS
        ),
        label = "fluid_pill_slide_index"
    )

    LaunchedEffect(safeIndex) {
        if (safeIndex != previousIndex) {
            stretchOriginX = if (safeIndex > previousIndex) 0 else 1
            previousIndex = safeIndex
            stretchAnim.snapTo(1f)
            stretchAnim.animateTo(
                targetValue = 1.07f,
                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
            )
            stretchAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        }
    }

    val containerShape = RoundedCornerShape(cornerRadius)
    val trackModifier = when (style) {
        SlidingPillStyle.LIQUID_GLASS -> Modifier.liquidGlass(
            cornerRadius = cornerRadius,
            isDark = colors.isDark,
            mode = LiquidGlassMode.TRACK
        )

        SlidingPillStyle.SOLID_OBSIDIAN_HERO -> Modifier
            .clip(containerShape)
            .background(containerBgOverride ?: Color(0x1FFFFFFF))

        SlidingPillStyle.SOLID_SCULPTED -> Modifier.sculptedCard(
            cornerRadius = cornerRadius,
            isDark = colors.isDark,
            style = SculptedStyle.COMPACT
        )
    }

    val innerCornerRadius = (cornerRadius - innerPadding).coerceAtLeast(12.dp)
    val innerShape = RoundedCornerShape(innerCornerRadius)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(trackModifier)
            .padding(innerPadding)
    ) {
        val density = LocalDensity.current
        val count = options.size
        val slotWidth = maxWidth / count
        val slotWidthPx = with(density) { slotWidth.toPx() }
        val indicatorOffsetPx = (animatedIndex * slotWidthPx).roundToInt()

        // Sliding active pill layer
        val activeIndicatorModifier = when (style) {
            SlidingPillStyle.LIQUID_GLASS -> Modifier.liquidGlass(
                cornerRadius = innerCornerRadius,
                isDark = colors.isDark,
                mode = LiquidGlassMode.ACTIVE_LENS,
                drawFloatingShadow = false
            )

            SlidingPillStyle.SOLID_OBSIDIAN_HERO -> Modifier
                .clip(innerShape)
                .background(Color.White)

            SlidingPillStyle.SOLID_SCULPTED -> Modifier
                .clip(innerShape)
                .background(colors.pillSelectedBg)
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffsetPx, 0) }
                .width(slotWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = stretchAnim.value
                    transformOrigin = TransformOrigin(
                        pivotFractionX = if (stretchOriginX == 0) 0f else 1f,
                        pivotFractionY = 0.5f
                    )
                }
                .then(activeIndicatorModifier)
        )

        // Foreground clickable labels
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, option ->
                val isSelected = index == safeIndex
                val targetTextColor = when (style) {
                    SlidingPillStyle.LIQUID_GLASS -> if (isSelected) {
                        if (colors.isDark) Color.White else Color(0xFF0B0B0D)
                    } else {
                        if (colors.isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF0B0B0D).copy(alpha = 0.62f)
                    }

                    SlidingPillStyle.SOLID_OBSIDIAN_HERO -> if (isSelected) {
                        Color(0xFF0B0B0D)
                    } else {
                        Color(0xFF9E9EA8)
                    }

                    SlidingPillStyle.SOLID_SCULPTED -> if (isSelected) {
                        colors.pillSelectedText
                    } else {
                        colors.mutedText
                    }
                }
                val animatedColor by animateColorAsState(
                    targetValue = targetTextColor,
                    animationSpec = tween(durationMillis = 200),
                    label = "pill_label_color_${option.testTag}"
                )

                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag(option.testTag)
                        .clip(innerShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (index != safeIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            }
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = fontSize),
                        color = animatedColor,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
