# Namaz Widget Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A home-screen widget that shows the phone's state and starts or ends namaz with one tap, using the same code paths as the Quick Settings tile.

**Architecture:** A pure `widgetContent(...)` maps `RuntimeState` to what the widget shows, and is tested on the JVM. A Glance widget renders it. A Glance `ActionCallback` runs the tile's two calls. An app-scope collector refreshes the widget when the namaz status or the ringer changes.

**Tech Stack:** Kotlin, Jetpack Glance (`androidx.glance:glance-appwidget` and `glance-material3`, newest stable: check `https://dl.google.com/android/maven2/androidx/glance/glance-appwidget/maven-metadata.xml`), Hilt `EntryPointAccessors`.

**Spec:** `docs/superpowers/specs/2026-11-30-namaz-widget-design.md`

## Global Constraints

- No change to namaz logic, the in-app buttons, `NamazTileService` or the notification.
- Button: if `NamazStatus.Active` then `RingerReactions.endNamazNow()`, else `NamazController.startFromButton()`. These are exactly the tile's calls.
- Copy: "Namaz now", "End namaz now", "Sound on", "Vibrate · ring-through on", "Silent · ring-through on"; during namaz, `NamazNoticeText.title(session, zone)`.
- Brand colours: green `#0E4D3C`, gold `#D4A73A` / `#F2C75C`, light surface `#F4F7F4`, dark surface `#1B221E`.
- Owner's code style: functions do one thing; ≤3 params (otherwise a value object); no boolean flag params; no null or sentinel returns; guard clauses; ≤2 nesting levels; comments only explain why; tests Arrange-Act-Assert, one concept each, behaviour names.
- Never `git add -A` or `git add .`: add files by path. Emulator: `emulator-5556` only.

## Review Focus

1. **Android 17 hardening.** A widget tap with the app in the background must really change the ringer. Checked in Task 2 Step 4, with a trampoline fallback.
2. **Stale widget after process death.** A namaz that ends by alarm while the app process was dead must still refresh the widget. The unmute alarm restarts the process, and the collector's first emission updates the widget. Checked in Task 2 Step 4 (force-stop, let the unmute fire, look at the widget).
3. **Double tap.** Two quick taps must not start and then immediately end. The callback reads the state once per tap, and `startFromButton` is idempotent while Active. Accepted as is.

---

### Task 1: Widget content model

**Files:**
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/widget/WidgetContent.kt`
- Test: `app/src/test/java/com/hotmail/arehmananis/raabta/widget/WidgetContentTest.kt`

**Interfaces:**
- Produces:
  - `enum class WidgetAction { START_NAMAZ, END_NAMAZ }`
  - `data class WidgetContent(val status: String, val action: WidgetAction)`
  - `fun widgetContent(runtime: RuntimeState, zone: ZoneId): WidgetContent`
  - `fun WidgetAction.label(): String`, which returns "Namaz now" / "End namaz now"

- [ ] **Step 1: Write failing tests.** Build the `RuntimeState` fixtures the way the existing tests do (see `app/src/test/.../namaz/NamazFixtures.kt`):
  - `idle_with_sound_on_offers_namaz_now`: `lastKnownRinger = NORMAL`, namaz inactive → `WidgetContent("Sound on", START_NAMAZ)`
  - `idle_on_vibrate_says_ring_through_on`: VIBRATE → status `"Vibrate · ring-through on"`
  - `idle_on_silent_says_ring_through_on`: SILENT → status `"Silent · ring-through on"`
  - `running_namaz_shows_notice_title`: Active session → status equals `NamazNoticeText.title(session, zone)`
  - `running_namaz_offers_end`: Active session → action `END_NAMAZ`
  - `end_action_is_labelled_end_namaz_now`: `assertEquals("End namaz now", WidgetAction.END_NAMAZ.label())`
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*WidgetContentTest*'`. Expected: FAIL (undefined).
- [ ] **Step 3: Implement** `WidgetContent.kt`.
- [ ] **Step 4: Run** the full suite. Expected: all pass (the previous total + 6).
- [ ] **Step 5: Commit** both files: `feat(widget): content model for the namaz widget`.

### Task 2: Glance widget, action, refresh and on-device check

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts` (Glance dependencies)
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/widget/NamazWidget.kt` (`GlanceAppWidget` and its UI)
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/widget/NamazWidgetReceiver.kt` (`GlanceAppWidgetReceiver`)
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/widget/ToggleNamazAction.kt` (`ActionCallback`)
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/widget/WidgetRefresher.kt` (the app-scope collector)
- Create: `app/src/main/res/xml/namaz_widget_info.xml`; also widget strings and a preview layout if Glance needs them
- Modify: `app/src/main/AndroidManifest.xml` (receiver with `APPWIDGET_UPDATE` and meta-data, `exported="true"` as widget receivers require)
- Modify: `app/src/main/java/com/hotmail/arehmananis/raabta/RaabtaApp.kt` (start the refresher)

**Interfaces:**
- Consumes: Task 1 (`widgetContent`, `WidgetAction`, `label()`); `RuntimeRepository.flow`, `NamazStore.status()`, `NamazController.startFromButton()`, `RingerReactions.endNamazNow()`, the `@ApplicationScope CoroutineScope` and `Clock` (zone) via a Hilt `@EntryPoint` (Glance classes aren't Hilt-injected).
- Produces: `class WidgetRefresher @Inject constructor(...)` with `fun start()`. It collects `runtime.flow`, maps through `widgetContent`, applies `distinctUntilChanged`, and calls `NamazWidget().updateAll(context)`.

- [ ] **Step 1: Add the Glance dependencies** (newest stable; record the version in the report). Build.
- [ ] **Step 2: Implement the widget.**
  - Layout: one Row/Column with a status `Text` and a full-width button.
  - Tapping the status text runs `actionStartActivity<MainActivity>()`; the button runs `actionRunCallback<ToggleNamazAction>()`.
  - Colours by state: namaz → green background with gold status text; idle → light or dark surface following the system night mode, using `GlanceTheme` with a brand `ColorProviders`.
  - Corner radius 24 dp. The receiver's `widget_info` is `minWidth` 250 dp, `minHeight` 40 dp, resizeMode horizontal|vertical, and `updatePeriodMillis` 0, because the refresher drives updates.
- [ ] **Step 3: Implement the action and the refresher.** `ToggleNamazAction.onAction` reads `NamazStore.status()` and runs the tile's branch, then `NamazWidget().updateAll(context)`. `RaabtaApp.onCreate` calls `widgetRefresher.start()` (inject it with `@Inject lateinit var`).
- [ ] **Step 4: Build, run the suite, check on emulator-5556.**
  - Place the widget on the launcher: long-press an empty home-screen spot → Widgets → Raabta → drag.
  - Screenshot idle and namaz states, in light and dark.
  - Press Home so the app is in the background, tap the widget's "Namaz now", and confirm the external ringer becomes SILENT and the widget shows "… · sound back at …". Tap "End namaz now" and confirm the ringer is restored.
  - **If the ringer doesn't change** and logcat shows `AudioHardening … ignored`: route the button through a transparent trampoline activity instead (`Theme.Translucent.NoTitleBar`, `excludeFromRecents`, `noHistory`), which runs the same two calls and `finish()`es. Re-verify.
  - Force-stop the app during a namaz, wait for the unmute, and confirm the widget returns to idle.
  - Restore: namaz ended, sound on.
- [ ] **Step 5: Commit** by path: `feat(widget): home-screen namaz widget`.
