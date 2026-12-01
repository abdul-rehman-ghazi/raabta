package com.hotmail.arehmananis.raabta.ui.contacts

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsPickerSessionContract
import com.hotmail.arehmananis.raabta.calls.ChosenContact

/** Reads each picked Uri: Android 17.1's picker session, or a contact from the older contacts picker. */
fun readPickedContacts(resolver: ContentResolver, uris: List<Uri>): List<ChosenContact> =
    uris.flatMap { uri ->
        if (uri.host == ContactsPickerSessionContract.AUTHORITY) readSession(resolver, uri) else readContact(resolver, uri)
    }

/**
 * One row per picked phone number, so a contact appears once for each of its numbers the person ticked.
 * A row with no contact id can't be grouped and is skipped; a contact with no name is shown by its number.
 */
internal fun chosenContactsFrom(sessionRows: Cursor): List<ChosenContact> {
    val idColumn = sessionRows.getColumnIndexOrThrow(ContactsContract.Data.CONTACT_ID)
    val nameColumn = sessionRows.getColumnIndexOrThrow(ContactsContract.Data.DISPLAY_NAME)
    val numberColumn = sessionRows.getColumnIndexOrThrow(Phone.NUMBER)
    val namesById = linkedMapOf<String, String>()
    val numbersById = linkedMapOf<String, LinkedHashSet<String>>()
    while (sessionRows.moveToNext()) {
        val id = sessionRows.getString(idColumn) ?: continue
        val number = sessionRows.getString(numberColumn)
        val name = sessionRows.getString(nameColumn) ?: number ?: continue
        namesById.putIfAbsent(id, name)
        number?.let(numbersById.getOrPut(id) { linkedSetOf() }::add)
    }
    return namesById.map { (id, name) -> ChosenContact(name, numbersById[id]?.toList().orEmpty()) }
}

private fun readSession(resolver: ContentResolver, sessionUri: Uri): List<ChosenContact> {
    val projection = arrayOf(ContactsContract.Data.CONTACT_ID, ContactsContract.Data.DISPLAY_NAME, Phone.NUMBER)
    // A session ends when the picker closes, and Android then refuses the read; no contacts were picked.
    return try {
        resolver.query(sessionUri, projection, null, null, null)?.use(::chosenContactsFrom).orEmpty()
    } catch (_: SecurityException) {
        emptyList()
    }
}

/** The picked contact's name and every phone number, so both WhatsApp and network calls match. */
private fun readContact(resolver: ContentResolver, contactUri: Uri): List<ChosenContact> {
    val projection = arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME)
    val (id, name) = resolver.query(contactUri, projection, null, null, null)?.use { row ->
        if (row.moveToFirst()) row.getString(0) to row.getString(1) else null
    } ?: return emptyList()
    return listOf(ChosenContact(name, numbersOf(resolver, id)))
}

/** Without READ_CONTACTS only the picked contact's own Uri is readable, so its numbers are left out. */
private fun numbersOf(resolver: ContentResolver, contactId: String): List<String> {
    val numbers = try {
        resolver.query(Phone.CONTENT_URI, arrayOf(Phone.NUMBER), "${Phone.CONTACT_ID} = ?", arrayOf(contactId), null)
            ?.use { rows -> generateSequence { if (rows.moveToNext()) rows.getString(0) else null }.toList() }
            .orEmpty()
    } catch (_: SecurityException) {
        emptyList()
    }
    return numbers.distinct()
}
