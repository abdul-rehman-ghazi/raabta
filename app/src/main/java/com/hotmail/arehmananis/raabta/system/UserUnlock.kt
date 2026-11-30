package com.hotmail.arehmananis.raabta.system

import android.content.Context
import android.os.UserManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Before the first unlock after boot only device-protected storage is readable, so settings are off limits. */
class UserUnlock @Inject constructor(@ApplicationContext private val context: Context) {
    fun isUnlocked(): Boolean = context.getSystemService(UserManager::class.java).isUserUnlocked
}
