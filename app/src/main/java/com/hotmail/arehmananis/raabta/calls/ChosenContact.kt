package com.hotmail.arehmananis.raabta.calls

import kotlinx.serialization.Serializable

@Serializable
data class ChosenContact(val displayName: String, val numbers: List<String>) {

    fun identity(): CallerIdentity {
        return CallerIdentity(setOf(CallerKeys.fromName(displayName)) + numberKeys())
    }
}

/**
 * Two people can share a display name, so a picked contact only replaces one that shares a phone number
 * (picking the same person again, or after a rename).
 */
fun List<ChosenContact>.withAdded(contact: ChosenContact): List<ChosenContact> =
    filterNot { it == contact || it.sharesNumberWith(contact) } + contact

private fun ChosenContact.sharesNumberWith(other: ChosenContact): Boolean = numberKeys().any { it in other.numberKeys() }

private fun ChosenContact.numberKeys(): Set<CallerKey> =
    numbers.filter(CallerKeys::isPhoneNumber).map(CallerKeys::fromNumber).toSet()
