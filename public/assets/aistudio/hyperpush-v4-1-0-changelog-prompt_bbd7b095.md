# Update `CHANGELOG_LATEST.md` for HyperPush v4.1.0

Update **only** `CHANGELOG_LATEST.md` at the repository root with the exact content below. Do **not** modify any Kotlin, XML, Gradle, or workflow files.

```markdown
## HyperPush v4.1.0

### Smart Auto-Pause & Alerts
- **Thermal Backoff**: Pauses on high heat with user alert; auto-resumes when cool.
- **Smart DND Sync**: Auto-pauses in DND and resumes when it ends.
- **Battery Saver Chill**: Pauses on Battery Saver or low battery; resumes on charge.
- **Shizuku Drop Alert**: 1-tap notification to restart Shizuku if it stops.
- **New App Auto-Guard**: 1-tap prompt to protect newly installed apps.
- **Unlock-Burst Detector**: Flags apps with delayed unlock notifications for 1-tap protection.
- **Release Update Alert**: 1-time notification when a new GitHub version drops.

### Under-the-Hood Engine
- **Post-Update Re-Guard**: Silently restores protection after app updates.
- **GMS Ghost Kill Watchdog**: Detects PowerKeeper GMS kills and wakes FCM.
- **Network Re-Anchor**: Re-connects TCP `5228` on VPN, Wi-Fi login, SIM switch, and Airplane exit.
- **Dual-Stack IPv4/IPv6 Probe**: Falls back to IPv6 `5228` on IPv6-only 5G carriers.
- **Flaky-Signal Backoff**: Reduces dead-zone retries after 3 consecutive timeouts.
- **Data Saver & Hibernation Shield**: Keeps GMS and guarded apps whitelisted and un-hibernated.
- **FCM Pipe Pinning & Self-Immunize**: Pins GMS/GSF `ACTIVE` and locks HyperPush's own alarms.
- **Work Profile & Daily Auto-Healer**: Supports Work Profiles and heals drifted apps once daily.
- **Zero-Touch Recovery & Boot Settle**: Auto-recovers on Shizuku restart and delays post-boot commands.

### Bug Fixes
- **Heartbeat Persistence**: Service restarts no longer cancel scheduled heartbeat alarms.
- **Thread-Safe Telemetry**: Synchronized background updates for logs and 24h uptime.
```