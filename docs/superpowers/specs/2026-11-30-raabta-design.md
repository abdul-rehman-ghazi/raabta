# Raabta — Design

Date: 2026-11-30
Status: Revision 2, awaiting approval. Revision 1 was approved; this revision replaces automatic silencing with auto-unmute, adds pattern learning, Male/Female profiles, branding and the tech baseline.

## 1. Intent

A native Android app, installed on the phone that is often kept silent, that fixes two problems:

1. **Unreachable on silent.** The owner keeps the phone on silent, so people who need them (family, boss, emergencies) can't get through on WhatsApp or regular network calls.
2. **Forgotten after namaz.** The owner silences the phone for namaz and forgets to turn the sound back on, leaving it silent for hours.

Silence during **sleep hours is acceptable** and is not something the app fights. The app **never silences the phone by itself**. The owner silences it; the app makes sure important calls still get through and that a namaz silence ends on time.

Success: important and urgent calls are heard even on silent, and a namaz silence never lasts longer than that prayer's set time.

## 2. Goals

- Ring through silent mode for **chosen contacts**, on both WhatsApp and network calls.
- Ring through for **repeat callers**: anyone who calls again within a short window (default 5 min).
- **Namaz auto-unmute:** when the owner silences the phone around a prayer, recognise which prayer it is and turn the sound back on after **that prayer's own X minutes**.
- **Learn the owner's namaz pattern** (per prayer, **weekdays and weekends separately**) so recognition becomes accurate over time.
- **Male and Female profiles:** men's jamaat and Jumu'ah, and women's prayer at home with no jamaat timing.
- A **sleep schedule** during which silence is normal.
- A reminder when the phone has been silent too long for reasons other than namaz.

## 3. Non-goals

