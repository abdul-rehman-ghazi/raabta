package com.hotmail.arehmananis.raabta.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.hotmail.arehmananis.raabta.namaz.NamazStatus

/** The same two calls as the Quick Settings tile, so the widget and the tile can never disagree. */
class ToggleNamazAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val entryPoint = widgetEntryPoint(context)
        if (entryPoint.store().status() is NamazStatus.Active) {
            entryPoint.reactions().endNamazNow()
        } else {
            entryPoint.controller().startFromButton()
        }
        NamazWidget().updateAll(context)
    }
}
