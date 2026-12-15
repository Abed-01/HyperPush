# HyperPush — Batch 1: 16 Silent Under-the-Hood Engine Upgrades

Implement **only** the 16 silent background engine features below. Do **not** add any new UI toggles, cards, or screens, and do **not** modify any existing UI components or `SculptedModifiers.kt`. Log all heal/recovery events cleanly via `HyperPushPreferences.appendCommandLog(...)` so they appear in `LIVE CONSOLE`.

---

## 1. Network & Socket Resilience (`HyperPushService.kt`, `PushLatencyProber.kt`, `HeartbeatReceiver.kt`)

1. **Dual-Stack IPv4 + IPv6 `5228` Prober (`PushLatencyProber.kt`)**:
   * In `resolveCandidateAddresses()`, collect both `Inet4Address` and `Inet6Address` for `mtalk.google.com` / `mtalk4.google.com`. Try IPv4 endpoints first; if all IPv4 attempts fail/timeout, silently fall back to IPv6 endpoints on port `5228` (prevents false timeouts on IPv6-only / NAT64 5G carriers).
2. **VPN Toggle FCM Re-Anchor (`HyperPushService.kt`)**:
   * Track `NET_CAPABILITY_NOT_VPN` / `TRANSPORT_VPN` transitions inside `ConnectivityManager.NetworkCallback`. When VPN turns ON or OFF, wait `3_000L` ms (debounced) and fire a silent `VPN-Resume` `runSmart5228Watchdog(..., handoverDetail = "VPN-Resume")`.
3. **Captive Portal / Weak Wi-Fi Validation Guard (`HyperPushService.kt`)**:
   * Track `NET_CAPABILITY_VALIDATED` state. When `validated` transitions from `false -> true` on an active network, fire a `2_000L` ms debounced `Validated-Resume` `runSmart5228Watchdog`.
4. **Dual-SIM Data Switch & IP-Change Re-Anchor (`HyperPushService.kt`)**:
   * Override `onLinkPropertiesChanged(network, linkProperties)` in `handoverNetworkCallback`. Compare a lightweight hash/fingerprint of `linkProperties.linkAddresses` + `interfaceName`; when the active IP/interface changes while `CELLULAR` remains active (Dual-SIM data switch or call-time auto-switch), wait `2_000L` ms and fire `SIM-Switch` `runSmart5228Watchdog`.
5. **Airplane Mode Exit Backoff-Breaker (`HyperPushService.kt` / `BroadcastReceiver`)**:
   * Detect `Intent.ACTION_AIRPLANE_MODE_CHANGED` (`state == false`). Once connectivity validates, fire a silent `Airplane-Exit` `runSmart5228Watchdog` to break GMS's 2–5 minute exponential backoff.
6. **Flaky-Signal Micro-Backoff (`HeartbeatReceiver.kt`, `HyperPushPreferences.kt`)**:
   * Track consecutive `5228` probe timeouts in `HyperPushPreferences` (`KEY_CONSECUTIVE_5228_TIMEOUTS`).
   * On a successful probe, reset the counter to `0` and restore normal interval.
   * After `3` consecutive timeouts, temporarily double the next `scheduleNextHeartbeat` interval (capped at `30` minutes) to protect battery in dead zones, then reset immediately once a probe or `Online-Resume` succeeds.

---

