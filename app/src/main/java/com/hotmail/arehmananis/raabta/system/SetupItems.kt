package com.hotmail.arehmananis.raabta.system

/** Everything Raabta needs from the system, in the order setup asks for it. */
enum class SetupItem {
    NOTIFICATION_ACCESS, DND_ACCESS, PHONE_AND_CALL_LOG, CONTACTS, NOTIFICATIONS, EXACT_ALARMS, BATTERY, LOCATION,
}

fun requiredItems(granted: Set<SetupItem>): List<SetupItem> = SetupItem.entries.filter { it !in granted }
