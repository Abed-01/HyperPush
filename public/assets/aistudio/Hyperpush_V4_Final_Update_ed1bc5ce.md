You are applying the final cleanup, battery-hardening, and UI motion polish update to the existing Android Jetpack Compose project **HyperPush** (`applicationId = "com.hyperpush.app"`, Kotlin sources under `app/src/main/java/com/example/`).

### Strict Guardrails
1. **Do NOT touch `SlidingSegmentedControl.kt`**: Preserve the exact existing bouncy overshoot spring animation on all segmented pills untouched.
2. **Do NOT alter working screens**: Keep the Floating Dock (icon + text), Home Hero Start Display (`PowerCoreOrb`), 7-bar FCM Pulse, Apps Guard, Monitor Shortcuts, and Pitch-OLED `#050507` `LiveConsoleCard.kt` completely untouched.
3. **Design & Build Standards**: Pure `DM Sans` typography everywhere (Monospace ONLY in `LIVE CONSOLE`), ZERO emojis in UI, and clean compilation on **JDK 21 + Gradle 9.3.1**.

---

### 1. Cleanly Remove `120Hz Unlock` (`[DEMO 2]`)
Remove all code, UI, and preferences for `120Hz App & Game Unlock` cleanly so there are zero unused references and zero red `SecurityException` console logs:
- **`app/src/main/java/com/example/ui/screens/SettingsScreen.kt`**: Remove the `120Hz Unlock` row from `China ROM Fixes`, remove `showRefreshUnlockConfirmDialog` state and its confirmation dialog, and remove the `onRefreshUnlockChange` parameter.
- **`app/src/main/java/com/example/MainActivity.kt`**: Remove `onRefreshUnlockChange` wiring to `SettingsScreen`.
- **`app/src/main/java/com/example/ui/components/FeatureAppPickerSheet.kt`**: Remove `FeaturePickerType.REFRESH_UNLOCK_120HZ` and all `when` branches referencing it.
- **`app/src/main/java/com/example/ui/HyperPushViewModel.kt`**: Remove `refreshUnlockEnabled`, `refreshUnlockApps`, `setRefreshUnlockEnabled(...)`, and `FeaturePickerType.REFRESH_UNLOCK_120HZ` branches in `saveFeatureAppSelection(...)` and `importBackupJson(...)`.
- **`app/src/main/java/com/example/core/PushEngineController.kt`**: Remove `applyRefreshUnlock120Hz(...)` and its call in `autoReapplyOnShizukuStart()`.
- **`app/src/main/java/com/example/data/HyperPushPreferences.kt`**: Remove `isRefreshUnlockEnabled`, `setRefreshUnlockEnabled`, `getRefreshUnlockApps`, `setRefreshUnlockApps`, and their unused JSON backup keys.
- **`app/src/main/res/values/strings.xml`**: Remove unused `120Hz` string resources.

---

### 2. Add Silent Smart Offline Guard (Zero UI Clutter)
Prevent WakeLock/socket drain while the device is offline, and auto-reconnect FCM immediately when internet returns:
- **`app/src/main/java/com/example/service/HeartbeatReceiver.kt`**:
  - Add companion helper:
    ```kotlin
    fun isDeviceOnline(context: Context): Boolean {
        val cm = context.getSystemService(android.net.ConnectivityManager::class.java) ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = runCatching { cm.getNetworkCapabilities(active) }.getOrNull() ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
    ```
  - In `onReceive()`, after `scheduleNextHeartbeat(appContext)` and **before** calling `goAsync()` or acquiring `PowerManager.PARTIAL_WAKE_LOCK`, add:
    ```kotlin
    if (!isDeviceOnline(appContext)) return
    ```
