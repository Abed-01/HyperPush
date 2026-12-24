Fix the previous `HyperBottomNavBar` implementation — it currently looks like a plain transparent dock because Jetpack Compose has **no CSS `backdrop-filter`**. Applying a `RuntimeShader` or translucent background to a child `Box` inside `HyperBottomNavBar` cannot blur or refract the cards scrolling underneath it.

Update `MainActivity.kt` (`HyperPushAppShell`) and `app/src/main/java/com/example/ui/components/MonochromeComponents.kt` so the dock renders **true real-time GPU backdrop blur + optical glass refraction** over the scrolling content behind it (zero new Gradle dependencies, pure Compose + Android API 31/33+, safe fallback on API 26–30).

---

### 1. Capture the Scrolling Content Behind the Dock (`MainActivity.kt`)

In `HyperPushAppShell` (where the screen content and `HyperBottomNavBar` share a root `Box`):

1. Create a shared `val backdropLayer = rememberGraphicsLayer()`.
2. Wrap the **entire scrolling content layer** (behind `HyperBottomNavBar`) with:

   ```kotlin
   var contentRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
   
   Box(
       modifier = Modifier
           .fillMaxSize()
           .onGloballyPositioned { contentRootCoords = it }
           .drawWithContent {
               backdropLayer.record {
                   this@drawWithContent.drawContent()
               }
               drawLayer(backdropLayer)
           }
   ) {
       // Existing screen content (HomeScreen, AppsGuardScreen, MonitorScreen, etc.)
   }
   ```
3. Pass `backdropLayer = backdropLayer` and `backdropRootCoords = contentRootCoords` into `HyperBottomNavBar(...)`.

---

### 2. Render Real Backdrop Blur + AGSL Refraction Inside the Dock (`MonochromeComponents.kt`)

Update `HyperBottomNavBar` to accept:

```kotlin
backdropLayer: GraphicsLayer? = null,
backdropRootCoords: LayoutCoordinates? = null
```

Inside the dock's `CircleShape` clipped container (`widthIn(max = 336.dp)`, `height = 64.dp`):

1. Track the dock's own window position via `var dockCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }` on `.onGloballyPositioned { dockCoords = it }`.

2. **Layer 1 — Real GPU Backdrop Blur & Liquid Refraction (`zIndex = 0f`)**:

   * On `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` (API 31+) when `backdropLayer != null && backdropRootCoords != null && dockCoords != null`:
     * Compute the offset `val offset = backdropRootCoords.localPositionOf(dockCoords, Offset.Zero)`.
     * Inside a `Box(Modifier.matchParentSize().clip(CircleShape).graphicsLayer { ... })`:
       * Build a cached `RenderEffect`:
         * **API 33+ (`TIRAMISU`)**: Chain `RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)` (`radiusPx` ≈ `18f` in Light, `22f` in Dark) **with** `RenderEffect.createRuntimeShaderEffect(refractionShader, "content")` that bends the edges of the pill inward like thick curved Apple glass (radial/rounded-rect edge displacement, **zero** blue/purple tint).
         * **API 31–32**: Use `RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)`.
       * Draw the recorded `backdropLayer` translated by `(-offset.x, -offset.y)` using `drawWithContent { translate(-offset.x, -offset.y) { drawLayer(backdropLayer) } }`.
   * Use this exact AGSL shader on API 33+ (neutral optical lens refraction + subtle micro-caustic brightness at the rim, **no** color tint):

     ```glsl
     uniform shader content;
     uniform float2 size;
     uniform float cornerRadius;
     
     half4 main(float2 fragCoord) {
         float2 center = size * 0.5;
         float2 p = fragCoord - center;
         float2 halfSize = size * 0.5 - float2(cornerRadius);
         float2 q = abs(p) - halfSize;
         float sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - cornerRadius;
     
         // Edge band where glass curves (outer 22px of pill)
         float edge = smoothstep(-22.0, 0.0, sdf);
         float2 normal = length(p) > 0.001 ? normalize(p) : float2(0.0);
     
         // Subtle convex refraction pulling outer background slightly inward
         float2 displaced = fragCoord - normal * (edge * edge * 14.0);
         half4 color = content.eval(displaced);
     
         // Pure neutral optical rim brightness (no blue/purple cast)
         float specular = pow(edge, 3.0) * 0.10;
         return half4(color.rgb + half3(specular), color.a);
     }
     ```
   * **API 26–30 Fallback**: Soft translucent frost (`Color.White.copy(alpha = 0.72f)` Light / `Color(0xFF161B26).copy(alpha = 0.78f)` Dark).

