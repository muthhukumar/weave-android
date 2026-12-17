# Weave — Design System Specification (v2)

Weave is the shared Jetpack Compose design system for every Android app in `~/workspace/apps`.
One component library; each app brings its own theme. Named after the Weave in *Shadow Slave*:
one underlying fabric, many different forms woven from it.

## Goals

1. **One component set, many looks.** Weave ships one theme, Northstar; an app with another look brings its own
   (`newTheme`) and renders the same components; only the theme and Theme DNA differ.
2. **A foundation for future apps.** Starting a new app means: take Northstar or make a theme in the app, depend on Weave,
   and build screens from Weave components and recipes.
3. **Safe for any model.** Smaller models will build apps and add components. Deterministic build
   checks enforce token usage, architecture, and motion discipline—without forcing mechanical
   over-animation.
4. **Grows without breaking.** New tokens use derivations; new components derive defaults from
   tokens; specialized components live in opt-in modules.
5. **Visual harmony first.** Consistent spacing, ripples, borders, light/dark surface separation,
   and calm motion take priority over component count.

## Non-goals

- Not a recreation of Material 3. Material 3 is used internally as plumbing (text selection, ripple
  engine, date/time picker internals) and bridged to `WeaveTheme`; apps never call M3 directly.
- Not every app-specific widget. Single-app components stay in that app until a second app needs them.
- No View-system (XML) support.

## Architecture & Modules

```text
weave/
├── build-logic/          convention plugins, token codegen + validator, generators
├── tokens/               <theme>.tokens.json per theme + JSON schema (source of truth)
├── foundation/           tokens, WeaveTheme, Layer 0 primitives, motion physics, haptics, icons
├── components/           Tier 1 CORE (~25 everyday components) + packages lintPublish
├── components-extended/  Tier 2 opt-in widgets (pickers, accordion, stepper, composer, gestures)
├── components-data/      Tier 3 opt-in content & data viz (charts, calendar, markdown, code)
├── templates/            Tier 4 opt-in screen templates (slot-based screens); their recipes live in catalog/
├── lint/                 Android Lint checks for consuming apps
├── testing/              Roborazzi screenshot harness + theme matrix
├── themes/northstar/     generated tokens + fonts + icons (the one theme Weave ships)
├── catalog/              Android app showing every component, motion, and pattern in Northstar's modes
├── version-catalog/      publishes gradle/libs.versions.toml as weave-catalog
└── docs/                 generated component index + hand-written guides and recipes
```

**Dependency direction:**
- `themes/* → foundation`
- `components → foundation` (and `lintPublish(project(":lint"))`)
- `components-extended → components`
- `components-data → components, components-extended` (one way: `components-extended` never uses `components-data`)
- `templates → components, components-extended, components-data`; nothing in the library uses `templates`
- Components **never** depend on a theme. Apps depend on `components` (+ optional `extended`/`data`)
  and exactly one theme: `themes/northstar`, or a theme module of their own. A set of `:components` behavioural tests
  also renders a small test-only fixture theme with a different palette and Theme DNA, so those components do not
  assume Northstar.

## Layer 0 — Core Primitives (Mandatory Foundation)

No component in `components*` may call raw `.clickable()`, `.selectable()`, `.toggleable()`,
`.border()`, or `.background()` directly. All components build on Layer 0 primitives in `foundation`:

1. **`WeaveSurface`**:
   - Owns ground color, shape, clipping, elevation model (per Theme DNA: hairline borders, tonal
     layers, or shadows), and a **single animated border layer** (resting vs. focused/selected
     smoothly interpolate—never stack two borders).
   - While a keyboard focuses the source of the surface's action, that one border becomes a `stroke.focus`
     ring in `colors.focusRing` (it grows, it never adds a second line and takes no layout space); while a
     pointer hovers it, the content colour tints the ground at `opacity.hover`. Both are read while drawing, so
     neither recomposes the content, and a surface with no action collects nothing.
   - Provides `LocalContentColor` and `ProvideTextStyle` automatically so child text/icons inherit
     the right ink color.
