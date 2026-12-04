package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.core.ShizukuShellExecutor
import com.example.data.HyperPushPreferences
import com.example.ui.HyperPushUiState
import com.example.ui.components.FeaturePickerType
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.HeartbeatDialPanel
import com.example.ui.components.HyperCard
import com.example.ui.components.MonochromePillButton
import com.example.ui.components.MonochromeSwitch
import com.example.ui.theme.HyperPushTheme

private enum class SettingsModeTab {
    CONTROLS,
    HEARTBEAT
}

private enum class HourPickerTarget {
    START,
    END
}

@Composable
fun SettingsScreen(
    uiState: HyperPushUiState,
    onNavigateBack: () -> Unit,
    onOpenDebloater: () -> Unit,
    onOpenFeatureAppPicker: (FeaturePickerType) -> Unit,
    onDownloadGuardChange: (Boolean) -> Unit,
    onCallWakeFixChange: (Boolean) -> Unit,
    onPreventAppFreezeChange: (Boolean) -> Unit,
    onContactsSyncGuardChange: (Boolean) -> Unit,
    onTriggerContactsSyncNow: () -> Unit,
    onCloudBackupSyncChange: (Boolean) -> Unit,
    onGboardInPasswordsChange: (Boolean) -> Unit,
    onSmsOtpAutoFillChange: (Boolean) -> Unit,
    onGoogleAssistantDefaultChange: (Boolean) -> Unit,
    onSleepScheduleEnabledChange: (Boolean) -> Unit,
    onSleepStartHourChange: (Int) -> Unit,
    onSleepEndHourChange: (Int) -> Unit,
    onLowBatteryPauseChange: (Boolean) -> Unit,
    onWifiAlwaysOnChange: (Boolean) -> Unit,
    onAutoReapplyChange: (Boolean) -> Unit,
    onGoogleFcmLockChange: (Boolean) -> Unit,
    onDozeModeTypeChange: (String) -> Unit,
    onRamTuningChange: (Boolean) -> Unit,
    onHeartbeatPingChange: (Boolean) -> Unit,
    onHeartbeatIntervalChange: (Int) -> Unit,
    onToggleTheme: () -> Unit,
    onExportConfigClick: () -> Unit,
    onImportConfigClick: () -> Unit,
    onCheckUpdates: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(SettingsModeTab.CONTROLS) }
    var chinaToGlobalExpanded by rememberSaveable { mutableStateOf(true) }
    var batteryEngineExpanded by rememberSaveable { mutableStateOf(false) }
    var hourPickerTarget by remember { mutableStateOf<HourPickerTarget?>(null) }
    var showGoogleAppRequiredDialog by remember { mutableStateOf(false) }

    val activeGlobalCount = remember(
        uiState.downloadGuardEnabled,
        uiState.callWakeFixEnabled,
        uiState.preventAppFreezeEnabled,
        uiState.contactsSyncGuardEnabled,
        uiState.cloudBackupSyncEnabled,
        uiState.gboardInPasswordsEnabled,
        uiState.smsOtpAutoFillEnabled,
        uiState.googleAssistantDefault
    ) {
        listOf(
            uiState.downloadGuardEnabled,
            uiState.callWakeFixEnabled,
            uiState.preventAppFreezeEnabled,
            uiState.contactsSyncGuardEnabled,
            uiState.cloudBackupSyncEnabled,
            uiState.gboardInPasswordsEnabled,
            uiState.smsOtpAutoFillEnabled,
            uiState.googleAssistantDefault
        ).count { it }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 48.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header: Sculpted circular Back button on left; "Settings" + "HyperPush v3" on right
        item(key = "settings_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onNavigateBack,
                    testTag = "settings_back_button"
                )

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = stringResource(R.string.settings_version_edition),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }
            }
        }

        // Top Sculpted 2-Pill Switcher: Controls | Heartbeat
        item(key = "settings_mode_switcher") {
            SettingsTwoPillSwitcher(
                selected = activeTab,
                onSelect = { activeTab = it }
            )
        }

        if (activeTab == SettingsModeTab.HEARTBEAT) {
            item(key = "heartbeat_dial_panel") {
                HeartbeatDialPanel(
                    intervalMinutes = uiState.heartbeatIntervalMinutes,
                    heartbeatEnabled = uiState.heartbeatPing4m,
                    sleepScheduleEnabled = uiState.sleepScheduleEnabled,
                    sleepStartHour = uiState.sleepStartHour,
                    sleepEndHour = uiState.sleepEndHour,
                    lowBatteryPauseEnabled = uiState.lowBatteryPauseEnabled,
                    onIntervalChange = onHeartbeatIntervalChange,
                    onHeartbeatToggle = onHeartbeatPingChange,
                    onNightDozeToggle = onSleepScheduleEnabledChange,
                    onLowBatteryPauseToggle = onLowBatteryPauseChange
                )
            }
        } else {
            // Group 1 — China to Global (expanded by default)
            item(key = "group_china_to_global") {
                CollapsibleSettingsGroupCard(
                    title = stringResource(R.string.settings_group_china_global),
                    badgeText = "$activeGlobalCount/8",
                    expanded = chinaToGlobalExpanded,
                    onToggleExpand = { chinaToGlobalExpanded = !chinaToGlobalExpanded },
                    headerTestTag = "settings_group_china_global_header"
                ) {
                    // 1. CN Bloatware Cleaner + Open pill
                    SettingsActionRow(
                        title = stringResource(R.string.settings_cn_debloater_title),
                        subtitle = stringResource(R.string.settings_cn_debloater_desc),
                        actionLabel = stringResource(R.string.settings_action_open),
                        onActionClick = onOpenDebloater,
                        actionTestTag = "btn_open_cn_debloater"
                    )
                    GroupRowDivider()

                    // 2. Download Guard + Apps (N) + Switch
                    SettingsFeatureToggleRow(
                        title = stringResource(R.string.settings_download_guard_short),
                        subtitle = stringResource(R.string.settings_download_guard_sub),
                        appCount = uiState.downloadGuardApps.size,
                        onPickApps = { onOpenFeatureAppPicker(FeaturePickerType.DOWNLOAD_GUARD) },
                        checked = uiState.downloadGuardEnabled,
                        onCheckedChange = onDownloadGuardChange,
                        appsPillTestTag = "btn_apps_download_guard",
                        switchTestTag = "switch_download_guard"
                    )
                    GroupRowDivider()

                    // 3. Incoming Call Wake + Apps (N) + Switch
                    SettingsFeatureToggleRow(
                        title = stringResource(R.string.settings_call_wake_short),
                        subtitle = stringResource(R.string.settings_call_wake_sub),
                        appCount = uiState.callWakeApps.size,
                        onPickApps = { onOpenFeatureAppPicker(FeaturePickerType.CALL_WAKE) },
                        checked = uiState.callWakeFixEnabled,
                        onCheckedChange = onCallWakeFixChange,
                        appsPillTestTag = "btn_apps_call_wake",
                        switchTestTag = "switch_call_wake"
                    )
                    GroupRowDivider()

                    // 4. Prevent App Freeze + Apps (N) + Switch
                    SettingsFeatureToggleRow(
                        title = stringResource(R.string.settings_prevent_freeze_title),
                        subtitle = stringResource(R.string.settings_prevent_freeze_sub),
                        appCount = uiState.antiFreezeApps.size,
                        onPickApps = { onOpenFeatureAppPicker(FeaturePickerType.ANTI_FREEZE) },
                        checked = uiState.preventAppFreezeEnabled,
                        onCheckedChange = onPreventAppFreezeChange,
                        appsPillTestTag = "btn_apps_anti_freeze",
                        switchTestTag = "switch_prevent_freeze"
                    )
                    GroupRowDivider()

                    // 5. On-Demand Contacts + Apps (N) + Sync pill + Switch
                    SettingsFeatureToggleRow(
                        title = stringResource(R.string.settings_contacts_short),
                        subtitle = stringResource(R.string.settings_contacts_sub),
                        appCount = uiState.contactsGuardApps.size,
                        onPickApps = { onOpenFeatureAppPicker(FeaturePickerType.CONTACTS_GUARD) },
                        extraActionLabel = stringResource(R.string.settings_sync_pill),
                        onExtraActionClick = onTriggerContactsSyncNow,
                        extraActionTestTag = "btn_contacts_sync_now",
                        checked = uiState.contactsSyncGuardEnabled,
                        onCheckedChange = onContactsSyncGuardChange,
                        appsPillTestTag = "btn_apps_contacts_guard",
                        switchTestTag = "switch_contacts_guard"
                    )
                    GroupRowDivider()

                    // 6. Photos & Drive Sync + Apps (N) + Switch
                    SettingsFeatureToggleRow(
                        title = stringResource(R.string.settings_cloud_backup_title),
                        subtitle = stringResource(R.string.settings_cloud_backup_sub),
                        appCount = uiState.cloudBackupApps.size,
                        onPickApps = { onOpenFeatureAppPicker(FeaturePickerType.CLOUD_BACKUP) },
                        checked = uiState.cloudBackupSyncEnabled,
                        onCheckedChange = onCloudBackupSyncChange,
                        appsPillTestTag = "btn_apps_cloud_backup",
                        switchTestTag = "switch_cloud_backup"
                    )
                    GroupRowDivider()

                    // 7. Gboard in Passwords + Switch
                    SettingsSimpleToggleRow(
                        title = stringResource(R.string.settings_gboard_passwords_title),
                        subtitle = stringResource(R.string.settings_gboard_passwords_sub),
                        checked = uiState.gboardInPasswordsEnabled,
                        onCheckedChange = onGboardInPasswordsChange,
                        switchTestTag = "switch_gboard_passwords"
                    )
                    GroupRowDivider()

                    // 8. SMS OTP Auto-Fill + Switch
                    SettingsSimpleToggleRow(
                        title = stringResource(R.string.settings_sms_otp_title),
                        subtitle = stringResource(R.string.settings_sms_otp_sub),
                        checked = uiState.smsOtpAutoFillEnabled,
                        onCheckedChange = onSmsOtpAutoFillChange,
                        switchTestTag = "switch_sms_otp"
                    )
                    GroupRowDivider()

                    // 9. Google / Gemini Assistant (Replace Chinese XiaoAi)
                    SettingsIconToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.settings_google_assistant_title),
                        subtitle = stringResource(R.string.settings_google_assistant_sub),
                        checked = uiState.googleAssistantDefault,
                        onCheckedChange = { enabled ->
                            if (enabled && !ShizukuShellExecutor.isGoogleAppInstalled(context)) {
                                showGoogleAppRequiredDialog = true
                            } else {
                                onGoogleAssistantDefaultChange(enabled)
                            }
                        },
                        switchTestTag = "switch_google_assistant"
                    )
                }
            }

            // Group 2 — Battery & Engine (collapsed by default)
            item(key = "group_battery_engine") {
                CollapsibleSettingsGroupCard(
                    title = stringResource(R.string.settings_group_battery_engine),
                    badgeText = if (uiState.dozeModeType == HyperPushPreferences.DOZE_MODE_ALL) {
                        stringResource(R.string.settings_doze_all)
                    } else {
                        stringResource(R.string.settings_doze_deep_only)
                    },
                    expanded = batteryEngineExpanded,
                    onToggleExpand = { batteryEngineExpanded = !batteryEngineExpanded },
                    headerTestTag = "settings_group_battery_engine_header"
                ) {
                    // 1. Night Doze Schedule + start/end hour picker pills
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsSimpleToggleRow(
                            title = stringResource(R.string.settings_night_doze_title),
                            subtitle = stringResource(
                                R.string.settings_night_doze_range_fmt,
                                formatHourShort(uiState.sleepStartHour),
                                formatHourShort(uiState.sleepEndHour)
                            ),
                            checked = uiState.sleepScheduleEnabled,
                            onCheckedChange = onSleepScheduleEnabledChange,
                            switchTestTag = "switch_sleep_schedule"
                        )
                        if (uiState.sleepScheduleEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactChipButton(
                                    label = stringResource(
                                        R.string.settings_sleep_start_fmt,
                                        formatHourShort(uiState.sleepStartHour)
                                    ),
                                    onClick = { hourPickerTarget = HourPickerTarget.START },
                                    testTag = "btn_sleep_start_hour",
                                    modifier = Modifier.weight(1f)
                                )
                                CompactChipButton(
                                    label = stringResource(
                                        R.string.settings_sleep_end_fmt,
                                        formatHourShort(uiState.sleepEndHour)
                                    ),
                                    onClick = { hourPickerTarget = HourPickerTarget.END },
                                    testTag = "btn_sleep_end_hour",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    GroupRowDivider()

                    // 2. Low-Battery Pause
                    SettingsSimpleToggleRow(
                        title = stringResource(R.string.settings_low_battery_short),
                        subtitle = stringResource(R.string.settings_low_battery_sub),
                        checked = uiState.lowBatteryPauseEnabled,
                        onCheckedChange = onLowBatteryPauseChange,
                        switchTestTag = "switch_low_battery_pause"
                    )
                    GroupRowDivider()

                    // 3. Wi-Fi Always-On
                    SettingsSimpleToggleRow(
                        title = stringResource(R.string.settings_wifi_short),
                        subtitle = stringResource(R.string.settings_wifi_sub),
                        checked = uiState.wifiAlwaysOnEnabled,
                        onCheckedChange = onWifiAlwaysOnChange,
                        switchTestTag = "switch_wifi_always_on"
                    )
                    GroupRowDivider()

                    // 4. Auto-Reapply Shizuku
                    SettingsSimpleToggleRow(
                        title = stringResource(R.string.settings_auto_reapply_short),
                        subtitle = stringResource(R.string.settings_auto_reapply_sub),
                        checked = uiState.autoReapplyOnShizuku,
                        onCheckedChange = onAutoReapplyChange,
                        switchTestTag = "switch_auto_reapply"
                    )
                    GroupRowDivider()

                    // 5. Google FCM Stack Lock
                    SettingsSimpleToggleRow(
                        title = stringResource(R.string.settings_fcm_lock_short),
                        subtitle = stringResource(R.string.settings_fcm_lock_sub),
                        checked = uiState.googleFcmLock,
                        onCheckedChange = onGoogleFcmLockChange,
                        switchTestTag = "switch_google_fcm_lock"
                    )
                    GroupRowDivider()

                    // 6. Doze Level (Deep Only vs All Doze)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_doze_level_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primaryText
                            )
                            Text(
                                text = stringResource(R.string.settings_doze_level_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        DozeLevelTwoPill(
                            selectedMode = uiState.dozeModeType,
                            onSelect = onDozeModeTypeChange
                        )
                    }
                    GroupRowDivider()

                    // 7. RAM Killer Tuning (OFF by default)
                    SettingsSimpleToggleRow(
                        title = stringResource(R.string.settings_ram_tuning_short),
                        subtitle = stringResource(R.string.settings_ram_tuning_sub),
                        checked = uiState.ramTuningEnabled,
                        onCheckedChange = onRamTuningChange,
                        switchTestTag = "switch_ram_tuning"
                    )
                }
            }

            // Bottom Sculpted System & Updates Card
            item(key = "group_system_updates") {
                HyperCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_group_system_updates),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SettingsSimpleToggleRow(
                        title = stringResource(R.string.settings_dark_theme_title),
                        subtitle = stringResource(R.string.settings_dark_theme_desc),
                        checked = uiState.isDarkTheme,
                        onCheckedChange = { onToggleTheme() },
                        switchTestTag = "switch_settings_dark_theme"
                    )
                    GroupRowDivider()

                    // Config Backup (Export & Import JSON)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_config_backup_short),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primaryText
                            )
                            Text(
                                text = stringResource(R.string.settings_config_backup_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CompactChipButton(
                                label = stringResource(R.string.settings_backup_export),
                                onClick = onExportConfigClick,
                                testTag = "btn_export_config"
                            )
                            CompactChipButton(
                                label = stringResource(R.string.settings_backup_import),
                                onClick = onImportConfigClick,
                                testTag = "btn_import_config"
                            )
                        }
                    }
                    GroupRowDivider()

                    // Check for Updates
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_check_updates_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primaryText
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_version_label_fmt,
                                    BuildConfig.VERSION_NAME
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        MonochromePillButton(
                            text = if (uiState.isCheckingForUpdate) {
                                stringResource(R.string.monitor_checking_updates_btn)
                            } else {
                                stringResource(R.string.monitor_diag_check_btn)
                            },
                            onClick = { if (!uiState.isCheckingForUpdate) onCheckUpdates() },
                            filled = false,
                            leadingIcon = Icons.Rounded.Refresh,
                            modifier = Modifier.testTag("settings_check_updates_button"),
                            horizontalPadding = 14.dp,
                            height = 36.dp
                        )
                    }
                }
            }

            // Bottom Sculpted Community & Support Card
            item(key = "group_community_support") {
                HyperCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_group_community_support),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    SettingsExternalLinkRow(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        title = stringResource(R.string.settings_support_channel_title),
                        subtitle = stringResource(R.string.settings_support_channel_sub),
                        onClick = { openExternalUrl(context, TELEGRAM_SUPPORT_CHANNEL_URL) },
                        testTag = "settings_link_support_channel"
                    )

                    HorizontalDivider(
                        color = colors.divider,
                        modifier = Modifier.padding(start = 50.dp, top = 4.dp, bottom = 4.dp)
                    )

                    SettingsExternalLinkRow(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = stringResource(R.string.settings_discussion_group_title),
                        subtitle = stringResource(R.string.settings_discussion_group_sub),
                        onClick = { openExternalUrl(context, TELEGRAM_DISCUSSION_GROUP_URL) },
                        testTag = "settings_link_discussion_group"
                    )
                }
            }
        }
    }

    val target = hourPickerTarget
    if (target != null) {
        SleepHourPickerDialog(
            title = if (target == HourPickerTarget.START) {
                stringResource(R.string.settings_sleep_picker_start)
            } else {
                stringResource(R.string.settings_sleep_picker_end)
            },
            selectedHour = if (target == HourPickerTarget.START) uiState.sleepStartHour else uiState.sleepEndHour,
            onSelectHour = { hour ->
                if (target == HourPickerTarget.START) {
                    onSleepStartHourChange(hour)
                } else {
                    onSleepEndHourChange(hour)
                }
                hourPickerTarget = null
            },
            onDismiss = { hourPickerTarget = null }
        )
    }

    if (showGoogleAppRequiredDialog) {
        GoogleAppRequiredDialog(
            onDismiss = { showGoogleAppRequiredDialog = false },
            onOpenPlayStore = {
                showGoogleAppRequiredDialog = false
                openExternalUrl(context, PLAY_STORE_GOOGLE_APP_URL)
            }
        )
    }
}

