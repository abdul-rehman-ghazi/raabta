---
title: Raabta privacy policy
permalink: /privacy/
---

# Raabta privacy policy

Effective 1 December 2026.

Raabta is an Android app (Android 10 and newer) that brings your phone's sound back after namaz and lets chosen people ring through while it is silent. It is made by Abdul Rehman Ghazi (GitHub: abdul-rehman-ghazi).

## Summary

- Raabta has no internet permission. It cannot send anything off your phone.
- Everything Raabta uses stays on your phone, in the app's private storage.
- There are no ads, no analytics, no crash reporting and no accounts.
- Raabta contains no third-party code that collects data.
- Raabta shares nothing with anyone.

## What Raabta uses and why

### WhatsApp call notifications

Raabta asks for notification access so it can notice incoming WhatsApp calls. It looks only at notifications from WhatsApp that are incoming-call notifications. From them it reads the caller's name and whether the call is still ringing. Every other notification is ignored and never stored.

The caller's name is saved on your phone for 15 minutes, to spot repeat callers. Then it is deleted.

### Incoming phone calls

Raabta asks to be your Caller ID and spam app. Android then shows Raabta the number of each incoming call. Raabta uses it to check whether the caller is one of your chosen contacts or a repeat caller. Outgoing calls are ignored.

Raabta never blocks, silences or rejects a call.

Each number is saved on your phone, with the matching contact names, for 15 minutes. Then it is deleted.

### Phone state

Raabta reads the phone state to know whether a call is ringing, answered or ended. It uses this to stop the ring-through when the call stops ringing.

### Contacts

Raabta reads your contacts to look up the name for an incoming number. Android also requires this permission before it shows Raabta calls from your saved contacts.

Raabta does not copy or store your contacts. The only exception is the people you pick yourself as chosen contacts. For each of them Raabta stores the name and phone numbers in its settings, until you remove them or uninstall the app.

### Approximate location

When you tap the button, Raabta asks for your approximate location once, while the app is open. It uses it to work out prayer times. The approximate latitude and longitude are saved in the settings as your current location. Raabta never reads your location in the background.

You can pick a city from a built-in list instead.

### Ringer mode and Do Not Disturb access

Raabta needs this access to unmute your phone after namaz, and to notice when you silence it.

## What is stored and for how long

All of this is stored in the app's private storage on your phone.

- **Recent calls:** incoming call numbers, matching contact names and WhatsApp caller names. Kept for 15 minutes, then deleted.
- **Silence observations:** which prayer, the date, and how many minutes after the prayer time you silenced your phone. Raabta uses them to learn jamaat times. Raabta keeps the last 28 days; older ones are removed as new ones are recorded.
- **Settings:** your profile (male or female default unmute times), unmute minutes, sleep hours, ringtone choice, repeat-call window, reminder delay, prayer calculation method, chosen contacts and prayer location. Kept until you change or remove them, or uninstall the app.

## Backup

If Android backup is turned on for your phone, Google handles it. It is encrypted, and the developer never receives it. The backup includes your settings, chosen contacts and silence observations, so they move to a new phone.

The recent-calls database is left out of backups and phone-to-phone transfers.

## Deleting your data

- Remove a chosen contact inside the app.
- Reset a learned jamaat slot on the Namaz screen.
- To delete everything, open Android Settings, then Apps, then Raabta, then Storage, and tap Clear storage. Or uninstall Raabta.

Recent calls delete themselves 15 minutes after the call. Silence observations older than 28 days are removed as new ones are recorded.

## Children

Raabta is not directed at children.

## Changes

This page is kept in the public Raabta repository on GitHub, so every change is on record. If the policy changes, the effective date above changes too.

## Contact

Questions about privacy: Abdul Rehman Ghazi, [arehmananis@hotmail.com](mailto:arehmananis@hotmail.com).
