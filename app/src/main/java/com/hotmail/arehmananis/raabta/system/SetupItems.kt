package com.hotmail.arehmananis.raabta.system

import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.namaz.needsPrayerLocation

/** Everything Raabta needs from the system, in the order setup asks for it. */
enum class SetupItem {
    NOTIFICATION_ACCESS, DND_ACCESS, CALLER_ID, CONTACTS, NOTIFICATIONS, EXACT_ALARMS, BATTERY, LOCATION,
}

fun requiredItems(granted: Set<SetupItem>, profile: Profile): List<SetupItem> =
    SetupItem.entries.filter { it !in granted && !isOptionalFor(it, profile) }

fun optionalItems(granted: Set<SetupItem>, profile: Profile): List<SetupItem> =
    SetupItem.entries.filter { it !in granted && isOptionalFor(it, profile) }

/**
 * Phone-call ring-through needs all three: the role supplies the number, Android only passes saved contacts' calls
 * to it with contacts access, and the notification listener is what stops the ring when the call ends.
 */
fun phoneCallsRingThrough(granted: Set<SetupItem>): Boolean =
    SetupItem.CALLER_ID in granted && SetupItem.CONTACTS in granted && SetupItem.NOTIFICATION_ACCESS in granted

// Declining Caller ID or Contacts is a supported state, shown by the home status line instead of the attention count.
private fun isOptionalFor(item: SetupItem, profile: Profile): Boolean = when (item) {
    SetupItem.CALLER_ID, SetupItem.CONTACTS -> true
    SetupItem.LOCATION -> !profile.needsPrayerLocation()
    else -> false
}
