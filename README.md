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

## 📥 Get HyperPush

| Step | Action |
| :--- | :--- |
| **1. Download** | Grab `HyperPush-v4.0.x-release.apk` from [GitHub Releases](https://github.com/Abed-01/HyperPush/releases/latest) and install it. |
| **2. Link Shizuku** | Install [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest), pair via **Wireless Debugging**, start Shizuku, and tap **Allow** inside HyperPush *(or switch to **Normal** mode without Shizuku)*. |
| **3. Protect Apps** | Open **Apps**, toggle your messaging/banking apps *(or tap a 1-tap preset)*, and tap **Apply All**. |
| **4. Start Engine** | Tap the central **Power Core (`START` → `LIVE`)** on **Home** and verify `5228 OK` in **LIVE CONSOLE**. |

> [!TIP]
> For best reliability on China ROMs, open **Monitor → Shortcuts** once and enable **Background Autostart**, set **Battery Optimization** to **No Restrictions**, and grant **Notification Access** for Call & Alarm Lock Wake.

---

## 🔋 Recommended Settings

| Setting | Recommended Value | Why |
| :--- | :--- | :--- |
| **Mode** | `Shizuku (Pro)` | Full Deep-Doze control + `EXEMPTED` app buckets |
| **Doze Level** | `Deep` | Keeps Light Doze active while preventing deep-sleep push delays |
| **Heartbeat Interval** | `Automatic (6m)` | Keeps NAT sockets alive without unnecessary wakeups |
| **Night Doze** | `ON` *(e.g. 12:00 AM – 7:00 AM)* | Pauses heartbeat overnight (~1–2% drain) |
| **Low-Battery Pause** | `ON` (`<15%`) | Automatically pauses probes when battery is low |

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
