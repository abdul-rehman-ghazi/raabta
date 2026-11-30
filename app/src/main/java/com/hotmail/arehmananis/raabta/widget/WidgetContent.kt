package com.hotmail.arehmananis.raabta.widget

import com.hotmail.arehmananis.raabta.namaz.NamazNoticeText
import com.hotmail.arehmananis.raabta.namaz.NamazStatus
import com.hotmail.arehmananis.raabta.sound.RingerMode
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import com.hotmail.arehmananis.raabta.storage.RuntimeState
import java.time.Clock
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

// The zone is read per emission because the clock outlives the process's first zone if the owner travels.
fun RuntimeRepository.widgetContentFlow(clock: Clock): Flow<WidgetContent> =
    flow.map { widgetContent(it, clock.zone) }.distinctUntilChanged()

// A tap carries the action the owner saw. Taps are handled one after another, so deciding from the live status
// would turn a double tap on "Namaz now" into start followed by end. A tap without the parameter comes from a
// pending intent created before this existed, and falls back to the live status.
fun actionToRun(shownActionName: String?, status: NamazStatus): WidgetAction = when {
    shownActionName != null -> WidgetAction.valueOf(shownActionName)
    status is NamazStatus.Active -> WidgetAction.END_NAMAZ
    else -> WidgetAction.START_NAMAZ
}

fun WidgetAction.label(): String = when (this) {
    WidgetAction.START_NAMAZ -> "Namaz now"
    WidgetAction.END_NAMAZ -> "End namaz now"
}

private fun idleStatus(ringer: RingerMode): String = when (ringer) {
    RingerMode.NORMAL -> "Sound on"
    RingerMode.VIBRATE -> "Vibrate · ring-through on"
    RingerMode.SILENT -> "Silent · ring-through on"
}
