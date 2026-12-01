# Reviewer notes

For Play reviewers. Paste into Play Console → App content → App access, and into the review notes.

## Paste this

> **What Raabta does.** Raabta brings the phone's sound back after namaz (Islamic prayer) and lets chosen contacts and repeat callers ring through while the phone is silent. It works for phone calls and WhatsApp calls. It is offline: there is no INTERNET permission, no ads and no analytics.
>
> **App access.** No login, account or special access is needed. All features are available after setup.
>
> **Call screening.** Raabta uses Android's CallScreeningService, through the Caller ID & spam app role, which is the platform's caller-ID mechanism. It does not use READ_CALL_LOG. The screener reads only the incoming number of the call being screened. It never blocks, silences or rejects a call. It keeps no call history beyond a 15-minute window used to spot a repeat caller, then deletes it.

## Demo steps

Use a phone or emulator running Android 10 or newer.

1. Open Raabta and go through setup. Each permission shows an explanation first. Allow Notification access, Do Not Disturb access, the Caller ID & spam app role, Contacts, Notifications, Alarms & reminders and Battery. Prayer location is optional only for the Female profile.
2. Phone calls, chosen contact: open Contacts in Raabta, tap Add from contacts, pick a contact. Put the phone on silent. Call the phone from that contact's number. Raabta rings on the alarm stream.
3. Phone calls, repeat caller: with the phone on silent, call from any other number twice within 5 minutes. The second call rings through.
4. WhatsApp: with Notification access on and the phone on silent, make a WhatsApp call to the phone from a chosen contact. Raabta rings through. A second WhatsApp call from any contact within 5 minutes also rings through.
5. Namaz: put the phone on silent near a prayer time, or tap Namaz now on the home screen. The sound returns after that prayer's minutes.

Declining the Caller ID role or Contacts leaves the app working. The home screen then shows "Phone calls won't ring through · WhatsApp still does" when the Caller ID role (or its Phone permission) is missing, or "Saved contacts' phone calls won't ring through · WhatsApp still does" when only Contacts is missing, with a Set up button. With Notification access off it shows "Calls won't ring through · Notification access is off" instead.

## Testing call screening on an emulator without a SIM

1. Start an Android 10 or newer emulator and install Raabta.
2. In setup, grant the Caller ID & spam app role. Or open Settings → Apps → Default apps → Caller ID & spam app and choose Raabta.
3. Turn on Notification access for Raabta, which call screening needs. Add a contact to the emulator's Contacts, then add it as a chosen contact in Raabta. Put the emulator on silent.
4. Place an incoming call from the host:

```
adb emu gsm call 5551234
adb emu gsm cancel 5551234
```

The number must be the chosen contact's number, so use that contact's number in place of 5551234. The first command rings the emulator. The second ends the call. To see the repeat-caller rule instead, call twice within 5 minutes from any number.

## What the screener does not do

- It never blocks, silences or rejects a call.
- It ignores outgoing calls.
- It stores the number and matching contact names for 15 minutes, then deletes them.
- Contacts are not copied. Only the people the user picks are stored, with their name and numbers.

The full policy is [docs/privacy/index.md](../privacy/index.md), published at https://abdul-rehman-ghazi.github.io/raabta/privacy/. The justification for READ_CONTACTS is in [permission-declarations.md](permission-declarations.md).
