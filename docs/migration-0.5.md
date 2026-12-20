# Migrating to Weave 0.5

Most existing calls keep working. This note covers what changes without code edits, what the public API
changed (compared with 0.4), and what to check in your app.

## What changes on screen without code edits

- **Northstar tokens:** type sizes grew and line heights loosened (`display` 30/36, `headline` 24/30,
  `titleSmall` 16/22, `body` and `bodyStrong` 15/22, `callout` 14/20, `label` 14/18, `caption` 12/16,
  `overline` 11/14, `mono` 14/20, `figure` 22/28, `numeral` 40/46); shapes use `control` 12,
  `container` 16, `dialog` 24 and `sheet` 28; `borderStrong` is lighter and `sheetGround`,
  `successSubtle` and `warningSubtle` are added; headers use sentence case. Northstar's motion is quicker
  (`pressScale` 0.97, `bouncy` damping 0.7/stiffness 700). An app with its own theme file keeps its own
  type, shapes, colours and motion; only the component behaviour below applies to it.
- **Press feedback:** every Weave control uses a clipped tonal wash in its content colour, with no travelling
  ripple. Press scales whole controls on `bouncy`, with no edge moving more than 3dp; buttons of every kind
  (including text and danger-text) scale to the theme's `pressScale` (0.97 in Northstar).
- **Motion:** tabs now dissolve the new tab over the held old one with no slide; dialogs settle 0.92 → 1 on
  `gentle` and leave 1 → 0.97 on `enter`; sheets rise on `gentle` and leave 1.3× stiffer (a dragged sheet
  dims the scrim with it); menus grow from their trigger on `gentle` and shrink back on `enter`.
  `fadeThrough`, `sharedAxis` and `numberRoll` start the incoming layer 24ms later and cross near 22%
  (never both above 25% or both below 15%); `sharedAxis` slides 32dp; `numberRoll` travels 40% of the
  digit height with higher places up to 60ms later. `screenPush` slides both opaque screens the full width
  together on the 300ms eased `slow` curve, and Back is its exact reverse. Lists keep plain scrolling.
- **Unread dot:** `WeaveListRow(emphasis = true)` and `WeaveNotificationRow(unread = true)` draw the 6dp
  accent dot at the end of the title's first line, with its 14dp slot reserved for the row's whole life, so
  the title starts in the same place and does not reflow or jump.
- **State pages:** `WeaveEmptyState`, `WeaveErrorState` and `WeaveSuccessState` share one layout centred at
  40% of the free height in a taller container, capped at `contentMaxWidth` with `space8` padding, text at
  most 280dp wide and a 56dp raised tile.
- **Material parts:** the Material 3 pieces Weave uses internally (time picker, text selection) are bridged
  to the theme's colours and typography, so they render in the theme's font.
- **Dark sheets and drawers:** sheets, full-screen sheets and drawers use `WeaveOverlayTier`: in dark modes
  their ground opens one tier lighter (`background` reads `sheetGround`, `surface` reads `surfaceRaised`,
  `surfaceRaised` and `controlGround` read `surfaceOverlay`, `divider` reads `border`). Light modes keep
  the theme's colours.
- **Drag release velocity:** `WeaveMotion.settleVelocity(distance, velocity)` caps the speed a dragged
  control hands to `gentle` when released toward its target, so the critically damped spring settles without
  crossing it. Use it when wiring a draggable that settles on `gentle`; `distance` is target minus current
  value and `velocity` is in the same unit per second.

## What 0.5 changes in components (`@WeaveChanged`)

- **Buttons:** presses use the theme's `pressScale` and a tonal wash. Sizes are 32/44/52dp, and only solid
  kinds mute their ground when disabled. Check screenshots and layouts that assumed the old heights.
- **Cards and thumbnails:** use the shared tonal press wash, with press travel capped at 3dp; thumbnails pad
  the caption with the shared card inset and pair title and meta closely.
