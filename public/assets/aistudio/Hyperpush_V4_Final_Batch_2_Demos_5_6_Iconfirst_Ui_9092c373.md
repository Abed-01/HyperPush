# HyperPush v4.0.0 — Google AI Studio Prompt (Batch 2 of 2: Demo 5 Icon-Only Dock + Demo 6 Icon-First UI)

> **Run Order**: Run **Batch 2** right after **Batch 1** compiles cleanly.
> **Modular / Easy-Remove Rule**: This batch is **100% UI/visual** (zero engine changes) and split cleanly into **Part A (Demo 5 — Locked)** and **Part B (Demo 6 — Testing)**. Every Demo 6 change is tagged `// [DEMO 6]` so if you don't like any icon-first layout change after testing on your Xiaomi 13, we can revert it cleanly in 1 shot while keeping Demo 5 and all Batch 1 engine features intact.

---

## Prompt to Paste into Google AI Studio

You are applying the final **v4.0.0 Ceramic Icon-First UI polish** to the existing Android Jetpack Compose project **HyperPush** (`app/src/main/java/com/example/ui/`).

### Strict Visual Guardrails
1. **Zero Engine Changes**: Do NOT modify Shizuku commands, `HeartbeatReceiver`, `PushNotificationListener`, `PushEngineController`, `RomDetector`, or `HyperPushWidgetProvider`.
2. **Preserve Style 1 Ceramic Sculpted**: Keep `#E6E9F0` Light canvas / `#0B0D12` Dark canvas, tight `11.dp / 8.dp` cached `drawWithCache` dual-layer pillow shadows (`SculptedModifiers.kt`), `DM Sans` typography everywhere (Monospace ONLY in `LiveConsoleCard.kt`), Pitch-OLED `#050507` `LIVE CONSOLE`, and **ZERO emojis**.
3. **No Haze / No Liquid Glass**: Keep the floating dock solid Ceramic White / Obsidian Black with sculpted multi-layer elevation shadows.
4. **Profile Bar Rule (Strict)**: The Profile selector (`Daily | Ultra | Eco | Custom`) must remain **PURE TEXT ONLY — NO icons inside Profile pills**.
5. **Modular Tagging**: Tag all Demo 5 changes with `// [DEMO 5]` and all Demo 6 changes with `// [DEMO 6]` so Demo 6 can be adjusted or reverted independently.

---

### Part A — [DEMO 5] `I1` Icon-Only Ceramic Pill Floating Dock (LOCKED)

Update the floating bottom navigation dock (`app/src/main/java/com/example/MainActivity.kt` and `app/src/main/java/com/example/ui/components/MonochromeComponents.kt`):
- **Compact Pill Geometry**:
  - Center the floating dock horizontally above the navigation bar insets with `width(186.dp)` and `height(58.dp)`, `RoundedCornerShape(29.dp)`.
  - Solid Ceramic White (`#F7F9FC`) surface in Light mode, solid Obsidian (`#141821`) surface in Dark mode, with a subtle `1.dp` hairline rim and a **3-layer levitating shadow** rendered via `drawWithCache` (zero blur lag, zero flicker).
- **Icon-Only Tabs (ZERO Text Labels)**:
  - 3 evenly spaced `44.dp` circular tap targets containing `20.dp` chunky soft-rounded icons from `HyperIcons.kt`:
    1. Home (`NavHome`)
    2. Apps Guard (`NavApps` — `2×2` soft squircle grid)
    3. Monitor (`NavMonitor` — 3-bar pulse/signal)
  - Remove all text labels beneath or beside the dock icons (keep `contentDescription` for accessibility).
- **Gliding Solid Circle Indicator + Drag Gesture**:
  - Active tab indicator is a solid `#0F1117` circle (`44.dp`) in Light mode and solid `#F5F7FA` circle (`44.dp`) in Dark mode, with inverted icon tint (`#FFFFFF` in Light / `#0B0D12` in Dark) and muted inactive tint (`#6B7280` / `#8A93A5`).
  - Animate indicator translation with light bouncy physics: `spring(dampingRatio = 0.66f, stiffness = 280f)`.
  - Support both **tap** and **horizontal drag** across the pill to glide smoothly between tabs with subtle haptic feedback (`HapticFeedbackType.TextHandleMove`).

