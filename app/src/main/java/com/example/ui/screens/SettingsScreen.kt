package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.components.FeaturePickerType
import com.example.ui.components.HeartbeatDialPanel
import com.example.ui.components.HyperCard
import com.example.ui.components.HyperIcons
import com.example.ui.components.MonochromeSwitch
import com.example.ui.components.ObsidianGroupIconWell
import com.example.ui.components.SculptedChevronWell
import com.example.ui.components.SculptedIconWell
import com.example.ui.components.SculptedStyle
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.components.bouncyPillPress
import com.example.ui.components.dropDownReveal
import com.example.ui.components.sculptedCard
import com.example.ui.theme.HyperPushTheme
import java.util.Locale

private const val SUPPORT_CHANNEL_URL = "https://t.me/hyperpush_support"
private const val DISCUSSION_GROUP_URL = "https://t.me/hyperpush_support_chat"

private enum class HourPickerTarget {
    NONE,
    START,
    END
}

private enum class SettingsSubTab {
    TWEAKS,
    HEARTBEAT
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
    // [DEMO 2] 120Hz App & Game Unlock callback
    onRefreshUnlockChange: (Boolean) -> Unit,
    // [DEMO 4] Silence Chinese Spam callback
    onSilenceCnSpamChange: (Boolean) -> Unit,
    // [DEMO 7] Fix Link Hijack callback
    onFixLinkHijackChange: (Boolean) -> Unit,
    onSleepScheduleEnabledChange: (Boolean) -> Unit,
    onSleepStartHourChange: (Int) -> Unit,
    onSleepEndHourChange: (Int) -> Unit,
    onLowBatteryPauseChange: (Boolean) -> Unit,
    onAutoReapplyChange: (Boolean) -> Unit,
    onGoogleFcmLockChange: (Boolean) -> Unit,
    onDozeModeTypeChange: (String) -> Unit,
    onDisableAppStandbyChange: (Boolean) -> Unit,
    onBypassPhantomKillerChange: (Boolean) -> Unit,
    onHeartbeatPingChange: (Boolean) -> Unit,
    onHeartbeatIntervalChange: (Int) -> Unit,
    onToggleTheme: () -> Unit,
    onExportConfigClick: () -> Unit,
    onImportConfigClick: () -> Unit,
    onCheckUpdates: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val colors = HyperPushTheme.colors
    val context = LocalContext.current
    var hourPickerTarget by remember { mutableStateOf(HourPickerTarget.NONE) }
    var activeSubTab by rememberSaveable { mutableStateOf(SettingsSubTab.TWEAKS) }
    // [DEMO 2] Confirmation dialog state when enabling 120Hz App & Game Unlock
    var showRefreshUnlockConfirmDialog by remember { mutableStateOf(false) }

    val activeChinaRomCount = listOf(
        uiState.silenceCnSpamEnabled,
        uiState.fixLinkHijackEnabled,
        uiState.callWakeFixEnabled,
        uiState.refreshUnlockEnabled,
        uiState.preventAppFreezeEnabled
    ).count { it }

    val activeGoogleSyncCount = listOf(
        uiState.downloadGuardEnabled,
        uiState.contactsSyncGuardEnabled,
        uiState.cloudBackupSyncEnabled,
        uiState.gboardInPasswordsEnabled,
        uiState.smsOtpAutoFillEnabled
    ).count { it }

    val controlsTabLabel = stringResource(R.string.settings_tab_controls)
    val heartbeatTabLabel = stringResource(R.string.settings_tab_heartbeat)
    val subTabLabels = remember(controlsTabLabel, heartbeatTabLabel) {
        listOf(controlsTabLabel, heartbeatTabLabel)
    }
    val subTabTags = remember {
        listOf("tab_settings_tweaks", "tab_settings_heartbeat")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 48.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsHeaderBar(
                onNavigateBack = onNavigateBack
            )
        }

