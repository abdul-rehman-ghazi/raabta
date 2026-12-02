package com.hotmail.arehmananis.raabta.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.hotmail.arehmananis.raabta.R
import com.hotmail.arehmananis.raabta.time.clockStyle
import com.hotmail.arehmananis.raabta.ui.MainActivity

class NamazWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(WidgetSizes.all)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = widgetEntryPoint(context)
        val clock = entryPoint.clock()
        val initialContent = widgetContent(entryPoint.runtime().current(), clock.zone, context.clockStyle())
        provideContent {
            // Glance keeps one composition alive per widget and does not re-run provideGlance on updateAll, so the
            // content has to be observed here or a live widget would keep showing its first state.
            val content by remember { entryPoint.runtime().widgetContentFlow(clock, context::clockStyle) }.collectAsState(initialContent)
            GlanceTheme(colors = RaabtaWidgetColors) { WidgetBody(content) }
        }
    }
}

private val WidgetContent.isNamaz: Boolean get() = action == WidgetAction.END_NAMAZ

private const val DETAIL_ALPHA = 0.8f

@Composable
private fun WidgetBody(content: WidgetContent) {
    when (widgetLayoutFor(LocalSize.current)) {
        WidgetLayout.SMALL -> SmallBody(content)
        WidgetLayout.MEDIUM -> MediumBody(content)
        WidgetLayout.TALL -> TallBody(content)
    }
}

@Composable
private fun SmallBody(content: WidgetContent) {
    Box(
        modifier = GlanceModifier.fillMaxSize().widgetSurface(content),
        contentAlignment = Alignment.Center,
    ) {
        IconOnlyActionButton(content)
    }
}

@Composable
private fun MediumBody(content: WidgetContent) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .widgetSurface(content)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusText(content, fontSize = 14.sp, modifier = GlanceModifier.defaultWeight().padding(end = 8.dp))
        ActionButton(content)
    }
}

@Composable
private fun TallBody(content: WidgetContent) {
    Column(modifier = GlanceModifier.fillMaxSize().widgetSurface(content).padding(16.dp)) {
        StatusText(content, fontSize = 16.sp)
        DetailText(content)
        Spacer(modifier = GlanceModifier.defaultWeight())
        ActionButton(content, modifier = GlanceModifier.fillMaxWidth())
    }
}

@Composable
private fun GlanceModifier.widgetSurface(content: WidgetContent): GlanceModifier =
    appWidgetBackground()
        .background(if (content.isNamaz) ColorProvider(WidgetColors.green) else GlanceTheme.colors.surface)
        .cornerRadius(24.dp)

@Composable
private fun StatusText(content: WidgetContent, fontSize: TextUnit, modifier: GlanceModifier = GlanceModifier) {
    val color = if (content.isNamaz) ColorProvider(WidgetColors.lightGold) else GlanceTheme.colors.onSurface
    Text(
        text = content.status,
        style = TextStyle(color = color, fontSize = fontSize, fontWeight = FontWeight.Medium),
        maxLines = 2,
        modifier = modifier.clickable(actionStartActivity<MainActivity>()),
    )
}

@Composable
private fun DetailText(content: WidgetContent) {
    Text(
        text = content.detail,
        style = TextStyle(color = detailColor(content), fontSize = 13.sp, fontWeight = FontWeight.Normal),
        maxLines = 2,
        modifier = GlanceModifier.padding(top = 4.dp).clickable(actionStartActivity<MainActivity>()),
    )
}

// Glance cannot apply alpha to a theme ColorProvider, so the 80% tint is derived from the concrete status colours.
private fun detailColor(content: WidgetContent): ColorProvider =
    if (content.isNamaz) {
        ColorProvider(day = WidgetColors.lightGold.copy(alpha = DETAIL_ALPHA), night = WidgetColors.lightGold.copy(alpha = DETAIL_ALPHA))
    } else {
        ColorProvider(day = WidgetColors.darkSurface.copy(alpha = DETAIL_ALPHA), night = WidgetColors.lightSurface.copy(alpha = DETAIL_ALPHA))
    }

private class ActionButtonColors(val background: ColorProvider, val content: ColorProvider)

@Composable
private fun actionButtonColors(content: WidgetContent): ActionButtonColors =
    if (content.isNamaz) {
        ActionButtonColors(ColorProvider(WidgetColors.gold), ColorProvider(WidgetColors.green))
    } else {
        ActionButtonColors(GlanceTheme.colors.primary, GlanceTheme.colors.onPrimary)
    }

private fun shownActionCallback(content: WidgetContent): Action =
    actionRunCallback<ToggleNamazAction>(actionParametersOf(ToggleNamazAction.ShownActionKey to content.action.name))

@Composable
private fun ActionIcon(colors: ActionButtonColors, size: Dp) {
    Image(
        provider = ImageProvider(R.drawable.ic_widget_mosque),
        contentDescription = null,
        modifier = GlanceModifier.size(size),
        colorFilter = ColorFilter.tint(colors.content),
    )
}

// Glance's Button has no icon slot, so the button is a clickable Row holding the icon and the label.
@Composable
private fun ActionButton(content: WidgetContent, modifier: GlanceModifier = GlanceModifier) {
    val colors = actionButtonColors(content)
    Row(
        modifier = modifier
            .background(colors.background)
            .cornerRadius(20.dp)
            // 14dp plus the 20dp label line reaches the 48dp minimum touch target.
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics { contentDescription = content.action.label() }
            .clickable(shownActionCallback(content)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionIcon(colors, size = 18.dp)
        Text(
            text = content.action.label(),
            style = TextStyle(color = colors.content, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            modifier = GlanceModifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun IconOnlyActionButton(content: WidgetContent) {
    val colors = actionButtonColors(content)
    Box(
        modifier = GlanceModifier
            .size(48.dp)
            .background(colors.background)
            .cornerRadius(20.dp)
            .semantics { contentDescription = content.action.label() }
            .clickable(shownActionCallback(content)),
        contentAlignment = Alignment.Center,
    ) {
        ActionIcon(colors, size = 24.dp)
    }
}