2. **`WeaveInteractive`** (press & indication contract):
   - **`PressScale`**: scales the surface container subtly on press while keeping inner text/icons
     crisp and un-shrunk; clips a single tonal ripple strictly to the surface shape in the
     surface's content color.
   - **`TonalRipple`**: shape-clipped ripple with no scale (list rows, icon buttons, menu items).
   - **`NoRipple`**: no ripple and no scale, for controls with dedicated state motion (switches,
     checkboxes, segmented controls, chips, tabs, nav items, calendar cells).
   - Actions: `Click(onClick, role, label, onLongClick, onDoubleClick)` (a secondary click is the long press, never
     also a click), `Toggle`, `TriState`, `Select(selected, onClick, role)` with a `Role` or a `WeaveSelectRole`
     (`Radio`, `Tab`, `Option`), and `Expand` (button semantics plus expand/collapse).
   - `weaveInteractive(action, source, enabled, focusShape)` is the only place taps are made. A node that is not a
     `WeaveSurface` (a segment, a tab) passes `focusShape` and draws the ring and the hover layer itself; where a
     `WeaveSurface` shares the source, that surface draws them. Nothing ever shows two rings or two hover layers.
   - `PressScale` is for padded controls (buttons, icon buttons, FABs); cards and thumbnails use
     `TonalRipple`. The shadow lives on the same layer as the ground, so it shrinks with it.
   - Single-owner selection transitions (`WeaveSelection`): on one `Weave.motion.color()` progress the
     previous item clears over p ∈ [0, 0.4] and the new one lights over p ∈ [0.35, 1], so two items never
     look selected at once; rapid switches continue from what is on screen.
3. **`WeaveGroupScope` (`LocalGroupPosition`)**:
   - Standardizes grouped cards/rows (top, middle, bottom, single) so outer corners clip once,
     inner corners stay square, and divider rhythm stays uniform across all screens.
   - `WeaveGroupLayout { item { … } }`; dividers are full width unless `dividerInset` is given.
   - **Row harmony:** every row of a group has the same start and end inset, and the same height for the same
     content, whatever sits in its slots (a switch does not make its row taller; its track ends on the inset). A
     full-width control under a title (a slider) goes in `WeaveListRow(control = …)`, which spaces it; never
     pad one by hand.
4. **`WeaveScreens`**:
   - Standard screen stack using `screenPush` transitions (`crossDissolve` when the root changes,
     `WeaveScreensState.reset`). Preserves scroll position and UI state on
     back navigation by default (`keepState = true`, opt-out per screen).
   - Stays a Tier 1 component in `:components`. `rememberWeaveScreensState(root, saver)` keeps the stack
     across rotation when routes are Bundle-safe or a `saver` is given; otherwise it never crashes, the
     stack resets to the root and a warning is logged.

5. **Accessibility modifiers** (`WeaveA11y.kt`): `Modifier.weaveHeading()`, `weaveLiveRegion(assertive)`,
   `weaveStateDescription(text)`, `weaveHidden(hidden)` and `weaveA11yActions(list)` (which adds to the
   actions the node already has). Every gesture-only action gets one; headings and live regions are never
   written as raw `semantics { }` in a component.

Exact signatures and the rationale: `docs/layer0-blueprint.md`. `WeaveText`/`WeaveIcon` default to
`Weave.contentColor` / `Weave.textStyle` (`LocalWeaveContentColor`, `LocalWeaveTextStyle`) and animate to them
once; colours a parent already drives frame by frame (`WeaveSelection`, the theme cross-fade) are marked with
`LocalWeaveColorDriven` and followed exactly. Lifts: `None`, `Raised` (cards), `Overlay` (menus, dialogs,
sheets), `Floating` (FAB: shadow only), `Dragging` (something picked up: Borders a hairline `borderStrong`, Tonal a
hairline `border` over `surfaceOverlay`, Shadows the larger shadow). `WeaveRadioList` is its own group; don't wrap it in `WeaveGroup`.

## Tokens & Theme DNA

Source of truth: `tokens/<theme>.tokens.json` (flat JSON). Generated into `build/` on every build.

### Semantic Tokens
- **Grounds:** `background`, `surface`, `surfaceRaised`, `surfaceOverlay`, `controlGround`, `sheetGround`, `scrim`
  (`sheetGround` is optional and derived from `background`: the ground of sheets, under their grouped
  `surface` rows; a theme may set it explicitly.)
