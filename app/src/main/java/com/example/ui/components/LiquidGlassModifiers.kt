package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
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
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Silky zero-bounce Apple Liquid Glass glide curve.
 */
val LiquidGlideEasing = CubicBezierEasing(1f, 0f, 0.4f, 1f)
const val LIQUID_GLIDE_DURATION_MS = 400

enum class LiquidGlassMode {
    /** Outer capsule/switcher track (neutral 14% translucent glass + soft bevel + floating shadow). */
    TRACK,
    /** Inner active sliding glass lens (neutral 34% translucent glass + crisp inner bevel). */
    ACTIVE_LENS,
    /** Standalone floating circular orb (top header buttons, Heartbeat dial core & steppers). */
    ORB
}

/**
 * Soft multi-bevel Apple Liquid Glass modifier (NO harsh solid white border, NO 2007 glossy blob).
 * Always apply BEFORE inner clip/padding so the 4-side floating shadow extends cleanly.
 */
fun Modifier.liquidGlass(
    cornerRadius: Dp,
    isDark: Boolean,
    mode: LiquidGlassMode = LiquidGlassMode.TRACK,
    overDarkSurface: Boolean = false,
    drawFloatingShadow: Boolean = mode != LiquidGlassMode.ACTIVE_LENS
): Modifier = this.drawBehind {
    val maxRadius = min(size.width, size.height) / 2f
    val radiusPx = cornerRadius.toPx().coerceAtMost(maxRadius)
    val cr = CornerRadius(radiusPx, radiusPx)
    val darkOptics = isDark || overDarkSurface
    val reflexLight = if (darkOptics) 0.25f else 0.40f
    val reflexDark = if (darkOptics) 0.30f else 0.08f

    // 1. Clean 4-side floating shadow
    if (drawFloatingShadow) {
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                val shadowAlpha = if (darkOptics) 0.34f else 0.10f
                color = Color.Black.copy(alpha = shadowAlpha).toArgb()
                maskFilter = BlurMaskFilter(16.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
            }
            val dy = 6.dp.toPx()
            val rect = RectF(0f, dy, size.width, size.height + dy)
            canvas.nativeCanvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
            paint.maskFilter = null
        }
    }

    // 2. Neutral translucent glass fill
    val baseGlass = Color(0xFFBBBBBC)
    when (mode) {
        LiquidGlassMode.TRACK -> {
            val tintOverlay = if (darkOptics) {
                Color(0xFF14151A).copy(alpha = 0.52f)
            } else {
                Color.White.copy(alpha = 0.62f)
            }
            drawRoundRect(color = tintOverlay, cornerRadius = cr)
            drawRoundRect(
                color = baseGlass.copy(alpha = 0.14f),
                cornerRadius = cr
            )
        }

        LiquidGlassMode.ACTIVE_LENS -> {
            val liftTint = if (darkOptics) {
                Color.White.copy(alpha = 0.14f)
            } else {
                Color.White.copy(alpha = 0.56f)
            }
            drawRoundRect(color = liftTint, cornerRadius = cr)
            drawRoundRect(
                color = baseGlass.copy(alpha = 0.34f),
                cornerRadius = cr
            )
        }

        LiquidGlassMode.ORB -> {
            val orbBase = if (darkOptics) {
                Color(0xFF1A1B22).copy(alpha = 0.72f)
            } else {
                Color.White.copy(alpha = 0.76f)
            }
            drawRoundRect(color = orbBase, cornerRadius = cr)
            drawRoundRect(
                color = baseGlass.copy(alpha = if (darkOptics) 0.16f else 0.18f),
                cornerRadius = cr
            )
        }
    }

    // 3. Soft directional subsurface sheen (subtle top-left light bend, zero glossy blob)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = reflexLight * 0.42f),
                Color.Transparent,
                Color.Black.copy(alpha = reflexDark * 0.25f)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.85f, size.height)
        ),
        cornerRadius = cr
    )

    // 4. Multi-layer soft inner specular bevel (tuned to 0.40f Light / 0.25f Dark)
    val outerStrokePx = 1.dp.toPx()
    val halfOuter = outerStrokePx / 2f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = reflexLight),
                Color.White.copy(alpha = reflexLight * 0.22f),
                Color.Black.copy(alpha = reflexDark)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        ),
        topLeft = Offset(halfOuter, halfOuter),
        size = Size(
            (size.width - outerStrokePx).coerceAtLeast(0f),
            (size.height - outerStrokePx).coerceAtLeast(0f)
        ),
        cornerRadius = CornerRadius(
            (radiusPx - halfOuter).coerceAtLeast(0f),
            (radiusPx - halfOuter).coerceAtLeast(0f)
        ),
        style = Stroke(width = outerStrokePx)
    )

    // Secondary soft inner depth rim (inset 1.5dp) for genuine multi-bevel glass refraction
    val innerInset = 1.6.dp.toPx()
    if (size.width > innerInset * 4f && size.height > innerInset * 4f) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = reflexLight * 0.34f),
                    Color.Transparent,
                    Color.White.copy(alpha = reflexLight * 0.16f)
                )
            ),
            topLeft = Offset(innerInset, innerInset),
            size = Size(
                (size.width - innerInset * 2f).coerceAtLeast(0f),
                (size.height - innerInset * 2f).coerceAtLeast(0f)
            ),
            cornerRadius = CornerRadius(
                (radiusPx - innerInset).coerceAtLeast(0f),
                (radiusPx - innerInset).coerceAtLeast(0f)
            ),
            style = Stroke(width = 0.85.dp.toPx())
        )
    }
}

