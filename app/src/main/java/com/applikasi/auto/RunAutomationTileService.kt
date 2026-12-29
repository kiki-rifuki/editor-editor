package com.applikasi.auto

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class RunAutomationTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val list = Automations.load(this)
        val index = getSharedPreferences("qs", MODE_PRIVATE).getInt("automation", -1)
        val automation = list.getOrNull(index)
        if (automation == null) {
            DebugLog.append(this, "QS TILE: belum ada automasi terpilih")
            DebugLog.show(this, getString(R.string.qs_tile_unselected))
        } else {
            val label = Automations.displayLabel(this, index, automation)
            DebugLog.append(this, "QS TILE RUN [$index] $label")
            DebugLog.show(this, getString(R.string.qs_tile_running, label))
            Actions.run(this, label, automation.actions)
        }
        updateTile()
    }

    private fun updateTile() {
        qsTile?.let { tile ->
            val index = getSharedPreferences("qs", MODE_PRIVATE).getInt("automation", -1)
            val automation = Automations.load(this).getOrNull(index)
            tile.state = if (automation != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.label = if (automation != null) {
                Automations.displayLabel(this, index, automation)
            } else {
                getString(R.string.qs_tile_unselected)
            }
            tile.icon = Icon.createWithResource(this, android.R.drawable.ic_media_play)
            tile.updateTile()
        }
    }
}