@Composable
private fun SettingsTwoPillSwitcher(
    selected: SettingsModeTab,
    onSelect: (SettingsModeTab) -> Unit
) {
    val colors = HyperPushTheme.colors
    HyperCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 999.dp,
        contentPadding = PaddingValues(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SwitcherPillOption(
                label = stringResource(R.string.settings_tab_controls),
                selected = selected == SettingsModeTab.CONTROLS,
                onClick = { onSelect(SettingsModeTab.CONTROLS) },
                testTag = "settings_tab_controls",
                modifier = Modifier.weight(1f)
            )
            SwitcherPillOption(
                label = stringResource(R.string.settings_tab_heartbeat),
                selected = selected == SettingsModeTab.HEARTBEAT,
                onClick = { onSelect(SettingsModeTab.HEARTBEAT) },
                testTag = "settings_tab_heartbeat",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SwitcherPillOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.pillSelectedBg else colors.card.copy(alpha = 0f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "settings_switcher_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.pillSelectedText else colors.mutedText,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "settings_switcher_fg"
    )
    Box(
        modifier = modifier
            .testTag(testTag)
            .height(42.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun CollapsibleSettingsGroupCard(
    title: String,
    badgeText: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    headerTestTag: String,
    content: @Composable () -> Unit
) {
    val colors = HyperPushTheme.colors
    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "group_chevron_rotation"
    )

    HyperCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(headerTestTag)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleExpand)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.mutedText,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevronAngle)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    actionTestTag: String
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        MonochromePillButton(
            text = actionLabel,
            onClick = onActionClick,
            filled = true,
            modifier = Modifier.testTag(actionTestTag),
            horizontalPadding = 16.dp,
            height = 34.dp
        )
    }
}

@Composable
private fun SettingsFeatureToggleRow(
    title: String,
    subtitle: String,
    appCount: Int,
    onPickApps: () -> Unit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    appsPillTestTag: String,
    switchTestTag: String,
    extraActionLabel: String? = null,
    onExtraActionClick: (() -> Unit)? = null,
    extraActionTestTag: String? = null
) {
    val colors = HyperPushTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            MonochromeSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                contentDescriptionText = title,
                testTag = switchTestTag
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactChipButton(
                label = stringResource(R.string.settings_apps_count_pill_fmt, appCount),
                onClick = onPickApps,
                testTag = appsPillTestTag
            )
            if (extraActionLabel != null && onExtraActionClick != null && extraActionTestTag != null) {
                CompactChipButton(
                    label = extraActionLabel,
                    onClick = onExtraActionClick,
                    testTag = extraActionTestTag,
                    leadingIcon = Icons.Rounded.Sync
                )
            }
        }
    }
}

