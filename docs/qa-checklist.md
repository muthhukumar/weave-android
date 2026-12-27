# Weave — Adversarial UI QA Checklist

**Mindset:** Test like a critical user trying to break the app. Always run on
`./gradlew :catalog:installRelease` (never debug). Verify every item across **Northstar**,
in both **Light and Dark modes**, and at **Font Scale 1.0 and 2.0**.

## 1. Washes, Presses & Borders (Most-Seen Details)
- [ ] Every clickable component shows **at most one** tonal press wash—never a travelling ripple or double wash.
- [ ] Wash pixels stay **strictly** inside the component's exact corner radius and size (no square
      corners on pills/circles/rounded cards); a quick tap still shows the wash before it fades.
- [ ] Wash color matches the component's content/ink color at the theme's pressed opacity and is legible in both light & dark mode.
- [ ] Haptics follow the Weave haptic grammar: one per change, none on a tap that changes nothing, none on rows,
      buttons, Back or cancel, and none at all with `hapticsEnabled = false`.
- [ ] **No wash** on `WeaveSwitch`, `WeaveCheckbox`, `WeaveChip`, `WeaveSegmented`, `WeaveTabs`, `WeaveNavBar`,
      `WeaveNavRail`, `WeaveDayPicker`, `WeaveSwatchPicker` and calendar/day cells; segmented, tab and nav cells scale
      only their icon and label (0.94).
- [ ] Pressing a button scales the **whole control**—ground, border, wash, shadow, text and icons together
      on the bouncy spring—and springs back without moving an edge more than 3dp (6dp across a control). Buttons of
      every kind use the theme's `pressScale` (0.97 in Northstar); icon buttons and icon toggles use 0.88, FABs and the
      composer action 0.90, chips and saved-view chips 0.94, stepper buttons and code-copy buttons 0.88, cards and
      thumbnails 0.98, and list rows stay wash-only. Icon buttons are flat by default unless `ground = true`.
- [ ] Inputs (`WeaveTextField`, `WeaveSearchField`, `WeaveDropdownField`, `WeaveComposer`) show **one** clean border
      that smoothly transitions to `focusRing` on focus—never two overlapping borders.
- [ ] Dialogs, cards, and grouped rows have clean, uniform borders with no corner clipping artifacts; on a
      Borders theme the default divider group draws one outline with hairline dividers aligned to the rows' text
      start, and an explicit gap draws separate full-corner cards `space2` apart with one outline each.

## 2. Light & Dark Mode Harmony
- [ ] Adjacent surfaces (`background` vs `surface` vs `surfaceRaised` vs `controlGround`) are
      clearly distinguishable in **both** light and dark modes (no flat blobs in light mode).
- [ ] `WeaveSkeleton` shimmer is clearly visible in both light and dark modes; under Reduce Motion it is a plain
      fill, covered content cannot be tapped or reached by a screen reader, and "Loading" is announced once.
- [ ] Sheets, full-screen sheets and drawers use the dark-mode overlay tier: sheet rows, raised blocks and dividers
      step through `sheetGround`, `surfaceRaised`, `surfaceOverlay` and `border` without collapsing into one ground.
- [ ] Settings sheets, option lists, and cards maintain identical visual separation in light & dark.

## 3. Motion, Scrolling & Navigation
- [ ] List scrolling is plain, native, and 60fps smooth—zero scroll-triggered item animations.
- [ ] Screen push slides both opaque screens the full width together on one eased curve (the child in from the
      end edge, the parent out past the start edge), and Back is its exact reverse: no fade, no scale, no zoom,
      no blink, no flash of empty background. Predictive back previews the same full-width slide under the finger.
      Bottom-nav tabs dissolve with no slide.
- [ ] The nav bar's pill is in place on the first frame after coming back from a screen, and glides only when the
      destination changes.