## 2. Shizuku Protection & Auto-Healing (`ShizukuShellExecutor.kt`, `PushEngineController.kt`, `BootReceiver.kt`, `HyperPushService.kt`)

 7. **Silent Post-Update Re-Guard (`PACKAGE_REPLACED`)**:
    * Register a receiver (manifest or service-scoped for `Intent.ACTION_PACKAGE_REPLACED` / `MY_PACKAGE_REPLACED` with `package` data scheme) that checks if the updated package is in `preferences.getProtectedPackages()`. If yes and `ShizukuShellExecutor.isShizukuReady()`, silently re-apply freeze protection for that package and log `"Post-Update Re-Guard"` in `LIVE CONSOLE`.
 8. **GMS "Ghost Kill" Watchdog (`dumpsys activity exit-info`)**:
    * During periodic heartbeat or screen-on heal when Shizuku is ready (throttled to at most once every `30` minutes), run `dumpsys activity exit-info com.google.android.gms` (last entry). If a recent `FREEZER` / `EXCESSIVE_RESOURCE_USAGE` / `LOW_MEMORY` / `USER_REQUESTED` kill newer than the last seen timestamp is found, log `"GMS Ghost Kill detected -> Instant Wake"` in `LIVE CONSOLE` and fire `nudgeGmsHeartbeatBroadcast` + `5228` probe.
 9. **Data Saver Bypass (`cmd netpolicy`)**:
    * When applying protection (`ShizukuShellExecutor` / `PushEngineController`) for `com.google.android.gms` and guarded apps, resolve each package's UID (via `PackageManager.getApplicationInfo(pkg, 0).uid`) and silently run: `cmd netpolicy add restrict-background-whitelist <uid>`
10. **FCM Pipe Pinning (`gms`/`gsf` + `WAKE_LOCK`/`START_FOREGROUND`)**:
    * Silently pin `com.google.android.gms` and `com.google.android.gsf` to `ACTIVE` standby bucket (`am set-standby-bucket <pkg> active`) when engine protection applies.
    * For every guarded app, in addition to existing AppOps, silently ensure `WAKE_LOCK` and `START_FOREGROUND` are set to `allow` via `cmd appops set --user <userId> <pkg> WAKE_LOCK allow` and `START_FOREGROUND allow`.
11. **App Hibernation & Auto-Revoke Shield (`cmd app_hibernation`)**:
    * For every guarded app, silently run:
      * `cmd app_hibernation set-state <pkg> false`
      * `cmd appops set --user <userId> <pkg> AUTO_REVOKE_PERMISSIONS_IF_UNUSED ignore`
12. **Work Profile (`--user <id>`) Auto-Support (`PushEngineController.kt`, `ShizukuShellExecutor.kt`)**:
    * Alongside primary `--user 0` and Dual Apps `--user 999`, run `pm list users` via Shizuku (cached in memory for the session) to detect any active managed/work user IDs (e.g., `--user 10`, `--user 11`, etc.) and apply the same guard commands for guarded packages installed in those profiles.
13. **Self-Immunize (`ShizukuShellExecutor.kt`, `HyperPushService.kt`)**:
    * On engine start and boot recovery when Shizuku is ready, silently re-verify HyperPush's own immunity:
      * `dumpsys deviceidle whitelist +com.hyperpush.app`
      * `cmd appops set com.hyperpush.app SCHEDULE_EXACT_ALARM allow`
      * `cmd appops set com.hyperpush.app RUN_ANY_IN_BACKGROUND allow`
14. **Overnight HyperOS Cleanup Auto-Healer (`HyperPushService.kt` / `PushEngineController.kt`)**:
    * Listen for `Intent.ACTION_USER_PRESENT` (piggybacking on morning unlock with zero extra alarms/wakeups). Once per calendar day (`KEY_LAST_DAILY_HEAL_DATE`), if Shizuku is ready and engine is active, run `healDriftedProtectedApps(...)` + Self-Immunize in `Dispatchers.IO`.
15. **Zero-Touch Shizuku Auto-Recovery (`BinderReceivedListener`)**:
    * Register a `Shizuku.OnBinderReceivedListener` in `HyperPushService` (or `Application` / `ShizukuHelper`). The moment Shizuku binder becomes alive and permission is granted, cancel any Shizuku-drop notification, run Self-Immunize + `healDriftedProtectedApps(...)` on `Dispatchers.IO`, and fire a fresh `5228` recovery pulse.
16. **Anti-Boot-Storm Settle Delay (`BootReceiver.kt`)**:
    * In `BootReceiver.onReceive()`, check `UserManager.isUserUnlocked` (and also handle `Intent.ACTION_USER_UNLOCKED`). Schedule the post-boot Shizuku heal / service settle work with a `10_000L` ms delay (`goAsync()` + coroutine delay or `WorkManager` `OneTimeWorkRequest` with `10s` initial delay) so post-boot CPU and Shizuku binder startup contention never cause command failures.