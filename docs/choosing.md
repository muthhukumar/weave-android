# Choosing the right Weave piece

Six decisions an app makes all the time. Read the situation in the first column,
take the piece in the second, and check the third column when you were about to
pick its neighbour instead.

Four whole journeys are written out end to end: [records](patterns/flows/RecordsCrudFlow.md),
[entry](patterns/flows/EntryFlow.md), [settings and safety](patterns/flows/SettingsSafetyFlow.md) and
[offline and sync](patterns/flows/OfflineSyncFlow.md).

## An overlay

| If you… | Use | Not the neighbour, because |
|---|---|---|
| ask a yes/no question about one thing ("Delete this task?") | `WeaveDialog` | A sheet is for choices, not for one question; a dialog keeps the question in front of the person. |
| ask a destructive question | `WeaveDialog` with `danger` | The red confirm is part of the dialog; a sheet has no confirm pair. |
| offer a few quick choices, toggles or filters | `WeaveSheet` | A dialog cannot scroll a list of filters and is not a place for controls. |
| create or edit something, with fields and a keyboard | `WeaveFullScreenSheet` | A bottom sheet is too small for a form and its pickers; the full-screen sheet is one task from top to bottom (a centred dialog panel on an Expanded window). |
| pick one of many options (language, time zone) | `WeaveOptionSheet` | It scrolls with a search field; a menu is for short lists. |
| show a short menu next to its trigger | `WeaveMenu` | A sheet covers the screen for four items; a menu stays beside what opened it. |
| pick a date or a time | `WeaveDatePicker` or `WeaveTimePicker` | Both are dialogs with the calendar or clock built in. |
| drill from one sheet page into another | `WeaveSheetPages` | Two sheets would stack two scrims; pages stay in one sheet. |
| explain a control in one line | `WeaveTooltip` | A dialog is far too heavy for a hint. |

## A transition

| If you… | Use | Not the neighbour, because |
|---|---|---|
| open a child screen from a parent | `Weave.motion.screenPush(forward = true)` | `fadeThrough` says "same level, new content"; a push says "one step deeper". |
| go back to the parent | `screenPush(forward = false)` | The same push played backwards; a different motion would lose the sense of return. |
| switch between bottom-nav tabs | `Weave.motion.tabSwitch()`, already played by `WeaveTabScreens` | `sharedAxis` is for steps in one flow; tabs are the same place seen another way. |
| move through steps of one task (checkout, wizard) | `Weave.motion.sharedAxis(WeaveAxis.X, forward)` | Tabs are peers; steps have a direction. |
| change content in place (a count, a status) | `Weave.motion.fadeThrough()` | A push would say the whole screen changed when one line did. |
| reset to the root | `Weave.motion.crossDissolve()` | Everything else is a change inside the app; a reset is a new start. |
| open or close a sheet | `Weave.motion.modalSheet()` | `dialog()` is for a centred dialog; a sheet rises from its edge. A full-screen sheet on an Expanded window is a centred dialog and uses `dialog()`. |
| open a menu or popover | `Weave.motion.popover(origin)` | A menu grows from its trigger; a dissolve loses that origin. |
| expand a section | `Weave.motion.expandCollapse()` | A fade hides the layout move; expandCollapse animates the size too. |
| show an image or a colour change | `Weave.motion.enter()` / `Weave.motion.color()` | Movement springs are for position; effects spring with no overshoot. |

Use the transitions through the pieces that already own them (`WeaveScreens`,
`WeaveTabScreens`, `WeaveVisible`, `WeaveSheet`) before reaching for
`AnimatedContent` yourself. `WeaveTabs` draws the tab row only; pair it with
`WeaveTabPager`, or with `AnimatedContent` and `sharedAxis`. A dragged control that settles on `gentle`
passes its release speed through `WeaveMotion.settleVelocity(distance, velocity)` so it never crosses its
target.

## A list type

