package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

enum class SculptedStyle {
    MAJOR,
    COMPACT,
    OBSIDIAN,
    DIAL_CORE,
    FLOATING_DOCK,
    ELEVATED_CIRCLE
}

private val LightShadowSlate = Color(0xFF0F172A)

/**
 * True Demo Sculpted Depth surface modifier.
 *
 * - Light Theme sculpted cards (`MAJOR`, `COMPACT`, `DIAL_CORE`, `ELEVATED_CIRCLE`):
 *   Caches two `android.graphics.Paint` objects with `BlurMaskFilter` ONCE per size change inside
 *   `Modifier.drawWithCache` (zero per-frame allocations at 120fps) without chaining `.shadow(...)`
 *   over the top-left highlight:
 *     1. Top-left pure white pillow glow (`White @ 96%`, `14.dp` blur, offset `-5.dp, -5.dp`)
 *     2. Bottom-right soft slate shadow (`#0F172A @ 13%` or `15%` for `DIAL_CORE`, `22.dp` blur, offset `8.dp, 11.dp`)
 *   Followed by a 145° pillow fill gradient (`#FFFFFF -> #F5F7FB`) and a crisp `1.dp` top-left rim.
 *
 * - `OBSIDIAN`, `FLOATING_DOCK`, and Dark Theme cards use native `Modifier.shadow(...)` + dark
 *   obsidian gradient + `1.dp` `White @ 10%` rim.
 */
fun Modifier.sculptedCard(
    cornerRadius: Dp,
    isDark: Boolean,
    style: SculptedStyle = SculptedStyle.MAJOR,
    elevation: Dp? = null
): Modifier {
    val isCircle = style == SculptedStyle.DIAL_CORE ||
        style == SculptedStyle.ELEVATED_CIRCLE ||
        style == SculptedStyle.FLOATING_DOCK
    val shape: Shape = if (isCircle) CircleShape else RoundedCornerShape(cornerRadius)

    val resolvedElevation: Dp = elevation ?: when (style) {
        SculptedStyle.MAJOR -> 18.dp
        SculptedStyle.COMPACT -> 12.dp
        SculptedStyle.OBSIDIAN -> 20.dp
        SculptedStyle.DIAL_CORE -> 16.dp
        SculptedStyle.FLOATING_DOCK -> 16.dp
        SculptedStyle.ELEVATED_CIRCLE -> 10.dp
    }

    val useLightPillowSculpt = !isDark &&
        style != SculptedStyle.OBSIDIAN &&
        style != SculptedStyle.FLOATING_DOCK

    if (useLightPillowSculpt) {
        val bottomShadowAlpha = if (style == SculptedStyle.DIAL_CORE) 0.12f else 0.10f
        return this.drawWithCache {
            val w = size.width
            val h = size.height
            val maxR = min(w, h) / 2f
            val rPx = if (isCircle) maxR else cornerRadius.toPx().coerceAtMost(maxR)
            val cr = CornerRadius(rPx, rPx)

            val tlOffsetX = -4.dp.toPx()
            val tlOffsetY = -4.dp.toPx()
            val brOffsetX = if (style == SculptedStyle.COMPACT || style == SculptedStyle.ELEVATED_CIRCLE) {
                4.dp.toPx()
            } else {
                6.dp.toPx()
            }
            val brOffsetY = if (style == SculptedStyle.COMPACT || style == SculptedStyle.ELEVATED_CIRCLE) {
                6.dp.toPx()
            } else {
                8.dp.toPx()
            }

            val lightBlurPx = 8.dp.toPx().coerceAtLeast(1f)
            val darkBlurPx = when (style) {
                SculptedStyle.COMPACT, SculptedStyle.ELEVATED_CIRCLE -> 9.dp.toPx()
                SculptedStyle.DIAL_CORE -> 12.dp.toPx()
                else -> 11.dp.toPx()
            }.coerceAtLeast(1f)

            // Cached ONCE per size change — never allocated inside onDrawBehind
            val topLeftGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.White.copy(alpha = 0.92f).toArgb()
                maskFilter = BlurMaskFilter(lightBlurPx, BlurMaskFilter.Blur.NORMAL)
            }
            val bottomRightShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LightShadowSlate.copy(alpha = bottomShadowAlpha).toArgb()
                maskFilter = BlurMaskFilter(darkBlurPx, BlurMaskFilter.Blur.NORMAL)
            }

            // 145° pillow fill gradient (#FFFFFF -> #F5F7FB)
            val fillBrush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF5F7FB)),
                start = Offset(0f, 0f),
                end = Offset(w * 0.70f, h)
            )

            // Crisp top-left pure white rim; DIAL_CORE uses a borderless 360° pure 1.5dp white rim
            val isDialCore = style == SculptedStyle.DIAL_CORE
            val rimStrokePx = if (isDialCore) 1.5.dp.toPx() else 1.dp.toPx()
            val halfRim = rimStrokePx / 2f
            val rimBrush = if (isDialCore) {
                Brush.linearGradient(
                    colors = listOf(Color.White, Color.White),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White,
                        LightShadowSlate.copy(alpha = 0.05f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            }
            val rimStroke = Stroke(width = rimStrokePx)
            val rimTopLeft = Offset(halfRim, halfRim)
            val rimSize = Size(
                (w - rimStrokePx).coerceAtLeast(0f),
                (h - rimStrokePx).coerceAtLeast(0f)
            )
            val rimCr = CornerRadius(
                (rPx - halfRim).coerceAtLeast(0f),
                (rPx - halfRim).coerceAtLeast(0f)
            )

            onDrawBehind {
                if (w <= 0f || h <= 0f) return@onDrawBehind

                val nativeCanvas = drawContext.canvas.nativeCanvas
                // 1. Bottom-right soft slate shadow
                nativeCanvas.drawRoundRect(
                    brOffsetX,
                    brOffsetY,
                    w + brOffsetX,
                    h + brOffsetY,
                    rPx,
                    rPx,
                    bottomRightShadowPaint
                )
                // 2. Top-left pure white pillow glow
                nativeCanvas.drawRoundRect(
                    tlOffsetX,
                    tlOffsetY,
                    w + tlOffsetX,
                    h + tlOffsetY,
                    rPx,
                    rPx,
                    topLeftGlowPaint
                )
                // 3. 145° pillow gradient surface fill
                drawRoundRect(
                    brush = fillBrush,
                    cornerRadius = cr
                )
                // 4. Crisp 1.dp top-left pure white rim
                drawRoundRect(
                    brush = rimBrush,
                    topLeft = rimTopLeft,
                    size = rimSize,
                    cornerRadius = rimCr,
                    style = rimStroke
                )
            }
        }
    }

    return when (style) {
        SculptedStyle.OBSIDIAN -> if (isDark) {
            this
                .shadow(
                    elevation = resolvedElevation,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF1C1C23), Color(0xFF0B0B0E), Color(0xFF15151A))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))
                    ),
                    shape = shape
                )
        } else {
            this
                .shadow(
                    elevation = resolvedElevation,
                    shape = shape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.30f),
                    spotColor = LightShadowSlate.copy(alpha = 0.38f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF17171C), Color(0xFF070709), Color(0xFF121216))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))
                    ),
                    shape = shape
                )
        }

        SculptedStyle.FLOATING_DOCK -> if (isDark) {
            this
                .shadow(
                    elevation = resolvedElevation,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .background(Color(0xEB15151A), CircleShape)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f))
                    ),
                    shape = CircleShape
                )
        } else {
            this
                .shadow(
                    elevation = resolvedElevation,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.20f),
                    spotColor = LightShadowSlate.copy(alpha = 0.28f)
                )
                .background(Color(0xF0FFFFFF), CircleShape)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White,
                            LightShadowSlate.copy(alpha = 0.05f)
                        )
                    ),
                    shape = CircleShape
                )
        }

        else -> {
            // Dark Theme cards: native shadow + dark obsidian gradient + crisp subtle rim
            val darkRimAlpha = if (style == SculptedStyle.DIAL_CORE) 0.12f else 0.10f
            this
                .shadow(
                    elevation = resolvedElevation,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF18181F), Color(0xFF101015))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = darkRimAlpha),
                    shape = shape
                )
        }
    }
}

