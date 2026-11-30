package com.hotmail.arehmananis.raabta.ui.contacts

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hotmail.arehmananis.raabta.calls.ChosenContact
import com.hotmail.arehmananis.raabta.calls.withAdded
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.system.launchOrExplain
import com.hotmail.arehmananis.raabta.ui.GroupPosition
import com.hotmail.arehmananis.raabta.ui.RaabtaScaffold
import com.hotmail.arehmananis.raabta.ui.SectionCard
import com.hotmail.arehmananis.raabta.ui.groupPosition
import com.hotmail.arehmananis.raabta.ui.shape
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ContactsViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {

    val contacts = settings.flow.map { it.chosenContacts }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun add(contact: ChosenContact) = viewModelScope.launch {
        settings.update { it.copy(chosenContacts = it.chosenContacts.withAdded(contact)) }
    }

    fun remove(contact: ChosenContact) = viewModelScope.launch {
        settings.update { it.copy(chosenContacts = it.chosenContacts - contact) }
    }
}

@Composable
fun ContactsScreen(back: () -> Unit, viewModel: ContactsViewModel = hiltViewModel()) {
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        when (val picked = readContact(context, uri)) {
            is PickedContact.Found -> viewModel.add(picked.contact)
            PickedContact.Unreadable -> Unit
        }
    }
    RaabtaScaffold(title = "Chosen contacts", back = back) {
        Text("These people ring through even when the phone is silent, on WhatsApp and normal calls.")
        Button(onClick = { pick.launchOrExplain(null, context, "This phone has no contacts picker.") }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text("Add from contacts")
        }
        SectionCard("Chosen (${contacts.size})") {
            if (contacts.isEmpty()) Text("No one yet.")
            ContactList(contacts, viewModel::remove)
        }
    }
}

@Composable
private fun ContactList(contacts: List<ChosenContact>, remove: (ChosenContact) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        contacts.forEachIndexed { index, contact ->
            ContactRow(contact, groupPosition(index, contacts.size)) { remove(contact) }
        }
    }
}

@Composable
private fun ContactRow(contact: ChosenContact, position: GroupPosition, remove: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = position.shape(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(contact.displayName, style = MaterialTheme.typography.bodyLarge)
                Text(
                    contact.numbers.joinToString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = remove) {
                Icon(Icons.Filled.Close, contentDescription = "Remove ${contact.displayName}")
            }
        }
    }
}

private sealed interface PickedContact {
    data class Found(val contact: ChosenContact) : PickedContact
    /** The contact was deleted, or the provider returned nothing, between picking and reading. */
    data object Unreadable : PickedContact
}

/** Reads the picked contact's name and every phone number, so both WhatsApp and network calls match. */
private fun readContact(context: Context, contactUri: Uri): PickedContact {
    val resolver = context.contentResolver
    val projection = arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME)
    val (id, name) = resolver.query(contactUri, projection, null, null, null)?.use { row ->
        if (row.moveToFirst()) row.getString(0) to row.getString(1) else null
    } ?: return PickedContact.Unreadable
    return PickedContact.Found(ChosenContact(name, numbersOf(context, id)))
}

private fun numbersOf(context: Context, contactId: String): List<String> {
    val numbers = context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
        "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
        arrayOf(contactId),
        null,
    )?.use { rows -> generateSequence { if (rows.moveToNext()) rows.getString(0) else null }.toList() }.orEmpty()
    return numbers.distinct()
}