| If the list… | Use | Not the neighbour, because |
|---|---|---|
| is short and fixed | `Column` with `WeaveListRow` | A lazy list is for long content; a column is simpler. |
| can be long | `LazyColumn` with a stable `key` per item | Without a key, added and removed rows lose focus and skip their motion. |
| is rows of settings | `WeaveGroup` inside `WeaveSectionHeader` sections | A bare column of rows has no shared corners or dividers. |
| is a screen of records | [WeaveListScreen](patterns/templates/WeaveListScreen.md) | It already has search, filters, pull to refresh, paging and selection. |
| is what a search found | [WeaveSearchScreen](patterns/templates/WeaveSearchScreen.md) | It already has recents, suggestions, scopes and paging. |
| is grouped by day | [WeaveDatedListScreen](patterns/templates/WeaveDatedListScreen.md) | It already has sticky date headers and day totals. |
| is a grid or a board | `LazyVerticalGrid` / `LazyRow` with `WeaveCard` | Rows are for one thing per line; a board needs cells. |
| is items that come and go on screen | `LazyColumn` with `Modifier.animateWeaveItem` | Plain scrolling stays plain; items that change need placement motion. |
| is pages beside each other | `WeaveCarousel` or `WeaveTabPager` | A carousel snaps one card at a time; a pager is for tab pages. |
| is an expandable card | `WeaveAccordion` or `WeaveDisclosureRow` | A row with a chevron is navigation; these open in place. |
| shows one record's details | `WeaveDetailGroup` with `WeaveDetailRow` | A list row is for many records; a detail group is one. |

Always give lazy items a `key`; use `contentType` when the rows have different shapes.

## A selection control

| The choice is… | Use | Not the neighbour, because |
|---|---|---|
| many of many, a setting | `WeaveCheckbox` or `WeaveSwitch` | A radio is one of many; a switch is on/off. |
| one of few, always one | `WeaveRadio` / `WeaveRadioList` | A segmented control is for 2–4 short options; a radio list scales and carries subtitles. |
| one of 2–4 short options | `WeaveSegmented` | Tabs are for pages, not for a value inside a form. |
| a filter or tag, on/off | `WeaveChip` in a `WeaveChipRow` | A checkbox is a form field; a chip is a filter you can remove. |
| one of a long list | `WeaveOptionSheet` | A menu is short; the sheet scrolls and searches. |
| pages or sections | `WeaveTabs` / `WeaveTabPager` | A segmented control changes a value; tabs change the page. |
| many items in a list, bulk action | `WeaveSelectionState` with `WeaveSelectionBar` | Individual checkboxes do not give a count, a select-all or Back. |
| a saved filter | `WeaveSavedViews` | A chip row is the filter itself; saved views are the stored sets. |
| a two-state action | `WeaveToggleButton` / `WeaveIconToggleButton` | A switch is a setting; a toggle button is an action that stays on. |
| a colour or theme | `WeaveSwatchPicker` | A radio list shows names, not colours. |

## An input for a value

| The value is… | Use | Not the neighbour, because |
|---|---|---|
| text | `WeaveTextField` | An inline field is for text edited where it is read, not a form. |
| a title or a line edited in place | `WeaveInlineTextField` | The boxed field moves the layout when it appears; the inline one does not. |
| a number | `WeaveStepper` | A text field lets people type letters; the stepper has − and +. |
| a number in a range | `WeaveSlider` | A stepper is for exact small values; a slider is for a feel of the range. |
| money | `WeaveTextField` with a `₹` prefix, shown with `WeaveAmountText` | Never a `Float` for money: keep paise in a `Long`. |
| a date | `WeaveDatePicker` | A plain text field makes people type formats; the picker knows the calendar. |
| a time | `WeaveTimePicker` | Same: the clock dialog beats "6:30 pm" typed by hand. |
| one of few | `WeaveSegmented` or `WeaveRadioList` | A dropdown hides three options that fit on screen. |
| one of many | `WeaveDropdownField` then `WeaveOptionSheet` | A menu is for short lists; the sheet searches. |
| yes/no | `WeaveSwitch` (a setting) or `WeaveCheckbox` (a form item) | A radio pair spends a row on two words. |
| a code or OTP | `WeaveCodeField` | One plain field loses the cells and the completion callback. |
| a password | `WeavePasswordField` | A plain field has no show/hide and no new-password autofill. |
| a search query | `WeaveSearchField` | A text field has no search icon, clear button or search action. |
| a search that opens a search screen (the pill only navigates) | `WeaveSearchEntry` | A search field is for typing right there; a search entry is one button matching the open pill's look. |
| a search that opens over the page | `WeaveSearchBar` | A search field stays where it is; the bar opens a layer for recents and results. |
| a phone number | `WeaveTextField` with `KeyboardType.Phone` and a "98765 43210" placeholder | The keyboard and the hint are what make it a phone field. |
| code | `WeaveCodeBlock` (a block) or `WeaveInlineCode` (in a sentence) | Mono type and, in a block, horizontal scroll for long lines are the point. |
| a colour | `WeaveSwatchPicker` | A text field cannot show the colour. |

