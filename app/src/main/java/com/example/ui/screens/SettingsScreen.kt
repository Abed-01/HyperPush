package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.R
import com.example.data.HyperPushPreferences
import com.example.ui.HyperPushUiState
import com.example.ui.components.HeaderCircleIconButton
import com.example.ui.components.HyperCard
import com.example.ui.components.MonochromePillButton
import com.example.ui.components.MonochromeSwitch
import com.example.ui.theme.HyperPushTheme
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

private enum class SleepPickerTarget { START, END }

@Composable
fun SettingsScreen(
    uiState: HyperPushUiState,
    onNavigateBack: () -> Unit,
    onSleepScheduleEnabledChange: (Boolean) -> Unit,
    onSleepStartHourChange: (Int) -> Unit,
    onSleepEndHourChange: (Int) -> Unit,
    onLowBatteryPauseChange: (Boolean) -> Unit,
    onHeartbeatPingChange: (Boolean) -> Unit,
    onHeartbeatIntervalChange: (Int) -> Unit,
    onDisableDeepDozeChange: (Boolean) -> Unit,
    onDozeModeTypeChange: (String) -> Unit,
    onGoogleFcmLockChange: (Boolean) -> Unit,
    onDisableAppFreezerChange: (Boolean) -> Unit,
    onDownloadGuardChange: (Boolean) -> Unit,
    onCallWakeFixChange: (Boolean) -> Unit,
    onWifiAlwaysOnChange: (Boolean) -> Unit,
    onRamTuningChange: (Boolean) -> Unit,
    onAutoReapplyChange: (Boolean) -> Unit,
    onAdCleanerChange: (Boolean) -> Unit,
    onConfirmAdCleaner: () -> Unit,
    onDismissAdCleanerDialog: () -> Unit,
    onExportConfigClick: () -> Unit,
    onImportConfigClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onCheckUpdates: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    var pickerTarget by remember { mutableStateOf<SleepPickerTarget?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Back Header
        item(key = "settings_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeaderCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onNavigateBack,
                    testTag = "settings_back_button"
                )
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.primaryText
                )
            }
        }

        // Card 1: Battery & Sleep Guard
        item(key = "settings_battery_guard") {
            HyperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_battery_card"),
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_section_battery),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(14.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_sleep_title),
                    subtitle = stringResource(R.string.settings_sleep_desc),
                    checked = uiState.sleepScheduleEnabled,
                    onCheckedChange = onSleepScheduleEnabledChange,
                    testTag = "switch_sleep_schedule"
                )

                AnimatedVisibility(
                    visible = uiState.sleepScheduleEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SleepHourPill(
                            label = stringResource(
                                R.string.settings_sleep_start_fmt,
                                formatHour(uiState.sleepStartHour)
                            ),
                            onClick = { pickerTarget = SleepPickerTarget.START },
                            testTag = "sleep_start_hour_pill",
                            modifier = Modifier.weight(1f)
                        )
                        SleepHourPill(
                            label = stringResource(
                                R.string.settings_sleep_end_fmt,
                                formatHour(uiState.sleepEndHour)
                            ),
                            onClick = { pickerTarget = SleepPickerTarget.END },
                            testTag = "sleep_end_hour_pill",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_low_battery_title),
                    subtitle = stringResource(R.string.settings_low_battery_desc),
                    checked = uiState.lowBatteryPauseEnabled,
                    onCheckedChange = onLowBatteryPauseChange,
                    testTag = "switch_low_battery_pause"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                // Network-Aware AUTO ON status row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_network_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_network_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.subtleSurface)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_auto_on_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.primaryText
                        )
                    }
                }
            }
        }

        // Card 2: Engine Tuning
        item(key = "settings_engine_tuning") {
            HyperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_engine_card"),
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_section_engine),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(14.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_heartbeat_title),
                    subtitle = stringResource(R.string.settings_heartbeat_desc),
                    checked = uiState.heartbeatPing4m,
                    onCheckedChange = onHeartbeatPingChange,
                    testTag = "switch_heartbeat_ping"
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.settings_heartbeat_interval_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedText
                )
                Spacer(modifier = Modifier.height(8.dp))

                MonochromeSegmentedRow(
                    options = listOf("4m", "8m", "12m"),
                    selectedIndex = when (uiState.heartbeatIntervalMinutes) {
                        4 -> 0
                        12 -> 2
                        else -> 1
                    },
                    onSelect = { idx ->
                        val minutes = when (idx) {
                            0 -> 4
                            2 -> 12
                            else -> 8
                        }
                        onHeartbeatIntervalChange(minutes)
                    },
                    testTagPrefix = "heartbeat_interval"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 12.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_doze_blocker_title),
                    subtitle = stringResource(R.string.settings_doze_blocker_desc),
                    checked = uiState.disableDeepDoze,
                    onCheckedChange = onDisableDeepDozeChange,
                    testTag = "switch_disable_deep_doze"
                )

                Spacer(modifier = Modifier.height(10.dp))

                MonochromeSegmentedRow(
                    options = listOf(
                        stringResource(R.string.settings_doze_deep_only),
                        stringResource(R.string.settings_doze_all)
                    ),
                    selectedIndex = if (uiState.dozeModeType == HyperPushPreferences.DOZE_MODE_ALL) 1 else 0,
                    onSelect = { idx ->
                        val nextMode = if (idx == 1) {
                            HyperPushPreferences.DOZE_MODE_ALL
                        } else {
                            HyperPushPreferences.DOZE_MODE_DEEP_ONLY
                        }
                        onDozeModeTypeChange(nextMode)
                    },
                    testTagPrefix = "doze_mode"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 12.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.engine_fcm_lock_title),
                    subtitle = stringResource(R.string.engine_fcm_lock_desc),
                    checked = uiState.googleFcmLock,
                    onCheckedChange = onGoogleFcmLockChange,
                    testTag = "switch_google_fcm_lock"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_freezer_title),
                    subtitle = stringResource(R.string.settings_freezer_desc),
                    checked = uiState.disableAppFreezer,
                    onCheckedChange = onDisableAppFreezerChange,
                    testTag = "switch_disable_app_freezer"
                )
            }
        }

        // Card 3: China -> Global Fixes
        item(key = "settings_china_global_fixes") {
            HyperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_china_global_card"),
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_section_china_global),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(14.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_download_guard_title),
                    subtitle = stringResource(R.string.settings_download_guard_desc),
                    checked = uiState.downloadGuardEnabled,
                    onCheckedChange = onDownloadGuardChange,
                    testTag = "switch_download_guard"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_call_wake_title),
                    subtitle = stringResource(R.string.settings_call_wake_desc),
                    checked = uiState.callWakeFixEnabled,
                    onCheckedChange = onCallWakeFixChange,
                    testTag = "switch_call_wake_fix"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_wifi_always_on_title),
                    subtitle = stringResource(R.string.settings_wifi_always_on_desc),
                    checked = uiState.wifiAlwaysOnEnabled,
                    onCheckedChange = onWifiAlwaysOnChange,
                    testTag = "switch_wifi_always_on"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_ram_tuning_title),
                    subtitle = stringResource(R.string.settings_ram_tuning_desc),
                    checked = uiState.ramTuningEnabled,
                    onCheckedChange = onRamTuningChange,
                    testTag = "switch_ram_tuning"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_auto_reapply_title),
                    subtitle = stringResource(R.string.settings_auto_reapply_desc),
                    checked = uiState.autoReapplyOnShizuku,
                    onCheckedChange = onAutoReapplyChange,
                    testTag = "switch_auto_reapply_shizuku"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_ad_cleaner_title),
                    subtitle = stringResource(R.string.settings_ad_cleaner_desc),
                    checked = uiState.adCleanerEnabled,
                    onCheckedChange = onAdCleanerChange,
                    testTag = "switch_ad_cleaner"
                )
            }
        }

        // Card 4: Appearance & Updates (+ Backup & Restore Config)
        item(key = "settings_appearance_updates") {
            HyperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_appearance_card"),
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_section_appearance),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(14.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.settings_dark_theme_title),
                    subtitle = stringResource(R.string.settings_dark_theme_desc),
                    checked = uiState.isDarkTheme,
                    onCheckedChange = { onToggleTheme() },
                    testTag = "switch_dark_theme"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_backup_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_backup_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonochromePillButton(
                            text = stringResource(R.string.settings_backup_export),
                            onClick = onExportConfigClick,
                            modifier = Modifier.testTag("settings_export_config_button"),
                            containerColor = colors.subtleSurface,
                            contentColor = colors.primaryText,
                            horizontalPadding = 12.dp
                        )
                        MonochromePillButton(
                            text = stringResource(R.string.settings_backup_import),
                            onClick = onImportConfigClick,
                            modifier = Modifier.testTag("settings_import_config_button"),
                            containerColor = colors.pillSelectedBg,
                            contentColor = colors.pillSelectedText,
                            horizontalPadding = 12.dp
                        )
                    }
                }

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_check_updates_row")
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !uiState.isCheckingForUpdate, onClick = onCheckUpdates)
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.subtleSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = colors.primaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_check_updates_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.monitor_updates_version_fmt,
                                BuildConfig.VERSION_NAME
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (uiState.isCheckingForUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primaryText
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.subtleSurface)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.settings_version_badge_fmt,
                                    BuildConfig.VERSION_NAME
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily
                                ),
                                color = colors.primaryText
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (uiState.showAdCleanerConfirmDialog) {
        AdCleanerConfirmDialog(
            onConfirm = onConfirmAdCleaner,
            onDismiss = onDismissAdCleanerDialog
        )
    }

    val activeTarget = pickerTarget
    if (activeTarget != null) {
        val selectedHour = if (activeTarget == SleepPickerTarget.START) {
            uiState.sleepStartHour
        } else {
            uiState.sleepEndHour
        }
        SleepHourPickerDialog(
            title = if (activeTarget == SleepPickerTarget.START) {
                stringResource(R.string.settings_sleep_picker_start)
            } else {
                stringResource(R.string.settings_sleep_picker_end)
            },
            selectedHour = selectedHour,
            onSelectHour = { hour ->
                if (activeTarget == SleepPickerTarget.START) {
                    onSleepStartHourChange(hour)
                } else {
                    onSleepEndHourChange(hour)
                }
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null }
        )
    }
}

