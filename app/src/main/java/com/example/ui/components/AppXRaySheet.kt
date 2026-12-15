package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppXRayMetric
import com.example.core.AppXRayReport
import com.example.core.XRayStatus
import com.example.data.InstalledAppInfo
import com.example.ui.theme.HyperPushTheme
import kotlinx.coroutines.delay

private val XRayEmeraldLight = Color(0xFF059669)
private val XRayEmeraldDark = Color(0xFF34D399)
private val XRayAmberLight = Color(0xFFD97706)
private val XRayAmberDark = Color(0xFFFBBF24)
private val XRayRedLight = Color(0xFFDC2626)
private val XRayRedDark = Color(0xFFF87171)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppXRaySheet(
    app: InstalledAppInfo,
    report: AppXRayReport?,
    isLoading: Boolean,
    isFixing: Boolean,
    onFixNow: () -> Unit,
    onBuildDebugSummary: (InstalledAppInfo, AppXRayReport?) -> String,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    var copiedRecently by remember(app.uniqueKey) { mutableStateOf(false) }

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(2_000L)
            copiedRecently = false
        }
    }

    val isBusy = isLoading || isFixing
    val allClear = !isBusy && report?.allClear == true
    val emerald = if (colors.isDark) XRayEmeraldDark else XRayEmeraldLight
    val amber = if (colors.isDark) XRayAmberDark else XRayAmberLight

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
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Full-color app icon + app title + package + status pill + close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppDrawableIcon(
                    drawable = app.icon,
                    bitmap = app.iconBitmap,
                    contentDescription = app.label,
                    size = 44.dp,
                    cornerRadius = 13.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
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
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_dual),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = colors.primaryText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HeaderCircleIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    onClick = onDismiss,
                    testTag = "xray_sheet_close_button"
                )
            }

            // Subtitle + Overall Status Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.xray_sheet_subtitle),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp
                    ),
                    color = colors.mutedText
                )

                val summaryLabel = when {
                    isBusy -> stringResource(R.string.xray_status_checking)
                    allClear -> stringResource(R.string.xray_status_all_clear)
                    else -> stringResource(R.string.xray_status_needs_fix)
                }
                val summaryAccent = when {
                    isBusy -> colors.mutedText
                    allClear -> emerald
                    else -> amber
                }
                val summaryBg by animateColorAsState(
                    targetValue = if (isBusy) colors.subtleSurface else summaryAccent.copy(alpha = 0.14f),
                    label = "xray_summary_bg"
                )
                val summaryBorder by animateColorAsState(
                    targetValue = if (isBusy) colors.cardBorder else summaryAccent.copy(alpha = 0.34f),
                    label = "xray_summary_border"
                )

                Row(
                    modifier = Modifier
                        .testTag("xray_overall_status_pill")
                        .clip(CircleShape)
                        .background(summaryBg)
                        .border(1.dp, summaryBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            strokeWidth = 1.6.dp,
                            color = colors.primaryText
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(summaryAccent)
                        )
                    }
                    Text(
                        text = summaryLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = if (isBusy) colors.primaryText else summaryAccent,
                        maxLines = 1
                    )
                }
            }

            // 4 Live X-Ray Diagnostic Rows
            HyperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("xray_metrics_card"),
                cornerRadius = 24.dp,
                style = SculptedStyle.COMPACT,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                XRayMetricRow(
                    title = stringResource(R.string.xray_row_doze_title),
                    subtitle = stringResource(R.string.xray_row_doze_sub),
                    metric = report?.dozeWhitelist,
                    isBusy = isBusy,
                    testTag = "xray_row_doze"
                )
                HorizontalDivider(
                    color = colors.cardBorder.copy(alpha = 0.65f),
                    thickness = 1.dp
                )
                XRayMetricRow(
                    title = stringResource(R.string.xray_row_bucket_title),
                    subtitle = stringResource(R.string.xray_row_bucket_sub),
                    metric = report?.standbyBucket,
                    isBusy = isBusy,
                    testTag = "xray_row_bucket"
                )
                HorizontalDivider(
                    color = colors.cardBorder.copy(alpha = 0.65f),
                    thickness = 1.dp
                )
                XRayMetricRow(
                    title = stringResource(R.string.xray_row_appop_title),
                    subtitle = stringResource(R.string.xray_row_appop_sub),
                    metric = report?.backgroundAppOp,
                    isBusy = isBusy,
                    testTag = "xray_row_appop"
                )
                HorizontalDivider(
                    color = colors.cardBorder.copy(alpha = 0.65f),
                    thickness = 1.dp
                )
                XRayMetricRow(
                    title = stringResource(R.string.xray_row_datasaver_title),
                    subtitle = stringResource(R.string.xray_row_datasaver_sub),
                    metric = report?.dataSaverBypass,
                    isBusy = isBusy,
                    testTag = "xray_row_datasaver"
                )
            }

            // Bottom Action Buttons: Primary Fix Now + Secondary Copy Debug Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonochromePillButton(
                    text = when {
                        isFixing -> stringResource(R.string.xray_btn_fixing)
                        allClear -> stringResource(R.string.xray_status_all_clear)
                        else -> stringResource(R.string.xray_btn_fix_now)
                    },
                    onClick = onFixNow,
                    enabled = !isBusy,
                    filled = true,
                    containerColor = if (allClear) emerald else null,
                    contentColor = if (allClear) Color.White else null,
                    leadingIcon = if (allClear) Icons.Rounded.Check else Icons.Rounded.Bolt,
                    height = 48.dp,
                    horizontalPadding = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("xray_fix_now_button")
                )

                MonochromePillButton(
                    text = if (copiedRecently) {
                        stringResource(R.string.xray_btn_copied)
                    } else {
                        stringResource(R.string.xray_btn_copy_debug)
                    },
                    onClick = {
                        val summary = onBuildDebugSummary(app, report)
                        clipboardManager.setText(AnnotatedString(summary))
                        copiedRecently = true
                    },
                    enabled = true,
                    filled = false,
                    leadingIcon = if (copiedRecently) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    height = 48.dp,
                    horizontalPadding = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("xray_copy_debug_button")
                )
            }
        }
    }
}

@Composable
private fun XRayMetricRow(
    title: String,
    subtitle: String,
    metric: AppXRayMetric?,
    isBusy: Boolean,
    testTag: String
) {
    val colors = HyperPushTheme.colors
    val emerald = if (colors.isDark) XRayEmeraldDark else XRayEmeraldLight
    val amber = if (colors.isDark) XRayAmberDark else XRayAmberLight
    val red = if (colors.isDark) XRayRedDark else XRayRedLight

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                ),
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (isBusy || metric == null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.subtleSurface)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 1.8.dp,
                    color = colors.primaryText
                )
            }
        } else {
            val badgeAccent = when (metric.status) {
                XRayStatus.OK -> emerald
                XRayStatus.WARN -> amber
                XRayStatus.RESTRICTED -> red
                XRayStatus.UNKNOWN -> colors.mutedText
            }
            val badgeBg = when (metric.status) {
                XRayStatus.UNKNOWN -> colors.subtleSurface
                else -> badgeAccent.copy(alpha = 0.14f)
            }
            val badgeBorder = when (metric.status) {
                XRayStatus.UNKNOWN -> colors.cardBorder
                else -> badgeAccent.copy(alpha = 0.34f)
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, CircleShape)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = metric.value,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.3.sp
                    ),
                    color = badgeAccent,
                    maxLines = 1
                )
            }
        }
    }
}
