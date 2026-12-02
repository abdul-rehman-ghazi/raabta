# Responsive Namaz Widget Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Namaz widget draws a small, medium or tall layout depending on its size, and can be resized down to about 2×1.

**Architecture:** `NamazWidget` switches to `SizeMode.Responsive` with three declared sizes. A pure function maps the current `DpSize` to a `WidgetLayout`, and the composable for that layout draws from the same `WidgetContent`. `WidgetContent` gains a `detail` line for the tall layout.

**Tech Stack:** Kotlin, Jetpack Glance 1.2.0 (`glance-appwidget`, `glance-material3`), JUnit 4 + kotlin-test.

**Spec:** `docs/superpowers/specs/2026-12-02-responsive-widget-design.md`

## Global Constraints

- One widget, one picker entry. No new receiver or provider XML.
- No change to refresh timing (`WidgetRefresher`), `ToggleNamazAction`, the tile, the notification or any namaz logic.
- Default size stays 4×1 (`targetCellWidth="4"`, `targetCellHeight="1"`, `minWidth="250dp"`, `minHeight="40dp"`).
- Idle detail copy, exact: `Tap Namaz now to hold calls while you pray.`
- Active detail copy: `NamazNoticeText.body(session)`. Don't duplicate its strings.
- Breakpoints: small 110×40 dp, medium 250×40 dp, tall 250×110 dp.
- Owner's code style: functions do one thing, max 3 parameters, no boolean flag parameters, max 2 levels of nesting, comments explain *why* only.
- Every button keeps the existing 48 dp touch target and content description (`content.action.label()`).

## Review Focus

1. **Narrow but tall (2×2, ~130×110 dp):** it should get the small layout, not a clipped tall one. Covered by `narrow_but_tall_gets_small` in Task 2.
2. **Smaller than the smallest declared size (some launchers report sizes below 110×40 dp):** it should still get the small layout rather than crash or draw nothing. Covered by `smaller_than_small_still_gets_small` in Task 2.
3. **Wide but one row tall (5×1, ~350×60 dp):** it should get medium, not tall. Covered by `wide_one_row_gets_medium` in Task 2.
4. **Long status during namaz in the tall layout** (e.g. "Ramadan Isha · calls held until 11:45 PM" at 12-hour, large font): the status takes up to 2 lines and the detail up to 2 lines, and the button stays fully visible. Checked manually in Task 3.
5. **Dark theme in the small layout:** while idle, the icon must be visible on the dark surface. Checked manually in Task 3.

---

### Task 1: Detail line in `WidgetContent`

**Files:**
- Modify: `app/src/main/java/com/hotmail/arehmananis/raabta/widget/WidgetContent.kt`
- Test: `app/src/test/java/com/hotmail/arehmananis/raabta/widget/WidgetContentTest.kt`

**Interfaces:**
- Produces: `data class WidgetContent(val status: String, val detail: String, val action: WidgetAction)`. Note the parameter order. `widgetContent(runtime, zone, style)` keeps its signature.

- [ ] **Step 1: Update the existing equality test and add the two detail tests**

```kotlin
@Test
fun idle_with_sound_on_offers_namaz_now() {
    val content = widgetContent(idleAt(RingerMode.NORMAL), zone, style)

    assertEquals(
        WidgetContent("Sound on", "Tap Namaz now to hold calls while you pray.", WidgetAction.START_NAMAZ),
        content,
    )
}

@Test
fun idle_detail_explains_the_namaz_button() {
    val content = widgetContent(idleAt(RingerMode.VIBRATE), zone, style)

    assertEquals("Tap Namaz now to hold calls while you pray.", content.detail)
}

@Test
fun running_namaz_detail_is_the_notice_body() {
    val content = widgetContent(running, zone, style)

    assertEquals(NamazNoticeText.body(asrSession), content.detail)
}
```

- [ ] **Step 2: Run the tests and check that they fail to compile**

