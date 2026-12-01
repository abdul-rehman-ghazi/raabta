package com.hotmail.arehmananis.raabta.ui.contacts

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsPickerSessionContract
import androidx.test.core.app.ApplicationProvider
import com.hotmail.arehmananis.raabta.calls.ChosenContact
import kotlin.test.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PickedContactReaderTest {

    private val sessionColumns =
        arrayOf(ContactsContract.Data.CONTACT_ID, ContactsContract.Data.DISPLAY_NAME, Phone.NUMBER)
    private val ammiUri = Uri.parse("content://com.android.contacts/contacts/lookup/ammi/1")
    private val sessionAuthority = "0@${ContactsPickerSessionContract.AUTHORITY}"
    private val sessionUri = Uri.parse("content://$sessionAuthority/sessions/abc")
    private val resolver = ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver

    private fun sessionRows(vararg rows: Array<String>): Cursor =
        MatrixCursor(sessionColumns).apply { rows.forEach(::addRow) }

    @Before
    fun registerContactsProviders() {
        ShadowContentResolver.registerProviderInternal(ContactsContract.AUTHORITY, FakeProvider(::contactsWithoutNumberAccess))
        // The real session Uri carries the user id before the authority, and Robolectric matches the whole of it.
        ShadowContentResolver.registerProviderInternal(
            sessionAuthority,
            FakeProvider { sessionRows(arrayOf("1", "Ammi", "+923001234567"), arrayOf("2", "Abbu", "+923007654321")) },
        )
    }

    private fun contactsWithoutNumberAccess(uri: Uri): Cursor {
        if (uri == Phone.CONTENT_URI) throw SecurityException("READ_CONTACTS needed")
        return MatrixCursor(arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME))
            .apply { addRow(arrayOf("1", "Ammi")) }
    }

    @Test
    fun session_rows_of_two_people_become_two_contacts() {
        val rows = sessionRows(arrayOf("1", "Ammi", "+923001234567"), arrayOf("2", "Abbu", "+923007654321"))

        assertEquals(
            listOf(
                ChosenContact("Ammi", listOf("+923001234567")),
                ChosenContact("Abbu", listOf("+923007654321")),
            ),
            chosenContactsFrom(rows),
        )
    }

    @Test
    fun session_rows_of_one_person_gather_all_their_picked_numbers() {
        val rows = sessionRows(arrayOf("1", "Ammi", "+923001234567"), arrayOf("1", "Ammi", "+923009998888"))

        assertEquals(
            listOf(ChosenContact("Ammi", listOf("+923001234567", "+923009998888"))),
            chosenContactsFrom(rows),
        )
    }

    @Test
    fun a_number_repeated_in_the_session_is_kept_once() {
        val rows = sessionRows(arrayOf("1", "Ammi", "+923001234567"), arrayOf("1", "Ammi", "+923001234567"))

        assertEquals(listOf(ChosenContact("Ammi", listOf("+923001234567"))), chosenContactsFrom(rows))
    }

    @Test
    fun a_session_row_without_a_number_still_names_the_contact() {
        val rows = MatrixCursor(sessionColumns).apply { addRow(arrayOf("1", "Ammi", null)) }

        assertEquals(listOf(ChosenContact("Ammi", emptyList())), chosenContactsFrom(rows))
    }

    @Test
    fun a_session_row_without_a_contact_id_is_skipped() {
        val rows = MatrixCursor(sessionColumns).apply {
            addRow(arrayOf(null, "Ghost", "+923000000000"))
            addRow(arrayOf("1", "Ammi", "+923001234567"))
        }

        assertEquals(listOf(ChosenContact("Ammi", listOf("+923001234567"))), chosenContactsFrom(rows))
    }

    @Test
    fun a_session_row_without_a_name_falls_back_to_its_number() {
        val rows = MatrixCursor(sessionColumns).apply { addRow(arrayOf("1", null, "+923001234567")) }

        assertEquals(listOf(ChosenContact("+923001234567", listOf("+923001234567"))), chosenContactsFrom(rows))
    }

    @Test
    fun a_session_that_cannot_be_read_gives_no_contacts() {
        ShadowContentResolver.registerProviderInternal(sessionAuthority, FakeProvider { throw SecurityException("session expired") })

        assertEquals(emptyList(), readPickedContacts(resolver, listOf(sessionUri)))
    }

    @Test
    fun a_session_uri_is_read_through_the_picker_session() {
        val contacts = readPickedContacts(resolver, listOf(sessionUri))

        assertEquals(listOf("Ammi", "Abbu"), contacts.map { it.displayName })
    }

    @Test
    fun session_numbers_are_read_without_contacts_access() {
        val contacts = readPickedContacts(resolver, listOf(sessionUri))

        assertEquals(listOf("+923001234567"), contacts.first().numbers)
    }

    @Test
    fun a_picked_contact_keeps_its_name_when_numbers_need_contacts_access() {
        val contacts = readPickedContacts(resolver, listOf(ammiUri))

        assertEquals(listOf(ChosenContact("Ammi", emptyList())), contacts)
    }

    private class FakeProvider(private val answer: (Uri) -> Cursor) : ContentProvider() {
        override fun onCreate() = true
        override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?) = answer(uri)
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
    }
}
