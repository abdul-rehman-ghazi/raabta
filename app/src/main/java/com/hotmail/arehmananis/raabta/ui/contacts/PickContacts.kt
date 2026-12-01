package com.hotmail.arehmananis.raabta.ui.contacts

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.ContactsPickerSessionContract
import androidx.activity.result.contract.ActivityResultContract

private const val MAX_PICKED_CONTACTS = 100
private const val SDK_INT_FULL_MULTIPLIER = 100_000

/**
 * Picks several contacts at once. From Android 17.1 the system contact picker returns the chosen names and
 * numbers through a session Uri, which needs no READ_CONTACTS. Older phones use the contacts picker, which
 * returns multiple picks in [Intent.getClipData] or one contact in [Intent.getData]; both are read.
 */
class PickContacts(private val sdkIntFull: Int = currentSdkIntFull()) : ActivityResultContract<Unit, List<Uri>>() {

    override fun createIntent(context: Context, input: Unit): Intent {
        if (sdkIntFull >= Build.VERSION_CODES_FULL.CINNAMON_BUN_1) return systemContactPickerIntent()
        return Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val clip = intent.clipData ?: return listOfNotNull(intent.data)
        return clip.uris()
    }
}

/** The picker stays single-select unless [Intent.EXTRA_ALLOW_MULTIPLE] is set, whatever the selection limit says. */
private fun systemContactPickerIntent(): Intent =
    Intent(ContactsPickerSessionContract.ACTION_PICK_CONTACTS)
        .putStringArrayListExtra(
            ContactsPickerSessionContract.EXTRA_PICK_CONTACTS_REQUESTED_DATA_FIELDS,
            arrayListOf(ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE),
        )
        .putExtra(ContactsPickerSessionContract.EXTRA_PICK_CONTACTS_SELECTION_LIMIT, MAX_PICKED_CONTACTS)
        .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)

private fun currentSdkIntFull(): Int {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return Build.VERSION.SDK_INT * SDK_INT_FULL_MULTIPLIER
    return Build.VERSION.SDK_INT_FULL
}

private fun ClipData.uris(): List<Uri> = (0 until itemCount).mapNotNull { getItemAt(it).uri }