- **Lines:** `divider`, `border`, `borderStrong`
- **Content:** `text`, `textSecondary`, `textTertiary`, `textDisabled`
- **Brand & Action:** `brand`, `primary`, `onPrimary`, `accent`, `accentSubtle`, `onAccent`, `accentText`,
  `navSelected`, `onNavSelected`
- **Status:** `danger`, `dangerSubtle`, `dangerText`, `onDanger`, `success`, `successSubtle`, `successText`,
  `warning`, `warningSubtle`, `warningText`, `info`, `infoSubtle`, `infoText` (`*Text` is status ink that reads
  on its own tinted ground and on every surface)
- **Code, charts & trends:** `highlight`, `chartGrid`, `chartAxis`, `codeInline`, `codeInlineGround`,
  `diffAddedGround`, `diffRemovedGround`, `syntaxKeyword`, `syntaxString`, `syntaxNumber`, `syntaxComment`,
  `syntaxType`, `syntaxFunction`, `trendUp`, `trendDown`
- **Interaction & Categorical:** `focusRing`, `selection`, `palette[8]`
- **Loading:** `skeleton` (optional; derived as 17% `text` over `surface`; validated against `background` and
  `surface`; `WeaveSkeleton` fills with it)
- **Typography:** `display`, `headline`, `title`, `titleSmall`, `body`, `bodyStrong`, `prose`,
  `callout`, `label`, `caption`, `overline`, `mono`, `code`, `numeral`, `figure`
- **Shapes:** `control`, `button`, `container`, `sheet`, `dialog`, `pill`, `indicator`, `round`
- **Spacing & Size:** 4dp scale `space0..space18`; semantic `screenGutter`, `sectionGap`, `rowGap`,
  `sheetInset`, `cardInset`; `touchMin` (≥ 48dp), `rowHeight`, `icon` (xs–xl), `avatar` (xs–xl), `control`
  (sm/md/lg) and the layout widths (rail, panes, dialog, sheet, drawer…).
- **Icons:** 140 roles via `Weave.icons.<role>` (Lucide default; themes may override): 135 outline roles and
  5 filled variants (`heartFilled`, `starFilled`, `bookmarkFilled`, `thumbsUpFilled`, `thumbsDownFilled`) that fall back
  to the outline drawing when a theme's own set omits them.

### Shared Token Groups
The same in every theme, defined in Kotlin, not in the JSON. Component code never writes these values as literals.
- **`Weave.metrics`:** gesture thresholds, fractions and ratios (sheet height, swipe threshold, carousel scale…)
- **`Weave.opacity`:** `hover`, `focus`, `pressed`, `dragged`, `dimmed`, `track`, `tileGround`,
  `skeletonHighlightLight`/`Dark`, `thinkingMin`
- **`Weave.stroke`:** `hairline` (one pixel at any density), `emphasis`, `focus`, `chartLine`, `icon`
- **`Weave.timing`:** reading pauses in milliseconds (snackbar, "Copied", tooltip, undo, search debounce…)
- **`WeaveZ`:** drawing order inside one layout: `content`, `raised`, `sticky`, `inlineOverlay`, `dragging`

### The Window (`Weave.window`)
`WeaveTheme` provides one `WeaveWindow` for the whole screen, from `LocalWindowInfo.containerSize` and the input at the
root, so components never read `LocalConfiguration` widths or listen for pointer events themselves:
- `width: WeaveWidthClass`: `Compact` < 600dp, `Medium` 600–839dp, `Expanded` ≥ 840dp.
- `height: WeaveHeightClass`: `Compact` < 480dp, `Medium` 480–899dp, `Expanded` ≥ 900dp.
- `widthDp` / `heightDp`: the window in dp, never rounded up (599.6dp is `Compact`).
- `pointer`: true after a mouse, a trackpad or a hovering stylus, false after a finger; a stylus that touches the
  screen leaves it as it is.
- `keyboard`: a hardware keyboard is attached (`Configuration.keyboard != KEYBOARD_NOKEYS` and not hidden).
- A nested theme adds nothing, so content in a dialog or popup keeps the screen's window; `WeavePreview(window = …)`
  forces one.
- `Modifier.weaveContentWidth(max = Weave.size.contentMaxWidth)` fills the width it is given up to 640dp and centres
  its content; it is `@Composable` because its default comes from the theme.