@Composable
private fun SettingsSimpleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        MonochromeSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescriptionText = title,
            testTag = switchTestTag
        )
    }
}

@Composable
private fun SettingsIconToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.subtleSurface)
                .border(1.dp, colors.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primaryText,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        MonochromeSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescriptionText = title,
            testTag = switchTestTag
        )
    }
}

@Composable
private fun CompactChipButton(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = modifier
            .testTag(testTag)
            .clip(CircleShape)
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.primaryText,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.primaryText,
            maxLines = 1
        )
    }
}

@Composable
private fun DozeLevelTwoPill(
    selectedMode: String,
    onSelect: (String) -> Unit
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        DozeModePill(
            label = stringResource(R.string.settings_doze_deep_only),
            selected = selectedMode == HyperPushPreferences.DOZE_MODE_DEEP_ONLY,
            onClick = { onSelect(HyperPushPreferences.DOZE_MODE_DEEP_ONLY) },
            testTag = "doze_mode_deep_only"
        )
        DozeModePill(
            label = stringResource(R.string.settings_doze_all),
            selected = selectedMode == HyperPushPreferences.DOZE_MODE_ALL,
            onClick = { onSelect(HyperPushPreferences.DOZE_MODE_ALL) },
            testTag = "doze_mode_all"
        )
    }
}

