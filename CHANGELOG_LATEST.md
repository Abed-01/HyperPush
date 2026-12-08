## ⚡ HyperPush Key Updates

### ✨ New Features
- **Universal Multi-Brand China ROM Support:** Auto-detects Xiaomi HyperOS CN, Vivo OriginOS CN, Oppo/OnePlus/Realme ColorOS CN, Honor MagicOS CN & Global Android — adapting shortcuts, spam filters, and debloater lists automatically.
- **1-Tap Auto-Detect Guards:** **Call & Alarm Lock Wake**, **Download Guard**, **Photos & Drive Sync**, and **On-Demand Contacts** now automatically detect installed apps (including Dual Apps) with zero manual setup.
- **Silence Chinese Spam & Fix Link Hijack:** One-tap mute for CN OEM app stores/ads (zero debloat risk) and redirect web/store links cleanly to Chrome & Google Play.
- **Silent Smart Offline Guard & Idle Scan Guard:** Skips WakeLocks/probes while offline, auto-reconnects FCM on `Online-Resume`, and adds an optional toggle to disable background Wi-Fi/BLE scans.

### ⚙️ Core Engine Upgrades
- **IPv4-First FCM Probe & Auto Bucket-Drift Heal:** Prioritizes `mtalk4.google.com:5228` with automatic `5229 / 5230 / 443` fallback and periodic 6-hour standby bucket repair.
- **New App Auto-Suggest:** Automatically suggests protecting newly installed messaging and banking apps in Apps Guard.

### 🎨 UI & Motion Polish
- **Cleaner Layout:** Lean 2-mode Hero (`Shizuku Pro | Normal`), 4 collapsible Settings cards, brand-aware Monitor shortcuts, and icon + text Floating Dock.

### 🛠️ Critical Fixes
- Fixed Android 14–16 foreground service crash when enabling Heartbeat (`specialUse` FGS).
- Fixed duplicate heartbeat alarms, Night Doze pause, post-reboot heartbeat recovery, and widget heal timeout.
