You are applying a targeted **1-Tap Auto-Detect & Offline Edge-Case Polish** update to the existing Android Jetpack Compose project **HyperPush** (`applicationId = "com.hyperpush.app"`, Kotlin sources under `app/src/main/java/com/example/`).

### Strict Guardrails
1. **Do NOT touch unrelated screens or animations**: Keep `SlidingSegmentedControl.kt`, Floating Dock, Home Hero (`PowerCoreOrb`), 7-bar FCM Pulse, Apps Guard, Monitor Shortcuts, `Hero Twin` Heartbeat Dial, `parallaxDeckItem`, and Pitch-OLED `#050507` `LiveConsoleCard.kt` completely untouched.
2. **Design & Build Standards**: Pure `DM Sans` typography everywhere (Monospace ONLY in `LIVE CONSOLE`), ZERO emojis in UI, clean compilation on **JDK 21 + Gradle 9.3.1**.

---

### 1. Fix Offline-at-Start Edge Case (`HyperPushService.kt`)
In `app/src/main/java/com/example/service/HyperPushService.kt`:
- Inside `registerHandoverCallback()`, right after `lastTransport = detectTransport(activeCaps)`, add:
  ```kotlin
  wasOffline = (lastTransport == null)
  ```
- This ensures that even if `HyperPushService` starts while the device is already offline (e.g., Airplane mode / Wi-Fi & Data off), coming back online later reliably triggers the `Online-Resume` FCM 5228 reconnect nudge and schedules the next heartbeat.

---

### 2. Upgrade 4 China-to-Global Features to 1-Tap Auto-Detect (Remove Manual `Apps (N) >` Picker from Those 4 Rows)

Keep the manual `Apps (N) >` picker **ONLY** on **`Prevent App Freeze`**. Convert **`Download Guard`**, **`Photos & Drive Sync`**, **`Call & Alarm Wake`**, and **`On-Demand Contacts`** into clean **1-tap Auto-Detect toggles** that dynamically resolve installed target packages (including Xiaomi Dual Apps `--user 999` where relevant) every time they are toggled ON or auto-reapplied on Shizuku start.

#### 2A. Update Auto-Detect Package Catalogs & Remove Inbuilt System Download Manager (`ShizukuShellExecutor.kt`)
In `app/src/main/java/com/example/core/ShizukuShellExecutor.kt`:
- **Remove `SYSTEM_DOWNLOAD_PACKAGES`** (`com.android.providers.downloads`, `com.android.providers.downloads.ui`) and stop running Download Guard commands on inbuilt system download manager packages.
- Expand the auto-detect target package catalogs:
  - **`DEFAULT_DOWNLOAD_BROWSER_PACKAGES`** (third-party browsers & download managers ONLY):
    ```kotlin
    val DEFAULT_DOWNLOAD_BROWSER_PACKAGES = setOf(
        "com.android.chrome",
        "com.brave.browser",
        "com.microsoft.emmx",
        "org.mozilla.firefox",
        "com.opera.browser",
        "com.vivaldi.browser",
        "com.kiwibrowser.browser",
        "com.sec.android.app.sbrowser",
        "com.dv.adm",
        "com.dv.get",
        "idm.internet.download.manager",
        "idm.internet.download.manager.plus",
        "org.freedownloadmanager.fdm"
    )
    ```
  - **`DEFAULT_CLOUD_BACKUP_PACKAGES`**:
    ```kotlin
    val DEFAULT_CLOUD_BACKUP_PACKAGES = setOf(
        "com.google.android.apps.photos",
        "com.google.android.apps.docs",
        "com.microsoft.skydrive",
        "com.dropbox.android",
        "mega.privacy.android.app",
        "com.terabox.client"
    )
    ```
  - **`DEFAULT_CALL_WAKE_PACKAGES`** (VoIP/messaging apps + clock/alarm apps):
    ```kotlin
    val DEFAULT_CALL_WAKE_PACKAGES = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram",
        "com.facebook.orca",
        "com.viber.voip",
        "org.thoughtcrime.securesms",
        "com.discord",
        "com.imo.android.imoim",
        "com.google.android.apps.tachyon",
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.miui.deskclock"
    )
    ```
  - **`DEFAULT_CONTACTS_USER_PACKAGES`** (Google Contacts/Calendar + default OEM Phone/Contacts + messaging apps that sync contacts):
    ```kotlin
    val DEFAULT_CONTACTS_USER_PACKAGES = setOf(
        "com.google.android.contacts",
        "com.google.android.calendar",
        "com.google.android.dialer",
        "com.android.contacts",
        "com.miui.contacts",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.viber.voip",
        "org.thoughtcrime.securesms",
        "com.imo.android.imoim"
    )
    ```
    *(Keep `SYSTEM_CONTACTS_PACKAGES` — `com.google.android.syncadapters.contacts`, `com.google.android.syncadapters.calendar`, `com.android.providers.contacts` — applied alongside `DEFAULT_CONTACTS_USER_PACKAGES`.)*

