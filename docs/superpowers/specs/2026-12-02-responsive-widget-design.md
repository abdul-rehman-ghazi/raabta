# Raabta — Responsive Namaz widget

Short design, 2026-12-02. Builds on [the Namaz widget design](2026-11-30-namaz-widget-design.md).

## Intent

The widget can be resized, but it draws the same row at every size, and it can't be made smaller than about 4 cells wide. Owners should be able to pick a size that suits their home screen and see a layout made for it: a compact toggle, today's row, or a roomier card.

## Behaviour

One responsive widget, offered as three entries in the widget picker so that launchers that can't resize third-party widgets (the MIUI launcher on the owner's Xiaomi phone, found during the device check) can still get each size:

- **Namaz** (existing entry, 4×1 by default)
- **Namaz button** (2×1 by default)
- **Namaz card** (4×2 by default)

The labels are my call. All three draw the same `NamazWidget`, so on launchers that do resize, each entry still adapts to its size. Its layout changes with its size:

- **Small (about 2×1):** only the mosque button. The background shows the state (light surface when idle, green and gold during namaz). Tapping it starts or ends namaz, using the same shown-action callback as today. No status text. Its content description is the action label ("Namaz now" / "End namaz now").
- **Medium (4×1):** today's layout, unchanged.
- **Tall (4×2):** a column with the status line on top, then a detail line, then a full-width button.
  - During namaz the detail line is `NamazNoticeText.body(session)`, e.g. "Calls are held until then."
  - When idle the detail line is "Tap Namaz now to hold calls while you pray." *(My wording, so please correct it if needed.)*
  - Tapping the status or detail text opens Raabta, as in the medium layout.

A widget that's narrow but tall (2×2) gets the small layout, centred. Glance picks the largest defined size that fits.

## How

- `NamazWidget` sets `sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, TALL))` and picks the layout from `LocalSize.current`.
- A pure function maps a size to a `WidgetLayout` (`SMALL`, `MEDIUM`, `TALL`) so the breakpoints can be unit-tested. Breakpoints: small 110×40 dp, medium 250×40 dp, tall 250×140 dp. Tall was raised from 110 dp because the status line, the detail line and the 48 dp button don't fit in 110 dp.
- In the tall layout the text block takes the leftover height and the button keeps its full size, so long text or a large font clips the text, never the button.
- Each extra picker entry is a `GlanceAppWidgetReceiver` subclass whose `glanceAppWidget` is a `NamazWidget()`, with its own provider XML and manifest entry. Glance maps every receiver to the widget class, so the existing `NamazWidget().updateAll(...)` refreshes all three.
- `WidgetContent` gains a `detail: String`, built in `widgetContent(...)` next to `status`.
- `namaz_widget_info.xml` adds `minResizeWidth="110dp"` and `minResizeHeight="40dp"`. The default size stays 4×1.
- No change to refresh timing, actions, the tile, the notification or any namaz logic.

## Approaches considered

- **One responsive widget, three picker entries** (chosen after the device check): it adapts where the launcher resizes, and can still be placed at each size where it can't.
- One responsive widget, one picker entry (first choice): Xiaomi/MIUI owners would only ever get 4×1.
- Separate widgets with separate layouts per size: duplicates what the responsive widget already does.
- Tall layout with a "Next: Asr at 3:45 PM" line: it would need an alarm at each prayer time to stay current. The owner decided against it for now.

## Tests

- Size → layout mapping: each breakpoint, plus the narrow-but-tall case.
- `widgetContent` detail line: active session, and idle.
- Manual check on the emulator: resize through all three sizes in light and dark themes, and tap the button at each size.
