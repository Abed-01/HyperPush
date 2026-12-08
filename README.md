<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="72" height="72" alt="HyperPush" />

# HyperPush

**Push notifications, made instant again.**

Built from the ground up for China ROMs — instant FCM delivery, permanent lock-screen call & alarm wake, and universal China-to-Global fixes with zero root required.

<p>
  <a href="https://github.com/Abed-01/HyperPush/releases/latest">
    <img src="https://img.shields.io/github/v/release/Abed-01/HyperPush?style=flat-square&logo=android&logoColor=white&label=Release&color=10B981" height="20" alt="Latest Release" />
  </a>
  <a href="https://github.com/RikkaApps/Shizuku/releases/latest">
    <img src="https://img.shields.io/badge/Shizuku-Supported-111318?style=flat-square&logo=lightning&logoColor=10B981" height="20" alt="Shizuku" />
  </a>
  <a href="https://t.me/hyperpush_support">
    <img src="https://img.shields.io/badge/Telegram-Channel-26A5E4?style=flat-square&logo=telegram&logoColor=white" height="20" alt="Telegram Channel" />
  </a>
  <a href="https://t.me/hyperpush_support_chat">
    <img src="https://img.shields.io/badge/Telegram-Chat-1E88E5?style=flat-square&logo=telegram&logoColor=white" height="20" alt="Telegram Chat" />
  </a>
  <a href="https://github.com/Abed-01/HyperPush/discussions">
    <img src="https://img.shields.io/badge/GitHub-Discussions-24292F?style=flat-square&logo=github&logoColor=white" height="20" alt="Discussions" />
  </a>
</p>

