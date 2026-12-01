package com.hotmail.arehmananis.raabta.ui.setup

import com.hotmail.arehmananis.raabta.system.Disclosure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Holds a grant back until the user explicitly accepts its disclosure; back, tapping outside or leaving never counts as consent. */
class DisclosureGate {
    private val pendingDisclosure = MutableStateFlow<Disclosure?>(null)
    private var pendingGrant: (() -> Unit)? = null

    val pending: StateFlow<Disclosure?> = pendingDisclosure

    fun request(disclosure: Disclosure, grant: () -> Unit) {
        pendingGrant = grant
        pendingDisclosure.value = disclosure
    }

    fun requestOrRun(disclosure: Disclosure?, grant: () -> Unit) {
        if (disclosure == null) return grant()
        request(disclosure, grant)
    }

    fun accept() {
        val grant = pendingGrant
        clear()
        grant?.invoke()
    }

    fun decline() = clear()

    private fun clear() {
        pendingGrant = null
        pendingDisclosure.value = null
    }
}
