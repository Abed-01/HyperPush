Upgrade both `MonochromeSwitch` and `HyperBottomNavBar` in `app/src/main/java/com/example/ui/components/MonochromeComponents.kt` with **Apple Liquid Glass & Liquid Drop** physics and styling. Keep zero new Gradle dependencies (pure Kotlin / Jetpack Compose, `minSdk = 26`, `targetSdk = 36`), and do **not** modify `SlidingSegmentedControl.kt` or any screen call sites.

---

### Part 1: `MonochromeSwitch` — Obsidian Black Liquid Drop Toggle

Preserve the exact function signature (`checked`, `onCheckedChange`, `modifier`, `enabled`, `contentDescriptionText`, `testTag`) so all existing call sites in `AppsGuardScreen.kt`, `SettingsScreen.kt`, `HeartbeatDialPanel.kt`, `CnDebloaterSheet.kt`, and `FeatureAppPickerSheet.kt` upgrade automatically.

1. **Obsidian Black Color System (Light & Dark)**:

   * **Light Mode**: OFF track `#CBD2DF`, ON track `#111318` (Obsidian Black), resting thumb `#FFFFFF`.
   * **Dark Mode**: OFF track `#1D2330`, ON track `#3B465E` (with a subtle `1.dp` inner border `Color.White.copy(alpha = 0.14f)` so it stays distinct on `#151922` cards), resting thumb `#FFFFFF`.
   * Smoothly interpolate the track color with `lerp(trackOff, trackOn, progress)` in real time during taps and drags.

2. **Tap + Horizontal Drag + Crisp Restrained Spring**:

   * Dimensions: `52.dp` × `28.dp` track, `3.dp` inner padding, `30.dp` × `22.dp` pill thumb (`CircleShape`).
   * Drive position with `progress = remember { Animatable(if (checked) 1f else 0f) }`. Sync external `checked` changes using `spring(dampingRatio = 0.80f, stiffness = 460f)` (crisp settle, minimal \~5% overshoot, zero jiggle).
   * Support both tap and horizontal drag via `pointerInput`:
     * On pointer down: set `isInteracting = true`.
     * On horizontal drag: update `progress` continuously clamped to `0f..1f` and track horizontal drag velocity (`dragVelocity`).
     * On release: if dragged, snap `target = progress.value >= 0.5f`; if tapped, toggle `target = !checked`. Trigger `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.TextHandleMove)` on state change, call `onCheckedChange(target)`, animate `progress` to `if (target) 1f else 0f`, then set `isInteracting = false`.
   * Preserve `minimumInteractiveComponentSize()` and `semantics(role = Role.Switch)` for accessibility and `testTag`.

3. **Knockout Water-Drop Lens on Press/Drag**:

   * When `isInteracting`:
     * Swell the droplet cleanly to `1.26f` (`spring(dampingRatio = 0.78f, stiffness = 480f)`) with subtle velocity stretch (`scaleX = dropletScale + velStretch`, `scaleY = dropletScale - velStretch * 0.65f`, `velStretch` clamped to `0f..0.08f`).
     * Render the track inside `graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }` and punch a rounded pill cutout behind the swollen droplet using `BlendMode.Clear` (scaled by `dropletScale` and `1f - coverAlpha`), so the card surface shows cleanly through the active droplet.
     * Fade the resting `#FFFFFF` thumb (`coverAlpha: 1f -> 0f` over `120ms`) while fading in (`0f -> 1f`) the droplet's specular glass rim: top-left white highlight arc (`Color.White.copy(alpha = 0.72f)`), bottom-right inner caustic stroke (`Color(0xFF0F172A).copy(alpha = 0.30f)`), and soft outer drop shadow.

---

### Part 2: `HyperBottomNavBar` — Apple 4-Layer Liquid Glass Floating Dock (Hybrid Neutral Pill)

Preserve the exact function signature (`selectedTab: HyperTab`, `onTabSelected: (HyperTab) -> Unit`, `modifier: Modifier = Modifier`), `testTag("floating_pill_dock")`, and existing tap/drag + haptic snap behavior.

1. **4-Layer Liquid Glass Dock Shell (Zero Blue/Purple Tint)**:

   * Keep the floating pill geometry (`widthIn(max = 336.dp)`, `height = 64.dp`, `CircleShape`, `navigationBarsPadding()` + `padding(horizontal = 20.dp, top = 8.dp, bottom = 16.dp)`) and cached multi-layer levitating shadow (`drawWithCache`).
   * Layer 1 (**Optical Frost Base**): Neutral translucent glass gradient (`Color.White.copy(alpha = 0.44f)` in Light; `Color(0xFF12161E).copy(alpha = 0.56f)` in Dark). On `Build.VERSION.SDK_INT >= 33`, apply a subtle `RuntimeShader` radial edge-refraction / `RenderEffect` sheen on the glass overlay layer without blurring the tab icons/labels on top.
   * Layer 2 (**Specular Shine Rim**): Crisp `1.2.dp` diagonal rim (`Color.White.copy(alpha = 0.72f)` -> `0.52f` in Light; `Color.White.copy(alpha = 0.24f)` -> `0.14f` in Dark).
   * Layer 3 (**Soft Inner Caustic**): Subtle top inner highlight (`Color.White.copy(alpha = 0.55f)` Light / `0.16f` Dark) along the upper pill arc.

2. **Hybrid Neutral Crystal Active Pill**:

   * **Resting State**: Pure neutral silky frosted glass pill (`Color.White.copy(alpha = 0.78f)` top -> `0.56f` bottom in Light; `Color.White.copy(alpha = 0.22f)` -> `0.12f` in Dark) with a crisp white top specular rim (`Color.White.copy(alpha = 0.96f)` Light / `0.40f` Dark) and soft elevation shadow. **No blue or purple tint.**
   * **Pressed / Dragging State**: Smoothly swells (`scale = 1.06f` + velocity-driven `scaleX` stretch via crisp spring `dampingRatio = 0.74f, stiffness = 360f`) and clears into a **transparent optical glass droplet** (`Color.White.copy(alpha = 0.34f)` -> `0.14f` Light; `Color.White.copy(alpha = 0.12f)` -> `0.04f` Dark) with heightened specular rim (`alpha = 1f` Light / `0.55f` Dark), then settles back to silky frosted on release.
   * **Tab Icons & Labels**: Render above the pill (`zIndex = 2f`). Active tab uses `#0B0D12` (Light) / `#FFFFFF` (Dark) with `scale(1.06f)`; inactive tabs use `#6C7383` (Light) / `#8A93A6` (Dark).