package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InstalledAppInfo
import com.example.ui.theme.HyperPushTheme

enum class FeaturePickerType(
    val titleRes: Int,
    val subtitleRes: Int
) {
    DOWNLOAD_GUARD(
        titleRes = R.string.picker_download_title,
        subtitleRes = R.string.picker_download_subtitle
    ),
    CALL_WAKE(
        titleRes = R.string.picker_call_wake_title,
        subtitleRes = R.string.picker_call_wake_subtitle
    ),
    ANTI_FREEZE(
        titleRes = R.string.picker_anti_freeze_title,
        subtitleRes = R.string.picker_anti_freeze_subtitle
    ),
    CLOUD_BACKUP(
        titleRes = R.string.picker_cloud_backup_title,
        subtitleRes = R.string.picker_cloud_backup_subtitle
    ),
    CONTACTS_GUARD(
        titleRes = R.string.picker_contacts_guard_title,
        subtitleRes = R.string.picker_contacts_guard_subtitle
    ),
    // [DEMO 2] 120Hz App & Game Unlock per-app/game picker
    REFRESH_UNLOCK_120HZ(
        titleRes = R.string.picker_refresh_unlock_title,
        subtitleRes = R.string.picker_refresh_unlock_subtitle
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureAppPickerSheet(
    pickerType: FeaturePickerType,
    installedApps: List<InstalledAppInfo>,
    initialSelectedKeys: Set<String>,
    onConfirmSelection: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    callWakeBlockedApps: Set<String> = emptySet(),
    isApplying: Boolean = false,
    onOpenAppPermissions: (packageName: String) -> Unit = {}
) {
    val colors = HyperPushTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedKeys by remember(pickerType, initialSelectedKeys) {
        mutableStateOf(initialSelectedKeys)
    }

    val filteredApps = remember(installedApps, searchQuery, selectedKeys) {
        val q = searchQuery.trim()
        installedApps
            .filter { app ->
                q.isEmpty() ||
                    app.label.contains(q, ignoreCase = true) ||
                    app.packageName.contains(q, ignoreCase = true) ||
                    (app.isDualApp && "dual".contains(q, ignoreCase = true))
            }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { it.uniqueKey in selectedKeys }
                    .thenBy { it.label.lowercase() }
            )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.primaryText,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(pickerType.titleRes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(pickerType.subtitleRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }

                HeaderCircleIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    onClick = onDismiss,
                    testTag = "feature_picker_close"
                )
            }

            // Search input
            val searchShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(searchShape)
                    .background(colors.card)
                    .border(1.dp, colors.cardBorder, searchShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.mutedText,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.apps_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.primaryText),
                        cursorBrush = SolidColor(colors.primaryText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feature_picker_search")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = colors.mutedText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // App list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApps, key = { it.uniqueKey }) { app ->
                    val isSelected = app.uniqueKey in selectedKeys
                    val toggle = {
                        selectedKeys = if (isSelected) {
                            selectedKeys - app.uniqueKey
                        } else {
                            selectedKeys + app.uniqueKey
                        }
                    }

                    HyperCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feature_picker_row_${app.uniqueKey}"),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        onClick = toggle
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppDrawableIcon(
                                drawable = app.icon,
                                bitmap = app.iconBitmap,
                                contentDescription = app.label,
                                size = 40.dp,
                                cornerRadius = 11.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (app.isDualApp) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(colors.subtleSurface)
                                                .border(1.dp, colors.cardBorder, CircleShape)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.badge_dual),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = colors.primaryText
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            MonochromeSwitch(
                                checked = isSelected,
                                onCheckedChange = { toggle() },
                                contentDescriptionText = app.label,
                                testTag = "feature_picker_switch_${app.uniqueKey}"
                            )
                        }

                        val showPermissionsPill = pickerType == FeaturePickerType.CALL_WAKE &&
                            isSelected &&
                            app.uniqueKey in callWakeBlockedApps
                        AnimatedVisibility(
                            visible = showPermissionsPill,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 52.dp, top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .testTag("feature_picker_permissions_${app.uniqueKey}")
                                        .clip(CircleShape)
                                        .background(colors.subtleSurface)
                                        .border(1.dp, colors.cardBorder, CircleShape)
                                        .clickable { onOpenAppPermissions(app.packageName) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.picker_permissions_btn),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.primaryText
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.NorthEast,
                                        contentDescription = stringResource(R.string.cd_open_app_permissions),
                                        tint = colors.primaryText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Footer: Selected count + Done pill button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = stringResource(R.string.picker_selected_count_fmt, selectedKeys.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primaryText
                    )
                }

                MonochromePillButton(
                    text = stringResource(R.string.picker_done),
                    onClick = { if (!isApplying) onConfirmSelection(selectedKeys) },
                    filled = true,
                    enabled = !isApplying,
                    leadingIcon = Icons.Rounded.Check,
                    modifier = Modifier.testTag("feature_picker_done"),
                    horizontalPadding = 22.dp,
                    height = 42.dp
                )
            }
        }
    }
}
