package com.example.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.core.PushEngineController
import com.example.core.PushMode
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HyperPushTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val appContext = applicationContext
        val prefs = HyperPushPreferences(appContext)
        val wasActive = prefs.isEngineActive()
        val currentMode = prefs.getPushMode()
        val wasPkMode = currentMode == PushMode.MAX_PK_OFF || prefs.isPowerKeeperDisabled()
        val nextActive = !wasActive

        prefs.setEngineActive(nextActive)
        syncTileState()

        tileScope.launch {
            runCatching {
                val controller = PushEngineController(appContext)
                controller.applyActiveState(wasPowerKeeperMode = wasPkMode)
            }
            withContext(Dispatchers.Main) {
                syncTileState()
            }
        }
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val prefs = HyperPushPreferences(applicationContext)
        val isActive = prefs.isEngineActive()
        val mode = prefs.getPushMode()

        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.app_name)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (!isActive) {
                getString(R.string.tile_subtitle_paused)
            } else {
                when (mode) {
                    PushMode.SHIZUKU -> getString(R.string.tile_subtitle_shizuku)
                    PushMode.NORMAL -> getString(R.string.tile_subtitle_normal)
                    PushMode.MAX_PK_OFF -> getString(R.string.tile_subtitle_max)
                }
            }
        }

        runCatching { tile.updateTile() }
    }
}
