# HyperPush v4.0.0 — Final Bug-Fix, Hardening & UI Polish Prompt (Google AI Studio)

> **Single-Pass Prompt**: Paste this entire prompt into Google AI Studio on top of your current repo (`HyperPush-main`). It fixes every crash, engine gap, GitHub Actions version mismatch, and UI regression in one clean pass while keeping **Apps Guard**, **Home Hero Start Display**, and **LIVE CONSOLE** untouched.

---

## Prompt to Paste into Google AI Studio

You are applying a targeted **Bug-Fix, Engine Hardening & UI Polish** update to the existing Android Jetpack Compose project **HyperPush** (`applicationId = "com.hyperpush.app"`, Kotlin sources under `app/src/main/java/com/example/`).

### Strict Guardrails
1. **Do NOT alter working sections**: Keep `AppsGuardScreen.kt` (approved less-text layout), Home Hero Start Display (`PowerCoreOrb`, `Shizuku (Pro) | Normal`, pure-text `Daily | Ultra | Eco | Custom`), and Pitch-OLED `#050507` `LiveConsoleCard.kt` **completely untouched**.
2. **Design System**: Preserve Style 1 Ceramic Sculpted (`#E6E9F0` Light / `#0B0D12` Dark, cached `drawWithCache` shadows, pure `DM Sans` typography, Monospace ONLY in `LIVE CONSOLE`, **ZERO emojis**).
3. **Build Target**: Must compile cleanly on **JDK 21 + Gradle 9.3.1**.

---

## PART 1 — Critical Crash & Engine Reliability Fixes

### 1A. Fix Fatal Crash When Toggling Heartbeat ON (`AndroidManifest.xml` + `HyperPushService.kt`)
- **Root Cause**: `AndroidManifest.xml` declares `HyperPushService` as `foregroundServiceType="dataSync"`, while `HyperPushService.kt` calls `ServiceCompat.startForeground(..., ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)`, causing `SecurityException` → `stopSelf()` without `startForeground()` → `ForegroundServiceDidNotStartInTimeException` crash on Android 14–16.
- **Fix in `app/src/main/AndroidManifest.xml`**:
  - Add permission: `<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />`
  - Update `<service android:name=".service.HyperPushService" ...>` to `android:foregroundServiceType="specialUse"` and add inside `<service>`:
    ```xml
    <property
        android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
        android:value="FCM keep-alive and Wi-Fi/Cellular network handover watchdog" />
    ```
- **Fix in `app/src/main/java/com/example/service/HyperPushService.kt`**:
  - Keep `ServiceCompat.startForeground(this, NOTIFICATION_ID_KEEPALIVE, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)` on API 34+ (now matching the manifest cleanly with zero 6-hour `dataSync` timeout).
  - Override `onTimeout(startId: Int, fgsType: Int)` defensively to call `stopForegroundCompat()` and `stopSelf()`.

### 1B. Fix Double Heartbeat Alarm + Broken Night Doze Cancel
- **Root Cause**: `HeartbeatReceiver.onReceive()` schedules BOTH `HeartbeatReceiver.scheduleNextHeartbeat()` (`REQUEST_CODE = 4204`) AND `HyperPushService.scheduleNextHeartbeatAlarm()` (`REQUEST_CODE = 3001`), firing every heartbeat twice and breaking Night Doze pause.
- **Fix**:
  - Consolidate all heartbeat alarm scheduling exclusively to **`HeartbeatReceiver.scheduleNextHeartbeat(context)`** and **`HeartbeatReceiver.cancelNextHeartbeat(context)`**.
  - Remove the duplicate `HyperPushService.scheduleNextHeartbeatAlarm(appContext)` call from `HeartbeatReceiver.kt` (line 57), `HyperPushService.kt` (line 93), and `PushEngineController.kt` (line 303).
  - In `SleepScheduleReceiver.kt` (`ACTION_SLEEP_START`), call **`HeartbeatReceiver.cancelNextHeartbeat(appContext)`** so Night Doze cleanly pauses the heartbeat alarm.

### 1C. Fix Post-Reboot Heartbeat on Android 15/16 (`BootReceiver.kt`)
- In `app/src/main/java/com/example/service/BootReceiver.kt`:
  - When `prefs.isEngineActive() && (mode == PushMode.NORMAL || heartbeatEnabled)`, call **`HeartbeatReceiver.scheduleNextHeartbeat(appContext)`** directly (do not rely solely on `HyperPushService.start(appContext)`, because Android 15+ / `targetSdk = 36` restricts FGS starts from `BOOT_COMPLETED`).

