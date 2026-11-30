package com.hotmail.arehmananis.raabta

import android.app.Application
import com.hotmail.arehmananis.raabta.system.createNotificationChannels
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RaabtaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels(this)
    }
}
