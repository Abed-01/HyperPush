package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.core.ShizukuState
import com.example.data.InstalledAppInfo
import com.example.ui.AppPresetCategory
import com.example.ui.AppsFilter
import com.example.ui.HyperPushUiState
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.HyperCard
import com.example.ui.components.MonochromePillButton
import com.example.ui.components.MonochromeSwitch
import com.example.ui.components.SculptedStyle
import com.example.ui.components.SlidingSegmentedControl
import com.example.ui.components.bouncyPillPress
import com.example.ui.components.dropDownReveal
import com.example.ui.components.sculptedCard
import com.example.ui.theme.HyperPushTheme

@Composable
fun AppsGuardScreen(
    uiState: HyperPushUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (AppsFilter) -> Unit,
    onToggleAppProtected: (String) -> Unit,
    onApplyPreset: (AppPresetCategory) -> Unit,
    onApplyAllClick: () -> Unit,
    onAcceptSuggestedApp: (String) -> Unit,
    onDismissSuggestedApp: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors
    val apps = uiState.filteredApps

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 130.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "apps_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.apps_header_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            R.string.apps_active_count_fmt,
                            uiState.activeProtectedCount
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText
                    )
                }

                MonochromePillButton(
                    text = stringResource(R.string.apps_apply_all),
                    onClick = onApplyAllClick,
                    modifier = Modifier.testTag("apps_apply_all_button"),
                    leadingIcon = Icons.Rounded.Check,
                    horizontalPadding = 16.dp
                )
            }
        }

        item(key = "apps_search_and_filters") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .dropDownReveal(0)
                    .padding(top = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonochromeSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChange
                )

                // High-contrast solid sculpted sliding filter switcher: All | Protected (| Dual)
                val allLabel = "${stringResource(R.string.apps_filter_all)} (${uiState.installedApps.size})"
                val protectedLabel = "${stringResource(R.string.apps_filter_protected)} (${uiState.activeProtectedCount})"
                val dualLabel = "${stringResource(R.string.apps_filter_dual)} (${uiState.dualAppsCount})"
                val filterLabels = remember(allLabel, protectedLabel, dualLabel, uiState.hasDualApps) {
                    buildList {
                        add(allLabel)
                        add(protectedLabel)
                        if (uiState.hasDualApps) {
                            add(dualLabel)
                        }
                    }
                }
                val filterTags = remember(uiState.hasDualApps) {
                    buildList {
                        add("filter_pill_all")
                        add("filter_pill_protected")
                        if (uiState.hasDualApps) {
                            add("filter_pill_dual")
                        }
                    }
                }
                val selectedFilterIdx = when (uiState.appsFilter) {
                    AppsFilter.ALL -> 0
                    AppsFilter.PROTECTED -> 1
                    AppsFilter.DUAL -> if (uiState.hasDualApps) 2 else 0
                }
                SlidingSegmentedControl(
                    options = filterLabels,
                    selectedIndex = selectedFilterIdx,
                    onSelect = { idx ->
                        val target = when (idx) {
                            0 -> AppsFilter.ALL
                            1 -> AppsFilter.PROTECTED
                            else -> AppsFilter.DUAL
                        }
                        onFilterChange(target)
                    },
                    isDarkTrack = false,
                    optionTestTags = filterTags,
                    height = 44.dp,
                    cornerRadius = 999.dp,
                    innerPadding = 4.dp,
                    fontSize = 12.sp
                )

                val suggestedApp = uiState.suggestedNewApp
                AnimatedVisibility(
                    visible = suggestedApp != null,
                    enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(160)) + shrinkVertically(tween(180))
                ) {
                    if (suggestedApp != null) {
                        SuggestedAppBannerCard(
                            app = suggestedApp,
                            onProtectClick = { onAcceptSuggestedApp(suggestedApp.uniqueKey) },
                            onDismissClick = { onDismissSuggestedApp(suggestedApp.packageName) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.apps_presets_label),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.6.sp
                        ),
                        color = colors.mutedText,
                        modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                    )
                    AppPresetCategory.entries.forEach { preset ->
                        QuickPresetChip(
                            label = "+ ${stringResource(preset.labelResId)}",
                            onClick = { onApplyPreset(preset) },
                            testTag = "preset_chip_${preset.name.lowercase()}"
                        )
                    }
                }
            }
        }

        if (uiState.isLoadingApps) {
            item(key = "apps_loading") {
                HyperCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .dropDownReveal(1),
                    contentPadding = PaddingValues(vertical = 40.dp, horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.primaryText,
                            trackColor = colors.subtleSurface,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = stringResource(R.string.apps_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText
                        )
                    }
                }
            }
        } else if (apps.isEmpty()) {
            item(key = "apps_empty") {
                HyperCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .dropDownReveal(1),
                    contentPadding = PaddingValues(vertical = 36.dp, horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.subtleSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = colors.mutedText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = when {
                                uiState.appsFilter == AppsFilter.PROTECTED && uiState.searchQuery.isBlank() ->
                                    stringResource(R.string.apps_empty_protected)
                                uiState.appsFilter == AppsFilter.DUAL && uiState.searchQuery.isBlank() ->
                                    stringResource(R.string.apps_empty_dual)
                                else -> stringResource(R.string.apps_empty_search)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = apps,
                key = { _, app -> app.uniqueKey }
            ) { index, app ->
                val isProtected = app.uniqueKey in uiState.protectedPackages
                val bucketLabel = if (isProtected && uiState.shizukuState == ShizukuState.LINKED) {
                    uiState.appStandbyBuckets[app.uniqueKey]
                } else {
                    null
                }
                val revealModifier = if (index < 6) {
                    Modifier.dropDownReveal((index + 1).coerceAtMost(5))
                } else {
                    Modifier
                }
                AppGuardRowCard(
                    app = app,
                    isProtected = isProtected,
                    bucketLabel = bucketLabel,
                    onToggle = { onToggleAppProtected(app.uniqueKey) },
                    modifier = revealModifier
                )
            }
        }
    }
}

