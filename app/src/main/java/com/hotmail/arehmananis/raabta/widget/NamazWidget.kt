package com.hotmail.arehmananis.raabta.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.hotmail.arehmananis.raabta.ui.MainActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class NamazWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = widgetEntryPoint(context)
        val initialContent = widgetContent(entryPoint.runtime().current(), entryPoint.clock().zone)
        provideContent {
            // Glance keeps one composition alive per widget and does not re-run provideGlance on updateAll, so the
            // content has to be observed here or a live widget would keep showing its first state.
            val content by remember { entryPoint.contentFlow() }.collectAsState(initialContent)
            GlanceTheme(colors = RaabtaWidgetColors) { WidgetBody(content) }
        }
    }
}

private fun WidgetEntryPoint.contentFlow(): Flow<WidgetContent> =
    runtime().flow.map { widgetContent(it, clock().zone) }.distinctUntilChanged()

private val WidgetContent.isNamaz: Boolean get() = action == WidgetAction.END_NAMAZ

@Composable
private fun WidgetBody(content: WidgetContent) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(if (content.isNamaz) ColorProvider(WidgetColors.green) else GlanceTheme.colors.surface)
            .cornerRadius(24.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusText(content)
        ActionButton(content)
    }
}

@Composable
private fun RowScope.StatusText(content: WidgetContent) {
    val color = if (content.isNamaz) ColorProvider(WidgetColors.lightGold) else GlanceTheme.colors.onSurface
    Text(
        text = content.status,
        style = TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium),
        maxLines = 2,
        modifier = GlanceModifier.defaultWeight().padding(end = 8.dp).clickable(actionStartActivity<MainActivity>()),
    )
}

@Composable
private fun ActionButton(content: WidgetContent) {
    val colors = if (content.isNamaz) {
        ButtonDefaults.buttonColors(
            backgroundColor = ColorProvider(WidgetColors.gold),
            contentColor = ColorProvider(WidgetColors.green),
        )
    } else {
        ButtonDefaults.buttonColors()
    }
    Button(
        text = content.action.label(),
        onClick = actionRunCallback<ToggleNamazAction>(),
        colors = colors,
    )
}