@Composable
private fun AdCleanerConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.card,
            contentColor = colors.primaryText,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.ad_cleaner_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Text(
                    text = stringResource(R.string.ad_cleaner_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MonochromePillButton(
                        text = stringResource(R.string.ad_cleaner_dialog_cancel),
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ad_cleaner_dialog_cancel_button"),
                        containerColor = colors.subtleSurface,
                        contentColor = colors.primaryText
                    )
                    MonochromePillButton(
                        text = stringResource(R.string.ad_cleaner_dialog_confirm),
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ad_cleaner_dialog_confirm_button"),
                        containerColor = colors.pillSelectedBg,
                        contentColor = colors.pillSelectedText
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText
            )
        }
        MonochromeSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescriptionText = title,
            testTag = testTag
        )
    }
}

@Composable
private fun MonochromeSegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    testTagPrefix: String
) {
    val colors = HyperPushTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.subtleSurface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = if (selected) colors.pillSelectedBg else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "seg_bg_$index"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) colors.pillSelectedText else colors.mutedText,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "seg_text_$index"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("${testTagPrefix}_$index")
                    .clip(CircleShape)
                    .background(bgColor)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = if (label.endsWith("m")) JetBrainsMonoFamily else MaterialTheme.typography.labelLarge.fontFamily,
                        fontSize = 12.sp
                    ),
                    color = textColor,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SleepHourPill(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = modifier
            .height(40.dp)
            .testTag(testTag)
            .clip(CircleShape)
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AccessTime,
            contentDescription = null,
            tint = colors.mutedText,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp
            ),
            color = colors.primaryText,
            maxLines = 1
        )
    }
}

@Composable
private fun SleepHourPickerDialog(
    title: String,
    selectedHour: Int,
    onSelectHour: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.card,
            contentColor = colors.primaryText,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(14.dp))

                // 6 rows x 4 columns = 24 hours
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 6) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 4) {
                                val hour = row * 4 + col
                                val isSelected = hour == selectedHour
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) colors.pillSelectedBg else colors.subtleSurface
                                        )
                                        .clickable { onSelectHour(hour) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = formatHour(hour),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp
                                        ),
                                        color = if (isSelected) colors.pillSelectedText else colors.primaryText,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatHour(hour: Int): String = String.format(Locale.US, "%02d:00", hour.coerceIn(0, 23))
