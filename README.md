  <a href="https://t.me/hyperpush_support">
    <img src="https://img.shields.io/badge/Telegram-Channel-141417?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram Channel" />
  </a>
  <a href="https://t.me/hyperpush_support_chat">
    <img src="https://img.shields.io/badge/Telegram-Support%20Chat-27272A?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram Support Chat" />
  </a>
  
# ⚡ HyperPush

**Instant Notification Delivery Engine for Xiaomi HyperOS / China ROM — No Root Required**

*Built with a classic monochrome minimal UI, Dual-Arc Telemetry Power Core, Shizuku privileged engine, Xiaomi Dual Apps (`--user 999`) support, and smart battery protection.*

---

## ✨ Key Features

- **3-Mode Push Engine:** Switch cleanly between **Shizuku**, **Normal Keep-Alive**, and **Max (PowerKeeper Off)** modes with an animated **Dual-Arc Telemetry Power Core**.
- **Full Google Push Stack Lock:** Whitelists `com.google.android.gms`, `com.google.android.gsf`, and `com.android.vending` across Doze, standby buckets, AppOps, and background `netpolicy`.
- **Xiaomi Dual Apps (`--user 999`) Support:** Automatically detects cloned Dual Apps with **`DUAL`** badges, original full-color icons, and user-999 UID protection.
- **Zero-Lag Per-Feature App Control:** Keeps Android's kernel App Freezer active for unused apps while letting you pick exact target apps individually for **Download Guard**, **Incoming Call Wake**, **Prevent App Freeze**, **On-Demand Contacts**, and **Photos & Drive Sync**.
- **Safe China ROM Bloatware Cleaner:** Curated, 100% reversible Shizuku debloater for RAM/battery-draining Chinese apps, ads, and background daemons (`analytics`, `msa`, `miui.daemon`, GetApps, XiaoAi, CN feeds & keyboards) with hardcoded anti-bootloop protection and 1-tap **Restore All**.
- **China → Global Daily Fixes:** Disables MIUI's forced Chinese Secure Keyboard in password fields (**Gboard Everywhere**), unlocks **SMS OTP Auto-Fill** for banking/payment apps, prevents screen-off Wi-Fi drops, and includes 1-tap **Notification History (24h)** & **Default Apps** shortcuts.
- **Smart Battery Guard:** **Night Doze Schedule** (`1:00 AM–7:00 AM`), **Low-Battery Auto-Pause** (`<15%`), offline/screen-on ping skip, **Deep-Only Doze**, and an interactive 31-tick **Heartbeat Interval Dial** (`4m–16m` + `Automatic`).
- **Live Telemetry Console & Diagnostics:** Real-time obsidian command log on Home, `mtalk.google.com:5228` port check, `GMS / GSF / 5228 / DOZE` Push Stack Health check, live `ACTIVE` standby bucket verification, and 1-tap `Messaging / Downloads / VPN / Watch` quick presets.
- **Auto-Reapply, Quick Tile & In-App Updater:** Silent auto-reapply when Shizuku starts after reboot, Xiaomi Control Center **Quick Settings Tile**, **JSON Config Backup & Restore**, and clean in-app update popups with **Skip** support directly from GitHub Releases.

---

## 📥 Download & Install

1. Open and download `HyperPush-vX.X.X-release.apk` from **Assets**.
2. Install the APK on your phone *(allow **Install unknown apps** if prompted)*.
3. Future updates appear automatically inside **HyperPush** with a 1-tap **Download & Install** popup.


<p>
  <a href="https://github.com/Abed-01/HyperPush/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-0B0B0D?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
  </a>
  <a href="https://github.com/RikkaApps/Shizuku/releases/latest">
    <img src="https://img.shields.io/badge/Shizuku-Supported-141417?style=for-the-badge" alt="Shizuku Supported" />
  </a>
</p> 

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

**Q: Do I need to re-apply HyperPush after restarting my phone?**

Android resets Doze mode on reboot. HyperPush sends a 1-tap reminder notification after restart—or simply swipe down Xiaomi Control Center and tap the HyperPush Quick Settings Tile to re-apply instantly.

**​Q: Why does PowerKeeper switch back to ENABLED on my HyperOS China ROM?**

Newer HyperOS China ROM builds protect com.miui.powerkeeper at the OS level against non-root shell commands. Use standard Shizuku Mode + Autostart ON for your 3–4 main messaging apps for rock-solid, zero-bug instant notifications.

**​Q: Why is 5228 shown in the Live Console?**

Google Firebase Cloud Messaging (FCM) delivers push notifications over TCP port 5228 (mtalk.google.com). 5228 OK confirms your Wi-Fi or mobile carrier is not blocking Google's push channel.

---

*Made with ⚡ for Xiaomi HyperOS users*