#### 2B. Auto-Resolve Installed Targets (Primary + Dual Apps `--user 999`) (`PushEngineController.kt` + `CallWakeReapplyWorker.kt` + `PushNotificationListener.kt`)
- Add a clean helper in `PushEngineController.kt` (or `InstalledAppRepository.kt`) `resolveInstalledTargetKeys(context: Context, candidatePackages: Set<String>, includeDualApps: Boolean): Set<String>` that:
  - Checks installed primary-user packages via `PackageManager` (or `InstalledAppRepository`) matching `candidatePackages`.
  - When `includeDualApps == true` and Shizuku is ready, also includes any matching Dual App (`--user 999`) keys from `ShizukuShellExecutor.listDualAppPackages()`.
- Use this auto-resolver inside:
  - `PushEngineController.applyDownloadGuardToggle(enabled)` (`DEFAULT_DOWNLOAD_BROWSER_PACKAGES`, `includeDualApps = false`)
  - `PushEngineController.applyCloudBackupToggle(enabled)` (`DEFAULT_CLOUD_BACKUP_PACKAGES`, `includeDualApps = false`)
  - `PushEngineController.applyCallWakeFixToggle(enabled)` & `reapplyCallWakeSilently()` (`DEFAULT_CALL_WAKE_PACKAGES`, `includeDualApps = true`)
  - `PushEngineController.applyContactsSyncGuardToggle(enabled)` (`DEFAULT_CONTACTS_USER_PACKAGES`, `includeDualApps = true`)
  - `PushEngineController.autoReapplyOnShizukuStart()` for all 4 features.
  - `CallWakeReapplyWorker.doWork()` for periodic 6h Call & Alarm Lock Wake auto-heal.
- In `PushNotificationListener.kt`:
  - When `prefs.isCallWakeFixEnabled()` is `true`, treat any package in `ShizukuShellExecutor.DEFAULT_CALL_WAKE_PACKAGES` (or `ALARM_PACKAGES`) as a Call & Alarm Wake target automatically so lock-screen wake works immediately out-of-the-box without requiring manual app selection.

#### 2C. Clean Up Settings UI (`SettingsScreen.kt` + `HyperPushViewModel.kt`)
- In `app/src/main/java/com/example/ui/screens/SettingsScreen.kt`:
  - Remove the `Apps (N) >` pill button from **`Call & Alarm Wake`**, **`Download Guard`**, **`On-Demand Contacts`** (keep the `↻` instant sync button on `On-Demand Contacts`!), and **`Photos & Drive Sync`** so all 4 are crisp, clean **1-tap toggle rows** with their 1-line descriptions.
  - **Keep** the `Apps (N) >` picker pill ONLY on **`Prevent App Freeze`**.
- In `HyperPushViewModel.kt`:
  - Update `setDownloadGuardEnabled`, `setCloudBackupSyncEnabled`, `setCallWakeFixEnabled`, and `setContactsSyncGuardEnabled` to invoke the auto-resolving methods in `PushEngineController`.

---

### Final Verification
- Confirm `SYSTEM_DOWNLOAD_PACKAGES` is removed from `ShizukuShellExecutor.kt`.
- Confirm `Apps (N) >` appears ONLY on `Prevent App Freeze` in `SettingsScreen.kt`, while `Call & Alarm Wake`, `Download Guard`, `On-Demand Contacts`, and `Photos & Drive Sync` are clean 1-tap auto-detect toggles.
- Confirm clean compilation on **JDK 21 + Gradle 9.3.1**.