@Composable
private fun DozeModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    Box(
        modifier = Modifier
            .testTag(testTag)
            .clip(CircleShape)
            .background(if (selected) colors.pillSelectedBg else colors.subtleSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = if (selected) colors.pillSelectedText else colors.mutedText,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun GroupRowDivider() {
    val colors = HyperPushTheme.colors
    HorizontalDivider(
        color = colors.divider,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
private fun SleepHourPickerDialog(
    title: String,
    selectedHour: Int,
    onSelectHour: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val hours = remember { (0..23).toList() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.primaryText,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(hours) { hour ->
                    val isSelected = hour == selectedHour
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) colors.pillSelectedBg else colors.subtleSurface)
                            .border(
                                1.dp,
                                if (isSelected) colors.pillSelectedBg else colors.cardBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectHour(hour) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format("%02d:00", hour),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) colors.pillSelectedText else colors.primaryText
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    color = colors.mutedText
                )
            }
        }
    )
}

@Composable
private fun GoogleAppRequiredDialog(
    onDismiss: () -> Unit,
    onOpenPlayStore: () -> Unit
) {
    val colors = HyperPushTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        titleContentColor = colors.primaryText,
        textContentColor = colors.mutedText,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.google_app_required_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = stringResource(R.string.google_app_required_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_google_app_cancel")
            ) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    color = colors.mutedText
                )
            }
        },
        confirmButton = {
            MonochromePillButton(
                text = stringResource(R.string.google_app_required_open_store),
                onClick = onOpenPlayStore,
                filled = true,
                modifier = Modifier.testTag("dialog_google_app_play_store"),
                horizontalPadding = 16.dp,
                height = 38.dp
            )
        }
    )
}

private const val TELEGRAM_SUPPORT_CHANNEL_URL = "https://t.me/hyperpush_support"
private const val TELEGRAM_DISCUSSION_GROUP_URL = "https://t.me/hyperpush_support_chat"
private const val PLAY_STORE_GOOGLE_APP_URL =
    "https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox"

private fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Throwable) {
        // Ignore if no browser or Telegram client is available on device
    }
}

@Composable
private fun SettingsExternalLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.subtleSurface)
                .border(1.dp, colors.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primaryText,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.NorthEast,
            contentDescription = stringResource(R.string.cd_open_external_link),
            tint = colors.mutedText,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun formatHourShort(hour: Int): String {
    val safe = hour.coerceIn(0, 23)
    val amPm = if (safe < 12) "AM" else "PM"
    val h12 = when {
        safe == 0 -> 12
        safe > 12 -> safe - 12
        else -> safe
    }
    return "$h12:00 $amPm"
}
