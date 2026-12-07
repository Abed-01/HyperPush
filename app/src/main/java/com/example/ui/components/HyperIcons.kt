package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * [DEMO 6] Bold rounded-cap custom vector icon set for HyperPush's Ceramic Icon-First UI.
 * Standardized to StrokeCap.Round, StrokeJoin.Round, and 2.5f bold stroke weight on a 24x24
 * viewport with generous corner radii (zero emojis, zero thin hairline icons).
 */
object HyperIcons {

    private const val BOLD_STROKE = 2.5f

    private fun roundedStrokeIcon(
        name: String,
        strokeWidth: Float = BOLD_STROKE,
        block: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = "HyperIcons.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }.build()

    // =========================================================================
    // [DEMO 5] Floating Dock Icons — chunky soft-rounded custom ImageVectors
    // =========================================================================

    val NavHome: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperIcons.NavHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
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
            // 4 chunky soft squircles in a 2x2 grid
            val cells = listOf(3f to 3f, 13f to 3f, 3f to 13f, 13f to 13f)
            val s = 8f
            val r = 2.5f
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
        roundedStrokeIcon("NavMonitor", strokeWidth = 2.6f) {
            // 3 thick rounded vertical pulse bars: short-left, tall-center, medium-right
            moveTo(6f, 19.2f)
            lineTo(6f, 13.2f)
            moveTo(12f, 19.2f)
            lineTo(12f, 4.8f)
            moveTo(18f, 19.2f)
            lineTo(18f, 9.5f)
        }
    }

    // =========================================================================
    // [DEMO 6] Home, Monitor 2x2 Tiles & Navigation Action Icons (2.5f–2.6f)
    // =========================================================================

    val ArrowRight: ImageVector by lazy {
        roundedStrokeIcon("ArrowRight", strokeWidth = 2.5f) {
            moveTo(5.5f, 12f)
            lineTo(18.5f, 12f)
            moveTo(13f, 6.5f)
            lineTo(18.5f, 12f)
            lineTo(13f, 17.5f)
        }
    }

    val ChevronRightBold: ImageVector by lazy {
        roundedStrokeIcon("ChevronRightBold", strokeWidth = 2.5f) {
            moveTo(9.25f, 6.5f)
            lineTo(14.75f, 12f)
            lineTo(9.25f, 17.5f)
        }
    }

    val RefreshBold: ImageVector by lazy {
        roundedStrokeIcon("RefreshBold", strokeWidth = 2.5f) {
            // Smooth 295-degree circular arc + bold arrowhead
            moveTo(19.5f, 12f)
            arcTo(7.5f, 7.5f, 0f, true, true, 17.1f, 6.5f)
            moveTo(17.5f, 3.5f)
            lineTo(17.5f, 7.2f)
            lineTo(13.8f, 7.2f)
        }
    }

    val TileAutostart: ImageVector by lazy {
        roundedStrokeIcon("TileAutostart", strokeWidth = 2.5f) {
            // Bold rounded bolt / fast-launch icon
            moveTo(13.2f, 3.2f)
            lineTo(6.2f, 13.1f)
            lineTo(12.2f, 13.1f)
            lineTo(10.8f, 20.8f)
            lineTo(17.8f, 10.9f)
            lineTo(11.8f, 10.9f)
            close()
        }
    }

    val TileBattery: ImageVector by lazy {
        roundedStrokeIcon("TileBattery", strokeWidth = 2.5f) {
            // Rounded battery body
            moveTo(5.2f, 7.2f)
            lineTo(16.8f, 7.2f)
            quadTo(19f, 7.2f, 19f, 9.4f)
            lineTo(19f, 14.6f)
            quadTo(19f, 16.8f, 16.8f, 16.8f)
            lineTo(5.2f, 16.8f)
            quadTo(3f, 16.8f, 3f, 14.6f)
            lineTo(3f, 9.4f)
            quadTo(3f, 7.2f, 5.2f, 7.2f)
            close()
            // Battery terminal nub
            moveTo(21.4f, 10.4f)
            lineTo(21.4f, 13.6f)
            // Charge level bars inside
            moveTo(7.2f, 10.5f)
            lineTo(7.2f, 13.5f)
            moveTo(11f, 10.5f)
            lineTo(11f, 13.5f)
            moveTo(14.8f, 10.5f)
            lineTo(14.8f, 13.5f)
        }
    }

