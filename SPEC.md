# Weave — Spec

Weave is the shared Jetpack Compose design system for every Android app in `~/workspace/apps`.
One component library; each app brings its own theme. Named after the Weave in *Shadow Slave*:
one underlying fabric, many different forms woven from it.

Status: approved 2026-12-10. Changes to this file need the user's approval.

## Goals

1. **One component set, many looks.** Northstar, Tide (then Atlas, Canvas and every new app)
   render the same components; only the theme differs. Quill (from the reference screenshots) is
   a third theme.
2. **A foundation for future apps.** A new app is: pick or add a theme, depend on Weave, build screens
   from Weave components and recipes.
3. **Safe for any model.** Smaller models will build apps and add components. Every rule that matters
   is checked by the build, and every failure message names the exact fix. Reading docs is helpful;
   it is never the only safeguard.
4. **Grows without breaking.** New tokens and components can be added without editing every theme or
   breaking existing apps.
5. **Latest stable toolchain**, pinned in one place and shared by all apps.

## Non-goals

- Not a recreation of Material 3. Material 3 is used internally as plumbing (ripple, text selection,
  date picker) and bridged to the theme; apps never call it directly.
- Not every component in every app. Components used by one app stay in that app (Northstar `TaskRow`,
  Tide `MoneyText`/`Wave`) until a second app needs them. The inventory below is what a general app
  needs: what 2+ of the 29 surveyed Compose apps built, plus what the Quill reference screenshots show.
- No View-system (XML) support.

## Users

- **App developers** (the user, Claude, smaller models) building screens in an app.
- **Weave contributors** (same people) adding a component, a token or a theme.

## Toolchain (latest stable on 2026-12-10)

| Tool | Version |
|---|---|
| Kotlin | 2.5.0 |
| Android Gradle Plugin | 9.5.3 |
| Gradle | 9.9.4 |
| Compose BOM | 2026.12.00 (Compose 1.13.1, Material 3 1.5.0) |
| Android Lint API | 32.5.3 (AGP + 23) |
| Roborazzi / Robolectric | 1.81.0 / 4.18.1 |
| Konsist | 0.18.1 |
| KSP | 2.3.15 |
| JDK | 17 |
| compileSdk / minSdk | 37.1 / 26 |

Weave publishes its own version catalog (`com.muthukumar.weave:weave-catalog`) so apps take these
versions from one place.

## Architecture

```
weave/
├── build-logic/        convention plugins; token codegen + validator; generators
├── tokens/             <theme>.tokens.json per theme + the JSON schema (source of truth)
├── foundation/         token contract types, WeaveTheme, Weave accessor, motion, haptics, icon roles
├── components/         shared components; packages the lint checks (lintPublish)
├── lint/               Android Lint checks for consuming apps
├── testing/            screenshot harness + theme matrix (published; apps use it for their screens)
├── themes/<app>/       generated tokens + fonts + icons + extras for one app
├── catalog/            Android app showing every component in every theme
├── version-catalog/    publishes gradle/libs.versions.toml as weave-catalog (toolchain + Weave versions)
└── docs/               generated component index + hand-written guides and recipes
```

Dependency direction: `themes/* → foundation ← components`. Components never depend on a theme.
Apps depend on `components` + exactly one `themes/<app>`.

### Tokens (the contract every theme fills)

Source of truth is `tokens/<theme>.tokens.json`: a flat Weave format (`"background": {"night": "#000000",
"daylight": "#F7F7F5"}`), chosen over DTCG's nested form because it is far harder to get wrong by hand.
The contract lives in `build-logic/.../TokenSpec.kt`; `tokens/template.tokens.json` is the starting point
for a new theme. Each theme has modes (e.g. `night`, `daylight`, extra palettes). Kotlin is generated
into `build/` on every build, so it is never edited and never stale.

**Colour roles** (every mode must define every required role):

