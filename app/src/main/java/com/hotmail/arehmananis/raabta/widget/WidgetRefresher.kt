package com.hotmail.arehmananis.raabta.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.hotmail.arehmananis.raabta.di.ApplicationScope
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class WidgetSources @Inject constructor(val runtime: RuntimeRepository, val clock: Clock)

/** Namaz can start or end from alarms, the tile or the app, so the widget redraws whenever its content changes. */
@Singleton
class WidgetRefresher @Inject constructor(
    private val sources: WidgetSources,
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
) {

    fun start() {
        scope.launch {
            sources.runtime.flow
                .map { widgetContent(it, sources.clock.zone) }
                .distinctUntilChanged()
                .collect { NamazWidget().updateAll(context) }
        }
    }
}