3. **Layer 2 — Neutral Frost Tint (`zIndex = 0.5f`)**:

   * **Light**: `Color.White.copy(alpha = 0.28f)` (keep low so the real blurred & refracted cards underneath are clearly visible!).
   * **Dark**: `Color(0xFF12161E).copy(alpha = 0.36f)`.

4. **Layer 3 — Specular Glass Shine Rim (`zIndex = 1f`)**:

   * Diagonal `1.2.dp` `Brush.linearGradient` border:
     * **Light**: `Color.White.copy(alpha = 0.85f)` → `Color.White.copy(alpha = 0.22f)` → `Color.White.copy(alpha = 0.65f)`.
     * **Dark**: `Color.White.copy(alpha = 0.32f)` → `Color.White.copy(alpha = 0.06f)` → `Color.White.copy(alpha = 0.18f)`.
   * Thin top inner highlight strip (`height = 1.5.dp` gradient from `Color.White.copy(alpha = 0.55f)` Light / `0.18f` Dark to `Color.Transparent`).

5. **Layer 4 — Hybrid Neutral Crystal Active Pill + Icons (`zIndex = 2f`)**:

   * **Resting Pill**: Pure neutral silky frosted pill (`Color.White.copy(alpha = 0.74f)` → `0.52f` Light; `Color.White.copy(alpha = 0.20f)` → `0.10f` Dark), crisp white top edge, soft shadow. **Zero blue/purple tint.**
   * **Pressed / Dragging Pill**: Swells (`scale = 1.07f` + velocity-based `scaleX` stretch with `spring(dampingRatio = 0.74f, stiffness = 360f)`) and clears into a transparent glass droplet (`Color.White.copy(alpha = 0.26f)` → `0.08f` Light; `Color.White.copy(alpha = 0.10f)` → `0.03f` Dark) so the refracted backdrop shows straight through while dragging.
   * Active tab icon/label: `#0B0D12` (Light) / `#FFFFFF` (Dark), `scale(1.06f)`. Inactive: `#6C7383` (Light) / `#8A93A6` (Dark).

---

### 3. Verify `MonochromeSwitch` (Do Not Skip)

Confirm `MonochromeSwitch` in `MonochromeComponents.kt` also has the **Obsidian Black Liquid Drop Toggle**:

* **Light**: OFF `#CBD2DF`, ON `#111318`, thumb `#FFFFFF`.
* **Dark**: OFF `#1D2330`, ON `#3B465E` (with `1.dp` `Color.White.copy(alpha = 0.14f)` border), thumb `#FFFFFF`.
* Tap + horizontal drag with `spring(dampingRatio = 0.80f, stiffness = 460f)`.
* On press/drag: `1.26f` droplet swell, `BlendMode.Clear` knockout hole in offscreen track layer, resting `#FFFFFF` thumb fades out (`1f -> 0f`), specular clear rim fades in (`0f -> 1f`).

Do **not** modify `SlidingSegmentedControl.kt`. Also verify all Gradle imports (`rememberGraphicsLayer`, `drawLayer`, `LayoutCoordinates`, `RuntimeShader`, `RenderEffect`, `Shader`, `BlendMode`, `CompositingStrategy`) compile cleanly for `minSdk = 26` / `targetSdk = 36`.