package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
 * 100% native GPU-accelerated Sculpted Depth surface modifier using Compose's hardware
 * `Modifier.shadow(..., clip = false)` + directional gradients + crisp 1dp specular borders.
 * Zero per-frame Skia `BlurMaskFilter` allocations, zero square hardware-layer shadow clipping,
 * rock-solid 120fps scrolling.
 */
fun Modifier.sculptedCard(
    cornerRadius: Dp,
    isDark: Boolean,
    style: SculptedStyle = SculptedStyle.MAJOR
): Modifier {
    val shape: Shape = when (style) {
        SculptedStyle.DIAL_CORE,
        SculptedStyle.ELEVATED_CIRCLE,
        SculptedStyle.FLOATING_DOCK -> CircleShape
        else -> RoundedCornerShape(cornerRadius)
    }

    return when (style) {
        SculptedStyle.MAJOR -> if (isDark) {
            this
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.70f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF17171D), Color(0xFF101014))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = shape
                )
        } else {
            this
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.16f),
                    spotColor = LightShadowSlate.copy(alpha = 0.22f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F7FA))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, LightShadowSlate.copy(alpha = 0.06f))
                    ),
                    shape = shape
                )
        }

        SculptedStyle.COMPACT -> if (isDark) {
            this
                .shadow(
                    elevation = 10.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.48f),
                    spotColor = Color.Black.copy(alpha = 0.62f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF18181E), Color(0xFF111116))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = shape
                )
        } else {
            this
                .shadow(
                    elevation = 10.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.14f),
                    spotColor = LightShadowSlate.copy(alpha = 0.18f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF5F6FA))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, LightShadowSlate.copy(alpha = 0.06f))
                    ),
                    shape = shape
                )
        }

        SculptedStyle.OBSIDIAN -> if (isDark) {
            this
                .shadow(
                    elevation = 18.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.80f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF1C1C23), Color(0xFF0B0B0E), Color(0xFF15151A))
                    ),
                    shape = shape
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.11f),
                    shape = shape
                )
        } else {
            this
                .shadow(
                    elevation = 18.dp,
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
                    color = Color.White.copy(alpha = 0.12f),
                    shape = shape
                )
        }

        SculptedStyle.DIAL_CORE -> if (isDark) {
            this
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.62f),
                    spotColor = Color.Black.copy(alpha = 0.78f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF191920), Color(0xFF121217))
                    ),
                    shape = CircleShape
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.09f),
                    shape = CircleShape
                )
        } else {
            this
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.16f),
                    spotColor = LightShadowSlate.copy(alpha = 0.24f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F7FA))
                    ),
                    shape = CircleShape
                )
                .border(
                    width = 1.dp,
                    color = Color.White,
                    shape = CircleShape
                )
        }

        SculptedStyle.FLOATING_DOCK -> if (isDark) {
            this
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.60f),
                    spotColor = Color.Black.copy(alpha = 0.76f)
                )
                .background(Color(0xEB15151A), CircleShape)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.11f),
                    shape = CircleShape
                )
        } else {
            this
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.16f),
                    spotColor = LightShadowSlate.copy(alpha = 0.22f)
                )
                .background(Color(0xF0FFFFFF), CircleShape)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, LightShadowSlate.copy(alpha = 0.06f))
                    ),
                    shape = CircleShape
                )
        }

        SculptedStyle.ELEVATED_CIRCLE -> if (isDark) {
            this
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.48f),
                    spotColor = Color.Black.copy(alpha = 0.62f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF21212A), Color(0xFF1A1A21))
                    ),
                    shape = CircleShape
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.09f),
                    shape = CircleShape
                )
        } else {
            this
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = LightShadowSlate.copy(alpha = 0.14f),
                    spotColor = LightShadowSlate.copy(alpha = 0.20f)
                )
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF5F6FA))
                    ),
                    shape = CircleShape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, LightShadowSlate.copy(alpha = 0.06f))
                    ),
                    shape = CircleShape
                )
        }
    }
}
