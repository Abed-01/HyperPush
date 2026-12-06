package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HyperPushTheme

private val SegmentGlideEasing = CubicBezierEasing(1f, 0f, 0.4f, 1f)

/**
 * Reusable high-contrast sliding segmented pill switcher powered by `BoxWithConstraints` +
 * `animateDpAsState` (400ms zero-bounce Apple glide curve) + directional `scaleX` stretch
 * (`1f -> 1.07f -> 1f`) + `HapticFeedbackType.TextHandleMove`.
 *
 * - `isDarkTrack = true`: Dark obsidian pill track + high-contrast solid White sliding pill
 *   (used inside the Obsidian Hero Card for `Shizuku | Normal | Max (PK)`).
 * - `isDarkTrack = false`: Sculpted porcelain/obsidian track (`SculptedStyle.COMPACT`) + solid
 *   Obsidian `#0B0B0D` sliding pill in Light mode / solid `#FFFFFF` pill in Dark mode.
 */
@Composable
fun SlidingSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    isDarkTrack: Boolean,
    modifier: Modifier = Modifier,
    optionTestTags: List<String> = emptyList(),
    height: Dp = 46.dp,
    cornerRadius: Dp = 999.dp,
    innerPadding: Dp = 4.dp,
    fontSize: TextUnit = 12.5.sp,
    darkTrackColor: Color = Color(0x1AFFFFFF)
) {
    if (options.isEmpty()) return

    val colors = HyperPushTheme.colors
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)

    var previousIndex by remember { mutableIntStateOf(safeIndex) }
    var movingRight by remember { mutableIntStateOf(1) } // 1 = moving right, 0 = moving left
    val stretchAnim = remember { Animatable(1f) }

    LaunchedEffect(safeIndex) {
        if (safeIndex != previousIndex) {
            movingRight = if (safeIndex > previousIndex) 1 else 0
            previousIndex = safeIndex
            stretchAnim.snapTo(1f)
            stretchAnim.animateTo(
                targetValue = 1.07f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
            stretchAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
            )
        }
    }

    val containerShape = RoundedCornerShape(cornerRadius)
    val trackModifier = if (isDarkTrack) {
        Modifier
            .clip(containerShape)
            .background(darkTrackColor)
    } else {
        Modifier.sculptedCard(
            cornerRadius = cornerRadius,
            isDark = colors.isDark,
            style = SculptedStyle.COMPACT
        )
    }

    val innerCornerRadius = (cornerRadius - innerPadding).coerceAtLeast(12.dp)
    val innerShape = RoundedCornerShape(innerCornerRadius)
    val activePillBg = if (isDarkTrack) Color.White else colors.pillSelectedBg

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(trackModifier)
            .padding(innerPadding)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val segmentWidth = maxWidth / options.size
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * safeIndex,
                animationSpec = tween(
                    durationMillis = 400,
                    easing = SegmentGlideEasing
                ),
                label = "sliding_segment_offset"
            )

            // Smooth gliding active indicator pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = stretchAnim.value
                        transformOrigin = if (movingRight == 1) {
                            TransformOrigin(0f, 0.5f)
                        } else {
                            TransformOrigin(1f, 0.5f)
                        }
                    }
                    .clip(innerShape)
                    .background(activePillBg)
            )

            // Foreground clickable labels
            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, label ->
                    val isSelected = index == safeIndex
                    val targetColor = if (isDarkTrack) {
                        if (isSelected) Color(0xFF0B0B0D) else Color(0xFF9E9EA8)
                    } else {
                        if (isSelected) colors.pillSelectedText else colors.mutedText
                    }
                    val animatedTextColor by animateColorAsState(
                        targetValue = targetColor,
                        animationSpec = tween(durationMillis = 200),
                        label = "segment_text_color_$index"
                    )

                    val tag = optionTestTags.getOrNull(index)
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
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
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = fontSize),
                            color = animatedTextColor,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