| Group | Roles |
|---|---|
| Ground | `background`, `surface`, `surfaceRaised`, `surfaceOverlay`, `scrim` |
| Lines | `divider`, `border`, `borderStrong` |
| Content | `text`, `textSecondary`, `textTertiary`, `textDisabled` |
| Accent | `accent`, `accentPressed`, `accentSubtle`, `onAccent`, `accentText` (interactive state: switch on, progress, checks, selection) |
| Primary | `primary`, `onPrimary` (strongest call to action: primary button, FAB, send; default = accent) |
| Status | `danger`, `dangerSubtle`, `onDanger`, `success`, `successSubtle`, `warning`, `warningSubtle`, `info`, `infoSubtle` |
| Interaction | `focusRing`, `selection` |
| Categorical | `palette[8]`: tags, projects, chart series |

**Typography roles:** `display`, `headline`, `title`, `titleSmall`, `body`, `bodyStrong`, `callout`,
`label`, `caption`, `overline`, `mono`, `numeral`.

**Shape roles:** `control` (buttons, fields), `container` (cards, tiles), `sheet`, `dialog`, `pill`,
`indicator`. Values are per theme: Tide is square/4dp, Northstar rounded.

**Spacing:** shared 4dp scale `space0..space18`, plus per-theme semantics: `screenGutter`,
`sectionGap`, `rowGap`, `sheetInset`.

**Size:** `touchMin` (≥ 48dp, validated), `rowHeight` (comfortable/compact), `icon` sm/md/lg.

**Motion:** Weave owns all animation, the same way it owns colour. See *Motion* below.

**Style flags:** `elevation` = `borders` | `shadows` | `flat`; `density` comfortable/compact.

**Icons:** a fixed set of icon roles (`add`, `minus`, `close`, `back`, `check`, `more`, `search`, `delete`,
`edit`, `chevron`, …), read as `Weave.icons.<role>`. The default set is Lucide 0.468 at a 1.75 stroke,
generated by `tools/icons/build.mjs`; a theme with `"style": {"icons": "custom"}` supplies its own
`<App>Icons` (usually `WeaveIcons.Default.copy(…)` with its vectors).

**Fonts:** each theme module ships its font resources and maps them into the type roles.

**Extras:** app-only tokens (Tide wave bands, Northstar project colours) live in the theme's
`extras` and are exposed by that theme module (e.g. `NorthstarExtras`). Components never read extras.

### Motion

Weave owns every animation an app shows. Apps and shared components animate only through
`Weave.motion.*`; nothing outside Weave picks a duration, easing or spring.

