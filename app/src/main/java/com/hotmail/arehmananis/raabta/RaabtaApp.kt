package com.hotmail.arehmananis.raabta

import android.app.Application
import com.hotmail.arehmananis.raabta.system.createNotificationChannels
import com.hotmail.arehmananis.raabta.widget.WidgetRefresher
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class RaabtaApp : Application() {

    @Inject lateinit var widgetRefresher: WidgetRefresher

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels(this)
        widgetRefresher.start()
    }
}
