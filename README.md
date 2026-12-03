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

- **Dual-Mode + Extreme Engine:** Switch cleanly between **Shizuku Mode**, **Normal Keep-Alive Mode**, and **Max (PowerKeeper Off)** depending on your device.
- **Full Google Push Stack Lock:** Whitelists `com.google.android.gms`, `com.google.android.gsf`, and `com.android.vending` across Doze, standby buckets, AppOps, and background `netpolicy`.
- **Xiaomi Dual Apps (`--user 999`) Support:** Automatically detects and protects cloned Xiaomi Dual Apps with dedicated `DUAL` badges and user-999 UID rules.
- **Live Telemetry Console:** Real-time command logs, `mtalk.google.com:5228` FCM port check, daily ping counter, and Doze status right on the Home screen.
- **Smart Battery Guard:**
  - **Sleep Schedule (Night Auto-Doze):** Automatically pauses overnight to preserve standby battery and resumes in the morning.
  - **Low-Battery Auto-Pause (`<15%`):** Pauses automatically when low and resumes on charge (`≥20%`).
  - **Network-Aware & Screen-Aware Heartbeat:** Zero unnecessary wake-ups when offline, in Airplane mode, or while the screen is on.
  - **Adaptive Intervals & Deep-Only Doze:** Choose `4m / 8m / 12m` keep-alive intervals and `Deep Only` vs `All Doze`.
- **Quick Settings Tile & In-App Updater:** Re-apply HyperPush in 1 tap from Xiaomi Control Center after a reboot, and receive clean in-app update notifications directly from GitHub Releases.

---

## 📥 Download & Install

1. Tap **[Download Latest APK](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FAbed-01%2FHyperPush%2Freleases%2Flatest)** and download `HyperPush-vX.X.X-release.apk` from the **Assets** section.
2. Install the APK on your phone (allow *Install unknown apps* if prompted).
3. Future updates will appear automatically inside **HyperPush** with a 1-tap **Download & Install** popup.

---

## 🛠️ User Guide (Step-by-Step Setup)

### Step 1: Set Up Shizuku *(Recommended — 90%+ Instant Push)*
> Don't want to use Shizuku? Skip to **Normal Mode** below.

1. Open **HyperPush** — if Shizuku isn't installed, tap **Download** on the setup banner to get the official Shizuku APK from GitHub.
2. On your Xiaomi phone, go to **Settings → Additional settings → Developer options** and enable:
   - **USB debugging**
   - **Wireless debugging**
   - **USB debugging (Security settings)** *(MIUI / HyperOS toggle)*
3. Open **Shizuku** → tap **Pairing** → enter the 6-digit Wireless Debugging code → tap **Start**.
4. Return to **HyperPush** and tap **Allow** when Shizuku asks for permission. You will see **`Shizuku Linked`** in the header.

### Step 2: Choose Your Apps
1. Open the **Apps** tab from the floating bottom dock.
2. Toggle ON the messaging/mail apps you want instant notifications for (WhatsApp, Messenger, Gmail, Telegram, Viber, including **Dual Apps** marked with `DUAL`).
3. Tap **Apply All** to whitelist them immediately.

### Step 3: Start HyperPush
1. Go to the **Home** tab and choose your mode:

| Mode | Requires Shizuku | Best For | Battery Impact |
| :--- | :---: | :--- | :--- |
| **Shizuku** *(Recommended)* | Yes | Deep Doze OFF + GMS/GSF + Per-App Lock | Low (~5% overnight, ~1–2% with Sleep Schedule) |
| **Normal** | No | Lightweight Foreground Keep-Alive + FCM Heartbeat | Low |
| **Max (PK)** | Yes | Shizuku Mode + attempts to disable `com.miui.powerkeeper` | Medium *(Note: newer HyperOS CN builds may auto-restore PowerKeeper)* |

2. Tap the central **Dual-Arc Power Core (`START`)** button — it will animate to **`LIVE`** and run all protections.
3. Verify inside **LIVE CONSOLE** on Home that `5228 OK`, `DOZE DEEP OFF`, and command logs show **`OK`**.

### Step 4: One-Time Xiaomi China ROM Checklist *(Important)*
On Xiaomi HyperOS China ROM, the system framework (`AutoStartManagerService`) can still block cold background launches for third-party messaging apps unless permitted once.

Open **Monitor → HyperOS CN Shortcuts** and apply these for **HyperPush** + your **3–4 main messaging apps**:
1. **Autostart Permission:** `ON`
2. **Battery Saver:** `No restrictions`
3. **Sleep Standby Optimization:** `OFF` *(Battery → Additional features)*
4. **Lock in Recents:** Pin **HyperPush** in Recent Apps so MIUI memory cleaner skips it.

---

## 🔋 Recommended Battery Settings

Tap the **Settings (⚙)** icon in the top-right corner of **Home** for the best balance of instant push and battery life:
- **Sleep Schedule (Night Doze):** `ON` (e.g., `1:00 AM → 7:00 AM`) — cuts overnight standby drain by ~60%.
- **Low-Battery Auto-Pause:** `ON` (`<15%`).
- **Heartbeat Interval:** `8m` *(switch to `4m` only if your Wi-Fi router drops idle connections quickly)*.
- **Doze Blocker Level:** `Deep Only`.
- **Disable App Freezer:** `OFF` *(turn ON only if an app still freezes while locked)*.

---

## ❓ Quick FAQ

**Q: Do I need to re-apply HyperPush after restarting my phone?**
Android resets Doze mode on reboot. **HyperPush** sends a 1-tap reminder notification after restart—or simply swipe down Xiaomi Control Center and tap the **HyperPush Quick Settings Tile** to re-apply instantly.

**Q: Why does `PowerKeeper` switch back to `ENABLED` on my HyperOS China ROM?**
Newer HyperOS China ROM builds protect `com.miui.powerkeeper` at the OS level against non-root shell commands. Use standard **Shizuku Mode** + Autostart ON for your 3–4 main messaging apps for rock-solid, zero-bug instant notifications.

**Q: Why is `5228` shown in the Live Console?**
Google Firebase Cloud Messaging (FCM) delivers push notifications over TCP port `5228` (`mtalk.google.com`). `5228 OK` confirms your Wi-Fi or mobile carrier is not blocking Google's push channel.

---

Made with ⚡ for Xiaomi HyperOS users
