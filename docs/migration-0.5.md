# Migrating to Weave 0.5

Most existing calls keep working. This note lists the public API changes recorded for 0.5; some change
what a component draws, and some add optional parameters or new functions.

## What changes on screen

- **Buttons:** presses use the theme's `pressScale` and a tonal wash. Sizes are 32/44/52dp, and only solid
  kinds mute their ground when disabled. Check screenshots and layouts that assumed the old heights.
- **Cards:** use the shared tonal press wash, with press travel capped at 3dp.
- **Groups and `weaveGroup`:** the default separator follows the theme (dividers under Borders), and the divider
  inset defaults to `space4`. A gap group draws separate cards at `space2` apart with full corners. Check rows
  and groups that relied on the old separator or inset.
- **Calendar:** `WeaveCalendarMonth` adds an `enabled` date rule, shows adjacent-month days, keeps a fixed
  six-week height and draws event dots inside the day circle. Check disabled dates and calendar screenshots.
- **Copy button:** `WeaveCopyButton` keeps one width when it flips between its labels.
- **Page dots:** `WeavePageDots` centres its dots.
- **Reorderable list:** scale, shadow and ground settle with the row instead of snapping off, and rows offer
  screen-reader "Move up"/"Move down" actions.
- **Thumbnail card:** pads the caption with the shared card inset and pairs title and meta closely.
- **Highlighted text:** adds a `look` parameter so matches can be marked by weight and ink as well as the
  highlight ground.
- **Section header:** adds `topSpace`, so a header that comes first on a page can drop the space above it.
- **Charts:** `WeaveBarChart` rounds only the top corners, caps bar width, removes the track, uses a solid
  hairline grid and zero baseline, and skips labels that do not fit. `WeaveLineChart` uses a monotone curve on
  the chart line stroke, a solid hairline grid and zero baseline, a wash only for one series, a saveable
  one-time draw-in and same-shape morph, and an end dot that fades and scales in. `WeaveHeatmap` shades any
  positive value in five even steps in both modes, with a short one-time saveable diagonal wave; same-grid
  values morph and a new grid fades through. `WeaveSparkline` draws equal values in the middle on the chart
  line width, with saveable one-time draw-in and same-count morph; it stays decorative unless
  `contentDescription` is given. `WeaveStackedBar` adds a ground gap and
  minimum width per part, morphs parts on matching labels, and uses tabular end-aligned values. Each chart has
  a saveable one-time entrance and adds `contentDescription`.
- **Inline code and Markdown:** `WeaveInlineCode` uses `codeInline`/`codeInlineGround`. `WeaveMarkdown` gets a
  marker column with hanging indent and one nested level, tighter list rhythm and heading spacing, rounded
  inline code on `codeInline`/`codeInlineGround`, fenced code rendered with `WeaveCodeBlock` and its language,
  marked headings, pressed/focused link styles and a precompiled list regex. Check screenshots and text sizes
  around inline code.
- **Code block and link:** `WeaveCodeBlock` without a language is compact with no header or divider, places
  its copy button at the top end clear of the code, animates its copy icon and fades a soft edge on the side
  with more content. `WeaveLink` keeps its visible text aligned with the column while its press wash bleeds
  around it; its touch target stays 48dp.

## New and changed parameters

- `WeaveCalendarMonth(..., enabled: (LocalDate) -> Boolean = { true })`.
- `WeaveHighlightedText(..., look: WeaveHighlightLook = WeaveHighlightLook.Marker)` with `Marker` and
  `WeightAndInk`.
- `WeaveImage(..., tint: Color = Color.Unspecified)`.
- `WeaveMenu(..., anchor: WeaveMenuAnchor = WeaveMenuAnchor.Bounds, alignment: Alignment.Horizontal = Alignment.Start)`
  with `WeaveMenuAnchor.Bounds`, `.Button` and `.FlatIconButton`.
- `WeaveSectionHeader(..., topSpace: Dp = Weave.space.space5)`.
- `WeaveBarChart`, `WeaveHeatmap`, `WeaveLineChart`, `WeaveSparkline` and `WeaveStackedBar` each take
  `contentDescription: String? = null`.
- `WeaveGroup`, `WeaveGroupLayout` and `weaveGroup`: the default `separator` follows the theme and
  `dividerInset` defaults to `space4`.

## Overlays of your own

- `WeaveScrimAndPanel(..., scrimAlpha: (() -> Float)? = null)` lets a dragged sheet dim the scrim with its panel.
- `WeavePopup(..., anchorInset: PaddingValues = PaddingValues(0.dp), popupInset: PaddingValues = PaddingValues(Weave.space.space1), gap: Dp = Weave.space.space1)`
  lines the card up with the anchor's visible edge. Check custom overlays that wrap these primitives against
  Weave's own sheets and menus.

## New functions

- `WeavePageDots(state: PagerState, modifier: Modifier = Modifier)`: the active pill follows the finger.
- Skeleton building blocks: `WeaveSkeletonGroup(modifier, loadingLabel = "Loading", content)`,
  `WeaveSkeletonRow(modifier, index = 0, leading = true, twoLine = true, detail = false)`,
  `WeaveSkeletonText(modifier, lines = 3)` and
  `WeaveSkeletonHeader(modifier, cover = true, leading = true, stats = 2, actions = 2, avatarSize = Weave.size.avatarLg, meta = false)`.

## What to check

- Run screenshot tests and compare them: buttons, cards, groups, calendar, thumbnail cards, page dots,
  charts, Markdown, code blocks and links all change pixels.
- Check rows and layouts that assumed the old button heights, group separator, divider inset or card spacing.
- Check text sizes and line breaks around inline code and code blocks.
- Check custom overlays that use `WeaveScrimAndPanel` or `WeavePopup` against Weave's own sheets and menus.
- Check any custom handling of loading, search highlighting, chart accessibility or reorder actions against the
  new defaults and screen-reader output.
