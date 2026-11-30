package com.hotmail.arehmananis.raabta.widget

import android.content.Context
import com.hotmail.arehmananis.raabta.namaz.NamazController
import com.hotmail.arehmananis.raabta.namaz.NamazStore
import com.hotmail.arehmananis.raabta.namaz.RingerReactions
import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Clock

/**
 * Glance creates its classes itself, so Hilt is reached through this entry point instead of field injection.
 * WidgetRefresher uses it too, which keeps its constructor within three parameters.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun runtime(): RuntimeRepository
    fun store(): NamazStore
    fun controller(): NamazController
    fun reactions(): RingerReactions
    fun clock(): Clock
}

fun widgetEntryPoint(context: Context): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