- **Groups and `weaveGroup`:** the default separator follows the theme (dividers under Borders, gaps
  otherwise). `dividerInset` now defaults to `Dp.Unspecified`: each divider starts at the text start of the row
  below it (past that row's leading icon, avatar or checkbox, `space4` when it has none), so a mixed group follows
  each row in turn. Pass a value to force one start. A gap group draws separate cards at `space2` apart with full
  corners.
- **Section header and lazy sections:** `WeaveSectionHeader` and `weaveSection` take `topSpace`
  (default `space5`); pass `Weave.space.space0` when the header is the first thing on a page or in a sheet.
- **Skeletons:** `WeaveSkeletonGroup`, `WeaveSkeletonRow`, `WeaveSkeletonText`, `WeaveSkeletonSectionHeader`
  and `WeaveSkeletonHeader` are new building blocks with one shared sweep; `WeaveListRow` subtitle rows are 64dp tall.
- **Calendar:** `WeaveCalendarMonth` adds an `enabled` date rule, shows adjacent-month days, keeps a fixed
  six-week height and draws event dots inside the day circle. Check disabled dates and calendar screenshots.
- **Copy button:** `WeaveCopyButton` keeps one width when it flips between its labels.
- **Page dots:** `WeavePageDots` centres its dots.
- **Reorderable list:** scale, shadow and ground settle with the row instead of snapping off, and rows offer
  screen-reader "Move up"/"Move down" actions.
- **Highlighted text:** adds a `look` parameter so matches can be marked by weight and ink as well as the
  highlight ground; the default remains `Marker`.
- **List row highlight:** `WeaveListRow(..., highlight = query)` marks the query's matches in the title and subtitle
  as in `WeaveHighlightedText`; leave it null for no change.
- **Charts:** `WeaveBarChart` rounds only the top corners, caps bar width, removes the track, uses a solid
  hairline grid and zero baseline, and skips labels that do not fit. `WeaveLineChart` uses a monotone curve
  on the chart line stroke, a solid hairline grid and zero baseline, a wash only for one series, a saveable
  one-time draw-in and same-shape morph, and an end dot that fades and scales in. `WeaveHeatmap` shades any
  positive value in five even steps in both modes, with a short one-time saveable diagonal wave; same-grid
  values morph and a new grid fades through. `WeaveSparkline` draws equal values in the middle on the chart
  line width, with saveable one-time draw-in and same-count morph; it stays decorative unless
  `contentDescription` is given. `WeaveStackedBar` adds a ground gap and minimum width per part, morphs parts
  on matching labels, and uses tabular end-aligned values. Each chart has a saveable one-time entrance and
  adds `contentDescription`.
- **Inline code and Markdown:** `WeaveInlineCode` uses `codeInline`/`codeInlineGround`. `WeaveMarkdown`
  gets a marker column with hanging indent and one nested level, tighter list rhythm and heading spacing,
  rounded inline code on `codeInline`/`codeInlineGround`, fenced code rendered with `WeaveCodeBlock` and
  its language, marked headings, links underlined in the accent colour with the highlight ground while
  hovered, focused or pressed, and a precompiled list regex. Check screenshots and text sizes around inline
  code.
- **Code block and link:** `WeaveCodeBlock` without a language is compact with no header or divider, places
  its copy button at the top end clear of the code, animates its copy icon and fades a soft edge on the side
  with more content. `WeaveLink` keeps its visible text aligned with the column while its press wash bleeds
  around it; its touch target stays 48dp.

## Public API changes from 0.4

Compared with the 0.4 ABI dumps (`0a149d57`), no public API was removed or renamed in 0.5; every change is
an addition or a new optional parameter. Source calls keep compiling. The old ABI lines that disappear from the
dumps are the 0.4 compiled signatures of the same functions, now replaced by signatures that include the new
optional parameters (Kotlin's mangled names change with value-class parameters), so an app compiled against 0.4
must be rebuilt against 0.5. `templates`, `testing` and `themes/northstar` ABI dumps are unchanged.

### New functions, types and properties

- Foundation: `WeaveOverlayTier`, `WeaveOverlayEdgesKt.weaveMovingTopCorners`,
  `Modifier.weavePressScale`, `WeaveMotion.calmFade()`, `WeaveMotion.settleVelocity(distance, velocity)`,
  `WeaveMotion.awaitDismissRefusal(stillUnchanged)` (waits the theme's instant for an overlay owner to answer a
  dismissal request before treating it as refused; shared by `WeaveSheet` and `WeaveDrawer`),
  `WeaveOpacity.spinnerMin`, `WeaveStroke.tick`, `WeaveSize.rowTwoLine`, `WeaveSize.stateTextMaxWidth`,
  `WeaveTextStartLine` and `WeaveGroupItemLayout`.
- Components: `WeaveHighlightLook`, `WeaveMenuAnchor`, `WeaveSkeletonGroup`, `WeaveSkeletonHeader`,
  `WeaveSkeletonRow`, `WeaveSkeletonText` and `WeaveSkeletonSectionHeader`.
- Components-extended: the `WeavePageDots(state: PagerState, modifier)` overload.
- Components-data: none beyond the new chart parameters below.

### New and changed parameters

- `WeaveCalendarMonth(..., enabled: (LocalDate) -> Boolean = { true })`.
- `WeaveErrorState(..., tone: WeaveTone = WeaveTone.Neutral)` (ABI change; default keeps existing calls).
- `WeaveHighlightedText(..., look: WeaveHighlightLook = WeaveHighlightLook.Marker)`.
- `WeaveListRow(..., highlight: String? = null)` (ABI change; default keeps existing calls).
- `WeaveImage(..., tint: Color = Color.Unspecified)`.
- `WeaveMenu(..., anchor: WeaveMenuAnchor = WeaveMenuAnchor.Bounds, alignment: Alignment.Horizontal = Alignment.Start)`
  with `WeaveMenuAnchor.Bounds`, `.Button` and `.FlatIconButton`.
- `WeaveSectionHeader(..., topSpace: Dp = Weave.space.space5)` and `weaveSection(..., topSpace: Dp = Dp.Unspecified)`
  (resolved to `space5`; pass `space0` for a first header).
- `WeaveGroup`, `WeaveGroupLayout` and `weaveGroup`: the default `separator` follows the theme and
  `dividerInset` defaults to `Dp.Unspecified` (automatic text-start alignment).
- `WeaveScrimAndPanel(..., scrimAlpha: (() -> Float)? = null)`.
- `WeavePopup(..., anchorInset: PaddingValues = PaddingValues(0.dp), popupInset: PaddingValues = PaddingValues(Weave.space.space1), gap: Dp = Weave.space.space1)`.
- `WeaveBarChart`, `WeaveHeatmap`, `WeaveLineChart`, `WeaveSparkline` and `WeaveStackedBar` each take
  `contentDescription: String? = null`.
- `WeaveErrorState`, `WeaveHighlightedText`, `WeaveImage`, `WeaveMenu`, `WeaveSectionHeader`,
  `weaveSection`, `WeaveScrimAndPanel`, `WeavePopup`, `WeaveCalendarMonth`, `WeaveBarChart`,
  `WeaveHeatmap`, `WeaveLineChart`, `WeaveSparkline` and `WeaveStackedBar` changed their compiled
  ABI signatures (the old signatures above in the 0.4 dump are replaced by the same functions with the new
  optional parameters).

### Changed data-class shapes (binary ABI)

- `WeaveOpacity` gained `spinnerMin`; `WeaveSize` gained `rowTwoLine` and `stateTextMaxWidth`. Their
  generated `componentN`, constructors and `copy` functions changed arity; source calls that use named or
  default arguments still compile, but code compiled against 0.4 must be rebuilt.

### Added types and overloads in the ABI

- `WeaveTextStartLine` (foundation): the vertical alignment line where a row's text starts; a row provides it, and a
  group reads it while laying out the divider above the row.
- `WeaveGroupItemLayout(showDivider, modifier, dividerInset, content)` (foundation): the shared item layout that places
  a group's divider from the row's line.
- `WeaveSkeletonSectionHeader(modifier, topSpace)` (components): the loading shape of `WeaveSectionHeader`, sharing
  its insets.
- The `WeavePageDots(state: PagerState, modifier: Modifier)` overload in components-extended.

## What to check

- Run screenshot tests and compare them: buttons, cards, groups, calendar, thumbnail cards, page dots,
  charts, Markdown, code blocks and links all change pixels; Northstar type and shape sizes also change
  layout heights and line breaks.
- Check full-width actions: the main action of a template is `WeaveButtonSize.Large` (52dp), and stacked
  full-width actions share its height.
- Check layouts that assumed the old button heights, group separator, divider inset or card spacing. Groups
  with leading icons/avatars no longer need a manual `dividerInset`; remove forced insets unless you want a
  specific start. Each divider follows the row below it, so a mixed group's dividers start at different insets.
- `WeaveDetailScreen` still hands `content` items the full width, so existing apps do not change. Give every item
  that shows content `Modifier.padding(horizontal = Weave.space.screenGutter)`: card and group edges sit on the
  gutter, a section header above a card lines up with the text inside the card (gutter + `space4`), a header above
  prose sits on the gutter with the prose, and only full-bleed media takes the full width.
- Check text sizes and line breaks around inline code and code blocks, unread rows, and state pages.
- Check custom overlays that use `WeaveScrimAndPanel` or `WeavePopup` against Weave's own sheets and menus.
- Check any custom handling of loading, search highlighting, chart accessibility or reorder actions against
  the new defaults and screen-reader output.
