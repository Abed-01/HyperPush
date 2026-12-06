package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.HyperPushTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class HyperTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", R.string.nav_home, HyperIcons.NavHome, HyperIcons.NavHome, "nav_tab_home"),
    APPS("apps", R.string.nav_apps, HyperIcons.NavApps, HyperIcons.NavApps, "nav_tab_apps"),
    MONITOR("monitor", R.string.nav_monitor, HyperIcons.NavMonitor, HyperIcons.NavMonitor, "nav_tab_monitor")
}

@Composable
fun HyperCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    style: SculptedStyle = SculptedStyle.MAJOR,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = HyperPushTheme.colors
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier.sculptedCard(
            cornerRadius = cornerRadius,
            isDark = colors.isDark,
            style = style
        )
    ) {
        val innerModifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .let { mod -> if (onClick != null) mod.clickable(onClick = onClick) else mod }
            .padding(contentPadding)

        Column(
            modifier = innerModifier,
            content = content
        )
    }
}

@Composable
fun SculptedIconWell(
    icon: ImageVector,
    active: Boolean = true,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val tint by animateColorAsState(
        targetValue = if (active) {
            if (colors.isDark) Color.White else Color(0xFF0B0B0D)
        } else {
            Color(0xFF7E808D)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "icon_well_tint"
    )
    val wellBrush = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(listOf(Color(0xFF252530), Color(0xFF1C1C24)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFF3F5FA), Color(0xFFE7EAF2)))
        }
    }
    val rimColor = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.White

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(wellBrush)
            .border(1.dp, rimColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun ObsidianGroupIconWell(
    icon: ImageVector,
    size: Dp = 40.dp,
    iconSize: Dp = 19.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val isDark = HyperPushTheme.colors.isDark
    val fillColor = if (isDark) Color.White else Color(0xFF0B0B0D)
    val iconTint = if (isDark) Color(0xFF09090C) else Color.White

    // Razor-sharp solid circle — zero outer drop-shadow smudge
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fillColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun SculptedChevronWell(
    rotationDegrees: Float,
    modifier: Modifier = Modifier
) {
    val isDark = HyperPushTheme.colors.isDark
    val wellBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xFF252530), Color(0xFF1C1C24)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFF3F5FA), Color(0xFFE7EAF2)))
        }
    }
    val rimColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White
    val tint = if (isDark) Color.White.copy(alpha = 0.88f) else Color(0xFF0B0B0D)

    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(wellBrush)
            .border(1.dp, rimColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = HyperIcons.ChevronDownBold,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(17.dp)
                .rotate(rotationDegrees)
        )
    }
}

