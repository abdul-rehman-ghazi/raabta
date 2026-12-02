# Raabta — Responsive Namaz widget

Short design, 2026-12-02. Builds on [the Namaz widget design](2026-11-30-namaz-widget-design.md).

## Intent

The widget can be resized, but it draws the same row at every size, and it can't be made smaller than about 4 cells wide. Owners should be able to pick a size that suits their home screen and see a layout made for it: a compact toggle, today's row, or a roomier card.

## Behaviour

One widget, one entry in the widget picker. Its layout changes with its size:

- **Small (about 2×1):** only the mosque button. The background shows the state (light surface when idle, green and gold during namaz). Tapping it starts or ends namaz, using the same shown-action callback as today. No status text. Its content description is the action label ("Namaz now" / "End namaz now").
- **Medium (4×1):** today's layout, unchanged.
- **Tall (4×2):** a column with the status line on top, then a detail line, then a full-width button.
  - During namaz the detail line is `NamazNoticeText.body(session)`, e.g. "Calls are held until then."
  - When idle the detail line is "Tap Namaz now to hold calls while you pray." *(My wording, so please correct it if needed.)*
  - Tapping the status or detail text opens Raabta, as in the medium layout.

A widget that's narrow but tall (2×2) gets the small layout, centred. Glance picks the largest defined size that fits.

## How

- `NamazWidget` sets `sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, TALL))` and picks the layout from `LocalSize.current`.
- A pure function maps a size to a `WidgetLayout` (`SMALL`, `MEDIUM`, `TALL`) so the breakpoints can be unit-tested. Starting breakpoints: small 110×40 dp, medium 250×40 dp, tall 250×110 dp. These can be tuned on the emulator.
- `WidgetContent` gains a `detail: String`, built in `widgetContent(...)` next to `status`.
- `namaz_widget_info.xml` adds `minResizeWidth="110dp"` and `minResizeHeight="40dp"`. The default size stays 4×1.
- No change to refresh timing, actions, the tile, the notification or any namaz logic.

## Approaches considered

- **One responsive widget** (chosen): a single picker entry that the owner resizes freely.
- Separate widgets per size: several picker entries for what is one feature, and a receiver plus info XML each.
- Tall layout with a "Next: Asr at 3:45 PM" line: it would need an alarm at each prayer time to stay current. The owner decided against it for now.

## Tests

- Size → layout mapping: each breakpoint, plus the narrow-but-tall case.
- `widgetContent` detail line: active session, and idle.
- Manual check on the emulator: resize through all three sizes in light and dark themes, and tap the button at each size.
