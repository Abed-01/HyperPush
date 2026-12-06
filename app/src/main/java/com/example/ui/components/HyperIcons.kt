package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Curated bold, high-contrast filled-rounded icons and custom 2.4dp stroke geometric vectors
 * for HyperPush's Sculpted Depth UI (zero thin outlined icons, zero emojis).
 */
object HyperIcons {

    // Navigation Dock — chunky soft-rounded custom ImageVectors
    val NavHome: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperIcons.NavHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Chunky soft-rounded solid house silhouette with rounded roof peak & soft bottom corners
            path(fill = SolidColor(Color.Black)) {
                moveTo(10.35f, 3.65f)
                curveTo(11.3f, 2.85f, 12.7f, 2.85f, 13.65f, 3.65f)
                lineTo(20.1f, 9.1f)
                curveTo(20.95f, 9.82f, 21.4f, 10.88f, 21.4f, 12.0f)
                lineTo(21.4f, 17.6f)
                curveTo(21.4f, 19.55f, 19.85f, 21.1f, 17.9f, 21.1f)
                lineTo(15.2f, 21.1f)
                curveTo(14.55f, 21.1f, 14.0f, 20.55f, 14.0f, 19.9f)
                lineTo(14.0f, 15.8f)
                curveTo(14.0f, 14.7f, 13.1f, 13.8f, 12.0f, 13.8f)
                curveTo(10.9f, 13.8f, 10.0f, 14.7f, 10.0f, 15.8f)
                lineTo(10.0f, 19.9f)
                curveTo(10.0f, 20.55f, 9.45f, 21.1f, 8.8f, 21.1f)
                lineTo(6.1f, 21.1f)
                curveTo(4.15f, 21.1f, 2.6f, 19.55f, 2.6f, 17.6f)
                lineTo(2.6f, 12.0f)
                curveTo(2.6f, 10.88f, 3.05f, 9.82f, 3.9f, 9.1f)
                close()
            }
        }.build()
    }

    val NavApps: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperIcons.NavApps",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 4 chunky rounded squircles in a 2x2 grid at (3,3), (13,3), (3,13), (13,13), size 8x8, radius 2.4
            val cells = listOf(
                3f to 3f,
                13f to 3f,
                3f to 13f,
                13f to 13f
            )
            val s = 8f
            val r = 2.4f
            path(fill = SolidColor(Color.Black)) {
                cells.forEach { (x, y) ->
                    moveTo(x + r, y)
                    lineTo(x + s - r, y)
                    quadTo(x + s, y, x + s, y + r)
                    lineTo(x + s, y + s - r)
                    quadTo(x + s, y + s, x + s - r, y + s)
                    lineTo(x + r, y + s)
                    quadTo(x, y + s, x, y + s - r)
                    lineTo(x, y + r)
                    quadTo(x, y, x + r, y)
                    close()
                }
            }
        }.build()
    }

    val NavMonitor: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperIcons.NavMonitor",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 3 thick rounded vertical pill bars: short-left, tall-center, medium-right
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Short-left bar
                moveTo(6f, 19.2f)
                lineTo(6f, 13.2f)
                // Tall-center bar
                moveTo(12f, 19.2f)
                lineTo(12f, 4.8f)
                // Medium-right bar
                moveTo(18f, 19.2f)
                lineTo(18f, 9.5f)
            }
        }.build()
    }

    // Settings Group Headers (rendered inside 40dp solid Obsidian / White circular wells)
    val GroupChinaGlobal: ImageVector = Icons.Rounded.Public
    val GroupBatteryEngine: ImageVector = Icons.Rounded.Bolt
    val GroupSystemSupport: ImageVector = Icons.Rounded.Tune

    // Settings Rows (rendered inside 38dp sculpted gradient wells at 19dp-20dp)
    val CnBloatCleaner: ImageVector = Icons.Rounded.AutoFixHigh
    val DownloadGuard: ImageVector = Icons.Rounded.FileDownload
    val IncomingCallWake: ImageVector = Icons.Rounded.PhoneInTalk
    val PreventAppFreeze: ImageVector = Icons.Rounded.Shield
    val OnDemandContacts: ImageVector = Icons.Rounded.Contacts
    val PhotosDriveSync: ImageVector = Icons.Rounded.CloudDone
    val GboardPasswords: ImageVector = Icons.Rounded.Keyboard
    val SmsOtpAutoFill: ImageVector = Icons.Rounded.Sms

    val NightDoze: ImageVector = Icons.Rounded.DarkMode
    val LowBatteryPause: ImageVector = Icons.Rounded.BatterySaver
    val WifiAlwaysOn: ImageVector = Icons.Rounded.Wifi
    val AutoReapplyShizuku: ImageVector = Icons.Rounded.Autorenew
    val FcmStackLock: ImageVector = Icons.Rounded.NotificationsActive
    val LockedPush: ImageVector = Icons.Rounded.NotificationsActive
    val DozeLevel: ImageVector = Icons.Rounded.DoNotDisturbOn
    val RamTuning: ImageVector = Icons.Rounded.Memory
    val DisableAppStandby: ImageVector = Icons.Rounded.Bolt
    val BypassPhantomKiller: ImageVector = Icons.Rounded.Security

    val DarkTheme: ImageVector = Icons.Rounded.DarkMode
    val ConfigBackup: ImageVector = Icons.Rounded.SaveAlt
    val CheckUpdates: ImageVector = Icons.Rounded.SystemUpdate
    val SupportChannel: ImageVector = Icons.AutoMirrored.Rounded.Send
    val DiscussionGroup: ImageVector = Icons.Rounded.Forum

    /**
     * Bold 2.4dp rounded stroke minus icon for Heartbeat Dial stepper.
     */
    val MinusBold: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperIcons.MinusBold",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 12f)
                lineTo(18.5f, 12f)
            }
        }.build()
    }

    /**
     * Bold 2.4dp rounded stroke plus icon for Heartbeat Dial stepper.
     */
    val PlusBold: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperIcons.PlusBold",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 12f)
                lineTo(18.5f, 12f)
                moveTo(12f, 5.5f)
                lineTo(12f, 18.5f)
            }
        }.build()
    }

    /**
     * Bold 2.4dp rounded stroke chevron-down icon for collapsible Settings group wells.
     */
    val ChevronDownBold: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperIcons.ChevronDownBold",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 9.25f)
                lineTo(12f, 14.75f)
                lineTo(17.5f, 9.25f)
            }
        }.build()
    }
}