private val ParallaxDeckEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * 0ms-Delay True Parallax Deck transition modifier using pure translationX with clip = false
 * and zero alpha animation so sculpted BlurMaskFilter shadows stay 100% intact with zero
 * square clipping at 120fps.
 */
fun Modifier.parallaxDeckItem(
    index: Int,
    direction: Int = 1,
    triggerKey: Any = Unit
): Modifier = composed {
    val clampedIndex = index.coerceIn(0, 6)
    val startOffsetDp = (22f + clampedIndex * 16f) * if (direction >= 0) 1f else -1f
    val offsetDp = remember(triggerKey) { Animatable(startOffsetDp) }
    LaunchedEffect(triggerKey) {
        offsetDp.snapTo(startOffsetDp)
        offsetDp.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = 260,
                delayMillis = 0,
                easing = ParallaxDeckEasing
            )
        )
    }
    this.graphicsLayer {
        translationX = offsetDp.value.dp.toPx()
        clip = false
    }
}

/**
 * Light tactile bouncy press spring (1f -> 0.94f -> 1f) bound to a shared MutableInteractionSource.
 */
fun Modifier.bouncyPillPress(interactionSource: MutableInteractionSource): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = 420f
        ),
        label = "bouncy_pill_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Standalone bouncy press spring (1f -> 0.94f -> 1f) for pills without an external interactionSource.
 */
fun Modifier.bouncyPillPress(): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = 420f
        ),
        label = "bouncy_pill_press_standalone"
    )
    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}
