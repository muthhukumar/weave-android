You are a worker implementing ONE work package for the Weave Android design system.

## Your workspace
- Repository worktree: your current directory (already on branch `pkg/W1-Z`, based on `weave-0.2` at 0389068).
- Commit only on this branch. Do not push. Do not touch any other worktree or branch.

## What you have
1. The conventions sheet (below). Follow it exactly.
2. The frozen contracts (below). You may use them; you may never change them.
3. Your package (below). Implement all of it and nothing else.

## Rules that matter most
- Edit/create ONLY the files listed under "Owns" (SF/ST expand per C2) plus `reports/W1-Z.md`.
- Anything you need in a shared file goes into your done report as a shared-file request. Opus applies it.
- No literals, no banned APIs, no new dependencies (C6, C16).
- If a contract is wrong or missing, or you need something outside your files: STOP and report (C15).
- Look at every snapshot you record.
- Finish with the done report (C17), saved as `reports/W1-Z.md` and pasted as your final message.

## Existing code you may read
Everything in the repository. Start by reading the files your package redesigns (if any), `F/WeaveSurface.kt`, `F/WeaveAction.kt`, one comparable existing component and its test, and `CAT/demos/` for one demo.


---

# Files you own (exact paths or globs)

```
components/src/main/kotlin/com/muthukumar/weave/components/WeaveSegmented.kt
components/src/main/kotlin/com/muthukumar/weave/components/WeaveAvatar.kt
components/src/main/kotlin/com/muthukumar/weave/components/WeaveTabs.kt
components/src/main/kotlin/com/muthukumar/weave/components/WeaveIconButtonPair.kt
components-extended/src/main/kotlin/com/muthukumar/weave/components/WeaveSwipeActions.kt
components/src/test/kotlin/*
components-extended/src/test/kotlin/*
components-data/src/test/kotlin/*
templates/src/test/kotlin/*
catalog/src/main/kotlin/com/muthukumar/weave/catalog/*
catalog/src/test/kotlin/*
reports/W1-Z.md
```

---

# Orchestrator notes (these win over the package text)

## Rules for every component package

