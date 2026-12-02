package com.hotmail.arehmananis.raabta.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class NamazWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(WidgetSizes.all)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        coroutineScope {
            val entryPoint = widgetEntryPoint(context)
            val clock = entryPoint.clock()
            val initialContent = widgetContent(entryPoint.runtime().current(), clock.zone, context.clockStyle())
            // Glance keeps one composition alive per widget and does not re-run provideGlance on updateAll, so the
            // content has to be observed inside this session or a live widget would keep showing its first state.
            // Responsive mode runs the content lambda once per declared size, so the shared state keeps that to a
            // single subscription.
            val content = entryPoint.runtime()
                .widgetContentFlow(clock, context::clockStyle)
                .stateIn(this, SharingStarted.Eagerly, initialContent)
            provideContent {
                val current by content.collectAsState()
                GlanceTheme(colors = RaabtaWidgetColors) { WidgetBody(current) }
            }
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
        StatusText(
            content,
            fontSize = 14.sp,
            modifier = GlanceModifier.defaultWeight().padding(end = 8.dp).clickable(actionStartActivity<MainActivity>()),
        )
        ActionButton(content)
    }
}

@Composable
private fun TallBody(content: WidgetContent) {
    Column(modifier = GlanceModifier.fillMaxSize().widgetSurface(content).padding(16.dp)) {
        // The weighted text block absorbs any overflow, and the unweighted button is measured first, so a long
        // string or a large font clips the text instead of the button.
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            StatusText(content, fontSize = 16.sp)
            DetailText(content)
        }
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
    Text(
        text = content.status,
        style = TextStyle(color = statusTextColor(content).provider(), fontSize = fontSize, fontWeight = FontWeight.Medium),
        maxLines = 2,
        modifier = modifier,
    )
}

@Composable
private fun DetailText(content: WidgetContent) {
    Text(
        text = content.detail,
        style = TextStyle(color = statusTextColor(content).provider(alpha = DETAIL_ALPHA), fontSize = 13.sp, fontWeight = FontWeight.Normal),
        maxLines = 2,
        modifier = GlanceModifier.padding(top = 4.dp),
    )
}

private class DayNightColor(val day: Color, val night: Color) {
    fun provider(alpha: Float = 1f): ColorProvider = ColorProvider(day = day.copy(alpha = alpha), night = night.copy(alpha = alpha))
}

// Glance cannot apply alpha to a theme ColorProvider, so both the status colour and its 80% detail tint come from
// these concrete day and night colours, which mirror the onSurface roles in RaabtaWidgetColors.
private fun statusTextColor(content: WidgetContent): DayNightColor =
    if (content.isNamaz) {
        DayNightColor(day = WidgetColors.lightGold, night = WidgetColors.lightGold)
    } else {
        DayNightColor(day = WidgetColors.darkSurface, night = WidgetColors.lightSurface)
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

private fun GlanceModifier.actionButtonSurface(content: WidgetContent, colors: ActionButtonColors): GlanceModifier =
    background(colors.background)
        .cornerRadius(20.dp)
        .semantics { contentDescription = content.action.label() }
        .clickable(shownActionCallback(content))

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
            .actionButtonSurface(content, colors)
            // 14dp plus the 20dp label line reaches the 48dp minimum touch target.
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
            .actionButtonSurface(content, colors),
        contentAlignment = Alignment.Center,
    ) {
        ActionIcon(colors, size = 24.dp)
    }
}
