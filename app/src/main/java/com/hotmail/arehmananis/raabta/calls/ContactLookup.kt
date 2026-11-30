package com.hotmail.arehmananis.raabta.calls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.PhoneLookup
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ContactLookup @Inject constructor(@ApplicationContext private val context: Context) {

    /** Contact names for a number, so a network call can match the same person's WhatsApp call by name. */
    fun namesFor(number: String): List<String> {
        if (number.isBlank() || !canReadContacts()) return emptyList()
        val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        val cursor = context.contentResolver.query(uri, arrayOf(PhoneLookup.DISPLAY_NAME), null, null, null)
            ?: return emptyList()
        return cursor.use { rows -> generateSequence { if (rows.moveToNext()) rows.getString(0) else null }.toList() }
    }

    private fun canReadContacts(): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
}