1. **The foundation is frozen and finished.** Use it: `WeaveFormat`, `WeaveStatus`, `WeaveAction`, `focusShape`, `WeaveBadgedBox`, `WeavePopup`, `WeaveOverlayWindow`, `WeaveBasicField`, `WeaveScrollBehavior`, the `Weave.size/stroke/opacity/timing` tokens. If something is missing, stop and report it. Don't build a private copy.
2. **What exists keeps its look**, unless the package text changes it. No existing screenshot may change by accident. If a screenshot you don't own changes, find out why and undo the cause; if the package text demands the change, name the file in the report and stop there, don't re-record it. Before you refactor, check that a picture shows each state you could break (open, pressed, disabled, loading, 200 % text). If one is missing, record it on the old code first.
3. **Catalog:** add your own lines to `CatalogEntries.kt` (only add, never remove or reorder); it isn't a shared-file request any more. `SPEC.md` and `docs/migration-0.2.md` lines stay requests in your report.
4. **Accessibility is what Android gets.** Check the real `AccessibilityNodeInfo`, not only Compose's semantics: each thing is said once, the state is said, a disabled control is disabled, and every control has a 48 dp target that doesn't overlap its neighbour's.
5. **Look at your pictures** in all three themes, light and dark, at 200 % text and with a long label: nothing clipped, nothing touching, icons and text on one centre line. Say in the report what you looked at and what you fixed.
6. **Tests use real gestures and real components.** Prove about ten of the hard ones with `prove.py` (rule 26). Cover the awkward cases: a change in the middle of an animation, two quick taps, disabled while pressed, empty and very long text, reduce motion, right-to-left.
7. Nothing moves or animates when a component first appears, unless the package says so. No layout jumps when a state changes.
8. The focus ring and hover come from Layer 0. The ring sits on the edge of a solid button, without a gap (owner's decision); don't change it.
9. **No hard cuts.** When something inside a component comes, goes or changes size after it is on screen (an icon, a spinner, a count, a line), it moves or fades with the theme's motion. `WeaveVisible` opens vertically; in a row the width must open too. Test it frame by frame: the size takes more than four different values.
10. Screenshot sheets: every item fully visible at 360 dp, nothing squeezed or cut at the edge. Extra sheets go in your own folder with a prefix (`large_…`). If a demo is taller than the screen, wrap it in a vertical scroll in its demo test.
11. Anything that closes, saves or deletes: two quick taps act once, and taps during an exit animation do nothing.
12. Test layouts with **uneven** content (one long and one short label, one tall and one flat item), not only with equal ones.
13. A focus test needs keyboard mode (`LocalInputModeManager.current.requestInputMode(InputMode.Keyboard)`) and checks `config.getOrNull(Focused) == true`: `contains(Focused)` is true for an unfocused node too.
14. Custom layouts use `placeRelative`, and have one right-to-left test.
15. The people using these apps are in India: test text input and text parsing with "98765 43210", ₹ amounts, and Tamil and Hindi words.
16. **A finger interrupts animations, and that is normal.** `animateTo`, `animateScrollTo` and the like throw `CancellationException` when a touch takes over. In a loop, a `collect` or a `LaunchedEffect` that lives on, that must not end the listening for good: test "a finger grabs it halfway, twice", then use the component again.
17. **What the caller changes can be late or refused.** `selected`, `refreshing`, a removed row: test a caller that answers after 200 ms, and one that never does. Nothing bounces, hangs or stays half open.
18. **Read your own KDoc and test names at the end** and check each sentence against the code. "Not called when…", "never…" and "looked at, no change needed" are claims; the reviewer tests them.
19. **No `BoxWithConstraints` or `SubcomposeLayout`** in a component: the app crashes in a parent that asks for its size (`Row(Modifier.height(IntrinsicSize.Min))`). Use `Layout` with a `MeasurePolicy` that also answers the four intrinsic sizes. Add your components to a test like `WeaveParentSizesTest`: the same height there as anywhere else.
20. **Pictures must match exactly on the Mac.** One changed pixel in a picture you don't own means your code moved something: find the cause.
21. **Builds are the slow part.** While you work, run only your own tests (`--tests`), and put several edits into one run. `weaveDocs` and the whole `weaveCheck` run only inside the gate, once, at the end.
22. **Run tests with `python3 docs/program/tools/t.py <TestClass[.test]> …`**, not with Gradle and a script of your own. It finds the module, waits for its turn, and prints compile errors, failures with their line, and everything the test printed. `--record` records pictures. To look at a value, `println` it in a test. Ask several questions in one probe run, not one at a time.
23. **Library source is unpacked:** `python3 docs/program/tools/libsrc.py "<regex>"` searches the Compose code this project uses and prints file and line; read the file there. Never decompile a jar.
24. **Start building early.** Read what you need in a few large reads (several files in one command), then write a first version and compile it. Thinking about every case before the first build costs more than it saves.
25. **Look at pictures with `java docs/program/tools/Sheet.java <WeaveName>`** (labelled overviews in `build/sheets/`) and `--changed` (old beside new with the number of changed pixels). Don't write your own. One full look when the code is finished; after that only `--changed`.
26. **Prove tests with `python3 docs/program/tools/prove.py breaks.txt`**: it breaks the code, runs the test and restores the file. About ten at most, for timing, gestures, late callers and double taps, in one go at the end. Don't write your own script and don't keep copies of sources in /tmp.
27. **To look at a layout:** `println(compose.weaveProbe())` prints every word, its place, its line count, whether it is cut, and what Android's accessibility service is told. For motion: `compose.weaveFrames(40) { … }` reads a value after each frame. Both are in `:testing`.
28. **Known facts about tests; don't rediscover them:**
    - A clickable node's `AccessibilityNodeInfo.text` is null; its words are on the child text node.
    - With `autoAdvance = false`, a state change needs `Snapshot.sendApplyNotifications()` (`weaveFrames` does it).
    - `StateRestorationTester` doesn't rebuild the content while the clock stands still. For the first frame after a return use `rememberSaveableStateHolder()`.
    - With a forced window size the density isn't 1: scale pixel insets by `LocalDensity`.
    - A long press on selectable text crashes Robolectric (Magnifier): don't test text selection that way.
    - `WeaveVisible` can't animate a 1 px line; fade it.
    - `performTouchInput` works in pixels of the node, not dp, and its density is about 0.7: use `top`, `bottom`, `centerX`, or multiply dp by the density.
    - Never write state while composing (`calls++` in a composable): the test hangs with "Compose did not get idle". Count in an ordinary variable.
    - A phone cell in the pictures is 360 dp wide; inside its padding 328 x 608 dp are usable.
    - A drag must work from EVERY part of a screen that looks scrollable, also from a header above the list. Test one that starts there, and a header taller than the window.
    - When a picture shows something cut or squeezed, it is a fault, also when the test passes. Don't write "readable" without reading it.
    - `performClick` on a text field that stays focused crashes at the end of the test (Magnifier): use `requestFocus()`.
    - `weaveKeyboardFocusSnapshot` focuses the first field on the way to the wanted one: a form then shows that field's error. Give it a valid value.
    - A switch or a checkbox takes `requestFocus()` only in keyboard mode.
    - A button moved out of the screen doesn't exist for TalkBack, though Compose's test tree still has it: check that its `boundsInRoot` has a height.
    - A list given as a parameter may be a `SnapshotStateList` the app changes in place: `remember(items)` never sees that, `derivedStateOf` does.
    - Try `StateRestorationTester` TWICE in a row, with a part of the screen hidden: state that isn't on the screen must be saved again.
    - `weaveProbe()` writes NOT OFFERED beside a node that TalkBack skips. Check hiding with that, not with the `HideFromAccessibility` property.
    - A form's fields attach a frame after the content: in a picture test wait until `form.fields` isn't empty before `validateAll()`.
    - A template that must stop edits for a while hides the content with `weaveHidden(true)` and stops touch and focus; never write old values back, the app may have set the new ones.
    - Compare bounds in raw pixels (`fetchSemanticsNode().boundsInRoot`); `getBoundsInRoot()` in dp is wrong under a forced window size.
    - The label of `WeaveTextField` is hint text, so `hasText(label)` doesn't find the field. In a dialog use `hasSetTextAction() and hasAnyAncestor(isDialog())`.
    - A second tap within the double-tap time is ignored by many parts: advance the clock between two wanted taps.
    - `WeaveAction.Click(onLongClick = …)` plays Compose's own long-press haptic; don't add another.
    - A `WeaveVisible` that is empty adds no child: in a column with `spacedBy` the gap jumps. Put the gap inside it, and measure the first frames.
    - A list that fills the screen runs BEHIND the navigation bar (its inset is content padding) and ends at the keyboard (that inset is layout padding).
    - The picture frame has a margin of 16 dp: content cut at its lower edge is no proof of a wrong inset.
    - Run `t.py WeaveArchitectureTest` before your first gate (parameter order, unused imports).
    - When a library part looks wrong in your picture, keep it in the picture and report it. Don't swap it for another.
    - Insets: never read `WindowInsets` raw in a part that pads for others; take off what is consumed (`onConsumedWindowInsetsChanged`), and test it inside another `WeaveScaffold`.
    - A full-screen template passes `contentWindowInsets = WindowInsets(0, 0, 0, 0)` to `WeaveScaffold` and pads its own list.
    - Something that hides or folds away: test that its neighbours get the room.
    - A callback that hands out typed text must not read it from the last composition. Test: commit a word and press the key in the same `runOnUiThread`.
    - When an old test stands in the way of a library helper, don't write a private copy of the helper: report the test.
    - Focus: `onFocusChanged`, never `collectIsFocusedAsState` (it misses a focus given as the screen opens).
    - A live region inside `weaveHidden()` is silent. Robolectric's Magnifier crashes after `performClick` on a text field: use `requestFocus()`.
    - Android drops `stateDescription` on a text field; put the state into `semanticHelper`. `copy(lineHeight = …)` is a lint error.
    - `key(...)` takes what identifies an item, never the whole item: a changed count would make a new row and lose focus and motion.
    - `bringIntoView` also scrolls every page around it; end it at the row (see `OwnScrollNode` in `WeaveSearchScopes.kt`).
    - No `weight` for a label in a row that scrolls: it gets no width. A gap between words of one label is a space, not dp.
    - `WeaveButton(loading = …)` without `enabled = false`: both together grey the button and hide the spinner.
    - In `AnimatedContent` every value comes from the state that page was shown with; a page that leaves keeps its own words.
    - An error can open outside the window (landscape, 200 %): scroll to it, let it wrap, make its words a live region.
    - Done on a password field in a test: `EditorInfo.IME_ACTION_DONE` through the view's input connection, not `performImeAction()`.
    - A size read in `onSizeChanged` arrives one frame late and makes the first frame jump. Use it while measuring (see `WeaveStatusScreen.kt`); test the first ten frames.
    - `delay` stands still while a phone sleeps: for a moment on the clock read `Instant.now()` at least every second.
    - With `autoAdvance = false`, `performClick()` needs a few frames before its state change shows; advance past the double-tap time between taps.
    - Rows that come and go in a Column: `WeaveForEach`. After changing a LifecycleOwner with a stopped clock, advance one frame.
    - Several swings in a row: don't wait for each spring to settle.
    - Words that fade out in an `AnimatedContent` are still read by TalkBack: clear the semantics of the outgoing state.
29. **A double tap must not undo itself.** When the first tap changes the state at once, the second one lands on the new button ("Connect", then "Disconnect"). And buttons in a row that can be too narrow wrap whole; a plain `Row` squeezes the last one to nothing.

## For this package

1. **This is a clean-up, not a design task.** No picture may change, and no component gets a new look or new behaviour. If a picture changes, your migration is wrong.
2. **What goes** (the five old declarations that stand beside their new ones):
   - `WeaveSwipeActions(startAction, endAction, …)` in `components-extended/…/WeaveSwipeActions.kt`
   - `WeaveSegmented(options: List<String>, selected: Int, …)` in `components/…/WeaveSegmented.kt`
   - `WeaveAvatar` with a size in dp in `components/…/WeaveAvatar.kt`
   - `WeaveTabs(tabs: List<String>, selected: Int, …)` in `components/…/WeaveTabs.kt`
   - the typealias `WeaveIconAction` in `components/…/WeaveIconButtonPair.kt` (the real one is `com.muthukumar.weave.WeaveIconAction`)
   Private helpers only they used go too. Check with `grep -rn "@Deprecated" --include="*.kt"` over all modules that nothing else is left.
3. **Find callers with the compiler:** delete the five, then compile all modules with their tests at once (`t.py` prints the errors) and fix every error in one go. One known caller: `WeaveFullScreenSheetDemo.kt`. Warnings about `createComposeRule` come from Compose's own test library: leave them alone.
4. **Choosing by value:** when the options can hold two equal strings, or the app keeps an index, keep the index as the value and turn it into words with `label`. Don't write `options.indexOf(value)`: it takes the first of two equal ones.
5. **Tests of the old versions:** for each one, look whether a test of the new version checks the same behaviour. If so, delete the old test and name both in the report. If not, move it to the new version. No behaviour may lose its test. `@Suppress("DEPRECATION")` that only stood for these goes; the one in `testing/…/WeaveA11y.kt` is for Android and stays.
6. **`GroupedRow` in the catalog** (`CatalogScreens.kt`): replace it with `Modifier.weaveGroup…` from the foundation (`WeaveGroup.kt`) at its callers in `ComponentsScreen.kt`, `TemplatesScreen.kt`, `PatternsScreen.kt` and `FlowsScreen.kt`, and delete it. Their tests and the smoke test must stay as they are. If `weaveGroup` can't do the same, stop, and say in the report what is missing.
7. The old recipes (`ListRecipe.kt` and the others) are deleted in a later package. Here they only stop calling old versions.
8. **Migration notes:** check that `docs/migration-0.2.md` has one for each of the five; write missing ones into the report as text to copy, with a line of old and a line of new code each.
9. The ABI files change because public names go: that is wanted here. Don't touch `CatalogEntries.kt` and nothing about search: another worker is adding to them now.
10. There is no new component: no demo, no new pictures, no `prove.py` run. What proves this package: everything compiles, `grep` finds nothing, and the gate passes with every picture unchanged.

---

# Part 2 — Conventions sheet (given to every worker)

You are implementing **one work package** in the Weave design system (Android, Jetpack Compose, Kotlin 2.5). You see this sheet, the frozen contracts (Part 3) and your package. Follow this sheet exactly. When it conflicts with your package, the package wins only where it says "deviation allowed".

## C1. Modules and paths

| Short | Module | Main source root | Kotlin package |
|---|---|---|---|
| `fnd` | `foundation` | `foundation/src/main/kotlin/com/muthukumar/weave/` | `com.muthukumar.weave` |
| `core` | `components` | `components/src/main/kotlin/com/muthukumar/weave/components/` | `com.muthukumar.weave.components` |
| `ext` | `components-extended` | `components-extended/src/main/kotlin/com/muthukumar/weave/components/` | `com.muthukumar.weave.components` |
| `data` | `components-data` | `components-data/src/main/kotlin/com/muthukumar/weave/components/` | `com.muthukumar.weave.components` |
| `tpl` | `templates` | `templates/src/main/kotlin/com/muthukumar/weave/templates/` | `com.muthukumar.weave.templates` |

Tests: replace `src/main` with `src/test` and keep the package. Snapshots: `<module>/src/test/snapshots/<Name>/`.
Catalog: `catalog/src/main/kotlin/com/muthukumar/weave/catalog/` (`CAT/`). Demos in `CAT/demos/`, recipes in `CAT/recipes/`, flows in `CAT/flows/`. Catalog tests in `catalog/src/test/kotlin/com/muthukumar/weave/catalog/…` mirroring the same folders.

**Dependency direction** (enforced by `:architecture:test`): `themes → fnd`; `core → fnd`; `ext → core`; `data → core, ext`; `tpl → core, ext, data`. Core never uses `ext`/`data`/`tpl`. `ext` never uses `data`. Nothing uses `tpl`. Components never use a theme module or a theme's `extras`.

## C2. Standard file set `SF(Name, module)`

When a package says it owns `SF(WeaveThing, ext)`, it owns **exactly** these paths:

1. `<module>/src/main/kotlin/com/muthukumar/weave/components/WeaveThing.kt`
2. `<module>/src/test/kotlin/com/muthukumar/weave/components/WeaveThingTest.kt`
3. `<module>/src/test/snapshots/WeaveThing/` (every file inside)
4. `catalog/src/main/kotlin/com/muthukumar/weave/catalog/demos/WeaveThingDemo.kt`
5. `catalog/src/test/kotlin/com/muthukumar/weave/catalog/demos/WeaveThingDemoTest.kt`

For templates, `ST(WeaveThingScreen)` means:

1. `templates/src/main/kotlin/com/muthukumar/weave/templates/WeaveThingScreen.kt`
2. `templates/src/test/kotlin/com/muthukumar/weave/templates/WeaveThingScreenTest.kt`
3. `templates/src/test/snapshots/WeaveThingScreen/`
4. `catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveThingScreenRecipe.kt`
5. `catalog/src/test/kotlin/com/muthukumar/weave/catalog/recipes/WeaveThingScreenRecipeTest.kt`
6. `docs/patterns/templates/WeaveThingScreen.md`

A non-composable API (a modifier, a state holder) lives in a file named after its main public symbol, e.g. `WeaveContextMenu.kt` for `Modifier.weaveContextMenu`. Its demo is `WeaveContextMenuDemo.kt`.

**You may create or edit only the files your package owns.** Everything else is read-only to you, including other components, internal helper files, tokens, the catalog registries, `.api` dumps, generated docs, `SPEC.md`, Gradle files and the lint module. If you need any of them changed, put it in your done report as a shared-file request or stop and report (C15).

## C3. Naming

- Public composables: `Weave` + PascalCase noun (`WeaveCheckRow`). Templates end in `Screen` or `Flow`.
- Modifiers: `Modifier.weaveCamelCase(...)`.
- State holders: `WeaveThingState` (`@Stable class`) + `rememberWeaveThingState(...)`.
- Models: `@Immutable data class WeaveThingItem` / `enum class WeaveThingKind`.
- Booleans: `enabled`, `loading`, `selected`, `checked`, `expanded`, `visible`, `readOnly`, `fullWidth`. Never an `is` prefix.
- Callbacks: `onX` with present-tense verbs (`onSelect`, `onDismiss`, `onRetry`). Value change pairs: `value/onValueChange`, `checked/onCheckedChange`, `selected/onSelect`, `expanded/onExpandedChange`, `visible/onDismiss` (overlay the component can only close), `visible/onVisibleChange` (a gesture can open and close it).
- Name by **form**, never by domain: `WeaveAmountText` not `TransactionAmount`, `WeaveCheckRow` not `TaskRow`, `WeaveContentCard` not `PostCard`.

## C4. API style

1. Parameter order: required data → required callbacks → `modifier: Modifier = Modifier` (first optional) → options → trailing content slot.
2. State is hoisted. A component never owns business state. Purely visual state (scroll position, drag offset, a tooltip being shown) may be internal; expose it through a `WeaveThingState` only when callers need control.
3. **Selection by value**: `options: List<T>, selected: T, onSelect: (T) -> Unit` and a `label: (T) -> String`. Never by index.
4. **Dates and times**: `java.time` only (`LocalDate`, `LocalTime`, `YearMonth`, `DayOfWeek`, `Duration`, `Instant`). The default first weekday is `WeekFields.of(Locale.getDefault()).firstDayOfWeek`.
5. Money: `WeaveAmountText(minor: Long, currency: String)` or `BigDecimal`; never `Double` for money.
6. Text is `String` (or `AnnotatedString` where styling is the point); icons are `ImageVector`; pictures are `Painter`; free content is a slot.
7. Slot names: `leading`, `trailing`, `actions`, `control`, `content`, `header`, `footer`, `media`, `meta`, `empty`. Slots are `(@Composable () -> Unit)?` when optional; when non-null they render, when null their space collapses.
8. Optional parts that come and go at runtime animate through `WeaveVisible` (or `expandCollapse()` motion), never pop.
9. Lists of models: `@Immutable data class`; lambdas inside models are allowed and documented.
10. Strings: visible labels are parameters with **English defaults** (`label: String = "Copy"`). Accessibility-only strings (`"Decrease"`, `"Selected"`) may be English literals in code. No string resources.
11. Any public API added must appear in your package spec. Additional public helpers need a deviation note in your report.

## C5. Variants, sizes and states

| Axis | Expressed as | Example |
|---|---|---|
| Emphasis | `kind: WeaveXKind` enum | `WeaveButtonKind.Primary` |
| Meaning | `tone: WeaveTone` (Neutral, Accent, Info, Success, Warning, Danger) | `WeaveBadge(tone = Warning)` |
| Dimensions | `size: WeaveXSize` enum mapped to tokens | `WeaveButtonSize.Small` |
| Structure | `style`/`layout`/`separator`/`mode` enum | `WeaveDisclosureStyle.Quiet` |
| Status | `status: WeaveStatus` (P0 model) | `WeaveJobRow(status = Running)` |

**Required state coverage.** Every interactive component implements and demos every state that applies:
Default · Pressed · Hover (pointer) · Focus-visible (keyboard) · Disabled · Loading · Error · Selected/Checked · Expanded · Empty · Read-only. Pressed, hover and focus come from Layer 0 (`WeaveSurface` with an action, or `Modifier.weaveInteractive`); you never draw them yourself.

- Disabled uses `Weave.colors.textDisabled` and `border` colours, never alpha on the whole component.
- Error uses `danger` for borders/icons and `dangerText` for text.
- Status text on any ground uses `*Text` roles; status fills (`solid` badges, bars) use the status colour.

## C6. Theming and tokens

- Read everything from `Weave.*`: `colors`, `type`, `space`, `size`, `shapes`, `icons`, `motion`, `haptics`, `opacity`, `stroke`, `timing`, `metrics`, `window`, `style`, `mode`, `contentColor`.
- **No literals** for colour, dp, sp, alpha, duration, easing, spring, radius or fraction. Allowed literals: `0`, `0.dp`, `1f`, `0f`, `0.5f` for centring maths, loop indices, and token arithmetic (`Weave.space.space10 + Weave.space.space1`). Layout weights are allowed.
- Everything sits on `WeaveSurface` (ground, border, lift, ripple, clip, content colour). No `background`, `border`, `shadow`, `clickable`, `combinedClickable`, `toggleable`, `selectable`, `indication` or Material ripple.
- Elevation intent only through `WeaveLift`; the theme's `elevation` style decides the look.
- Shapes: `control`, `container`, `sheet`, `dialog`, `pill`, `indicator`, `button`, `round`. Circles by meaning (avatars, dots, radio, page dots, timeline nodes) use `round`; controls use `pill` or `control`.
- Adaptive: read `Weave.window` (`width`: Compact < 600dp, Medium 600–839, Expanded ≥ 840). Cap reading content with `Modifier.weaveContentWidth()`. Never read `LocalConfiguration` widths directly.
- Use `start`/`end`, never `left`/`right`. Mirror directional icons is **not** required (RTL out of scope), but do not hard-code LTR maths where a `LayoutDirection` read is free.

## C7. Motion and haptics

- Only `Weave.motion` members. Pick by relationship (audit "Choosing a transition"). Never `tween()`, `spring()` or `animate*AsState` defaults directly.
- Animated values are read in draw or layout (`graphicsLayer {}`, `offset {}`, `drawBehind {}`, `ColorProducer`), never in composition.
- Reduce motion: movement snaps, effects use the `instant` fade, loops hold still. Use `Weave.motion` helpers; they already obey it. Test it (C12).
- Press: padded controls shrink the container only (`WeaveIndication.PressScale`); rows/cards ripple without scaling; toggles, chips, tabs, segments and calendar days neither.
- Selection is single-owner: the old item clears before the new one lights.
- Haptics: only `Weave.haptics` members, one meaning each. Rows, buttons, Back and cancel are silent.

## C8. Accessibility rules

1. Every interactive element gets its role and gesture from `WeaveAction` (Click, Toggle, Select(role), Expand). Do not add your own `semantics { role = … }` for these.
2. Single choice is `WeaveAction.Select(role = Radio)` (or `Tab` for tabs/segments) and announces selected state. Multi choice is `Toggle` (checkbox semantics).
3. Titles of screens, sheets, dialogs, sections, empty/error states and hero headers use `Modifier.weaveHeading()`.
4. Messages that appear without user focus (snackbar, banner, async status, validation summary, timers at minute marks) use `Modifier.weaveLiveRegion()`; assertive only for errors that block.
5. Every gesture-only action (swipe, drag, long-press menu, double-tap, pinch) has a `Modifier.weaveA11yActions(...)` alternative.
6. Icon-only controls require `contentDescription`. Decorative icons and pictures pass `null`.
7. Label and value pairs (stat, detail row, amount) are merged into one node with a natural sentence ("Spent, ₹12,400").
8. Visual-only meaning (colour, today marker, trend arrow, unread dot) is also in text or state description.
9. Touch targets ≥ `Weave.size.touchMin` (48dp) using `weaveInteractive` to extend small visuals.
10. Charts and other drawings take a required `description: String` and expose per-item values (C12 checks this).
11. Loading placeholders hide what they cover (`weaveHidden()`), and announce "Loading" once.
12. Content behind an open modal overlay is hidden from accessibility (the overlay window does this; custom panels must use `weaveHidden`).
13. Font scale 2.0 must not clip text or overlap controls. Single-line text ellipsizes; multi-line text grows.

## C9. KDoc format

```kotlin
/**
 * One sentence saying what it is, in plain words. A second sentence on when to use it.
 *
 * Use it for … . Don't use it for … — use [WeaveOther] instead.
 *
 * @param value …
 * @param modifier applied to the outer surface.
 * @param … every parameter, including the trailing slot.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.2.0", keywords = ["otp", "verification code", "pin"])
@Composable
public fun WeaveCodeField(…)
```

- Every `@param`. No `TODO`. Mention the default's meaning when it is not obvious.
- `keywords`: 3–8 lowercase words an app developer would search for. They feed `docs/index.md`, which agents use to find components. Include domain words here (e.g. "transaction", "task") even though names are form-based.
- Templates use `@WeaveTemplate(WeaveTemplateKind.X, since = "0.2.0", keywords = [...])`.
- Redesigned components keep their original `since` and add `@WeaveChanged("0.2.0", "what changed")` (annotation from P0-02).

## C10. Preview format

In the component file, one private preview per main state group:

```kotlin
@Preview
@Composable
private fun WeaveThingPreview() {
    WeavePreview { WeaveThing(/* default state */) }
}
```

Previews are for Android Studio only; screenshots come from tests.

## C11. Catalog demo format

`CAT/demos/WeaveThingDemo.kt`:

```kotlin
package com.muthukumar.weave.catalog.demos

@Composable
internal fun WeaveThingDemo() {
    DemoColumn {                       // from catalog: scrolling column with gutter
        DemoSection("Variants") { … }  // one section per axis: Variants, Sizes, States, Slots, Adaptive, Motion
        DemoSection("States") { … }
    }
}
```

- `DemoColumn` and `DemoSection` are catalog helpers created by P0-02. Interactive demos hold their own `remember` state.
- Show **every** variant, size and state in your package's "Catalog" list, with realistic English copy (short, sentence case, no lorem ipsum).
- Overlays: use `OverlayDemo("Open thing") { open, close -> … }`.
- The demo test `WeaveThingDemoTest.kt` calls `compose.weaveRenderCheck(TestThemes.all) { WeaveThingDemo() }` (renders in every theme and mode, fails on exceptions and on `assertWeaveA11y` errors).

## C12. Tests

`WeaveThingTest.kt` contains, at minimum:

1. **Snapshots**: `compose.weaveSnapshot("WeaveThing", weaveVariants(TestThemes.all)) { … }` for the default state (3 themes × 2 modes × font scale 1.0 and 2.0 = 12 images). Add one snapshot per meaningful state or variant group, named `WeaveThing_<state>`. Overlays use `weaveWindowSnapshot`.
2. **Adaptive**: components that change by window class add `weaveVariants(TestThemes.all, fontScales = listOf(1f), widths = WeaveTestWidth.all)`.
3. **Focus**: interactive components add one `weaveKeyboardFocusSnapshot` of the focused state.
4. **Accessibility**: `compose.setWeaveContent { … }; compose.assertWeaveA11y()` for every state demoed, plus explicit assertions for the semantics your spec lists (role, state description, heading, live region, custom actions).
5. **Behaviour**: every callback fires with the right value; disabled blocks input; limits clamp; state transitions are correct. Use `performClick`, `performTouchInput`, `performKeyInput`, semantics actions.
6. **Reduce motion**: one test with `WeavePreview(reduceMotion = true)` asserting the end state is reached without animation frames (`mainClock.autoAdvance = false; advanceTimeByFrame()`).

## C13. Worker verify commands

Replace `M` with your module (`components`, `components-extended`, `components-data`, `templates`, `foundation`) and `WeaveThing` with each component you own.

```bash
# 1. Compiles
./gradlew :M:compileDebugKotlin

# 2. Record your snapshots, then LOOK at every image in M/src/test/snapshots/WeaveThing/
./gradlew :M:recordRoborazziDebug --tests '*WeaveThingTest'

# 3. All module tests and snapshots pass (yours and everyone else's)
./gradlew :M:testDebugUnitTest :M:verifyRoborazziDebug

# 4. Demo renders in every theme with no a11y errors
./gradlew :catalog:testDebugUnitTest --tests '*WeaveThingDemoTest'

# 5. Lint (with Weave rules) and recomposition stability
./gradlew :M:lintDebug :M:weaveStabilityCheck

# 6. Source rules and docs freshness, using locally regenerated (uncommitted) docs and API dumps
./gradlew weaveDocs :M:weaveAbiUpdate :architecture:test
git restore docs/components.md docs/components.json docs/index.md M/api/
```

Recording always succeeds. Step 2 only counts if you looked at the images and they match the spec. Opus will look too.

## C14. Common acceptance criteria (apply to every package)

- [ ] Only owned files changed (`git diff --name-only main...HEAD` ⊆ owned list).
- [ ] Public API matches the package spec exactly (names, parameter order, defaults, types).
- [ ] KDoc complete per C9, with `@WeaveComponent`/`@WeaveTemplate` and keywords.
- [ ] No literals (C6), no banned APIs (C16), no new dependencies.
- [ ] Every state in the spec is implemented, previewed and in the demo.
- [ ] Snapshots recorded for default + each state group + font scale 2.0 + (if adaptive) widths; images reviewed.
- [ ] A11y: `assertWeaveA11y` passes in all demo states; spec's semantics asserted.
- [ ] Reduce-motion test passes.
- [ ] All six C13 steps pass.
- [ ] Done report filled in (C17).

## C15. Stop and report (do not work around)

Stop, commit what you have on your branch, and file a done report with `Status: BLOCKED` when:

- A frozen contract (Part 3) or another package's published API is wrong, missing or insufficient.
- You need a new token, icon role, motion member, haptic, colour role or dependency.
- You need to edit a file you don't own (other than listing a shared-file request).
- The spec contradicts itself or the identity rules, or two requirements cannot both be met.
- A verify step fails because of code you don't own.
- You would exceed one session.

Never: change a frozen signature, copy a private helper out of another file, add a "temporary" literal, suppress a lint rule, mark a test `@Ignore`, or delete snapshots you didn't create.

## C16. Banned practices

- Hardcoded colours, dp, sp, alpha, durations, springs, easings, radii, fractions (C6).
- `Modifier.clickable/combinedClickable/toggleable/selectable/background/border/shadow/indication`, Material components or `MaterialTheme` reads (Material 3 is internal plumbing in `WeaveTheme` only).
- New Gradle dependencies, new modules, new source sets.
- Reading animated values in composition; allocating in draw lambdas; unstable parameters (lists must be `List` of `@Immutable` types; use `ImmutableList` only if already in use — it is not, so don't).
- `LaunchedEffect` loops for animation (use `Weave.motion` loops).
- `remember { mutableStateOf() }` for state the caller owns.
- Editing files outside your package; formatting other files; renaming files you don't own.
- English strings in code except as parameter defaults or a11y labels (C4.10).
- `left`/`right` layout APIs.
- `@Suppress` of Weave lint rules; `@Ignore` on tests.

## C17. Done report template

Write this as the last message of your session and also save it as `reports/<PKG-ID>.md` on your branch (that file is always owned by you).

```markdown
# Done report — <PKG-ID> <title>
Status: DONE | BLOCKED | PARTIAL
Branch: pkg/<PKG-ID>   Last commit: <sha>

## Files changed
- <path> — created | edited | deleted

## Public API added / changed / removed
- <signature> — added | changed (was: …) | removed

## Shared-file requests (Opus applies; copy exactly)
### CatalogEntries.kt / TemplateEntries.kt / FlowEntries.kt
- import: `…`
- entry: `…`
### docs/migration-0.2.md
- `<Old API>` → `<New API>`: <one-line how to migrate>
### SPEC.md › Component Tiers
- <tier>: add `<Name>` | remove `<Name>`
### lint MaterialDetector REPLACEMENTS
- `<Material component>` → `<Weave component>`
### tokens/*.tokens.json (Phase 0 only)
- <file>: <json path> = <value>
### Other
- …

## Verify results
| Step | Command | Result |
|---|---|---|
| 1–6 | … | pass/fail + note |

## Snapshots reviewed
- <list of image folders> — looked at: yes. Notes on anything that looks off.

## Deviations from spec
- <what, why> (or "None")

## Open questions for Opus
- … (or "None")
```

---

## 3.1 F-contracts

### F-COL — Colour roles

Added to `WeaveColors` (generated from tokens; foundation `F/WeaveColors.kt`):

```kotlin
public val dangerText: Color      // status ink on any ground
public val successText: Color
public val warningText: Color
public val infoText: Color
public val highlight: Color       // ground behind search matches
public val chartGrid: Color
public val chartAxis: Color
public val codeInline: Color
public val codeInlineGround: Color
public val diffAddedGround: Color
public val diffRemovedGround: Color
public val syntaxKeyword: Color
public val syntaxString: Color
public val syntaxNumber: Color
public val syntaxComment: Color
public val syntaxType: Color
public val syntaxFunction: Color
public val trendUp: Color
public val trendDown: Color
// REMOVED: accentPressed
```

Derivations when omitted in JSON (implemented in build-logic, same mixing function as today):

| Role | Derivation |
|---|---|
| `xText` (x ∈ danger, success, warning, info) | first `mix(x → text, t)` for t = 0, 0.05, … 1.0 that reaches ≥ 4.5:1 against `xSubtle`, `background`, `surface` and `surfaceOverlay` |
| `highlight` | `mix(background → warning, 0.24)` |
| `chartGrid` | `divider` |
| `chartAxis` | `textTertiary` |
| `codeInline` | `accentText` |
| `codeInlineGround` | `accentSubtle` |
| `diffAddedGround` | `successSubtle` |
| `diffRemovedGround` | `dangerSubtle` |
| `syntaxKeyword` / `String` / `Number` / `Comment` / `Type` / `Function` | `accentText` / `successText` / `warningText` / `textTertiary` / `infoText` / `text` |
| `trendUp` / `trendDown` | `successText` / `dangerText` |

New validator rules (build fails if broken): every `xText` ≥ 4.5 on `xSubtle`, `background`, `surface`, `surfaceOverlay`; `borderStrong` ≥ 3.0 on `surface` and `surfaceRaised`; `text` ≥ 4.5 on `highlight`; each `syntax*` ≥ 4.5 on `surfaceRaised`; `focusRing` ≥ 3.0 on `background` and `surface`.

`WeaveTone.colors()` now returns content = the `*Text` role (Neutral → `textSecondary`, Accent → `accentText`). New helper:

```kotlin
public fun WeaveColors.contentOn(ground: Color): Color   // black or white, whichever contrasts more; for solid status fills
```

Token JSON changes (Opus applies, values pre-computed):

| File | Change |
|---|---|
| all four | delete `accentPressed` |
| `northstar` `geistLight` | `borderStrong` `#8F8F8F` → `#898989` (2.91 → 3.15 on `surfaceRaised`) |
| `tide` `pool` | `borderStrong` `#5F6461` → `#666A67` (2.87 → 3.15) |
| `tide` `foam` | `borderStrong` `#8A8578` → `#847F73` (2.95 → 3.20 on `surface`) |
| `quill` `dark` | `borderStrong` `#63625C` → `#72716B` (2.51 → 3.14) |
| `quill` `dark` | `codeInline` `#75A6E2`, `codeInlineGround` `#202C3B`, `chartGrid` `#2A2A27` (moved from extras) |
| `quill` `light` | `codeInline` `#1F63BE`, `codeInlineGround` `#E8EEF8`, `chartGrid` `#E4E3DE` (moved from extras) |
| `quill` extras | delete `codeInline`, `codeInlineGround`, `diffAdded`, `chartGrid` |

If any derived `*Text` or syntax role still fails a rule after derivation, the build reports the theme/mode/role; P0-04 then requests an explicit JSON value (choose the derivation output that passes, mixing further toward `text`).

### F-TYPE — Type

```kotlin
public val figure: TextStyle   // added to WeaveType
```

| Theme | `figure` |
|---|---|
| northstar | sans 24/30 w600 ls -0.4 tnum |
| tide | serif 28/32 w400 tnum |
| quill | sans 24/30 w600 ls -0.3 tnum |
| template | sans 24/30 w600 tnum |

Validator: `figure`, `numeral`, `mono`, `code` must enable `tnum`. Usage: KPI values, totals, timer digits, amount headers.

### F-SHAPE — Shapes

```kotlin
public val round: Shape        // CircleShape in every theme
```
`indicator` KDoc corrected to: "checkbox, inline code, link focus, tooltip". Rule: `round` for circles by meaning (avatar, status/presence dot, radio, page dot, timeline node, spinner cap, color dot); `pill` for controls.

### F-SPACE — Space

```kotlin
public val cardInset: Dp       // northstar 16, tide 20, quill 16, template 16
```
`WeaveCard` and every card-like container pad with `cardInset`. `sectionGap` separates sections in templates; `rowGap` separates stacked cards in feeds and boards.

### F-SIZE — Size (all themes identical unless noted)

```kotlin
// icons
public val iconXs: Dp          // 12
public val iconXl: Dp          // 32
// avatars
public val avatarXs: Dp        // 24
public val avatarSm: Dp        // 32
public val avatarMd: Dp        // 40
public val avatarLg: Dp        // 56
public val avatarXl: Dp        // 80
// control visuals (touch targets stay ≥ touchMin)
public val controlSm: Dp       // 32  small button, chip, small icon button circle
public val controlMd: Dp       // 44  icon button circle, segmented
public val controlLg: Dp       // 56  large button, FAB min height
// layout widths
public val railWidth: Dp       // 80
public val listPaneWidth: Dp   // 360
public val contentMaxWidth: Dp // 640
public val readingMaxWidth: Dp // 720
public val dialogMaxWidth: Dp  // 432
public val snackbarMaxWidth: Dp// 504
public val sheetMaxWidth: Dp   // 640
public val drawerMaxWidth: Dp  // 360
```

### F-METRICS — `Weave.metrics` (new `WeaveMetrics`, `@Immutable`)

```kotlin
public val sheetMaxHeight: Float       // 0.92
public val sheetDismissDistance: Float // 0.18
public val drawerWidth: Float          // 0.87  (capped by size.drawerMaxWidth)
public val swipeThreshold: Float       // 0.35
public val swipeSecondStage: Float     // 0.70  (two-stage swipe)
public val swipeIconGrowth: Float      // 0.20
public val pullResistance: Float       // 0.5
public val pullMaxOvershoot: Float     // 1.5
public val carouselScale: Float        // 0.08
public val reorderLiftScale: Float     // 1.02
public val thumbnailRatio: Float       // 4f / 3f
public val mediaRatio: Float           // 16f / 9f
public val chartBarWidth: Float        // 0.56
public val chartBarCorner: Float       // 0.25
public val heatmapGap: Float           // 0.14
public val sliderThumbRatio: Float     // 0.2  (thumb = height × ratio)
public val navLabelMaxScale: Float     // 1.3
public val badgeMaxCount: Int          // 99
```

### F-OPACITY — `Weave.opacity`

```kotlin
public val hover: Float                 // 0.08 content-colour overlay
public val focus: Float                 // 0.12 (reserved for focus grounds; rings use stroke)
public val pressed: Float               // 0.14 ripple
public val dragged: Float               // 0.16
public val dimmed: Float                // 0.40 neighbouring carousel pages, de-emphasised items
public val track: Float                 // 0.18 spinner track
public val tileGround: Float            // 0.14 icon tile ground
public val skeletonHighlightLight: Float// 0.09
public val skeletonHighlightDark: Float // 0.16
public val thinkingMin: Float           // 0.40
```

### F-STROKE — `Weave.stroke`

```kotlin
public val hairline: Dp    // 1 px (resolved per density)
public val emphasis: Dp    // 2dp: checkbox, selected swatch, today ring, selected card
public val focus: Dp       // 2dp: focus-visible ring and text-field focus/error
public val chartLine: Dp   // 2dp
public val icon: Float     // 1.75 on the 24-unit grid
```

### F-TIMING — `Weave.timing` (milliseconds, `Long`)

```kotlin
public val snackbarShort: Long     // 4_000
public val snackbarLong: Long      // 8_000 (snackbar with an action)
public val confirmHold: Long       // 1_800 ("Copied")
public val tooltipHold: Long       // 1_500
public val undoWindow: Long        // 8_000 (countdown on undo)
public val searchDebounce: Long    // 250
public val secretAutoHide: Long    // 30_000
public val resendCooldown: Long    // 30_000
```

### F-Z — Local z-order

```kotlin
public object WeaveZ { const val content = 0f; const val raised = 1f; const val sticky = 2f; const val inlineOverlay = 3f; const val dragging = 4f }
```
Overlays still order by their own window; `WeaveZ` is only for `Modifier.zIndex` inside one layout.

### F-WINDOW — Window and adaptive

```kotlin
public enum class WeaveWidthClass { Compact, Medium, Expanded }     // < 600, 600–839, ≥ 840 dp
public enum class WeaveHeightClass { Compact, Medium, Expanded }    // < 480, 480–899, ≥ 900 dp

@Immutable
public data class WeaveWindow(
    val width: WeaveWidthClass,
    val height: WeaveHeightClass,
    val widthDp: Dp,
    val heightDp: Dp,
    val pointer: Boolean,   // true after a mouse/trackpad/stylus-hover event, false after the next touch
    val keyboard: Boolean,  // hardware keyboard attached (Configuration.keyboard != KEYBOARD_NOKEYS && hardKeyboardHidden == NO)
)

// Weave.window — provided by WeaveTheme from LocalWindowInfo.containerSize and input observation at the root.
public fun Modifier.weaveContentWidth(max: Dp = Weave.size.contentMaxWidth): Modifier  // fills width up to max, centred
```

`WeavePreview` and test helpers accept a forced `WeaveWindow`.

### F-MOTION — Motion additions (closed vocabulary grows by exactly three)

```kotlin
public fun flip(): FiniteAnimationSpec<Float>              // rotationY 0→180 using the gentle spring; reduce motion: instant crossfade of faces
public fun sharedBounds(): BoundsTransform                 // container transform for SharedTransitionLayout; gentle spring, enter easing for fades; reduce motion: crossDissolve
public fun countdown(durationMillis: Long): FiniteAnimationSpec<Float>  // linear progress over time; still runs under reduce motion (it carries meaning)
```
`CatalogSmokeTest` motion count: 19 → 22. `SPEC.md › Motion` gains the three rows (Opus).

### F-ICONS — Icon roles

New roles on `Weave.icons` (role → Lucide 0.468.0 name). A worker on P0-08 verifies every name exists; if one doesn't, it uses the closest existing glyph and lists the substitution.

```
heart→heart  bookmark→bookmark  comment→message-circle  reply→corner-up-left  repost→repeat-2
mention→at-sign  hash→hash  reaction→smile-plus  image→image  video→video  play→play  pause→pause
volume→volume-2  mapPin→map-pin  qrCode→qr-code  fingerprint→fingerprint  face→scan-face  key→key-round
shield→shield-check  wallet→wallet  card→credit-card  receipt→receipt  trendUp→trending-up
trendDown→trending-down  incoming→arrow-down-left  outgoing→arrow-up-right  chartBar→chart-column
chartPie→chart-pie  list→list  grid→layout-grid  board→square-kanban  timer→timer  flag→flag
success→circle-check  error→circle-x  alert→circle-alert  pending→circle-dashed  cloud→cloud
cloudOff→cloud-off  sun→sun  moon→moon  system→monitor-smartphone  terminal→square-terminal
code→code  bot→bot  sparkles→sparkles  users→users  userPlus→user-plus  signIn→log-in  plug→plug
sliders→sliders-horizontal  dragHandle→grip-vertical  expand→maximize-2  collapse→minimize-2
zoomIn→zoom-in  zoomOut→zoom-out  undo→undo-2  redo→redo-2  bold→bold  italic→italic
strikethrough→strikethrough  listOrdered→list-ordered  listChecks→list-checks  quote→quote
heading→heading  keyboard→keyboard  command→command  help→circle-help  award→award  flame→flame
target→target  layers→layers  inbox→inbox  phone→phone  arrowUp→arrow-up  arrowDown→arrow-down
panel→panel-left  diff→git-compare  crop→crop  rotate→rotate-cw  palette→palette  backspace→delete
```

Filled variants (generator flag `fill: true`, stroke kept): `heartFilled`, `starFilled`, `bookmarkFilled`, `thumbsUpFilled`, `thumbsDownFilled`. Themes that replace the icon set must supply them (fallback: the outline icon).

### F-INTERACT — Layer 0 interaction

Changes to existing primitives (backward-compatible except where marked):

```kotlin
public sealed interface WeaveAction {
    public data class Click(
        val onClick: () -> Unit,
        val onLongClick: (() -> Unit)? = null,       // NEW: also fires on secondary (right) click when pointer present
        val onDoubleClick: (() -> Unit)? = null,     // NEW
        val label: String? = null,                   // NEW: a11y action label ("Open", "Edit")
    ) : WeaveAction
    public data class Toggle(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : WeaveAction           // unchanged
    public data class TriState(val state: ToggleableState, val onClick: () -> Unit) : WeaveAction                  // NEW
    public data class Select(val selected: Boolean, val onSelect: () -> Unit, val role: WeaveSelectRole = WeaveSelectRole.Radio) : WeaveAction  // role NEW
    public data class Expand(val expanded: Boolean, val onExpandedChange: (Boolean) -> Unit) : WeaveAction         // NEW: Button role + expand/collapse semantics
}
public enum class WeaveSelectRole { Radio, Tab, Option }   // Option = list/menu option (RadioButton role + "Selected" state)
```

- **Focus-visible ring**: every `WeaveSurface` with an action, and `Modifier.weaveInteractive`, collects `FocusInteraction`. When focused **and** `LocalInputModeManager.current.inputMode == InputMode.Keyboard`, the surface's single border line is drawn at `stroke.focus` width in `colors.focusRing` (a surface with no border gains one). No second outline is ever drawn. Text fields already behave this way.
- **Hover layer**: when `Weave.window.pointer` is true, `HoverInteraction.Enter` draws `contentColor` at `opacity.hover` over the ground, faded with `motion.color()`.
- **`WeaveLift.Dragging`** (new enum member): `borders` → hairline `borderStrong`; `tonal` → ground raised to `surfaceOverlay` + hairline `border`; `shadows` → 12dp shadow. Combined with `metrics.reorderLiftScale` by callers.

### F-A11Y — Accessibility modifiers (foundation)

```kotlin
public fun Modifier.weaveHeading(): Modifier
public fun Modifier.weaveLiveRegion(assertive: Boolean = false): Modifier
public fun Modifier.weaveHidden(hidden: Boolean = true): Modifier       // removes the subtree from a11y when hidden
public fun Modifier.weaveA11yActions(actions: List<WeaveA11yAction>): Modifier
public fun Modifier.weaveStateDescription(text: String): Modifier

@Immutable public data class WeaveA11yAction(val label: String, val onAction: () -> Unit)
```

### F-FIELD — `WeaveBasicField` (foundation)

```kotlin
@Composable
public fun WeaveBasicField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.type.body,
    color: Color = Weave.colors.text,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    semanticLabel: String? = null,     // read before the value ("Email, edit box")
    semanticHelper: String? = null,    // read after the value
    semanticError: String? = null,     // sets error() semantics when non-null
    contentType: ContentType? = null,  // autofill hint (Username, Password, NewPassword, EmailAddress, SmsOtpCode, …)
    interactionSource: MutableInteractionSource? = null,
    decoration: @Composable (innerField: @Composable () -> Unit) -> Unit = { it() },
)
// + identical overload taking value: String / onValueChange: (String) -> Unit
```
Cursor brush = `focusRing`; selection colours from `selection`; disabled ink `textDisabled`; placeholder is drawn by callers inside `decoration` and is never the label.

### F-OVERLAY — Overlay primitives (moved public into foundation)

```kotlin
@Stable public class WeaveOverlayTransition {   // read in draw/layout only
    public val visible: Boolean                  // target
    public val progress: Float                   // 0 closed … 1 open
    public val isIdleClosed: Boolean             // fully closed; window can be removed
}

@Composable
public fun WeaveOverlayWindow(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBack: Boolean = true,
    leavesFieldBelow: Boolean = false,           // IME handling as today
    paneTitle: String? = null,                   // a11y pane title
    content: @Composable (WeaveOverlayTransition) -> Unit,
)

@Composable
public fun WeaveScrimAndPanel(
    transition: WeaveOverlayTransition,
    onScrimClick: (() -> Unit)?,                 // null = scrim not dismissible
    alignment: Alignment,
    spec: WeaveTransitionSpec,                   // a Weave.motion transition (modalSheet(), dialog(), …)
    modifier: Modifier = Modifier,
    scrim: Boolean = true,                       // false = non-modal (no scrim, content behind interactive)
    panel: @Composable () -> Unit,
)

public sealed interface WeavePopupPosition {
    public data object Auto : WeavePopupPosition       // below if room, else above
    public data object Below : WeavePopupPosition
    public data object Above : WeavePopupPosition
    public data class AtOffset(val offset: IntOffset) : WeavePopupPosition   // context menu at pointer, relative to anchor
}

@Composable
public fun WeavePopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    position: WeavePopupPosition = WeavePopupPosition.Auto,
    matchAnchorWidth: Boolean = false,
    focusable: Boolean = true,
    content: @Composable (WeaveOverlayTransition) -> Unit,   // uses motion.popover(origin) by default via WeavePopupPanel
)

@Composable
public fun WeavePopupPanel(transition: WeaveOverlayTransition, modifier: Modifier = Modifier, minWidth: Dp = Dp.Unspecified, content: @Composable ColumnScope.() -> Unit)   // overlay surface, lift Overlay, shape control

@Composable
public fun <T : Any> rememberWhileOpen(visible: Boolean, value: T?): T?   // keeps the last non-null value while the overlay animates out
```
`WeaveTransitionSpec` is whatever type the existing transition members return (unchanged); P0-10 names it publicly if it is internal today. Core's existing `OverlayWindow`/`ScrimAndPanel` callers move to these.

### F-SELECT — Selection mode

```kotlin
@Stable
public class WeaveSelectionState<K : Any> internal constructor(initial: Set<K>) {
    public val selected: Set<K>
    public val active: Boolean          // selection mode on (count > 0 or entered explicitly)
    public val count: Int
    public fun isSelected(key: K): Boolean
    public fun toggle(key: K)
    public fun select(key: K)
    public fun deselect(key: K)
    public fun selectAll(keys: Collection<K>)
    public fun enter()                  // mode on with nothing selected
    public fun clear()                  // empties and leaves the mode
}
@Composable public fun <K : Any> rememberWeaveSelectionState(initial: Set<K> = emptySet()): WeaveSelectionState<K>
```
System Back while `active` calls `clear()` (installed by whichever bar shows the selection).

### F-SCROLL — Scroll behaviour

```kotlin
@Stable
public class WeaveScrollBehavior internal constructor(/* … */) {
    public val nestedScrollConnection: NestedScrollConnection
    public val collapsedFraction: Float   // 0 = large title fully shown, 1 = collapsed; read in layout/draw
    public val scrolledUnder: Boolean     // content is under the top bar
    public val hiddenFraction: Float      // 0 = shown, 1 = hidden (hide-on-scroll bars and FAB)
}
@Composable
public fun rememberWeaveScrollBehavior(collapsible: Boolean = true, hideOnScroll: Boolean = false): WeaveScrollBehavior
```
Apps attach `Modifier.nestedScroll(behavior.nestedScrollConnection)` to the scrolling content and pass the behaviour to `WeaveTopBar`, `WeaveNavBar`, `WeaveFab`. Settling uses `motion.gentle()`; reduce motion snaps.

### F-FORMAT — `WeaveFormat` (foundation, pure Kotlin, English output)

```kotlin
public object WeaveFormat {
    public fun amount(minor: Long, currency: String, sign: WeaveSign = WeaveSign.Negative, compact: Boolean = false, locale: Locale = Locale.getDefault()): String
    public fun amount(value: BigDecimal, currency: String, sign: WeaveSign = WeaveSign.Negative, compact: Boolean = false, locale: Locale = Locale.getDefault()): String
    public fun number(value: Double, decimals: Int = 0, compact: Boolean = false, locale: Locale = Locale.getDefault()): String   // compact: 1.2K, 3.4M
    public fun percent(fraction: Double, decimals: Int = 0, signed: Boolean = false): String
    public fun fileSize(bytes: Long): String                      // "940 B", "1.4 MB"
    public fun duration(duration: Duration, style: WeaveDurationStyle = WeaveDurationStyle.Short): String
    public fun relativeDate(date: LocalDate, today: LocalDate = LocalDate.now()): String  // Today, Tomorrow, Yesterday, weekday within ±6 days, "12 Dec", "12 Dec 2027"
    public fun relativeTime(instant: Instant, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String  // Just now, 5m ago, 2h ago, Yesterday, 12 Dec
    public fun time(time: LocalTime, is24Hour: Boolean): String
    public fun dateRange(range: WeaveDateRange, today: LocalDate = LocalDate.now()): String   // "12–18 Dec", "28 Dec – 3 Jan 2027"
}
public enum class WeaveSign { Negative, Always, Never }          // Negative: "−₹1,200" only for negatives (U+2212); Always: "+₹1,200"
public enum class WeaveDurationStyle { Short, Long, Clock }      // "1h 20m" / "1 hour 20 minutes" / "1:20:00"
```
Currency symbols and grouping come from `java.util.Currency` and `NumberFormat` for the locale (Indian grouping for `en-IN`).
Compact form (owner, 2026-12-14): rupee amounts use K, L, Cr in every locale (`₹15K`, `₹1.5L`, `₹2.3Cr`); so does `number` when the locale's country is India. Everything else uses K, M, B.

### F-MODELS — Shared models (foundation)

```kotlin
@Immutable public data class WeaveDateRange(val start: LocalDate, val endInclusive: LocalDate)

public enum class WeaveStatus { Idle, Pending, Running, Success, Warning, Failed, Cancelled, Blocked }
public val WeaveStatus.tone: WeaveTone        // Idle/Cancelled→Neutral, Pending/Running→Info, Success→Success, Warning/Blocked→Warning, Failed→Danger
public val WeaveStatus.icon: ImageVector @Composable get   // pending, spinner-free running icon (refresh), success, alert, error, close, lock
public val WeaveStatus.label: String          // "Idle", "Pending", "Running", "Done", "Warning", "Failed", "Cancelled", "Blocked"

public sealed interface WeaveLoadState {
    public data object Idle : WeaveLoadState
    public data object Loading : WeaveLoadState
    public data class Error(val message: String) : WeaveLoadState
    public data object End : WeaveLoadState
}

@Immutable public data class WeaveIconAction(   // MOVED from Core to foundation, same fields + enabled
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
)

public sealed interface WeaveBadgeValue {          // replaces WeaveNavBadge (BREAK)
    public data object Dot : WeaveBadgeValue
    public data class Count(val count: Int) : WeaveBadgeValue   // shows "99+" above metrics.badgeMaxCount
}
public val WeaveBadgeValue.description: String     // "New" / "3 new" / "99+ new"

public enum class WeaveSortDirection { Ascending, Descending }   // used by WeaveTable and WeaveSortControl
```

### F-BADGE — `WeaveBadgedBox` (core, implemented in P0-11 so Wave 1 can share it)

```kotlin
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["badge", "count", "unread", "notification dot"])
@Composable
public fun WeaveBadgedBox(
    badge: WeaveBadgeValue?,          // null = no badge (animates out)
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,  // icon, avatar, icon button
)
```
Dot: 8dp `round` in `danger`; Count: `caption` in `contentOn(danger)` on `danger`, min 16dp, `pill`. Anchored to the content's top-end corner, offset so it overlaps by a quarter of its size. Appends `badge.description` to the merged content description. Appears with `motion.enter()` + scale from 0.8; count changes roll via `numberRoll`.

### F-REORDER — Reorder in any lazy list (foundation)

```kotlin
@Stable public class WeaveReorderState internal constructor(/* … */) {
    public val draggingKey: Any?
    public val isDragging: Boolean
}

@Composable
public fun rememberWeaveReorderState(
    listState: LazyListState,
    onMove: (fromKey: Any, toKey: Any) -> Unit,          // called as the item crosses neighbours
    onDrop: (key: Any) -> Unit = {},
    canMove: (fromKey: Any, toKey: Any) -> Boolean = { _, _ -> true },  // e.g. keep inside a section
): WeaveReorderState

public fun Modifier.weaveReorderItem(state: WeaveReorderState, key: Any, scope: LazyItemScope, label: String): Modifier
//  lift (WeaveLift.Dragging + metrics.reorderLiftScale), follows finger, placement animation via animateWeaveItem,
//  a11y actions "Move <label> up" / "Move <label> down"
public fun Modifier.weaveReorderHandle(state: WeaveReorderState, key: Any): Modifier       // drag starts at once from the handle
public fun Modifier.weaveReorderLongPress(state: WeaveReorderState, key: Any): Modifier    // drag starts after long press anywhere on the item
```
Auto-scroll when the dragged item is within `size.touchMin` of the list edge. Haptics: `longPress()` on pick-up, `tick()` per neighbour crossed, `gestureEnd()` on drop.

### F-DND — Cross-container drag (foundation)

```kotlin
@Stable public class WeaveDragDropState<K : Any, C : Any> internal constructor(/* … */) {
    public val draggingKey: K?
    public val sourceContainer: C?
    public val targetContainer: C?
    public val targetIndex: Int?
}

@Composable
public fun <K : Any, C : Any> rememberWeaveDragDropState(
    onDrop: (key: K, from: C, to: C, index: Int) -> Unit,
    canDrop: (key: K, to: C) -> Boolean = { _, _ -> true },
): WeaveDragDropState<K, C>

public fun <K : Any, C : Any> Modifier.weaveDragSource(state: WeaveDragDropState<K, C>, key: K, container: C, label: String, a11yTargets: List<Pair<String, C>> = emptyList()): Modifier   // long press to lift; one a11y action "Move <label> to <name>" per target
public fun <K : Any, C : Any> Modifier.weaveDropContainer(state: WeaveDragDropState<K, C>, container: C, listState: LazyListState, label: String): Modifier  // computes targetIndex, auto-scrolls

@Composable
public fun <K : Any, C : Any> WeaveDragOverlay(state: WeaveDragDropState<K, C>, modifier: Modifier = Modifier, content: @Composable (K) -> Unit)  // the lifted copy following the finger; place once at the root of the drag area
```
An a11y move drops the item at the end of the target container.

### F-CHART — Chart core (`components-data`, public)

```kotlin
public enum class WeaveSeriesStyle { Solid, Dashed }   // Dashed = comparison period

@Immutable public data class WeaveSeries(
    val name: String,
    val values: List<Float?>,          // null = gap
    val color: Color = Color.Unspecified,   // Unspecified = palette by index
    val style: WeaveSeriesStyle = WeaveSeriesStyle.Solid,
)

@Immutable public data class WeaveAxis(
    val show: Boolean = true,
    val ticks: Int = 4,
    val min: Float? = null,            // null = nice auto, includes 0
    val max: Float? = null,
    val format: (Float) -> String = { WeaveFormat.number(it.toDouble(), compact = true) },
)

public sealed interface WeaveChartStatus {
    public data object Ready : WeaveChartStatus
    public data object Loading : WeaveChartStatus                // skeleton plot
    public data class Empty(val message: String = "No data yet") : WeaveChartStatus
}

public fun weaveNiceTicks(min: Float, max: Float, count: Int): List<Float>   // includes 0 when range crosses it

@Stable public class WeaveChartInspection internal constructor() { public val index: Int? }
@Composable public fun rememberWeaveChartInspection(): WeaveChartInspection

@Composable
public fun WeaveChartFrame(
    description: String,                       // required a11y summary
    xLabels: List<String>,
    yAxis: WeaveAxis,
    yRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    height: Dp = Weave.space.space18 * 2,
    status: WeaveChartStatus = WeaveChartStatus.Ready,
    inspection: WeaveChartInspection? = null,  // null = no touch inspection
    pointCount: Int = xLabels.size,
    pointDescription: (Int) -> String = { "" },// per-index a11y text, exposed as traversable nodes
    tooltip: (@Composable (index: Int) -> Unit)? = null,
    plot: DrawScope.(area: WeaveChartArea) -> Unit,
)

@Immutable public data class WeaveChartArea(val plot: Rect, val xFor: (index: Int) -> Float, val yFor: (value: Float) -> Float)

@Composable public fun WeaveChartLegend(series: List<WeaveSeries>, modifier: Modifier = Modifier)
@Composable public fun WeaveChartTooltip(title: String, rows: List<Pair<WeaveSeries, String>>, modifier: Modifier = Modifier)
public fun WeaveColors.seriesColor(series: WeaveSeries, index: Int): Color   // Unspecified → paletteColor(index)
```
Grid uses `chartGrid` at `stroke.hairline`, axis labels `caption` in `chartAxis`, lines `stroke.chartLine`. Inspection: press-and-drag selects nearest index, draws a vertical guide in `border`, shows `tooltip` above the plot; haptic `tick()` per index change.

### F-TEST — Testing helpers (`testing` module)

```kotlin
public enum class WeaveTestWidth(val width: Dp, val height: Dp) { Phone(411.dp, 891.dp), PhoneLandscape(891.dp, 411.dp), Foldable(673.dp, 841.dp), Tablet(1280.dp, 800.dp);
    public companion object { public val all: List<WeaveTestWidth> } }

public fun weaveVariants(themes: List<TestTheme>, fontScales: List<Float> = listOf(1f, 2f), widths: List<WeaveTestWidth> = listOf(WeaveTestWidth.Phone)): List<WeaveVariant>
public fun ComposeContentTestRule.setWeaveContent(theme: TestTheme = TestThemes.default, window: WeaveTestWidth = WeaveTestWidth.Phone, reduceMotion: Boolean = false, content: @Composable () -> Unit)
public fun ComposeContentTestRule.assertWeaveA11y()          // fails on: clickable without role/label; image without description not hidden; touch target < 48dp; text clipped at current scale; duplicate focus order
public fun ComposeContentTestRule.weaveRenderCheck(themes: List<TestTheme>, content: @Composable () -> Unit)   // renders each theme × mode, runs assertWeaveA11y
public fun ComposeContentTestRule.weaveKeyboardFocusSnapshot(name: String, tag: String, themes: List<TestTheme> = TestThemes.all, content: @Composable () -> Unit)  // keyboard input mode, focuses node with testTag
```
File names for width variants: `<theme>_<mode>_font<scale>_<width>.png` (Phone omitted for backward compatibility).

### F-ANNOT — Annotations, categories, registries

```kotlin
public annotation class WeaveComponent(val category: WeaveCategory, val since: String, val keywords: Array<String> = [])   // keywords NEW
public annotation class WeaveChanged(val version: String, val summary: String)                                           // NEW, repeatable
public annotation class WeaveTemplate(val kind: WeaveTemplateKind, val since: String, val keywords: Array<String> = [])  // NEW

public enum class WeaveCategory { Text, Actions, Inputs, Display, Layout, Feedback, Overlays, Navigation, Content, Media, Charts }  // +Content, Media, Charts
public enum class WeaveTemplateKind { Shell, Collection, Detail, Form, Settings, Search, Entry, Status, Conversation, Feed, Dashboard, Calendar, Board, Session, Utility }
```
Catalog registries with markers (Opus-owned shared files):

- `CAT/CatalogEntries.kt` — existing; entries call `<Name>Demo()`.
- `CAT/TemplateEntries.kt` — `TemplateEntry("WeaveListScreen", WeaveTemplateKind.Collection) { WeaveListScreenRecipe() }`, markers `// weave:template-imports`, `// weave:template-entries`.
- `CAT/FlowEntries.kt` — `FlowEntry("F1 Records CRUD") { RecordsCrudFlow() }`, markers `// weave:flow-imports`, `// weave:flow-entries`.

Docs generator writes `docs/components.md`, `docs/components.json` (now with templates and keywords) and `docs/index.md` ("I need … → use …", built from keywords, grouped by category, linking recipes and flows).

### F-MODULE — Module and build changes

- New module `templates` (`weave-templates` artifact, `com.muthukumar.weave.templates`), depends on `components`, `components-extended`, `components-data`, `foundation`; test deps as other tiers.
- `components-data` may depend on `components-extended` (A8). Architecture tests updated: `ext ↛ data`, nothing `→ tpl`, `core ↛ ext/data/tpl`.
- `newComponent --tier=core|extended|data|templates`; it now also creates `CAT/demos/<Name>Demo.kt` (or `CAT/recipes/<Name>Recipe.kt` for templates) and the demo test, and adds registry lines above the markers.
- `catalog` gains tabs **Templates** and **Flows**; the Components tab gains search over names and keywords.
- Version catalog publishes `weave-templates`.

## 3.2 C-contracts — target APIs of redesigned components (implemented in Wave 1)

Exception: C-COMPOSER is implemented in Wave 2 (W2-39), because it needs the Wave 1 chip.

Rule for all C-contracts: parameters not mentioned keep their current name, type, default and position; new parameters are **appended** before the trailing content slot in the order listed. "BREAK" marks changes that need a shim during Wave 1 (see W1-Z) and a migration note.

| ID | Component | Target |
|---|---|---|
| C-BUTTON | `WeaveButton` | `WeaveButtonSize` gains `Large` (controlLg, `bodyStrong`). Append `trailingIcon: ImageVector? = null`. |
| | `WeaveToggleButton` (new) | `(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier, checkedText: String = text, icon: ImageVector? = null, checkedIcon: ImageVector? = icon, size: WeaveButtonSize = Medium, enabled: Boolean = true)` — off = Secondary look, on = Tonal look; Toggle semantics. |
| C-ICONBUTTON | `WeaveIconButton` | Append `size: WeaveIconButtonSize = Medium` (`Small` = controlSm circle, iconSm; `Medium` = controlMd, iconMd), `loading: Boolean = false`, `badge: WeaveBadgeValue? = null`. |
| | `WeaveIconToggleButton` (new) | `(icon, contentDescription: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier, checkedIcon: ImageVector = icon, checkedTint: Color = Weave.colors.accentText, enabled = true, size = Medium, ground = true)` |
| | `WeaveIconButtonPair` | uses foundation `WeaveIconAction` (with `enabled`). |
| C-FAB | `WeaveFab` | Append `enabled: Boolean = true`, `scrollBehavior: WeaveScrollBehavior? = null` (hides with `hiddenFraction`, text collapses first when extended). |
| | `WeaveFabMenu` (new) | `(icon, contentDescription, expanded: Boolean, onExpandedChange: (Boolean) -> Unit, items: List<WeaveFabMenuItem>, modifier, scrollBehavior = null)`; `@Immutable data class WeaveFabMenuItem(val label: String, val icon: ImageVector, val onClick: () -> Unit)` |
| C-BADGE | `WeaveBadge` | Content colour = tone `*Text`; `solid` uses status fill + `contentOn`. No API change. (`WeaveBadgeValue` and `WeaveBadgedBox` are F-MODELS / F-BADGE.) |
| | `WeaveMetaChip` | Same signature; **look change**: no ground, icon + `caption`. |
| C-AVATAR | `WeaveAvatar` | **BREAK**: `size: Dp` → `size: WeaveAvatarSize = WeaveAvatarSize.Md` (`Xs, Sm, Md, Lg, Xl` → `size.avatar*`). Append `presence: WeavePresence = None` (`None, Online, Away, Busy, Offline`), `onEdit: (() -> Unit)? = null`. Shape `round`. |
| C-TEXTFIELD | `WeaveTextField` (both overloads) | Append `readOnly = false`, `maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE`, `maxLength: Int? = null` (counter + blocks extra input), `prefix: String? = null`, `suffix: String? = null`, `clearable: Boolean = false`, `success: Boolean = false`, `contentType: ContentType? = null`. Built on `WeaveBasicField`. |
| | `WeavePasswordField` (new) | `(value: String, onValueChange: (String) -> Unit, modifier, label: String? = "Password", placeholder: String? = null, helper: String? = null, error: String? = null, enabled = true, newPassword: Boolean = false, keyboardActions = KeyboardActions.Default)` |
| C-SEARCH | `WeaveSearchField` (query overload) | Append `onSearch: ((String) -> Unit)? = null` (IME search action), `label: String = placeholder` (a11y). Built on `WeaveBasicField`. |
| C-CHECK | `WeaveCheckbox` | Existing overload unchanged + append `error: Boolean = false`. New overload `(state: ToggleableState, onClick: () -> Unit, modifier, label: String? = null, enabled = true, error = false)`. |
| | `WeaveRadio` (new) | `(selected: Boolean, onClick: () -> Unit, modifier, enabled = true)` — `round`, 20dp, Select(Radio). |
| | `WeaveRadioList` | Append `enabled: (T) -> Boolean = { true }`. Role → RadioButton. |
| | `WeaveSwitch` | Append `label: String? = null` (a11y when standalone). |
| C-CHIP | `WeaveChip` | Append `enabled: Boolean = true`, `onRemove: (() -> Unit)? = null` (trailing × with its own 48dp target and description "Remove <text>"). |
| C-SEG | `WeaveSegmented` | **BREAK**: `(options: List<T>, selected: T, onSelect: (T) -> Unit, label: (T) -> String, modifier, icon: (T) -> ImageVector? = { null }, enabled: Boolean = true)`. Still 2–4 options (lint). |
| C-TABS | `WeaveTab` (new model) | `@Immutable data class WeaveTab(val label: String, val icon: ImageVector? = null, val badge: WeaveBadgeValue? = null, val enabled: Boolean = true)` |
| | `WeaveTabs` | **BREAK**: `(tabs: List<T>, selected: T, onSelect: (T) -> Unit, tab: (T) -> WeaveTab, modifier, scrollable: Boolean = false)` |
| | `WeaveTabPager` (new) | `(tabs: List<T>, selected: T, onSelect: (T) -> Unit, tab: (T) -> WeaveTab, modifier, scrollable = false, page: @Composable (T) -> Unit)` |
| C-NAV | `WeaveNavItem` | **BREAK**: `@Immutable data class WeaveNavItem<T : Any>(val key: T, val label: String, val icon: ImageVector, val selectedIcon: ImageVector = icon, val badge: WeaveBadgeValue? = null)` |
| | `WeaveNavBar` | **BREAK**: `(items: List<WeaveNavItem<T>>, selected: T, onSelect: (T) -> Unit, modifier, style: WeaveNavBarStyle = Docked, scrollBehavior: WeaveScrollBehavior? = null, action: WeaveIconAction? = null)`; `enum class WeaveNavBarStyle { Docked, Floating }`; `action` = Floating style's separate round button. |
| | `WeaveNavRail` (new) | `(items: List<WeaveNavItem<T>>, selected: T, onSelect: (T) -> Unit, modifier, header: (@Composable () -> Unit)? = null, footer: (@Composable () -> Unit)? = null)` |
| | `WeaveScaffold` | Append `navRail: @Composable () -> Unit = {}` (start edge), `contentWindowInsets: WindowInsets = WindowInsets.safeDrawing`, `scrollBehavior: WeaveScrollBehavior? = null`. |
| C-TOPBAR | `WeaveTopBar` | Append `scrollBehavior: WeaveScrollBehavior? = null`, `selection: WeaveTopBarSelection? = null`. `@Immutable data class WeaveTopBarSelection(val count: Int, val onClear: () -> Unit, val actions: List<WeaveIconAction> = emptyList(), val onSelectAll: (() -> Unit)? = null)` |
| C-LISTROW | `WeaveListRow` | Append `onLongClick: (() -> Unit)? = null`, `checked: Boolean? = null` (selection mode: leading checkbox, Toggle semantics), `emphasis: Boolean = false` (unread: `bodyStrong` title), `subtitleMaxLines: Int = 1` (max 2), `meta: (@Composable () -> Unit)? = null` (third line, a FlowRow of meta chips), `a11yActions: List<WeaveA11yAction> = emptyList()`. |
| C-GROUP | `LazyListScope.weaveGroup` (new) | `fun <T> LazyListScope.weaveGroup(key: Any, items: List<T>, itemKey: (T) -> Any, separator: WeaveGroupSeparator = Gap, dividerInset: Dp = 0.dp, itemContent: @Composable LazyItemScope.(T) -> Unit)` |
| | `LazyListScope.weaveSection` (new) | `fun LazyListScope.weaveSection(key: Any, title: String, sticky: Boolean = false, collapsed: Boolean? = null, onCollapsedChange: ((Boolean) -> Unit)? = null, count: Int? = null, trailing: (@Composable () -> Unit)? = null, content: LazyListScope.() -> Unit)` |
| | `WeaveSectionHeader` | Append `collapsed: Boolean? = null`, `onCollapsedChange: ((Boolean) -> Unit)? = null`, `count: Int? = null`. Heading semantics. |
| C-CARD | `WeaveCard` | Append `onLongClick: (() -> Unit)? = null`, `selected: Boolean = false` (emphasis border in `accent`), `enabled: Boolean = true`. Padding `cardInset`. |
| C-DIALOG | `WeaveDialog` | Append `confirmEnabled = true`, `confirmLoading = false`, `icon: ImageVector? = null`. Padding `sheetInset`. Title heading. |
| C-SHEET | `WeaveSheet` | Append `detents: Set<WeaveSheetDetent> = setOf(WeaveSheetDetent.Content)` (`Content, Half, Full`), `modal: Boolean = true`. On Medium/Expanded width the sheet is centred, max `sheetMaxWidth`. Title heading, pane title. |
| | `WeaveFullScreenSheet` | On Expanded width renders as a centred dialog-sized panel (`contentMaxWidth`, 92% height). No API change. |
| C-MENU | `WeaveMenu` | Append `position: WeavePopupPosition = Auto`. Built on `WeavePopup`. |
| | `WeaveMenuItem` | Append `enabled: Boolean = true`, `shortcut: String? = null`. Select(Option) semantics when `selected` is used. |
| | `WeaveMenuSection`, `WeaveMenuDivider`, `WeaveSubmenuItem` (new) | `WeaveMenuSection(title: String?, modifier, content: @Composable ColumnScope.() -> Unit)`; `WeaveMenuDivider(modifier)`; `WeaveSubmenuItem(text: String, modifier, icon: ImageVector? = null, enabled = true, content: @Composable ColumnScope.() -> Unit)` |
| | `Modifier.weaveContextMenu` (new) | `fun Modifier.weaveContextMenu(enabled: Boolean = true, label: String = "More options", content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit): Modifier` |
| C-SNACK | `WeaveSnackbarHostState.show` | Append `tone: WeaveTone = WeaveTone.Neutral`, `icon: ImageVector? = null`, `duration: WeaveSnackbarDuration = Auto` (`Auto, Short, Long, Indefinite`), `countdown: Boolean = false`. |
| | `WeaveSnackbar` | Append `tone`, `icon`, `countdownProgress: (() -> Float)? = null`. Live region. |
| | `WeaveBanner` | Live region; content uses `*Text`. No API change. |
| C-PROGRESS | `WeaveProgressBar` | **BREAK**: `progress: Float` → `progress: Float?` (null = indeterminate). Append `buffer: Float? = null`, `label: String? = null`, `showValue: Boolean = false`. |
| | `WeaveProgressRing` | **BREAK**: `progress: Float?` (null = indeterminate). |
| | `WeaveSkeleton` | Append `loadingLabel: String = "Loading"`. Covered content hidden. |
| C-IMAGE | `WeaveImage` | Append `error: Boolean = false`, `errorDescription: String = "Image unavailable"`. |
| C-DROPDOWN | `WeaveDropdownField` | Append `enabled = true`, `error: String? = null`, `helper: String? = null`, `expanded: Boolean = false`. |
| C-SLIDER | `WeaveSlider` | Append `label: String = "Value"`, `valueText: ((Float) -> String)? = null` (bubble while dragging + state description). |
| | `WeaveRangeSlider` (new) | `(value: ClosedFloatingPointRange<Float>, onValueChange: (ClosedFloatingPointRange<Float>) -> Unit, modifier, valueRange = 0f..1f, steps = 0, enabled = true, label: String = "Range", valueText: ((Float) -> String)? = null)` |
| | `WeaveStepper` | Append `label: String = "Value"`, `enabled = true`. |
| | `WeaveDayPicker` | Append `enabled = true`; default `firstDay` → locale. |
| C-DATE | `WeaveDatePicker` | **BREAK**: `(visible, onDismiss, onConfirm: (LocalDate?) -> Unit, modifier, initial: LocalDate? = null, title = "Pick a date", min: LocalDate? = null, max: LocalDate? = null, firstDay: DayOfWeek = locale, quickPicks: List<WeaveQuickDate> = emptyList(), clearable: Boolean = false)`; `@Immutable data class WeaveQuickDate(val label: String, val date: LocalDate)` |
| | `WeaveCalendarMonth` | Append `range: WeaveDateRange? = null`, `min: LocalDate? = null`, `max: LocalDate? = null`, `showAdjacentDays = false`, `showHeader = false`, `onMonthChange: ((YearMonth) -> Unit)? = null`, `dayContent: (@Composable (LocalDate) -> Unit)? = null`. Default `firstDay` → locale. |
| C-DISCLOSURE | `WeaveDisclosure` (new; **BREAK** removes `WeaveAccordion`, `WeaveDisclosureRow`) | `(title: String, expanded: Boolean, onExpandedChange: (Boolean) -> Unit, modifier, style: WeaveDisclosureStyle = Card, subtitle: String? = null, leading: ImageVector? = null, progress: Float? = null, content: @Composable ColumnScope.() -> Unit)`; `enum class WeaveDisclosureStyle { Card, Quiet }` |
| C-SWIPE | `WeaveSwipeActions` | **BREAK**: `(modifier, startActions: List<WeaveSwipeAction> = emptyList(), endActions: List<WeaveSwipeAction> = emptyList(), content)`. `WeaveSwipeAction` keeps fields; ≤ 2 per side; with 2, first triggers at `swipeThreshold`, second at `swipeSecondStage`. |
| | `WeavePullToRefresh` | Append `refreshLabel: String = "Refresh"` (a11y action). |
| C-REORDER | `WeaveReorderableList` | Append `handle: Boolean = false`, `label: (T) -> String = { it.toString() }`. Built on F-REORDER. |
| C-DRAWER | `WeaveDrawer` | **BREAK**: `(visible: Boolean, onVisibleChange: (Boolean) -> Unit, drawerContent, modifier, gesturesEnabled: Boolean = true, permanent: Boolean = Weave.window.width == WeaveWidthClass.Expanded, content)` |
| | `WeaveNavDrawerItem` (new) | `(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier, badge: WeaveBadgeValue? = null)` |
| C-CODE | `WeaveCodeBlock` | Append `lineNumbers = false`, `wrap = false`, `highlight = true`, `copyable = true`, `maxHeight: Dp? = null`. |
| C-CHARTS | `WeaveLineChart` | **BREAK**: `(series: List<WeaveSeries>, description: String, modifier, xLabels: List<String> = emptyList(), height = space18 * 2, legend = true, yAxis: WeaveAxis = WeaveAxis(), area: Boolean = false, status: WeaveChartStatus = Ready, inspect: Boolean = true)` |
| | `WeaveBarChart` | **BREAK**: `(series: List<WeaveSeries>, labels: List<String>, description: String, modifier, height = space18 * 2, yAxis = WeaveAxis(), mode: WeaveBarMode = Grouped, orientation: WeaveBarOrientation = Vertical, legend: Boolean = series.size > 1, status = Ready, inspect = true)`; `enum WeaveBarMode { Grouped, Stacked }`, `enum WeaveBarOrientation { Vertical, Horizontal }` |
| | `WeaveSparkline`, `WeaveHeatmap`, `WeaveStackedBar` | **BREAK**: insert required `description: String` after the first parameter. Heatmap appends `labels: List<String>? = null` (per-cell a11y). |
| C-COMPOSER | `WeaveComposer` | **BREAK**: removes `contextLabel`/`onRemoveContext`. Appends `attachments: List<WeaveAttachment> = emptyList()`, `onRemoveAttachment: (WeaveAttachment) -> Unit = {}`, `contexts: List<WeaveContextChip> = emptyList()`, `onRemoveContext: (WeaveContextChip) -> Unit = {}`, `suggestions: (@Composable () -> Unit)? = null` (popup above field), `sendEnabled: Boolean = text.isNotBlank() || attachments.isNotEmpty()`, `label: String = placeholder`. Adds a `TextFieldValue` overload. Models: `@Immutable data class WeaveAttachment(val key: Any, val name: String, val preview: Painter? = null, val progress: Float? = null, val failed: Boolean = false)`; `@Immutable data class WeaveContextChip(val key: Any, val label: String, val icon: ImageVector? = null)` |
| C-SWATCH | `WeaveSwatchPicker` | **BREAK**: `(swatches: List<T>, selected: T, onSelect: (T) -> Unit, swatch: (T) -> WeaveSwatch, modifier, enabled = true)` |
| C-TOOLTIP | `WeaveTooltip` | Shows on long-press, pointer hover (after `timing.tooltipHold / 3`) and keyboard focus. |
| | `WeaveRichTooltip` (new) | `(title: String, text: String, modifier, actionText: String? = null, onAction: (() -> Unit)? = null, content: @Composable () -> Unit)` |
| C-SCREENS | `WeaveScreens` (both) | Append `predictiveBack: Boolean = true` (peek previous screen with `screenPush` progress). |
| C-DETAIL | `WeaveDetailGroupScope.row` | Append `emphasis: Boolean = false` (totals row: `bodyStrong`, divider above). Label+value merged a11y. |
| C-STATROW | `WeaveStatRow` | Merged label/value semantics. No API change. |
| C-ROLLING | `WeaveRollingNumber` | Merged semantics (reads final text). Append `contentDescription: String? = null`. |

---

# Your package

### W1-Z · Remove shims and migrate callers (runs alone, after all other Wave 1 packages merge)
**Wave 1Z · M · catalog + all component modules** · Depends on: every W1 package.
**Owns:** every `@Deprecated` shim declaration added in Wave 1 (only those declarations, inside their files); `CAT/recipes/*.kt` (existing six), `CAT/PatternsScreen.kt`, `CAT/CatalogScreens.kt` (replace hand-built `GroupedRow` with `weaveGroup`), any other catalog file calling a removed API; tests that call shims.
**Shared:** MIG notes already filed by each package — verify each removed shim has one; list any missing.
**Do:** delete shims; migrate every caller to the C-contract API; no behaviour change in recipes beyond the API move.
**Accept:** [ ] `grep -R "@Deprecated" components*/src/main` returns only intentional, documented deprecations (none expected); [ ] `weaveCheck` green.
**Verify:** `./gradlew weaveCheck`.

---

# Tell us what slowed you down

Your report needs this section; the gate checks it. Keep a short list while you work. The orchestrator fixes these things before the next package.

```markdown
## What slowed me down
- <what happened> · <how many tries; not minutes, those come from the log> · <what would have prevented it: a tool, a file, a clearer sentence in the brief>
```

Name real trouble: a command that failed, something you searched for long, an unclear or wrong sentence in this brief, a test helper that is missing or
misleads, a slow build. If a tool is missing, describe the one you wish you had. "Nothing" is a fine answer when it is true.

---

# The last step: the gate

Your package is not done until this passes. Commit everything, with `Status: DONE` in reports/W1-Z.md, then run:

```bash
python3 docs/program/tools/gate.py W1-Z
```

It replaces C13's steps 3, 5 and 6: it runs `weaveDocs`, `weaveAbiUpdate` and the whole `weaveCheck` (all tests, pictures, lint, source rules) itself, and puts
back generated files that aren't yours. Don't run those before it; that doubles four minutes. It checks the branch, the owned files, leftovers and `weaveCheck`, writes the final commit into the report and commits it. Don't type the commit or
the `Gate:` line yourself. If you change any code afterwards, run it again. Each failure says how to fix it. Paste its last line in your final message.