[Download APK](https://github.com/Abed-01/HyperPush/releases/latest) · [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) · [Discussions](https://github.com/Abed-01/HyperPush/discussions) · [Report an issue](https://github.com/Abed-01/HyperPush/issues)

</div>

---

HyperPush is a lightweight, native Android toolkit engineered to eliminate delayed notifications, missed lock-screen calls, and aggressive background kills on Chinese OEM ROMs — using **Shizuku** without unlocking your bootloader or rooting your phone.

## ❓ Why HyperPush?

| Benefit | Details |
| :--- | :--- |
| **Instant push delivery** | Locks Google GMS, GSF & Play Store across Doze, standby buckets (`EXEMPTED`), AppOps, and `netpolicy`, paired with an IPv4-first `mtalk4.google.com:5228` probe engine. |
| **Zero root required** | Powered by [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) for privileged shell commands, with a built-in **Normal** keep-alive fallback mode when Shizuku is unavailable. |
| **Multi-brand China ROM aware** | Automatically detects Xiaomi HyperOS CN, Vivo OriginOS CN, Oppo/OnePlus/Realme ColorOS CN, Honor MagicOS CN, and Global Android — adapting shortcuts, spam filters, and debloater lists automatically. |
| **Permanent call & alarm wake** | Wakes your lock screen reliably for incoming VoIP/messaging calls (WhatsApp, Telegram, Messenger) **and** clock alarms (including Google Clock) with 6-hour background permission auto-heal. |
| **Smart Offline Battery Guard** | Automatically skips WakeLocks and socket probes when offline (zero wasted battery), and triggers an instant `Online-Resume` reconnect nudge the moment Wi-Fi or mobile data returns. |
| **Ceramic Sculpted UI** | Native Jetpack Compose interface with Light/Obsidian Dark themes, Dual-Arc Power Core, Hero Twin 31-tick Heartbeat dial, 0ms-delay Parallax Deck navigation, and Pitch-OLED `LIVE CONSOLE`. |

---

## 🌍 Supported ROMs

| ROM / Brand | Auto-Detected | Adapted Features |
| :--- | :---: | :--- |
| **Xiaomi / Redmi / POCO** *(HyperOS CN)* | Yes | Dual Apps (`--user 999`), CN Debloater, GetApps/Browser spam & link hijack fix, MIUI shortcuts |
| **Vivo / iQOO** *(OriginOS CN)* | Yes | OriginOS Autostart & Battery deep-links, `com.bbk.appstore` / CN Browser spam & link hijack fix |
| **Oppo / OnePlus / Realme** *(ColorOS CN)* | Yes | ColorOS Startup & Battery deep-links, HeyTap Market / CN Browser spam & link hijack fix |
| **Honor** *(MagicOS CN)* | Yes | MagicOS Protect & Power deep-links, Honor AppMarket / Browser spam & link hijack fix |
| **Global Android / AOSP** | Yes | Full FCM stack lock, per-app `EXEMPTED` protection, Heartbeat dial, 4×1 Widget & Offline Guard |

---

## ✨ Features

| Area | Details |
| :--- | :--- |
| **Push Engine & Profiles** | **Shizuku (Pro)** & **Normal** modes with 1-tap **Daily / Ultra / Eco / Custom** profiles and automatic standby bucket-drift healing. |
| **China ROM Fixes** | **CN Bloat Cleaner** (100% reversible, anti-bootloop protected), **Silence Chinese Spam** (`POST_NOTIFICATION ignore`, zero debloat risk), **Fix Link Hijack** (open links in Chrome & Play Store), **Call & Alarm Wake**, and **Prevent App Freeze**. |
| **Google & Sync Tools** | Per-app **Download Guard**, **On-Demand Contacts Sync**, **Photos & Drive Sync**, **Gboard in Passwords**, and **SMS OTP Auto-Fill**. |
| **Battery & Heartbeat** | **Hero Twin** 31-tick Heartbeat Dial (`4m–16m` + `Automatic`), **Night Doze** custom hours, **Low-Battery Auto-Pause (`<15%`)**, **Deep-Only Doze**, **Silent Offline Guard**, and optional **Idle Scan Guard** (Wi-Fi/BLE background scans off). |
| **Home-Screen Widget & Tile** | **4×1 Ceramic / Obsidian Widget** showing live `5228` latency, protected count, and 1-tap **Heal** pill + Control Center **Quick Settings Tile**. |
| **Telemetry & Backup** | Pitch-OLED **LIVE CONSOLE** with emerald ECG trace, `GMS / GSF / 5228 / DOZE` health check, 7-cycle FCM Pulse, JSON Config Export/Import, and in-app GitHub Release updates. |

---

## 📥 Installation & Beginner Setup Guide

No PC and no root required. Follow these 5 quick steps to get instant notifications working in under 2 minutes.

### Step 1 — Download & Install HyperPush
1. Open [GitHub Releases](https://github.com/Abed-01/HyperPush/releases/latest) and expand **Assets**.
2. Download `HyperPush-v4.0.x-release.apk` and tap it to install.
3. If Android asks, enable **Allow from this source** (Install unknown apps).

> [!NOTE]
> Future updates will appear automatically inside HyperPush with a 1-tap **Download & Install** popup.

### Step 2 — Set Up Shizuku *(Recommended — Takes 1 Minute, No PC)*
Shizuku lets HyperPush apply deep notification fixes without rooting your phone. *(Don't want to use Shizuku? Skip to Step 3 and select **Normal** mode inside HyperPush.)*

1. Download and install the official [Shizuku APK from GitHub](https://github.com/RikkaApps/Shizuku/releases/latest).
2. Connect your phone to **Wi-Fi** (required for Wireless Debugging pairing).
3. Unlock **Developer Options**:
   - **Xiaomi / HyperOS:** *Settings → My device → Detailed info and specs → tap **OS version** 7 times*
   - **Vivo / Oppo / OnePlus / Honor / Other:** *Settings → About phone → Version → tap **Build number** 7 times*
4. Open **Settings → Additional settings → Developer options** and turn **ON**:
   - **USB debugging**
   - **Wireless debugging**
   - **USB debugging (Security settings)** *(Xiaomi / HyperOS only — required so Shizuku can run commands)*
5. Open **Shizuku** → tap **Pairing** → tap **Developer options** → tap **Wireless debugging** → tap **Pair device with pairing code**.
6. A **6-digit code** will appear on screen. Swipe down your notification shade, tap **Enter pairing code** on the Shizuku notification, and type those 6 digits.
7. Return to **Shizuku** and tap **Start**. In a few seconds it will say **`Shizuku is running`**.

### Step 3 — Link HyperPush & Protect Your Apps
1. Open **HyperPush**. A Shizuku permission popup will appear — tap **Allow all the time**.
2. The top-left status pill on Home will turn green and show **`SHIZUKU PRO`**.
3. Tap the **Apps** tab in the bottom dock.
4. Toggle **ON** the apps you never want delayed (WhatsApp, Telegram, Messenger, Gmail, banking apps — including cloned **Dual Apps** tagged `DUAL`), or tap a 1-tap preset like **`+ Messaging`**.
5. Tap **Apply All** in the top-right corner.

### Step 4 — Turn On the Engine & Verify
1. Return to **Home**, choose a profile (**Daily** is recommended for most users), and tap the big central **Power Core (`START` → `LIVE`)**.
2. Scroll down to **LIVE CONSOLE** and check for:
   - Green **`5228`** latency (e.g. `90ms`) — confirms Google's push port is open
   - **`DEEP OFF`** — confirms Deep Doze is bypassed

### Step 5 — One-Time China ROM Checklist *(Important)*
Chinese ROMs can still block cold background launches until allowed once in system settings. Open the **Monitor** tab → **Shortcuts** and set these for **HyperPush** and your 3–4 main messaging apps:

| Setting | Set To | Why |
| :--- | :--- | :--- |
| **Background Autostart** | `ON` | Lets apps wake up automatically after a reboot or screen-off |
| **Battery Optimization** | `No restrictions` | Stops the OEM battery saver from killing background push sockets |
| **Notification Access** | `ON` *(for HyperPush)* | Required for permanent **Call & Alarm Lock Wake** on lock screen |
| **Recent Apps Lock** | `Lock / Pin` HyperPush | Prevents Swipe-All-Clear from stopping HyperPush's watchdog |

> [!TIP]
> Add the **4×1 HyperPush Widget** to your home screen for live `5228` latency and 1-tap **Heal** anytime!

---

## 🔋 Recommended Settings

Tap **Settings (⚙)** in the top-right corner of **Home**:

| Setting | Recommended Value | Why |
| :--- | :--- | :--- |
| **Mode** | `Shizuku (Pro)` | Full Deep-Doze control + `EXEMPTED` app buckets |
| **Doze Level** | `Deep` | Keeps Light Doze active while preventing deep-sleep push delays |
| **Heartbeat Interval** | `Automatic (6m)` | Keeps NAT sockets alive without unnecessary wakeups |
| **Night Doze** | `ON` *(e.g. 12:00 AM – 7:00 AM)* | Pauses heartbeat overnight (~1–2% battery drain) |
| **Low-Battery Pause** | `ON` (`<15%`) | Automatically pauses probes when battery is low |

---

## ❓ Frequently Asked Questions

**What happens when I restart my phone?**  
Android resets Doze and stops Shizuku after a reboot. HyperPush automatically resumes its heartbeat schedule and sends a reminder notification. Just open **Shizuku → Start** (no re-pairing needed!) and HyperPush's **Auto-Reapply** will silently restore all your rules in seconds.

**Does HyperPush drain battery when my internet is off?**  
No. The built-in **Silent Smart Offline Guard** detects when Wi-Fi and Mobile Data are off and skips all WakeLocks and socket probes until internet returns.

**Why does `5228` appear in the Live Console and Widget?**  
Google Firebase Cloud Messaging (FCM) delivers push notifications over TCP port `5228` (`mtalk4.google.com`). A green `5228` readout confirms your Wi-Fi or mobile carrier is not blocking Google's push channel.

---

## 💬 Community & Project

| Topic | Details |
| :--- | :--- |
| **📢 Updates** | Follow release announcements and changelogs on [Telegram (@hyperpush_support)](https://t.me/hyperpush_support). |
| **💬 Support Chat** | Get setup help and share ROM results in [Telegram Group (@hyperpush_support_chat)](https://t.me/hyperpush_support_chat). |
| **💡 Discussions** | Share device reports and feature ideas in [GitHub Discussions](https://github.com/Abed-01/HyperPush/discussions). |
| **🐛 Bug Reports** | Open an issue on [GitHub Issues](https://github.com/Abed-01/HyperPush/issues) with your device model, ROM version, and a `LIVE CONSOLE` screenshot. |

---

<div align="center">
  <sub>Built with ⚡ for China ROM & Android users worldwide</sub>
</div>
