package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.BuildConfig
import com.example.R
import com.example.core.PushMode
import com.example.core.RomType
import com.example.ui.HyperPushUiState
import com.example.ui.theme.HyperPushTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ShareCardMuted = Color(0xFF8E8E98)
private val ShareCardTileBg = Color(0xFF1D1E24)
private val ShareCardBorder = Color(0x14FFFFFF)
private val ShareCardRingTrack = Color(0x22FFFFFF)
private val ShareCardDotGreen = Color(0xFF22C55E)

private data class SetupCardSnapshot(
    val versionLabel: String,
    val romBadge: String,
    val deviceModel: String,
    val readinessTitle: String,
    val readinessScore: Int,
    val checksPassed: Int,
    val checksTotal: Int,
    val latencyLabel: String,
    val port5228Online: Boolean,
    val fcmPort: Int,
    val engineSummary: String,
    val protectedAppsText: String,
    val lockedPushText: String,
    val portValueText: String,
    val footerText: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupCardShareSheet(
    uiState: HyperPushUiState,
    onDismiss: () -> Unit
) {
    val colors = HyperPushTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isSharing by remember { mutableStateOf(false) }

    val footerText = stringResource(R.string.setup_card_footer)
    val readinessTitle = if (uiState.romType == RomType.CHINA) {
        stringResource(R.string.monitor_readiness_title)
    } else {
        stringResource(R.string.monitor_readiness_title_global)
    }

    val snapshot = remember(uiState, footerText, readinessTitle) {
        val modeLabel = when (uiState.pushMode) {
            PushMode.SHIZUKU -> "Shizuku"
            PushMode.NORMAL -> "Normal"
            PushMode.MAX_PK_OFF -> "Max (PK)"
        }
        val profileLabel = uiState.activeSmartProfile?.displayName ?: "Custom"
        val latencyMs = uiState.fcmLatencyMs
        val activePort = uiState.fcmPort
        val online = latencyMs != null && uiState.fcmPortReachable != false
        val latencyPill = if (online && latencyMs != null) {
            "${latencyMs} ms · $activePort"
        } else {
            "Offline · $activePort"
        }
        val portValue = if (online && latencyMs != null) {
            "${latencyMs} ms"
        } else {
            "Offline"
        }
        val checks = uiState.readinessChecks
        SetupCardSnapshot(
            versionLabel = "HYPERPUSH v${BuildConfig.VERSION_NAME}",
            romBadge = uiState.romType.badgeLabel,
            deviceModel = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android Device",
            readinessTitle = readinessTitle,
            readinessScore = uiState.readinessScorePercent,
            checksPassed = checks.count { it.passed },
            checksTotal = checks.size,
            latencyLabel = latencyPill,
            port5228Online = online,
            fcmPort = activePort,
            engineSummary = "$modeLabel · $profileLabel",
            protectedAppsText = "${uiState.activeProtectedCount} apps",
            lockedPushText = "${uiState.screenOffPushCountToday} today",
            portValueText = portValue,
            footerText = footerText
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.primaryText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.setup_card_sheet_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.setup_card_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("setup_card_close_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.subtleSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = colors.primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ObsidianSetupCardPreview(
                snapshot = snapshot,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .aspectRatio(0.8f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            MonochromePillButton(
                text = if (isSharing) {
                    stringResource(R.string.setup_card_sharing)
                } else {
                    stringResource(R.string.setup_card_share_image)
                },
                onClick = {
                    if (isSharing) return@MonochromePillButton
                    isSharing = true
                    scope.launch {
                        val shared = renderAndShareSetupCard(context, snapshot)
                        isSharing = false
                        if (!shared) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.setup_card_share_error),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                filled = true,
                leadingIcon = Icons.Rounded.Share,
                height = 50.dp,
                horizontalPadding = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_card_share_image_button")
            )
        }
    }
}

@Composable
private fun ObsidianSetupCardPreview(
    snapshot: SetupCardSnapshot,
    modifier: Modifier = Modifier
) {
    val isDark = HyperPushTheme.colors.isDark
    Box(
        modifier = modifier
            .sculptedCard(
                cornerRadius = 30.dp,
                isDark = isDark,
                style = SculptedStyle.OBSIDIAN
            )
            .testTag("setup_card_preview")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Brand + ROM badge + Device Model
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = snapshot.versionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            fontSize = 11.5.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ShareCardTileBg)
                            .border(1.dp, ShareCardBorder, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = snapshot.romBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            ),
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = snapshot.deviceModel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = ShareCardMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Center hero: Monochrome readiness ring + live port 5228 pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(86.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 7.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        drawArc(
                            color = ShareCardRingTrack,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        val sweep = (snapshot.readinessScore / 100f).coerceIn(0f, 1f) * 360f
                        if (sweep > 0f) {
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Text(
                        text = "${snapshot.readinessScore}%",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = Color.White
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = snapshot.readinessTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${snapshot.checksPassed} of ${snapshot.checksTotal} checks passed",
                        style = MaterialTheme.typography.bodySmall,
                        color = ShareCardMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ShareCardTileBg)
                            .border(1.dp, ShareCardBorder, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (snapshot.port5228Online) ShareCardDotGreen else ShareCardMuted
                                )
                        )
                        Text(
                            text = snapshot.latencyLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            // 2x2 Sculpted stat tiles
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianStatTile(
                        label = "ENGINE",
                        value = snapshot.engineSummary,
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianStatTile(
                        label = "PROTECTED",
                        value = snapshot.protectedAppsText,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianStatTile(
                        label = "LOCKED PUSH",
                        value = snapshot.lockedPushText,
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianStatTile(
                        label = "PORT ${snapshot.fcmPort}",
                        value = snapshot.portValueText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Footer
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = ShareCardBorder)
                Text(
                    text = snapshot.footerText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        letterSpacing = 0.2.sp
                    ),
                    color = ShareCardMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ObsidianStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ShareCardTileBg)
            .border(1.dp, ShareCardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Medium
            ),
            color = ShareCardMuted,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private suspend fun renderAndShareSetupCard(
    context: Context,
    snapshot: SetupCardSnapshot
): Boolean {
    val file = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderSetupCardBitmap(context, snapshot)
            val outFile = File(context.cacheDir, "hyperpush_setup_card.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bitmap.recycle()
            outFile
        }.getOrNull()
    } ?: return false

    return withContext(Dispatchers.Main) {
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "${snapshot.versionLabel} (${snapshot.romBadge}) · ${snapshot.readinessScore}% Ready · ${snapshot.latencyLabel}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                shareIntent,
                context.getString(R.string.setup_card_share_image)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}

private fun renderSetupCardBitmap(
    context: Context,
    snapshot: SetupCardSnapshot
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    val regularTypeface = runCatching {
        ResourcesCompat.getFont(context, R.font.dm_sans)
    }.getOrNull() ?: Typeface.SANS_SERIF
    val boldTypeface = Typeface.create(regularTypeface, Typeface.BOLD)
    val mediumTypeface = Typeface.create(regularTypeface, Typeface.NORMAL)

    // Outer deep matte background
    canvas.drawColor(0xFF09090C.toInt())

    // Main Obsidian card surface
    val cardPad = 48f
    val cardRect = RectF(cardPad, cardPad, width - cardPad, height - cardPad)
    val cardRadius = 86f
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            cardRect.left,
            cardRect.top,
            cardRect.right,
            cardRect.bottom,
            intArrayOf(0xFF1A1B20.toInt(), 0xFF0E0E12.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint)

    // Specular 1px border on Obsidian card
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = 0x1AFFFFFF
    }
    canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)

    val innerLeft = cardRect.left + 72f
    val innerRight = cardRect.right - 72f

    // Top Header: HYPERPUSH v4.0.0 + ROM badge
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = boldTypeface
        textSize = 36f
        letterSpacing = 0.12f
        color = 0xFFFFFFFF.toInt()
    }
    canvas.drawText(snapshot.versionLabel, innerLeft, cardRect.top + 118f, brandPaint)

    val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = boldTypeface
        textSize = 30f
        letterSpacing = 0.08f
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
    }
    val badgeTextWidth = badgeTextPaint.measureText(snapshot.romBadge)
    val badgeRect = RectF(
        innerRight - badgeTextWidth - 64f,
        cardRect.top + 74f,
        innerRight,
        cardRect.top + 136f
    )
    val tileFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1D1E24.toInt()
    }
    val tileBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = 0x14FFFFFF
    }
    canvas.drawRoundRect(badgeRect, 31f, 31f, tileFillPaint)
    canvas.drawRoundRect(badgeRect, 31f, 31f, tileBorderPaint)
    canvas.drawText(
        snapshot.romBadge,
        badgeRect.centerX(),
        badgeRect.centerY() + 11f,
        badgeTextPaint
    )

    // Device model subtitle
    val modelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = mediumTypeface
        textSize = 40f
        color = 0xFF8E8E98.toInt()
    }
    canvas.drawText(snapshot.deviceModel, innerLeft, cardRect.top + 186f, modelPaint)

    // Hero Ring Section
    val ringDiameter = 276f
    val ringLeft = innerLeft
    val ringTop = cardRect.top + 296f
    val ringRect = RectF(ringLeft, ringTop, ringLeft + ringDiameter, ringTop + ringDiameter)

    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 22f
        strokeCap = Paint.Cap.ROUND
        color = 0x22FFFFFF
    }
    canvas.drawArc(ringRect, -90f, 360f, false, trackPaint)

    val activeArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 22f
        strokeCap = Paint.Cap.ROUND
        color = 0xFFFFFFFF.toInt()
    }
    val sweepAngle = (snapshot.readinessScore / 100f).coerceIn(0f, 1f) * 360f
    if (sweepAngle > 0f) {
        canvas.drawArc(ringRect, -90f, sweepAngle, false, activeArcPaint)
    }

    val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = boldTypeface
        textSize = 66f
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
    }
    canvas.drawText(
        "${snapshot.readinessScore}%",
        ringRect.centerX(),
        ringRect.centerY() + 23f,
        scorePaint
    )

    // Right of ring: Readiness title, checks passed, and port 5228 pill
    val metaLeft = ringRect.right + 54f
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = boldTypeface
        textSize = 50f
        color = 0xFFFFFFFF.toInt()
    }
    canvas.drawText(snapshot.readinessTitle, metaLeft, ringTop + 86f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = mediumTypeface
        textSize = 35f
        color = 0xFF8E8E98.toInt()
    }
    canvas.drawText(
        "${snapshot.checksPassed} of ${snapshot.checksTotal} checks passed",
        metaLeft,
        ringTop + 144f,
        subPaint
    )

    val latencyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = boldTypeface
        textSize = 32f
        color = 0xFFFFFFFF.toInt()
        fontFeatureSettings = "tnum"
    }
    val latencyWidth = latencyTextPaint.measureText(snapshot.latencyLabel)
    val pillTop = ringTop + 184f
    val pillRect = RectF(metaLeft, pillTop, metaLeft + latencyWidth + 86f, pillTop + 68f)
    canvas.drawRoundRect(pillRect, 34f, 34f, tileFillPaint)
    canvas.drawRoundRect(pillRect, 34f, 34f, tileBorderPaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (snapshot.port5228Online) 0xFF22C55E.toInt() else 0xFF8E8E98.toInt()
    }
    canvas.drawCircle(pillRect.left + 32f, pillRect.centerY(), 9f, dotPaint)
    canvas.drawText(
        snapshot.latencyLabel,
        pillRect.left + 56f,
        pillRect.centerY() + 11f,
        latencyTextPaint
    )

    // 2x2 Stat Tiles
    val tileGap = 32f
    val tileWidth = (innerRight - innerLeft - tileGap) / 2f
    val tileHeight = 178f
    val gridTop = cardRect.top + 676f

    val tiles = listOf(
        "ENGINE" to snapshot.engineSummary,
        "PROTECTED" to snapshot.protectedAppsText,
        "LOCKED PUSH" to snapshot.lockedPushText,
        "PORT ${snapshot.fcmPort}" to snapshot.portValueText
    )

    val tileLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = mediumTypeface
        textSize = 28f
        letterSpacing = 0.08f
        color = 0xFF8E8E98.toInt()
    }
    val tileValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = boldTypeface
        textSize = 42f
        color = 0xFFFFFFFF.toInt()
        fontFeatureSettings = "tnum"
    }

    tiles.forEachIndexed { idx, (label, value) ->
        val col = idx % 2
        val row = idx / 2
        val left = innerLeft + col * (tileWidth + tileGap)
        val top = gridTop + row * (tileHeight + tileGap)
        val rect = RectF(left, top, left + tileWidth, top + tileHeight)
        canvas.drawRoundRect(rect, 46f, 46f, tileFillPaint)
        canvas.drawRoundRect(rect, 46f, 46f, tileBorderPaint)
        canvas.drawText(label, rect.left + 38f, rect.top + 66f, tileLabelPaint)
        canvas.drawText(value, rect.left + 38f, rect.top + 132f, tileValuePaint)
    }

    // Bottom Divider + Footer
    val dividerY = cardRect.bottom - 128f
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x16FFFFFF
        strokeWidth = 2f
    }
    canvas.drawLine(innerLeft, dividerY, innerRight, dividerY, dividerPaint)

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = mediumTypeface
        textSize = 31f
        color = 0xFF8E8E98.toInt()
    }
    canvas.drawText(snapshot.footerText, innerLeft, cardRect.bottom - 62f, footerPaint)

    return bitmap
}
