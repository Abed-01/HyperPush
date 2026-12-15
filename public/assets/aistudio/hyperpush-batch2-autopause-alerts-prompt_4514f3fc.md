# HyperPush — Batch 2: 7 Smart Auto-Pause & Transparent Notification Alerts

Implement **only** the 7 smart auto-pause and notification alert features below. Keep **zero emojis** in all notification titles/bodies and UI text. Do **not** alter existing screen layouts or `SculptedModifiers.kt`.

---

## 1. Thermal Backoff + Mandatory User Notification (`HyperPushService.kt`, `HeartbeatReceiver.kt`, `HyperPushPreferences.kt`)

* On Android 10+ (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q`), register `PowerManager.OnThermalStatusChangedListener` inside `HyperPushService`:
  * When `status >= PowerManager.THERMAL_STATUS_SEVERE`:
    1. Set `preferences.setThermalPaused(true)` (and `recordHourlyUptime(HourlyUptimeState.PAUSED)`).
    2. **Must notify the user**:
       * Update the ongoing foreground notification (`NOTIFICATION_ID_KEEPALIVE`) title/text to: `Paused · High Device Temperature` / `Heartbeat paused to cool down. Auto-resumes when cool.`
       * Also post a clean silent status notification (`NOTIFICATION_ID_THERMAL_ALERT`) on a dedicated low-importance channel (`hyperpush_status_alerts`) explaining the temporary thermal pause.
    3. Skip `runSmart5228Watchdog` in `HeartbeatReceiver` while `isThermalPaused()` is `true`.
  * When `status < PowerManager.THERMAL_STATUS_MODERATE` (device cooled down):
    1. Set `preferences.setThermalPaused(false)`.
    2. Restore the normal `buildKeepAliveNotification` and cancel `NOTIFICATION_ID_THERMAL_ALERT`.
    3. Fire a silent `Thermal-Resume` `runSmart5228Watchdog` and `HeartbeatReceiver.scheduleNextHeartbeat(context)`.

---

## 2. Smart DND / Bedtime Auto-Sync (`PushNotificationListener.kt`, `HeartbeatReceiver.kt`, `HyperPushPreferences.kt`)

* Inside `PushNotificationListener` (`NotificationListenerService`):
  * Override `onInterruptionFilterChanged(interruptionFilter: Int)`.
  * When `interruptionFilter` is `INTERRUPTION_FILTER_PRIORITY`, `INTERRUPTION_FILTER_NONE`, or `INTERRUPTION_FILTER_ALARMS`:
    * Set `preferences.setDndPaused(true)` and `recordHourlyUptime(HourlyUptimeState.PAUSED)`.
  * When `interruptionFilter == INTERRUPTION_FILTER_ALL` (DND ended):
    * If `preferences.isDndPaused()` was `true`, set `preferences.setDndPaused(false)`, restore normal heartbeat scheduling, and fire a silent `DND-Resume` `runSmart5228Watchdog`.
* In `HeartbeatReceiver.onReceive()`, skip probing while `prefs.isDndPaused()` is `true` (and show `Paused` in Home Quality Pill / Widgets).

---

## 3. Low-Battery / Battery Saver Auto-Chill (`HyperPushService.kt`, `HeartbeatReceiver.kt`)

* In `HyperPushService` (or a registered receiver for `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED` and `Intent.ACTION_POWER_CONNECTED`):
  * Check both `< 15%` unplugged **and** `powerManager.isPowerSaveMode`.
  * When Battery Saver turns ON (or battery drops below threshold while unplugged), pause heartbeat (`setLowBatteryPaused(true)`).
  * The moment `ACTION_POWER_CONNECTED` fires or Battery Saver turns OFF (and battery is above threshold or charging), clear `setLowBatteryPaused(false)` immediately and fire a silent `Power-Resume` `runSmart5228Watchdog` + `scheduleNextHeartbeat`.

---

## 4. Shizuku Drop Alert (`HyperPushService.kt`, `HeartbeatReceiver.kt`, `ShizukuHelper.kt`)

* When `pushMode == PushMode.SHIZUKU` and `ShizukuShellExecutor.isShizukuReady()` transitions from `true -> false` (detected during heartbeat or `Shizuku.OnBinderDeadListener`):
  * Post a **1-time per drop** actionable notification (`NOTIFICATION_ID_SHIZUKU_DROP`):
    * Title: `Shizuku stopped — Tap to restart`
    * Body: `Tap to open Shizuku. HyperPush will auto-recover all guards.`
    * ContentIntent: opens Shizuku (`ShizukuHelper.openShizukuApp(context)`).
  * Automatically cancel `NOTIFICATION_ID_SHIZUKU_DROP` when `OnBinderReceivedListener` fires (wired with Batch 1 Zero-Touch Auto-Recovery).

---

## 5. New App Auto-Guard (`PACKAGE_ADDED` Broadcast)

* Register a receiver/action for `Intent.ACTION_PACKAGE_ADDED` (`!intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)`).
* Ignore system packages and already-protected packages; only target launchable user apps.
* Post a silent 1-tap notification (`NOTIFICATION_ID_NEW_APP_GUARD` + package hash):
  * Title: `Protect <AppName> from China ROM freeze?`
  * Action button **`Protect`**: adds the package to `Prevent App Freeze` (`preferences.addProtectedPackage(...)`), applies Shizuku freeze protection in background (`goAsync()`), and dismisses the notification.

---

## 6. Unlock-Burst Freeze Detector (`PushNotificationListener.kt`, `HyperPushService.kt`)

* Track `lastScreenUnlockElapsedMs` when `Intent.ACTION_USER_PRESENT` fires.
* Inside `PushNotificationListener.onNotificationPosted(sbn)`:
  * If `sbn` arrives within `3_000L` ms of `ACTION_USER_PRESENT`, belongs to a non-system user app **not** in `preferences.getProtectedPackages()`, and that same package posts `>= 3` notifications within that 3-second unlock burst window (and has not been prompted before):
  * Post a silent 1-tap suggestion notification:
    * Title: `HyperOS may have delayed <AppName>`
    * Body: `Add <AppName> to Prevent App Freeze for instant notifications.`
    * Action button **`Protect`**: adds it to `Prevent App Freeze` + applies Shizuku guard immediately.

---

## 7. GitHub Update Checker 1-Time Notification (`UpdateCheckWorker.kt`, `HyperPushPreferences.kt`)

* Verify/ensure `UpdateCheckWorker` (scheduled once every `24h` via `WorkManager`):
  * Tracks `KEY_LAST_NOTIFIED_UPDATE_TAG` in `HyperPushPreferences` so `postUpdateNotification(latestVersion)` fires **strictly once per new release version** (never spamming the same version again), and tapping the notification opens the GitHub Release page directly in the browser.