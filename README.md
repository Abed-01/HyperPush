# ⚡ HyperPush

**Instant Notification Delivery Engine for Xiaomi HyperOS / China ROM — No Root Required**

<p>
  <a href="https://github.com/Abed-01/HyperPush/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-0B0B0D?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
  </a>
  <a href="https://github.com/RikkaApps/Shizuku/releases/latest">
    <img src="https://img.shields.io/badge/Shizuku-Supported-141417?style=for-the-badge" alt="Shizuku Supported" />
  </a>
</p>

*Built with a classic monochrome minimal UI, Dual-Arc Telemetry Power Core, Shizuku privileged engine, Xiaomi Dual Apps (`--user 999`) support, and smart battery protection.*

---

## ✨ Key Features

- **3-Mode Push Engine:** Switch cleanly between **Shizuku**, **Normal Keep-Alive**, and **Max (PowerKeeper Off)** modes.
- **Full Google Push Stack Lock:** Whitelists `com.google.android.gms`, `com.google.android.gsf`, and `com.android.vending` across Doze, standby buckets, AppOps, and background `netpolicy`.
- **Xiaomi Dual Apps (`--user 999`) Support:** Automatically detects cloned Dual Apps with **`DUAL`** badges and applies user-999 UID protection.
- **Live Telemetry Console:** Real-time command logs, `mtalk.google.com:5228` FCM port status, daily ping counter, and Doze state right on the Home screen.
- **Smart Battery Guard:**
  - **Sleep Schedule (Night Auto-Doze):** Pauses overnight to save standby battery and auto-resumes in the morning.
  - **Low-Battery Auto-Pause (`<15%`):** Automatically pauses when low and resumes on charge (`≥20%`).
  - **Network & Screen-Aware Heartbeat:** Skips wake-ups when offline, in Airplane mode, or while the screen is on.
  - **Adaptive Intervals & Deep-Only Doze:** Choose `4m` / `8m` / `12m` intervals and `Deep Only` vs `All Doze`.
- **Quick Settings Tile & In-App Updater:** Re-apply HyperPush in 1 tap from Xiaomi Control Center after a reboot, and get clean in-app update popups from GitHub Releases.

---

## 📥 Download & Install

<p>
  <a href="https://github.com/Abed-01/HyperPush/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-0B0B0D?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
  </a>
  <a href="https://github.com/RikkaApps/Shizuku/releases/latest">
    <img src="https://img.shields.io/badge/Shizuku-Supported-141417?style=for-the-badge" alt="Shizuku Supported" />
  </a>
</p> 

1. Open and download `HyperPush-vX.X.X-release.apk` from **Assets**.
2. Install the APK on your phone *(allow **Install unknown apps** if prompted)*.
3. Future updates appear automatically inside **HyperPush** with a 1-tap **Download & Install** popup.

---

## 🛠️ User Guide (Step-by-Step)

### 1. Set Up Shizuku *(Recommended — 90%+ Instant Push)*
*Don't want to use Shizuku? Switch to **Normal Mode** inside the Hero Card.*

1. Open **HyperPush** → if Shizuku isn't installed, tap **Download** on the banner to get the official Shizuku APK from GitHub.
2. Go to **Settings → Additional settings → Developer options** and enable:
   - **USB debugging**
   - **Wireless debugging**
   - **USB debugging (Security settings)** *(MIUI / HyperOS toggle)*
3. Open **Shizuku** → tap **Pairing** → enter the 6-digit Wireless Debugging code → tap **Start**.
4. Return to **HyperPush** and tap **Allow** — the header will show **`Shizuku Linked`**.

### 2. Protect Your Apps
1. Open the **Apps** tab from the floating bottom dock.
2. Toggle ON the messaging and mail apps you rely on (WhatsApp, Messenger, Gmail, Telegram, Viber — including **Dual Apps** tagged `DUAL`).
3. Tap **Apply All** to whitelist them immediately.

### 3. Engage the Engine
1. On **Home**, select your mode and tap the central **Dual-Arc Power Core (`START` → `LIVE`)**:

| Mode | Shizuku Needed | What It Does | Overnight Battery |
| :--- | :---: | :--- | :--- |
| **Shizuku** *(Recommended)* | Yes | Deep Doze OFF + GMS/GSF + Per-App Lock | Low (~1–2% with Sleep Schedule) |
| **Normal** | No | Foreground Keep-Alive + FCM Heartbeat | Low |
| **Max (PK)** | Yes | Shizuku Mode + attempts `com.miui.powerkeeper` suspend/disable | Medium *(Newer HyperOS CN builds may auto-restore PowerKeeper)* |

2. Check **LIVE CONSOLE** on Home to confirm **`5228 OK`**, **`DOZE DEEP OFF`**, and **`OK`** logs.

### 4. One-Time Xiaomi China ROM Checklist
On HyperOS China ROM, `AutoStartManagerService` can still block cold background launches unless permitted once. Open **Monitor → HyperOS CN Shortcuts** and apply these for **HyperPush** + your **3–4 main messaging apps**:

- **Autostart Permission:** `ON`
- **Battery Saver:** `No restrictions`
- **Sleep Standby Optimization:** `OFF` *(Battery → Additional features)*
- **Lock in Recents:** Pin **HyperPush** in Recent Apps

---

## 🔋 Recommended Battery Settings

Tap the **Settings (⚙)** icon in the top-right corner of **Home**:

- **Sleep Schedule (Night Doze):** `ON` *(e.g. `1:00 AM → 7:00 AM`)*
- **Low-Battery Auto-Pause:** `ON` (`<15%`)
- **Heartbeat Interval:** `8m` *(use `4m` only if your Wi-Fi router drops idle connections quickly)*
- **Doze Blocker Level:** `Deep Only`
- **Disable App Freezer:** `OFF` *(turn ON only if an app still freezes while locked)*

---

## ❓ FAQ

&lt;details&gt;
&lt;summary&gt;&lt;strong&gt;Do I need to re-apply HyperPush after restarting my phone?&lt;/strong&gt;&lt;/summary&gt;
&lt;br /&gt;
Android resets Doze mode on reboot. &lt;strong&gt;HyperPush&lt;/strong&gt; sends a 1-tap reminder notification after restart — or simply swipe down Xiaomi Control Center and tap the &lt;strong&gt;HyperPush Quick Settings Tile&lt;/strong&gt;.
&lt;/details&gt;

&lt;details&gt;
&lt;summary&gt;&lt;strong&gt;Why does PowerKeeper switch back to ENABLED on HyperOS China ROM?&lt;/strong&gt;&lt;/summary&gt;
&lt;br /&gt;
Newer HyperOS China ROM builds protect &lt;code&gt;com.miui.powerkeeper&lt;/code&gt; at the OS level against non-root shell commands. Use standard &lt;strong&gt;Shizuku Mode&lt;/strong&gt; with Autostart ON on your 3–4 main messaging apps for consistent instant notifications.
&lt;/details&gt;

&lt;details&gt;
&lt;summary&gt;&lt;strong&gt;What does 5228 OK in the Live Console mean?&lt;/strong&gt;&lt;/summary&gt;
&lt;br /&gt;
Google Firebase Cloud Messaging (FCM) delivers push notifications over TCP port &lt;code&gt;5228&lt;/code&gt; (&lt;code&gt;mtalk.google.com&lt;/code&gt;). &lt;code&gt;5228 OK&lt;/code&gt; confirms your Wi-Fi or mobile network is not blocking Google&#39;s push channel.
&lt;/details&gt;

---

*Made with ⚡ for Xiaomi HyperOS users*