    val TileAlerts: ImageVector by lazy {
        roundedStrokeIcon("TileAlerts", strokeWidth = 2.5f) {
            // Soft rounded notification bell
            moveTo(6.2f, 15.6f)
            lineTo(6.2f, 10.2f)
            arcTo(5.8f, 5.8f, 0f, false, true, 17.8f, 10.2f)
            lineTo(17.8f, 15.6f)
            lineTo(19.6f, 17.4f)
            lineTo(4.4f, 17.4f)
            close()
            // Clapper
            moveTo(10.1f, 20.5f)
            quadTo(12f, 21.8f, 13.9f, 20.5f)
        }
    }

    val TileApps: ImageVector by lazy {
        roundedStrokeIcon("TileApps", strokeWidth = 2.5f) {
            // Four crisp rounded mini tiles
            val cells = listOf(4f to 4f, 13.5f to 4f, 4f to 13.5f, 13.5f to 13.5f)
            val s = 6.5f
            val r = 1.9f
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
    }

    // =========================================================================
    // [DEMO 6] Settings Group & Row Icons (Unified 2.5f–2.6f Rounded Stroke)
    // =========================================================================

    val GroupChinaGlobal: ImageVector by lazy {
        roundedStrokeIcon("GroupChinaGlobal", strokeWidth = 2.4f) {
            // Rounded globe with meridian and equator
            moveTo(20.5f, 12f)
            arcTo(8.5f, 8.5f, 0f, true, true, 3.5f, 12f)
            arcTo(8.5f, 8.5f, 0f, true, true, 20.5f, 12f)
            moveTo(3.8f, 12f)
            lineTo(20.2f, 12f)
            moveTo(12f, 3.6f)
            curveTo(14.8f, 6.2f, 14.8f, 17.8f, 12f, 20.4f)
            moveTo(12f, 3.6f)
            curveTo(9.2f, 6.2f, 9.2f, 17.8f, 12f, 20.4f)
        }
    }

    val GroupBatteryEngine: ImageVector by lazy { TileAutostart }

    val GroupSystemSupport: ImageVector by lazy {
        roundedStrokeIcon("GroupSystemSupport", strokeWidth = 2.5f) {
            // Clean 2-track sliders icon
            moveTo(4f, 8f)
            lineTo(8.5f, 8f)
            moveTo(14.5f, 8f)
            lineTo(20f, 8f)
            moveTo(14.5f, 8f)
            arcTo(3f, 3f, 0f, true, true, 8.5f, 8f)
            arcTo(3f, 3f, 0f, true, true, 14.5f, 8f)
            moveTo(4f, 16f)
            lineTo(10.5f, 16f)
            moveTo(16.5f, 16f)
            lineTo(20f, 16f)
            moveTo(16.5f, 16f)
            arcTo(3f, 3f, 0f, true, true, 10.5f, 16f)
            arcTo(3f, 3f, 0f, true, true, 16.5f, 16f)
        }
    }

    val CnBloatCleaner: ImageVector by lazy {
        roundedStrokeIcon("CnBloatCleaner", strokeWidth = 2.5f) {
            // Bold sparkle / clean wand
            moveTo(12f, 3.5f)
            quadTo(12.8f, 11.2f, 20.5f, 12f)
            quadTo(12.8f, 12.8f, 12f, 20.5f)
            quadTo(11.2f, 12.8f, 3.5f, 12f)
            quadTo(11.2f, 11.2f, 12f, 3.5f)
            close()
        }
    }

    val DownloadGuard: ImageVector by lazy {
        roundedStrokeIcon("DownloadGuard", strokeWidth = 2.5f) {
            moveTo(12f, 4.2f)
            lineTo(12f, 15.2f)
            moveTo(7.5f, 11f)
            lineTo(12f, 15.5f)
            lineTo(16.5f, 11f)
            moveTo(4.5f, 17.2f)
            lineTo(4.5f, 18.2f)
            quadTo(4.5f, 20f, 6.3f, 20f)
            lineTo(17.7f, 20f)
            quadTo(19.5f, 20f, 19.5f, 18.2f)
            lineTo(19.5f, 17.2f)
        }
    }

    val IncomingCallWake: ImageVector by lazy {
        roundedStrokeIcon("IncomingCallWake", strokeWidth = 2.5f) {
            // Rounded phone handset
            moveTo(6.6f, 4.2f)
            lineTo(9.1f, 4.2f)
            quadTo(10.3f, 4.2f, 10.6f, 5.4f)
            lineTo(11.2f, 8.1f)
            quadTo(11.4f, 9.1f, 10.6f, 9.8f)
            lineTo(9.1f, 11.1f)
            quadTo(10.5f, 13.7f, 12.9f, 14.9f)
            lineTo(14.2f, 13.4f)
            quadTo(14.9f, 12.6f, 15.9f, 12.8f)
            lineTo(18.6f, 13.4f)
            quadTo(19.8f, 13.7f, 19.8f, 14.9f)
            lineTo(19.8f, 17.4f)
            quadTo(19.8f, 19.6f, 17.5f, 19.6f)
            curveTo(10.4f, 19.6f, 4.4f, 13.6f, 4.4f, 6.5f)
            quadTo(4.4f, 4.2f, 6.6f, 4.2f)
            close()
            // Incoming ring wave
            moveTo(15.2f, 5.2f)
            quadTo(18.5f, 5.7f, 19.2f, 9.0f)
        }
    }

    val PreventAppFreeze: ImageVector by lazy {
        roundedStrokeIcon("PreventAppFreeze", strokeWidth = 2.5f) {
            // Bold rounded shield
            moveTo(12f, 3.2f)
            lineTo(19.2f, 6.2f)
            lineTo(19.2f, 11.8f)
            curveTo(19.2f, 16.4f, 16.1f, 19.4f, 12f, 20.8f)
            curveTo(7.9f, 19.4f, 4.8f, 16.4f, 4.8f, 11.8f)
            lineTo(4.8f, 6.2f)
            close()
            moveTo(9.2f, 12f)
            lineTo(11.2f, 14f)
            lineTo(15.2f, 9.8f)
        }
    }

    val OnDemandContacts: ImageVector by lazy {
        roundedStrokeIcon("OnDemandContacts", strokeWidth = 2.5f) {
            // User head
            moveTo(15.5f, 8f)
            arcTo(3.5f, 3.5f, 0f, true, true, 8.5f, 8f)
            arcTo(3.5f, 3.5f, 0f, true, true, 15.5f, 8f)
            // Rounded shoulders arc
            moveTo(4.8f, 19.6f)
            curveTo(5.6f, 15.8f, 8.4f, 14.4f, 12f, 14.4f)
            curveTo(15.6f, 14.4f, 18.4f, 15.8f, 19.2f, 19.6f)
        }
    }

    val PhotosDriveSync: ImageVector by lazy {
        roundedStrokeIcon("PhotosDriveSync", strokeWidth = 2.5f) {
            // Soft rounded cloud
            moveTo(7.5f, 18.5f)
            lineTo(17.2f, 18.5f)
            arcTo(3.8f, 3.8f, 0f, false, false, 17.8f, 11f)
            arcTo(5.6f, 5.6f, 0f, false, false, 6.9f, 9.8f)
            arcTo(4.3f, 4.3f, 0f, false, false, 7.5f, 18.5f)
            close()
        }
    }

    val GboardPasswords: ImageVector by lazy {
        roundedStrokeIcon("GboardPasswords", strokeWidth = 2.5f) {
            // Rounded keyboard frame
            moveTo(5.5f, 6.2f)
            lineTo(18.5f, 6.2f)
            quadTo(20.8f, 6.2f, 20.8f, 8.5f)
            lineTo(20.8f, 15.5f)
            quadTo(20.8f, 17.8f, 18.5f, 17.8f)
            lineTo(5.5f, 17.8f)
            quadTo(3.2f, 17.8f, 3.2f, 15.5f)
            lineTo(3.2f, 8.5f)
            quadTo(3.2f, 6.2f, 5.5f, 6.2f)
            close()
            // Key dots + spacebar
            moveTo(7.2f, 10.2f)
            lineTo(7.3f, 10.2f)
            moveTo(12f, 10.2f)
            lineTo(12.1f, 10.2f)
            moveTo(16.8f, 10.2f)
            lineTo(16.9f, 10.2f)
            moveTo(8.5f, 14.2f)
            lineTo(15.5f, 14.2f)
        }
    }

    val SmsOtpAutoFill: ImageVector by lazy {
        roundedStrokeIcon("SmsOtpAutoFill", strokeWidth = 2.5f) {
            // Rounded speech bubble
            moveTo(6.2f, 5f)
            lineTo(17.8f, 5f)
            quadTo(20.2f, 5f, 20.2f, 7.4f)
            lineTo(20.2f, 14.2f)
            quadTo(20.2f, 16.6f, 17.8f, 16.6f)
            lineTo(10.2f, 16.6f)
            lineTo(5.6f, 19.8f)
            lineTo(6.4f, 16.6f)
            quadTo(3.8f, 16.5f, 3.8f, 14.2f)
            lineTo(3.8f, 7.4f)
            quadTo(3.8f, 5f, 6.2f, 5f)
            close()
            // 3 OTP code dots
            moveTo(8.6f, 10.8f)
            lineTo(8.7f, 10.8f)
            moveTo(12f, 10.8f)
            lineTo(12.1f, 10.8f)
            moveTo(15.4f, 10.8f)
            lineTo(15.5f, 10.8f)
        }
    }

    // [DEMO 2] 120Hz App & Game Unlock icon — bold rounded speedometer / boost
    val RefreshUnlock120Hz: ImageVector by lazy {
        roundedStrokeIcon("RefreshUnlock120Hz", strokeWidth = 2.5f) {
            moveTo(4.2f, 16.2f)
            arcTo(8.2f, 8.2f, 0f, true, true, 19.8f, 16.2f)
            moveTo(12f, 15.2f)
            lineTo(16.4f, 10.2f)
            moveTo(12f, 15.2f)
            lineTo(12.1f, 15.2f)
        }
    }

    // [DEMO 4] Silence Chinese Spam icon — bold rounded mute / block circle
    val SilenceCnSpam: ImageVector by lazy {
        roundedStrokeIcon("SilenceCnSpam", strokeWidth = 2.5f) {
            moveTo(20.2f, 12f)
            arcTo(8.2f, 8.2f, 0f, true, true, 3.8f, 12f)
            arcTo(8.2f, 8.2f, 0f, true, true, 20.2f, 12f)
            moveTo(6.4f, 6.4f)
            lineTo(17.6f, 17.6f)
        }
    }

    // [DEMO 7] Fix Link Hijack icon — bold rounded chain link
    val FixLinkHijack: ImageVector by lazy {
        roundedStrokeIcon("FixLinkHijack", strokeWidth = 2.5f) {
            moveTo(10.2f, 13.8f)
            lineTo(13.8f, 10.2f)
            moveTo(9.8f, 7.6f)
            lineTo(12.1f, 5.3f)
            arcTo(3.7f, 3.7f, 0f, false, true, 17.3f, 10.5f)
            lineTo(15f, 12.8f)
            moveTo(14.2f, 16.4f)
            lineTo(11.9f, 18.7f)
            arcTo(3.7f, 3.7f, 0f, false, true, 6.7f, 13.5f)
            lineTo(9f, 11.2f)
        }
    }

    val NightDoze: ImageVector by lazy {
        roundedStrokeIcon("NightDoze", strokeWidth = 2.5f) {
            moveTo(19.4f, 14.6f)
            arcTo(7.6f, 7.6f, 0f, true, true, 9.4f, 4.6f)
            arcTo(6.1f, 6.1f, 0f, false, false, 19.4f, 14.6f)
            close()
        }
    }

    val LowBatteryPause: ImageVector by lazy { TileBattery }

    val WifiAlwaysOn: ImageVector by lazy {
        roundedStrokeIcon("WifiAlwaysOn", strokeWidth = 2.5f) {
            moveTo(4.2f, 9.4f)
            quadTo(12f, 3.2f, 19.8f, 9.4f)
            moveTo(7.4f, 13.4f)
            quadTo(12f, 9.6f, 16.6f, 13.4f)
            moveTo(11.9f, 17.8f)
            lineTo(12.1f, 17.8f)
        }
    }

    val AutoReapplyShizuku: ImageVector by lazy { RefreshBold }

    val FcmStackLock: ImageVector by lazy { TileAlerts }

    val LockedPush: ImageVector by lazy { TileAlerts }

    val DozeLevel: ImageVector by lazy {
        roundedStrokeIcon("DozeLevel", strokeWidth = 2.5f) {
            // Soft dual pause bars inside rounded square
            moveTo(6.2f, 4.2f)
            lineTo(17.8f, 4.2f)
            quadTo(19.8f, 4.2f, 19.8f, 6.2f)
            lineTo(19.8f, 17.8f)
            quadTo(19.8f, 19.8f, 17.8f, 19.8f)
            lineTo(6.2f, 19.8f)
            quadTo(4.2f, 19.8f, 4.2f, 17.8f)
            lineTo(4.2f, 6.2f)
            quadTo(4.2f, 4.2f, 6.2f, 4.2f)
            close()
            moveTo(9.8f, 9.2f)
            lineTo(9.8f, 14.8f)
            moveTo(14.2f, 9.2f)
            lineTo(14.2f, 14.8f)
        }
    }

    val RamTuning: ImageVector by lazy {
        roundedStrokeIcon("RamTuning", strokeWidth = 2.5f) {
            moveTo(8f, 7.2f)
            lineTo(16f, 7.2f)
            quadTo(16.8f, 7.2f, 16.8f, 8f)
            lineTo(16.8f, 16f)
            quadTo(16.8f, 16.8f, 16f, 16.8f)
            lineTo(8f, 16.8f)
            quadTo(7.2f, 16.8f, 7.2f, 16f)
            lineTo(7.2f, 8f)
            quadTo(7.2f, 7.2f, 8f, 7.2f)
            close()
            moveTo(10f, 3.8f)
            lineTo(10f, 7f)
            moveTo(14f, 3.8f)
            lineTo(14f, 7f)
            moveTo(10f, 17f)
            lineTo(10f, 20.2f)
            moveTo(14f, 17f)
            lineTo(14f, 20.2f)
            moveTo(3.8f, 10f)
            lineTo(7f, 10f)
            moveTo(3.8f, 14f)
            lineTo(7f, 14f)
            moveTo(17f, 10f)
            lineTo(20.2f, 10f)
            moveTo(17f, 14f)
            lineTo(20.2f, 14f)
        }
    }

    val DisableAppStandby: ImageVector by lazy { TileAutostart }

    val BypassPhantomKiller: ImageVector by lazy {
        roundedStrokeIcon("BypassPhantomKiller", strokeWidth = 2.5f) {
            // Layered stack / process keeper
            moveTo(12f, 4.2f)
            lineTo(20f, 8.6f)
            lineTo(12f, 13f)
            lineTo(4f, 8.6f)
            close()
            moveTo(4.6f, 13.6f)
            lineTo(12f, 17.6f)
            lineTo(19.4f, 13.6f)
        }
    }

    val DarkTheme: ImageVector by lazy { NightDoze }

    val ConfigBackup: ImageVector by lazy {
        roundedStrokeIcon("ConfigBackup", strokeWidth = 2.5f) {
            // Rounded archive box
            moveTo(4.2f, 6.8f)
            lineTo(19.8f, 6.8f)
            quadTo(20.8f, 6.8f, 20.8f, 7.8f)
            lineTo(20.8f, 9.6f)
            quadTo(20.8f, 10.6f, 19.8f, 10.6f)
            lineTo(4.2f, 10.6f)
            quadTo(3.2f, 10.6f, 3.2f, 9.6f)
            lineTo(3.2f, 7.8f)
            quadTo(3.2f, 6.8f, 4.2f, 6.8f)
            close()
            moveTo(5.2f, 10.8f)
            lineTo(5.2f, 17.8f)
            quadTo(5.2f, 19.6f, 7f, 19.6f)
            lineTo(17f, 19.6f)
            quadTo(18.8f, 19.6f, 18.8f, 17.8f)
            lineTo(18.8f, 10.8f)
            moveTo(10f, 14.8f)
            lineTo(14f, 14.8f)
        }
    }

    val CheckUpdates: ImageVector by lazy {
        roundedStrokeIcon("CheckUpdates", strokeWidth = 2.5f) {
            moveTo(20.2f, 12f)
            arcTo(8.2f, 8.2f, 0f, true, true, 3.8f, 12f)
            arcTo(8.2f, 8.2f, 0f, true, true, 20.2f, 12f)
            moveTo(12f, 8.2f)
            lineTo(12f, 15.2f)
            moveTo(9f, 12.6f)
            lineTo(12f, 15.6f)
            lineTo(15f, 12.6f)
        }
    }

    val SupportChannel: ImageVector by lazy {
        roundedStrokeIcon("SupportChannel", strokeWidth = 2.5f) {
            moveTo(20.2f, 4.4f)
            lineTo(3.8f, 10.6f)
            lineTo(10.5f, 13.5f)
            lineTo(13.4f, 20.2f)
            close()
            moveTo(10.5f, 13.5f)
            lineTo(15.2f, 9.2f)
        }
    }

    val DiscussionGroup: ImageVector by lazy { SmsOtpAutoFill }

    val MinusBold: ImageVector by lazy {
        roundedStrokeIcon("MinusBold", strokeWidth = 2.5f) {
            moveTo(5.5f, 12f)
            lineTo(18.5f, 12f)
        }
    }

    val PlusBold: ImageVector by lazy {
        roundedStrokeIcon("PlusBold", strokeWidth = 2.5f) {
            moveTo(5.5f, 12f)
            lineTo(18.5f, 12f)
            moveTo(12f, 5.5f)
            lineTo(12f, 18.5f)
        }
    }

    val ChevronDownBold: ImageVector by lazy {
        roundedStrokeIcon("ChevronDownBold", strokeWidth = 2.5f) {
            moveTo(6.5f, 9.25f)
            lineTo(12f, 14.75f)
            lineTo(17.5f, 9.25f)
        }
    }
}