### Shared State, Formatting & Models (`foundation`)
- **`WeaveFormat`:** the only way Weave prints amounts, numbers, percentages, file sizes, durations, dates and times.
  Minus is U+2212; amounts round half up; compact rupees use K, L, Cr, everything else K, M, B.
- **`WeaveSelectionState`:** multi-select mode. **`WeaveScrollBehavior`:** what the content's scroll does to bars:
  a large title collapses before the content moves and expands only at the top; a hiding bar floats and takes no scroll;
  both settle when the finger leaves, never under a resting finger.
- **Overlays:** `WeaveOverlayWindow` + `WeaveScrimAndPanel` for anything modal, `WeavePopup` + `WeavePopupPanel` for anything
  anchored. Never a bare `Dialog` or `Popup`. A panel without a scrim sits in the app's own layout with
  `rememberWeaveOverlayTransition`, never in a window (a window takes every touch). `rememberWhileOpen` keeps the item on screen
  while its overlay closes. `WeaveOverlayTransition.progress` is read only in layout or draw.
- **`WeaveBasicField`:** the only text field core; every Weave field draws itself in its `decoration`. Label and helper are the
  hint and the error is the error, so a screen reader always hears the typed text too.
- **Models:** `WeaveStatus` (label, icon, tone), `WeaveLoadState`, `WeaveDateRange`, `WeaveBadgeValue`, `WeaveIconAction`,
  `WeaveSortDirection`.

