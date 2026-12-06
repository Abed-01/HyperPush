package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class SculptedStyle {
    MAJOR,
    COMPACT,
    OBSIDIAN,
    DIAL_CORE,
    FLOATING_DOCK
}

private data class ShadowSpec(
    val dx: Dp,
    val dy: Dp,
    val blur: Dp,
    val color: Color
)

/**
 * Custom dual-layer Sculpted Depth surface modifier rendered via native BlurMaskFilter shadows
 * plus directional gradients and subtle specular edges. Apply BEFORE any inner clip/padding so
 * outer diffused shadows never clip.
 */
fun Modifier.sculptedCard(
    cornerRadius: Dp,
    isDark: Boolean,
    style: SculptedStyle = SculptedStyle.MAJOR
): Modifier = this.drawBehind {
    val maxRadius = min(size.width, size.height) / 2f
    val radiusPx = cornerRadius.toPx().coerceAtMost(maxRadius)

    val shadows: List<ShadowSpec> = when (style) {
        SculptedStyle.MAJOR -> if (isDark) {
            listOf(ShadowSpec(0.dp, 16.dp, 36.dp, Color.Black.copy(alpha = 0.62f)))
        } else {
            listOf(
                ShadowSpec(9.dp, 13.dp, 26.dp, Color(0xFF0F172A).copy(alpha = 0.08f)),
                ShadowSpec((-5).dp, (-5).dp, 16.dp, Color.White.copy(alpha = 0.95f))
            )
        }

        SculptedStyle.COMPACT -> if (isDark) {
            listOf(ShadowSpec(0.dp, 10.dp, 24.dp, Color.Black.copy(alpha = 0.52f)))
        } else {
            listOf(
                ShadowSpec(6.dp, 9.dp, 20.dp, Color(0xFF0F172A).copy(alpha = 0.068f)),
                ShadowSpec((-4).dp, (-4).dp, 12.dp, Color.White.copy(alpha = 0.92f))
            )
        }

        SculptedStyle.OBSIDIAN -> if (isDark) {
            listOf(ShadowSpec(0.dp, 20.dp, 44.dp, Color.Black.copy(alpha = 0.72f)))
        } else {
            listOf(ShadowSpec(0.dp, 18.dp, 38.dp, Color(0xFF0F172A).copy(alpha = 0.24f)))
        }

        SculptedStyle.DIAL_CORE -> if (isDark) {
            listOf(ShadowSpec(0.dp, 18.dp, 42.dp, Color.Black.copy(alpha = 0.72f)))
        } else {
            listOf(
                ShadowSpec(10.dp, 14.dp, 32.dp, Color(0xFF0F172A).copy(alpha = 0.11f)),
                ShadowSpec((-6).dp, (-6).dp, 18.dp, Color.White.copy(alpha = 0.96f))
            )
        }

        SculptedStyle.FLOATING_DOCK -> if (isDark) {
            listOf(ShadowSpec(0.dp, 18.dp, 40.dp, Color.Black.copy(alpha = 0.75f)))
        } else {
            listOf(ShadowSpec(0.dp, 16.dp, 36.dp, Color(0xFF0F172A).copy(alpha = 0.16f)))
        }
    }

    // 1. Render diffused native shadows & light top-left highlights outside the card bounds
    drawIntoCanvas { canvas ->
        val nativeCanvas = canvas.nativeCanvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (spec in shadows) {
            val blurPx = spec.blur.toPx().coerceAtLeast(1f)
            val dxPx = spec.dx.toPx()
            val dyPx = spec.dy.toPx()
            paint.color = spec.color.toArgb()
            paint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            val rect = RectF(
                dxPx,
                dyPx,
                size.width + dxPx,
                size.height + dyPx
            )
            nativeCanvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
        }
        paint.maskFilter = null
    }

    // 2. Render sculpted directional gradient fill
    val angleDeg = if (style == SculptedStyle.OBSIDIAN) 155.0 else 145.0
    val angleRad = Math.toRadians(angleDeg)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val halfDiag = kotlin.math.hypot(size.width.toDouble(), size.height.toDouble()).toFloat() / 2f
    val dirX = cos(angleRad).toFloat()
    val dirY = sin(angleRad).toFloat()
    val gradStart = Offset(cx - dirX * halfDiag, cy - dirY * halfDiag)
    val gradEnd = Offset(cx + dirX * halfDiag, cy + dirY * halfDiag)

    val fillBrush: Brush = when (style) {
        SculptedStyle.MAJOR -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF17171D), Color(0xFF101014)),
                start = gradStart,
                end = gradEnd
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F7FA)),
                start = gradStart,
                end = gradEnd
            )
        }

        SculptedStyle.COMPACT -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF18181E), Color(0xFF111116)),
                start = gradStart,
                end = gradEnd
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF5F6FA)),
                start = gradStart,
                end = gradEnd
            )
        }

        SculptedStyle.OBSIDIAN -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF1C1C23), Color(0xFF0B0B0E), Color(0xFF15151A)),
                start = gradStart,
                end = gradEnd
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF17171C), Color(0xFF070709), Color(0xFF121216)),
                start = gradStart,
                end = gradEnd
            )
        }

        SculptedStyle.DIAL_CORE -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF191920), Color(0xFF121217)),
                start = gradStart,
                end = gradEnd
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F7FA)),
                start = gradStart,
                end = gradEnd
            )
        }

        SculptedStyle.FLOATING_DOCK -> if (isDark) {
            Brush.verticalGradient(
                colors = listOf(Color(0xEB15151A), Color(0xEB15151A))
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color(0xF0FFFFFF), Color(0xF0FFFFFF))
            )
        }
    }

    val cr = CornerRadius(radiusPx, radiusPx)
    drawRoundRect(
        brush = fillBrush,
        cornerRadius = cr
    )

    // 3. Render 1dp border / top specular specular rim
    val strokePx = 1.dp.toPx()
    val halfStroke = strokePx / 2f
    val borderInsetTopLeft = Offset(halfStroke, halfStroke)
    val borderInsetSize = androidx.compose.ui.geometry.Size(
        (size.width - strokePx).coerceAtLeast(0f),
        (size.height - strokePx).coerceAtLeast(0f)
    )
    val borderCorner = CornerRadius(
        (radiusPx - halfStroke).coerceAtLeast(0f),
        (radiusPx - halfStroke).coerceAtLeast(0f)
    )

    when (style) {
        SculptedStyle.MAJOR -> if (isDark) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.075f),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        } else {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color.White.copy(alpha = 0.25f),
                        Color(0xFF0F172A).copy(alpha = 0.03f)
                    )
                ),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        }

        SculptedStyle.COMPACT -> if (isDark) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.07f),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        } else {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.94f),
                        Color.White.copy(alpha = 0.20f),
                        Color(0xFF0F172A).copy(alpha = 0.025f)
                    )
                ),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        }

        SculptedStyle.OBSIDIAN -> if (isDark) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.11f),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        } else {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.04f),
                        Color.Transparent
                    )
                ),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        }

        SculptedStyle.DIAL_CORE -> if (isDark) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        } else {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color.White.copy(alpha = 0.25f),
                        Color(0xFF0F172A).copy(alpha = 0.03f)
                    )
                ),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        }

        SculptedStyle.FLOATING_DOCK -> if (isDark) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.11f),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        } else {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color(0xFF0F172A).copy(alpha = 0.05f)
                    )
                ),
                topLeft = borderInsetTopLeft,
                size = borderInsetSize,
                cornerRadius = borderCorner,
                style = Stroke(width = strokePx)
            )
        }
    }
}
