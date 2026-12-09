# HyperPush — `LiveConsoleCard.kt` Compact HUD & Remove `Run Check`

Apply **only** the two cleanups below. Do **not** alter any background engine logic, Shizuku commands, or other Home/Settings components.

---

## 1. Remove `Run Check` from `HomeScreen.kt`
- Remove the `Run Check` pill button from `HomeHeader` in `app/src/main/java/com/example/ui/screens/HomeScreen.kt` (along with the `Run Check` 5-layer diagnostics `ModalBottomSheet` state/UI added for it).
- Restore `HomeHeader` to its clean original layout.

---

## 2. Compact HUD & Header Fix in `LiveConsoleCard.kt`
Update `app/src/main/java/com/example/ui/components/LiveConsoleCard.kt` while keeping the exact Pitch-OLED terminal style, timeline node design, and backend log formatting intact:

1. **Restore Top-Right Header (ECG Trace + `Run` Pill)**:
   - Keep the top header row strictly for:
     - **Left**: Glowing green status dot + `LIVE CONSOLE` title.
     - **Right**: Live green ECG waveform trace + `▶ Run` pill button.
   - Do **not** place `All | Heals | Errors | Copy` in the top header row, and do **not** push the ECG trace or `▶ Run` button down to the bottom footer.

2. **Make the `SOCKET | PINGS | DOZE` Bar Slim & Compact**:
   - Keep the exact 3-column `SOCKET | PINGS | DOZE` HUD style (`ConsoleHudFill`, `ConsoleHudBorder`, `ConsoleHudDivider`), but reduce its height significantly:
     - Change each column's padding from `padding(horizontal = 11.dp, vertical = 10.dp)` to `padding(horizontal = 9.dp, vertical = 5.dp)`.
     - Change internal `Arrangement.spacedBy(4.dp)` to `Arrangement.spacedBy(1.dp)`.
     - Change vertical divider padding from `padding(vertical = 8.dp)` to `padding(vertical = 4.dp)`.
     - Tighten `hudShape` corner radius slightly (e.g., `12.dp`) and use compact typography (`8.sp` uppercase label, `11.sp` bold value) so the entire bar looks sleek and low-profile.

3. **Clean Placement for `All | Heals | Errors | Copy`**:
   - Place the `All`, `Heals`, `Errors` filter pills (left) and `Copy` pill (right) in a single slim, low-height row (`height ~ 24.dp`, `fontSize = 10.sp`) directly **below** the compact `SOCKET | PINGS | DOZE` bar and **above** the timeline log list.
   - Keep the bottom footer strictly clean with `> mtalk4.google.com:5228 live` and the blinking block cursor.
