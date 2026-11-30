# UI Refresh (Material 3 Expressive) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Restyle every screen with brand colours, Material 3 Expressive components and motion, and give Home a status card, without changing any behaviour.

**Architecture:** The theme and `ui/Components.kt` carry most of the change; screens swap to the new shared components. Home gets a small state-model change (a status enum and a countdown) whose pure parts are unit-tested on the JVM. Everything else is verified by building and screenshotting on the emulator.

**Tech Stack:** Kotlin 2.4, Jetpack Compose BOM 2026.11.01 (Material 3 1.5.0: `MaterialExpressiveTheme`, `MotionScheme.expressive()`, `LargeFlexibleTopAppBar`, `ButtonGroup`/`ToggleButton`, `ButtonDefaults.shapes()`), Navigation 3, material-icons-extended.

**Spec:** `docs/superpowers/specs/2026-11-30-ui-modernize-design.md`. Mockup: https://claude.ai/artifact/Kr9NCXxStSz36gAFJpg616

## Global Constraints

- **No behaviour change.** Every button, switch, slider and dialog does exactly what it does today, with the same ViewModel call. The repeat-window slider still saves once, on release.
- Brand colours always; no dynamic colour. Green `#0E4D3C`, gold `#D4A73A`.
- System font only. No bundled font.
- New dependency allowed: `libs.androidx.compose.material.icons.extended` (already in the version catalog). Nothing else.
- Opt in with `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` (or `ExperimentalMaterial3Api`) wherever the compiler asks.
- Code style (owner's ~/.claude/CLAUDE.md): functions do one thing; ≤3 params (else a value object); no boolean flag params that switch behaviour; no null/sentinel returns; guard clauses, ≤2 nesting levels; comments only explain why; tests Arrange-Act-Assert, one concept each, behaviour names.
- Every icon-only button has a `contentDescription`. Touch targets ≥ 48 dp.
- Never `git add -A` or `git add .`: `keystore.properties` sits in the repo root (excluded locally). Add files by path.
- Test command: `./gradlew :app:testDebugUnitTest` (169 tests pass at the start). Build: `./gradlew :app:assembleDebug`.
- Emulator for screenshots: `ANDROID_SERIAL=emulator-5556` (Small_Phone, 720×1280, Android 17). Never touch `emulator-5554` or a USB phone.

## Review Focus

1. **Large font scale** (`adb shell settings put system font_scale 1.3`): status card headline, "Isha (Ramadan) · calls held", and nav rows wrap instead of clipping. Checked by screenshot in Task 6.
2. **Small screen with namaz running and all four warnings**: Home scrolls and "End namaz now" stays reachable. Checked by screenshot in Task 6.
3. **Countdown at the boundary**: the session's end has passed but the unmute hasn't been processed yet. Show "Ending now", never "0 min left" or a negative number. Pinned by `countdown_label_after_end_says_ending_now` in Task 3.
4. **Animations off** (`animator_duration_scale 0`): state changes and navigation snap with no stuck half-states. Checked in Task 6.
5. **Dark theme**: every text/background pair stays readable (onPrimaryContainer on primaryContainer, gold on deep green). Checked by screenshot in Task 6.

---

### Task 1: Brand theme with Expressive motion

**Files:**
- Modify: `app/src/main/java/com/hotmail/arehmananis/raabta/ui/RaabtaTheme.kt`
- Modify: `app/build.gradle.kts` (add `implementation(libs.androidx.compose.material.icons.extended)`)

**Interfaces:**
- Produces: `RaabtaTheme(content)` (same signature), now `MaterialExpressiveTheme(colorScheme, motionScheme = MotionScheme.expressive(), content)`. Colours come from `MaterialTheme.colorScheme` everywhere: no screen hard-codes a hex.

- [ ] **Step 1: Replace the dynamic-colour branch with brand schemes.** Light: primary `#0E4D3C`, onPrimary `#FFFFFF`, primaryContainer `#DCEFE5`, onPrimaryContainer `#0E4D3C`, secondary `#D4A73A`, onSecondary `#231A00`, secondaryContainer `#FCE9B5`, onSecondaryContainer `#3A2C00`, tertiary `#2F6B58`, background/surface `#F4F7F4`, surfaceContainerLowest `#FFFFFF`, surfaceContainer `#E6ECE8`, onSurface `#191C1A`, onSurfaceVariant `#404944`, errorContainer `#FFDAD6`, onErrorContainer `#410002`. Dark: primary `#8FD3B8`, onPrimary `#003827`, primaryContainer `#0E4D3C`, onPrimaryContainer `#FFFFFF`, secondary `#F2C75C`, onSecondary `#3A2C00`, secondaryContainer `#574500`, onSecondaryContainer `#FCE9B5`, background/surface `#0F1512`, surfaceContainerLowest `#0A0F0D`, surfaceContainer `#1B221E`, onSurface `#DFE4DF`, onSurfaceVariant `#BFC9C2`, errorContainer `#93000A`, onErrorContainer `#FFDAD6`. Choose with `isSystemInDarkTheme()`.
- [ ] **Step 2: Build.** Run `./gradlew :app:assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 3: Tests still pass.** Run `./gradlew :app:testDebugUnitTest`. Expected: 169 passing.
- [ ] **Step 4: Commit** `RaabtaTheme.kt` and `app/build.gradle.kts`: `feat(ui): brand colour schemes with the Material 3 Expressive theme`.

### Task 2: Shared components

**Files:**
- Modify: `app/src/main/java/com/hotmail/arehmananis/raabta/ui/Components.kt`
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/ui/GroupPosition.kt`
- Test: `app/src/test/java/com/hotmail/arehmananis/raabta/ui/GroupPositionTest.kt`

**Interfaces:**
- Consumes: Task 1 theme.
- Produces:
  - `enum class GroupPosition { ONLY, FIRST, MIDDLE, LAST }` and `fun groupPosition(index: Int, count: Int): GroupPosition` (pure, in `GroupPosition.kt`). It throws `IllegalArgumentException` when `index !in 0 until count`.
  - `@Composable fun GroupPosition.shape(): Shape`: outer corners 24 dp, inner corners 6 dp, ONLY = 24 dp all round.
  - `RaabtaScaffold(title, back, content)`: same signature. `LargeFlexibleTopAppBar` with exit-until-collapsed scroll behaviour. When `back != null`, an `IconButton` with `Icons.AutoMirrored.Filled.ArrowBack`, `contentDescription = "Back"`. Content padding 16 dp, 16 dp vertical spacing, scrolls.
  - `SectionCard(title, content)`: same signature. Surface `surfaceContainerLowest`, 28 dp corners, 16 dp inner padding, title `titleSmall` bold in `onSurfaceVariant`.
  - `data class NavItem(val label: String, val icon: ImageVector, val badge: String, val onClick: () -> Unit)`, where `badge` is shown only when non-empty, and `@Composable fun NavGroup(items: List<NavItem>)`. Each row is a `Surface(onClick)` with min height 64 dp, `groupPosition(...).shape()`, 3 dp gaps, a leading 40 dp circle (`primaryContainer`) holding the icon, a label in `bodyLarge`, and a trailing gold badge (`secondaryContainer`) or a chevron (`Icons.AutoMirrored.Filled.KeyboardArrowRight`, decorative).
  - `@Composable fun <T> ChoiceGroup(options: List<T>, selected: T, label: (T) -> String, choose: (T) -> Unit)`: a connected single-select `ButtonGroup` of `ToggleButton`s filling the width, using `ButtonGroupDefaults.connectedLeading/Middle/TrailingButtonShapes()`. `onCheckedChange` calls `choose(option)` only when the option isn't already selected, which is how every current call site behaves.
  - `MinutesStepper(...)`: same signature. The text "−"/"+" buttons become `FilledTonalIconButton`s (48 dp) with `Icons.Filled.Remove`/`Icons.Filled.Add` and descriptions `"Fewer minutes, $label"` / `"More minutes, $label"`.
  - `SwitchRow(...)`: same signature. The whole row is `Modifier.toggleable(role = Role.Switch)`, with min height 56 dp and the `Switch` passing `onCheckedChange = null`.

- [ ] **Step 1: Write failing tests** in `GroupPositionTest.kt`:
  - `single_item_is_only`: `assertEquals(GroupPosition.ONLY, groupPosition(0, 1))`
  - `first_of_many_is_first`: `assertEquals(GroupPosition.FIRST, groupPosition(0, 4))`
  - `inner_item_is_middle`: `assertEquals(GroupPosition.MIDDLE, groupPosition(2, 4))`
  - `last_of_many_is_last`: `assertEquals(GroupPosition.LAST, groupPosition(3, 4))`
  - `index_outside_count_is_rejected`: `assertFailsWith<IllegalArgumentException> { groupPosition(4, 4) }`
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*GroupPositionTest*'`. Expected: compilation FAIL (`groupPosition` undefined).
- [ ] **Step 3: Implement** `GroupPosition.kt`, then the composables above in `Components.kt`.
- [ ] **Step 4: Run** the full suite. Expected: 174 passing. Then run `./gradlew :app:assembleDebug`. Expected: SUCCESS. Existing screens keep compiling, since the signatures are unchanged.
- [ ] **Step 5: Commit** the three files: `feat(ui): expressive shared components (top bar, section card, nav group, choice group)`.

### Task 3: Home state model (status and countdown)

**Files:**
- Modify: `app/src/main/java/com/hotmail/arehmananis/raabta/ui/home/HomeViewModel.kt`
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/ui/home/Countdown.kt`
- Test: `app/src/test/java/com/hotmail/arehmananis/raabta/ui/home/CountdownTest.kt`

**Interfaces:**
- Produces:
  - `enum class SoundStatus { SOUND_ON, VIBRATE, SILENT }`. `HomeUiState.stateLine: String` is replaced by `soundStatus: SoundStatus` (default `SOUND_ON`), mapped from `RingerMode`.
  - `NamazLine.Running(val prayer: String, val restoresSound: Boolean, val endsAt: LocalTime, val minutesLeft: Long)`, replacing `Running(title)`. `prayer` comes from `session.prayer.label()`, `restoresSound` is `session.restoreTo == RingerMode.NORMAL`, and `endsAt` is in the clock's zone.
  - In `Countdown.kt`: `fun minutesLeft(now: Instant, endsAt: Instant): Long`, the remaining whole minutes rounded up, never below 0. And `fun countdownLabel(minutesLeft: Long): String`.
  - The ViewModel re-renders at each minute boundary while it's alive, so the countdown ticks. Use one extra `viewModelScope.launch` loop that waits until the next minute and then calls `refresh()`.

- [ ] **Step 1: Write failing tests** in `CountdownTest.kt` (use `Instant.parse`):
  - `partial_minute_rounds_up`: 12 min 30 s left → `assertEquals(13, minutesLeft(now, end))`
  - `whole_minutes_stay_exact`: exactly 12 min → `12`
  - `past_end_is_zero`: end 2 min ago → `0`
  - `countdown_label_counts_minutes`: `assertEquals("12 min left", countdownLabel(12))`
  - `countdown_label_singular_minute`: `assertEquals("1 min left", countdownLabel(1))`
  - `countdown_label_after_end_says_ending_now`: `assertEquals("Ending now", countdownLabel(0))`
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*CountdownTest*'`. Expected: FAIL (undefined).
- [ ] **Step 3: Implement** `Countdown.kt`, then the `HomeViewModel` changes. `HomeScreen.kt` must keep compiling, so adapt its two uses minimally (the stateLine text and `NamazLine.Running`). Task 4 redraws it.
- [ ] **Step 4: Run** the full suite (expected 180 passing), then `assembleDebug`.
- [ ] **Step 5: Commit** the three files plus `HomeScreen.kt`: `feat(ui): home exposes sound status and a namaz countdown`.

### Task 4: Home screen: status card, Namaz now, attention, navigation

**Files:**
- Modify: `app/src/main/java/com/hotmail/arehmananis/raabta/ui/home/HomeScreen.kt`
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/ui/home/StatusCard.kt`

**Interfaces:**
- Consumes: `SoundStatus`, `NamazLine`, `countdownLabel` (Task 3); `NavGroup`, `NavItem`, `RaabtaScaffold` (Task 2).
- Produces: `@Composable fun StatusCard(status: SoundStatus, namaz: NamazLine, endNamaz: () -> Unit)`.

Copy (exact):
- Card label: "Right now". Headlines: "Sound on" / "Vibrate" / "Silent". Chip: "Ring-through on" (vibrate and silent only).
- Hold row (`NamazLine.Holding`): "Calls held for {label} until {HH:mm}".
- Namaz: header "{prayer} · calls held". Lead-in "Sound back at" if `restoresSound`, else "Calls held until". Then the time `HH:mm` in `displayLarge`, then `countdownLabel(minutesLeft)`, then the button "End namaz now".
- Warnings card title "Needs attention". Each warning is one row and opens setup when tapped (today the whole card has one "Open setup" button; per-row opening calls the same `openSetup`).
- Nav labels: "Chosen contacts" (badge = count, shown when > 0), "Namaz & unmute times", "Sleep schedule", "Settings". Icons: `Icons.Filled.People`, `Icons.Filled.Schedule`, `Icons.Filled.Bedtime`, `Icons.Filled.Tune`.

Look (per mockup):
- Card colours: sound on uses primaryContainer; vibrate/silent use secondaryContainer; namaz uses `primary` in light (onPrimary text, `secondary` gold header) and primaryContainer in dark. Corners 32 dp, 40 dp during namaz.
- Card motion: `animateColorAsState` and `Modifier.animateContentSize()` using `MaterialTheme.motionScheme` specs, and `AnimatedContent` keyed by the state kind (sound on / quiet / namaz).
- The minutes digit rolls with `AnimatedContent(targetState = minutesLeft)` plus a vertical slide.
- "Namaz now" is a `Button` with `shapes = ButtonDefaults.shapes()` (shape morph on press), height 104 dp (88 dp when warnings show), `Icons.Filled.Mosque` (decorative) and text "Namaz now". It's hidden while namaz runs, because the card holds "End namaz now", as today.
- The "End namaz now" button sits inside the card: filled, onPrimary container colours, height 64 dp.

- [ ] **Step 1: Implement** `StatusCard.kt`, then recompose `HomeScreen` in this order: StatusCard, Namaz now (when not running), attention card (when warnings exist), NavGroup. `startNamaz`, `endNamaz`, `openSetup` and `open(...)` are wired exactly as today.
- [ ] **Step 2: Build and run tests.** `assembleDebug` and the full suite. Expected: SUCCESS, 180 passing.
- [ ] **Step 3: Screenshot** on emulator-5556 three states: sound on; namaz running (tap Namaz now); silent with a warning (`adb shell cmd notification disallow_listener com.hotmail.arehmananis.raabta/com.hotmail.arehmananis.raabta.calls.CallWatchService` gives "Call watching not connected."; re-allow afterwards). Compare against the mockup. Check that "End namaz now" restores the sound.
- [ ] **Step 4: Commit** both files: `feat(ui): home status card with namaz countdown, expressive Namaz button and grouped navigation`.

### Task 5: Restyle the other screens

**Files:**
- Modify: `ui/settings/SettingsScreen.kt`, `ui/sleep/SleepScreen.kt`, `ui/contacts/ContactsScreen.kt`, `ui/namaz/NamazTimesScreen.kt`, `ui/setup/SetupScreen.kt` (all under `app/src/main/java/com/hotmail/arehmananis/raabta/`)

**Interfaces:**
- Consumes: `ChoiceGroup`, `SectionCard`, `NavGroup`/`groupPosition().shape()`, `MinutesStepper`, `SwitchRow` (Task 2).

Changes (visual only, the same ViewModel calls):
- **Settings:** profile and reminder delay use `ChoiceGroup`. The profile still opens the confirm dialog before switching; only the trigger changes. The slider keeps the `RepeatWindowSection` save-on-release logic untouched. In the ringtone section, "Choose ringtone" becomes a `FilledTonalButton` and "Test ring (5 s)" an `OutlinedButton` with `Icons.Filled.PlayArrow`, side by side.
- **Sleep:** the Start/End time buttons become `FilledTonalButton`s, each half the width. The nights keep `FilterChip`s (multi-select) in a `FlowRow` with 8 dp spacing.
- **Contacts:** "Add from contacts" gets `Icons.Filled.PersonAdd`. Each contact is a row in a grouped list (`groupPosition` shapes) with an `IconButton(Icons.Filled.Close, contentDescription = "Remove ${contact.displayName}")` replacing the "Remove" text button. Empty state: "No one yet."
- **Namaz times:** Asr method and Ramadan use `ChoiceGroup` (labels unchanged). Today's times are rows (label left, time right, `titleMedium`). Each learned slot is a row whose "Reset" becomes `TextButton`. Weekend days keep chips. The location search results become a list of clickable rows.
- **Setup:** the profile options use `ChoiceGroup` with the labels "Male — prays at the mosque" / "Female — prays at home"; if that doesn't fit the width, keep the radio rows inside a `SectionCard`. Each missing permission is its own `SectionCard` (title = the item title, explanation, then a `FilledTonalButton`). "Done" is a full-width `Button` 56 dp tall.

- [ ] **Step 1: Restyle** Settings and Sleep. Build. Run the suite.
- [ ] **Step 2: Restyle** Contacts, Namaz times and Setup. Build. Run the suite. Expected: 180 passing.
- [ ] **Step 3: Screenshot** each screen on emulator-5556. Check: profile switch still asks first; slider drag gives one write (`run-as … inotifyd - files/datastore:wcnmyd` shows a single `settings.json.tmp` rename); Test ring still plays.
- [ ] **Step 4: Commit** the five files: `feat(ui): restyle settings, sleep, contacts, namaz times and setup`.

### Task 6: Navigation motion and final checks

**Files:**
- Modify: `app/src/main/java/com/hotmail/arehmananis/raabta/ui/Navigation.kt`

**Interfaces:**
- Consumes: everything above.

- [ ] **Step 1: Add `transitionSpec`, `popTransitionSpec` and `predictivePopTransitionSpec`** to `NavDisplay`: a horizontal shared-axis slide (incoming slides from 30% of the width plus a fade; outgoing slides 30% the other way plus a fade) using `MaterialTheme.motionScheme.defaultSpatialSpec()`/`defaultEffectsSpec()`. Pop reverses the direction.
- [ ] **Step 2: Build, run the suite** (180 passing), install on emulator-5556.
- [ ] **Step 3: Review Focus checks** on emulator-5556, with a screenshot of each:
  1. `font_scale 1.3`: Home in namaz and sound-on states, and Settings. No clipped text. Then reset with `settings put system font_scale 1.0`.
  2. Namaz running with the listener disallowed and location unset: Home scrolls and End namaz is reachable. Re-allow the listener afterwards.
  3. `animator_duration_scale 0`: start and end namaz, navigate Settings and back; nothing gets stuck. Reset to 1.
  4. Dark theme (`cmd uimode night yes`): Home in all three states and Settings are readable. Reset with `night no`.
- [ ] **Step 4: Commit** `Navigation.kt`: `feat(ui): shared-axis navigation transitions`.
