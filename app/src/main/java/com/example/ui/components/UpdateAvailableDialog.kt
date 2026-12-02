package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.core.ReleaseUpdateInfo
import com.example.ui.theme.HyperPushTheme
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun UpdateAvailableDialog(
    updateInfo: ReleaseUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Float?,
    onSkip: () -> Unit,
    onLater: () -> Unit,
    onUpdate: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val changelogText = updateInfo.changelog.ifBlank {
        stringResource(R.string.update_dialog_changelog_empty)
    }

    Dialog(
        onDismissRequest = { if (!isDownloading) onLater() },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("update_available_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = colors.card,
            contentColor = colors.primaryText,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.subtleSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.update_dialog_title_fmt,
                                updateInfo.versionName
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.update_dialog_version_transition_fmt,
                                BuildConfig.VERSION_NAME,
                                updateInfo.versionName
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily
                            ),
                            color = colors.mutedText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable GitHub Release changelog box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp, max = 220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.subtleSurface)
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("update_dialog_changelog")
                ) {
                    Text(
                        text = changelogText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.primaryText
                    )
                }

                if (isDownloading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    val progressLabel = if (downloadProgress != null) {
                        stringResource(
                            R.string.update_dialog_downloading_pct_fmt,
                            (downloadProgress * 100f).roundToInt().coerceIn(0, 100)
                        )
                    } else {
                        stringResource(R.string.update_dialog_downloading)
                    }
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily
                        ),
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (downloadProgress != null) {
                        LinearProgressIndicator(
                            progress = { downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .testTag("update_download_progress"),
                            color = colors.pillSelectedBg,
                            trackColor = colors.chartTrack,
                            strokeCap = StrokeCap.Round
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .testTag("update_download_progress"),
                            color = colors.pillSelectedBg,
                            trackColor = colors.chartTrack,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isDownloading) 0.45f else 1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("update_dialog_skip_button")
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(enabled = !isDownloading, onClick = onSkip)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.update_dialog_skip),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.mutedText,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonochromePillButton(
                            text = stringResource(R.string.update_dialog_later),
                            onClick = { if (!isDownloading) onLater() },
                            modifier = Modifier.testTag("update_dialog_later_button"),
                            containerColor = colors.subtleSurface,
                            contentColor = colors.primaryText,
                            horizontalPadding = 16.dp
                        )

                        MonochromePillButton(
                            text = stringResource(R.string.update_dialog_update),
                            onClick = { if (!isDownloading) onUpdate() },
                            modifier = Modifier.testTag("update_dialog_update_button"),
                            containerColor = colors.pillSelectedBg,
                            contentColor = colors.pillSelectedText,
                            horizontalPadding = 18.dp
                        )
                    }
                }
            }
        }
    }
}
