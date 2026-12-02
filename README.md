<p align="center">
  <img src="docs/branding/raabta-logo.svg" width="112" alt="Raabta logo: a crescent around a bell">
</p>

<h1 align="center">Raabta · رابطہ</h1>

<p align="center">
  <b>Silence your phone for namaz. Never miss the call that matters.</b><br>
  An Android app that rings through for the right people, and always brings the sound back.
</p>

<p align="center">
  <a href="https://github.com/abdul-rehman-ghazi/raabta/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/abdul-rehman-ghazi/raabta?label=download&color=0E4D3C"></a>
  <img alt="Android 10+ · built for Android 17" src="https://img.shields.io/badge/Android-10%2B%20·%20built%20for%2017-D4A73A">
  <img alt="Kotlin 2.4" src="https://img.shields.io/badge/Kotlin-2.4-0E4D3C">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-0E4D3C">
  <img alt="346 JVM tests" src="https://img.shields.io/badge/tests-346%20JVM-D4A73A">
</p>

---

## The problem

You put the phone on silent for Asr. Forty minutes later you're in a meeting, still on silent, and your mother has called twice. Or worse: you leave it on vibrate, and it buzzes through the whole jamaat.

**Raabta** (Urdu for *connection*) handles both:

| | |
|---|---|
| 🕌 **Namaz auto-unmute** | Silence the phone near a prayer time (or tap **Namaz now**) and the sound comes back after that prayer's minutes. It never silences anything on its own. |
| 📞 **Ring-through** | Chosen contacts and repeat callers ring on the alarm stream, even on silent. Works for phone calls **and WhatsApp calls**. |
| 🧠 **Learns your jamaat (Male profile)** | Just silence the phone the way you already do. After 3 consistent days it knows your usual Asr and holds calls in that slot automatically. No button needed ([how](#how-raabta-learns-your-jamaat)). |
| 🌙 **Sleep-aware** | A night schedule decides who may wake you, and bedtime silences are never mistaken for Isha. |
| ⏰ **Nudges, never fights** | A long ordinary silence gets one reminder. Raabta won't unmute a silence you chose. |

### How Raabta learns your jamaat

You don't need the **Namaz now** button. Silencing the phone by hand during jamaat is enough.

1. **Each silence is an observation.** When you lower the ringer yourself (Normal → Vibrate/Silent, or Vibrate → Silent) inside a prayer's detection window, Raabta records which prayer and how long after the calculated prayer time you silenced. With the Female profile, a manual silence is never treated as namaz; use **Namaz now** or the tile instead. For the Male profile the window runs from 15 min before the calculated prayer time to 90 min after, and it stops at the next prayer. The button and the Quick Settings tile record exactly the same thing; they're shortcuts. The button also works outside that window: it takes the prayer whose time it is (Isha counts until Fajr), so a late **Namaz now** for Isha still uses your Isha minutes. It falls back to 20 min (Male) or 15 min (Female) only when no prayer time applies, such as between sunrise and Dhuhr.
2. **Three similar silences make a slot.** At least 3 observations in the last 28 days for the same prayer, all starting within 15 min of each other, become a *learned slot*. You get a one-time notification, "Learned: Asr, about 16:05", and the Namaz screen lists the slot with a reset button.
3. **The slot sharpens detection.** From then on that prayer only matches within ±15 min of your usual time, so a 15:00 meeting no longer looks like Asr. With the Male profile, if you're already silent when the slot comes round, calls are held for it anyway.

**What doesn't count:**
- **The phone was already silent.** Nothing changed, so there's nothing to record.
- **No prayer location is set (Male).** There are no prayer times to match against, so only the button works, for 20 minutes. The Female profile doesn't need a location: the button works without one and silences for 15 minutes.
- **A silence inside your sleep hours.** It can only match Fajr, so going to bed never teaches Raabta a fake Isha.
- **You tapped "Keep silent"** on the namaz notification. That silence is marked *not namaz* and left out.
- **Odd ones out.** An outlier, like the day you prayed late, is ignored as long as most of your silences cluster together. Observations older than 28 days are deleted, so the slot follows your mosque when its jamaat time changes.

## The fun engineering bits

Android has no API for most of this, so Raabta gets there indirectly:

- **WhatsApp call detection without an API.** A `NotificationListenerService` reads WhatsApp's own full-screen `CATEGORY_CALL` notification. Every format assumption lives in one file ([`WhatsAppCallDetector.kt`](app/src/main/java/com/hotmail/arehmananis/raabta/calls/WhatsAppCallDetector.kt)), so a WhatsApp update means one file changes.
- **Ringing through silent mode.** The ring plays on `USAGE_ALARM`, so it sounds on silent. It can start from the background because Android keeps Raabta's notification listener bound, and Android 17 also exempts alarm-usage audio for apps holding the exact-alarm permission. It's capped at 60 s, because a ring that never stops is a listed failure.
- **Telling namaz from "I just want quiet".** A classifier matches the moment you silenced the phone against Adhan-computed prayer windows and the slots it has learned, and sleep hours veto it.
- **Surviving reboots.** Runtime state lives in **device-protected storage**, and the boot receivers are `directBootAware`, so an overdue unmute is re-armed before the first unlock. The app also reads the ringer back after each change, because Android 17 quietly drops ringer changes from background processes, and a dropped unmute must be retried rather than counted as done.
- **Failure modes are written down first.** The [design spec](docs/superpowers/specs/2026-11-30-raabta-design.md) opens with anti-goals: *rings during namaz, left silent after namaz, fights a deliberate silence, rings at night, a ring that never stops.* The code is checked against those five.

## Architecture

```
calls/     WhatsApp watching + call screening (CallScreeningService) → RingDecider → Ringer
namaz/     classifier · controller · learned slots · holds · unmute alarm
reminder/  ordinary-silence reminder policy
prayer/    Adhan prayer times, Hijri calendar, Ramadan
sound/     ringer modes, sleep schedule
storage/   kotlinx.serialization DataStore (settings) + Room (history)
ui/        Compose + Navigation 3, MVVM with StateFlow
```

- **Decisions are pure Kotlin.** `RingDecider`, `NamazClassifier`, `PatternLearner`, `SilentReminderPolicy` and the others have no Android imports and are tested on the JVM in milliseconds.
- **Android sits behind small ports** (`RingerControl`, `UnmuteAlarm`, `NamazStore`…), so the controller is tested against fakes, including one that simulates the system ignoring a ringer change.
- **One mutex per controller.** Ringer broadcasts, alarms, the Quick Settings tile and notification actions all arrive at once, and an unserialised read-then-save could restore the wrong mode.

**Stack:** Kotlin 2.4 · AGP 9.5 · Gradle 9.9 · Jetpack Compose (BOM 2026.11) with Material 3 · Navigation 3 · Hilt · KSP · Room · DataStore · kotlinx.serialization · [Adhan](https://github.com/batoulapps/adhan-java) · compileSdk/targetSdk 37, minSdk 29.

## Build it

You need JDK 17+ and the Android SDK with API 37.

```bash
git clone https://github.com/abdul-rehman-ghazi/raabta.git
cd raabta
./gradlew :app:testDebugUnitTest   # 346 JVM tests
./gradlew :app:installDebug        # onto a device or emulator
```

**Release builds** are signed from a `keystore.properties` file that is gitignored and stays out of the repo. Copy [`keystore.properties.example`](keystore.properties.example), point it at your keystore, and run `./gradlew :app:assembleRelease`. Without that file the release APK still builds, just unsigned.

### Poking at it on an emulator

```bash
adb emu gsm call 5551234          # a network call (call twice for a repeat caller)
adb shell cmd audio set-ringer-mode VIBRATE
adb shell cmd alarm set-timezone Asia/Dubai
adb shell dumpsys vibrator_manager | grep -A3 CurrentVibration
```

## Install

**Android 10 or newer.** Setup walks through each permission.

- **Google Play:** coming soon. Raabta is not on Google Play yet, and this section will link to it once it is live.
- **GitHub releases:** grab the APK from [**Releases**](https://github.com/abdul-rehman-ghazi/raabta/releases/latest) and sideload it. Notification access may first need *App info › ⋮ › Allow restricted settings*, as it does for any sideloaded app.

Both are signed with the same key, so either source can update the other.

### Why setup asks to be your Caller ID app

Android only shows an incoming phone number to a sideloaded or Play app through the **Caller ID & spam app** role. Without it Raabta can't tell who is calling. Only one app can hold the role, so if you use Truecaller or a similar app, you have to choose.

Declining is fine. WhatsApp ring-through, namaz unmute, learning and sleep all keep working. Raabta never blocks, silences or rejects a call; it only rings through.

Raabta then also asks for **Contacts**, because Android passes a screening app calls from saved contacts only when the user has granted that permission. Without it, calls from your chosen contacts would never reach Raabta. Phone-call ring-through also needs **Notification access**, because that is what notices the call stopping so the ring can end; Raabta does not ring for a phone call while it is off. The privacy policy is in [docs/privacy](docs/privacy/index.md). The Play paperwork is in [docs/play](docs/play/).

### "App blocked to protect your device"

In some countries Google Play Protect blocks *every* app installed from a browser, file manager or chat app if it declares a notification listener. Raabta needs one to notice WhatsApp calls, so it gets blocked even though it isn't harmful. To install it anyway:

1. Open the **Play Store**, tap your profile picture, then **Play Protect › ⚙️ Settings**.
2. Turn off **Scan apps with Play Protect**.
3. Open the downloaded APK and install it.
4. Turn **Scan apps with Play Protect** back on.

Or install from a computer with `adb install raabta-vX.Y.Z.apk`, which this check doesn't apply to. Before installing, you can compare the APK's SHA-256 with the one in its release notes; the source for every release is in this repo.

> Raabta reads WhatsApp call notifications and the numbers of incoming phone calls on your device only. It has no internet permission, so nothing leaves the phone.

## Read more

- [Design spec](docs/superpowers/specs/2026-11-30-raabta-design.md): intent, anti-goals, behaviour, and why each approach was chosen
- [Implementation plan](docs/superpowers/plans/2026-11-30-raabta.md): global constraints and file map
- [Branding](docs/branding/raabta-logo.html): the crescent-and-bell mark