- **No automatic silencing**, ever (owner's decision). This replaces the revision 1 automatic namaz schedule.
- No server, accounts, or second "caller" app. Everything runs on the silent phone.
- No ring-through for messages or other notifications. Calls only.
- Not a dialer, call blocker or call-log viewer.
- No VoIP apps other than WhatsApp and WhatsApp Business in v1.
- No iOS version. No Play Store release.

## 4. Anti-goals (a failure even if it technically works)

- **The phone rings during namaz.** Ring-through never fires while a namaz silence is running.
- **The phone is left silent after namaz** because the unmute was missed (reboot, battery saver, app killed).
- **The app fights a deliberate silence.** A silence that isn't namaz is never unmuted automatically; it only gets a reminder.
- **The phone rings in the night** because a bedtime silence was mistaken for namaz.
- **A ring that never stops** (for example, if the end of a call is missed).

## 5. Constraints

- **Personal use, sideloaded** (owner's decision). No Play Store, so Play permission policies don't apply.
- The owner silences the phone with the **ringer's Silent/Vibrate mode**, not system Do Not Disturb (owner's decision). DND handling is out of scope.
- Android gives no API for WhatsApp calls. Incoming WhatsApp calls are detected from **WhatsApp's own call notification** through a `NotificationListenerService` (the user grants Notification access).
- Changing the ringer mode needs **Do Not Disturb access** (`ACCESS_NOTIFICATION_POLICY`).
- Unmuting at an exact time needs **exact alarms** (`SCHEDULE_EXACT_ALARM`).
- **Android 17 background audio hardening:** Android 17 blocks background audio playback and volume changes unless the app has a visible activity or a while-in-use foreground service. Apps that hold the exact-alarm permission and play `USAGE_ALARM` audio are exempt. Ring-through relies on that exemption. Audio and volume changes started from `BOOT_COMPLETED` are blocked, so the post-boot unmute runs from an exact alarm a few seconds after boot, not inside the boot receiver.
- **Android 13+ restricted settings:** on sideloaded apps, Notification access can't be granted until the user allows "restricted settings" from App info.
- Some phone makers (Xiaomi, Oppo, Vivo, Samsung) kill background components. Setup walks the user through battery optimisation and auto-start.
- Works fully offline. Prayer times are calculated on the device.

## 6. Tech baseline (owner asked for latest versions and best practice)

- Kotlin 2.4.x, AGP 9.x with built-in Kotlin support, Gradle 9.x, a version catalog, and KSP. At setup the builder confirms and pins the **newest stable** version of each (the AGP 9.4/9.5 pages seen on 2026-11-30 still listed previews).
- compileSdk and targetSdk **37** (Android 17); minSdk **26**.
- Jetpack Compose (BOM 2026.11.01), Material 3 with dynamic colour and brand fallback colours, edge-to-edge, predictive back, **Navigation 3**.
- **Hilt** for dependency injection. **Room 2.8.x** for history (calls and silence observations); Room 3 is still alpha. **DataStore** for settings.
- MVVM with unidirectional data flow: ViewModels expose `StateFlow<UiState>`. Decision logic lives in pure Kotlin classes with no Android imports, unit-tested on the JVM.
- **androidx SplashScreen API** with an animated vector icon.
- Prayer times: **Adhan** (batoulapps), newest stable.
- Owner's code style rules (`~/.claude/CLAUDE.md`) apply throughout.

## 7. Approaches considered

### Who rings through (owner: **A + B**)

| Option | Trade-off |
|---|---|
| A. Chosen contacts only | Predictable, but misses emergencies from anyone else |
| B. Repeat callers only | Catches urgency, but family must always call twice |
| C. Everyone | Silent becomes meaningless |
| **A + B** ✅ | Chosen contacts ring straight away; anyone else rings on a second call within the window |

### How the ring is produced (my call)

| Option | Trade-off |
|---|---|
| Switch the ringer to Normal when a call arrives | WhatsApp picks its ringtone at call start, so switching mid-call is unreliable |
| **Own ringtone on the alarm stream** ✅ | Plays even on silent; also the Android 17 audio exemption |

### Namaz handling (owner: **auto-unmute only, no auto-silence**)

| Option | Trade-off |
|---|---|
| Revision 1: button plus automatic silence schedule | Silences on its own; the owner doesn't want that |
| **Owner silences; app detects the prayer and unmutes after X min** ✅ | No surprise silences; needs a way to tell a namaz silence from another silence |

### Telling a namaz silence from other silences (owner: **both**)

| Option | Trade-off |
|---|---|
| Wide window around prayer times only | Works from day one, but meetings near prayer time get unmuted |
| Learned times only | Accurate, but nothing works for the first week or two |
| **Wide window from day one, narrowing as it learns** ✅ | Works immediately and gets more accurate |

### What is learned (my call)

| Option | Trade-off |
|---|---|
| Clock times ("Asr at 16:05") | Simple, but goes stale as prayer times shift through the year (Maghrib moves about 1.5 h) |
| **Offset from the calculated prayer start ("Asr + 12 min")** ✅ | Follows the season; needs the location once |

### Network-call caller ID (follows from "personal use")

| Option | Trade-off |
|---|---|
| **`READ_PHONE_STATE` + `READ_CALL_LOG` with the phone-state broadcast** ✅ | Simple and reliable for a sideloaded app |
| `CallScreeningService` role | Play-safe, but conflicts with Truecaller-type apps and adds setup |

## 8. Behaviour

### 8.1 Sound states

One **effective state**, in this precedence:

1. **Namaz**: a namaz silence is running (auto-unmute pending), **or** the phone was already silent and the time falls inside a learned namaz slot's hold period (8.5a). **Nothing rings through.**
2. **Normal**: the ringer is on. The app does nothing; the phone rings as usual.
3. **Sleep**: the ringer is silent inside the sleep schedule. Ring-through follows the sleep switches (8.3).
4. **User silent**: the ringer is Silent or Vibrate outside namaz and sleep. Full ring-through applies.

### 8.2 Ring-through decision

When an incoming call is detected and the ringer is Silent or Vibrate:

```
if state == Namaz                       -> stay silent
if caller in ChosenContacts             -> ring (unless the Sleep switch says no)
if caller called within RepeatWindow    -> ring (unless the Sleep switch says no)
else                                    -> stay silent
```

- **Every incoming call is recorded** for the repeat check, whatever the state. Someone who calls during namaz and again just after it ends will ring the second time.
- **One call is one call.** WhatsApp re-posts its call notification, and Android reports a ringing network call twice. These must count once, never as a repeat. This is enforced per call: a call is recorded once while it rings, and its re-posts and duplicate RINGING reports are ignored until it stops, so they never reach the repeat check. A caller who hangs up and redials at once is a new call and counts as a repeat.
- **Caller key:** the normalised number (last 10 digits) and/or the display name. A network number is also looked up in contacts to get the name, so a WhatsApp call and a network call from the same person match. A hidden number never matches anything.
- **Repeat window:** 1–15 minutes, default 5, across both channels.
- **Ringing:** the default ringtone (or a picked one) on `USAGE_ALARM`, plus vibration. If the alarm volume is 0, it is raised for the ring and then restored.
- **Stop ringing** on whichever comes first: answered or declined, the WhatsApp call notification removed, the phone state back to idle, or **60 seconds**.
- If system DND is set to block alarms, the home screen warns that ring-through may be blocked.

### 8.3 Sleep schedule

- Start time, end time and days (default 23:00–07:00, every day). `days` names the evening the window starts on.
- The app never changes the ringer for sleep. During sleep:
  - "Chosen contacts ring during sleep": on by default.
  - "Repeat callers ring during sleep": on by default.

### 8.4 Profile (Male / Female)

Chosen during setup and changeable in settings. My reading of the owner's "for female, no jamaat time silence":

| | Male | Female |
|---|---|---|
| Where | Mosque, in jamaat | Home, no jamaat |
| Wide detection window for each prayer | 15 min before to 90 min after the calculated start (capped at the next prayer's start) | None: a manual silence is never namaz (owner, 2026-11-30). The Namaz button and tile still work. The wide window is still the first match for the Namaz button's prayer (its unmute minutes); after it, the button takes the prayer whose time it is (see section 8.5). |
| Friday Dhuhr | Jumu'ah, with its own X | Normal Dhuhr |
| Location | Required (without it only the Namaz button works, for 20 min) | Optional (it only names the prayer for the Namaz button; without it the button silences for 15 min) |
| Default X (minutes) | Fajr 20, Dhuhr 25, Asr 20, Maghrib 15, Isha 25, Jumu'ah 50 | 15 for every prayer |

Every X can be changed per prayer, with separate weekday and weekend values (both start at the defaults above).

### 8.5 Namaz auto-unmute

**Trigger:** the ringer becomes quieter **by the user's hand**: Normal to Vibrate or Silent, or Vibrate to Silent. The Namaz button and Quick Settings tile are a shortcut that sets Silent and triggers the same flow.

With the Female profile, a manual silence is always ordinary (8.7).

**Classify** the silence at time *t* on day type *D* (weekday or weekend; weekend days are a setting, default Saturday and Sunday):

1. Find candidate prayers whose detection window contains *t*:
   - With a **learned slot** for (prayer, *D*), the window is the learned typical offset ±15 min.
   - Otherwise, the profile's **wide window** (8.4).
2. **Inside the sleep window, only Fajr can match.** A bedtime silence is never mistaken for Isha.
3. If several prayers match, take the one whose window centre is nearest *t*.
4. If one matches, this is a **namaz silence** for that prayer. Otherwise it's an ordinary silence (8.7).

The Namaz button always counts as namaz. It picks its prayer in this order, and uses that prayer's X:

1. The matching above (wide window, learned slot, sleep-window rule).
2. Otherwise, **the prayer whose time it is**: the one with start <= *t* < its cap (the next prayer's start, sunrise for Fajr, Isha + 6 h for Isha; the latest start wins if two overlap). The sleep-window rule does not apply, because the button is the owner's explicit intent. So a button press at 22:25 is Isha even though the Isha window ended long before. Observations still use the wide window only.
3. Otherwise a fallback, only when no prayer time applies (no location is set, or it is between sunrise and Dhuhr): 20 min for Male, 15 min for Female.

**During a namaz silence:**
- The state is Namaz, so nothing rings through.
- An ongoing notification reads "Asr · sound back at 16:25", with "+10 min" and "Keep silent" buttons.
- At the end time the app sets the ringer back to **the mode before the silence** and ends namaz.
- If the user turns the sound on earlier, namaz ends and the unmute is cancelled.
- "Keep silent" cancels the unmute and turns the silence into an ordinary one: ring-through applies and the reminder clock starts then.

**Reliability:** the unmute is an exact alarm. After a reboot or app update, an overdue unmute runs from an alarm a few seconds after boot (the Android 17 rule), and a future one is re-armed.

### 8.5a Already silent at prayer time (owner: **hold calls during learned slots**)

If the ringer is **already** Silent or Vibrate (no fresh silence to trigger 8.5), ring-through is **held** during each learned slot:

- The hold runs from the slot's typical time (calculated prayer start plus the learned offset) for that prayer's X on that day type (Ramadan Isha uses its Ramadan X).
- Only **learned** slots hold calls. Wide windows never do, which keeps the hold to about 2 hours a day at most.
- It is worked out when a call arrives. No ringer change and no alarm are involved. The home screen shows "Calls held for Asr until 16:25" while a hold is running.
- A namaz silence that is already running (8.5) takes precedence, and a hold never changes the ringer.

### 8.5b Ramadan (owner: **in scope**)

- **Ramadan detection:** `android.icu.util.IslamicCalendar` (Umm al-Qura), month 9. Local moon sighting can differ by a day, so the setting is **Auto / On / Off** (my call).
- **During Ramadan, Isha uses its own X:** default **90 min** for Male and **60 min** for Female (my values), changeable. This covers Taraweeh.
- **Learning:** Ramadan Isha observations go to their own slot, so they don't distort the normal Isha slot (my call). Other prayers are unchanged.
- **Eid prayers are out of scope.** Use the Namaz button, "+10 min" or "Keep silent".

### 8.6 Learning the pattern

- **Observation:** every silence the user starts (or Namaz button press) inside **any prayer's wide window** is stored as (prayer, day type, date, offset of the silence start from the calculated prayer start). This includes silences outside a learned slot, so the slot can follow a change in jamaat time.
- **Negative signal:** if the user taps "Keep silent", that observation is marked *not namaz* and excluded.
- **Learned slot** for (prayer, day type): it needs at least **3** valid observations in the last **28 days** whose offsets lie within a **15-minute** spread of their median. The slot's typical offset is that median. Any outliers (meetings) are ignored.
- **When a slot is first learned**, a one-time notification says "Learned: Asr on weekdays, about 16:05". From then on the slot narrows detection. The namaz screen lists learned slots, and each can be reset.
- Observations older than 28 days are deleted.
- **Prayer times:** Adhan, with Karachi method and Hanafi Asr by default (both changeable). Location comes from a one-time coarse fix or a city picked from a bundled list, and is cached. **No background location.** When the timezone changes, the app asks "Looks like you've travelled. Update prayer location?". Male: until a location is set, only the Namaz button works (with the 20-minute fallback), and the home screen says so. Female: the location is optional, because a manual silence is never namaz for her. It only lets the Namaz button, tile and widget name the prayer. Without it the button silences for 15 minutes, setup lists it as optional after the required items, and the home screen doesn't warn.

### 8.7 Ordinary silence reminder

For a silence that isn't namaz (including after "Keep silent"):
- ring-through applies, and
- after **60 minutes** (adjustable, or off) a notification appears: "Phone has been silent for 1 hour. [Turn sound on] [Keep silent]". It shows at most once per silent period.
- A silence carried over from the night counts from the sleep end time.
- The app **never** turns the sound on by itself for an ordinary silence.

## 9. Branding

- **Name:** Raabta (رابطہ, "connection"). **Application ID:** `com.hotmail.arehmananis.raabta` (owner's choice).
- **Logo:** a crescent moon curving around a small bell, with two sound arcs. Gold (around `#D4A73A`) on deep green (around `#0E4D3C`). It ships as an adaptive icon (vector foreground plus solid background) with a **monochrome layer** for themed icons.
- **Splash:** the SplashScreen API on a deep-green background, with an animated vector icon of **about 800 ms**. The bell appears with a mute slash, the crescent sweeps around it, the slash fades, and the two sound arcs pulse out once. Plain icon on older versions. There is a dark-theme variant.
- **App theme:** Material 3. Dynamic colour where available, otherwise a palette built from the brand green and gold.

## 10. Screens

```
┌ Raabta ───────────────────────────┐
│ Now: Silent · ring-through ON     │
│ [ 🕌  Namaz now ]                 │
│ Asr silence · sound back 16:25    │
│ ⚠ Notification access missing     │
│ Chosen contacts (4)            >  │
│ Namaz & unmute times           >  │
│ Sleep schedule                 >  │
│ Settings                       >  │
└───────────────────────────────────┘
```

- **Setup:** profile (Male or Female), then a permissions checklist: Notification access with the restricted-settings note, DND access, phone and call log, contacts, notifications, exact alarms, battery optimisation, maker-specific auto-start, and location (one time; required for Male, optional for Female). Home keeps showing anything that's missing, plus "call watching not connected" if the listener is down.
- **Chosen contacts:** add from the system contact picker; swipe to remove.
- **Namaz & unmute times:** location, calculation method, Asr method, weekend days, Ramadan (Auto/On/Off), today's prayer times. For each prayer, X minutes for weekdays and for weekends, plus the Ramadan Isha X. Learned slots, each with a reset.
- **Sleep schedule:** start, end, days, and the two switches.
- **Settings:** profile, repeat window, reminder delay, ringtone, a test-ring button.

## 11. Testing

- **Unit tests (JVM):**
  - the ring decision for every state and caller;
  - repeat-window edges and call dedupe;
  - caller-key normalisation;
  - namaz classification: wide windows per profile, learned slots, the sleep-window rule, nearest-centre tie-break, weekday/weekend, Jumu'ah, and the Namaz button's current-prayer fallback;
  - the already-silent hold (learned slots only), and Ramadan detection with the Ramadan Isha X;
  - learning: the 3-in-28-days rule, the 15-min spread, outliers, the negative signal;
  - unmute timing and the restore target;
  - reminder timing across sleep.
- **On the owner's device:** all of the above end to end, plus reboot during namaz, battery saver, WhatsApp detection on the installed version, and `adb shell cmd audio set-enable-hardening throw` to prove ring-through survives Android 17's audio hardening.

## 12. Risks

- **WhatsApp notification format** can change. The detection rules live in one file and are checked on the device.
- **OEM background killing**: covered by the home-screen health check and setup guidance.
- **Wrong namaz guesses in the first weeks:** "Keep silent" undoes one in a tap, and learning narrows the windows.
- **Android 17 audio exemption** depends on the exact-alarm permission being granted. Setup treats it as required.

## 13. Left to the builder

- Exact WhatsApp notification heuristics (verified on the device).
- Phone-number normalisation details.
- Wording of notifications and setup, within the meanings given above.
- The cities in the bundled list (at least Pakistan's major cities and the main Gulf, UK and North American cities).
- Final pinned versions (newest stable at setup).