- **`app/src/main/java/com/example/service/HyperPushService.kt`**:
  - Add `@Volatile private var wasOffline: Boolean = false`.
  - In `handoverNetworkCallback`, override `onLost(network: Network)`:
    ```kotlin
    override fun onLost(network: Network) {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val activeCaps = cm.activeNetwork?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
        if (activeCaps == null || !activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            wasOffline = true
            lastTransport = null
        }
    }
    ```
  - In `handleNetworkTransportChange(caps: NetworkCapabilities)`:
    - When `wasOffline` is `true` and `current != null`:
      - Set `wasOffline = false` and `lastTransport = current`.
      - If `prefs.isEngineActive()` and not in Night Doze / Low-Battery pause:
        - If `prefs.getPushMode() == PushMode.NORMAL || prefs.isHeartbeatPing4m()`, call `HeartbeatReceiver.scheduleNextHeartbeat(applicationContext)`.
        - Cancel any pending `handoverHealJob` and launch a debounced (`HANDOVER_HEAL_DELAY_MS = 2_000L`) call to `HeartbeatReceiver.runSmart5228Watchdog(context = applicationContext, handoverDetail = "Online-Resume")`.

---

### 3. Add Optional `Idle Scan Guard` Toggle (Default `false`, Inside `Battery & Engine`)
- **`app/src/main/java/com/example/data/HyperPushPreferences.kt`**:
  - Add `KEY_IDLE_SCAN_GUARD = "idle_scan_guard_enabled"` with `isIdleScanGuardEnabled(): Boolean` (default `false`) and `setIdleScanGuardEnabled(enabled: Boolean)`. Include it in `exportBackupJson()` and `importBackupJson()`.
- **`app/src/main/java/com/example/core/PushEngineController.kt`**:
  - Add method:
    ```kotlin
    suspend fun applyIdleScanGuardToggle(enabled: Boolean): EngineActionResult =
        withContext(Dispatchers.IO) {
            if (!ShizukuShellExecutor.isShizukuReady()) {
                return@withContext EngineActionResult(
                    success = false,
                    summary = "Shizuku not linked • Cannot update Idle Scan Guard",
                    dozeStatusLabel = preferences.getDozeStatusLabel()
                )
            }
            val value = if (enabled) "0" else "1"
            val wifiRes = ShizukuShellExecutor.exec("settings put global wifi_scan_always_enabled $value", preferences)
            val bleRes = ShizukuShellExecutor.exec("settings put global ble_scan_always_enabled $value", preferences)
            val ok = wifiRes.success || bleRes.success
            EngineActionResult(
                success = ok,
                summary = if (enabled) "Idle Scan Guard enabled (Wi-Fi & BLE background scans off)" else "Idle Scan Guard restored to default",
                dozeStatusLabel = refreshDozeStatusIfLinked()
            )
        }
    ```
  - Also re-apply `applyIdleScanGuardToggle(true)` inside `autoReapplyOnShizukuStart()` when `preferences.isIdleScanGuardEnabled()` is `true`.
- **`app/src/main/java/com/example/ui/HyperPushViewModel.kt`**:
  - Add `val idleScanGuardEnabled: Boolean = false` to `HyperPushUiState`, initialize from `preferences.isIdleScanGuardEnabled()`, sync in `importBackupJson(...)`, and add `fun setIdleScanGuardEnabled(enabled: Boolean)` invoking `engineController.applyIdleScanGuardToggle(enabled)`.
- **`app/src/main/java/com/example/ui/screens/SettingsScreen.kt` & `MainActivity.kt`**:
  - Wire `onIdleScanGuardChange` and add a clean toggle row inside the **`Battery & Engine`** collapsible card:
    - Title: `Idle Scan Guard`
    - 1-line description (`maxLines = 1`, `TextOverflow.Ellipsis`): `Stop background Wi-Fi & BLE scans`
    - Toggle bound to `uiState.idleScanGuardEnabled`.

---

### 4. Upgrade Heartbeat Dial to `Hero Twin` Design (`HeartbeatDialPanel.kt`)
Update `PrecisionTickDial` inside `app/src/main/java/com/example/ui/components/HeartbeatDialPanel.kt`:
- **Remove the outer gray recessed circle**: Delete the `drawCircle(color = recessedDialSurface, ...)` call behind the 31 ticks so the precision ticks sit directly on the clean Ceramic Light / Obsidian Dark card canvas.
- **Thicker Precision Arc + Emerald Tip Dot**:
  - Increase inner track & active arc stroke width to `5.5.dp` (`StrokeCap.Round`), and major/minor tick strokes to `2.6.dp` / `1.5.dp`.
  - Draw the active thumb knob at `8.5.dp` outer radius (`colors.primaryText` when `heartbeatEnabled`, muted track when disabled) with a `3.5.dp` inner dot in Emerald (`Color(0xFF10B981)`) when `heartbeatEnabled` is true.
  - Dim active ticks/arc smoothly when `heartbeatEnabled` is `false`.
