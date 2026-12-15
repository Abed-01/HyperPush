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
        val nextActive = !wasActive

        prefs.setEngineActive(nextActive)
        syncTileState()

        tileScope.launch {
            runCatching {
                val controller = PushEngineController(appContext)
                controller.applyActiveState()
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
        val isEngineActive = prefs.isEngineActive()
        val isThermalPaused = prefs.isThermalPaused()
        val isDndPaused = prefs.isDndPaused()
        val isLowBatteryPaused = prefs.isLowBatteryPaused()
        val isSleeping = prefs.isSleepingNow()

        val isEffectivelyRunning = isEngineActive &&
            !isThermalPaused &&
            !isDndPaused &&
            !isLowBatteryPaused &&
            !isSleeping

        tile.state = if (isEffectivelyRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.app_name)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !isEngineActive -> getString(R.string.tile_subtitle_paused)
                isThermalPaused -> getString(R.string.tile_subtitle_thermal_pause)
                isDndPaused -> getString(R.string.tile_subtitle_dnd_pause)
                isLowBatteryPaused -> getString(R.string.tile_subtitle_low_battery)
                isSleeping -> getString(R.string.tile_subtitle_sleep)
                else -> getString(R.string.tile_subtitle_active)
            }
        }

        runCatching { tile.updateTile() }
    }
}
