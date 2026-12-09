# HyperPush — Dark Mode Sculpted Depth + 4 Visible UX Upgrades

Implement **only** the Dark Mode Sculpted Shadow/Light Depth upgrade and the 4 visible UI features below. Do **not** modify any background engine logic, Shizuku commands, or existing Light Mode card/pill physics (`SlidingSegmentedControl.kt` overshoot must remain untouched). Keep **pure `DM Sans` typography** (Monospace ONLY inside `LIVE CONSOLE` log lines) and **ZERO emojis** anywhere in the UI.

---

## 1. Dark Mode Sculpted Shadow & Light Depth (`SculptedModifiers.kt` & `Theme.kt`)

Currently, `sculptedCard(...)` in `app/src/main/java/com/example/ui/components/SculptedModifiers.kt` only runs the dual `BlurMaskFilter` pillow-sculpt path when `!isDark`, causing Dark Mode cards to fall back to flat `Modifier.shadow(...)` that disappears against the `#0B0D12` OLED canvas.

**Update `sculptedCard(...)` so Dark Mode (`isDark == true`) uses the same cached dual-layer `BlurMaskFilter` depth architecture:**

* Apply the dual-layer `BlurMaskFilter` path to Dark Mode cards (`MAJOR`, `COMPACT`, `DIAL_CORE`, `ELEVATED_CIRCLE`) as well:
  1. **Top-left subtle rim glow**: `Color(0xFF2D374E).copy(alpha = 0.42f)` with `8.dp` blur, offset `-3.dp, -3.dp` (gives a crisp tactile ceramic edge without washing out the dark theme).
  2. **Bottom-right deep ambient shadow**: `Color(0xFF000000).copy(alpha = 0.78f)` with `11.dp`–`12.dp` blur (`9.dp` for `COMPACT`/`ELEVATED_CIRCLE`), offset `6.dp, 8.dp` (`4.dp, 6.dp` for `COMPACT`/`ELEVATED_CIRCLE`).
  3. **145° Dark Ceramic Pillow Fill Gradient**: `Color(0xFF1A202C)` → `Color(0xFF12161F)` against the `#0B0D12` background canvas.
  4. **Directional `1.dp` Top-Left Rim**: `Brush.linearGradient` from `Color.White.copy(alpha = 0.14f)` (top-left) to `Color.White.copy(alpha = 0.02f)` (bottom-right).
* Ensure `LiveConsoleCard.kt` and `ObsidianHeroCard` keep their Pitch-OLED contrast (`#05070B` / `#090C12`) while sitting cleanly with the updated `COMPACT` / `MAJOR` dark sculpted depth.

---

## 2. Home: Live Connection Quality Pill + `Run Check` Diagnostics Sheet (`HomeScreen.kt`, `HyperPushViewModel.kt`)

1. **Connection Quality Pill (`ObsidianHeroCard`)**:

   * Place a compact status pill (`Solid`, `Flaky`, or `Paused`) right beside the `5228 · XX ms` pill inside `ObsidianHeroCard`.
   * Derive state directly from existing `uiState`:
     * **`Paused`** (amber/red tint): when heartbeat is OFF, Sleep/DND paused, or Shizuku is disconnected.
     * **`Flaky`** (amber tint): when latest `5228` latency > `250 ms` or last probe failed/timed out.
     * **`Solid`** (emerald tint): when active and latest `5228` probe succeeded under `250 ms`.

2. **`Run Check` Pill + 5-Layer System Diagnostics Modal (`HomeHeader`)**:

   * Add a compact sculpted pill button labeled **`Run Check`** on the right side of `HomeHeader` (matching `SculptedStyle.COMPACT`).
   * Tapping **`Run Check`** opens a clean `ModalBottomSheet` (styled in Ceramic Sculpted Light / Dark) that runs a live 5-row check and displays real status badges:
     1. **Shizuku Binder** (`Active` / `Disconnected`)
     2. **TCP 5228 Reachability** (`XX ms` / `Timeout`)
     3. **Self-Immunity** (Exact Alarm + Doze Whitelist status)
     4. **GMS Pipe (`com.google.android.gms`)** (`ACTIVE` / `Restricted`)
     5. **Guarded Apps** (`N Protected`)

---

## 3. Home: `LIVE CONSOLE` Filter Pills & 1-Tap Copy (`LiveConsoleCard.kt`)

* In the `LIVE CONSOLE` header row (right side of `LIVE CONSOLE` title), add 3 tiny dark pill filters + a 1-tap `Copy` button:
  * **`All`** (default, shows all log entries)
  * **`Heals`** (filters entries containing heal, re-apply, resume, or whitelist actions)
  * **`Errors`** (filters entries containing fail, error, timeout, kill, or dropped)
  * **`Copy`**: copies the currently filtered log lines to `LocalClipboardManager` and briefly changes label to **`Copied`** for `1.5s`.

---

## 4. Settings → Heartbeat: `24h Uptime Strip` (`HeartbeatDialPanel.kt`, `HyperPushPreferences.kt`)

* Directly below the **`Hero Twin`** 360° Heartbeat dial in the `Heartbeat` tab of `SettingsScreen`, add a compact sculpted card titled **`24h Uptime`** with a right-aligned health percentage (e.g. `96% Healthy`).
* Render a single horizontal row of **24 slim rounded vertical bars** (one per hour `00:00`–`23:00`):
  * **Green (`#10B981`)**: active/healthy pulses recorded in that hour.
  * **Amber (`#F59E0B`)**: paused (Night Doze / Sleep / DND / Battery).
  * **Red (`#EF4444`)**: offline, `5228` timeout, or Shizuku drop.
  * **Muted Track**: no data yet.
* Tapping any bar highlights it and updates a single compact line below the strip showing that hour's exact time and summary (e.g. `15:00 · Active · 46 ms avg`).
* Persist the lightweight 24-hour bucket summary (`hour -> state + avgMs`) in `HyperPushPreferences` using a small JSON string or 24-entry array.

---

## 5. `2×1` Compact Home-Screen Widget (`HyperPushWidgetProvider.kt`, `AndroidManifest.xml`)

* Keep the existing `4×1` `HyperPushWidgetProvider` untouched, and add a second compact **`2×1`** widget provider (`HyperPushCompactWidgetProvider` + `res/xml/hyperpush_compact_widget_info.xml` with `minWidth="110dp"`, `minHeight="40dp"`, `targetCellWidth="2"`, `targetCellHeight="1"`).
* Layout (`res/layout/widget_hyperpush_compact.xml`):
  * Single compact rounded card supporting Light Ceramic (`#F5F7FB` / `#111318` text) and Dark Obsidian (`#121620` / `#F4F6FA` text) via `night` resource qualifiers.
  * Left side: status label (`Solid` / `Flaky` / `Paused`) above live latency (`46 ms`).
  * Right side: compact 1-tap **`Heal`** pill button that triggers the same broadcast heal/pulse action as the `4×1` widget without blocking the main thread (`goAsync()`).