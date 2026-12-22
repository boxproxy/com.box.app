package com.box.app.tile

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.box.app.R
import com.box.app.data.AppIconManager
import com.box.app.data.backend.BoxServiceStatusReader
import com.box.app.data.backend.HomeServiceControlRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BoxServiceTileService : TileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        unlockAndRun {
            startToggleService()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshTileState() {
        serviceScope.launch {
            updateTile(isRunning = BoxServiceStatusReader.loadServiceStatus().data?.isRunning == true)
        }
    }

    private fun startToggleService() {
        showWorkingTile()
        serviceScope.launch {
            val current = BoxServiceStatusReader.loadServiceStatus().data
            val result = if (current?.isRunning == true) {
                HomeServiceControlRepository.stopService()
            } else {
                HomeServiceControlRepository.startService()
            }
            updateTile(isRunning = BoxServiceStatusReader.loadServiceStatus().data?.isRunning == true)
            if (!result.isSuccess) {
                Toast.makeText(
                    applicationContext,
                    result.output.ifBlank { getString(R.string.home_service_action_failed) },
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showWorkingTile() {
        val tile = qsTile ?: return
        tile.state = Tile.STATE_UNAVAILABLE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(R.string.tile_service_working)
            tile.stateDescription = getString(R.string.tile_service_working)
        }
        tile.label = getString(R.string.tile_service_label)
        tile.icon = Icon.createWithResource(this, AppIconManager.currentSpec(this).statusIconRes)
        tile.updateTile()
    }

    private fun updateTile(isRunning: Boolean) {
        val tile = qsTile ?: return
        val statusText = getString(
            if (isRunning) R.string.home_service_status_running
            else R.string.home_service_status_stopped
        )
        tile.label = getString(R.string.tile_service_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = statusText
            tile.stateDescription = statusText
        }
        tile.icon = Icon.createWithResource(this, AppIconManager.currentSpec(this).statusIconRes)
        tile.state = if (isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