- [ ] Dialogs, sheets, menus and pickers **close** as smoothly as they open (no frame where they vanish), and a tap
      on a panel's own padding does not dismiss it. A sheet rises on `gentle` and leaves 1.3× stiffer; a dragged sheet
      dims the scrim with it and lifts the scrim below its smallest stop. A dialog enters 0.92 → 1 on `gentle` and
      leaves 1 → 0.97 on `enter`; a menu grows from its trigger origin on `gentle` and shrinks back on `enter`.
- [ ] Swapping content via `fadeThrough`, `sharedAxis` or `numberRoll` starts the incoming layer 24 ms after the swap
      starts; the fades cross near 22% and are never both above 25% or both below 15%. `sharedAxis` slides 32dp;
      `numberRoll` travels 40% of the digit height with higher places starting up to 60 ms later.
- [ ] The sidebar drawer slides from the start edge and pushes the screen under the scrim; dragging moves panel and
      scrim with release velocity. The next snackbar arrives 24 ms later and rises 16dp; swiping it away slides on `gentle`.
- [ ] `WeaveFullScreenSheet`: X closes it, the focused field stays above the keyboard, menus and pickers open over it.
      On an Expanded window it is a centred dialog panel and scales/fades like a dialog.
- [ ] Navigating into a detail screen and pressing Back **restores the exact previous scroll
      position**.
- [ ] Rapidly tapping chips, tabs, or segmented controls never leaves two items highlighted at once.
- [ ] Switching calendar dates or theme modes produces zero white/dark flashes.
- [ ] Overlays (`WeaveMenu`, `WeaveSheet`, `WeaveDialog`, `WeaveTooltip`) open smoothly from their
      origin without clipping mid-animation; menu item backgrounds match the menu surface.
- [ ] Reduce Motion ON: spatial movement snaps cleanly, effects and transitions become a short fade, loops hold
      still, press scale is 1 (only the wash fades), charts show their settled state, spinners fade between
      `spinnerMin` and full instead of rotating, the drawer snaps to place and fades its panel, and `countdown` keeps
      running in real time.

## 4. Layout Rhythm & Edge Cases
- [ ] Horizontal screen gutters and vertical section/item spacing are uniform across all screens.
- [ ] Rows of a group share their insets and height, with or without a switch or slider.
- [ ] Screens and templates use one `screenGutter`; a first section header has no top space, later headers keep
      `space5` above; a full-width main action uses `WeaveButtonSize.Large`; each group divider starts at the text of
      the row below it (past that row's leading icon or avatar, `space4` when it has none), including in a mixed group.
- [ ] Long text truncates or wraps gracefully at Font Scale 2.0 without overlapping icons or badges.
- [ ] FAB clears snackbars; snackbars and bottom sheets clear system gesture navigation bars.

## 5. States, Content & Data
- [ ] Empty, error and success states share one anatomy: capped at `contentMaxWidth` with `space8` padding, text at
      most 280dp wide, a 56dp raised tile with a 24dp icon or illustration, and a start at 40% of free height on a
      tall container.
- [ ] Calendar: today has a 2dp `borderStrong` ring, selected has an `accent` fill with `onAccent` ink, marked days
      show a dot inside the day circle, neighbouring-month days are muted and unselectable, and every month holds six
      weeks without changing height. Day numbers stay centred with and without a dot.
- [ ] Unread dots sit at the end of the title's first line with their space reserved, so the title does not shift;
      notification leading icons align to the title's first line.
- [ ] Charts announce one generated summary through a screen reader (Sparkline stays hidden unless described), draw in
      once per appearance, morph same-shape data on `gentle`, fade through other changes, show five Heatmap steps,
      and give LineChart no overshoot.
- [ ] Markdown and code blocks: markers hang cleanly, nested lists stay one level, inline code uses the code roles,
      a compact code block without a language has no header, long code scrolls with an edge fade on the overflowing
      side, and links show their highlight while focused, hovered or pressed.
