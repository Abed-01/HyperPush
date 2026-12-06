# Final Prompt A (Run First) — Style 1 Ceramic Sculpted Dock & Tight Shadows (Google AI Studio)

Paste **Prompt A** first into Google AI Studio and wait for it to finish cleanly. Then paste **Prompt B**.

---

## Copy-Paste Prompt A (Style 1 Ceramic Sculpted & Zero-Lag 120fps Dock)

```text
Finalize the **Style 1 — Ceramic Sculpted** visual system in **HyperPush** by removing `Haze` Liquid Glass completely, restoring the crisp **Solid Black & White Sculpted Floating Dock** with locked 120fps spring glide, and tightening the Light Theme sculpted shadow radii so cards never look cloudy. Keep ALL existing Shizuku engine features, IPv4 `5228` prober, single-`goAsync()` `HeartbeatReceiver`, `SCHEDULE_EXACT_ALARM`, and `BootReceiver` fixes 100% untouched.

---

### 1. Remove `Haze` Liquid Glass & `DockOverlapTracker` Overhead (`app/build.gradle.kts`, `MainActivity.kt`, `HomeScreen.kt`)
- In `app/build.gradle.kts`: remove `implementation("dev.chrisbanes.haze:haze:...")`.
- In `MainActivity.kt`: remove `HazeState`, `hazeSource(state = hazeState)`, `DockOverlapTracker`, `onBoundsChanged`, and `overDarkSurface` plumbing so scrolling and tab switching have zero backdrop-capture overhead.
- In `HomeScreen.kt`: remove any `DockOverlapTracker` / `onHeroBoundsChanged` / `onConsoleBoundsChanged` calls if present.

---

### 2. Replace `HyperBottomNavBar` in `MonochromeComponents.kt` with Solid Black & White Ceramic Floating Dock
Remove `HazeState`, `HazeStyle`, `HazeTint`, `hazeEffect` imports and replace `HyperBottomNavBar` with this EXACT drop-in Composable (keeping smooth 120fps `spring(dampingRatio = 0.78f, stiffness = 240f)` sliding pill + subtle `scaleX(1.09f)` stretch + horizontal drag + haptic tick):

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
                targetValue = 1.09f,
                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
            )
            stretchAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 320f)
            )
        } else {
            previousIndex = selectedIndex
        }
    }

    val activeContentColor = if (isDark) Color(0xFF09090C) else Color.White
    val inactiveContentColor = if (isDark) Color(0xFF8C8E9C) else Color(0xFF6E707D)
    val activePillBg = if (isDark) Color.White else Color(0xFF0B0B0D)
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
                .widthIn(max = 312.dp)
                .fillMaxWidth()
                .height(60.dp)
                .testTag("floating_pill_dock")
                .shadow(
                    elevation = if (isDark) 20.dp else 16.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = if (isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.16f),
                    spotColor = if (isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.24f)
                )
                .clip(CircleShape)
                .background(
                    brush = if (isDark) {
                        Brush.linearGradient(listOf(Color(0xFF1B1B22), Color(0xFF121217)))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF5F7FB)))
                    },
                    shape = CircleShape
                )
                .border(
                    width = 1.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.92f),
                    shape = CircleShape
                )
                .padding(6.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }.coerceAtLeast(1f)

                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
                    label = "dock_indicator_offset"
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
                    // Solid high-contrast sliding pill
                    Box(
                        modifier = Modifier
                            .offset(x = resolvedOffsetX)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = if (isDragging) 1.07f else stretchAnim.value
                                transformOrigin = if (movingRight) {
                                    TransformOrigin(0f, 0.5f)
                                } else {
                                    TransformOrigin(1f, 0.5f)
                                }
                            }
                            .clip(CircleShape)
                            .background(activePillBg, CircleShape)
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val isSelected = index == activeVisualIndex
                            val itemColor by animateColorAsState(
                                targetValue = if (isSelected) activeContentColor else inactiveContentColor,
                                animationSpec = tween(durationMillis = 180),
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

### 3. Tighten Machined Ceramic Sculpted Shadows (`SculptedModifiers.kt`)
Android `BlurMaskFilter(22.dp)` spreads 2x wider than CSS `box-shadow`, causing cloudy spill between Bento cards. Tighten the Light Theme pillow values inside `SculptedModifiers.kt` (`useLightPillowSculpt` block):
- `tlOffsetX = -4.dp.toPx()`, `tlOffsetY = -4.dp.toPx()`
- `brOffsetX = if (style == SculptedStyle.COMPACT || style == SculptedStyle.ELEVATED_CIRCLE) 4.dp.toPx() else 6.dp.toPx()`
- `brOffsetY = if (style == SculptedStyle.COMPACT || style == SculptedStyle.ELEVATED_CIRCLE) 6.dp.toPx() else 8.dp.toPx()`
- `lightBlurPx = 8.dp.toPx().coerceAtLeast(1f)` with `Color.White.copy(alpha = 0.92f)`
- `darkBlurPx = when (style) { SculptedStyle.COMPACT, SculptedStyle.ELEVATED_CIRCLE -> 9.dp.toPx(); SculptedStyle.DIAL_CORE -> 12.dp.toPx(); else -> 11.dp.toPx() }` with `bottomShadowAlpha = if (style == SculptedStyle.DIAL_CORE) 0.12f else 0.10f`

Verify clean Gradle compilation with 0 errors.
```
