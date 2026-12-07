# HyperPush v4.0.0 — Google AI Studio Prompt (Batch 1 of 2: Core Engine, Multi-Brand CN ROM, Demos 1, 2, 4 & 7)

> **Run Order**: Run **Batch 1** first and verify the GitHub Actions / Gradle build succeeds. Then run **Batch 2** for the Icon-Only Floating Dock (Demo 5) and Icon-First UI polish (Demo 6).
> **Modular / Easy-Remove Rule**: Every feature below is strictly tagged (`// [DEMO 1]`, `// [DEMO 2]`, `// [DEMO 4]`, `// [DEMO 7]`) and isolated in its own helper functions/classes so any individual feature can be removed cleanly later without breaking the rest of the app.

---

## Prompt to Paste into Google AI Studio

You are updating the existing Android Jetpack Compose project **HyperPush** (`applicationId = "com.hyperpush.app"`, Kotlin sources under `app/src/main/java/com/example/`).

### Strict Architecture & Safety Rules
1. **Do NOT break any existing working v4.0 engine features**: Keep IPv4-first `mtalk4.google.com:5228` + fallback ports `5229/5230/443`, `HeartbeatReceiver` single-`goAsync()` + WakeLock, `BootReceiver`, `PushNotificationListener` 3s WakeLock + `fullScreenIntent.send()`, `CallWakeReapplyWorker`, Auto Bucket-Drift Heal, async `AppDrawableIcon`, Style 1 Ceramic Sculpted UI (`#E6E9F0` light canvas, `DM Sans`, Pitch-OLED `#050507` `LIVE CONSOLE`), and zero emojis in UI.
2. **Modular Feature Isolation (Easy Revert)**: Tag every new block/file with `// [DEMO 1]`, `// [DEMO 2]`, `// [DEMO 4]`, or `// [DEMO 7]` and keep each feature's Shizuku command logic in its own dedicated method inside `PushEngineController.kt` (or its own file for the widget) so any feature can be removed in one clean edit if needed.
3. **Zero Emojis & Pure DM Sans**: Never use emojis anywhere in Compose UI, dialogs, or widget layouts. Use `DM Sans` everywhere (Monospace ONLY inside `LiveConsoleCard.kt`).
4. **Build Compatibility**: Must compile cleanly on **JDK 21 + Gradle 9.3.1** without adding unverified third-party dependencies.

---

### [DEMO 1] Lean Cleanup + Auto Multi-Brand China ROM Support

#### 1A. Home, Monitor & Settings Lean Cleanup
- **Home Hero Mode (`app/src/main/java/com/example/ui/screens/HomeScreen.kt`, `HyperPushViewModel.kt`, `SmartProfileManager.kt`)**:
  - Simplify the Hero Mode segmented selector from 3 pills (`Shizuku | Normal | Max (PK)`) to **2 crisp pills**: `Shizuku (Pro)` and `Normal`.
  - Remove `Max (PK)` / PowerKeeper aggressive mode references from the UI and ViewModel (keep legacy enum mapping safely falling back to `Shizuku` if a saved preference had `MAX`).
- **Monitor Screen Cleanup (`app/src/main/java/com/example/ui/screens/MonitorScreen.kt`)**:
  - **Remove** the `PowerKeeper Status` card completely.
  - **Remove** the `Locked Push` status row completely.
  - **Remove** the `Lock-Screen Wake Test (Test 10s)` card completely.
  - **CRITICAL**: Do **NOT** unregister or disable `PushNotificationListener` in `AndroidManifest.xml` or `HyperPushService.kt` — keep `PushNotificationListener` active silently in the background so `Call & Alarm Lock Wake` continues working reliably.
- **Settings Screen Cleanup (`app/src/main/java/com/example/ui/screens/SettingsScreen.kt`, `HyperPushPreferences.kt`)**:
  - Remove duplicate `Night Doze` and `Low-Battery Pause` rows from `Battery & Engine`. Keep them **ONLY** inside the `Heartbeat` section, and make tapping the `Night Doze` card open the start/end time picker dialog directly.
  - Remove deprecated `Wi-Fi Always-On` and redundant `RAM Killer Tuning` toggles from Settings UI.
  - Keep `System & Support` expanded by default and the first two groups (`Heartbeat & Engine`, `China to Global`) collapsed by default.

