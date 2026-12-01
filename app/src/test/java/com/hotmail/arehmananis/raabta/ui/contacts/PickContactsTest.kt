package com.hotmail.arehmananis.raabta.ui.contacts

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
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

    private val contract = PickContacts()
    private val ammi = Uri.parse("content://com.android.contacts/contacts/lookup/ammi/1")
    private val wife = Uri.parse("content://com.android.contacts/contacts/lookup/wife/2")

    @Test
    fun picker_is_asked_to_allow_multiple_contacts() {
        val intent = contract.createIntent(ApplicationProvider.getApplicationContext(), Unit)

        assertTrue(intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false))
    }

    @Test
    fun every_contact_in_the_clip_data_is_returned() {
        val result = Intent().apply {
            clipData = ClipData.newRawUri(null, ammi).apply { addItem(ClipData.Item(wife)) }
        }

        assertEquals(listOf(ammi, wife), contract.parseResult(Activity.RESULT_OK, result))
    }

    @Test
    fun a_single_pick_from_an_older_picker_is_returned() {
        val result = Intent().setData(ammi)

        assertEquals(listOf(ammi), contract.parseResult(Activity.RESULT_OK, result))
    }

    @Test
    fun a_cancelled_pick_returns_no_contacts() {
        assertEquals(emptyList(), contract.parseResult(Activity.RESULT_CANCELED, Intent().setData(ammi)))
    }
}