---

### Part B — [DEMO 6] Less-Text, Icon-First Premium UI (TESTING — Modular)

#### B1. Bold Rounded Premium Icon Stroke Standard (`app/src/main/java/com/example/ui/components/HyperIcons.kt`)
- Standardize all custom vector icons (Dock icons, Home quick-action icons, Monitor `2×2` shortcut icons, and Settings row icons) to:
  - `StrokeCap.Round` and `StrokeJoin.Round`
  - Bold, confident stroke weight (`2.4f`–`2.6f` on a `24x24` viewport) with generous corner radii so every icon looks cohesive, tactile, and premium at `18.dp–22.dp`.

#### B2. Home Screen Cleanup (`app/src/main/java/com/example/ui/screens/HomeScreen.kt`)
- **Clean Header**: Show `HyperPush` alongside a compact sculpted ROM badge chip (`CN` / `HyperOS` / `OriginOS` / `ColorOS` / `MagicOS` / `Global`). Remove the long descriptive subtitle beneath the title.
- **Profile Bar**: Keep `Daily | Ultra | Eco | Custom` as **pure text pills with ZERO icons**.
- **Protected Apps Card**: Keep the protected count and app icon preview strip, and replace verbose right-side action text (e.g., `"Manage Apps"`) with a clean `34.dp` circular sculpted `→` icon button (`ArrowRight`).

#### B3. Apps Guard Streamlining (`app/src/main/java/com/example/ui/screens/AppsGuardScreen.kt`)
- Hide long package names (e.g., `com.whatsapp`, `org.telegram.messenger`) from the visible app rows so each app row is a crisp single-line card (App Icon + App Name + status dot/toggle).
- **Keep package-name matching active** inside the search query filter so power users can still search by package name if needed.

#### B4. Monitor Screen Icon-First Upgrades (`app/src/main/java/com/example/ui/screens/MonitorScreen.kt`)
- **Compact Refresh Icon Button**: Replace verbose `"Refresh"` / `"Probe Now"` text button in the status header with a crisp `36.dp` circular sculpted `↻` refresh icon button (with smooth 360° spin animation while probing).
- **`2×2` Sculpted Icon-Tile Shortcuts Grid**: Replace the stacked vertical list of system shortcut rows with a balanced **`2×2` Ceramic Sculpted Icon-Tile Grid**:
  - Each tile is a tactile sculpted card with a centered bold rounded `22.dp` icon inside a soft circular well + a crisp 1–2 word label underneath:
    1. `Autostart`
    2. `Battery`
    3. `Alerts`
    4. `Apps`
  - Each tile invokes the brand-aware shortcut from `HyperOsIntentHelper.kt`.

#### B5. Single-Line Icon-Led Settings Rows (`app/src/main/java/com/example/ui/screens/SettingsScreen.kt`)
- Streamline Settings toggle/action rows inside `Heartbeat & Engine`, `China to Global`, and `System & Support` into crisp, single-line icon-led rows:
  - Left: `34.dp` soft rounded icon badge with bold `2.6f` rounded-cap icon.
  - Center: concise 2–4 word title (and compact status pill like `120Hz` or `23:00–07:00` only when active), removing long multi-line subtitles.
  - Right: iOS Jelly toggle switch or compact `›` chevron.
- Keep all dialogs/bottom sheets (`Night Doze` time picker, `120Hz` confirmation popup + app picker, `CN Debloater` sheet, `Update` dialog) intact when tapped.

---

### Final Verification Before Finishing Batch 2
- Verify the Floating Dock has **zero text labels**, smooth drag + spring glide, and zero clipping over bottom content (`navigationBarsPadding` + bottom list spacer).
- Verify the Profile bar has **zero icons** (pure text only).
- Verify clean compilation on JDK 21 + Gradle 9.3.1 with zero warnings or broken references.