### Theme DNA (Visual Personality Flags)
Allows themes (Northstar, an app's own) to look genuinely distinct without component
forks:
- `elevation`: `borders` | `tonal` | `shadows`
- `density`: `comfortable` | `compact`
- `headerCase`: `upper` | `sentence`
- `navLabels`: `always` | `selectedOnly` | `none`
- `icons`: `default` | `custom`

### Token Validator Rules (Build-Time Errors)
- Text contrast ≥ 4.5:1 on grounds; `on*` on fills ≥ 4.5:1; controls/status/`borderStrong` ≥ 3:1.
- **Adjacent-surface separation (Light & Dark):** `surface` vs. `background`, `surfaceRaised` vs.
  `surface`, `skeleton` vs. `surface`, `sheetGround` vs. `surface`, and `controlGround` vs.
  `background`, `surface` and `sheetGround` must meet minimum luminance delta (or have a visible
  border under `elevation = borders`) in **every** mode so light mode never collapses into a flat
  blob, skeletons never vanish, and grouped rows and segmented tracks always show on sheets.
- `touchMin` ≥ 48dp; `rowHeight` ≥ `touchMin`; `instant` fade ≥ 60ms.

## Motion (Closed Physics Vocabulary)

Weave owns all animation timing via `Weave.motion.*`. No raw `tween`, `spring`, `keyframes`,
easings, or millisecond literals outside `foundation`.

**Philosophy:**
- **Structural transitions** (screens, sheets, dialogs, popovers, accordions, loading $\rightarrow$
  content) always animate through Weave transitions.
- **Scrolling** is always native, plain smooth scrolling—no fancy scroll-triggered item animations.
- **Micro-states** (presses, toggles, selection, borders) are owned internally by Weave components.
- **No exit curves:** leaving/reverting uses `enter` or `gentle` settling; large surfaces leave a little quicker than they came.
- **Reduce Motion:** handled centrally in `WeaveTheme`—spatial springs snap (zero travel), effects
  springs and every enter/exit/swap become a calm `instant` fade (≥ 60ms, never a 0 ms cut), and loops
  hold still at their start value.
- **Lists:** `Modifier.animateWeaveItem` is opt-in, only for lists whose items are inserted, removed or
  reordered on screen; it is never required, and nothing animates during normal scrolling.

- **Speed follows what moves:** the smaller and the more often used, the quicker. Nothing routine makes the user wait.
  Themes keep a character of their own, inside the same band (a test holds every theme to it). Times are to 95%:

  | Moves | Spring | Settles |
  |---|---|---|
  | Small, frequent controls: switch, checkbox, chip, search pill, segmented, tab and nav pills | `snappy` | 100–160 ms |
  | Screens, sheets, dialogs, menus, accordions, drawers, list reorder | `gentle` | 180–240 ms in; surfaces leave 1.3× stiffer |
  | Opacity and colour: scrims, revealed text, tab switch, selection | `enter`, `color` (damping 1.0) | 80–150 ms |
  | A pushed screen turning opaque, swapped content leaving | `enter` × 2.4 | ~75 ms |
  | Rare hero moment: the circular theme reveal, nothing else | `themeReveal` | ~300 ms |

  `tween` exists only for reduce-motion fades, the endless loops and `countdown`.

### Which Transition (Context Matrix)

Motion says where the user is going. Pick by the relationship, never by taste:

| Going… | Transition | Feel | Component |
|---|---|---|---|
| Peer ↔ peer (bottom-nav tabs) | `tabSwitch` | Dissolve over the held, opaque old tab. No slide, no flash | `WeaveTabScreens` |
| Parent → child, and back | `screenPush(forward)` | Subtle shared X: the child comes in over the still parent by 28 dp + fade; back is the exact reverse. No scale | `WeaveScreens` |
| Parent → modal task | `modalSheet` | Rises from the bottom edge over a dimming scrim, drops back down | `WeaveSheet`, `WeaveFullScreenSheet` |
| Step → step in one container | `sharedAxis(axis, forward)` | Directional X: onboarding, sheet drill-in, months | `WeaveSheetPages` (the sheet's title changes on the same beat; its back button and system Back both go one page back), `WeaveCalendarMonth` |
| Trigger → contextual surface | `popover(origin)` | Grows out of its trigger and back into it | `WeaveMenu`, `WeaveTooltip` |
| In-place expand | `snappy` width + `enter` fade | One pill grows around its pinned icon | `WeaveSearchField(collapsible)` |
| Interruption | `dialog` | Centred: 0.96 → 1 + fade in; 1 → 0.97 + fade out | `WeaveDialog`, pickers |
| Root reset, context jump | `crossDissolve` | Pure dissolve, zero movement | `WeaveScreensState.reset` |
| Card → its detail, same container | `sharedBounds` | The card itself grows into the detail; its content cross-fades | `SharedTransitionLayout` |
| Face ↔ face of one card | `flip` | Turns over on its vertical axis | flashcards |
| Side drawer | `gentle` | Slides from the start edge under a scrim | `WeaveDrawer` |

To tune the screen push, change `SCREEN_TRAVEL_DP` (24–32) in `WeaveMotion.kt`; to swap it, change the one
function `screenPush`. Under reduce motion every row above is a short fade with zero travel.

### Closed Vocabulary (in `foundation`, values tuned per theme)

| Kind | Name | Physics & Purpose |
|---|---|---|
| Spatial Spring | `snappy` | Small, frequent controls: switches, press scale, the search pill, segmented, tab and nav pills |
| Spatial Spring | `gentle` | Layout changes and large surfaces: screens, sheets, dialogs, accordions, drawers, list reorder |
| Spatial Spring | `themeReveal` | The circle that uncovers a new theme, and only that |
| Effects Spring | `enter` | Zero-overshoot opacity/reveal for arriving & departing overlays (damping 1.0; theme tunes stiffness only) |
| Effects Spring | `color` | Zero-overshoot color, border, and theme cross-fades (damping 1.0; theme tunes stiffness only) |
| Loop | `pulse` | Calm attention loop (a live dot) |
| Loop | `spin` | Steady rotation (spinners), and the clock of the thinking dots |
| Loop | `shimmer` | Broad highlight sweeping across skeleton placeholders (`WeaveSkeleton`), visible in every mode |
| Loop | `ambientLoop` | Slow loop for an app's custom Canvas drawing (a wave, Northstar's star) |
| Transition | `screenPush(forward)` | Parent → child and back: subtle shared X axis + fade |
| Transition | `tabSwitch` | Peer tabs: dissolve over the held old tab |
| Transition | `modalSheet` | Sheets & full-screen sheets: rise and drop + scrim |
| Transition | `dialog` | Centred dialog: scale + fade + scrim, symmetric |
| Transition | `popover(origin)` | Anchored menu & tooltip scale from trigger origin |
| Transition | `crossDissolve` | Root reset or context jump: dissolve, zero movement |
| Transition | `fadeThrough` | Loading $\rightarrow$ content and other small swaps in place |
| Transition | `expandCollapse` | Accordions and revealed form sections; returns a matching enter/exit pair |
| Transition | `numberRoll` | Per-digit vertical roll for steppers and counters |
| Transition | `sharedAxis(axis, forward)` | Paging between siblings **inside one container** (sheet pages, calendar months, steps). Never full-screen navigation (that is `screenPush`) |
| Transition | `listItemPlacement` | Opt-in insert/remove/move for changing lists, via `Modifier.animateWeaveItem` |
| Transition | `flip` | A card turning to its other face on a 0→1 progress. Reduce motion cross-fades the faces with no rotation; the second face is pre-rotated only while the card turns |
| Transition | `sharedBounds` | A card growing into its detail: the container transform of a `SharedTransitionLayout`, on the gentle spring. Bounds snap under reduce motion; the fades are the caller's `enter`/`exit` (`crossDissolve`) |
| Timing | `countdown(durationMillis)` | Linear 0→1 where the time is the information (undo, resend, timer). Keeps running under reduce motion, and runs in `WeaveRealTimeMotion` so a system animation scale of 0 cannot skip it |

Not in the vocabulary: `inPlace` (the zoom settle; now `screenPush`) and `sheet` (now `modalSheet` and `dialog`).
Removed in v2: `bouncy`, `drag` (gestures settle on `snappy`; a dragged thing
follows the finger directly), separate `expand`/`collapse`, the `exit` easing, and `@WeaveAnimated`.
Press feedback is Layer 0's `WeaveInteractive` (`WeaveIndication.PressScale`); `Modifier.pressFeedback` is gone.

*(No `tokens/motion.json` ceremony or publish gate; the closed Kotlin API + Explicit API mode +
ABI check prevent unauthorized motion additions.)*

## Haptic Grammar

One meaning, one haptic. Core plays these by default through `Weave.haptics`, which sends Compose's semantic
`HapticFeedbackType` (no permission; the system's touch-feedback setting always wins):

| Haptic | Means | Played by |
|---|---|---|
| `toggle(on)` → `ToggleOn` / `ToggleOff` | Something was switched on or off | `WeaveSwitch`, `WeaveCheckbox`, `WeaveDayPicker` |
| `tick()` → `SegmentTick` | A choice moved to another option | `WeaveRadio`, `WeaveRadioList`, `WeaveOptionSheet`, `WeaveChip`, `WeaveSegmented`, `WeaveTabs`, `WeaveNavBar`, `WeaveStepper`, reorder |
| `frequentTick()` → `SegmentFrequentTick` | One of many quick steps | `WeaveSlider(steps = …)`, once per stop |
| `confirm()` → `Confirm` | Something completed | `WeaveCopyButton`, swipe actions; apps: created, sent |
| `reject()` → `Reject` | Refused, or destroyed on purpose | `WeaveDialog(danger = true)` on confirm; apps: a form with errors |
| `longPress()` → `LongPress` | A long press took hold | `WeaveTooltip`, reorder |
| `threshold()` → `GestureThresholdActivate` | Letting go now acts | Pull to refresh, swipe actions |
| `gestureEnd()` → `GestureEnd` | A drag ended | Reorder, sheet drag |

- **Silent:** list row taps, buttons, scrolling, Back, cancel, and a tap on the option that is already chosen.
- **Opt out:** `NorthstarTheme(hapticsEnabled = false)` for the app, `LocalWeaveHapticsEnabled provides false` for one part.
- Never add a haptic to a component that plays its own, and never call `performHapticFeedback` directly.

## Overlay Selection (Design Rule)

| Use | For | Never for |
|---|---|---|
| `WeaveDialog` | Short confirmations and destructive alerts: 1–2 actions, no keyboard. With an icon the title and text are centred under it; without one they start at the edge | Forms, typing, lists |
| `WeaveSheet` | Quick, light choices: options, toggles, filters | Heavy scrolling, keyboard forms |
| `WeaveFullScreenSheet` | Any creation or editing flow, multi-field keyboard input, content that would overflow a sheet, flows that open their own pickers or dialogs | A single choice |

- A full-screen sheet closes with an **X**, never a back arrow: the user leaves a task, they do not go up a level.
  Its one action is a verb ("Create", "Save"). Closing with unsaved input asks first, in a `WeaveDialog`.
- Every overlay owns its scrim and motion. Window animation and system dim are off, and the window stays mounted
  until the exit has finished, so closing is opening played back.
- Only the scrim dismisses: taps on a panel's own empty areas never reach it.

## Performance Rules

- **Animated values are read while drawing or placing**, never in composition: `graphicsLayer { }`, `drawBehind { }`,
  `Modifier.layout { }`, and the `ColorProducer` overloads of `WeaveText`, `WeaveIcon` and `WeaveSurface` for
  `WeaveSelection` colours. An animation redraws; it does not recompose.
- **Nothing is allocated per frame:** `Path`, `Paint`, `Brush` and text measurers are made in `drawWithCache` or
  remembered.
- **Rest costs nothing:** an instance that has never changed runs no animation and no coroutine (colours, borders,
  presses, icon swaps, empty `WeaveVisible` slots), and loops exist only while visible.
- **Every component is skippable with stable parameters.** Outside types Weave treats as stable are listed in
  `gradle/compose-stability.conf`. Contract: a collection passed to a component is never mutated in place.
- Lazy lists pass a stable `key` and a `contentType`.

## Component Tiers

### Tier 1 — `:components` (Core, ~25 components — 100% Harmony Gate)
- **Base:** `WeaveText`, `WeaveRollingNumber`, `WeaveIcon`, `WeaveDivider`, `WeaveImage`, `WeaveVisible`, `WeaveHighlightedText`, `WeaveLinkifiedText`
- **Actions:** `WeaveButton`, `WeaveToggleButton`, `WeaveIconButton`, `WeaveIconToggleButton`, `WeaveIconButtonPair`, `WeaveFab`
- **Inputs:** `WeaveTextField`, `WeaveFilterSummary`, `WeaveSortControl`, `WeavePasswordField`, `WeavePasswordStrength`, `WeaveSearchField`, `WeaveSwitch`, `WeaveCheckbox`, `WeaveRadio`, `WeaveRadioList`,
  `WeaveChip`, `WeaveChipRow`, `WeaveSegmented`
- **Lists & Layout:** `WeaveListRow`, `WeaveGroup`, `weaveGroup` and `weaveSection` (lazy lists), `WeaveSectionHeader`, `WeaveDateHeader`, `WeaveFootnote`, `WeaveCard`,
  `WeaveDetailGroup`, `WeaveDetailRow`, `WeaveHeroHeader`
- **Display & Feedback:** `WeaveBadge`, `WeaveBadgedBox`, `WeaveStatusDot`, `WeaveAmountText`, `WeaveTrend`, `WeaveAvatar`, `WeaveAvatarStack`, `WeaveProgressBar`, `WeaveSpinner`,
  `WeaveSkeleton`, `WeaveEmptyState`, `WeaveErrorState`, `WeaveSuccessState`, `weaveLoadState` (lazy lists), `WeaveSnackbar`, `WeaveSnackbarHost`, `WeaveBanner`
- **Overlays & Nav:** `WeaveSheet`, `WeaveFullScreenSheet`, `WeaveSheetPages`, `WeaveDialog`, `WeaveMenu` (`WeaveMenuItem`, `WeaveMenuSection`, `WeaveMenuDivider`, `WeaveSubmenuItem`, `Modifier.weaveContextMenu`), `WeaveTopBar`, `WeaveNavBar`, `WeaveNavRail`,
  `WeaveTabs`, `WeaveTabPager`, `WeaveScaffold`, `WeaveScreens`, `WeaveBottomActionBar`, `WeaveSelectionBar`

### Tier 2 — `:components-extended` (Opt-in, fixed/rebuilt after Core is rock-solid)
`WeaveCopyButton`, `WeaveCodeField`, `WeaveKeypad`, `WeavePinDots`, `WeaveSearchSuggestions`, `WeaveSearchScopes`, `WeaveSearchBar`, `WeaveSavedViews`, `WeaveSlider`, `WeaveStepper`, `WeaveDropdownField`, `WeaveDayPicker`,
`WeaveSwatchPicker`, `WeaveDatePicker`, `WeaveTimePicker`, `WeaveCalendarMonth`, `WeaveComposer`, `WeaveOptionSheet`,
`WeaveProgressRing`, `WeaveThinking`, `WeaveTooltip`, `WeaveDrawer`, `WeaveCanvas`, `WeaveAccordion`,
`WeaveDisclosureRow`, `WeaveStatRow`, `WeaveMetaChip`, `WeaveThumbnailCard`, `WeaveCarousel`,
`WeavePageDots`, `WeaveIconTile`, `WeaveOnboardingPage`, `WeaveSwipeActions`, `WeaveReorderableList`,
`WeavePullToRefresh`, `WeaveThemeReveal`, `WeaveSyncIndicator`, `WeaveConnectionRow`, `WeaveNotificationRow`.

### Tier 3 — `:components-data` (Opt-in, fixed/rebuilt after Tier 2)
`WeaveInlineCode`, `WeaveLink`, `WeaveMarkdown`, `WeaveCodeBlock`, `WeaveLineChart`,
`WeaveBarChart`, `WeaveStackedBar`, `WeaveSparkline`, `WeaveHeatmap`.

### Tier 4 — `:templates` (Opt-in screen templates)
Slot-based whole screens an app fills with data (list, detail, form, settings, search, feed, dashboard, calendar,
board, session, auth, status, chat). Each ships with a catalog recipe in `catalog/…/recipes` and a page in
`docs/patterns/templates/<Name>.md`. Templates may use all three component tiers; **no library module depends on
templates** (they are the top of the stack, so a shared piece moves down into a component instead).

Detail: `WeaveDetailScreen`, `WeaveProfileScreen`.

## Guardrails (`./gradlew weaveCheck`)

### App-Side Lint (Published with `:components`, non-suppressible)
- Raw color literals / `Color.*` $\rightarrow$ `Weave.colors.*`
- Direct Material 3 / foundation components replaced by Weave $\rightarrow$ `Weave*`
- `MaterialTheme.*` reads $\rightarrow$ `Weave.*`
- Hardcoded `fontSize` / `TextStyle(...)` $\rightarrow$ `Weave.type.*`
- Off-scale dp literals in padding/spacing (warning) $\rightarrow$ `Weave.space.*`
- Raw `tween`/`spring`/`keyframes`/`snap`/easings/ms literals $\rightarrow$ `Weave.motion.*`
- Defaulted animation APIs without a `Weave.motion` spec $\rightarrow$ pass `Weave.motion.*`
- Lazy list `items` without a stable `key` $\rightarrow$ add `key` (no forced scroll animation)
- Bare `NavHost` or Navigation 3 `NavDisplay` without `screenPush` / bare window `Dialog` or `Popup` $\rightarrow$ `WeaveScreens` /
  `WeaveDialog` / `WeaveSheet`
- `@Suppress` / `lint.xml` / baseline overrides of Weave IDs $\rightarrow$ error (`weaveAppCheck`)

*(Removed from v1: `WeaveInstantAppearance` and `WeaveInstantChange`—these caused mechanical
over-animation and UI regressions.)*

### Library-Side Checks (Konsist + Validator + ABI + Roborazzi)
- No literal alpha in component source, except `0f` and `1f` alone $\rightarrow$ `Weave.opacity.*`
- **Layer 0 enforcement (Konsist):** Components in `:components*` may not call raw `.clickable()`,
  `.border()`, or `.background()`—they must use `WeaveSurface` / `WeaveInteractive`.
- Public composables follow `Weave*` naming, `modifier: Modifier = Modifier`, KDoc, `@WeaveComponent`,
  preview, screenshot test, and catalog entry.
- **Compose stability (`weaveStabilityCheck`):** reads the Compose compiler's reports; a composable that cannot be
  skipped or takes a parameter not known to be stable fails.
- **Draw allocations (Konsist):** `Path()`, `Paint()`, `Brush.*` or a text measurer made inside `Canvas`,
  `drawBehind`, `drawWithContent`, `onDrawBehind` or `onDrawWithContent` fails.
- **Invariant tests (Robolectric):** row and settings geometry, centrelines, pill position across navigation, skeleton
  shimmer contrast and corners, overlay window flags and exit frames, checkbox press.
- Token validator (WCAG + adjacent-surface light/dark checks).
- Explicit API mode + `weaveAbiCheck` + `weaveDocs` freshness + Roborazzi snapshots.