- **Obsidian `Hero Twin` Center Core Orb (`112.dp`)**:
  - Style the center `112.dp` circular orb to mirror the Home Hero:
    - Light mode: solid Obsidian `#0D0F14` fill with crisp `#FFFFFF` text and soft ambient halo ring (`#111318` at `5%` alpha).
    - Dark mode: solid Ceramic White `#F4F6FA` fill with crisp `#0B0D12` text and subtle halo ring (`#FFFFFF` at `6%` alpha).
  - Add a slow-rotating (`infiniteRepeatable(tween(7000, easing = LinearEasing))`) `1.8.dp` dual-arc Emerald (`#10B981` at `75%` and `35%` alpha) micro-ring orbiting `9.dp` outside the `112.dp` core orb when `heartbeatEnabled` is `true`.
  - Keep the smooth odometer digit roll (`4m`–`16m`), and show a `6.dp` Emerald live status dot beside the profile label (`Fast Push` / `Balanced` / `Eco Saver`).
  - Place the `4m` and `16m` range labels neatly below the arc endpoints without colliding with the ticks.

---

### 5. Implement `0ms-Delay True Parallax Deck` Window Switch & Fix Square Shadow Clipping
Eliminate square-clipped outer shadows during transitions and apply a zero-delay, 120fps spatial parallax transition across main tabs (`Home ↔ Apps ↔ Monitor`) and Settings sub-tabs (`Controls ↔ Heartbeat`):
- **Fix Square Shadow Clipping (`SculptedModifiers.kt`, `SettingsScreen.kt`, `MainActivity.kt`)**:
  - Never wrap sculpted shadow cards in `graphicsLayer { alpha = ... }` (`alpha < 1f` forces a rectangular offscreen `SaveLayer` that clips `drawWithCache` pillow shadows into sharp squares).
  - Set `SizeTransform(clip = false)` on every `AnimatedContent` wrapping sculpted cards.
- **`0ms-Delay True Parallax Deck` Modifier (`SculptedModifiers.kt`)**:
  - Replace/upgrade `dropDownReveal` with a directional `parallaxDeckItem(index: Int, direction: Int, triggerKey: Any)` modifier:
    - Starts **all items simultaneously at `0ms` delay** (`delayMillis = 0`) whenever `triggerKey` changes.
    - Animates pure `translationX` via `Animatable` from `(22f + index * 16f).dp.toPx() * direction` to `0f` over **`260ms`** using `CubicBezierEasing(0.16f, 1f, 0.3f, 1f)` (`clip = false`, **zero `alpha` animation**).
    - Pass `direction = +1` when navigating to a higher tab index (e.g., `Home → Apps → Monitor`, `Controls → Heartbeat`) and `direction = -1` when navigating back (e.g., `Monitor → Apps → Home`, `Heartbeat → Controls`).
  - Apply `parallaxDeckItem` to the top-level cards on **Home**, **Apps Guard**, **Monitor**, and **Settings** (`Controls` cards and `Heartbeat` cards), and use instant non-clipping page swap (`EnterTransition.None togetherWith ExitTransition.None using SizeTransform(clip = false)`) on the tab container so every card glides smoothly in true 0ms-delay parallax with 100% intact soft ceramic shadows.

---

### Final Verification
- Zero unresolved references to `refreshUnlock` / `120Hz`.
- `SlidingSegmentedControl.kt` untouched (bouncy overshoot preserved).
- Switching tabs shows **0ms-delay spatial parallax** with **zero square shadow clipping**.
- Clean compilation on **JDK 21 + Gradle 9.3.1**.
