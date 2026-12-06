package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
 * Pure GPU-accelerated Sculpted Depth surface modifier (ZERO `BlurMaskFilter`, ZERO square shadow clipping).
 * Light Theme (`#ECEEF3` canvas) renders a feathered 3-layer pure-vector top-left white pillow halo
 * via `drawWithCache` BEFORE native `Modifier.shadow(..., clip = false)`, filled with a 145° pillow
 * gradient (`#FFFFFF -> #F4F6FA`) and framed by a `1.5.dp` 3D bevel rim border.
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

    // Step 1: Soft, feathered top-left white outer light halo in Light mode (pure GPU vector, zero BlurMaskFilter)
    val needsLightTopLeftHalo = !isDark && style != SculptedStyle.OBSIDIAN
    val haloModifier = if (needsLightTopLeftHalo) {
        this.drawWithCache {
            val maxR = min(size.width, size.height) / 2f
            val rPx = if (isCircle) maxR else cornerRadius.toPx().coerceAtMost(maxR)
            val cr = CornerRadius(rPx, rPx)
            val o1 = 2.dp.toPx()
            val o2 = 3.5.dp.toPx()
            val o3 = 5.dp.toPx()
            val c1 = Color.White.copy(alpha = 0.45f)
            val c2 = Color.White.copy(alpha = 0.25f)
            val c3 = Color.White.copy(alpha = 0.12f)

            onDrawBehind {
                drawRoundRect(
                    color = c3,
                    topLeft = Offset(-o3, -o3),
                    size = size,
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = c2,
                    topLeft = Offset(-o2, -o2),
                    size = size,
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = c1,
                    topLeft = Offset(-o1, -o1),
                    size = size,
                    cornerRadius = cr
                )
            }
        }
    } else {
        this
    }

    return when (style) {
        SculptedStyle.OBSIDIAN -> if (isDark) {
            haloModifier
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
                        colors = listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f))
                    ),
                    shape = shape
                )
        } else {
            haloModifier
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
                        colors = listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.04f))
                    ),
                    shape = shape
                )
        }

        SculptedStyle.FLOATING_DOCK -> if (isDark) {
            haloModifier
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
                        colors = listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.03f))
                    ),
                    shape = CircleShape
                )
        } else {
            haloModifier
                .shadow(
                    elevation = resolvedElevation,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.20f),
                    spotColor = LightShadowSlate.copy(alpha = 0.28f)
                )
                .background(Color(0xF0FFFFFF), CircleShape)
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White,
                            Color.White.copy(alpha = 0.55f),
                            LightShadowSlate.copy(alpha = 0.08f)
                        )
                    ),
                    shape = CircleShape
                )
        }

        else -> if (isDark) {
            haloModifier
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
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.03f)
                        )
                    ),
                    shape = shape
                )
        } else {
            haloModifier
                .shadow(
                    elevation = resolvedElevation,
                    shape = shape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.20f),
                    spotColor = LightShadowSlate.copy(alpha = 0.28f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF4F6FA))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White,
                            Color.White.copy(alpha = 0.55f),
                            LightShadowSlate.copy(alpha = 0.08f)
                        )
                    ),
                    shape = shape
                )
        }
    }
}