private const val LIQUID_CAPSULE_BEVEL_AGSL = """
    uniform shader composable;
    uniform float2 resolution;
    uniform float bevelPx;
    uniform float reflexStrength;

    half4 main(float2 fragCoord) {
        float2 size = max(resolution, float2(1.0, 1.0));
        float2 halfSize = size * 0.5;
        float radius = min(halfSize.x, halfSize.y);
        float2 p = fragCoord - halfSize;
        float2 q = abs(p) - (halfSize - float2(radius));
        float sdf = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;

        // Edge band inside the capsule (0 at center, 1 at rim within bevelPx)
        float distFromEdge = max(-sdf, 0.0);
        float edgeMask = 1.0 - smoothstep(0.0, max(bevelPx, 1.0), distFromEdge);

        // Subtle curved refraction only on outer 12dp rim; neutral 1:1 center
        float2 dir = normalize(p + float2(0.0001, 0.0001));
        float2 sampleCoord = clamp(fragCoord - dir * (edgeMask * edgeMask * 2.2), float2(0.0), size);
        half4 base = composable.eval(sampleCoord);

        // Gentle specular rim lift (top-left bright, bottom-right recessed)
        float lightAngle = clamp((-p.y / max(halfSize.y, 1.0)) * 0.65 + (-p.x / max(halfSize.x, 1.0)) * 0.35, -1.0, 1.0);
        float rimGlow = edgeMask * edgeMask * (0.5 + 0.5 * lightAngle) * reflexStrength * 0.16;
        return half4(clamp(base.rgb + half3(rimGlow), half3(0.0), half3(1.0)), base.a);
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildCapsuleBevelRenderEffect(
    widthPx: Float,
    heightPx: Float,
    bevelPx: Float,
    reflexStrength: Float
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    if (widthPx <= 1f || heightPx <= 1f) return null
    val shader = RuntimeShader(LIQUID_CAPSULE_BEVEL_AGSL).apply {
        setFloatUniform("resolution", widthPx, heightPx)
        setFloatUniform("bevelPx", bevelPx)
        setFloatUniform("reflexStrength", reflexStrength)
    }
    AndroidRenderEffect
        .createRuntimeShaderEffect(shader, "composable")
        .asComposeRenderEffect()
}.getOrNull()

/**
 * Applies a lightweight GPU AGSL capsule-bevel refraction RenderEffect on Android 13+ (API 33+)
 * for the Floating Dock glass backdrop, falling back cleanly on older APIs.
 */
fun Modifier.liquidCapsuleRefractionBackdrop(
    isDark: Boolean,
    overDarkSurface: Boolean = false
): Modifier = composed {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }
    val density = LocalDensity.current
    val bevelPx = remember(density) { with(density) { 12.dp.toPx() } }
    val reflexStrength = if (isDark || overDarkSurface) 0.25f else 0.40f
    this.graphicsLayer {
        renderEffect = buildCapsuleBevelRenderEffect(
            widthPx = size.width,
            heightPx = size.height,
            bevelPx = bevelPx,
            reflexStrength = reflexStrength
        )
    }
}

/**
 * Staggered entrance cascade for top-level cards on tab/screen switch.
 * 12dp upward glide + fade over 300ms with 35ms stagger per index (zero idle work after settling).
 */
@Composable
fun StaggeredCascadeItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val slideOffsetPx = with(LocalDensity.current) { 12.dp.toPx() }

    LaunchedEffect(Unit) {
        val staggerMs = (index.coerceIn(0, 7) * 35L)
        if (staggerMs > 0L) delay(staggerMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            val v = progress.value
            alpha = v
            translationY = (1f - v) * slideOffsetPx
        }
    ) {
        content()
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
    /** High-contrast solid sliding pill inside Light porcelain / Dark sculpted card. */
    SOLID_SCULPTED
}

/**
 * Fluid 400ms zero-bounce sliding segmented switcher with directional scaleX stretch (1f -> 1.10f -> 1f)
 * and subtle haptic tick on selection change.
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
        animationSpec = tween(
            durationMillis = LIQUID_GLIDE_DURATION_MS,
            easing = LiquidGlideEasing
        ),
        label = "fluid_pill_slide_index"
    )

    LaunchedEffect(safeIndex) {
        if (safeIndex != previousIndex) {
            stretchOriginX = if (safeIndex > previousIndex) 0 else 1
            previousIndex = safeIndex
            stretchAnim.snapTo(1f)
            stretchAnim.animateTo(
                targetValue = 1.10f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
            stretchAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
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
                    animationSpec = tween(durationMillis = 220),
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
