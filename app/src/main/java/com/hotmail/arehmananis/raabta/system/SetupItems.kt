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
 * Why phone calls won't ring through, or null when they will. Without notification access nothing stops the ring
 * (and WhatsApp calls are not noticed either); without the role Android hides every number, and without contacts access it hides saved contacts' numbers.
 */
fun ringThroughNotice(granted: Set<SetupItem>): String? = when {
    SetupItem.NOTIFICATION_ACCESS !in granted -> "Calls won't ring through · Notification access is off"
    SetupItem.CALLER_ID !in granted -> "Phone calls won't ring through · WhatsApp still does"
    SetupItem.CONTACTS !in granted -> "Saved contacts' phone calls won't ring through · WhatsApp still does"
    else -> null
}

// Declining Caller ID or Contacts is a supported state, shown by the home status line instead of the attention count.
private fun isOptionalFor(item: SetupItem, profile: Profile): Boolean = when (item) {
    SetupItem.CALLER_ID, SetupItem.CONTACTS -> true
    SetupItem.LOCATION -> !profile.needsPrayerLocation()
    else -> false
}