---

## PART 2 — Feature Accuracy, Shizuku Commands, Widget & Build Fixes

### 2A. Add Missing OEM Packages to `<queries>` (`AndroidManifest.xml`)
- Add these packages inside `<queries>` in `app/src/main/AndroidManifest.xml` so `RomDetector.isPackageInstalled()` works accurately on Android 11–16 for `Silence Chinese Spam` and `Fix Link Hijack`:
  - `com.miui.systemAdSolution`
  - `com.miui.analytics`
  - `com.android.browser`
  - `com.vivo.browser`
  - `com.heytap.browser`
  - `com.hihonor.browser`

### 2B. Complete `Fix Link Hijack` Shizuku Commands (`PushEngineController.kt`)
- In `PushEngineController.applyFixLinkHijack(enabled: Boolean)`:
  - When `enabled == true`, execute all three commands per installed CN browser/store package `$pkg`:
    ```bash
    pm set-app-links-allowed --user 0 --package $pkg false
    pm set-app-links-user-selection --user 0 --package $pkg false all
    pm set-app-links --package $pkg 0 all
    ```
  - When `enabled == false`, restore cleanly:
    ```bash
    pm set-app-links-allowed --user 0 --package $pkg true
    pm set-app-links-user-selection --user 0 --package $pkg true all
    pm set-app-links --package $pkg 1 all
    ```

### 2C. Harden `120Hz App & Game Unlock` (`PushEngineController.kt`)
- In `PushEngineController.applyRefreshUnlock120Hz(...)`:
  - Use integer `120` instead of `120.0` (`settings put system peak_refresh_rate 120`, `user_refresh_rate 120`, `min_refresh_rate 120`).
  - Check real command exit codes (`res.success`) and count only apps where `cmd game mode performance $pkg` or `device_config put game_overlay` actually succeeded instead of reporting fake success counts.

### 2D. Fix `Call & Alarm Wake` False Screen-Wake (`PushNotificationListener.kt`)
- In `app/src/main/java/com/example/service/PushNotificationListener.kt` (line 53–54):
  - Remove the deprecated `notif.priority >= Notification.PRIORITY_HIGH` condition so silent `"Upcoming alarm"` reminders from Google Clock do NOT wake the lock screen.
  - Trigger alarm wake strictly when:
    ```kotlin
    val isAlarmAlert = notif.category == Notification.CATEGORY_ALARM ||
        (isAlarmPackage && notif.fullScreenIntent != null)
    ```

### 2E. Fix `4×1 Widget` Broadcast ANR & Launcher Font Safety (`HyperPushWidgetProvider.kt` + `widget_hyperpush_4x1.xml`)
- In `HyperPushWidgetProvider.kt` (`ACTION_WIDGET_HEAL`):
  - Wrap the `goAsync()` coroutine work in `withTimeoutOrNull(7_000L) { ... }` and run ONLY the fast `HeartbeatReceiver.probeMtglSocketNow()` + `ShizukuShellExecutor.healDriftedProtectedApps()` (remove the slow `PushEngineController.reapplyAllAfterBootOrToggle()` call from the BroadcastReceiver to prevent 10s Broadcast ANRs).
- In `app/src/main/res/layout/widget_hyperpush_4x1.xml`:
  - Replace `android:fontFamily="@font/dm_sans"` with `android:fontFamily="sans-serif-medium"` (title & Heal button) and `android:fontFamily="sans-serif"` (subtitle) so MIUI/HyperOS launchers never fail to inflate RemoteViews.

### 2F. Fix GitHub Actions Version Override (`.github/workflows/build.yml`)
- Update `.github/workflows/build.yml` (lines 56, 60, 83, 84, 89) from `3.0.${{ github.run_number }}` to **`4.0.${{ github.run_number }}`** and pass `-PappVersionCode=$((400 + ${{ github.run_number }}))` so Settings displays `v4.0.x` instead of `v3.0.64` and stays strictly above local `versionCode = 401`.

---

## PART 3 — Verified UI & Animation Fixes

### 3A. Home → Restore 7 Chunky Animated FCM Pulse Bars + Window-Switch Animations
- In `app/src/main/java/com/example/data/HyperPushPreferences.kt`:
  - Update `getRecentPulseCycles()` fallback from `List(16)` to **`List(7)`** and `recordTelemetryCycle()` from `takeLast(24)` to **`takeLast(7)`** (matching `"Last 7 cycles"`).
