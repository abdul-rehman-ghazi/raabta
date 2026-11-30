package com.hotmail.arehmananis.raabta.namaz

import com.hotmail.arehmananis.raabta.storage.RuntimeRepository
import java.time.Instant
import javax.inject.Inject

class SessionNamazActivity @Inject constructor(private val runtime: RuntimeRepository) : NamazActivity {
    override suspend fun isActiveAt(now: Instant): Boolean = runtime.current().namaz is NamazStatus.Active
}