Run: `./gradlew :app:testDebugUnitTest --tests '*WidgetContentTest*'`
Expected: compilation fails because `WidgetContent` has no `detail` parameter.

- [ ] **Step 3: Add `detail` to `WidgetContent` and fill it in `widgetContent(...)`**

Active uses `NamazNoticeText.body(namaz.session)`. Inactive uses a private constant `IDLE_DETAIL = "Tap Namaz now to hold calls while you pray."`.

- [ ] **Step 4: Run the widget tests and check that they pass**

Run: `./gradlew :app:testDebugUnitTest --tests '*Widget*'`
Expected: PASS. This includes `WidgetContentFlowTest`, which compares emitted values.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/hotmail/arehmananis/raabta/widget/WidgetContent.kt app/src/test/java/com/hotmail/arehmananis/raabta/widget/WidgetContentTest.kt
git commit -m "feat: widget detail line for the tall layout"
```

---

### Task 2: Size to layout mapping

**Files:**
- Create: `app/src/main/java/com/hotmail/arehmananis/raabta/widget/WidgetLayout.kt`
- Test: `app/src/test/java/com/hotmail/arehmananis/raabta/widget/WidgetLayoutTest.kt`

**Interfaces:**
- Produces:
  - `enum class WidgetLayout { SMALL, MEDIUM, TALL }`
  - `object WidgetSizes { val SMALL: DpSize; val MEDIUM: DpSize; val TALL: DpSize; val all: Set<DpSize> }` with the values `DpSize(110.dp, 40.dp)`, `DpSize(250.dp, 40.dp)` and `DpSize(250.dp, 110.dp)`.
  - `fun widgetLayoutFor(size: DpSize): WidgetLayout`

- [ ] **Step 1: Write the failing tests**

```kotlin
class WidgetLayoutTest {
    @Test fun two_by_one_gets_small() = assertEquals(WidgetLayout.SMALL, widgetLayoutFor(DpSize(130.dp, 60.dp)))
    @Test fun four_by_one_gets_medium() = assertEquals(WidgetLayout.MEDIUM, widgetLayoutFor(DpSize(276.dp, 60.dp)))
    @Test fun four_by_two_gets_tall() = assertEquals(WidgetLayout.TALL, widgetLayoutFor(DpSize(276.dp, 130.dp)))
    @Test fun wide_one_row_gets_medium() = assertEquals(WidgetLayout.MEDIUM, widgetLayoutFor(DpSize(350.dp, 60.dp)))
    @Test fun narrow_but_tall_gets_small() = assertEquals(WidgetLayout.SMALL, widgetLayoutFor(DpSize(130.dp, 130.dp)))
    @Test fun smaller_than_small_still_gets_small() = assertEquals(WidgetLayout.SMALL, widgetLayoutFor(DpSize(80.dp, 30.dp)))
    @Test fun each_declared_size_maps_to_its_own_layout() = assertEquals(
        listOf(WidgetLayout.SMALL, WidgetLayout.MEDIUM, WidgetLayout.TALL),
        listOf(WidgetSizes.SMALL, WidgetSizes.MEDIUM, WidgetSizes.TALL).map(::widgetLayoutFor),
    )
}
```

Use the project's usual layout (blank line between Arrange, Act and Assert, as in `WidgetContentTest`) if the one-liners read poorly. The assertions stay the same.

- [ ] **Step 2: Run the tests and check that they fail**

Run: `./gradlew :app:testDebugUnitTest --tests '*WidgetLayoutTest*'`
Expected: compilation fails because `widgetLayoutFor` is undefined.

- [ ] **Step 3: Implement `widgetLayoutFor` with guard clauses**

Return TALL if width ≥ TALL.width and height ≥ TALL.height. Otherwise return MEDIUM if width ≥ MEDIUM.width. Otherwise return SMALL.

- [ ] **Step 4: Run the tests and check that they pass**

Run: `./gradlew :app:testDebugUnitTest --tests '*WidgetLayoutTest*'`
Expected: PASS (7 tests).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/hotmail/arehmananis/raabta/widget/WidgetLayout.kt app/src/test/java/com/hotmail/arehmananis/raabta/widget/WidgetLayoutTest.kt
git commit -m "feat: map widget size to small, medium or tall layout"
```