#### 1B. Auto Multi-Brand China ROM Detection & Adaptation
- Update `app/src/main/java/com/example/core/RomDetector.kt` to detect 5 ROM profiles automatically using `Build.MANUFACTURER`, system properties (`ro.miui.ui.version.name`, `ro.vivo.os.version`, `ro.build.version.oplusrom`, `ro.build.version.magic`), and installed OEM China store packages (`com.xiaomi.market`, `com.bbk.appstore`, `com.heytap.market`, `com.hihonor.appmarket`):
  1. `XIAOMI_HYPEROS_CN` (Xiaomi / Redmi / POCO China ROM)
  2. `VIVO_ORIGINOS_CN` (Vivo / iQOO OriginOS China ROM)
  3. `OPPO_COLOROS_CN` (Oppo / OnePlus / Realme ColorOS China ROM)
  4. `HONOR_MAGICOS_CN` (Honor MagicOS China ROM)
  5. `GLOBAL_ANDROID` (Global / AOSP / Pixel / Samsung / Global OEM ROM)
- Update `app/src/main/java/com/example/core/HyperOsIntentHelper.kt` so the 4 system shortcuts (`Autostart`, `Battery`, `Notifications`, `App Management`) dynamically resolve brand-appropriate intents with safe `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` / `Settings.ACTION_SETTINGS` fallbacks so no button ever crashes on any brand.
- Update `app/src/main/java/com/example/data/CnDebloaterRepository.kt` to filter and present the matching OEM China bloatware list automatically based on the detected `RomProfile` (Xiaomi CN, Vivo CN, Oppo/OnePlus/Realme CN, Honor CN).

---

### [DEMO 2] 120Hz App & Game Unlock (Inside `China to Global`)

- Add a `120Hz App & Game Unlock` toggle + per-app/game picker button (reusing `FeatureAppPickerSheet.kt`) inside the `China to Global` section of `SettingsScreen.kt`, backed by `HyperPushPreferences.kt` (`refreshUnlockEnabled`, `refreshUnlockPackages`).
- **Mandatory Transparent Confirmation Dialog**:
  - When the user toggles `120Hz App & Game Unlock` **ON**, do **not** apply immediately. First show a clean Ceramic/Obsidian confirmation dialog:
    - Title: `120Hz App & Game Unlock`
    - Body: `Unlocks system 120Hz refresh rate and Android Game Performance Mode via Shizuku. Note: Some games enforce server-side FPS caps for Chinese device models—bypassing those server-side caps requires Root.`
    - Buttons: `Cancel` and `Enable 120Hz`.
- **Shizuku Commands (`PushEngineController.kt`, tagged `// [DEMO 2]`)**:
  - When enabled & applied:
    ```bash
    settings put system peak_refresh_rate 120.0
    settings put system user_refresh_rate 120.0
    settings put system min_refresh_rate 120.0
    ```
    And for every selected package `$pkg`:
    ```bash
    cmd game mode performance $pkg
    device_config put game_overlay $pkg mode=2,fps=120:mode=3,fps=60
    ```
  - When toggled **OFF** (clean adaptive restore):
    ```bash
    settings delete system min_refresh_rate
    settings put system peak_refresh_rate 120.0
    settings put system user_refresh_rate 120.0
    ```
    And for every previously selected package `$pkg`:
    ```bash
    cmd game mode standard $pkg
    device_config delete game_overlay $pkg
    ```

---

### [DEMO 4] Silence Chinese Spam + Call & Alarm Lock Wake

#### 4A. Silence Chinese Spam (Zero Debloat Risk)
- Add a `Silence Chinese Spam` toggle inside `China to Global` (`SettingsScreen.kt` + `HyperPushPreferences.kt`).
- In `PushEngineController.kt` (tagged `// [DEMO 4]`), resolve the target OEM spam packages installed on the device based on `RomDetector`:
  - Xiaomi CN: `com.xiaomi.market`, `com.miui.systemAdSolution`, `com.android.browser`, `com.miui.analytics`
  - Vivo CN: `com.bbk.appstore`, `com.vivo.browser`
  - Oppo / OnePlus / Realme CN: `com.heytap.market`, `com.heytap.browser`
  - Honor CN: `com.hihonor.appmarket`, `com.hihonor.browser`
- On **ON**: run `cmd appops set $pkg POST_NOTIFICATION ignore` for each installed target package (never uninstall/disable, zero bootloop risk) and log count to `LIVE CONSOLE`.
- On **OFF**: restore `cmd appops set $pkg POST_NOTIFICATION allow` for each installed target package.