@Composable
fun MonochromeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescriptionText: String? = null,
    testTag: String? = null
) {
    val colors = HyperPushTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.switchTrackOn else colors.switchTrackOff,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.switchThumbOn else colors.switchThumbOff,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switch_thumb"
    )
    // Pure minimal text-free monochrome pill switch (40.dp x 22.dp, 16.dp circular thumb)
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_thumb_offset"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.42f)
            .semantics {
                if (contentDescriptionText != null) {
                    contentDescription = contentDescriptionText
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(22.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

@Composable
fun MonochromePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    iconSize: Dp = 15.dp,
    horizontalPadding: Dp = 15.dp,
    verticalPadding: Dp = 7.dp,
    height: Dp = 36.dp
) {
    val colors = HyperPushTheme.colors
    val resolvedContainer = containerColor
        ?: if (filled) colors.pillSelectedBg else colors.subtleSurface
    val resolvedContent = contentColor
        ?: if (filled) colors.pillSelectedText else colors.primaryText
    val resolvedBorder = borderColor
        ?: if (filled) null else colors.cardBorder

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f),
        shape = CircleShape,
        color = resolvedContainer,
        contentColor = resolvedContent,
        border = resolvedBorder?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

@Composable
fun HeaderCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    Box(
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .liquidGlass(
                cornerRadius = 999.dp,
                isDark = colors.isDark,
                mode = LiquidGlassMode.ORB
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.primaryText,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
fun HyperBottomNavBar(
    selectedTab: HyperTab,
    onTabSelected: (HyperTab) -> Unit,
    hazeState: HazeState,
    overDarkSurface: Boolean = false,
    onBoundsChanged: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val haptic = LocalHapticFeedback.current
    val tabs = HyperTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val latestOnTabSelected by rememberUpdatedState(onTabSelected)

    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    var movingRight by remember { mutableStateOf(true) }
    val stretchAnim = remember { Animatable(1f) }

    var isDragging by remember { mutableStateOf(false) }
    var dragIndexFloat by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var lastHapticSnapIndex by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex) {
        if (!isDragging && selectedIndex != previousIndex) {
            movingRight = selectedIndex > previousIndex
            previousIndex = selectedIndex
            stretchAnim.snapTo(1f)
            stretchAnim.animateTo(
                targetValue = 1.12f,
                animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
            )
            stretchAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f)
            )
        } else {
            previousIndex = selectedIndex
        }
    }

    val darkOptics = colors.isDark || overDarkSurface
    val activeContentColor = if (darkOptics) Color.White else Color(0xFF0B0B0D)
    val inactiveContentColor = if (darkOptics) {
        Color.White.copy(alpha = 0.72f)
    } else {
        Color(0xFF0B0B0D).copy(alpha = 0.62f)
    }

    // Crystal-clear 6dp Liquid Glass Haze (NO double dark tint — crisp refraction, zero muddiness)
    val dockHazeStyle = remember(darkOptics) {
        HazeStyle(
            backgroundColor = Color.Transparent,
            blurRadius = 6.dp,
            tint = HazeTint(
                color = if (darkOptics) {
                    Color(0xFF101116).copy(alpha = 0.24f)
                } else {
                    Color.White.copy(alpha = 0.28f)
                }
            )
        )
    }

    val activeVisualIndex = if (isDragging) {
        dragIndexFloat.roundToInt().coerceIn(0, tabs.lastIndex)
    } else {
        selectedIndex
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 316.dp)
                .fillMaxWidth()
                .height(60.dp)
                .testTag("floating_pill_dock")
                .onGloballyPositioned { coords ->
                    val rect = coords.boundsInWindow()
                    onBoundsChanged?.invoke(rect.top, rect.bottom)
                }
                .shadow(
                    elevation = if (darkOptics) 18.dp else 14.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = if (darkOptics) Color.Black.copy(alpha = 0.50f) else Color(0xFF0F172A).copy(alpha = 0.14f),
                    spotColor = if (darkOptics) Color.Black.copy(alpha = 0.65f) else Color(0xFF0F172A).copy(alpha = 0.22f)
                )
                .clip(CircleShape)
                .hazeEffect(
                    state = hazeState,
                    style = dockHazeStyle
                )
                // Clean Apple iOS 26 diagonal 135° specular glass rim (razor-sharp, zero muddy double outline)
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = if (darkOptics) {
                            listOf(
                                Color.White.copy(alpha = 0.48f),
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.28f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.96f),
                                Color.White.copy(alpha = 0.28f),
                                Color(0xFF0F172A).copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.72f)
                            )
                        }
                    ),
                    shape = CircleShape
                )
                .padding(5.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }.coerceAtLeast(1f)

                // Expressive, visibly smooth 120fps fluid spring glide
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 240f
                    ),
                    label = "dock_indicator_offset"
                )
                val resolvedOffsetX = if (isDragging) {
                    tabWidth * dragIndexFloat
                } else {
                    indicatorOffset
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(tabs.size, tabWidthPx, selectedIndex) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    dragIndexFloat = selectedIndex.toFloat()
                                    lastHapticSnapIndex = selectedIndex
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val deltaSlots = dragAmount / tabWidthPx
                                    if (deltaSlots > 0.002f) movingRight = true
                                    else if (deltaSlots < -0.002f) movingRight = false
                                    dragIndexFloat = (dragIndexFloat + deltaSlots)
                                        .coerceIn(0f, tabs.lastIndex.toFloat())
                                    val snapped = dragIndexFloat.roundToInt().coerceIn(0, tabs.lastIndex)
                                    if (snapped != lastHapticSnapIndex) {
                                        lastHapticSnapIndex = snapped
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onDragEnd = {
                                    val snapped = dragIndexFloat.roundToInt().coerceIn(0, tabs.lastIndex)
                                    isDragging = false
                                    previousIndex = snapped
                                    if (snapped != selectedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnTabSelected(tabs[snapped])
                                    }
                                },
                                onDragCancel = { isDragging = false }
                            )
                        }
                ) {
                    // Crystal Liquid Glass Active Lens Pill
                    val lensFill = if (darkOptics) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.12f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f),
                                Color.White.copy(alpha = 0.42f)
                            )
                        )
                    }
                    val lensRim = if (darkOptics) {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.56f),
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.30f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White,
                                Color.White.copy(alpha = 0.35f),
                                Color(0xFF0F172A).copy(alpha = 0.08f)
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .offset(x = resolvedOffsetX)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = if (isDragging) 1.08f else stretchAnim.value
                                transformOrigin = if (movingRight) {
                                    TransformOrigin(0f, 0.5f)
                                } else {
                                    TransformOrigin(1f, 0.5f)
                                }
                            }
                            .clip(CircleShape)
                            .background(brush = lensFill, shape = CircleShape)
                            .border(width = 1.1.dp, brush = lensRim, shape = CircleShape)
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val isSelected = index == activeVisualIndex
                            val itemColor by animateColorAsState(
                                targetValue = if (isSelected) activeContentColor else inactiveContentColor,
                                animationSpec = tween(durationMillis = 200),
                                label = "dock_item_color_${tab.route}"
                            )
                            val interactionSource = remember { MutableInteractionSource() }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag(tab.testTag)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        if (tab != selectedTab) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTabSelected(tab)
                                        }
                                    }
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                    tint = itemColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = itemColor,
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
    }
}

@Composable
fun AppDrawableIcon(
    drawable: Drawable?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    bitmap: ImageBitmap? = null,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp
) {
    val imageBitmap by produceState<ImageBitmap?>(initialValue = bitmap, key1 = drawable, key2 = bitmap) {
        if (bitmap != null) {
            value = bitmap
        } else if (drawable != null) {
            value = withContext(Dispatchers.Default) {
                drawable.toSafeImageBitmap()
            }
        }
    }
    val resolvedBitmap = imageBitmap
    val shape = RoundedCornerShape(cornerRadius)
    if (resolvedBitmap != null) {
        Image(
            bitmap = resolvedBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(HyperPushTheme.colors.subtleSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = HyperPushTheme.colors.mutedText,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

private fun Drawable.toSafeImageBitmap(targetSizePx: Int = 128): ImageBitmap? {
    return try {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            bitmap.asImageBitmap()
        } else {
            val width = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(targetSizePx) ?: targetSizePx
            val height = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(targetSizePx) ?: targetSizePx
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            setBounds(0, 0, canvas.width, canvas.height)
            draw(canvas)
            bmp.asImageBitmap()
        }
    } catch (_: Throwable) {
        null
    }
}
