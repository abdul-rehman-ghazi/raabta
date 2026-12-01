package com.hotmail.arehmananis.raabta.ui.contacts

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.ContactsPickerSessionContract
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PickContactsTest {

    private val android17Point1Picker = PickContacts(Build.VERSION_CODES_FULL.CINNAMON_BUN_1)
    private val olderPicker = PickContacts(Build.VERSION_CODES_FULL.CINNAMON_BUN)
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val ammi = Uri.parse("content://com.android.contacts/contacts/lookup/ammi/1")
    private val wife = Uri.parse("content://com.android.contacts/contacts/lookup/wife/2")
    private val session = Uri.parse("content://0@${ContactsPickerSessionContract.AUTHORITY}/sessions/abc")

    @Test
    fun android_17_1_picker_is_the_system_contact_picker() {
        val intent = android17Point1Picker.createIntent(context, Unit)

        assertEquals(ContactsPickerSessionContract.ACTION_PICK_CONTACTS, intent.action)
    }

    @Test
    fun android_17_1_picker_requests_phone_numbers() {
        val intent = android17Point1Picker.createIntent(context, Unit)

        assertEquals(
            listOf(ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE),
            intent.getStringArrayListExtra(ContactsPickerSessionContract.EXTRA_PICK_CONTACTS_REQUESTED_DATA_FIELDS)?.toList(),
        )
    }

    @Test
    fun android_17_1_picker_is_asked_to_allow_multiple_contacts() {
        val intent = android17Point1Picker.createIntent(context, Unit)

        assertTrue(intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false))
    }

    @Test
    fun android_17_1_picker_has_a_selection_limit_it_accepts() {
        val intent = android17Point1Picker.createIntent(context, Unit)

        assertEquals(100, intent.getIntExtra(ContactsPickerSessionContract.EXTRA_PICK_CONTACTS_SELECTION_LIMIT, 0))
    }

    @Test
    fun older_picker_uses_action_pick_on_contacts() {
        val intent = olderPicker.createIntent(context, Unit)

        assertEquals(Intent.ACTION_PICK, intent.action)
        assertEquals(ContactsContract.Contacts.CONTENT_URI, intent.data)
    }

    @Test
    fun older_picker_is_asked_to_allow_multiple_contacts() {
        val intent = olderPicker.createIntent(context, Unit)

        assertTrue(intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false))
    }

    @Test
    fun the_session_uri_from_the_android_17_1_picker_is_returned() {
        val result = Intent().setData(session)

        assertEquals(listOf(session), android17Point1Picker.parseResult(Activity.RESULT_OK, result))
    }

    @Test
    fun every_contact_in_the_clip_data_is_returned() {
        val result = Intent().apply {
            clipData = ClipData.newRawUri(null, ammi).apply { addItem(ClipData.Item(wife)) }
        }

        assertEquals(listOf(ammi, wife), olderPicker.parseResult(Activity.RESULT_OK, result))
    }

    @Test
    fun a_single_pick_from_an_older_picker_is_returned() {
        val result = Intent().setData(ammi)

        assertEquals(listOf(ammi), olderPicker.parseResult(Activity.RESULT_OK, result))
    }

    @Test
    fun a_cancelled_pick_returns_no_contacts() {
        assertEquals(emptyList(), olderPicker.parseResult(Activity.RESULT_CANCELED, Intent().setData(ammi)))
    }
}
