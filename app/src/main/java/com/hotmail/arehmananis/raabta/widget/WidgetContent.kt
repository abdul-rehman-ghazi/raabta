package com.hotmail.arehmananis.raabta.widget

import com.hotmail.arehmananis.raabta.namaz.NamazNoticeText
import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.RuntimeState
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class WidgetAction { START_NAMAZ, END_NAMAZ }

data class WidgetContent(val status: String, val action: WidgetAction)

fun widgetContent(runtime: RuntimeState, zone: ZoneId): WidgetContent = when (val namaz = runtime.namaz) {
    is NamazStatus.Active -> WidgetContent(NamazNoticeText.title(namaz.session, zone), WidgetAction.END_NAMAZ)
    NamazStatus.Inactive -> WidgetContent(idleStatus(runtime.lastKnownRinger), WidgetAction.START_NAMAZ)
}

fun RuntimeRepository.widgetContentFlow(zone: ZoneId): Flow<WidgetContent> =
    flow.map { widgetContent(it, zone) }.distinctUntilChanged()

fun WidgetAction.label(): String = when (this) {
    WidgetAction.START_NAMAZ -> "Namaz now"
    WidgetAction.END_NAMAZ -> "End namaz now"
}

private fun idleStatus(ringer: RingerMode): String = when (ringer) {
    RingerMode.NORMAL -> "Sound on"
    RingerMode.VIBRATE -> "Vibrate · ring-through on"
    RingerMode.SILENT -> "Silent · ring-through on"
}
