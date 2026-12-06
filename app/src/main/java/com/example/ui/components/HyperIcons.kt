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

    // Navigation Dock (consistent bold filled-rounded icons)
    val NavHome: ImageVector = Icons.Rounded.Home
    val NavApps: ImageVector = Icons.Rounded.Apps
    val NavMonitor: ImageVector = Icons.Rounded.Insights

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
