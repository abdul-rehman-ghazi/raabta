# Raabta — Home-screen Namaz widget

Approved by the owner on 2026-11-30, to ship in 1.1 alongside the UI refresh.

## Intent

Start and end namaz from the home screen without opening the app, and see the phone's state at a glance. It complements the Quick Settings tile and the in-app buttons; it replaces neither.

## Behaviour

- One button that switches with state: "Namaz now" when idle, "End namaz now" while a namaz silence runs. It calls exactly what the tile calls: `RingerReactions.endNamazNow()` when `NamazStatus.Active`, otherwise `NamazController.startFromButton()`.
- A status line: during namaz, the notification's title (`NamazNoticeText.title`, for example "Asr · sound back at 16:25"); otherwise "Sound on" / "Vibrate · ring-through on" / "Silent · ring-through on" from the last known ringer mode. Tapping the status line opens Raabta.
- It shows the fixed end time, never a live countdown.
- It refreshes whenever the runtime state's namaz status or last known ringer changes, and after every button tap.

## Look

Jetpack Glance (newest stable). The default size is 4×1, and it can be resized. Brand green and gold, with a light and a dark variant: deep green background with gold accent while namaz runs, light surface otherwise. Mosque icon on the button.

## Constraints

- No change to the in-app buttons, the tile, the notification or any namaz logic.
- **Android 17 background-audio hardening.** The button's ringer change must take effect when the app is in the background. Verify on the emulator. If the system ignores it, the button opens a transparent trampoline activity for the action instead, which is user-visible and allowed.
- Owner's code style applies (see the UI plan's global constraints).

## Approaches considered

- **Glance** (chosen): Compose-style, matches the app's stack.
- RemoteViews XML: more boilerplate, no benefit here.
- Tile only (status quo): no state on the home screen.