        item {
            Box(modifier = Modifier.dropDownReveal(0)) {
                // Sculpted 2-Tab Pill: Controls | Heartbeat (pure text, smooth bouncy gliding capsule)
                SlidingSegmentedControl(
                    options = subTabLabels,
                    selectedIndex = if (activeSubTab == SettingsSubTab.TWEAKS) 0 else 1,
                    onSelect = { idx ->
                        activeSubTab = if (idx == 0) SettingsSubTab.TWEAKS else SettingsSubTab.HEARTBEAT
                    },
                    isDarkTrack = false,
                    optionTestTags = subTabTags,
                    height = 48.dp,
                    cornerRadius = 999.dp,
                    innerPadding = 4.dp,
                    fontSize = 13.sp
                )
            }
        }

        item {
            AnimatedContent(
                targetState = activeSubTab,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "settings_subtab_transition"
            ) { tab ->
                when (tab) {
                    SettingsSubTab.HEARTBEAT -> {
                        Box(modifier = Modifier.dropDownReveal(1)) {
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
                                onLowBatteryPauseToggle = onLowBatteryPauseChange,
                                onNightDozeCardClick = {
                                    hourPickerTarget = HourPickerTarget.START
                                }
                            )
                        }
                    }

                    SettingsSubTab.TWEAKS -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Accordion 1: China ROM Fixes (collapsed by default, 6 items)
                            Box(modifier = Modifier.dropDownReveal(1)) {
                                SettingsSectionCard(
                                    groupIcon = HyperIcons.GroupChinaGlobal,
                                    title = stringResource(R.string.settings_group_china_rom_fixes),
                                    badge = "$activeChinaRomCount/5",
                                    initiallyExpanded = false
                                ) {
                                    SettingsActionRow(
                                        icon = HyperIcons.CnBloatCleaner,
                                        title = stringResource(R.string.settings_cn_debloater_compact),
                                        description = stringResource(R.string.settings_desc_cn_bloat),
                                        statusPill = null,
                                        testTag = "row_open_cn_debloater",
                                        onClick = onOpenDebloater
                                    )

                                    SectionRowDivider()

                                    // [DEMO 4] Silence Chinese Spam
                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.SilenceCnSpam,
                                        title = stringResource(R.string.settings_silence_cn_spam_title),
                                        description = stringResource(R.string.settings_desc_silence_spam),
                                        checked = uiState.silenceCnSpamEnabled,
                                        testTag = "switch_silence_cn_spam",
                                        onCheckedChange = onSilenceCnSpamChange
                                    )

                                    SectionRowDivider()

                                    // [DEMO 7] Fix Link Hijack
                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.FixLinkHijack,
                                        title = stringResource(R.string.settings_fix_link_hijack_title),
                                        description = stringResource(R.string.settings_desc_fix_links),
                                        checked = uiState.fixLinkHijackEnabled,
                                        testTag = "switch_fix_link_hijack",
                                        onCheckedChange = onFixLinkHijackChange
                                    )

                                    SectionRowDivider()

                                    // [DEMO 4] Call & Alarm Wake
                                    SettingsFeatureToggleRow(
                                        icon = HyperIcons.IncomingCallWake,
                                        title = stringResource(R.string.settings_call_wake_compact),
                                        description = stringResource(R.string.settings_desc_call_wake),
                                        appCount = uiState.callWakeApps.size,
                                        hasWarning = uiState.callWakeBlockedApps.isNotEmpty() ||
                                            !uiState.miuiLockScreenPermGranted,
                                        onPickApps = {
                                            onOpenFeatureAppPicker(FeaturePickerType.CALL_WAKE)
                                        },
                                        pickButtonTag = "btn_pick_call_wake_apps",
                                        checked = uiState.callWakeFixEnabled,
                                        testTag = "switch_call_wake_fix",
                                        onCheckedChange = onCallWakeFixChange
                                    )

                                    SectionRowDivider()

                                    // [DEMO 2] 120Hz Unlock
                                    SettingsFeatureToggleRow(
                                        icon = HyperIcons.RefreshUnlock120Hz,
                                        title = stringResource(R.string.settings_refresh_unlock_compact),
                                        description = stringResource(R.string.settings_desc_120hz_unlock),
                                        appCount = uiState.refreshUnlockApps.size,
                                        activeBadge = if (uiState.refreshUnlockEnabled) {
                                            stringResource(R.string.settings_badge_120hz)
                                        } else {
                                            null
                                        },
                                        onPickApps = {
                                            onOpenFeatureAppPicker(FeaturePickerType.REFRESH_UNLOCK_120HZ)
                                        },
                                        pickButtonTag = "btn_pick_120hz_unlock_apps",
                                        checked = uiState.refreshUnlockEnabled,
                                        testTag = "switch_120hz_unlock",
                                        onCheckedChange = { nextChecked ->
                                            if (nextChecked) {
                                                showRefreshUnlockConfirmDialog = true
                                            } else {
                                                onRefreshUnlockChange(false)
                                            }
                                        }
                                    )

                                    SectionRowDivider()

                                    SettingsFeatureToggleRow(
                                        icon = HyperIcons.PreventAppFreeze,
                                        title = stringResource(R.string.settings_prevent_freeze_title),
                                        description = stringResource(R.string.settings_desc_prevent_freeze),
                                        appCount = uiState.antiFreezeApps.size,
                                        onPickApps = {
                                            onOpenFeatureAppPicker(FeaturePickerType.ANTI_FREEZE)
                                        },
                                        pickButtonTag = "btn_pick_anti_freeze_apps",
                                        checked = uiState.preventAppFreezeEnabled,
                                        testTag = "switch_prevent_app_freeze",
                                        onCheckedChange = onPreventAppFreezeChange
                                    )
                                }
                            }

