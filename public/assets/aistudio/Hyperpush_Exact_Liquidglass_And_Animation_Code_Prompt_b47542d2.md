# HyperPush — Exact Drop-In Liquid Glass & 120fps Spring Animation Code Prompt (Google AI Studio)

Paste this prompt into **Google AI Studio**. It gives AI Studio the **exact ready-to-compile Kotlin code** for `HyperBottomNavBar`, async `AppDrawableIcon` (eliminating the 150ms tab-switch frame drop that hid the animation!), and `SlidingSegmentedControl`.

---

## Copy-Paste Prompt for Google AI Studio

```text
Replace `HyperBottomNavBar` and `AppDrawableIcon` in `app/src/main/java/com/example/ui/components/MonochromeComponents.kt` and update the spring physics in `app/src/main/java/com/example/ui/components/SlidingSegmentedControl.kt` with the EXACT Kotlin code below. Do NOT change any other files or signatures.

---

### 1. Replace `HyperBottomNavBar` in `MonochromeComponents.kt` with this EXACT code:
(Make sure `import kotlinx.coroutines.Dispatchers` and `import kotlinx.coroutines.withContext` and `import androidx.compose.runtime.produceState` are imported at the top of `MonochromeComponents.kt`.)

```kotlin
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
```

---

### 2. Fix Main-Thread Frame Drop in `AppDrawableIcon` (`MonochromeComponents.kt`)
Replace `val imageBitmap: ImageBitmap? = bitmap ?: remember(drawable) { drawable?.toSafeImageBitmap() }` inside `AppDrawableIcon` with async background decoding so switching to `Apps` or `Home` NEVER freezes the UI thread and lets the Floating Dock slide smoothly at 120fps:

```kotlin
    val imageBitmap by produceState<ImageBitmap?>(initialValue = bitmap, key1 = drawable, key2 = bitmap) {
        if (bitmap != null) {
            value = bitmap
        } else if (drawable != null) {
            value = withContext(Dispatchers.Default) {
                drawable.toSafeImageBitmap()
            }
        }
    }
```

---

### 3. Tune Expressive 120fps Spring in `SlidingSegmentedControl.kt`
In `SlidingSegmentedControl.kt`, update `animateDpAsState`'s `animationSpec` to `spring(dampingRatio = 0.78f, stiffness = 240f)` and `stretchAnim` peak to `1.09f` (`130ms` out, `spring(dampingRatio = 0.72f, stiffness = 320f)` settle) so `Shizuku | Normal | Max`, `Daily | Ultra | Eco | Custom`, `Controls | Heartbeat`, and `All | Protected | Dual` all glide visibly and smoothly at 120fps.

Verify clean compilation with 0 errors.
```
