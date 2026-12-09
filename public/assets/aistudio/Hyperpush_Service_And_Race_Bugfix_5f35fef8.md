# HyperPush — Critical Service Alarm Persistence & Thread-Safety Fix

Apply **only** the targeted bug fixes below. Do **not** alter any UI layout, animations, or other Shizuku commands.

---

## 1. Prevent `HyperPushService.onDestroy()` from Killing Heartbeat Alarms (`HyperPushService.kt`)
In `app/src/main/java/com/example/service/HyperPushService.kt`:
- **Remove** `HeartbeatReceiver.cancelNextHeartbeat(this)` and `cancelLegacyAlarm(this)` from `onDestroy()`.
- Keep `HeartbeatReceiver.cancelNextHeartbeat(this)` and `cancelLegacyAlarm(this)` strictly inside:
  - the explicit `if (intent?.action == ACTION_STOP)` branch of `onStartCommand(...)`, and
  - `HyperPushService.stop(context)`.
- **Why**: If HyperOS or Android kills/restarts the foreground service due to memory pressure or `onTimeout()`, `onDestroy()` must **not** cancel the scheduled `HeartbeatReceiver` `AlarmManager` loop while the user still has the engine enabled.

---

## 2. Thread-Safe JSON Preferences (`HyperPushPreferences.kt`)
In `app/src/main/java/com/example/data/HyperPushPreferences.kt`:
- Add a shared lock in `companion object`:
  ```kotlin
  private val PREF_JSON_LOCK = Any()
  ```
- Wrap read-modify-write and read operations for:
  - `appendCommandLog(...)` / `getRecentCommandLogs(...)`
  - `recordTelemetryCycle(...)` / `getRecentPulseCycles(...)`
  - `recordHourlyUptime(...)` / `getHourlyUptime24h(...)`
  inside `synchronized(PREF_JSON_LOCK) { ... }` so concurrent calls from `HeartbeatReceiver`, `HyperPushService`, widgets, and `HyperPushViewModel` never lose updates.

---

## 3. Minor State & Dead-Code Cleanup (`HomeScreen.kt`, `HyperPushViewModel.kt`)
- In `app/src/main/java/com/example/ui/screens/HomeScreen.kt` (`ObsidianHeroCard` connection quality check):
  - Only show `ConnectionQuality.SOLID` once a probe has succeeded (`fcmPortReachable == true` or `fcmLatencyMs != null && fcmLatencyMs <= 250L`). Before the first probe completes (`fcmPortReachable == null && fcmLatencyMs == null`), fall back cleanly to `ConnectionQuality.FLAKY` (or `Probing`) instead of assuming `SOLID`.
- In `app/src/main/java/com/example/ui/HyperPushViewModel.kt`:
  - Remove the unused `Run Check` leftover symbols: `CheckBadgeStatus`, `SystemDiagnosticRow`, `FiveLayerCheckState`, `fiveLayerCheck` in `HyperPushUiState`, and `runFiveLayerDiagnostics()`.
