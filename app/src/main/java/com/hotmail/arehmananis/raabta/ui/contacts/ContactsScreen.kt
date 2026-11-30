package com.hotmail.arehmananis.raabta.ui.contacts

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.hotmail.arehmananis.raabta.calls.ChosenContact
import com.hotmail.arehmananis.raabta.storage.SettingsRepository
import com.hotmail.arehmananis.raabta.ui.RaabtaScaffold
import com.hotmail.arehmananis.raabta.ui.SectionCard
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
        settings.update { current ->
            val others = current.chosenContacts.filterNot { it.displayName == contact.displayName }
            current.copy(chosenContacts = others + contact)
        }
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
        uri?.let { readContact(context, it) }?.let(viewModel::add)
    }
    RaabtaScaffold(title = "Chosen contacts", back = back) {
        Text("These people ring through even when the phone is silent, on WhatsApp and normal calls.")
        Button(onClick = { pick.launch(null) }, modifier = Modifier.fillMaxWidth()) { Text("Add from contacts") }
        SectionCard("Chosen (${contacts.size})") {
            if (contacts.isEmpty()) Text("No one yet.")
            contacts.forEach { contact -> ContactRow(contact) { viewModel.remove(contact) } }
        }
    }
}

@Composable
private fun ContactRow(contact: ChosenContact, remove: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(contact.displayName)
            Text(contact.numbers.joinToString(), style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = remove) { Text("Remove") }
    }
}

/** Reads the picked contact's name and every phone number, so both WhatsApp and network calls match. */
private fun readContact(context: Context, contactUri: Uri): ChosenContact? {
    val resolver = context.contentResolver
    val projection = arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME)
    val (id, name) = resolver.query(contactUri, projection, null, null, null)?.use { row ->
        if (!row.moveToFirst()) return null
        row.getString(0) to row.getString(1)
    } ?: return null
    val numbers = resolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
        "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
        arrayOf(id),
        null,
    )?.use { rows -> generateSequence { if (rows.moveToNext()) rows.getString(0) else null }.toList() }.orEmpty()
    return ChosenContact(name, numbers.distinct())
}