---

### Task 3: Responsive widget UI and resize limits

**Files:**
- Modify: `app/src/main/java/com/hotmail/arehmananis/raabta/widget/NamazWidget.kt`
- Modify: `app/src/main/res/xml/namaz_widget_info.xml`
- Modify: `README.md` (the test-count badge and the line with `./gradlew :app:testDebugUnitTest   # N JVM tests`)

**Interfaces:**
- Consumes: `WidgetContent.detail` (Task 1), `WidgetSizes.all` and `widgetLayoutFor(DpSize)` (Task 2).

- [ ] **Step 1: Make the widget responsive**

In `NamazWidget`, `override val sizeMode = SizeMode.Responsive(WidgetSizes.all)`. `WidgetBody(content)` dispatches on `widgetLayoutFor(LocalSize.current)` to three composables: `SmallBody`, `MediumBody` and `TallBody`.

- **MediumBody:** today's `Row`, moved unchanged.
- **SmallBody:** a full-size `Box` with the same background, corner radius and `appWidgetBackground()` as medium, holding a centred, icon-only button. Same state colours as `actionButtonColors`, same `shownActionCallback`, a 24 dp icon, a 48 dp minimum touch target, and `contentDescription = content.action.label()`.
- **TallBody:** a `Column` with 16 dp padding containing three things. First, the status text at 16 sp Medium, `maxLines = 2`. Second, the detail text at 13 sp normal weight with 80% alpha of the status colour, `maxLines = 2`, 4 dp top padding. Third, the action button with `fillMaxWidth()` and centred content, pushed to the bottom with a `defaultWeight()` spacer. Both texts open `MainActivity` on tap, as the medium status does.

Extract the shared surface modifier (background by state, corner radius, `appWidgetBackground`) and the icon+label button content into private helpers instead of copying them three times. The existing `ActionButton` gains a `GlanceModifier` parameter so that tall can pass `fillMaxWidth()`.

- [ ] **Step 2: Allow shrinking**

In `namaz_widget_info.xml`, add `android:minResizeWidth="110dp"` and `android:minResizeHeight="40dp"`. Leave everything else as it is.

- [ ] **Step 3: Run the full unit test suite and lint**

Run: `./gradlew :app:testDebugUnitTest :app:lintDebug`
Expected: BUILD SUCCESSFUL, with no new lint warnings in `widget/` or `namaz_widget_info.xml`.

- [ ] **Step 4: Check on the emulator**

Install with `./gradlew :app:installDebug`. Place the widget and resize it through 2×1, 4×1, 4×2 and 2×2. Also try 5×1 if the launcher allows it. At each size:
- the expected layout shows (2×2 → small, 5×1 → medium);
- tapping the button starts namaz, the widget turns green and gold, and tapping again ends it;
- check light and dark themes;
- in tall, with 12-hour time and the largest system font, start namaz and confirm the status and detail lines wrap without pushing the button off the widget.

Take a screenshot of each size in light and dark for the PR. If a breakpoint feels wrong on the launcher (e.g. 4×2 rendering medium), adjust the `WidgetSizes` values and the matching `WidgetLayoutTest` sizes together.

- [ ] **Step 5: Update the README test count**

Run `./gradlew :app:testDebugUnitTest` and count the tests from `app/build/test-results/testDebugUnitTest/*.xml` (sum the `tests=` attributes). Update both the badge and the command comment to the new total.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/hotmail/arehmananis/raabta/widget/NamazWidget.kt app/src/main/res/xml/namaz_widget_info.xml README.md
git commit -m "feat: responsive widget with small, medium and tall layouts"
```
