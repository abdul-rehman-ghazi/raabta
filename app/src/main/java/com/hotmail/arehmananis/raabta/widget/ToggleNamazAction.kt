package com.hotmail.arehmananis.raabta.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll

/** The same two calls as the Quick Settings tile, so the widget and the tile can never disagree. */
class ToggleNamazAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val entryPoint = widgetEntryPoint(context)
        when (actionToRun(parameters[ShownActionKey], entryPoint.store().status())) {
            WidgetAction.START_NAMAZ -> entryPoint.controller().startFromButton()
            WidgetAction.END_NAMAZ -> entryPoint.reactions().endNamazNow()
        }
        NamazWidget().updateAll(context)
    }

    companion object {
        val ShownActionKey = ActionParameters.Key<String>("shown_widget_action")
    }
}