- In `app/src/main/java/com/example/ui/screens/HomeScreen.kt`:
  - Slice `val displayBars = fcmBars.takeLast(7)` inside `BentoMetricsRow` and render **7 thick, chunky rounded bars** (`barWidth = (slotWidth * 0.56f).coerceAtMost(14.dp.toPx())`).
  - Ensure both the **FCM Pulse staggered bar wave** and the **Guard circle ring sweep** replay cleanly whenever the user switches back to the Home tab.

### 3B. Floating Dock → Restore Icon + Text Labels (`Home`, `Apps`, `Monitor`)
- Revert the icon-only dock (Demo 5) in `MainActivity.kt` / `MonochromeComponents.kt` back to the sculpted Ceramic White / Obsidian Black floating dock **with both chunky soft-rounded icon AND crisp text label (`Home`, `Apps`, `Monitor`)** inside the gliding solid black (Light) / white (Dark) active capsule with bouncy `spring(dampingRatio = 0.66f, stiffness = 280f)` and horizontal drag support.

### 3C. Monitor → Replace `2×2` Empty Shortcut Boxes with Clean Brand-Aware Shortcuts Card
- In `app/src/main/java/com/example/ui/screens/MonitorScreen.kt`:
  - Keep the circular `↻` refresh button on `Push Stack Health` and `Weekly Delivery` intact.
  - Replace the 4 oversized `2×2` shortcut tiles at the bottom with **one sculpted brand-aware Shortcuts card** (header `HyperOS Shortcuts` / `OriginOS Shortcuts` / `ColorOS Shortcuts` / `MagicOS Shortcuts` / `System Shortcuts` with ROM badge) containing 4 clean rows with short 1-line descriptions (`maxLines = 1`, `TextOverflow.Ellipsis`) and subtle right chevrons:
    1. `Background Autostart` — `Allow auto-launch after reboot`
    2. `Battery Optimization` — `Set apps to No Restrictions`
    3. `Notification Access` — `Required for Call & Alarm Wake`
    4. `Default Apps` — `Set Chrome & Gboard defaults`

### 3D. Settings → Sculpted 2-Tab `Controls | Heartbeat`, 4 Collapsible Cards, Short 1-Line Descriptions & Clean Heartbeat Dial
- In `app/src/main/java/com/example/ui/screens/SettingsScreen.kt`:
  - **Header**: Left circular back button, right-aligned `Settings` title + `HyperPush v${BuildConfig.VERSION_NAME}` subtitle.
  - **2-Tab Sculpted Pill**: Replace the flat boxy `SettingsSubTabSwitcher` with the sculpted rounded **`SlidingSegmentedControl`** (`Controls | Heartbeat`, **pure text, NO tab icons**, smooth bouncy gliding capsule).
  - **4 Collapsible Accordion Cards inside `Controls`** (top 3 `initiallyExpanded = false`, `System & Support` `initiallyExpanded = true`):
    1. **`China ROM Fixes`** *(collapsed by default, 6 items)*: `CN Bloat Cleaner`, `Silence Chinese Spam`, `Fix Link Hijack`, `Call & Alarm Wake`, `120Hz Unlock`, `Prevent App Freeze`
    2. **`Google & Sync Tools`** *(collapsed by default, 5 items)*: `Download Guard`, `On-Demand Contacts` (with `↻` sync button), `Photos & Drive Sync`, `Gboard in Passwords`, `SMS OTP Auto-Fill`
    3. **`Battery & Engine`** *(collapsed by default, 5 items)*: `Auto-Reapply`, `FCM Stack Lock`, `Doze Level` (`Deep | All`), `App Standby Off`, `Phantom Killer`
    4. **`System & Support`** *(expanded by default)*: `Dark Theme`, `Config Backup` (`Export | Import`), `Check for Updates`, `Support Channel`, `Discussion Group`
  - **Short 1-Line Descriptions & Clean Rows**: Restore a concise 1-line description (`maxLines = 1`, `TextOverflow.Ellipsis`, 3–6 words) beneath every setting title. Keep row spacing balanced so titles like `On-Demand Contacts` never clip or wrap awkwardly.
- In `app/src/main/java/com/example/ui/components/HeartbeatDialPanel.kt` & `HyperPushPreferences.kt`:
  - Set `MIN_HEARTBEAT_INTERVAL_MINUTES = 4` (range `4m`–`16m`, matching the dial markers and battery safety).
  - Polish the 31-tick borderless 360° Heartbeat orb so the center orb pops cleanly in both Ceramic Light and Obsidian Dark with smooth odometer digit roll, clean `Automatic` button (remove generic sparkle icon), and clean `Night Doze` + `Low Pause` cards.
