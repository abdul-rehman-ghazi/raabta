package com.hotmail.arehmananis.raabta.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import com.hotmail.arehmananis.raabta.time.clockStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Namaz can start or end from alarms, the tile or the app, so the widget redraws whenever its content changes. */
@Singleton
class WidgetRefresher @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
) {

    fun start() {
        val entryPoint = widgetEntryPoint(context)
        scope.launch {
            entryPoint.runtime().widgetContentFlow(entryPoint.clock(), context::clockStyle).collect { refreshWidgets() }
        }
    }

    // One failed update (for example before the user unlocks the device) must not end the collector for the process.
    private suspend fun refreshWidgets() {
        try {
            NamazWidget().updateAll(context)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            Log.e("Raabta", "Widget refresh failed", failure)
        }
    }
}
