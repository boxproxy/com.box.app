package com.box.app.tile

import android.content.ComponentName
import android.service.quicksettings.TileService
import com.box.app.AppApplication

object BoxServiceTileSync {
    fun requestUpdate() {
        runCatching {
            TileService.requestListeningState(
                AppApplication.appContext,
                ComponentName(AppApplication.appContext, BoxServiceTileService::class.java)
            )
        }
    }
}
