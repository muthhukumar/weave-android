# Migrating to Weave 0.2

## Colour roles

- `Weave.colors.accentPressed` → removed (it was never read by a component). Use `Weave.colors.accent` for a
  resting fill; the pressed look comes from `WeaveSurface`/`Modifier.weaveInteractive`, never from a token.
- `WeaveTone.colors().content` now returns the tone's `*Text` ink (on `dangerSubtle` etc.), not the status
  colour. A solid fill uses the status colour itself: `tone.fill` is internal, so pass `Weave.colors.danger`
  and ink it with `Weave.colors.contentOn(Weave.colors.danger)`.
- `QuillTheme.extras.codeInline` → `Weave.colors.codeInline`
- `QuillTheme.extras.codeInlineGround` → `Weave.colors.codeInlineGround`
- `QuillTheme.extras.chartGrid` → `Weave.colors.chartGrid`
- `QuillTheme.extras.diffAdded` → `Weave.colors.successText` (its ground is `Weave.colors.diffAddedGround`).
  Those four were Quill's only extras, so `QuillExtraColors`, `QuillTheme.extras` and `QuillTheme.extrasOf`
  are gone.

## Interaction and accessibility

- `Modifier.weaveInteractive(…)` is now `@Composable`: call it from a composable. A Modifier chain built
  inside `remember { }` or a plain function no longer compiles.
- `WeaveAction.Select(selected, onClick, Role.Tab)` → `WeaveAction.Select(selected, onClick, WeaveSelectRole.Tab)`
  (the `Role` overload stays; the new one names the three cases: `Radio`, `Tab`, `Option`).
- `WeaveAction.Click` gained `onDoubleClick` after `onLongClick`, so calls that pass a long press still
  compile. A secondary (right) click now fires `onLongClick` once and never `onClick`; a click with no
  `onDoubleClick` is never held back waiting for a second tap.
- `WeaveLift.Dragging` is new, for a row picked up by a drag.
- `weaveHeading()`, `weaveLiveRegion()`, `weaveStateDescription()`, `weaveHidden()` and `weaveA11yActions()`
  replace hand-written `semantics { }` for those five jobs.

## Badges and icon actions

- `WeaveNavBadge.Dot` → `WeaveBadgeValue.Dot`, and `WeaveNavBadge.Count(value = n)` → `WeaveBadgeValue.Count(count = n)`,
  both in `com.muthukumar.weave`.
- `com.muthukumar.weave.components.WeaveIconAction` → `com.muthukumar.weave.WeaveIconAction`. The old name is gone.
- `WeaveIconAction(icon, "Close") { … }` → `WeaveIconAction(icon, "Close", onClick = { … })`: `enabled` is now the last
  parameter, so a trailing lambda no longer means `onClick`.

## Overlays and fields of your own

- A bare `Dialog { … }` → `WeaveOverlayWindow(visible, onDismissRequest) { t -> WeaveScrimAndPanel(t, …) { … } }`.
- A bare `Popup { … }` → `WeavePopup(expanded, onDismissRequest) { t -> WeavePopupPanel(t) { … } }`.
- `BasicTextField(…)` → `WeaveBasicField(…)`. Autofill is its `contentType`, e.g. `ContentType.EmailAddress`.

## Buttons

- Nothing breaks. `WeaveButton` has `WeaveButtonSize.Large` and `trailingIcon`, and keeps its width while loading.
  `WeaveIconButton` has `size`, `loading` and `badge`.
- A Follow/Following button made of two `WeaveButton`s → `WeaveToggleButton`. A favourite or bookmark made of a
  `WeaveIconButton` with a changing icon → `WeaveIconToggleButton`: name the thing ("Favourite"), never the state.

## Dialog

- Nothing breaks. New: `icon`, `confirmEnabled` and `confirmLoading` (Back, the scrim and the dismiss button wait too). Long
  content scrolls, long button labels stack, and a second quick tap on a closing dialog does nothing.

## Avatar and meta chip

- `WeaveAvatar(size = 40.dp)` → `WeaveAvatar(size = WeaveAvatarSize.Md)`: Xs 24, Sm 32, Md 40, Lg 56, Xl 80. The `Dp` overload is gone. Without a `size` an avatar is 40 dp, not 44.
- An avatar is a circle in every theme. Initials come from the first and the last word and don't grow with the text size.
- New: `presence` (online, away, busy, offline) and `onEdit` (change photo).
- `WeaveMetaChip` has no ground and no padding any more. For a pill, use `WeaveBadge`.

