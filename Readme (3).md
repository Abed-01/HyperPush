&lt;div align=&quot;center&quot;&gt;

&lt;img src=&quot;app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png&quot; width=&quot;80&quot; alt=&quot;HyperPush Icon&quot; /&gt;

# HyperPush

**Push notifications, made instant again.**

Built from the ground up for China ROMs — instant FCM delivery, permanent lock-screen call & alarm wake, and universal China-to-Global fixes with **zero root required**.

&lt;p&gt;
  &lt;a href=&quot;https://github.com/Abed-01/HyperPush/releases/latest&quot;&gt;
    &lt;img src=&quot;https://img.shields.io/github/v/release/Abed-01/HyperPush?style=flat-square&amp;logo=android&amp;logoColor=white&amp;label=Release&amp;color=10B981&quot; alt=&quot;Latest Release&quot; /&gt;
  &lt;/a&gt;
  &lt;a href=&quot;https://github.com/RikkaApps/Shizuku/releases/latest&quot;&gt;
    &lt;img src=&quot;https://img.shields.io/badge/Shizuku-Supported-111318?style=flat-square&amp;logo=lightning&amp;logoColor=10B981&quot; alt=&quot;Shizuku&quot; /&gt;
  &lt;/a&gt;
  &lt;a href=&quot;https://t.me/hyperpush_support&quot;&gt;
    &lt;img src=&quot;https://img.shields.io/badge/Telegram-Channel-26A5E4?style=flat-square&amp;logo=telegram&amp;logoColor=white&quot; alt=&quot;Telegram Channel&quot; /&gt;
  &lt;/a&gt;
  &lt;a href=&quot;https://t.me/hyperpush_support_chat&quot;&gt;
    &lt;img src=&quot;https://img.shields.io/badge/Telegram-Chat-1E88E5?style=flat-square&amp;logo=telegram&amp;logoColor=white&quot; alt=&quot;Telegram Chat&quot; /&gt;
  &lt;/a&gt;
  &lt;a href=&quot;https://github.com/Abed-01/HyperPush/discussions&quot;&gt;
    &lt;img src=&quot;https://img.shields.io/badge/GitHub-Discussions-24292F?style=flat-square&amp;logo=github&amp;logoColor=white&quot; alt=&quot;Discussions&quot; /&gt;
  &lt;/a&gt;
&lt;/p&gt;

[Download APK](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FAbed-01%2FHyperPush%2Freleases%2Flatest) · [Shizuku](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FRikkaApps%2FShizuku%2Freleases%2Flatest) · [Discussions](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FAbed-01%2FHyperPush%2Fdiscussions) · [Report an issue](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FAbed-01%2FHyperPush%2Fissues)

&lt;/div&gt;

---

HyperPush is a lightweight, native Android toolkit engineered to eliminate delayed notifications, missed lock-screen calls, and aggressive background kills on Chinese OEM ROMs — using **Shizuku** without unlocking your bootloader or rooting your phone.

## ❓ Why HyperPush?

| Benefit | Details |
| :--- | :--- |
| **Instant push delivery** | Locks Google GMS, GSF & Play Store across Doze, standby buckets (`EXEMPTED`), AppOps, and `netpolicy`, paired with an IPv4-first `mtalk4.google.com:5228` probe engine. |
| **Zero root required** | Powered by [Shizuku](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FRikkaApps%2FShizuku%2Freleases%2Flatest) for privileged shell commands, with a built-in **Normal** keep-alive fallback mode when Shizuku is unavailable. |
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
| **1. Download** | Grab `HyperPush-v4.0.x-release.apk` from [GitHub Releases](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FAbed-01%2FHyperPush%2Freleases%2Flatest) and install it. |
| **2. Link Shizuku** | Install [Shizuku](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FRikkaApps%2FShizuku%2Freleases%2Flatest), pair via **Wireless Debugging**, start Shizuku, and tap **Allow** inside HyperPush *(or switch to **Normal** mode without Shizuku)*. |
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
| **📢 Updates** | Follow release announcements and changelogs on [Telegram (@hyperpush\_support)](https://www.google.com/search?q=https%3A%2F%2Ft.me%2Fhyperpush_support). |
| **💬 Support Chat** | Get setup help and share ROM results in [Telegram Group (@hyperpush\_support\_chat)](https://www.google.com/search?q=https%3A%2F%2Ft.me%2Fhyperpush_support_chat). |
| **💡 Discussions** | Share device reports and feature ideas in [GitHub Discussions](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FAbed-01%2FHyperPush%2Fdiscussions). |
| **🐛 Bug Reports** | Open an issue on [GitHub Issues](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2FAbed-01%2FHyperPush%2Fissues) with your device model, ROM version, and a `LIVE CONSOLE` screenshot. |

---

&lt;div align=&quot;center&quot;&gt;
  &lt;sub&gt;Built with ⚡ for China ROM &amp; Android users worldwide&lt;/sub&gt;
&lt;/div&gt;
