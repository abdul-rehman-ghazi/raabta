package com.hotmail.arehmananis.raabta.calls

import javax.inject.Inject
import javax.inject.Singleton

/** Whether call watching is bound right now; the UI and the listener share one process. */
@Singleton
class ListenerHealth @Inject constructor() {
    @Volatile var connected: Boolean = false
}
