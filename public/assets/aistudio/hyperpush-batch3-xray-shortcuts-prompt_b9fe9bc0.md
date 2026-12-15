# HyperPush — Batch 3 (Final): Per-App 1-Second X-Ray Sheet, Icon Shortcuts & QS Tile Polish

Implement **only** the 3 ergonomics and diagnostics features below, matching the **Style 1 — Ceramic Sculpted** Light/Dark design (`DM Sans` typography, **zero emojis** anywhere in the UI). Do **not** alter `SlidingSegmentedControl.kt` or `SculptedModifiers.kt`.

---

## 1. Per-App 1-Second X-Ray Sheet (`AppsGuardScreen.kt`, `HyperPushViewModel.kt`, `ShizukuShellExecutor.kt`)

* In `app/src/main/java/com/example/ui/screens/AppsGuardScreen.kt`:
  * Keep normal tap on `AppGuardRowCard` toggling protection as before, and add **long-press (`combinedClickable` `onLongClick`)** on every `AppGuardRowCard` (plus a compact subtle info/inspect icon on protected rows) to open a **Per-App 1-Second X-Ray `ModalBottomSheet`** styled in Ceramic Sculpted Light/Dark.
* When opened for a package (`pkg` + `userId`), run a fast parallel `Dispatchers.IO` check in `HyperPushViewModel` and display 4 live rows with status badges (`Exempt`/`ACTIVE`/`allow`/`Allowed` in emerald, drifted/restricted states in amber/red):
  1. **Doze Whitelist**: check `dumpsys deviceidle whitelist` / `PowerManager.isIgnoringBatteryOptimizations(pkg)`.
  2. **Standby Bucket**: query `am get-standby-bucket --user <userId> <pkg>`.
  3. **Background AppOp (`RUN_ANY_IN_BACKGROUND`)**: query `cmd appops get --user <userId> <pkg> RUN_ANY_IN_BACKGROUND`.
  4. **Data Saver Bypass**: check `cmd netpolicy list restrict-background-whitelist` for the package's UID.
* Bottom action buttons inside the X-Ray sheet:
  * **`Fix Now`** (primary sculpted pill): runs full protection + Data Saver bypass + hibernation shield for that package on `Dispatchers.IO`, then re-runs the X-Ray check to show green `All Clear`.
  * **`Copy Debug Info`** (secondary pill): copies a clean single-block summary (Device model, HyperOS/Android version, Shizuku state, Package, and the 4 X-Ray values) to `LocalClipboardManager` for `@hyperpush_support_chat`, briefly showing `Copied`.

---

## 2. App Icon Long-Press Shortcuts (`res/xml/shortcuts.xml`, `AndroidManifest.xml`, `MainActivity.kt`)

* Create `app/src/main/res/xml/shortcuts.xml` and register `<meta-data android:name="android.app.shortcuts" android:resource="@xml/shortcuts" />` inside `.MainActivity` in `AndroidManifest.xml`.
* Define 3 static launcher shortcuts (clean vector icons, **zero emojis**):
  1. **`Toggle Heartbeat`** (`action = "com.hyperpush.app.SHORTCUT_TOGGLE_HEARTBEAT"`): toggles Heartbeat / Engine active state immediately and shows a brief confirmation or opens Home cleanly.
  2. **`Force Pulse Now`** (`action = "com.hyperpush.app.SHORTCUT_FORCE_PULSE"`): opens `MainActivity` on `Home` and triggers `checkFcmPortReachability()` / `probeMtglSocketNow` immediately.
  3. **`Live Console`** (`action = "com.hyperpush.app.SHORTCUT_LIVE_CONSOLE"`): opens `MainActivity` directly on `Home` and scrolls smoothly to `LIVE CONSOLE`.
* Handle all 3 shortcut actions in `MainActivity.onCreate()` and `onNewIntent()`.

---

## 3. Quick Settings Tile State Polish (`HyperPushTileService.kt`)

* Update `app/src/main/java/com/example/service/HyperPushTileService.kt` so `onStartListening()` reflects the new Batch 2 auto-pause states accurately on HyperOS Control Center:
  * Subtitle (`qsTile.subtitle` on API 29+): show **`Thermal Pause`**, **`DND Pause`**, **`Low Battery`**, **`Sleep`**, **`Active`**, or **`Paused`**.
  * Tile state: `Tile.STATE_ACTIVE` when engine is actively running, `Tile.STATE_INACTIVE` when paused or stopped.