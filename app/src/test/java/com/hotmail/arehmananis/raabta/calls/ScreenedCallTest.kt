package com.hotmail.arehmananis.raabta.calls

import android.net.Uri
import android.telecom.Call
import android.telecom.PhoneAccount
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScreenedCallTest {

    private val telHandle = Uri.parse("tel:+923001234567")

    @Test
    fun incoming_tel_call_yields_its_number() {
        val number = screenedNumber(Call.Details.DIRECTION_INCOMING, telHandle)

        assertEquals("+923001234567", number)
    }

    @Test
    fun outgoing_call_is_ignored() {
        val number = screenedNumber(Call.Details.DIRECTION_OUTGOING, telHandle)

        assertNull(number)
    }

    @Test
    fun non_tel_handle_is_ignored() {
        val sipHandle = Uri.parse("sip:alice@example.com")

        val number = screenedNumber(Call.Details.DIRECTION_INCOMING, sipHandle)

        assertNull(number)
    }

    @Test
    fun missing_handle_is_ignored() {
        val number = screenedNumber(Call.Details.DIRECTION_INCOMING, null)

        assertNull(number)
    }

    @Test
    fun blank_number_is_ignored() {
        val blankHandle = Uri.fromParts(PhoneAccount.SCHEME_TEL, " ", null)

        val number = screenedNumber(Call.Details.DIRECTION_INCOMING, blankHandle)

        assertNull(number)
    }

    @Test
    fun allow_response_changes_nothing() {
        val response = allowUnchanged()

        val changesAnything = listOf(
            response.disallowCall,
            response.rejectCall,
            response.silenceCall,
            response.skipCallLog,
            response.skipNotification,
        ).any { it }
        assertFalse(changesAnything)
    }
}
