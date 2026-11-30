# Raabta — UI refresh (Material 3 Expressive)

Approved by the owner on 2026-11-30. Mockup: https://claude.ai/artifact/Kr9NCXxStSz36gAFJpg616 (Home sound on, Home namaz running, Home silent with hold and warnings, Settings, namaz in dark).

## Intent

Make the app look like Raabta, not a stock Material sample: the brand green and gold everywhere, a home screen that shows the phone's state at a glance, and calm, expressive motion. The owner asked for "Material 3 Expressive, home status card, motion".

## Goals

- **Brand colours always.** Drop dynamic (wallpaper) colour. Light and dark schemes built from green `#0E4D3C` and gold `#D4A73A` (owner's choice).
- **Material 3 Expressive theme** (`MaterialExpressiveTheme`, `MotionScheme.expressive()`), from the Material 3 1.5.0 already on the classpath. No new libraries apart from the icon set.
- **Home status card** at the top:
  - Sound on: green container, "Sound on".
  - Vibrate / Silent: gold container, "Vibrate" / "Silent", a "Ring-through on" chip, and the learned-slot hold ("Calls held for Asr until 16:25") inside the card when one is running.
  - Namaz running: deep green card, "<Prayer> · calls held", large "Sound back at HH:mm" (or "Calls held until HH:mm" when restoring to vibrate/silent, as the notice says today), an "N min left" countdown, and the "End namaz now" button inside the card.
- **Namaz now**: a large pill button (about 104 dp, 88 dp when warnings show), mosque icon in place of the emoji, shape morph on press.
- **Needs attention**: an error-container card; each warning a row that opens setup.
- **Navigation**: one grouped list (rounded first/last, small gaps) with a leading icon, chevron, and a gold badge for the chosen-contacts count.
- **Other screens**: large title with a back-arrow icon button; sections as rounded surface cards; chip rows and the profile choice as connected button groups; larger touch targets on steppers and switches.
- **Motion**: the status card animates between states (colour and size spring, content cross-fade); the countdown digits roll each minute; screens slide on navigation (predictive back stays). All motion follows the system animator scale.

## Non-goals

- No new features, settings or screens. No change to what any button does.
- No bundled font: the system font stays (the mockup's Roboto Flex is an approximation).

## Anti-goals

- Any behaviour change, including timing of saves (the repeat-window slider still saves once on release).
- Motion that delays acting: "Namaz now" and "End namaz now" act on the first tap.

## Decided by the owner

1. Brand colours instead of dynamic colour.
2. During namaz the status reads "<Prayer> · calls held" instead of "Silent · ring-through on" (ring-through never fires during namaz). Wording only.
3. The namaz card shows a minutes-left countdown derived from the session's end time. No progress line, and no new stored data.

## Approaches considered

- **Restyle through shared components and the theme** (chosen): `RaabtaTheme`, `Components.kt` and a new status card carry most of the change; screens swap to the new components. Smallest diff, keeps every screen consistent.
- Rewrite each screen individually: more freedom per screen, but duplicates styling and risks behaviour drift.
- Adopt a third-party design kit: unnecessary with Material 3 1.5.0 and adds a dependency.

## Left to the builder

Exact spacing, the icon for each row (Material Symbols via `material-icons-extended`, already in the version catalog), the shape tokens, and the motion specs, following the mockup.
