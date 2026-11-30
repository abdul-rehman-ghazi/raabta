package com.hotmail.arehmananis.raabta.namaz

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class NamazTileService : TileService() {

    @Inject lateinit var controller: NamazController
    @Inject lateinit var reactions: RingerReactions
    @Inject lateinit var store: NamazStore
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onStartListening() {
        scope.launch { render(store.status()) }
    }

    override fun onClick() {
        scope.launch {
            if (store.status() is NamazStatus.Active) reactions.endNamazNow() else controller.startFromButton()
            render(store.status())
        }
    }

    private suspend fun render(status: NamazStatus) = withContext(Dispatchers.Main) {
        val tile = qsTile ?: return@withContext
        tile.state = if (status is NamazStatus.Active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Namaz"
        tile.updateTile()
    }
}
