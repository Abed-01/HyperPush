package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DebloatAppItem
import com.example.data.DebloatCategory
import com.example.ui.theme.HyperPushTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CnDebloaterSheet(
    items: List<DebloatAppItem>,
    isScanning: Boolean,
    isRunningAction: Boolean,
    hasAlternativeKeyboard: Boolean,
    shizukuLinked: Boolean,
    savedCleanedBloatPackages: Set<String>,
    onTogglePackage: (DebloatAppItem) -> Unit,
    onCleanSafeAll: () -> Unit,
    onRecleanSaved: () -> Unit,
    onRestoreAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(DebloatCategory.ALL) }
    var showCleanSafeDialog by remember { mutableStateOf(false) }
    var showRestoreAllDialog by remember { mutableStateOf(false) }

    val cleanedCount = remember(items) { items.count { it.isRemoved } }
    val reappearedSavedCount = remember(items, savedCleanedBloatPackages, hasAlternativeKeyboard) {
        items.count { item ->
            !item.isRemoved &&
                item.packageName in savedCleanedBloatPackages &&
                (item.category != DebloatCategory.KEYBOARDS || hasAlternativeKeyboard)
        }
    }
    val filteredItems = remember(items, selectedCategory) {
        if (selectedCategory == DebloatCategory.ALL) items
        else items.filter { it.category == selectedCategory }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.debloat_sheet_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isScanning) {
                            stringResource(R.string.debloat_scanning)
                        } else {
                            stringResource(R.string.debloat_cleaned_count_fmt, cleanedCount, items.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }

                HeaderCircleIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    onClick = onDismiss,
                    testTag = "debloat_close_button"
                )
            }

            // Post-OTA 1-tap Re-Clean Saved pill when previously cleaned packages reappear
            if (!isScanning && reappearedSavedCount > 0) {
                MonochromePillButton(
                    text = stringResource(R.string.debloat_reclean_saved_fmt, reappearedSavedCount),
                    onClick = onRecleanSaved,
                    enabled = shizukuLinked && !isRunningAction,
                    filled = true,
                    leadingIcon = Icons.Rounded.CleaningServices,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debloat_reclean_saved_button"),
                    height = 42.dp
                )
            }

            // Action pills: Clean Safe & Restore All
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonochromePillButton(
                    text = stringResource(R.string.debloat_clean_safe),
                    onClick = { showCleanSafeDialog = true },
                    enabled = shizukuLinked && !isScanning && !isRunningAction && items.any { !it.isRemoved },
                    filled = true,
                    leadingIcon = Icons.Rounded.CleaningServices,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("debloat_clean_safe_button"),
                    height = 42.dp
                )
                MonochromePillButton(
                    text = stringResource(R.string.debloat_restore_all),
                    onClick = { showRestoreAllDialog = true },
                    enabled = shizukuLinked && !isScanning && !isRunningAction && cleanedCount > 0,
                    filled = false,
                    leadingIcon = Icons.Rounded.Restore,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("debloat_restore_all_button"),
                    height = 42.dp
                )
            }

            // Category filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DebloatFilterChip(
                    label = stringResource(R.string.debloat_cat_all),
                    selected = selectedCategory == DebloatCategory.ALL,
                    onClick = { selectedCategory = DebloatCategory.ALL },
                    testTag = "debloat_cat_all"
                )
                DebloatFilterChip(
                    label = stringResource(R.string.debloat_cat_daemons),
                    selected = selectedCategory == DebloatCategory.DAEMONS_ADS,
                    onClick = { selectedCategory = DebloatCategory.DAEMONS_ADS },
                    testTag = "debloat_cat_daemons"
                )
                DebloatFilterChip(
                    label = stringResource(R.string.debloat_cat_cn_apps),
                    selected = selectedCategory == DebloatCategory.CN_APPS,
                    onClick = { selectedCategory = DebloatCategory.CN_APPS },
                    testTag = "debloat_cat_cn_apps"
                )
                DebloatFilterChip(
                    label = stringResource(R.string.debloat_cat_keyboards),
                    selected = selectedCategory == DebloatCategory.KEYBOARDS,
                    onClick = { selectedCategory = DebloatCategory.KEYBOARDS },
                    testTag = "debloat_cat_keyboards"
                )
            }

            if (selectedCategory == DebloatCategory.KEYBOARDS && !hasAlternativeKeyboard) {
                HyperCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.debloat_keyboard_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                }
            }

            // Package list
            when {
                isScanning -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = colors.primaryText,
                            trackColor = colors.subtleSurface,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                filteredItems.isEmpty() -> {
                    HyperCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(vertical = 32.dp, horizontal = 18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.primaryText,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = stringResource(R.string.debloat_empty_state),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText
                            )
                            Text(
                                text = stringResource(R.string.debloat_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        items(filteredItems, key = { it.packageName }) { item ->
                            val keyboardBlocked = item.category == DebloatCategory.KEYBOARDS &&
                                !item.isRemoved &&
                                !hasAlternativeKeyboard
                            DebloatPackageRow(
                                item = item,
                                enabled = shizukuLinked && !isRunningAction && !keyboardBlocked,
                                onToggle = { onTogglePackage(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCleanSafeDialog) {
        AlertDialog(
            onDismissRequest = { showCleanSafeDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.primaryText,
            textContentColor = colors.mutedText,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = stringResource(R.string.debloat_clean_safe_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.debloat_clean_safe_dialog_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCleanSafeDialog = false
                        onCleanSafeAll()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.debloat_clean_safe),
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanSafeDialog = false }) {
                    Text(
                        text = stringResource(R.string.dialog_cancel),
                        color = colors.mutedText
                    )
                }
            }
        )
    }

    if (showRestoreAllDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreAllDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.primaryText,
            textContentColor = colors.mutedText,
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = stringResource(R.string.debloat_restore_all_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.debloat_restore_all_dialog_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestoreAllDialog = false
                        onRestoreAll()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.debloat_restore_all),
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreAllDialog = false }) {
                    Text(
                        text = stringResource(R.string.dialog_cancel),
                        color = colors.mutedText
                    )
                }
            }
        )
    }
}

@Composable
private fun DebloatFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.pillSelectedBg else colors.card,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "debloat_chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.pillSelectedText else colors.mutedText,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "debloat_chip_fg"
    )

    Box(
        modifier = Modifier
            .testTag(testTag)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (selected) bg else colors.cardBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun DebloatPackageRow(
    item: DebloatAppItem,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val colors = HyperPushTheme.colors
    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("debloat_row_${item.packageName}"),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = if (enabled) onToggle else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (item.isRemoved) colors.pillSelectedBg else colors.subtleSurface
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (item.isRemoved) {
                                stringResource(R.string.debloat_status_removed)
                            } else {
                                stringResource(R.string.debloat_status_active)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (item.isRemoved) colors.pillSelectedText else colors.mutedText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedText.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(2.dp))
            MonochromeSwitch(
                checked = item.isRemoved,
                onCheckedChange = { if (enabled) onToggle() },
                enabled = enabled,
                contentDescriptionText = item.title,
                testTag = "debloat_switch_${item.packageName}"
            )
        }
    }
}