## Snackbar and banner

- Nothing breaks. `WeaveSnackbarHostState.show` has `tone`, `icon`, `duration` and `countdown`; a snackbar can be swiped
  sideways, and its time stops while it is held. People who set Android's "time to take action" get that time.
- `show` also returns when no `WeaveSnackbarHost` is on the screen, after the plain time.
- A banner's words and close button are in the tone's ink. Where an action would squeeze the words it goes under them.

## Segments and tabs

- Both choose by value, not by position. The old calls are gone; an app that keeps an index writes
  `WeaveSegmented(words.indices.toList(), index, { index = it }, label = { words[it] })`.
  `WeaveSegmented(listOf("Day", "Week"), index, { index = it })` → `WeaveSegmented(Range.entries, range, { range = it }, label = { it.title })`.
  `WeaveTabs(labels, index, { index = it })` → `WeaveTabs(sections, open, { open = it }, tab = { WeaveTab(it.title) })`.
- `WeaveSegmented` has `icon` and `enabled`. `WeaveTab` has an icon, a badge and `enabled`; `scrollable = true` is for more than four tabs or long words.
- Tabs over a `HorizontalPager` of your own → `WeaveTabPager`. It calls `onSelect` once, when the page has arrived, and waits 0.4 s for `selected` to
  follow; without an answer it goes back.

## Chips

- Nothing breaks. New: `enabled`, and `onRemove` for a value that can be taken away: a × with its own 48 dp target, and Backspace or Delete with a keyboard.
- In a `WeaveChipRow` the chips that stay glide when one leaves. Give each chip a key: `WeaveForEach(items, key = { it.id }) { WeaveChip(…) }`.

## Groups and sections in a lazy list

- `WeaveGroup { item { … } }` inside a `LazyColumn` → `weaveGroup(key, items, itemKey = { it.id }) { row -> … }`: the same look, and only what is on the screen
  is composed. Leave a spacer item between two groups. Don't add `animateWeaveItem` to its rows; the group does it.
- `weaveSection(key, title, sticky, collapsed, onCollapsedChange, count) { … }` is a header with its rows. Give a sticky section that can close the list's
  `state` too, or closing it from the middle of its rows loses the reader's place.
- `WeaveSectionHeader`: nothing breaks. New: `count`, `collapsed`, `onCollapsedChange`; screen readers hear it as a heading.

## Swipe actions and pull to refresh

- `WeaveSwipeActions(startAction = a, endAction = b)` → `WeaveSwipeActions(startActions = listOf(a), endActions = listOf(b))`. The old call is gone. Two actions on a side: a short swipe runs the first, a long one the second.
- Screen readers offer every swipe action, and "Refresh" for `WeavePullToRefresh` (`refreshLabel`), without the gesture. Remove your own buttons for that.
- Right to left: "start" is on the right now.

## Top bar

- Nothing breaks. For a large title that collapses and a ground that changes under scrolled content:
  `rememberWeaveScrollBehavior(atTop = { !listState.canScrollBackward })`, its `nestedScrollConnection` on the column, and `scrollBehavior` on the bar.
- `selection = WeaveTopBarSelection(count, onClear, actions, onSelectAll)` while a list is in selection mode. Back and Escape leave it; remove your own `BackHandler`.
  What doesn't fit beside the count goes behind "More".

## Navigation bar, rail and scaffold

- Destinations are chosen by value, not by position. `WeaveNavItem(icon, "Today", badge = WeaveNavBadge.Count(3))` →
  `WeaveNavItem(Tab.Today, "Today", icon, badge = WeaveBadgeValue.Count(3))`, and
  `WeaveNavBar(items, index, { index = it })` → `WeaveNavBar(items, selected = tab, onSelect = { tab = it })`.
- A floating bar with its own "+" button: `style = WeaveNavBarStyle.Floating, action = WeaveIconAction(...)`.
- On Medium and Expanded widths pass `WeaveNavRail` to `WeaveScaffold(navRail = ...)` and leave `bottomBar` empty.
- **`WeaveScaffold` now keeps the content clear of the status bar, navigation bar, cutout and keyboard, unless a bar is
  there.** Content that used `windowInsetsPadding` or `navigationBarsPadding` needs no change, it gets nothing twice.
  Content that reads `WindowInsets` itself (`WindowInsets.safeDrawing.getBottom(...)`), or a list that should run behind
  the navigation bar, passes `contentWindowInsets = WindowInsets(0, 0, 0, 0)` and goes on as before.
