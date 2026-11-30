package com.hotmail.arehmananis.raabta.system

import com.hotmail.arehmananis.raabta.namaz.Profile
import com.hotmail.arehmananis.raabta.namaz.needsPrayerLocation

/** Everything Raabta needs from the system, in the order setup asks for it. */
enum class SetupItem {
    NOTIFICATION_ACCESS, DND_ACCESS, PHONE_AND_CALL_LOG, CONTACTS, NOTIFICATIONS, EXACT_ALARMS, BATTERY, LOCATION,
}

fun requiredItems(granted: Set<SetupItem>, profile: Profile): List<SetupItem> =
    SetupItem.entries.filter { it !in granted && !isOptionalFor(it, profile) }

fun optionalItems(granted: Set<SetupItem>, profile: Profile): List<SetupItem> =
    SetupItem.entries.filter { it !in granted && isOptionalFor(it, profile) }

private fun isOptionalFor(item: SetupItem, profile: Profile): Boolean =
    item == SetupItem.LOCATION && !profile.needsPrayerLocation()