## Feedback for a message

| The message… | Use | Not the neighbour, because |
|---|---|---|
| is about the whole screen and stays | `WeaveBanner` at the top | A snackbar goes away; an offline banner must stay while it is true. |
| is a short result with an undo | `WeaveSnackbar` through `WeaveSnackbarHostState.show` | A banner is for a state, not for "Saved" with Undo. |
| must be answered before continuing | `WeaveDialog` | A snackbar cannot ask a question. |
| belongs to one field | `WeaveTextField(error = …)` | A dialog for every field is noise; the line under the field is the place. |
| is a list of form errors | `WeaveErrorSummary` | One banner with all of them is easier to fix from. |
| replaces the whole page (offline, 404, maintenance) | `WeaveStatusScreen` | A banner over an empty page says less. |
| says there is nothing | `WeaveEmptyState` | An error state says something failed; empty is a success with no rows. |
| says the work is done | `WeaveSuccessState` | An empty state is for lists; success is for a finished flow. |
| explains a control | `WeaveTooltip` | A banner is not attached to the control. |
| shows how far the work is | `WeaveProgressBar` or `WeaveProgressRing` | A spinner says "wait" but not "how long". |
| shows the sync state | `WeaveSyncIndicator` | A banner covers the screen for a small background fact. |
| is unread notifications | `WeaveNotificationRow` and `WeaveBadgedBox` | A snackbar disappears; a notification waits in a list. |

## Other pieces

Smaller pieces that no pattern needs every time. Look here before building one.
The [settings and safety](patterns/flows/SettingsSafetyFlow.md) and
[offline and sync](patterns/flows/OfflineSyncFlow.md) flows show many of them together.

| Piece | Use it for |
|---|---|
| `WeaveAvatarStack` | A group of people as overlapping faces. |
| `WeaveBadge` | A small pill label: "Pro", "Beta", a count. |
| `WeaveThumbnailCard` | A card with a preview on top and a title and meta under it. |
| `WeaveHeroHeader` | The top of a detail or profile screen: cover, avatar, stats. |
| `WeaveImage` | A picture that fades in over its placeholder. |
| `WeaveIconTile` | An icon on a soft rounded tile, for a row's leading slot. |
| `WeaveIconButtonPair` | Two icon actions on one pill ground (undo / redo). |
| `WeaveCopyButton` | Copies text, flips to "Copied", comes back. |
| `WeaveLink` | Underlined text that opens something to read. |
| `WeaveLinkifiedText` | Text with its links tappable. |
| `WeaveMarkdown` | Light Markdown in the theme's prose style. |
| `WeaveMetaChip` | A date, author or place in a card's footer. |
| `WeaveFootnote` | Small explanatory text under a group. |
| `WeaveDivider` | A hairline between rows or sections. |
| `WeaveCanvas` | The rounded-top panel inside an app's shell. |
| `WeaveConnectionRow` | One integration or connected account. |
| `WeaveComposer` | The message composer of a chat screen. |
| `WeaveThinking` | The "working on it" wave of an assistant. |
| `WeaveRollingNumber` | A number whose characters roll when it changes. |
| `WeaveMenuSection` / `WeaveMenuDivider` | A titled group and a line inside a menu. |
| `WeaveMenuItem` / `WeaveSubmenuItem` | One menu row; one that opens a submenu. |
| `WeavePageDots` | Page dots, the current one a pill; the `PagerState` overload follows the finger. |
| `WeaveReorderableList` | A lazy list whose rows drag into a new order. |
| `WeaveCalendarMonth` | A month calendar; tap a day to select it. |
| `WeaveDayPicker` | Seven round toggles for days of the week. |
| `WeaveOnboardingPage` | One full-screen onboarding page. |
| `WeaveSparkline` | A tiny trend line, no axes. |
| `WeaveBarChart` | One bar per value with a label under it. |
| `WeaveLineChart` | One or more series over the same steps. |
| `WeaveStackedBar` | One bar split into parts, with a legend. |
| `WeaveHeatmap` | Cells shaded by value: activity, streaks. |
| `WeaveTrend` | A change beside a figure: "12% up". |