**Nothing appears, disappears or changes instantly** (the user's rule, 2026-12-11). Everything that
shows up on screen arrives with motion and leaves with motion, and everything already on screen changes
with motion: conditional UI (`if`/`when`/`?.let`, early returns, loading → content, empty → list), list
items (lazy or not), screens, dialogs and sheets, content swaps, and changing colours, sizes, alpha,
text, numbers and icons. Concretely:
- conditional UI sits inside `AnimatedVisibility` (`Weave.motion.expand()`/`collapse()`) or
  `AnimatedContent` (`Weave.motion.fadeThrough()`, `numberRoll`, `sharedAxis`); UI never hides behind an
  early `return`;
- lazy list items have a stable `key` and `Modifier.animateWeaveItem(this, Weave.motion)`; non-lazy
  repeated children use `WeaveForEach(items, key) { }` (enters with `expand`, leaves with `collapse`);
- a colour/size/alpha that depends on state goes through `animate*AsState` with a `Weave.motion` spec;
  changing text, numbers and icons go through `AnimatedContent` (`fadeThrough`, `numberRoll`);
- navigation uses Weave screen transitions (`WeaveScreens` / `inPlace`), and a screen keeps its
  scroll position and state while it is in the back stack (`WeaveScreens` does this; a screen may opt
  out); dialogs and sheets use `Weave.motion.sheet()`
  (through `WeaveDialog`/`WeaveSheet`), never a bare window `Dialog`/`Popup`;
- Weave components follow the same rule for their own optional parts (icons, badges, error text).
Lint enforces each of these (see Guardrails). Under reduce motion, appearance becomes a short fade
(the theme's `instant` duration, which must be ≥ 60 ms), never a cut.

**Vocabulary** (in `foundation`, values set per theme in its token JSON):

| Kind | Name | Purpose |
|---|---|---|
| Spec | `enter` | things arriving (decelerate); leaving and reverting use it or `gentle` too, there is no `exit` spec (user, 2026-12-11: the exit curve looked bad, so it was removed) |
| Spec | `snappy` | small state changes: toggles, checks, selection |
| Spec | `gentle` | larger layout or position changes |
| Spec | `bouncy` | playful settle with a small overshoot (used sparingly) |
| Spec | `drag` | following a finger; release settles |
| Spec | `color` | colour and theme cross-fades |
| Spec | `ambientLoop` | slow continuous loops for custom drawing (Tide wave, Northstar star) |
| Spec | `pulse` | attention loop (loading glyphs, thinking dots) |
| Spec | `spin` | steady rotation (spinners) |
| Spec | `shimmer` | highlight sweeping across skeleton placeholders |
| Transition | `fadeThrough` | swapping whole content (tabs, loading → list) |
| Transition | `expand` / `collapse` | revealing and hiding sections |
| Transition | `sharedAxis` (x / y / z) | moving between sibling views (sheet pages, months) |
| Transition | `inPlace` | opening or leaving a screen in place: the new screen fades in over the old one and settles from a very slightly different size (0.97 opening, 1.03 back); nothing slides, nothing changes size (user, 2026-12-11; replaces `slideOver`, which slid screens across and was disliked) |
| Transition | `listItemPlacement` | list insert/remove/move (`Modifier.animateItem`) |
| Transition | `pressFeedback` | press scale/tint on tappable things |
| Transition | `sheet` | sheet and dialog enter/exit + scrim |
| Transition | `numberRoll` | each digit rolling on its own when a number changes, higher places a beat later (user, 2026-12-11) |

Specs are typed (`Weave.motion.enter<T>()` returns a `FiniteAnimationSpec<T>`; loops return
`InfiniteRepeatableSpec<T>`), so they drop into any Compose animation API. Transitions are ready-made
`EnterTransition`/`ExitTransition`/`ContentTransform`/modifiers.

Loops (`ambientLoop`, `pulse`, `spin`, `shimmer`) were moved to `named-in-spec` by the user on
2026-12-11 so Phase 3 could build spinners, skeletons and thinking dots; they still need approval from
the catalog before a release. Under reduce motion every loop holds still at its start value.

**Reduce motion** is handled once, in `WeaveTheme`: when the system "remove animations" setting (or an
app override) is on, movement specs snap to their end, loops stop, and every enter/exit/swap becomes a
short fade (`instant` duration, never 0), so nothing ever pops in. No app or component checks the setting itself.

**Registry.** `tokens/motion.json` lists every public motion with `name`, `kind`, `purpose`,
`status` and `approvedOn`. Status is one of:
- `named-in-spec`: named by the user in this spec, look not yet approved; public code allowed;
- `proposed`: suggested, previewable in the catalog app only, never public API;
- `approved`: the user approved it from its preview on the catalog Motion screen (date in `approvedOn`).

Only the user moves a motion to `approved`. A motion is added only in Weave. Publishing a release
requires every motion that has code to be `approved`.

**Custom drawn animation** in an app (Tide's wave, Northstar's star) is allowed in `Canvas`/`drawBehind`
code, but its timing must come from `Weave.motion` specs (e.g. `rememberInfiniteTransition()
.animateFloat(..., Weave.motion.ambientLoop())`).

### Growth rules (how the system extends without breaking)

- A **new token role** is added to the schema with a *derivation* (e.g. `successSubtle =
  mix(success, background, 0.12)`). Themes that do not set it get the derived value; themes may override.
  Required roles without derivations can only be added in a major version.
- A **new component** gets a `<Name>Style` whose defaults are derived from tokens, so every theme
  supports it immediately. A theme can override the style (`WeaveStyles`) for a different look
  (e.g. tab bar: pill / underline / floating).
- Variation ladder, lightest first: tokens → component style → slots → app-local component.
- Semver. Public API is tracked by an ABI dump; any change to it is visible in review.

## Component inventory

Built in waves (PLAN Phase 3). Sources: **A** = number of the 29 surveyed Compose apps in
`~/workspace/apps` that use or hand-build it (2026-12-11 survey); **Q** = shown in the Quill reference
screenshots, which also fix its behaviour (scroll, press, open/close). Every component follows the motion
rule (nothing appears, disappears or changes instantly) and ships in every theme.

| Group | Components | Behaviour that must be built in (from Q unless noted) |
|---|---|---|
| Base | `WeaveIcons` roles, `WeaveText`, `WeaveIcon`, `WeaveDivider`, `WeaveImage` (A4) | icons by role; image cross-fades in |
| Actions | `WeaveButton` primary / secondary (outlined) / tonal / text / danger, full-width and loading (A28); `WeaveIconButton` circular 44dp on a control ground, and joined pairs (A14); `WeaveFab` (A6); `WeaveCopyButton` | press scale; disabled = muted fill; copy flips to "Copied ✓" and back |
| Inputs | `WeaveTextField` single/multiline/mono, helper and error text (A9 + 17 hand-built); `WeaveSearchField` with clear (A3 + 20); `WeaveSwitch` incl. disabled-on (A15); `WeaveCheckbox` (A4); `WeaveRadioList` / choice rows with check and subtitle (A5); `WeaveChip` + scrolling filter row (A5 + 61); `WeaveSegmented` (A2 + 14); `WeaveSlider` (A14); `WeaveStepper` (A8); `WeaveDropdownField` value + chevron opening a menu or sheet; `WeaveDayPicker` (S M T W T F S); `WeaveSwatchPicker` (colour mode cards); `WeaveDatePicker` / `WeaveTimePicker` wrapping M3 (A8) | focus border blooms to `focusRing`; thumb slides with spring; segmented pill glides; search icon expands into a field |
| Composer | `WeaveComposer`: pill field, leading add button, inline context chip, trailing mic and a primary circle that morphs voice → send → stop; grows with lines | morphs animate; nav bar hides while typing |
| Lists & layout | `WeaveListRow` (leading icon, title, subtitle, trailing value / chevron / switch / badge / ring) (A: 235 Row fns); `WeaveGroup` (grouped card stack, 2dp gaps, outer corners only); `WeaveSectionHeader`; `WeaveFootnote` (text under a group); `WeaveCard` and `WeaveThumbnailCard` (preview, title, meta line) (A: 209 Card fns); `WeaveAccordion` (expandable card, rotating chevron); `WeaveDisclosureRow` ("Ran 4 commands ›"); `WeaveStatRow` (2–3 metric columns) (A: 71 Stat fns); `WeaveMetaChip` (date, author); `WeaveCanvas` (rounded-top panel inside the shell); `WeaveForEach`, swipe actions (A3 + 13), reorderable list (A9), pull to refresh (A4), grids with item motion (A6) | accordion height + chevron + progress fill animate together; rows press-scale |
| Display | `WeaveBadge` neutral / accent / warning / solid ("Pro", "Beta", "Recommended", "3.5× usage") (A22); `WeaveAvatar` initials (A); `WeaveIconTile`; `WeaveInlineCode`; `WeaveLink`; `WeaveMarkdown` / prose block (A11); `WeaveCodeBlock`; `WeaveCarousel` + `WeavePageDots` (A4) | carousel snaps, neighbours shrink and dim; active dot widens |
| Feedback | `WeaveProgressBar` with track (A9); `WeaveProgressRing` with a number inside (A10); `WeaveSpinner`; `WeaveSkeleton` shimmer (A4); `WeaveThinking` (pulsing dots + rotating verb); `WeaveEmptyState` (A28 Empty fns); `WeaveSnackbar` + undo (A7); `WeaveBanner` (A8); `WeaveTooltip` (A4) | skeleton cross-fades to content; verb swaps with a short vertical slide; bars fill from 0 |
| Overlays | `WeaveSheet` with handle, header (close/back, title, optional action), drill-in sub-pages inside one sheet (A13 + 130 Sheet fns); `WeaveOptionSheet` (long single-choice list); `WeaveDialog` (title, body, optional checkbox, two pill buttons) (A13); `WeaveMenu` anchored popover with icon rows, dividers, subtitle rows, selected tint + check (A8) | sheet slides up over a scrim, drag to dismiss; sub-page slides sideways while the sheet stays; menus scale from the trigger's corner and back into it; dialog scales in |
| Navigation | `WeaveTopBar` (circular back, title + subtitle, action cluster) with large title that collapses into the bar on scroll and an optional pinned search (A4); `WeaveNavBar` bottom nav with sliding active pill (A7); `WeaveDrawer` push drawer (~87% width, scrim); `WeaveScaffold` (tab, detail); `WeaveTabs` (A1 + 32 Tab fns); `WeaveVisible` | title fades/slides out as bar title fades in; pill slides between tabs; drawer pushes content |
| Data viz | `WeaveLineChart` (multi-series, dashed grid, legend) (A14 + 23 Canvas); `WeaveBarChart`; `WeaveStackedBar` + legend rows; `WeaveSparkline` (A3); `WeaveHeatmap` (A4); `WeaveCalendarMonth` (A9) | series draw in; switching data set cross-fades |
| Patterns | `WeaveOnboardingPage` (illustration, serif title, icon bullets, full-width CTA) (A8); theme switch circular reveal | reveal grows from the tapped control |

## Guardrails (deterministic, enforced by `./gradlew weaveCheck`)

### For apps (shipped with the library; apply automatically to any app depending on Weave)

| Check | Severity | Message points to |
|---|---|---|
| Raw colour literal / `Color.Red` in app code | error | `Weave.colors.<role>` |
| Direct Material 3 / foundation component that Weave replaces (`Button`, `Text`, `Card`, `TextField`, `Switch`, `Scaffold`, …) | error | the `Weave*` replacement |
| `MaterialTheme.colorScheme` / `.typography` / `.shapes` | error | `Weave.colors/type/shapes` |
| Hard-coded `fontSize`, `TextStyle(...)` | error | `Weave.type.<role>` |
| dp literal not on the spacing scale in padding/spacing | warning | `Weave.space.*` |
| Raw `tween`, `spring`, `keyframes`, `snap`, `repeatable`, `infiniteRepeatable`, `CubicBezierEasing`, or a millisecond literal in an animation call | error | the matching `Weave.motion.<spec>` |
| `AnimatedVisibility`, `AnimatedContent`, `Crossfade`, `animate*AsState`, `animateContentSize`, `Modifier.animateItem()`, `Animatable.animateTo`, `Transition.animate*`, `InfiniteTransition.animate*` called without a `Weave.motion` spec/transition (Compose's hidden defaults) | error | the `Weave.motion` spec or transition to pass |
| Colour, size, alpha, text or icon chosen by `if`/`when` and passed straight to UI or a modifier | error | `animate*AsState(…, Weave.motion.<spec>())` or `AnimatedContent` |
| UI composable emitted by a loop (`for`, `forEach`, `repeat`, `map`) | error | `WeaveForEach(items, key) { }` or a lazy list with `animateWeaveItem` |
| UI composable shown conditionally (`if`/`when` branch, `?.let`, early return) outside an `AnimatedVisibility`/`AnimatedContent`/`Crossfade` | error | wrap it: `AnimatedVisibility(…, enter = Weave.motion.expand(), exit = Weave.motion.collapse())` or `AnimatedContent(state, transitionSpec = { Weave.motion.fadeThrough() })` |
| Lazy list `items`/`itemsIndexed` without `key`, or `item`/`items` content without `Modifier.animateWeaveItem` | error | add the key and the modifier |
| `NavHost` without Weave enter/exit transitions; window `Dialog`/`Popup` | error | `Weave.motion.inPlace(…)` (or `WeaveScreens`); `WeaveDialog`/`WeaveSheet` |
| `@Suppress`/`@SuppressLint` naming any Weave lint ID | error | fix the call instead; Weave rules cannot be suppressed |
| Weave API used outside `<App>Theme { }` | runtime error with fix text | wrap in the theme |

Every Weave lint issue is also declared non-suppressible (empty suppress-annotation list), so
`//noinspection` comments do not switch it off either. `lint.xml` severity overrides and baselines
are outside what a check can see; the `weave` skill and the app template forbid them, and the
app-side `weaveAppCheck` task (from the Weave catalog plugin) fails if `lint.xml` or a baseline
mentions a Weave ID.

### For Weave itself

- **Codegen + validator:** token JSON is validated against `TokenSpec`; missing roles, unknown keys
  (with "did you mean"), contrast failures (text ≥ 4.5:1 on its grounds, `borderStrong`/controls ≥ 3:1,
  `on*` on fills ≥ 4.5:1, status colours ≥ 3:1), `touchMin` ≥ 48dp, rows ≥ `touchMin`, and growing
  durations fail the build, each with a `Fix:` line. Generated Kotlin lives in `build/`.
- **Architecture tests (Konsist):** every public `@Composable` in `components`
  - is named `Weave*`, has `modifier: Modifier = Modifier` as its first optional parameter, has KDoc;
  - carries `@WeaveComponent(category, since)`;
  - has a `@Preview`, a screenshot test and a catalog entry;
  - contains no colour literal, no `MaterialTheme.*` read, no dp literal outside tokens;
  - animates only through `Weave.motion` (no raw animation specs, no defaulted animation APIs).
- **Motion registry test (Konsist):** every `@WeaveMotionApi(name)` declaration, and every public
  motion API in foundation, has a registry entry with status `named-in-spec` or `approved`; every such
  entry has code; `proposed` entries have no public code. The publish task fails while any motion with
  code is not `approved`.
  Every theme's token JSON sets every motion value.
- **Screenshot tests (Roborazzi):** every component × every theme × light/dark × font scale 1.0/2.0.
- **ABI check:** public API dump must match; changes are deliberate.
- **Explicit API mode** in `foundation`, `components`, `themes`.
- **Docs freshness:** `docs/components.md` and `docs/components.json` are generated from annotations +
  KDoc; stale docs fail the check.
- **Generators:** `./gradlew newComponent --name=X --category=Y` and `./gradlew newTheme --name=X`
  create every required file from templates.

## Documentation for models

- `AGENTS.md` (also `CLAUDE.md` → same content): how to use and how to contribute, with the one command.
- `docs/components.md` / `.json`: generated index: name, category, purpose, parameters, example.
- `docs/recipes/`: complete reference screens (list, detail, form, settings, empty/loading/error,
  tabs + sheets) that compile in the catalog app.
- A `weave` skill in `~/.claude/skills` points any model to the above; the `new-android-app` template
  is updated to start on Weave.

## Distribution

- Published to **GitHub Packages** (private Maven) from the `muthhukumar/weave-android` repo (the name `weave` was taken by an unrelated project) by CI on tag `v*`.
- Apps pin a version via the Weave version catalog (`weave-catalog`, which is `gradle/libs.versions.toml`)
  and apply the `com.muthukumar.weave.app` plugin (build-logic, published as `weave-gradle-plugin`).
  CI in each app needs a `WEAVE_PACKAGES_TOKEN` secret (read:packages). Setup: `docs/using-weave.md`.
- Local development: set `weave.local=true` in an app's `local.properties` to substitute the source via
  `includeBuild("../weave")`, so library edits show up without publishing.

## Migration

Order: **Northstar → Tide**. Parcel is dropped for now (2026-12-11; its theme is in git history before this change); Atlas and Canvas (graqanvas) on need.
Each migration: upgrade the app toolchain, add Weave, map its theme, replace its design module
component by component, delete the duplicates, keep its domain components local, verify on the
emulator with before/after screenshots.

## Acceptance

- `./gradlew weaveCheck` passes on CI.
- Catalog app shows every component in the Northstar, Tide and Quill themes, light and dark, and its
  Motion screen plays every motion in every theme (with reduce motion on and off).
- Every motion with code in `tokens/motion.json` has status `approved` (set by the user).
- Northstar and Tide build against a published Weave version with no local design-module
  duplicates of Weave components, and look the same as before (or better, by intent).
- A fresh model, given only `AGENTS.md`, can add a component with `newComponent` and pass `weaveCheck`.
