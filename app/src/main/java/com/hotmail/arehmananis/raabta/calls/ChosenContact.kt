package com.hotmail.arehmananis.raabta.calls

import kotlinx.serialization.Serializable

@Serializable
data class ChosenContact(val displayName: String, val numbers: List<String>) {

    fun identity(): CallerIdentity {
        val numberKeys = numbers.filter(CallerKeys::isPhoneNumber).map(CallerKeys::fromNumber)
        return CallerIdentity(setOf(CallerKeys.fromName(displayName)) + numberKeys)
    }
}