#### 4B. Upgrade `Incoming Call Wake` → `Call & Alarm Lock Wake`
- Rename the feature label in UI from `Incoming Call Wake` to `Call & Alarm Lock Wake`.
- In `app/src/main/java/com/example/service/PushNotificationListener.kt` (tagged `// [DEMO 4]`):
  - Extend the existing lock-screen wake trigger (3s `PARTIAL_WAKE_LOCK | ACQUIRE_CAUSES_WAKEUP` + `fullScreenIntent.send()`) so that in addition to incoming VoIP/messaging calls, it also wakes the screen for **Alarms**:
    - Match `notification.category == Notification.CATEGORY_ALARM` OR alarm packages (`com.google.android.deskclock`, `com.android.deskclock`, `com.miui.deskclock`) when the device screen is off / locked and the notification has a `fullScreenIntent` or high-priority alarm alert.
- In `app/src/main/java/com/example/service/CallWakeReapplyWorker.kt`:
  - Include `com.google.android.deskclock` (if installed) in the periodic `USE_FULL_SCREEN_INTENT` + standby bucket `EXEMPTED (5)` auto-heal pass.

---

### [DEMO 7] 4×1 Ceramic/Obsidian Home-Screen Widget + Fix Link Hijack

#### 7A. Fix Link Hijack (Inside `China to Global`)
- Add a `Fix Link Hijack` toggle inside `China to Global` (`SettingsScreen.kt` + `HyperPushPreferences.kt`).
- In `PushEngineController.kt` (tagged `// [DEMO 7]`):
  - Target installed CN browsers & CN app stores (`com.android.browser`, `com.xiaomi.market`, `com.bbk.appstore`, `com.vivo.browser`, `com.heytap.market`, `com.heytap.browser`, `com.hihonor.appmarket`, `com.hihonor.browser`).
  - On **ON**: run `pm set-app-links --package $pkg 0 all` so web links open in Chrome and app store links open in Google Play Store.
  - On **OFF**: restore `pm set-app-links --package $pkg 1 all`.

#### 7B. 4×1 Ceramic / Obsidian Home-Screen Widget
- Create `app/src/main/java/com/example/widget/HyperPushWidgetProvider.kt` (`AppWidgetProvider`, tagged `// [DEMO 7]`):
  - Create `app/src/main/res/xml/hyperpush_widget_info.xml` (`minWidth="250dp"`, `minHeight="56dp"`, `targetCellWidth="4"`, `targetCellHeight="1"`, `resizeMode="horizontal"`, `updatePeriodMillis="1800000"`).
  - Create `app/src/main/res/layout/widget_hyperpush_4x1.xml` using clean RemoteViews (no Compose Glance dependency needed):
    - Left: Live status dot (Emerald `#10B981` when active, Slate when idle) + `HyperPush` title + live subtitle showing `5228 • <ms>ms • <N> apps` (reading latest persisted values from `HyperPushPreferences`).
    - Right: 1-tap sculpted pill button labeled `Heal` (`ACTION_WIDGET_HEAL`) that triggers a lightweight background heal/probe via `BroadcastReceiver` / `WorkManager` and refreshes the widget immediately.
    - Tapping the left info area opens `MainActivity`.
  - Provide Ceramic Light (`res/drawable/widget_bg_ceramic.xml`, `#F4F6FA` with soft hairline border) and Obsidian Dark (`res/drawable-night/widget_bg_ceramic.xml`, `#12151C` with subtle border) drawables plus matching `values/colors.xml` and `values-night/colors.xml` text tokens.
  - Register `HyperPushWidgetProvider` in `AndroidManifest.xml` with `APPWIDGET_UPDATE` and `com.hyperpush.app.ACTION_WIDGET_HEAL`.
  - Call `HyperPushWidgetProvider.requestUpdate(context)` whenever a heartbeat probe or protected-app count updates in `HeartbeatReceiver` or `HyperPushViewModel`.

---

### Final Verification Before Finishing Batch 1
- Ensure `app/build.gradle.kts` keeps `versionName = "4.0.0"` and increments `versionCode` by 1.
- Confirm zero unresolved imports, zero unused `Max (PK)` / `Locked Push` / `Test 10s` references, and clean compilation on JDK 21 + Gradle 9.3.1.