                            // Accordion 2: Google & Sync Tools (collapsed by default, 5 items)
                            Box(modifier = Modifier.dropDownReveal(2)) {
                                SettingsSectionCard(
                                    groupIcon = HyperIcons.PhotosDriveSync,
                                    title = stringResource(R.string.settings_group_google_sync_tools),
                                    badge = "$activeGoogleSyncCount/5",
                                    initiallyExpanded = false
                                ) {
                                    SettingsFeatureToggleRow(
                                        icon = HyperIcons.DownloadGuard,
                                        title = stringResource(R.string.settings_download_guard_short),
                                        description = stringResource(R.string.settings_desc_download_guard),
                                        appCount = uiState.downloadGuardApps.size,
                                        onPickApps = {
                                            onOpenFeatureAppPicker(FeaturePickerType.DOWNLOAD_GUARD)
                                        },
                                        pickButtonTag = "btn_pick_download_guard_apps",
                                        checked = uiState.downloadGuardEnabled,
                                        testTag = "switch_download_guard",
                                        onCheckedChange = onDownloadGuardChange
                                    )

                                    SectionRowDivider()

                                    SettingsFeatureToggleRow(
                                        icon = HyperIcons.OnDemandContacts,
                                        title = stringResource(R.string.settings_contacts_short),
                                        description = stringResource(R.string.settings_desc_contacts_sync),
                                        appCount = uiState.contactsGuardApps.size,
                                        onPickApps = {
                                            onOpenFeatureAppPicker(FeaturePickerType.CONTACTS_GUARD)
                                        },
                                        pickButtonTag = "btn_pick_contacts_sync_apps",
                                        onQuickAction = onTriggerContactsSyncNow,
                                        quickActionTag = "btn_trigger_contacts_sync_now",
                                        quickActionCd = stringResource(R.string.cd_sync_contacts_now),
                                        checked = uiState.contactsSyncGuardEnabled,
                                        testTag = "switch_contacts_sync_guard",
                                        onCheckedChange = onContactsSyncGuardChange
                                    )

                                    SectionRowDivider()

                                    SettingsFeatureToggleRow(
                                        icon = HyperIcons.PhotosDriveSync,
                                        title = stringResource(R.string.settings_cloud_backup_title),
                                        description = stringResource(R.string.settings_desc_photos_drive),
                                        appCount = uiState.cloudBackupApps.size,
                                        onPickApps = {
                                            onOpenFeatureAppPicker(FeaturePickerType.CLOUD_BACKUP)
                                        },
                                        pickButtonTag = "btn_pick_cloud_backup_apps",
                                        checked = uiState.cloudBackupSyncEnabled,
                                        testTag = "switch_cloud_backup_sync",
                                        onCheckedChange = onCloudBackupSyncChange
                                    )

                                    SectionRowDivider()

                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.GboardPasswords,
                                        title = stringResource(R.string.settings_gboard_passwords_title),
                                        description = stringResource(R.string.settings_desc_gboard_pass),
                                        checked = uiState.gboardInPasswordsEnabled,
                                        testTag = "switch_gboard_in_passwords",
                                        onCheckedChange = onGboardInPasswordsChange
                                    )

                                    SectionRowDivider()

                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.SmsOtpAutoFill,
                                        title = stringResource(R.string.settings_sms_otp_title),
                                        description = stringResource(R.string.settings_desc_sms_otp),
                                        checked = uiState.smsOtpAutoFillEnabled,
                                        testTag = "switch_sms_otp_autofill",
                                        onCheckedChange = onSmsOtpAutoFillChange
                                    )
                                }
                            }

                            // Accordion 3: Battery & Engine (collapsed by default, 5 items)
                            Box(modifier = Modifier.dropDownReveal(3)) {
                                SettingsSectionCard(
                                    groupIcon = HyperIcons.GroupBatteryEngine,
                                    title = stringResource(R.string.settings_group_battery_engine),
                                    badge = if (uiState.sleepScheduleEnabled) {
                                        "${formatHour(uiState.sleepStartHour)}–${formatHour(uiState.sleepEndHour)}"
                                    } else {
                                        null
                                    },
                                    initiallyExpanded = false
                                ) {
                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.AutoReapplyShizuku,
                                        title = stringResource(R.string.settings_auto_reapply_compact),
                                        description = stringResource(R.string.settings_desc_auto_reapply),
                                        checked = uiState.autoReapplyOnShizuku,
                                        testTag = "switch_auto_reapply_shizuku",
                                        onCheckedChange = onAutoReapplyChange
                                    )

                                    SectionRowDivider()

                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.FcmStackLock,
                                        title = stringResource(R.string.settings_fcm_lock_compact),
                                        description = stringResource(R.string.settings_desc_fcm_lock),
                                        checked = uiState.googleFcmLock,
                                        testTag = "switch_settings_google_fcm",
                                        onCheckedChange = onGoogleFcmLockChange
                                    )

                                    SectionRowDivider()

                                    DozeModeLevelRow(
                                        dozeModeType = uiState.dozeModeType,
                                        onDozeModeTypeChange = onDozeModeTypeChange
                                    )

                                    SectionRowDivider()

                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.DisableAppStandby,
                                        title = stringResource(R.string.settings_disable_standby_compact),
                                        description = stringResource(R.string.settings_desc_standby_off),
                                        checked = uiState.disableAppStandbyEnabled,
                                        testTag = "switch_disable_app_standby",
                                        onCheckedChange = onDisableAppStandbyChange
                                    )

                                    SectionRowDivider()

                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.BypassPhantomKiller,
                                        title = stringResource(R.string.settings_phantom_killer_compact),
                                        description = stringResource(R.string.settings_desc_phantom_killer),
                                        checked = uiState.bypassPhantomKillerEnabled,
                                        testTag = "switch_bypass_phantom_killer",
                                        onCheckedChange = onBypassPhantomKillerChange
                                    )
                                }
                            }

                            // Accordion 4: System & Support (expanded by default)
                            Box(modifier = Modifier.dropDownReveal(4)) {
                                SettingsSectionCard(
                                    groupIcon = HyperIcons.GroupSystemSupport,
                                    title = stringResource(R.string.settings_group_system_support),
                                    badge = "v${BuildConfig.VERSION_NAME}",
                                    initiallyExpanded = true
                                ) {
                                    SettingsSimpleToggleRow(
                                        icon = HyperIcons.DarkTheme,
                                        title = stringResource(R.string.settings_dark_theme_title),
                                        description = stringResource(R.string.settings_desc_dark_theme),
                                        checked = uiState.isDarkTheme,
                                        testTag = "switch_settings_dark_theme",
                                        onCheckedChange = { onToggleTheme() }
                                    )

                                    SectionRowDivider()

                                    BackupImportExportRow(
                                        onExportClick = onExportConfigClick,
                                        onImportClick = onImportConfigClick
                                    )

                                    SectionRowDivider()

                                    SettingsActionRow(
                                        icon = HyperIcons.CheckUpdates,
                                        title = stringResource(R.string.settings_check_updates_title),
                                        description = stringResource(R.string.settings_desc_check_updates),
                                        statusPill = if (uiState.isCheckingUpdate) {
                                            stringResource(R.string.monitor_checking_updates_btn)
                                        } else {
                                            "v${BuildConfig.VERSION_NAME}"
                                        },
                                        testTag = "btn_check_for_updates",
                                        enabled = !uiState.isCheckingUpdate,
                                        onClick = onCheckUpdates
                                    )

                                    SectionRowDivider()

                                    SettingsActionRow(
                                        icon = HyperIcons.SupportChannel,
                                        title = stringResource(R.string.settings_support_channel_title),
                                        description = stringResource(R.string.settings_desc_support_channel),
                                        statusPill = null,
                                        testTag = "row_support_channel",
                                        onClick = { openExternalUrl(context, SUPPORT_CHANNEL_URL) }
                                    )

                                    SectionRowDivider()

                                    SettingsActionRow(
                                        icon = HyperIcons.DiscussionGroup,
                                        title = stringResource(R.string.settings_discussion_group_title),
                                        description = stringResource(R.string.settings_desc_discussion_group),
                                        statusPill = null,
                                        testTag = "row_discussion_group",
                                        onClick = { openExternalUrl(context, DISCUSSION_GROUP_URL) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Night Doze Start -> End time picker dialog triggered directly from Heartbeat tab card
    if (hourPickerTarget != HourPickerTarget.NONE) {
        val isPickingStart = hourPickerTarget == HourPickerTarget.START
        HourPickerDialog(
            title = if (isPickingStart) {
                stringResource(R.string.settings_sleep_picker_start)
            } else {
                stringResource(R.string.settings_sleep_picker_end)
            },
            selectedHour = if (isPickingStart) uiState.sleepStartHour else uiState.sleepEndHour,
            onSelectHour = { selected ->
                if (isPickingStart) {
                    onSleepStartHourChange(selected)
                    hourPickerTarget = HourPickerTarget.END
                } else {
                    onSleepEndHourChange(selected)
                    hourPickerTarget = HourPickerTarget.NONE
                }
            },
            onDismiss = { hourPickerTarget = HourPickerTarget.NONE }
        )
    }

    // [DEMO 2] Mandatory confirmation dialog explaining server-side game FPS caps require Root
    if (showRefreshUnlockConfirmDialog) {
        RefreshUnlockConfirmDialog(
            onConfirm = {
                showRefreshUnlockConfirmDialog = false
                onRefreshUnlockChange(true)
            },
            onDismiss = {
                showRefreshUnlockConfirmDialog = false
            }
        )
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

// [DEMO 2] Sculpted Ceramic confirmation dialog for 120Hz App & Game Unlock
@Composable
private fun RefreshUnlockConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        HyperCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dialog_120hz_confirm"),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(22.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SculptedIconWell(
                    icon = HyperIcons.RefreshUnlock120Hz,
                    active = true,
                    size = 38.dp,
                    iconSize = 18.dp
                )
                Text(
                    text = stringResource(R.string.refresh_unlock_dialog_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.primaryText
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.refresh_unlock_dialog_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedText
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("btn_120hz_cancel"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.refresh_unlock_dialog_cancel),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.primaryText
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.pillSelectedBg)
                        .clickable(onClick = onConfirm)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("btn_120hz_enable"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.refresh_unlock_dialog_confirm),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.pillSelectedText
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsHeaderBar(
    onNavigateBack: () -> Unit
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .sculptedCard(
                    cornerRadius = 999.dp,
                    isDark = colors.isDark,
                    style = SculptedStyle.ELEVATED_CIRCLE
                )
                .clip(CircleShape)
                .clickable(onClick = onNavigateBack)
                .testTag("btn_settings_back"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = colors.primaryText,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primaryText,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.settings_version_edition_fmt, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    groupIcon: ImageVector,
    title: String,
    badge: String?,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = HyperPushTheme.colors
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
        label = "settings_group_chevron_$title"
    )

    HyperCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                ObsidianGroupIconWell(
                    icon = groupIcon,
                    size = 34.dp,
                    iconSize = 16.dp
                )
                Text(
                    text = title.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.subtleSurface)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            ),
                            color = colors.primaryText,
                            maxLines = 1
                        )
                    }
                }
                SculptedChevronWell(rotationDegrees = chevronRotation)
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }
}

