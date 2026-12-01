package com.hotmail.arehmananis.raabta.system

/** What Raabta reads and why, shown before Android's own prompt as Google Play's User Data policy requires. */
data class Disclosure(val title: String, val body: String)

fun disclosureFor(item: SetupItem): Disclosure? = when (item) {
    SetupItem.NOTIFICATION_ACCESS -> Disclosure(
        "Notification access",
        "Raabta reads notifications only to notice incoming WhatsApp calls: the caller's name and whether the call is " +
            "still ringing. Every other notification is ignored. The caller's name is kept on this phone for 15 minutes " +
            "to spot repeat callers, then deleted. Raabta has no internet access.",
    )
    SetupItem.CALLER_ID -> Disclosure("Caller ID & spam app", CALLER_ID_DISCLOSURE)
    SetupItem.CONTACTS -> Disclosure(
        "Contacts",
        "Android only lets Raabta see calls from your saved contacts if it can read your contacts. Raabta uses names " +
            "and numbers to recognise a chosen contact calling, and to match their phone and WhatsApp calls. " +
            "Only the people you choose are saved in Raabta's settings; your contacts stay on this phone.",
    )
    SetupItem.LOCATION -> locationDisclosure()
    SetupItem.DND_ACCESS, SetupItem.NOTIFICATIONS, SetupItem.EXACT_ALARMS, SetupItem.BATTERY -> null
}

fun locationDisclosure(): Disclosure = Disclosure(
    "Location",
    "Raabta uses your approximate location once, to work out your prayer times. That approximate position is " +
        "saved on this phone. You can pick your city from the list instead.",
)

private const val CALLER_ID_DISCLOSURE =
    "To ring through for phone calls, Raabta needs to be your Caller ID & spam app. Android then shows Raabta each " +
        "incoming number so it can check for a chosen contact or a repeat caller. Raabta also reads the phone state " +
        "to know when a call stops ringing. It never blocks, silences or rejects a call. Numbers are kept on this " +
        "phone for 15 minutes to spot repeat callers, then deleted.\n\n" +
        "Only one app can hold this role. If you use Truecaller or another caller ID app, choosing Raabta replaces it.\n\n" +
        "You can say no. WhatsApp ring-through, namaz unmute, learning and sleep hours all still work; " +
        "only phone calls won't ring through."
