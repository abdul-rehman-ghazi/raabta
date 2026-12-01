# Permission declarations

For the developer and for Play reviewers. The text in quotes is ready to paste.

Raabta is offline: it has no INTERNET permission. It never blocks, silences or rejects a call.

## Contacts (READ_CONTACTS)

Play Console asks for a declaration for apps that request READ_CONTACTS. Compliance is mandatory from January 27, 2027. See the [console checklist](console-checklist.md) for the deadline and the 30-day self-extension. Source: [Play Contacts policy help](https://support.google.com/googleplay/android-developer/answer/16935362).

**Q1. Which user-facing features in your app require READ_CONTACTS permission?**

Select **Call Screening** (Play describes it as a "service designed to identify, block or filter incoming calls and SMS"). Raabta identifies incoming callers. It does not block or filter.

**Q2. Explain why Contacts Picker is not sufficient and you still need broad access via READ_CONTACTS.**

Paste:

> Raabta is a call-screening app that rings through for contacts the user chose while the phone is silent. Android's CallScreeningService documentation says: "only calls which are not in the user's contacts are passed for screening, unless the CallScreeningService has been granted READ_CONTACTS permission by the user." Raabta exists for calls from saved contacts, so without READ_CONTACTS its screener never sees them. Raabta already uses the system Contact Picker to choose contacts; the picker cannot give a screener access at call time. READ_CONTACTS is used only to match an incoming number to a name. Raabta has no internet permission, copies no address book, and never blocks calls.

The quoted sentence is verbatim from the `CallScreeningService.onScreenCall` documentation in the Android SDK.

## READ_PHONE_STATE

> Raabta reads only whether a call is ringing, answered or ended. It uses this to stop the ring-through the moment the call stops ringing. It reads no number, identity or other phone data through this permission. It is requested after an in-app disclosure. Without it, phone-call ring-through is off, because Raabta could not tell when to stop the ring; WhatsApp ring-through, namaz unmute, learning and sleep hours still work.

Check in Play Console: whether the form asks for a declaration for this permission. None was found in the policy pages reviewed.

## Notification listener (CallWatchService)

> Raabta uses notification access to notice incoming WhatsApp calls, because WhatsApp offers no call API. It inspects only WhatsApp notifications that are incoming-call notifications, and reads the caller's name and whether the call is still ringing. All other notifications are ignored and never stored. The caller's name is kept on the phone for 15 minutes to detect repeat callers, then deleted. Nothing leaves the phone. Setup shows a disclosure before sending the user to the system settings screen.

## SCHEDULE_EXACT_ALARM

> Raabta schedules the moment it returns the phone's sound after namaz. A late unmute can leave the user missing calls, so the time must be exact. The user grants this in Alarms & reminders; Raabta does not use USE_EXACT_ALARM.

Check in Play Console: whether any declaration form appears for SCHEDULE_EXACT_ALARM. None was found in the policy pages reviewed.

## Approximate location (ACCESS_COARSE_LOCATION)

> Raabta asks once, when the user taps the button, for approximate location while the app is open. It uses it only to compute prayer times. The approximate latitude and longitude are stored on the phone as the user's current location. There is no background location, and the user can pick a city from a built-in list instead. Nothing leaves the phone.

## No foreground service

Raabta declares no foreground service and needs no foreground service declaration. Call detection runs through the notification listener and the call-screening service, which Android starts when needed. The ring-through is capped at 60 seconds.

## Not requested

- READ_CALL_LOG. Raabta no longer requests it, so no Call Log declaration is needed. The screener reads only the number of the call it is screening and keeps no history beyond 15 minutes.
- USE_EXACT_ALARM. Play restricts it to alarm, timer and calendar apps.
- REQUEST_IGNORE_BATTERY_OPTIMIZATIONS. Play restricts it. Setup only opens the system battery-optimisation list.
- INTERNET.