- `scrollBehavior` on the scaffold and on the bar hides the bar while scrolling; the content gets its room.

## Search field

- `WeaveSearchField` takes `onSearch = { text -> ... }` for the keyboard's Search key and a hardware Enter, and `label` when
  TalkBack should say something else than the placeholder. Existing calls need no change.
- On Expanded widths `collapsible` is ignored: the field is always open. Escape clears the text, then leaves the field.
- A drawn placeholder is never read; a test that looks for a search or inline field by its placeholder text finds the hidden
  text, not the field. Look for `hasSetTextAction()`.

## Sign-in and lock screen parts

- New: `WeaveCodeField`, `WeaveKeypad`, `WeavePinDots`, `WeavePasswordStrength` with `weaveEstimateStrength`, `WeaveCountdownText`.
  Nothing that exists changes.
- Every Weave field now shows its focus ring when a screen gives it the focus as it opens. Before, the ring was missing until the
  field was tapped.

## Search suggestions, scopes and saved views

- New: `WeaveSearchSuggestions`, `WeaveSearchScopes`, `WeaveSavedViews`. `WeaveChip` takes `count = 12` for "Tasks 12"; existing
  chips need no change.

## Menus

- Nothing breaks. New in `WeaveMenuItem`: `enabled`, `shortcut`. New: `WeaveMenuSection`, `WeaveMenuDivider`, `WeaveSubmenuItem`, and `Modifier.weaveContextMenu { dismiss -> … }`
  for a long press or a right click.
- `DropdownMenu` and `DropdownMenuItem` from Material → `WeaveMenu` and `WeaveMenuItem`.

## Progress and loading

- Nothing breaks. `WeaveProgressBar` and `WeaveProgressRing` take `progress: Float?`: pass null while the length is unknown, instead of a spinner beside the bar.
  New on the bar: `buffer`, `label`, `showValue`. NaN counts as unknown, other values are clamped.
- `WeaveSkeleton` hides covered content from TalkBack, taps and the keyboard, and says `loadingLabel` once. Remove your own "Loading" description, and put one skeleton round a list rather than one per row.

## Screens and detail groups

- Nothing breaks. `WeaveScreens` previews the pop under the finger during the system back gesture; `predictiveBack = false` keeps the plain Back. Remove your own `PredictiveBackHandler`.
  The app needs `android:enableOnBackInvokedCallback="true"` in its manifest below target SDK 36.
- Shared bounds between screens: `LocalWeaveSharedTransitionScope` and `LocalWeaveAnimatedVisibilityScope`, both null outside `WeaveScreens`.
- `emphasis = true` on `row` and `WeaveDetailRow` for a totals row. Remove a divider of your own above it.

## Checkbox, radio and switch

- In a disabled `WeaveListRow` or radio list row the subtitle is greyed with the title. It stayed dark before.
- Nothing breaks. `WeaveRadioList` now shows a radio at the end of each row instead of a check; `enabled = { option -> … }` greys single options.
- `WeaveCheckbox(state: ToggleableState, onClick)` for "select all": you decide the next state in `onClick`. `error = true` colours the outline of an unticked box;
  put the error in words beside the box and pass the same words as `errorMessage`, so that TalkBack says them.
- `WeaveRadio` for rows of your own. For a plain list use `WeaveRadioList`.
- `label` on `WeaveSwitch` names a switch that stands alone for TalkBack. Leave it out inside a row that has its own text.

## Sheets

- Nothing breaks. `detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full)` lets a `WeaveSheet` rest at several heights; it opens at the smallest. A list inside raises the sheet first, then scrolls.
- `modal = false` makes it a panel that stays while the page behind is used. Put it last in a `Box` the size of the page.
- In wide windows `WeaveSheet` is centred, and `WeaveFullScreenSheet` becomes a centred panel over a scrim. A tap on that scrim does nothing, so typed work isn't lost.
- `WeaveOptionSheet` shows a search field over 12 options. Remove a search of your own; `emptyText` translates "No matches".
- `WeaveSheetPages` moves the focus to the new page. A page that focuses a field of its own keeps it.

## Text and password fields

