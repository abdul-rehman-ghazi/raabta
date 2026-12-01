package com.hotmail.arehmananis.raabta.ui.setup

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import com.hotmail.arehmananis.raabta.system.Disclosure

/** Shows the gate's pending disclosure, if any. */
@Composable
fun DisclosureHost(gate: DisclosureGate) {
    val pending by gate.pending.collectAsState()
    pending?.let { DisclosureDialog(it, onAccept = gate::accept, onDecline = gate::decline) }
}

@Composable
private fun DisclosureDialog(disclosure: Disclosure, onAccept: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(disclosure.title) },
        text = { Text(disclosure.body, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onAccept) { Text("Continue") } },
        dismissButton = { TextButton(onClick = onDecline) { Text("Not now") } },
    )
}
