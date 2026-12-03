package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.core.ReleaseUpdateInfo
import com.example.ui.theme.HeroPillSurface
import com.example.ui.theme.HeroSheen
import com.example.ui.theme.HeroTextMuted
import com.example.ui.theme.HeroTextPrimary
import com.example.ui.theme.HyperPushTheme
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.roundToInt

private val DialogHeroStart = Color(0xFF16161A)
private val DialogHeroEnd = Color(0xFF070709)
private val DialogHeroBadgeFill = Color(0x1EFFFFFF)
private val DialogHeroBadgeBorder = Color(0x2BFFFFFF)

private sealed interface ChangelogBlock {
    data class Heading(val title: String) : ChangelogBlock
    data class Bullet(val leadIn: String?, val body: String) : ChangelogBlock
    data class Paragraph(val text: String) : ChangelogBlock
}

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
    val defaultHeading = stringResource(R.string.update_dialog_whats_new)
    val fallbackBody = stringResource(R.string.update_dialog_changelog_empty)

    val parsedBlocks = remember(updateInfo.changelog, defaultHeading, fallbackBody) {
        parseReleaseChangelog(
            raw = updateInfo.changelog,
            defaultHeading = defaultHeading,
            fallbackBody = fallbackBody
        )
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
                .fillMaxWidth(0.90f)
                .testTag("update_available_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = colors.card,
            contentColor = colors.primaryText,
            border = BorderStroke(1.dp, colors.cardBorder),
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Glossy Dark Obsidian Hero Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(DialogHeroStart, DialogHeroEnd)
                            )
                        )
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(HeroSheen, Color.Transparent),
                                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                                    radius = size.width * 0.65f
                                )
                            )
                        }
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(DialogHeroBadgeFill)
                                    .border(1.dp, DialogHeroBadgeBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = HeroTextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(HeroPillSurface)
                                    .border(1.dp, DialogHeroBadgeBorder, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.update_dialog_version_transition_fmt,
                                        BuildConfig.VERSION_NAME,
                                        updateInfo.versionName
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp
                                    ),
                                    color = HeroTextPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.update_dialog_new_release),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = HeroTextMuted
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = stringResource(
                                R.string.update_dialog_hero_title_fmt,
                                updateInfo.versionName
                            ),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = HeroTextPrimary
                        )
                    }
                }

                // Parsed Clean Changelog Body + Actions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState())
                            .testTag("update_dialog_changelog"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        parsedBlocks.forEach { block ->
                            when (block) {
                                is ChangelogBlock.Heading -> {
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.1.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.mutedText,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }

                                is ChangelogBlock.Bullet -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 6.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(colors.primaryText)
                                        )
                                        Text(
                                            text = buildBulletAnnotatedString(
                                                leadIn = block.leadIn,
                                                body = block.body,
                                                primaryColor = colors.primaryText,
                                                mutedColor = colors.mutedText
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                is ChangelogBlock.Paragraph -> {
                                    Text(
                                        text = block.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.mutedText
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Primary Action OR Smooth Download Progress Pill
                    if (isDownloading) {
                        val progressLabel = if (downloadProgress != null) {
                            stringResource(
                                R.string.update_dialog_downloading_pct_fmt,
                                (downloadProgress * 100f).roundToInt().coerceIn(0, 100)
                            )
                        } else {
                            stringResource(R.string.update_dialog_downloading)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(colors.subtleSurface)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(26.dp))
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                                .testTag("update_download_progress_pill"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = progressLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.primaryText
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
                    } else {
                        Surface(
                            onClick = onUpdate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("update_dialog_update_button"),
                            shape = CircleShape,
                            color = colors.pillSelectedBg,
                            contentColor = colors.pillSelectedText
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.update_dialog_download_install),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Subtle two-column bottom text row: Skip this version | Later
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (isDownloading) 0.4f else 1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .testTag("update_dialog_skip_button")
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(enabled = !isDownloading, onClick = onSkip)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = stringResource(R.string.update_dialog_skip_version),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Box(
                            modifier = Modifier
                                .testTag("update_dialog_later_button")
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(enabled = !isDownloading, onClick = onLater)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = stringResource(R.string.update_dialog_later),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primaryText,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildBulletAnnotatedString(
    leadIn: String?,
    body: String,
    primaryColor: Color,
    mutedColor: Color
): AnnotatedString = buildAnnotatedString {
    if (!leadIn.isNullOrBlank()) {
        withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
            append(leadIn)
        }
        if (body.isNotBlank()) {
            append(" ")
            withStyle(SpanStyle(color = mutedColor, fontWeight = FontWeight.Normal)) {
                append(body)
            }
        }
    } else {
        withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Normal)) {
            append(body)
        }
    }
}

private fun parseReleaseChangelog(
    raw: String,
    defaultHeading: String,
    fallbackBody: String
): List<ChangelogBlock> {
    val lines = raw
        .replace("\r\n", "\n")
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != "---" && it != "***" }

    if (lines.isEmpty()) {
        return listOf(
            ChangelogBlock.Heading(defaultHeading),
            ChangelogBlock.Bullet(leadIn = null, body = fallbackBody)
        )
    }

    val blocks = mutableListOf<ChangelogBlock>()
    var sawHeading = false

    for (line in lines) {
        when {
            line.startsWith("#") -> {
                val cleaned = stripMarkdownTokens(line.trimStart('#').trim())
                if (cleaned.isNotBlank()) {
                    blocks.add(ChangelogBlock.Heading(cleaned.uppercase(Locale.US)))
                    sawHeading = true
                }
            }

            line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                if (!sawHeading) {
                    blocks.add(ChangelogBlock.Heading(defaultHeading))
                    sawHeading = true
                }
                val itemRaw = line.substring(2).trim()
                val (leadIn, body) = splitLeadInAndBody(itemRaw)
                if (!leadIn.isNullOrBlank() || body.isNotBlank()) {
                    blocks.add(ChangelogBlock.Bullet(leadIn = leadIn, body = body))
                }
            }

            else -> {
                if (!sawHeading) {
                    blocks.add(ChangelogBlock.Heading(defaultHeading))
                    sawHeading = true
                }
                val cleaned = stripMarkdownTokens(line)
                if (cleaned.isNotBlank()) {
                    blocks.add(ChangelogBlock.Paragraph(cleaned))
                }
            }
        }
    }

    return if (blocks.isEmpty()) {
        listOf(
            ChangelogBlock.Heading(defaultHeading),
            ChangelogBlock.Bullet(leadIn = null, body = fallbackBody)
        )
    } else {
        blocks
    }
}

private fun splitLeadInAndBody(rawItem: String): Pair<String?, String> {
    // Pattern 1: **Bold Title**: description or **Bold Title** - description
    val boldLeadRegex = Regex("^\\*\\*([^*]+)\\*\\*\\s*[:\\-–—]?\\s*(.*)$")
    boldLeadRegex.matchEntire(rawItem)?.let { match ->
        val lead = stripMarkdownTokens(match.groupValues[1]).trim()
        val rest = stripMarkdownTokens(match.groupValues[2]).trim()
        return if (lead.isNotBlank()) {
            (if (rest.isNotBlank()) "$lead:" else lead) to rest
        } else {
            null to rest
        }
    }

    // Pattern 2: Plain "Title: description" where title is concise (<= 40 chars)
    val cleaned = stripMarkdownTokens(rawItem)
    val colonIdx = cleaned.indexOf(':')
    if (colonIdx in 2..40 && colonIdx < cleaned.length - 1) {
        val lead = cleaned.substring(0, colonIdx + 1).trim()
        val rest = cleaned.substring(colonIdx + 1).trim()
        if (rest.isNotBlank()) {
            return lead to rest
        }
    }

    return null to cleaned
}

private fun stripMarkdownTokens(text: String): String {
    return text
        .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1") // [label](url) -> label
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .replace(Regex("^#+\\s*"), "")
        .trim()
}
