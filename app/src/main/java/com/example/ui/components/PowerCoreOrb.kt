package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily

private val OrbDarkCoreTop = Color(0xFF232329)
private val OrbDarkCoreBottom = Color(0xFF131317)
private val OrbDarkBorder = Color(0x2EFFFFFF)
private val OrbActiveInk = Color(0xFF0B0B0D)

@Composable
fun PowerCoreOrb(
    isActive: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "orb_press_scale"
    )

    val coreScale by animateFloatAsState(
        targetValue = if (isActive) 1.03f else 0.98f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "orb_active_scale"
    )

    val iconTint by animateColorAsState(
        targetValue = if (isActive) OrbActiveInk else Color.White,
        animationSpec = tween(220),
        label = "orb_icon_tint"
    )

    val labelTint by animateColorAsState(
        targetValue = if (isActive) OrbActiveInk.copy(alpha = 0.85f) else Color(0xFFD4D4DC),
        animationSpec = tween(220),
        label = "orb_label_tint"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "power_orb_transition")

    // Smooth 7s rotating white orbital arc when active
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_orbit_angle"
    )

    // 2 staggered softly expanding circular pulse ripple waves (2.4s)
    val ripplePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_ripple_phase"
    )

    // Subtle idle breathing halo when OFF
    val idleBreathe by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_idle_breathe"
    )

    val a11yLabel = if (isActive) {
        stringResource(R.string.cd_power_orb_stop)
    } else {
        stringResource(R.string.cd_power_orb_start)
    }

    Box(
        modifier = modifier
            .size(108.dp)
            .testTag("hero_power_core_orb")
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
                onClick = onToggle
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val coreRadius = 39.dp.toPx()
            val maxRadius = size.minDimension / 2f - 2.dp.toPx()

            if (isActive) {
                // Soft ambient radial glow behind active white orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxRadius
                    ),
                    radius = maxRadius,
                    center = center
                )

                // 2 staggered expanding pulse ripple waves
                val wave1 = ripplePhase
                val wave2 = (ripplePhase + 0.5f) % 1f
                listOf(wave1, wave2).forEach { progress ->
                    val waveRadius = coreRadius + (maxRadius - coreRadius) * progress
                    val waveAlpha = (1f - progress) * 0.40f
                    drawCircle(
                        color = Color.White.copy(alpha = waveAlpha),
                        radius = waveRadius,
                        center = center,
                        style = Stroke(width = 1.25.dp.toPx())
                    )
                }

                // Subtle static orbital track + smooth rotating white orbital arc
                val orbitRadius = 45.dp.toPx()
                val orbitTopLeft = Offset(center.x - orbitRadius, center.y - orbitRadius)
                val orbitSize = Size(orbitRadius * 2f, orbitRadius * 2f)

                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = orbitRadius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                drawArc(
                    color = Color.White.copy(alpha = 0.92f),
                    startAngle = orbitAngle,
                    sweepAngle = 68f,
                    useCenter = false,
                    topLeft = orbitTopLeft,
                    size = orbitSize,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                // Idle breathing halo when OFF
                val haloRadius = coreRadius + (4.dp.toPx() + 5.dp.toPx() * idleBreathe)
                val haloAlpha = 0.08f + 0.14f * idleBreathe
                drawCircle(
                    color = Color.White.copy(alpha = haloAlpha),
                    radius = haloRadius,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f * idleBreathe),
                    radius = haloRadius + 4.dp.toPx(),
                    center = center
                )
            }
        }

        // Tactile 78dp Core Circle
        val coreModifier = if (isActive) {
            Modifier
                .size(78.dp)
                .graphicsLayer {
                    scaleX = coreScale
                    scaleY = coreScale
                }
                .clip(CircleShape)
                .background(Color.White)
        } else {
            Modifier
                .size(78.dp)
                .graphicsLayer {
                    scaleX = coreScale
                    scaleY = coreScale
                }
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(OrbDarkCoreTop, OrbDarkCoreBottom)
                    )
                )
                .border(1.dp, OrbDarkBorder, CircleShape)
        }

        Box(
            modifier = coreModifier,
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(25.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (isActive) {
                        stringResource(R.string.hero_orb_live)
                    } else {
                        stringResource(R.string.hero_orb_start)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = labelTint,
                    maxLines = 1
                )
            }
        }
    }
}
