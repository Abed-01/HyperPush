Revert any transparent `backdropLayer` / `RenderEffect` / `RuntimeShader` changes on the floating dock in `MainActivity.kt` and `app/src/main/java/com/example/ui/components/MonochromeComponents.kt`. Replace `HyperBottomNavBar` with the exact **Style A · Ceramic Solid** implementation below, and make sure `MonochromeSwitch` uses the **Obsidian Black Liquid Drop Toggle** below. Do **not** modify `SlidingSegmentedControl.kt`, any screen call sites, or Gradle dependencies.

---

### 1. Clean Up `MainActivity.kt`

In `HyperPushAppShell`, remove any `rememberGraphicsLayer()` / `backdropLayer` / `backdropRootCoords` wrapper that was added for the dock and call `HyperBottomNavBar` cleanly:

```kotlin
HyperBottomNavBar(
    selectedTab = selectedTab,
    onTabSelected = ::selectTab
)
```

---

### 2. Replace `HyperBottomNavBar` in `MonochromeComponents.kt` (Exact Style A · Ceramic Solid)

```kotlin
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
                targetValue = 1.07f,
                animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing)
            )
            stretchAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f)
            )
        } else {
            previousIndex = selectedIndex
        }
    }

    val dockBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xFF1E2433), Color(0xFF131720)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F4FA)))
        }
    }
    val dockRimColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.98f)
    val dockInnerHighlight = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White
    val activeCapsuleBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE7ECF5)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF1B1F2A), Color(0xFF0B0D12)))
        }
    }
    val activeCapsuleRim = if (isDark) Color.White else Color.White.copy(alpha = 0.18f)
    val activeContentTint = if (isDark) Color(0xFF0B0D12) else Color.White
    val inactiveContentTint = if (isDark) Color(0xFF8A93A6) else Color(0xFF6B7280)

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
                .widthIn(max = 344.dp)
                .height(64.dp)
                .testTag("floating_pill_dock")
                .drawWithCache {
                    val wideAmbientPaint = Paint().apply {
                        val fw = asFrameworkPaint()
                        fw.isAntiAlias = true
                        fw.color = if (isDark) {
                            Color.Black.copy(alpha = 0.85f).toArgb()
                        } else {
                            Color(0xFF0F172A).copy(alpha = 0.26f).toArgb()
                        }
                        val blurPx = (if (isDark) 22.dp else 20.dp).toPx().coerceAtLeast(1f)
                        fw.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    val tightContactPaint = Paint().apply {
                        val fw = asFrameworkPaint()
                        fw.isAntiAlias = true
                        fw.color = if (isDark) {
                            Color.Black.copy(alpha = 0.65f).toArgb()
                        } else {
                            Color(0xFF0F172A).copy(alpha = 0.14f).toArgb()
                        }
                        val blurPx = 8.dp.toPx().coerceAtLeast(1f)
                        fw.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    val wideOffsetY = 14.dp.toPx()
                    val tightOffsetY = 5.dp.toPx()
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
                    elevation = if (isDark) 20.dp else 16.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = if (isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.16f),
                    spotColor = if (isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.24f)
                )
                .clip(CircleShape)
                .background(dockBrush, CircleShape)
                .border(width = 1.dp, color = dockRimColor, shape = CircleShape)
                .drawWithContent {
                    drawContent()
                    // Crisp top ceramic specular bevel
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(dockInnerHighlight.copy(alpha = if (isDark) 0.18f else 0.9f), Color.Transparent),
                            startY = 0f,
                            endY = 3.dp.toPx()
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )
                }
                .padding(5.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }.coerceAtLeast(1f)

                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 320f),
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
                    // Solid Ceramic Dark (Light Mode) / Pure White (Dark Mode) Active Capsule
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
                            .shadow(
                                elevation = if (isDark) 8.dp else 10.dp,
                                shape = CircleShape,
                                clip = false,
                                ambientColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF0B0D12).copy(alpha = 0.30f),
                                spotColor = if (isDark) Color.Black.copy(alpha = 0.50f) else Color(0xFF0B0D12).copy(alpha = 0.34f)
                            )
                            .clip(CircleShape)
                            .background(activeCapsuleBrush, CircleShape)
                            .border(width = 0.75.dp, color = activeCapsuleRim, shape = CircleShape)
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
```

---

### 3. Verify `MonochromeSwitch` (Obsidian Black Liquid Drop Toggle)

Confirm `MonochromeSwitch` in `MonochromeComponents.kt` stays implemented with:

* **Light Mode**: OFF `#CBD2DF`, ON `#111318`, thumb `#FFFFFF`.
* **Dark Mode**: OFF `#1D2330`, ON `#3B465E` (+ `1.dp` `Color.White.copy(alpha = 0.14f)` border), thumb `#FFFFFF`.
* Tap + horizontal drag using `spring(dampingRatio = 0.80f, stiffness = 460f)`.
* On press/drag: `1.26f` droplet swell, `BlendMode.Clear` knockout hole in offscreen track layer, resting `#FFFFFF` thumb fades out (`1f -> 0f`), specular clear rim fades in (`0f -> 1f`).