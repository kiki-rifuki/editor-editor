package com.applikasi.auto

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class DebugTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        DebugLog.snapshot(this)
        DebugLog.show(this, "Snapshot debug ditulis ke debug.log")
        updateTile()
    }

    private fun updateTile() {
        qsTile?.let { tile ->
            tile.state = if (TriggerService.isRunning(this)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.label = getString(R.string.debug_tile_label)
            tile.icon = Icon.createWithResource(this, android.R.drawable.ic_menu_manage)
            tile.updateTile()
        }
    }
}
