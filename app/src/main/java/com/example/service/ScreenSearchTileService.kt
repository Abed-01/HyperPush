package com.example.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.core.ShizukuShellExecutor

/**
 * Lightweight Quick Settings Tile that collapses the shade / Control Center and invokes
 * Google's Assist / Screen Search overlay in 1 tap (or via Xiaomi Back Tap).
 */
class ScreenSearchTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        syncTile()

        val candidates = buildList {
            add(
                Intent(Intent.ACTION_ASSIST).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            add(
                Intent(Intent.ACTION_VOICE_COMMAND).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            runCatching {
                packageManager.getLaunchIntentForPackage(ShizukuShellExecutor.GOOGLE_APP_PACKAGE)
            }.getOrNull()?.let { launchIntent ->
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                add(launchIntent)
            }
        }

        // Prefer the first intent that resolves cleanly on device, then fall back through remaining options.
        val ordered = candidates.sortedByDescending { intent ->
            runCatching { intent.resolveActivity(packageManager) != null }.getOrDefault(false)
        }

        for (intent in ordered) {
            if (launchAndCollapse(intent)) {
                return
            }
        }
    }

    private fun launchAndCollapse(intent: Intent): Boolean {
        val launchedViaTile = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pendingIntent = PendingIntent.getActivity(
                    this,
                    REQUEST_CODE_SCREEN_SEARCH,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                startActivityAndCollapse(pendingIntent)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            true
        } catch (_: Throwable) {
            false
        }

        if (launchedViaTile) return true

        return try {
            startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        tile.state = Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_screen_search_label)
        runCatching { tile.updateTile() }
    }

    companion object {
        private const val REQUEST_CODE_SCREEN_SEARCH = 5229
    }
}