- Calls keep compiling. The look changes: the label is in the caption style, an error has an icon, focus and error borders are 2dp.
- A password: `WeaveTextField(visualTransformation = PasswordVisualTransformation())` → `WeavePasswordField`. It has the eye button, the password keyboard and autofill, and hides the text again when the app leaves the screen.
- New on `WeaveTextField`: `prefix`, `suffix`, `clearable`, `success`, `readOnly`, `maxLength`, `maxLines`, `contentType`. `maxLength` counts letters as a person sees them. Remove your own counter and clear button.
- With `success = true` a screen reader says "Valid" after the label. `successMessage` replaces the word, for example in the app's language.

## Filter summary and sort control

Both are new; nothing breaks.

- `WeaveFilterSummary`: the active filters above a list, as chips or as one line ("3 filters · Clear"). It takes no room without filters. Replaces a hand-built row of removable chips.
- `WeaveSortControl`: "Sort: Due date ↑". The words open the menu, the arrow flips the direction.

## Empty, error and success states, paging footer

- `WeaveEmptyState`: existing calls need no change. New: `illustration` (wins over `icon`), `secondaryText` with `onSecondary`. Given a tall container it is now centred vertically. The title is a heading for screen readers.
- `WeaveErrorState`: a failed screen with `details` behind "Show details" and a retry. Replaces `WeaveEmptyState` with an alert icon.
- `WeaveSuccessState`: a finished task or flow; `celebrate = false` leaves out the ring burst.
- `LazyListScope.weaveLoadState`: one footer for loading, failed and finished paging. Give each footer in one list its own `key`.

## Bottom bars

- `WeaveBottomActionBar`: a total and its buttons at the bottom of a screen. Replaces a hand-built row with inset padding.
- `WeaveSelectionBar`: the bottom bar while items are selected. The app decides when it replaces the navigation bar.

## Sync, connections, notifications

`WeaveSyncIndicator`, `WeaveConnectionRow` and `WeaveNotificationRow` are new in `weave-components-extended`; nothing breaks.

## Search bar

- New: `WeaveSearchBar`, a search field that opens into a search page on a phone and a popover on wider windows.

## Coming from 0.1.0

Since 0.1.1 the `code` type role is now required. A custom `tokens/*.tokens.json` that does not
define it fails the theme build. Add the role under `type`:

```json
"code": {"font": "mono", "size": 22, "lineHeight": 28, "weight": 500, "tabular": true}
```

## First use

- New templates: `WeaveOnboardingFlow`, `WeaveLaunchScreen`, `WeavePermissionScreen`.

## Themes

- `weave-theme-tide` and `weave-theme-quill` are no longer published; Northstar is the one built-in theme. The 0.1 versions
  stay available. To keep Quill's look, from a Weave checkout run
  `./gradlew newTheme --name=quill --app=<the app's Gradle root>` so the app has its own theme module, then copy
  Quill's tokens and resources from the `v0.2.0` tag (the last release that still carries Quill):
  `git archive v0.2.0 tokens/quill.tokens.json themes/quill/src/main/ | tar -x -C <the app's Gradle root>`.
  Since Weave 0.3.0 the token validator also requires `motion.easing.exit` (`[0.3, 0, 0.8, 0.15]`) and
  `motion.springs.bouncy` (`damping` 0.58, `stiffness` 560) / `drag` (`damping` 0.84, `stiffness` 1600);
  add any your starting tokens lack. Finally, replace
  `libs.weave.theme.quill` with `project(":themes:quill")` in the app's dependencies. The package and names stay the
  same, so no Kotlin changes.

## Search screen

- New template: `WeaveSearchScreen`, a whole search page with recents, suggestions, scopes and paged results.

## Status screen

- New template: `WeaveStatusScreen(kind, …)` for full-page errors, offline, success, empty, maintenance, limits and updates.

## Sign-in, code and lock screens

- New templates: `WeaveAuthScreen`, `WeaveCodeVerifyScreen`, `WeaveLockScreen`. The app owns the e-mail, the code, the PIN and the
  passphrase; nothing secret is saved by a template.

## Detail and profile screens

Both are new, in `weave-templates`.

- `WeaveDetailScreen`: hero, lazy sections, menu, bottom bar and the loading, empty, error and offline states. Replaces a hand-built page of `WeaveTopBar`, `WeaveHeroHeader` and `WeaveDetailGroup`.
- `WeaveProfileScreen`: a header that scrolls away under pinned tabs, one page per tab. Tab values may be of any type.
- `WeaveTopBar`: new `titleAlpha`, for a page whose own heading says the title until it has scrolled under the bar. The bar now keeps clear of a side cutout or navigation bar by itself; a wrapper that did this with `windowInsetsPadding` changes nothing and can go.