@Composable
private fun SectionRowDivider() {
    val colors = HyperPushTheme.colors
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 6.dp),
        thickness = 0.75.dp,
        color = colors.divider
    )
}

@Composable
private fun SettingsSimpleToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    statusPill: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SculptedIconWell(
                icon = icon,
                active = checked,
                size = 36.dp,
                iconSize = 18.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!statusPill.isNullOrBlank()) {
                        CompactStatusPill(label = statusPill)
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
private fun SettingsFeatureToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    appCount: Int,
    hasWarning: Boolean = false,
    activeBadge: String? = null,
    onPickApps: () -> Unit,
    pickButtonTag: String,
    onQuickAction: (() -> Unit)? = null,
    quickActionTag: String? = null,
    quickActionCd: String? = null,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = HyperPushTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPickApps)
            .padding(vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SculptedIconWell(
                    icon = icon,
                    active = checked,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!activeBadge.isNullOrBlank()) {
                            CompactStatusPill(label = activeBadge, emphasized = true)
                        }
                    }
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            MonochromeSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                contentDescriptionText = title,
                testTag = testTag
            )
        }

        // Clean secondary action chip strip aligned under title (keeps titles like "On-Demand Contacts" unobstructed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp, top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .bouncyPillPress()
                    .clip(CircleShape)
                    .background(
                        if (hasWarning) Color(0xFFF59E0B).copy(alpha = 0.14f)
                        else colors.subtleSurface
                    )
                    .border(
                        width = 1.dp,
                        color = if (hasWarning) Color(0xFFF59E0B) else colors.cardBorder,
                        shape = CircleShape
                    )
                    .clickable(onClick = onPickApps)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag(pickButtonTag),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hasWarning) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF59E0B))
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_apps_count_pill_fmt, appCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = if (hasWarning) Color(0xFFD97706) else colors.primaryText,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = HyperIcons.ChevronRightBold,
                        contentDescription = null,
                        tint = if (hasWarning) Color(0xFFD97706) else colors.mutedText,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (onQuickAction != null) {
                Box(
                    modifier = Modifier
                        .bouncyPillPress()
                        .clip(CircleShape)
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .clickable(onClick = onQuickAction)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .then(if (quickActionTag != null) Modifier.testTag(quickActionTag) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = HyperIcons.RefreshBold,
                            contentDescription = quickActionCd,
                            tint = colors.primaryText,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_sync_pill),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            ),
                            color = colors.primaryText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    statusPill: String?,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 3.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SculptedIconWell(
                icon = icon,
                active = true,
                size = 36.dp,
                iconSize = 18.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!statusPill.isNullOrBlank()) {
                        CompactStatusPill(label = statusPill)
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Icon(
            imageVector = HyperIcons.ChevronRightBold,
            contentDescription = null,
            tint = colors.mutedText.copy(alpha = 0.78f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun CompactStatusPill(
    label: String,
    emphasized: Boolean = false
) {
    val colors = HyperPushTheme.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (emphasized) colors.pillSelectedBg else colors.subtleSurface)
            .border(
                width = 1.dp,
                color = if (emphasized) colors.pillSelectedBg else colors.cardBorder,
                shape = CircleShape
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            color = if (emphasized) colors.pillSelectedText else colors.mutedText,
            maxLines = 1
        )
    }
}

@Composable
private fun DozeModeLevelRow(
    dozeModeType: String,
    onDozeModeTypeChange: (String) -> Unit
) {
    val colors = HyperPushTheme.colors
    val isAllDoze = dozeModeType == HyperPushPreferences.DOZE_MODE_ALL

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SculptedIconWell(
                icon = HyperIcons.DozeLevel,
                active = true,
                size = 36.dp,
                iconSize = 18.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_doze_level_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.settings_desc_doze_level),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.subtleSurface)
                .border(1.dp, colors.cardBorder, CircleShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val options = listOf(
                HyperPushPreferences.DOZE_MODE_DEEP_ONLY to stringResource(R.string.settings_doze_deep_compact),
                HyperPushPreferences.DOZE_MODE_ALL to stringResource(R.string.settings_doze_all_compact)
            )
            options.forEach { (key, label) ->
                val selected = (key == HyperPushPreferences.DOZE_MODE_ALL && isAllDoze) ||
                    (key == HyperPushPreferences.DOZE_MODE_DEEP_ONLY && !isAllDoze)

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) colors.pillSelectedBg else Color.Transparent)
                        .clickable { onDozeModeTypeChange(key) }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                        .testTag("chip_doze_mode_${key.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = if (selected) colors.pillSelectedText else colors.mutedText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupImportExportRow(
    onExportClick: () -> Unit,
    onImportClick: () -> Unit
) {
    val colors = HyperPushTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SculptedIconWell(
                icon = HyperIcons.ConfigBackup,
                active = true,
                size = 36.dp,
                iconSize = 18.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_config_backup_short),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.settings_desc_config_backup),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .bouncyPillPress()
                    .clip(CircleShape)
                    .background(colors.pillSelectedBg)
                    .clickable(onClick = onExportClick)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .testTag("btn_export_config"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.settings_backup_export),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = colors.pillSelectedText,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .bouncyPillPress()
                    .clip(CircleShape)
                    .background(colors.subtleSurface)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .clickable(onClick = onImportClick)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .testTag("btn_import_config"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.settings_backup_import),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = colors.primaryText,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HourPickerDialog(
    title: String,
    selectedHour: Int,
    onSelectHour: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        HyperCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hour_picker_dialog"),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.primaryText
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.subtleSurface)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = colors.mutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                maxItemsInEachRow = 4
            ) {
                for (hour in 0..23) {
                    val isSelected = hour == selectedHour
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) colors.pillSelectedBg else colors.subtleSurface
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.pillSelectedBg else colors.cardBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectHour(hour) }
                            .padding(vertical = 9.dp)
                            .testTag("hour_option_$hour"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatHour(hour),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isSelected) colors.pillSelectedText else colors.primaryText
                        )
                    }
                }
            }
        }
    }
}

private fun formatHour(hour: Int): String =
    String.format(Locale.US, "%02d:00", hour.coerceIn(0, 23))