@Composable
private fun MonochromeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val colors = HyperPushTheme.colors
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .sculptedCard(
                cornerRadius = 18.dp,
                isDark = colors.isDark,
                style = SculptedStyle.COMPACT
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(shape)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.mutedText,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.apps_search_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.mutedText
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.primaryText),
                cursorBrush = SolidColor(colors.primaryText),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_search_input")
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier
                    .testTag("apps_search_clear_button")
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                    tint = colors.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        }
    }
}

@Composable
private fun QuickPresetChip(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .bouncyPillPress(interactionSource)
            .testTag(testTag)
            .clip(CircleShape)
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.primaryText,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SuggestedAppBannerCard(
    app: InstalledAppInfo,
    onProtectClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    val colors = HyperPushTheme.colors

    HyperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("suggested_app_banner_card"),
        cornerRadius = 22.dp,
        style = SculptedStyle.COMPACT,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppDrawableIcon(
                drawable = app.icon,
                bitmap = app.iconBitmap,
                contentDescription = app.label,
                size = 40.dp,
                cornerRadius = 11.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.apps_suggest_detected_fmt, app.label),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.apps_suggest_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            MonochromePillButton(
                text = stringResource(R.string.apps_suggest_protect_btn),
                onClick = onProtectClick,
                modifier = Modifier.testTag("suggested_app_protect_button"),
                horizontalPadding = 14.dp
            )

            IconButton(
                onClick = onDismissClick,
                modifier = Modifier
                    .testTag("suggested_app_dismiss_button")
                    .size(48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.subtleSurface)
                        .border(1.dp, colors.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_dismiss_suggested_app),
                        tint = colors.mutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AppGuardRowCard(
    app: InstalledAppInfo,
    isProtected: Boolean,
    bucketLabel: String?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HyperPushTheme.colors

    HyperCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_row_${app.uniqueKey}"),
        cornerRadius = 22.dp,
        style = SculptedStyle.COMPACT,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // REAL original full-color app icon (zero tint or monochrome filter, pre-rasterized on IO)
            AppDrawableIcon(
                drawable = app.icon,
                bitmap = app.iconBitmap,
                contentDescription = app.label,
                size = 44.dp,
                cornerRadius = 12.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isDualApp) {
                        DualAppBadge()
                    }
                    if (isProtected && !bucketLabel.isNullOrBlank()) {
                        LiveBucketPill(bucketLabel = bucketLabel)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val isExemptBucket = bucketLabel.equals("EXEMPT", ignoreCase = true)
                Text(
                    text = when {
                        isProtected && app.isDualApp && isExemptBucket ->
                            stringResource(R.string.apps_status_protected_exempt_dual)
                        isProtected && app.isDualApp ->
                            stringResource(R.string.apps_status_protected_dual)
                        isProtected && isExemptBucket ->
                            stringResource(R.string.apps_status_protected_exempt)
                        isProtected ->
                            stringResource(R.string.apps_status_protected)
                        app.isDualApp ->
                            "user ${app.userId} · ${app.packageName}"
                        else ->
                            app.packageName
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isProtected) colors.primaryText.copy(alpha = 0.78f) else colors.mutedText,
                    fontWeight = if (isProtected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            MonochromeSwitch(
                checked = isProtected,
                onCheckedChange = { onToggle() },
                contentDescriptionText = app.label,
                testTag = "switch_app_${app.uniqueKey}"
            )
        }
    }
}

@Composable
private fun LiveBucketPill(bucketLabel: String) {
    val colors = HyperPushTheme.colors
    val isRestricted = bucketLabel == "RARE" || bucketLabel == "RESTRICTED"
    val bgColor = if (isRestricted) {
        colors.primaryText.copy(alpha = 0.14f)
    } else {
        colors.subtleSurface
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, colors.cardBorder, CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = bucketLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.5.sp,
                letterSpacing = 0.5.sp
            ),
            color = colors.primaryText,
            maxLines = 1
        )
    }
}

@Composable
private fun DualAppBadge() {
    val colors = HyperPushTheme.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.subtleSurface)
            .border(1.dp, colors.cardBorder, CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.badge_dual),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp
            ),
            color = colors.primaryText,
            maxLines = 1
        )
    }
}
