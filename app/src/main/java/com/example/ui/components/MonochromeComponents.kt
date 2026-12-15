package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HyperCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    style: SculptedStyle = SculptedStyle.MAJOR,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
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
            .let { mod ->
                when {
                    onClick != null && onLongClick != null -> mod.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                    onLongClick != null -> mod.combinedClickable(
                        onClick = {},
                        onLongClick = onLongClick
                    )
                    onClick != null -> mod.clickable(onClick = onClick)
                    else -> mod
                }
            }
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var initializedChecked by remember { mutableStateOf(false) }
    var toggleStretch by remember { mutableStateOf(false) }

    LaunchedEffect(checked) {
        if (!initializedChecked) {
            initializedChecked = true
        } else {
            toggleStretch = true
            delay(110L)
            toggleStretch = false
        }
    }

    // iOS Jelly thumb width: 16.dp -> 21.dp -> 16.dp when pressed or toggled
    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed || toggleStretch) 21.dp else 16.dp,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 420f
        ),
        label = "switch_thumb_jelly_width"
    )

    // Keep stretched thumb anchored cleanly within the 40.dp track (3.dp margin on both sides)
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) (37.dp - thumbWidth) else 3.dp,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 360f
        ),
        label = "switch_thumb_offset"
    )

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
                    .width(thumbWidth)
                    .height(16.dp)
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

    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .bouncyPillPress(interactionSource)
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
    modifier: Modifier = Modifier,
    iconRotationDegrees: Float = 0f
) {
    val colors = HyperPushTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .bouncyPillPress(interactionSource)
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
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.primaryText,
                modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer { rotationZ = iconRotationDegrees }
            )
        }
    }
}

// Sculpted Ceramic White / Obsidian Black Floating Dock with Chunky Icon + Crisp Text Labels
@Composable
fun HyperBottomNavBar(
    selectedTab: HyperTab,
    onTabSelected: (HyperTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val isDark = colors.isDark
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
                targetValue = 1.09f,
                animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
            )
            stretchAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.66f, stiffness = 280f)
            )
        } else {
            previousIndex = selectedIndex
        }
    }

    val dockBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xFF1B1B22), Color(0xFF121217)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF5F7FB)))
        }
    }
    val dockRimColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.94f)
    val activeCapsuleBg = if (isDark) Color.White else Color(0xFF0B0B0D)
    val activeContentTint = if (isDark) Color(0xFF0B0D12) else Color.White
    val inactiveContentTint = if (isDark) Color(0xFF8A93A5) else Color(0xFF6B7280)

    val activeVisualIndex = if (isDragging) {
        dragIndexFloat.roundToInt().coerceIn(0, tabs.lastIndex)
    } else {
        selectedIndex
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false }
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 336.dp)
                .height(60.dp)
                .testTag("floating_pill_dock")
                .drawWithCache {
                    // Cached multi-layer levitating shadow (allocated ONCE per size/theme change)
                    val wideAmbientPaint = Paint().apply {
                        val fw = asFrameworkPaint()
                        fw.isAntiAlias = true
                        fw.color = if (isDark) {
                            Color.Black.copy(alpha = 0.88f).toArgb()
                        } else {
                            Color(0xFF0F172A).copy(alpha = 0.24f).toArgb()
                        }
                        val blurPx = (if (isDark) 20.dp else 18.dp).toPx().coerceAtLeast(1f)
                        fw.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    val tightContactPaint = Paint().apply {
                        val fw = asFrameworkPaint()
                        fw.isAntiAlias = true
                        fw.color = if (isDark) {
                            Color.Black.copy(alpha = 0.72f).toArgb()
                        } else {
                            Color(0xFF0F172A).copy(alpha = 0.14f).toArgb()
                        }
                        val blurPx = 8.dp.toPx().coerceAtLeast(1f)
                        fw.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    val wideOffsetY = 14.dp.toPx()
                    val tightOffsetY = 4.dp.toPx()
                    val radiusPx = size.height / 2f

                    onDrawBehind {
                        drawIntoCanvas { canvas ->
                            canvas.drawRoundRect(
                                left = 0f,
                                top = wideOffsetY,
                                right = size.width,
                                bottom = size.height + wideOffsetY,
                                radiusX = radiusPx,
                                radiusY = radiusPx,
                                paint = wideAmbientPaint
                            )
                            canvas.drawRoundRect(
                                left = 0f,
                                top = tightOffsetY,
                                right = size.width,
                                bottom = size.height + tightOffsetY,
                                radiusX = radiusPx,
                                radiusY = radiusPx,
                                paint = tightContactPaint
                            )
                        }
                    }
                }
                .shadow(
                    elevation = if (isDark) 18.dp else 14.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = if (isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.16f),
                    spotColor = if (isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.24f)
                )
                .clip(CircleShape)
                .background(dockBrush, CircleShape)
                .border(width = 1.dp, color = dockRimColor, shape = CircleShape)
                .padding(5.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }.coerceAtLeast(1f)

                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.66f, stiffness = 280f),
                    label = "dock_capsule_indicator_offset"
                )
                val resolvedOffsetX = if (isDragging) tabWidth * dragIndexFloat else indicatorOffset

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
                    // Gliding solid Black (Light) / White (Dark) active capsule
                    Box(
                        modifier = Modifier
                            .offset(x = resolvedOffsetX)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = if (isDragging) 1.05f else stretchAnim.value
                                transformOrigin = if (movingRight) {
                                    TransformOrigin(0.2f, 0.5f)
                                } else {
                                    TransformOrigin(0.8f, 0.5f)
                                }
                            }
                            .clip(CircleShape)
                            .background(activeCapsuleBg, CircleShape)
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val isSelected = index == activeVisualIndex
                            val contentTint by animateColorAsState(
                                targetValue = if (isSelected) activeContentTint else inactiveContentTint,
                                animationSpec = tween(durationMillis = 160),
                                label = "dock_tab_tint_${tab.route}"
                            )
                            val interactionSource = remember { MutableInteractionSource() }
                            val label = stringResource(tab.labelRes)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag(tab.testTag)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.Tab
                                    ) {
                                        if (tab != selectedTab) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTabSelected(tab)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null,
                                        tint = contentTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = contentTint,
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
