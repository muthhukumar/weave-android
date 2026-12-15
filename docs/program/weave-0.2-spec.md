# Weave 0.2 — Expansion spec

Target: Weave **0.2.0**, starting from commit `b07ad0f` (Weave 0.1.1). Source audit: `weave-audit.md` (2026-12-13).
Audience: the Opus orchestrator (the whole document) and Sonnet workers (Part 2 + Part 3 contracts + their own package only).

## Contents

- Part 0 — Decisions and assumptions
- Part 1 — Design layer (tokens → primitives → components → patterns → templates → example flows; inconsistency fixes)
- Part 2 — Conventions sheet (given to every worker)
- Part 3 — Phase 0: Foundation, with frozen contracts
- Part 4 — Work packages (Waves 1–5)
- Part 5 — Wave plan
- Part 6 — Orchestrator playbook
- Part 7 — Definition of done and final coverage matrix

---

# Part 0 — Decisions and assumptions

## 0.1 Decisions from the owner

| # | Question (audit §10) | Decision |
|---|---|---|
| D1 | Targets | **Android Jetpack Compose only. Phone plus adaptive layouts**: window size classes, list-detail panes, a nav rail, max content width for tablets, foldables and Android desktop mode (pointer, hover, keyboard). No web, iOS, Wear or desktop-window chrome. |
| D2 | Dependencies | **None added.** Weave stays dependency-free beyond what it already uses (Compose BOM, activity-compose, AndroidX core). Image loading, video playback, camera, scanning, maps and Glance widgets stay in apps. Weave provides `Painter`/slot-based surfaces for them. |
| D3 | Tiering | **No domain modules.** Weave is a general component library; "tasks, AI, finance, CRUD, social" are a *diversity checklist*, not module names. Components are named by form ("check row", "amount text", "content card"), never by domain. One new module: **`templates`** (published screen templates). |
| D4 | Templates | **Both**: published slot-based template composables in `weave-templates`, plus a full runnable catalog recipe per template that agents can copy. |
| D5 | API breaks | **Allowed.** Ship as 0.2.0 with `docs/migration-0.2.md` covering every break. Inside the program, breaking packages keep a `@Deprecated` shim until package W1-Z removes them, so every branch stays green. |
| D6 | Status-text contrast | **New `*Text` roles** (`dangerText`, `successText`, `warningText`, `infoText`), derived and validated. Status fill colours stay as they are. |
| D7 | Strings | **Stay English.** No string resources. Visible labels remain overridable parameters with English defaults; accessibility-only labels may be English literals. RTL/i18n is out of scope (see 0.3). |

## 0.2 Defaults chosen by this spec (veto any before Phase 0 starts)

| # | Audit question | Default | Why |
|---|---|---|---|
| A1 | Q5 Order of PLAN phases E/F | Folded in: Wave 1 rebuilds every Tier 2/3 component to the same QA bar as Core. | Rebuilding them twice is waste. |
| A2 | Q6 Focus and hover | **Prerequisite.** Layer 0 gains a focus-visible ring and a hover layer in Phase 0. | Adaptive targets (D1) need keyboard and pointer. |
| A3 | Q7 Tide 4dp "pills" | Deliberate for controls. New shape role `round` is a true circle in every theme, for things that are circles by meaning: avatars, status/presence dots, radio buttons, page dots, spinner caps, timeline nodes. | Keeps Tide's identity without square avatars. |
| A4 | Q10 Dates | `java.time` everywhere (`LocalDate`, `LocalTime`, `YearMonth`, `Duration`, `Instant`). Millis APIs are removed. | minSdk 26 has `java.time`. |
| A5 | Q11 Floating tab bar | Becomes `WeaveNavBarStyle.Floating`. | Northstar already proved it. |
| A6 | Selection API drift | **Selection by value everywhere** (`selected: T, onSelect: (T) -> Unit`). Index-based APIs are removed. | One rule for agents. |
| A7 | Disclosure naming | Inline disclosure: `expanded/onExpandedChange`. Overlays the component can only close: `visible/onDismiss`. Things a gesture can both open and close (drawer): `visible/onVisibleChange`. | Three cases, three names, each documented. |
| A8 | Tier rule | `components-data` may now depend on `components-extended` (one direction only). `templates` may depend on all three tiers. Nothing depends on `templates`. | Rich content (assistant turns, Markdown editor) needs both. |
| A9 | Motion vocabulary (closed) | Adds exactly three members: `flip()`, `sharedBounds()`, `countdown(durationMillis)`. | Flip cards, card→detail container transform, undo/timer countdowns. No other additions. |
| A10 | Hold durations | New `Weave.timing` token group (snackbar, tooltip, copied hold, undo window, debounce, auto-hide). Not motion, so the motion vocabulary stays closed. | Removes duplicated literals (copied hold was defined twice). |
| A11 | `accentPressed` | **Removed** (unused). | Breaking allowed (D5). |
| A12 | Accordion vs DisclosureRow | Merged into `WeaveDisclosure(style = Card | Quiet)`. | Audit duplicate. |
| A13 | MetaChip vs Badge | `WeaveMetaChip` becomes ground-less (icon + caption text); `WeaveBadge` is the only pill label. | Audit duplicate. |
| A14 | Icons | Lucide stays the source. The generator gains filled variants for five icons (heart, star, bookmark, thumbsUp, thumbsDown). | Reactions and favourites need an "on" look. |
| A15 | Version | 0.2.0, released by Opus after Wave 5. | — |

## 0.3 Out of scope (by the decisions above)

These archetypes appear as **Out of scope (owner decision)** in the final matrix, not as Covered:

- Home-screen widgets (needs Glance, D2).
- Desktop window chrome, menu bar and tray (Android only, D1).
- RTL mirroring and localisation (D7). New code still uses `start`/`end`, never `left`/`right`, so RTL can be added later without rewrites.
- Camera capture, QR/barcode **scanning**, maps, video **playback** and image **loading** (D2). Weave provides display surfaces: `WeaveQrCode` (in-house encoder), `WeaveVideoThumb`, `WeaveMediaViewer(painter)`, `WeaveImagePickerTile`.
- System notification styling is not Compose UI. It is covered by a guidance document only (`docs/patterns/notifications.md`, package W5-05).

App migration (Northstar, Seal, the app template) is not in this program. `docs/migration-0.2.md` is the hand-off for it.

---

# Part 1 — Design layer

Everything here builds on the audit's identity rules, which stay in force: one ground, one border, one ripple; press shrinks only padded containers; single-owner selection; motion picked by relationship; nothing pops; nothing costs frames at rest; one meaning, one haptic. Exact signatures live in Part 3 (frozen contracts) and Part 4 (packages). This part is the map.

## 1.1 Token additions (detail: Part 3, F-COL … F-ICONS)

| Group | Additions | Replaces / fixes |
|---|---|---|
| Colour roles | `dangerText`, `successText`, `warningText`, `infoText`; `highlight`; `chartGrid`, `chartAxis`; `codeInline`, `codeInlineGround`; `diffAddedGround`, `diffRemovedGround`; `syntaxKeyword`, `syntaxString`, `syntaxNumber`, `syntaxComment`, `syntaxType`, `syntaxFunction`; `trendUp`, `trendDown`. Removed: `accentPressed`. | Badge-text contrast failures; Quill extras that shared components could not read (`codeInline*`, `diffAdded`, `chartGrid`); missing trend and chart roles. |
| Validator rules | `*Text` ≥ 4.5 on its subtle ground, `background`, `surface`, `surfaceOverlay`; `borderStrong` ≥ 3 on `surface` and `surfaceRaised`; `text` ≥ 4.5 on `highlight`; syntax roles ≥ 4.5 on `surfaceRaised`; `focusRing` ≥ 3 on `background` and `surface`. | Quill dark and Tide Foam `borderStrong` (2.67, 2.95) get new values. |
| Type | `figure` role (KPI values, amounts in headers, timers); tabular figures mandatory on `figure`, `numeral`, `mono`, `code`. | — |
| Shape | `round` (true circle in every theme). `indicator` documentation corrected. | Tide square avatars; stale `indicator` doc. |
| Space | `cardInset`; `sectionGap` and `rowGap` now used by templates. Dialog padding uses `sheetInset`. | Dialog's `space5` one-off. |
| Size | `iconXs`, `iconXl`; avatar steps `avatarXs…avatarXl`; `controlSm/Md/Lg`; layout widths `railWidth`, `listPaneWidth`, `contentMaxWidth`, `readingMaxWidth`, `dialogMaxWidth`, `snackbarMaxWidth`, `sheetMaxWidth`, `drawerMaxWidth`. | Literal caps 432/504dp. |
| Metrics (new group) | Fractions and gesture constants: sheet max height and dismiss distance, drawer width, swipe threshold, pull resistance, carousel scale/dim, thumbnail and media ratios, chart bar width and corner, reorder lift scale. | Every literal in audit §3.14. |
| Opacity (new) | `hover`, `focus`, `pressed`, `dragged`, `dimmed`, `track`, `tileGround`, `skeletonHighlightLight/Dark`, `thinkingMin`. | Audit §3.10 literals. |
| Stroke (new) | `hairline`, `emphasis`, `focus`, `chartLine`, `icon`. | Border-width literals. |
| Timing (new) | `snackbarShort`, `snackbarLong`, `confirmHold`, `tooltipHold`, `undoWindow`, `searchDebounce`, `secretAutoHide`, `resendCooldown`. | Duplicated 1.8 s, 1.5 s, 4/8 s literals. |
| Z (new) | `WeaveZ.content/raised/sticky/inlineOverlay/dragging` for local z-order only. | — |
| Window (new) | `Weave.window` with width/height classes, pointer and keyboard presence. | No window-size logic anywhere. |
| Motion | `flip()`, `sharedBounds()`, `countdown(ms)`. | — |
| Icons | ~70 new roles (list in F-ICONS) + five filled variants. | — |

## 1.2 Primitives (Layer 0 and tier-level, detail: Part 3)

| Primitive | Module | Purpose |
|---|---|---|
| Focus-visible ring + hover layer inside `WeaveSurface` / `weaveInteractive` | foundation | Keyboard focus grows the one border into a 2dp `focusRing` line; pointer hover tints the ground. |
| `WeaveAction.Click(onLongClick, onDoubleClick)`, `WeaveAction.Expand`, `WeaveAction.Select(role)` | foundation | Long-press, expand/collapse semantics and correct selection roles from one place. |
| `WeaveLift.Dragging` | foundation | Theme-correct lift for drag (fixes the reorder raw shadow). |
| A11y modifiers: `weaveHeading`, `weaveLiveRegion`, `weaveHidden`, `weaveA11yActions` | foundation | One way to mark headings, live regions, hidden content and gesture alternatives. |
| `WeaveBasicField` | foundation | The single `BasicTextField` wrapper: cursor, selection, label/error semantics, autofill content type. Text, search, composer, code and amount fields all use it. |
| `WeaveOverlayWindow`, `WeaveScrimAndPanel`, `WeavePopup`, `rememberWhileOpen` | foundation | Public overlay plumbing (was internal in Core). |
| `Weave.window`, `Modifier.weaveContentWidth` | foundation | Adaptive layout. |
| `WeaveSelectionState` | foundation | Multi-select mode for lists, grids, galleries, boards. |
| `WeaveScrollBehavior` | foundation | Collapsing top bar, scrolled-under state, hide-on-scroll bars and FAB. |
| `WeaveFormat` | foundation | Amounts, numbers, percents, file sizes, durations, relative dates and times (English). |
| Models: `WeaveDateRange`, `WeaveStatus`, `WeaveLoadState`, `WeaveIconAction` (moved) | foundation | Shared vocabulary for status sets and paging. |
| `WeaveReorderState` + modifiers; `WeaveDragDropState` + modifiers | foundation | Reorder in any lazy list with auto-scroll and a11y moves; cross-container drag. |
| Chart core: `WeaveSeries`, `WeaveAxis`, `WeaveChartStatus`, `WeaveChartFrame`, `weaveNiceTicks` | data | Axes, ticks, touch inspection, empty/loading, descriptions for every chart. |
| Test helpers: widths, `assertWeaveA11y`, `weaveRenderCheck`, keyboard-focus snapshots | testing | Tablet/landscape screenshots and automated a11y checks. |

## 1.3 Component catalogue after 0.2

`R` = redesigned existing component, `N` = new. Module: C core, E extended, D data, T templates. Package IDs are in Part 4.

### Actions
| Component | | Mod | Pkg | Notes |
|---|---|---|---|---|
| `WeaveButton` | R | C | W1-01 | + `trailingIcon`, `Large` size |
| `WeaveToggleButton` | N | C | W1-01 | Follow/Following, Subscribe/Subscribed |
| `WeaveIconButton`, `WeaveIconToggleButton`, `WeaveIconButtonPair` | R/N/R | C | W1-02 | size, badge, loading, toggle, per-action enabled |
| `WeaveFab`, `WeaveFabMenu` | R/N | C | W1-03 | hide on scroll, speed dial |
| `WeaveSplitButton` | N | C | W2-03 | |
| `WeaveCopyButton`, `WeaveLink` | R | E/D | W1-28 | live region; single copy implementation |
| `Modifier.weaveContextMenu` | N | C | W1-16 | long-press or secondary click |
| `Modifier.weaveShortcuts`, `WeaveShortcutHelp` | N | E | W2-25 | |

### Inputs
| Component | | Mod | Pkg |
|---|---|---|---|
| `WeaveTextField`, `WeavePasswordField` | R/N | C | W1-04 |
| `WeaveSearchField`, `WeaveInlineTextField` | R | C | W1-05 |
| `WeaveCheckbox` (+ tri-state), `WeaveRadio`, `WeaveRadioList`, `WeaveSwitch` | R/N | C | W1-06 |
| `WeaveChip` (+ removable), `WeaveChipRow` | R | C | W1-07 |
| `WeaveSegmented`, `WeaveTabs`, `WeaveTabPager` | R/N | C | W1-08 |
| `WeaveDropdownField` | R | E | W1-21 |
| `WeaveSlider`, `WeaveRangeSlider`, `WeaveStepper` | R/N | E | W1-22 |
| `WeaveDatePicker`, `WeaveCalendarMonth`, `WeaveDayPicker` | R | E | W1-23 |
| `WeaveComposer` | R | E | W2-39 |
| `WeaveSwatchPicker` | R | E | W1-32 |
| `WeaveRating` | N | E | W1-38 |
| `WeaveCodeField`, `WeaveKeypad`, `WeavePinDots` | N | E | W1-44 |
| `WeaveColorDots`, `WeaveColorPicker` | N | E | W1-45 |
| `WeavePasswordStrength`, `WeaveCountdownText` | N | C | W1-46 |
| `WeaveAddRow` | N | C | W2-06 |
| `WeaveSecretValue` | N | E | W2-06 |
| `WeaveForm`, `rememberWeaveFormState`, `WeaveErrorSummary` | N | C | W2-07 |
| `WeaveOptionCard`, `WeaveChoiceList` | N | C | W2-09 |
| `WeaveFileDropZone`, `WeaveImagePickerTile` | N | E | W2-16 |
| `WeaveImageCropper` | N | E | W2-19 |
| `WeaveCombobox`, `WeaveTagField` | N | E | W2-22 |
| `WeaveMultiSelectSheet`, `WeaveMultiSelectField`, `WeaveFacetGroup` | N | E | W2-23 |
| `WeaveSearchSuggestions`, `WeaveSearchScopes`, `WeaveSavedViews` | N | E | W2-24 |
| `WeaveCommandPalette` | N | E | W2-25 |
| `WeaveDateRangePicker` | N | E | W2-26 |
| `WeaveRecurrenceEditor` | N | E | W2-27 |
| `WeaveAmountField`, `WeavePeriodSwitcher` | N | E | W2-32 |
| `WeaveThemeModePicker` | N | E | W2-35 |
| `WeaveMarkdownEditor` | N | D | W3-03 |
| `WeaveSearchBar` (expanded search) | N | E | W3-07 |
| `WeaveTimeSlotPicker` | N | E | W3-06 |
| `WeaveTimePicker` | — | E | unchanged (Covered) |

### Display, content and media
| Component | | Mod | Pkg |
|---|---|---|---|
| `WeaveAvatar` (sizes, presence, edit), `WeaveBadge`, `WeaveBadgedBox`, `WeaveMetaChip` | R/N | C/E | W1-19 |
| `WeaveImage` (error state), `WeaveIcon`, `WeaveIconTile` | R | C/E | W1-20 |
| `WeaveRollingNumber`, `WeaveStatRow`, `WeavePageDots`, `WeaveCarousel` | R | C/E | W1-32 |
| `WeaveStatusDot`, `WeaveAmountText`, `WeaveTrend` | N | C | W1-35 |
| `WeaveDateHeader`, `WeaveHighlightedText`, `WeaveLinkifiedText` | N | C | W1-36 |
| `WeaveQrCode` | N | D | W1-39 |
| `WeaveWaveform`, `WeaveAudioBar`, `WeaveRecordButton` | N | E | W1-40 |
| `WeaveTable` | N | D | W1-48 |
| `WeaveTree` | N | E | W1-49 |
| `WeaveCheckRow` | N | C | W2-05 |
| `WeaveContentCard`, `WeaveReactionBar` | N | E | W2-10 |
| `WeaveMessageBubble`, `WeaveMessageGroup`, `WeaveJumpToLatest` | N | E | W2-11 |
| `WeaveCommentRow`, `WeaveThread` | N | E | W2-12 |
| `WeaveTimeline`, `WeaveTimelineItem` | N | E | W2-13 |
| `WeaveStepList`, `WeaveJobRow` | N | E | W2-14 |
| `WeaveSyncIndicator`, `WeaveConnectionRow`, `WeaveNotificationRow` | N | E | W2-15 |
| `WeaveFileRow` | N | E | W2-16 |
| `WeaveMediaGrid`, `WeaveVideoThumb` | N | E | W2-17 |
| `WeaveMediaViewer` | N | E | W2-18 |
| `WeaveAvatarStack`, `WeaveHeroHeader` | N | C | W2-20 |
| `WeaveStatTile`, `WeaveTileGrid` | N | E | W2-21 |
| `WeaveTimeGrid`, `WeaveWeekStrip` | N | E | W2-28 |
| `WeaveCountdown` | N | E | W2-29 |
| `WeaveFlipCard`, `WeaveSwipeDeck` | N | E | W2-30 |
| `WeaveGradeBar`, `WeaveAnswerFeedback` | N | E | W2-31 |
| `WeaveMarkdown` (expanded), `WeaveStreamingText` | R/N | D | W2-33 |
| `WeaveDiffView`, `WeaveLogView` | N | D | W2-34 |
| `WeaveSuggestionChips`, `WeaveFeedbackRow`, `WeaveSourceList` | N | E | W2-36 |
| `WeaveStreak`, `WeaveLevelMeter` | N | E | W2-38 |
| `WeaveMessageList` | N | E | W3-01 |
| `WeaveAssistantTurn` | N | D | W3-02 |
| `WeaveAgendaList`, `WeaveEventRow` | N | E | W2-40 |
| `WeaveCodeBlock`, `WeaveInlineCode` | R | D | W1-28 |

### Charts and meters
| Component | | Mod | Pkg |
|---|---|---|---|
| `WeaveLineChart` (area, axes, inspection, comparison), `WeaveBarChart` (grouped, stacked, horizontal, negatives) | R | D | W1-29 |
| `WeaveSparkline`, `WeaveHeatmap`, `WeaveStackedBar` | R | D | W1-30 |
| `WeaveProgressBar` (indeterminate, buffer, label), `WeaveSpinner`, `WeaveSkeleton`, `WeaveProgressRing` | R | C/E | W1-18 |
| `WeaveLimitBar`, `WeaveSegmentedProgress`, `WeaveStepIndicator` | N | C | W1-41 |
| `WeaveDonutChart`, `WeaveGauge`, `WeaveUptimeBar` | N | D | W1-42 |

### Layout, navigation and adaptive
| Component | | Mod | Pkg |
|---|---|---|---|
| `WeaveNavBar` (+ Floating), `WeaveNavRail`, `WeaveScaffold` (insets, rail slot), `WeaveTabScreens` | R/N | C | W1-09 |
| `WeaveTopBar` (collapsing, scrolled-under, selection mode) | R | C | W1-10 |
| `WeaveListRow` (long-press, meta, 3 lines, emphasis, checkable) | R | C | W1-11 |
| `WeaveGroup`, `LazyListScope.weaveGroup`, `LazyListScope.weaveSection`, `WeaveSectionHeader`, `WeaveFootnote`, `WeaveDivider` | R/N | C | W1-12 |
| `WeaveCard` (selected, enabled, long-press), `WeaveThumbnailCard` | R | C/E | W1-13 |
| `WeaveDisclosure` (replaces Accordion + DisclosureRow) | R | E | W1-24 |
| `WeaveSwipeActions` (multi, two-stage, a11y), `WeavePullToRefresh` | R | E | W1-25 |
| `WeaveReorderableList` | R | E | W1-26 |
| `WeaveDrawer` (edge drag, permanent), `WeaveNavDrawerItem` | R/N | E | W1-27 |
| `WeaveScreens` (predictive back), `WeaveDetailGroup`/`Row` (total row) | R | C | W1-34 |
| `WeaveBreadcrumbs` | N | C | W1-37 |
| `WeaveBottomActionBar`, `WeaveSelectionBar` | N | C | W2-02 |
| `WeaveListDetail`, `WeaveSupportingPane` | N | C | W2-04 |
| `WeaveBoard` | N | E | W2-37 |
| `WeavePrivacyCover`, `Modifier.weaveSecureWindow` | N | C | W1-47 |
| `WeaveWizard` | N | C | W3-05 |

### Feedback and overlays
| Component | | Mod | Pkg |
|---|---|---|---|
| `WeaveDialog` (confirm loading/disabled, icon) | R | C | W1-14 |
| `WeaveSheet` (detents, non-modal, wide-screen), `WeaveSheetPages`, `WeaveFullScreenSheet`, `WeaveOptionSheet` | R | C/E | W1-15 |
| `WeaveMenu` (+ sections, dividers, submenus, disabled, shortcuts) | R | C | W1-16 |
| `WeaveSnackbar` (tone, icon, duration, countdown), host, `WeaveBanner` | R | C | W1-17 |
| `WeaveTooltip`, `WeaveRichTooltip`, `WeaveThinking`, `WeaveOnboardingPage`, `WeaveThemeReveal` | R/N | E | W1-33 |
| `WeaveEmptyState`, `WeaveErrorState`, `WeaveSuccessState`, `LazyListScope.weaveLoadState` | R/N | C | W2-01 |
| `WeavePopover` | N | C | W2-03 |
| `WeaveFilterSheet` | N | E | W3-04 |

## 1.4 Patterns

Patterns are documented in `docs/patterns/<name>.md` (W5-05) and demonstrated by recipes. Each pattern page has: *when*, *anatomy*, *which Weave pieces*, *do/don't*, *recipe link*.

| Pattern | Built from |
|---|---|
| App shell (adaptive) | `WeaveScaffold`, `WeaveNavBar`/`WeaveNavRail`/`WeaveDrawer(permanent)` by `Weave.window`, `WeaveTabScreens`, `WeaveScreens` |
| List → detail (adaptive) | `WeaveListDetail` on Medium/Expanded, `WeaveScreens` push on Compact |
| Choosing an overlay | audit table, extended with `WeavePopover` (free content at trigger), non-modal `WeaveSheet` (map-style persistent panel) |
| Choosing a transition | audit table + `sharedBounds` (card grows into detail), `flip` (two faces of one thing) |
| Selection mode | long-press row → `WeaveSelectionState` → `WeaveTopBar(selection)` or `WeaveSelectionBar` → bulk action → undo snackbar |
| Create / edit / delete with undo | Fab → `WeaveFullScreenSheet` + `WeaveForm` → snackbar; delete → `WeaveDialog(danger)` or swipe + undo |
| Validation | validate after first blur, then on change; on submit `WeaveErrorSummary` + focus first error |
| Loading → content → empty → error | `WeaveSkeleton` shaped like content, `fadeThrough`, `WeaveEmptyState` / `WeaveErrorState` |
| Paging | `LazyListScope.weaveLoadState` footer: loading, error + retry, end |
| Pull to refresh + stale data | `WeavePullToRefresh`, `WeaveSyncIndicator` "Updated 5m ago" |
| Offline | `WeaveBanner(Warning)` at top + stale indicator; full-page `WeaveStatusScreen(Offline)` only when nothing cached |
| Search | collapsed trigger → `WeaveSearchBar` expanded → recents/suggestions → scopes → results with `WeaveHighlightedText` → no-results state |
| Filter and sort | `WeaveFilterSummary` row → `WeaveFilterSheet` (facets, apply/reset, active count) → `WeaveSortControl`; `WeaveSavedViews` |
| Date-grouped history | `weaveSection(sticky)` + `WeaveDateHeader(trailing = total)` + rows with `WeaveAmountText` (transactions, activity, logs) |
| Conversation | `WeaveMessageList` + `WeaveComposer` + jump-to-latest + typing indicator |
| Assistant turn | `WeaveAssistantTurn`: thinking → steps (approve/deny) → streaming Markdown → sources → feedback row |
| Feed | `WeaveContentCard` list + reactions + `weaveLoadState` + pull to refresh; comments open `WeaveThread` |
| Card session | `WeaveSwipeDeck` / `WeaveFlipCard` + `WeaveSegmentedProgress` + `WeaveGradeBar` → summary `WeaveSuccessState` |
| Dashboard | `WeavePeriodSwitcher` + `WeaveTileGrid` of `WeaveStatTile` + charts, adaptive columns |
| Auth and entry | launch → onboarding → sign in/up → code verify → permission rationale → shell |
| Lock | `WeavePrivacyCover` on background, `WeaveLockScreen` (biometric button + PIN keypad) |
| Settings | sections of rows with controls, dependent rows, destructive zone at the end |
| Secret value | `WeaveSecretValue`: masked → reveal (auto-hides after `timing.secretAutoHide`) → copy |
| Drag and drop | reorder within list; move across board columns; drop files into `WeaveFileDropZone` |
| Keyboard and pointer | focus ring, hover, context menu on secondary click, `weaveShortcuts`, `WeaveCommandPalette` |

## 1.5 Screen templates (module `templates`, Wave 4)

Each template is a published, slot-based composable **and** a catalog recipe with fake data. Templates own layout, motion and states; apps fill slots with data.

| Template | Pkg | Covers |
|---|---|---|
| `WeaveAppShell` | W4-01 | bar/rail/permanent drawer by window class, tab screens, drill-in stack |
| `WeaveListDetailScreen` | W4-01 | master-detail on tablets, push on phones |
| `WeaveListScreen` | W4-02 | search, filters, paging, empty/error, selection mode, FAB |
| `WeaveDatedListScreen` | W4-02 | date-grouped history with section totals and a summary header |
| `WeaveDetailScreen` | W4-03 | hero header, sections, bottom action bar, overflow menu |
| `WeaveProfileScreen` | W4-03 | profile header, stats, tabs, content list, edit photo |
| `WeaveFormScreen` | W4-04 | create/edit in full-screen sheet, validation, discard prompt |
| `WeaveWizardScreen` | W4-04 | multi-step with step indicator and back/next bar |
| `WeaveSettingsScreen`, `WeaveAboutScreen`, `WeaveChangelogScreen` | W4-05 | preferences, about/version/licences, what's new |
| `WeaveSearchScreen` | W4-06 | recents, suggestions, scopes, results, no results |
| `WeaveOnboardingFlow`, `WeaveLaunchScreen`, `WeavePermissionScreen` | W4-07 | entry, branded hand-off, rationale and denied-forever |
| `WeaveAuthScreen`, `WeaveCodeVerifyScreen`, `WeaveLockScreen` | W4-08 | sign in/up/forgot, OTP, biometric/PIN unlock |
| `WeaveStatusScreen` | W4-09 | full-page error, offline, success, empty, maintenance, quota/rate-limit |
| `WeaveChatScreen`, `WeaveThreadScreen` | W4-10 | conversation, comment thread |
| `WeaveAssistantScreen` | W4-11 | assistant transcript, suggestions, panel layout on wide screens |
| `WeaveFeedScreen`, `WeaveNotificationsScreen` | W4-12 | feed, notification centre |
| `WeaveDashboardScreen` | W4-13 | period, KPI tiles, charts, adaptive grid |
| `WeaveCalendarScreen` | W4-14 | month / week / day / agenda with view switch |
| `WeaveBoardScreen` | W4-15 | kanban columns |
| `WeaveCardSessionScreen`, `WeaveQuestionScreen` | W4-16 | flashcards/review/triage sessions; quizzes and surveys |
| `WeaveTimerScreen`, `WeavePlanPickerScreen` | W4-17 | countdown sessions; paywall/plan choice |
| `WeaveTransferScreen` | W4-18 | import/export: pick → progress → summary |

## 1.6 Example flows (catalog "Flows" tab, Wave 5)

Each flow wires several templates with fake in-memory state, so an agent can see a whole journey. Flows live in `CAT/flows/`.

| Flow | Pkg | Journey |
|---|---|---|
| F1 Records CRUD | W5-01 | list → search/filter → detail → edit (validation) → delete with undo → bulk select & archive |
| F2 Entry | W5-01 | launch → onboarding → sign up → code verify → notification permission → app shell |
| F3 Adaptive shell | W5-01 | same app at phone, foldable and tablet widths: bar → rail → list-detail |
| F4 Conversation | W5-02 | chat with people: send, reply, react, attachments, jump to latest |
| F5 Assistant | W5-02 | prompt suggestions → thinking → tool steps needing approval → streaming answer → sources → feedback |
| F6 Feed and thread | W5-02 | feed → like → open thread → reply with mention → profile → follow |
| F7 Planner | W5-03 | check rows with subtasks → due date quick picks → recurrence → calendar week view → board drag |
| F8 Money | W5-03 | dated transactions with day totals → period switch → budget limit bar → amount entry → dashboard |
| F9 Study | W5-03 | deck → flip and grade session → summary with streak → progress path |
| F10 Settings and safety | W5-04 | settings → theme mode with reveal → secret value reveal/copy → lock screen → about |
| F11 Offline and sync | W5-04 | offline banner → stale data → sync failure → retry → synced |
| F12 Files and media | W5-04 | file drop/pick → transfer progress → media grid selection → viewer zoom → share preview |

## 1.7 Fixes for the audit's inconsistencies

| Audit finding (§7, §9) | Fix | Pkg |
|---|---|---|
| No visible focus outside text input | Focus-visible ring in Layer 0 | P0-09 |
| Headers/titles not headings | `weaveHeading()` on SectionHeader, Dialog, Sheet, EmptyState, OnboardingPage, HeroHeader, Markdown h1–h3 | W1-12, W1-14, W1-15, W2-01, W1-33, W2-33 |
| Field label/helper/error not linked | `WeaveBasicField` semantics | P0-10, W1-04 |
| Snackbar, banner, thinking not live regions | `weaveLiveRegion()` | W1-17, W1-33 |
| Skeleton leaves content readable | covered content `weaveHidden()`, skeleton reads "Loading" | W1-18 |
| Menu/option-sheet selection silent; RadioList Button role | `WeaveAction.Select(role)`; RadioButton role everywhere for single choice | W1-06, W1-15, W1-16 |
| Accordion/disclosure lack expanded state | `WeaveAction.Expand` | W1-24 |
| Swipe/reorder gesture-only | `weaveA11yActions` alternatives | W1-25, W1-26 |
| Charts without descriptions/values | mandatory `description`, per-point semantics via inspection | W1-29, W1-30, W1-42 |
| Calendar days read only a number; today colour-only | full date label, "today" in state description, today ring | W1-23 |
| Slider no label; setProgress while disabled | `label`, disabled ignores setProgress | W1-22 |
| Status text contrast failures | `*Text` roles | P0-04 |
| `borderStrong` < 3:1 (Quill dark, Tide Foam) | validator rule + new values | P0-04 |
| Missing `enabled` on 12 components | added | W1-02, W1-06, W1-07, W1-08, W1-16, W1-21, W1-22, W1-23, W1-32 |
| No error state: DropdownField, Checkbox, Image | added | W1-21, W1-06, W1-20 |
| No indeterminate: ProgressBar, Checkbox | added | W1-18, W1-06 |
| Dialog confirm no disabled/loading | added | W1-14 |
| No hover anywhere | Layer 0 hover | P0-09 |
| Duplicate copy action | Markdown uses `WeaveCopyButton` via `WeaveCodeBlock` | W1-28, W2-33 |
| Duplicate code block | Markdown fences render `WeaveCodeBlock` | W2-33 |
| MetaChip ≈ Badge(Neutral) | MetaChip ground-less | W1-19 |
| Accordion ≈ DisclosureRow | `WeaveDisclosure` | W1-24 |
| Four single-choice components, different semantics | one Select semantics; documented roles: RadioList (inline), OptionSheet (many), Menu (at trigger), ListRow(selected) (settings) | W1-06, W1-11, W1-15, W1-16 |
| Three BasicTextField builds | `WeaveBasicField` | P0-10, W1-04, W1-05, W2-39 |
| Reorder raw shadow, owns LazyColumn, no auto-scroll | `WeaveLift.Dragging`, `WeaveReorderState` modifiers | P0-09, P0-12, W1-26 |
| Dialog pads with `space5` | `sheetInset` | W1-14 |
| `WeaveGroup` not lazy; catalog hand-builds GroupedRow | `LazyListScope.weaveGroup` | W1-12 |
| Catalog raw `.background()` in MotionScreen | replaced with `WeaveSurface` | P0-07 |
| InlineCode/Markdown ignore Quill code extras | `codeInline*` promoted to roles | P0-04, W1-28 |
| Unused tokens | `accentPressed` removed; `rowGap`/`sectionGap` used by templates; `base`/`slow` durations used by `countdown` defaults and template stagger; `enter` easing used by `sharedBounds` | P0-04, P0-07, Wave 4 |
| Dates millis vs LocalDate | `java.time` everywhere | W1-23 |
| Selection by index vs value | by value everywhere | W1-08, W1-09, W1-32 |
| Disclosure naming drift | A7 rule | W1-24, W1-27 |
| DatePicker cannot set first weekday | `firstDay` | W1-23 |
| Unused `val motion` (3 places) | removed | P0-01 |
| No public overlay host / popup primitive | `rememberWhileOpen`, `WeavePopup`, `WeaveOverlayWindow` | P0-10 |
| Tide today marker invisible | today ring uses `focusRing` at `stroke.emphasis` | W1-23 |
| Markdown: bare links, task items, line breaks | added | W2-33 |
| Hardcoded values §3.14, opacity literals §3.10 | tokens | P0-05 |
| Stale documentation (audit table) | corrected | W5-06 |
| Landscape and cutout insets | `WeaveScaffold(contentWindowInsets = safeDrawing)` | W1-09 |
| Font scaling: avatar initials, bar labels | initials scale with size; nav labels capped at 1.3× stays, documented | W1-19, W1-09 |
| No automated a11y test; no tablet/landscape screenshots | `assertWeaveA11y`, width variants | P0-03 |
| `components-data` unproven API | redesigned on chart core; exercised by templates and flows | W1-28…30, Wave 4–5 |

The full archetype-by-archetype coverage plan is the matrix in Part 7.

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

# Part 3 — Phase 0: Foundation and frozen contracts

Phase 0 runs **sequentially**, one package at a time, before any parallel work. Each P0 package merges to the integration branch before the next starts. When P0-13 merges, every contract below is **frozen**: no later package may change a name, parameter, type, default or documented behaviour. A worker who needs a change stops and reports (C15); only the owner can approve a contract change (Part 6, §6.8).

Two kinds of frozen contract:

- **F-contracts** — foundation, tokens and primitives. Implemented in Phase 0.
- **C-contracts** — target APIs of redesigned existing components. Frozen now so later waves can code against them; implemented in Wave 1.

Each later package's own published API (as specified in Part 4) also freezes when that package is accepted.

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

## 3.3 Phase 0 packages

Phase 0 packages are written in the same format as Part 4. They are sequential: each depends on all earlier P0 packages. Phase 0 packages may edit existing shared code (that is their purpose); their owned lists say exactly what.

### P0-01 · Split grouped files, extract demos

**Wave 0 · L · all component modules + catalog** · Depends on: nothing.

**Goal:** make one component per file so later packages never share a file. Pure refactor: no behaviour, API or snapshot change.

**Owned files:**
- Every file under `components/src/main/kotlin/com/muthukumar/weave/components/`, `components-extended/src/main/kotlin/com/muthukumar/weave/components/`, `components-data/src/main/kotlin/com/muthukumar/weave/components/` (split, create, delete).
- New internal helper files `<module>/src/main/kotlin/com/muthukumar/weave/components/internal/*.kt` (package `com.muthukumar.weave.components.internal`) for private helpers shared by several components.
- Every test file under those modules' `src/test/kotlin/…/components/` (split per component).
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/demos/*.kt` (new, one per existing component), `CAT/CatalogEntries.kt` (rewritten to call `<Name>Demo()`), `CAT/CatalogDemoHelpers.kt` (new: `DemoColumn`, `DemoSection`, moves `OverlayDemo` here).

**Do:**
1. For each of the 85 components, move it (with its preview, its models/enums and private helpers used only by it) to `WeaveName.kt`. Models used by several components go in the file of the component they are named after (e.g. `WeaveTone` stays in foundation; `WeaveIconAction` stays where it is until P0-11 moves it).
2. Private helpers used by several components → `internal/<Topic>.kt` as `internal`. List them in the report; they become read-only to later packages.
3. Split tests the same way (`WeaveButtonTest.kt` …); snapshot folder names must not change.
4. Move each component's catalog demo lambda into `CAT/demos/<Name>Demo.kt` as `internal fun <Name>Demo()`.
5. Remove the three unused `val motion` locals (audit §7).

**Acceptance:**
- [ ] `ls <module>/…/components/` shows one `Weave*.kt` per public component (plus `internal/`).
- [ ] `git diff --stat` on `src/test/snapshots/` is empty; `verifyRoborazziDebug` passes in all three modules unchanged.
- [ ] `.api` dumps unchanged (`weaveAbiCheck` passes).
- [ ] Catalog smoke test passes.
- [ ] C14 items that apply (no API, no new states).

**Verify:**
```bash
./gradlew :components:compileDebugKotlin :components-extended:compileDebugKotlin :components-data:compileDebugKotlin
./gradlew :components:verifyRoborazziDebug :components-extended:verifyRoborazziDebug :components-data:verifyRoborazziDebug
./gradlew :components:weaveAbiCheck :components-extended:weaveAbiCheck :components-data:weaveAbiCheck
./gradlew :catalog:testDebugUnitTest --tests '*CatalogSmokeTest'
./gradlew :architecture:test
```
**Shared-file requests:** none (P0-01 owns the catalog registry for this one change; Opus confirms).
**Done report:** C17. List every internal helper file and what it holds.

### P0-02 · Module scaffold, annotations, registries, docs index

**Wave 0 · L** · Depends on: P0-01. Contracts produced: F-ANNOT, F-MODULE.

**Owned files:**
- `templates/` (new module: `build.gradle.kts`, `src/main/kotlin/com/muthukumar/weave/templates/WeaveTemplatesInfo.kt` placeholder object, `src/test/kotlin/…/templates/TemplatesSmokeTest.kt`, `api/templates.api`)
- `F/WeaveComponent.kt` (annotations + categories)
- `build-logic/**` generator and docs generator sources (`newComponent`, `weaveDocs`), and their tests
- `architecture/**` (source-rule tests for new direction rules)
- `catalog/src/main/kotlin/com/muthukumar/weave/catalog/{TemplateEntries.kt,FlowEntries.kt,TemplatesScreen.kt,FlowsScreen.kt,CatalogActivity.kt,ComponentsScreen.kt}` (tabs + search)
- `catalog/build.gradle.kts`, `settings.gradle.kts`, `version-catalog/**`, `components-data/build.gradle.kts` (add `components-extended` dependency)
- `docs/index.md` (generated output committed once here)

**Do:** implement F-ANNOT and F-MODULE exactly. `WeaveChanged` is `@Repeatable`. Docs generator includes templates and keywords and writes `docs/index.md`. Catalog Components tab gets a search field (`WeaveSearchField`) filtering by name and keywords.

**Acceptance:**
- [ ] `./gradlew newComponent --name=Probe --category=Content --tier=templates` creates the ST file set with a failing `TODO` KDoc; delete the probe before committing.
- [ ] Architecture tests fail on a deliberately wrong import (write the negative test) and pass on main.
- [ ] Catalog shows Templates and Flows tabs (empty states using `WeaveEmptyState`).
- [ ] `weaveCheck` green.

**Verify:** `./gradlew :templates:compileDebugKotlin :architecture:test weaveDocs :catalog:testDebugUnitTest` then `./gradlew weaveCheck`.
**Shared-file requests:** `SPEC.md › Component Tiers`: add "Templates" tier section; `docs/using-weave.md`: dependency line for `weave-templates`.
**Done report:** C17.

### P0-03 · Testing helpers

**Wave 0 · M** · Depends on: P0-02. Contract: F-TEST.

**Owned files:** `testing/**`; every `TestThemes.kt` copy (via the existing marker mechanism); `components/src/test/kotlin/com/muthukumar/weave/components/TestingHelpersSelfTest.kt`.

**Do:** implement F-TEST. `assertWeaveA11y` rules exactly as listed; each rule has a self-test with a passing and a failing composable. `weaveVariants` default output must be byte-identical file names to today for Phone.

**Acceptance:** [ ] existing snapshots verify unchanged; [ ] self-tests cover all five a11y rules; [ ] tablet variant renders a 1280×800 image.
**Verify:** `./gradlew :testing:test :components:testDebugUnitTest --tests '*TestingHelpersSelfTest' :components:verifyRoborazziDebug`
**Done report:** C17.

### P0-04 · Colour roles and validator

**Wave 0 · M** · Depends on: P0-03. Contract: F-COL.

**Owned files:** `build-logic/src/main/kotlin/weave/tokens/**` (TokenSpec, parser, validator, codegen) and tests; `F/WeaveColors.kt`; `F/WeaveTone.kt` (or wherever `WeaveTone` lives after P0-01); `F/WeaveTheme.kt` (colour fade list); `themes/*/` generated Kotlin (regenerated); `docs/tokens.md`; every component file that reads `accentPressed` (none expected) or renders tone text (`WeaveBadge.kt`, `WeaveBanner.kt` — switch content to tone content only; no other change).

**Shared-file requests (Opus applies to `tokens/*.tokens.json`):** exactly the table in F-COL. If derivation fails a rule, request explicit values.

**Acceptance:** [ ] validator unit tests for each new rule (pass and fail cases); [ ] generated values for all 8 theme/modes listed in the report as a table; [ ] the audit's 13 failing contrast pairs now ≥ 4.5 (badge text) / ≥ 3 (`borderStrong`), computed in a test; [ ] Badge and Banner snapshots re-recorded and reviewed (only text colour changes).
**Verify:** `./gradlew -p build-logic test`; `./gradlew :foundation:compileDebugKotlin :components:recordRoborazziDebug --tests '*WeaveBadgeTest' --tests '*WeaveBannerTest'`; `./gradlew weaveCheck` (after Opus applies JSON).
**Done report:** C17 + the derived colour table.

### P0-05 · Non-colour tokens and literal removal

**Wave 0 · L** · Depends on: P0-04. Contracts: F-TYPE, F-SHAPE, F-SPACE, F-SIZE, F-METRICS, F-OPACITY, F-STROKE, F-TIMING, F-Z.

**Owned files:** `build-logic/src/main/kotlin/weave/tokens/**`; `F/WeaveType.kt`, `F/WeaveShapes.kt`, `F/WeaveSpace.kt`, `F/WeaveSize.kt`, new `F/WeaveMetrics.kt`, `F/WeaveOpacity.kt`, `F/WeaveStroke.kt`, `F/WeaveTiming.kt`, `F/WeaveZ.kt`; `F/Weave.kt` (accessors); `F/WeaveInteractive.kt` (ripple opacity); the component files that hold the literals in audit §3.10 and §3.14 (after P0-01 split: `WeaveSwipeActions.kt`, `WeaveReorderableList.kt`, `WeavePullToRefresh.kt`, `WeaveSheet.kt`, `WeaveDrawer.kt`, `WeaveCarousel.kt`, `WeaveThumbnailCard.kt`, `WeaveSlider.kt`, chart files, `WeaveSnackbarHost.kt`, `WeaveCopyButton.kt`, `WeaveMarkdown.kt`, `WeaveTooltip.kt`, `WeaveNavBar.kt`, `WeaveIconTile.kt`, `WeaveSpinner.kt`, `WeaveSkeleton.kt`, `WeaveThinking.kt`, `WeaveDialog.kt`, `WeaveSnackbar.kt`); `docs/tokens.md`.

**Shared-file requests:** `tokens/*.tokens.json`: `type.figure` per theme (F-TYPE table), `space.cardInset` per theme.

**Do:** add the token groups; replace every literal listed in audit §3.10/§3.14 and the dialog/snackbar width caps with tokens. Values must equal today's literals, so **no snapshot may change**. Add a lint/architecture rule flagging float literals in `Modifier.alpha`, `graphicsLayer { alpha = … }` and `Color.copy(alpha = …)` in component source.

**Acceptance:** [ ] grep for the literal values in component source returns nothing; [ ] snapshots unchanged; [ ] new rule has a failing test.
**Verify:** `./gradlew -p build-logic test`, `./gradlew :components:verifyRoborazziDebug :components-extended:verifyRoborazziDebug :components-data:verifyRoborazziDebug :architecture:test`, then `weaveCheck`.
**Done report:** C17.

### P0-06 · Window and adaptive primitives

**Wave 0 · S** · Depends on: P0-05. Contract: F-WINDOW.
**Owned files:** new `F/WeaveWindow.kt`; `F/WeaveTheme.kt` (provide `LocalWeaveWindow`, pointer/keyboard observation at root); `F/WeavePreview.kt` (window param); `foundation/src/test/kotlin/com/muthukumar/weave/WeaveWindowTest.kt`.
**Acceptance:** [ ] class boundaries tested at 599/600/839/840dp; [ ] `pointer` flips on hover event and back on touch; [ ] `weaveContentWidth` centres at 1280dp and fills at 411dp (snapshot).
**Verify:** `./gradlew :foundation:testDebugUnitTest --tests '*WeaveWindowTest'`, `weaveCheck`.

### P0-07 · Motion additions

**Wave 0 · S** · Depends on: P0-06. Contract: F-MOTION.
**Owned files:** `F/WeaveMotion.kt`; `CAT/MotionScreen.kt` (three new demos; replace raw `.background()` with `WeaveSurface`); `catalog/src/test/…/CatalogSmokeTest.kt` (count 22); `foundation/src/test/kotlin/com/muthukumar/weave/WeaveMotionTest.kt`.
**Shared-file requests:** `SPEC.md › Motion`: rows for `flip`, `sharedBounds`, `countdown`.
**Acceptance:** [ ] reduce-motion behaviour of each tested; [ ] `countdown` exact at 0/50/100%; [ ] MotionScreen has no raw modifiers.
**Verify:** `./gradlew :foundation:testDebugUnitTest --tests '*WeaveMotionTest' :catalog:testDebugUnitTest --tests '*CatalogSmokeTest'`.

### P0-08 · Icons

**Wave 0 · S** · Depends on: P0-07. Contract: F-ICONS.
**Owned files:** `tools/icons/build.mjs`; `F/WeaveIcons.kt`; `F/WeaveDefaultIcons.kt` (generated); icon snapshot test and images under `foundation/src/test/…`.
**Acceptance:** [ ] all roles resolve; substitutions listed; [ ] filled variants render filled at `iconMd`; [ ] icon snapshot sheet re-recorded and reviewed.
**Verify:** `node tools/icons/build.mjs && ./gradlew :foundation:compileDebugKotlin :foundation:weaveAbiUpdate :foundation:testDebugUnitTest` (restore api after).

### P0-09 · Layer 0 interaction and a11y modifiers

**Wave 0 · M** · Depends on: P0-08. Contracts: F-INTERACT, F-A11Y.
**Owned files:** `F/WeaveSurface.kt`, `F/WeaveInteractive.kt`, `F/WeaveAction.kt`, `F/WeaveIndication.kt`, `F/WeaveLift.kt`, new `F/WeaveA11y.kt`; foundation tests for each; every existing component snapshot that changes because a surface without a border gains nothing at rest (expected: none).
**Acceptance:** [ ] keyboard focus on a `WeaveButton` shows the 2dp `focusRing` line (keyboard snapshot) and touch focus does not; [ ] hover overlay appears only with `pointer`; [ ] `Expand`, `TriState`, `Select(role)` semantics asserted; [ ] `Click(onLongClick)` fires on long press and on secondary click; [ ] all existing snapshots unchanged.
**Verify:** `./gradlew :foundation:testDebugUnitTest :components:verifyRoborazziDebug :components-extended:verifyRoborazziDebug :components-data:verifyRoborazziDebug`.

### P0-10 · Field and overlay primitives

**Wave 0 · M** · Depends on: P0-09. Contracts: F-FIELD, F-OVERLAY.
**Owned files:** new `F/WeaveBasicField.kt`, `F/WeaveOverlay.kt`, `F/WeavePopup.kt`; the internal overlay helper file(s) created by P0-01 (removed/moved); `WeaveSheet.kt`, `WeaveDialog.kt`, `WeaveMenu.kt`, `WeaveFullScreenSheet.kt`, `WeaveOptionSheet.kt`, `WeaveDrawer.kt`, `WeaveTooltip.kt` (switch to public primitives, no behaviour change); foundation tests.
**Acceptance:** [ ] overlay snapshots unchanged; [ ] `rememberWhileOpen` keeps content until `isIdleClosed` (test); [ ] `WeaveBasicField` semantics test: label, helper, error read; content type set; [ ] `WeavePopup` positions Above when no room below (test at bottom edge).
**Verify:** `./gradlew :foundation:testDebugUnitTest :components:verifyRoborazziDebug :components-extended:verifyRoborazziDebug`.

### P0-11 · State, format and model primitives

**Wave 0 · M** · Depends on: P0-10. Contracts: F-SELECT, F-SCROLL, F-FORMAT, F-MODELS.
Also F-BADGE.
**Owned files:** new `F/WeaveSelection.kt`, `F/WeaveScrollBehavior.kt`, `F/WeaveFormat.kt`, `F/WeaveModels.kt`; the core file currently holding `WeaveIconAction` and the file holding `WeaveNavBadge` (move/replace; `WeaveNavBar.kt` switches to `WeaveBadgeValue` + `WeaveBadgedBox` with no visual change); `SF(WeaveBadgedBox, core)`; foundation tests (`WeaveFormatTest` with ≥ 40 cases including `en-IN` grouping, negatives, compact, relative dates across year boundaries).
**Shared-file requests:** `CatalogEntries.kt`: `WeaveBadgedBox` (Display). Migration: `WeaveNavBadge` → `WeaveBadgeValue`.
**Acceptance:** [ ] format outputs exactly as F-FORMAT examples; [ ] scroll behaviour fractions tested with a fake nested scroll; [ ] selection state transitions tested; [ ] BadgedBox snapshots (dot, 3, 120 → "99+", on icon and on avatar-sized box) and description test; [ ] NavBar snapshots unchanged.
**Verify:** `./gradlew :foundation:testDebugUnitTest`, then C13 for `WeaveBadgedBox` in `components`.

### P0-12 · Reorder and drag-and-drop primitives

**Wave 0 · L** · Depends on: P0-11. Contracts: F-REORDER, F-DND.
**Owned files:** new `F/WeaveReorder.kt`, `F/WeaveDragDrop.kt`; foundation tests `WeaveReorderTest.kt`, `WeaveDragDropTest.kt`; `catalog/src/main/kotlin/com/muthukumar/weave/catalog/demos/WeaveReorderDemo.kt`, `…/WeaveDragDropDemo.kt` and their demo tests.
**Shared-file requests:** `CatalogEntries.kt`: `WeaveReorder` (Layout), `WeaveDragDrop` (Layout).
**Acceptance:** [ ] reorder with handle and long press; auto-scroll at both edges; `canMove` respected; a11y move actions call `onMove`; [ ] cross-container drop computes index between items and at ends; a11y "Move to…" targets; [ ] haptics sequence asserted with a fake haptics provider; [ ] dragging uses `WeaveLift.Dragging`.
**Verify:** `./gradlew :foundation:testDebugUnitTest --tests '*WeaveReorderTest' --tests '*WeaveDragDropTest' :catalog:testDebugUnitTest --tests '*WeaveReorderDemoTest' --tests '*WeaveDragDropDemoTest'`.

### P0-13 · Chart core

**Wave 0 · M** · Depends on: P0-12. Contract: F-CHART.
**Owned files:** new `D/WeaveChartCore.kt`; `components-data/src/test/kotlin/com/muthukumar/weave/components/WeaveChartCoreTest.kt`; `components-data/src/test/snapshots/WeaveChartFrame/`; `CAT/demos/WeaveChartFrameDemo.kt` + demo test. Existing chart files keep compiling (they may keep their private drawing until Wave 1).
**Shared-file requests:** `CatalogEntries.kt`: `WeaveChartFrame` (Charts).
**Acceptance:** [ ] `weaveNiceTicks` tests (positive, negative, crossing zero, flat series, single point); [ ] frame snapshots: Ready, Loading, Empty, inspected; [ ] description and per-point nodes asserted; [ ] inspection fires `tick()` per index.
**Verify:** `./gradlew :components-data:testDebugUnitTest --tests '*WeaveChartCoreTest' :components-data:recordRoborazziDebug --tests '*WeaveChartCoreTest' :catalog:testDebugUnitTest --tests '*WeaveChartFrameDemoTest'`.

**Phase 0 exit:** Opus runs `./gradlew weaveCheck`, tags `phase0-frozen`, and from this point Part 3 is frozen.

---

# Part 4 — Work packages

## 4.0 How to read a package

```
### <ID> · <Title>
Wave · Size (S ≈ ⅓ session, M ≈ ½–⅔, L = one full session) · Module(s)
Depends on: packages + the exact contracts used
Implements: C-contracts (Wave 1 redesigns)
Owns: exact files (SF/ST expand per C2) + any extra paths
Shared-file requests: what Opus adds (formats below)
Spec: per component — Purpose · Anatomy · Variants & sizes · States · API · Slots · A11y · Motion · Do / Don't · Unlocks (audit archetypes)
Catalog: demo sections required
Accept: package-specific checklist (C14 common list always applies too)
Verify: C13 with the module and test names given
Report: C17 + any package-specific questions
```

Shared-file request shorthand (expand exactly):

- `CAT(Name, Category)` → in `CAT/CatalogEntries.kt`, above `// weave:catalog-imports`: `import com.muthukumar.weave.catalog.demos.NameDemo`; above `// weave:catalog-entries`: `CatalogEntry("Name", WeaveCategory.Category) { NameDemo() },`
- `UNCAT(Name)` → remove that component's import and entry.
- `TPL(Name, Kind)` → in `CAT/TemplateEntries.kt`: `import com.muthukumar.weave.catalog.recipes.NameRecipe` and `TemplateEntry("Name", WeaveTemplateKind.Kind) { NameRecipe() },`
- `FLOW(Title, Fn)` → in `CAT/FlowEntries.kt`: `import com.muthukumar.weave.catalog.flows.Fn` and `FlowEntry("Title") { Fn() },`
- `SPEC(tier, Name)` → add `Name` to `SPEC.md › Component Tiers › <tier>`.
- `MIG(old → new: how)` → a bullet in `docs/migration-0.2.md`.
- `LINT(Material → Weave)` → a `REPLACEMENTS` entry in `lint/src/main/kotlin/com/muthukumar/weave/lint/MaterialDetector.kt`.

Every package also owns `reports/<ID>.md`.

**Shim rule (Wave 1 BREAK items).** A package that breaks an existing signature keeps the old signature as `@Deprecated(level = WARNING)` in its own file, delegating to the new one, so other branches and the catalog keep compiling. W1-Z deletes all shims and migrates remaining callers.

---

## Wave 1 — Redesigns and dependency-free new atoms

### W1-01 · Buttons
**Wave 1 · M · core** · Depends on: P0 (F-INTERACT, F-SIZE, F-STROKE, F-A11Y) · Implements: C-BUTTON
**Owns:** SF(WeaveButton, core), SF(WeaveToggleButton, core)
**Shared:** CAT(WeaveToggleButton, Actions); SPEC(Core, WeaveToggleButton)

**WeaveButton (redesign).** Add `Large` (height `controlLg`, `bodyStrong`, horizontal padding `space6`) and `trailingIcon` (iconSm for Small, iconMd otherwise; for "Continue →", "Open ↗"). A button may have `icon` and `trailingIcon` together. While `loading`, both icons are replaced by the spinner at the leading position and the label stays (width never jumps). Focus ring and hover now come from Layer 0 — verify they show on every kind, including Text kinds (ring hugs the button shape).
**WeaveToggleButton (new).** Purpose: a two-state button whose label changes with state (Follow/Following, Subscribe/Subscribed, Save/Saved). Anatomy: WeaveButton visuals; off = Secondary, on = Tonal; label crossfades (`fadeThrough`) between `text` and `checkedText`; icon swaps with `WeaveIcon` swap. Sizes: Small/Medium/Large as WeaveButton. States: off, on, pressed, focus, hover, disabled. API: C-BUTTON. A11y: `WeaveAction.Toggle`; label is the current label; state description "On"/"Off" is **not** added (the label carries it). Haptic: `toggle(on)`. Do: use for a relationship state the user can undo. Don't: use for a setting (use `WeaveSwitch`) or a filter (use `WeaveChip`). Unlocks: profiles/follow, subscriptions.

**Catalog:** WeaveButton — every kind × 3 sizes; icon, trailing icon, both; loading; disabled; full width. WeaveToggleButton — off/on, with icon, sizes, disabled.
**Accept:** [ ] Large snapshot per kind; [ ] loading keeps width (measure test); [ ] keyboard focus snapshot for Primary and Text; [ ] toggle semantics and haptic asserted.
**Verify:** C13, M=`components`, tests `*WeaveButtonTest`, `*WeaveToggleButtonTest`, demos `*WeaveButtonDemoTest`, `*WeaveToggleButtonDemoTest`.

### W1-02 · Icon buttons
**Wave 1 · M · core** · Depends on: P0 (F-INTERACT, F-MODELS `WeaveIconAction`, F-BADGE) · Implements: C-ICONBUTTON
**Owns:** SF(WeaveIconButton, core), SF(WeaveIconToggleButton, core), SF(WeaveIconButtonPair, core)
**Shared:** CAT(WeaveIconToggleButton, Actions); SPEC(Core, WeaveIconToggleButton)

**WeaveIconButton.** Add `size` (Small: `controlSm` circle, `iconSm`; Medium: today's look), `loading` (icon replaced by `WeaveSpinner` at icon size, click disabled, description becomes "<description>, loading"), `badge` (wraps the icon in `WeaveBadgedBox`). Target stays ≥ 48dp for both sizes.
**WeaveIconToggleButton (new).** Purpose: icon-only on/off (favourite, bookmark, like, mute, pin). Anatomy: as WeaveIconButton; on shows `checkedIcon` (default the same icon) tinted `checkedTint`; ground (if `ground`) becomes `accentSubtle` when on. Use the filled icon roles (`heartFilled`, `starFilled`, `bookmarkFilled`) as `checkedIcon`. Motion: icon swap fades through; a one-shot scale 1→1.15→1 on turning on using `snappy()` (skipped under reduce motion). A11y: Toggle semantics with `contentDescription`. Haptic: `toggle(on)`. Unlocks: reactions/likes, favourites, pinned items.
**WeaveIconButtonPair.** Respect `WeaveIconAction.enabled` per half; focus ring per half.

**Catalog:** sizes × ground on/off × tint; loading; disabled; badge dot and count; toggle off/on for heart, star, bookmark; pair with one half disabled.
**Accept:** [ ] 48dp target at Small (a11y test); [ ] badge description appended; [ ] toggle on/off snapshots; [ ] pair half-disabled behaviour test.
**Verify:** C13, M=`components`, tests `*WeaveIconButtonTest`, `*WeaveIconToggleButtonTest`, `*WeaveIconButtonPairTest` + their demo tests.

### W1-03 · FAB and FAB menu
**Wave 1 · M · core** · Depends on: P0 (F-SCROLL, F-OVERLAY, F-MOTION) · Implements: C-FAB
**Owns:** SF(WeaveFab, core), SF(WeaveFabMenu, core)
**Shared:** CAT(WeaveFabMenu, Actions); SPEC(Core, WeaveFabMenu)

**WeaveFab.** Add `enabled` (ground `controlGround`, ink `textDisabled`) and `scrollBehavior`: the extended label collapses first (width animates with `gentle()`), then the whole FAB slides down by its height + bottom inset as `hiddenFraction` → 1. Values read in layout.
**WeaveFabMenu (new).** Purpose: a speed dial of 2–6 related create actions ("New task", "New note", "Scan"). Anatomy: FAB whose icon rotates 45° (add → close) when expanded; a scrim (`colors.scrim`) behind; items stack above the FAB, each a pill with label (`label` type) and `WeaveIconTile`-style icon on `surfaceOverlay`, lift Overlay. Motion: items rise with `popover(origin = FAB)` staggered by `motion.fast` / items; collapse reverses. States: collapsed, expanded, item pressed, disabled item (not supported: use fewer items). A11y: FAB is `Expand`; items are Click in order; Back and scrim tap collapse; focus moves to first item on expand. Don't: more than 6 items; navigation targets. Unlocks: FAB speed dial.

**Catalog:** FAB icon / extended / disabled; hide-on-scroll inside a demo LazyColumn; FAB menu with 3 and 6 items.
**Accept:** [ ] hide-on-scroll test drives `hiddenFraction` and asserts offset; [ ] FAB menu window snapshot expanded; [ ] Back collapses.
**Verify:** C13, M=`components`, tests `*WeaveFabTest`, `*WeaveFabMenuTest` + demos.

### W1-04 · Text fields and password field
**Wave 1 · L · core** · Depends on: P0 (F-FIELD, F-STROKE, F-COL) · Implements: C-TEXTFIELD
**Owns:** SF(WeaveTextField, core), SF(WeavePasswordField, core)
**Shared:** CAT(WeavePasswordField, Inputs); SPEC(Core, WeavePasswordField); LINT(`OutlinedTextField`/`TextField` with `PasswordVisualTransformation` → `WeavePasswordField`); MIG(lint message `WeaveTextField(secure = true)` → `WeavePasswordField`)

**WeaveTextField.** Rebuild on `WeaveBasicField`. Anatomy: label (`caption`, `textSecondary`) above a field box (`surface`, `control` shape, hairline `border`); inside: leading icon, prefix (`body`, `textTertiary`), input, suffix, clear button (when `clearable` and text not empty), `trailing` slot; below: helper or error (`caption`; error in `dangerText` with `alert` icon) and counter at end (`caption`, `textTertiary`; `dangerText` at the limit). States: default, focus (2dp `focusRing`), error (2dp `danger`), success (hairline → 2dp `success` border + `success` check icon at end), disabled (`textDisabled`, ground `controlGround`), read-only (no border, `surfaceRaised` ground, text selectable, no clear). `maxLength` blocks input beyond the limit and shows "12/80". A11y: label, helper/error and counter go through `WeaveBasicField` semantics (`semanticLabel`, `semanticHelper` = helper + counter, `semanticError`); clear button "Clear <label>". Motion: helper/error swap fades through; border width/colour via `color()`.
**WeavePasswordField (new).** A `WeaveTextField` with password transformation and a trailing `visible`/`hidden` icon button ("Show password"/"Hide password"); `contentType` = Password or NewPassword; `keyboardOptions` password type, no autocorrect. When `newPassword`, show nothing extra (strength is `WeavePasswordStrength`, W1-46). Unlocks: sign-in, show-password.
Do: show error only after the field was touched (document; enforcement is `WeaveForm`). Don't: use placeholder as label.

**Catalog:** label/placeholder/helper; prefix "₹", suffix "kg"; counter; clearable; success; error; disabled; read-only; multiline with maxLines 4; mono; leading icon; password show/hide; new-password.
**Accept:** [ ] all states snapshotted at font 1.0 and 2.0; [ ] maxLength blocks input (test); [ ] semantics test reads label, value, helper, counter, error; [ ] password toggle changes transformation and description; [ ] readOnly allows selection, blocks edits.
**Verify:** C13, M=`components`, tests `*WeaveTextFieldTest`, `*WeavePasswordFieldTest` + demos.

### W1-05 · Search field and inline text field
**Wave 1 · M · core** · Depends on: P0 (F-FIELD) · Implements: C-SEARCH
**Owns:** SF(WeaveSearchField, core), SF(WeaveInlineTextField, core)

**WeaveSearchField.** Rebuild on `WeaveBasicField` (`semanticLabel = label`). Add `onSearch` (IME action Search; also fires on hardware Enter). Collapsed form unchanged; on Expanded width the collapsed form is not used (always field). Keyboard: Escape clears, then blurs.
**WeaveInlineTextField.** Rebuild on `WeaveBasicField`; add `semanticLabel` derived from `placeholder` ("Title, edit box") so placeholder is no longer the only label (no API change: placeholder doubles as a11y label; document it).

**Catalog:** search empty/with text/collapsible/trigger, onSearch demo with a result count; inline field in title and body styles, disabled.
**Accept:** [ ] onSearch fires on IME and Enter; [ ] Escape behaviour; [ ] snapshots unchanged except where intended (report any diffs).
**Verify:** C13, M=`components`, tests `*WeaveSearchFieldTest`, `*WeaveInlineTextFieldTest` + demos.

### W1-06 · Checkbox, radio, radio list, switch
**Wave 1 · M · core** · Depends on: P0 (F-INTERACT `TriState`, `Select`, F-SHAPE `round`) · Implements: C-CHECK
**Owns:** SF(WeaveCheckbox, core), SF(WeaveRadio, core), SF(WeaveRadioList, core), SF(WeaveSwitch, core)
**Shared:** CAT(WeaveRadio, Inputs); SPEC(Core, WeaveRadio)

**WeaveCheckbox.** Tri-state overload: indeterminate draws a horizontal bar on `accent` fill. `error`: unchecked outline `danger`. Check mark draws in with `snappy()` path trim; reduce motion snaps.
**WeaveRadio (new).** 20dp `round` outline `borderStrong` 2dp; selected: `accent` ring + 8dp inner dot growing with `snappy()`. `Select(Radio)`; target via `weaveInteractive`. Use inside custom rows; prefer `WeaveRadioList` for plain lists.
**WeaveRadioList.** Use `WeaveRadio` in each row; `enabled` per option; role RadioButton + selected state; selection single-owner. Haptic `tick()`.
**WeaveSwitch.** `label` sets the a11y label when used outside a row.

**Catalog:** checkbox on/off/indeterminate/error/disabled, with label; radio selected/unselected/disabled; radio list with subtitles and one disabled option; switch on/off/disabled, standalone with label.
**Accept:** [ ] indeterminate semantics (`ToggleableState.Indeterminate`); [ ] RadioList role = RadioButton (a11y test); [ ] disabled option ignores taps.
**Verify:** C13, M=`components`, four tests + demos.

### W1-07 · Chips
**Wave 1 · S · core** · Depends on: P0 (F-INTERACT) · Implements: C-CHIP
**Owns:** SF(WeaveChip, core), SF(WeaveChipRow, core)

**WeaveChip.** `enabled` (ink `textDisabled`, no ripple). `onRemove` makes an input chip: trailing `close` icon (iconSm) with its own 48dp extended target and description "Remove <text>"; chip body still toggles `selected` if `onClick` given. Removal animates with `expandCollapse()` when used in `WeaveChipRow` (row uses `WeaveForEach`). Keyboard: Backspace/Delete on a focused removable chip calls `onRemove`.
**WeaveChipRow.** Keyed children animate in and out (removal collapses with `expandCollapse()`). No API change; wrapping chip layouts belong to `WeaveFilterSummary` and `WeaveTagField`.

**Catalog:** selected/unselected/disabled; with icon, with avatar leading; removable; single-choice row; removal animation.
**Accept:** [ ] remove target ≥ 48dp and described; [ ] Backspace removes; [ ] disabled blocks.
**Verify:** C13, M=`components`, tests `*WeaveChipTest`, `*WeaveChipRowTest` + demos.

### W1-08 · Segmented control, tabs, tab pager
**Wave 1 · L · core** · Depends on: P0 (F-INTERACT `Select(Tab)`, F-BADGE) · Implements: C-SEG, C-TABS
**Owns:** SF(WeaveSegmented, core), SF(WeaveTabs, core), SF(WeaveTabPager, core)
**Shared:** CAT(WeaveTabPager, Navigation); SPEC(Core, WeaveTabPager); MIG(`WeaveSegmented(options: List<String>, selected: Int, onSelect: (Int)->Unit)` → `WeaveSegmented(options, selected = options[i], onSelect = { … }, label = { it })`); MIG(`WeaveTabs(tabs: List<String>, selected: Int, …)` → value-based with `tab = { WeaveTab(it) }`)

**WeaveSegmented.** Value-based; optional icon per option (iconSm before the label; the label is always shown). `enabled = false` greys the whole control. Pill glide unchanged. Shim: old index API.
**WeaveTabs.** Value-based. Fixed (equal width, today) or `scrollable` (content width, padding `space4`, edge fade, selected tab scrolled into view with `gentle()`). Each tab: optional icon above or before label (before when scrollable), optional badge via `WeaveBadgedBox`, disabled tabs skip selection and focus order stays. Underline glides; `Select(Tab)`. Shim: old index API.
**WeaveTabPager (new).** Tabs + `HorizontalPager` of pages, synced both ways: swiping moves the underline proportionally (read in draw), tapping animates the pager with `sharedAxis(X)` spec. Keeps neighbour pages composed (beyondViewportPageCount 1). Unlocks: swipeable tab pages (profile tabs, category tabs).

**Catalog:** segmented 2/3/4 options, with icons, disabled; tabs fixed 2–4; scrollable 8 tabs with badges and one disabled; tab pager with 4 pages.
**Accept:** [ ] swipe moves underline continuously (test reads offset at 50%); [ ] disabled tab not selectable; [ ] shims compile old call sites (test file calls both).
**Verify:** C13, M=`components`, three tests + demos.

### W1-09 · Navigation bar, nav rail, scaffold, tab screens
**Wave 1 · L · core** · Depends on: P0 (F-WINDOW, F-SCROLL, F-BADGE, F-MODELS) · Implements: C-NAV
**Owns:** SF(WeaveNavBar, core), SF(WeaveNavRail, core), SF(WeaveScaffold, core), SF(WeaveTabScreens, core)
**Shared:** CAT(WeaveNavRail, Navigation); SPEC(Core, WeaveNavRail); MIG(`WeaveNavItem(label, icon, badge: WeaveNavBadge)` + index selection → `WeaveNavItem(key, label, icon, badge = WeaveBadgeValue…)` + value selection)

**WeaveNavBar.** Value-based. `Docked`: today's bar. `Floating`: a `pill` bar inset by `screenGutter` from the sides and bottom inset, lift Raised, items icon (+ label per theme flag), selected item on `navSelected` pill; optional `action` renders as a separate `round` 56dp button to the end of the bar (Northstar's + button). `scrollBehavior` hides the bar by sliding down with `hiddenFraction`. Hidden with keyboard (as today). Badges via `WeaveBadgedBox`. Labels capped at `metrics.navLabelMaxScale`.
**WeaveNavRail (new).** Purpose: primary navigation on Medium/Expanded width. Anatomy: vertical column `railWidth` wide on `background`, optional `header` (FAB or menu button), items (icon 24 + label `caption` below; selected on `navSelected` pill 56×32 behind the icon), optional `footer` (settings, account). Items top-aligned after header with `space3` gaps. A11y: Tab role + selected; badges described. Motion: selection pill single-owner colour change. Unlocks: side nav / nav rail.
**WeaveScaffold.** `navRail` slot at start (content shifts, never overlaps); `contentWindowInsets` (default `safeDrawing`) applied to content edges not covered by bars — handles landscape and display cutouts; `scrollBehavior` is passed to children by the caller (no automatic wiring) — the parameter installs `nestedScroll` on the content container.
**WeaveTabScreens.** Unchanged behaviour; generic over T (already). Verify works with value keys.

**Catalog:** bar docked 3/4/5 items with dot and count badges; floating with action; hide on scroll; rail with header FAB and footer; scaffold at Phone/PhoneLandscape/Tablet widths with bar vs rail.
**Accept:** [ ] width-variant snapshots for scaffold (Phone, PhoneLandscape, Tablet); [ ] cutout/landscape insets test with fake insets; [ ] rail Tab semantics; [ ] floating bar action is a separate focus stop.
**Verify:** C13, M=`components`, four tests + demos.

### W1-10 · Top bar
**Wave 1 · L · core** · Depends on: P0 (F-SCROLL, F-A11Y, F-MODELS) · Implements: C-TOPBAR
**Owns:** SF(WeaveTopBar, core)

**Spec.** Collapsing large title: with `largeTitle = true` and a `scrollBehavior`, the large title (`headline`) sits under the compact row and collapses into the compact `titleSmall` title as `collapsedFraction` → 1 (large title translates up and fades; compact title fades in after 60%). Without a behaviour, large title is static (today). `scrolledUnder`: the bar's ground changes from `background` to `surface` (borders theme: plus a bottom hairline) via `color()`. `search` row stays under the title and collapses with it. **Selection mode**: when `selection != null` the bar swaps (fadeThrough) to: close button ("Clear selection") at start, "<count> selected" title (rolling number), optional "Select all" text button, then `selection.actions` as icon buttons; ground `accentSubtle`. Back press while in selection calls `onClear` (BackHandler). Title `weaveHeading()` in both modes; count changes are a polite live region.
**Unlocks:** collapsing large title, scroll-under state, contextual selection mode.

**Catalog:** compact, with subtitle, back, actions; large static; large collapsing in a scrolling demo; with search row; selection mode with 3 actions and select-all.
**Accept:** [ ] collapse fractions 0/0.5/1 snapshots; [ ] scrolled-under colour; [ ] selection mode Back calls onClear; [ ] count announced.
**Verify:** C13, M=`components`, `*WeaveTopBarTest` + demo.

### W1-11 · List row
**Wave 1 · L · core** · Depends on: P0 (F-INTERACT `Click(onLongClick)`, `Toggle`, F-A11Y) · Implements: C-LISTROW
**Owns:** SF(WeaveListRow, core)

**Spec.** Additions: `onLongClick` (long press and secondary click; haptic `longPress()`); `checked` (selection mode: a 20dp `WeaveCheckbox` slides in at the start with `expandCollapse()`, the row becomes Toggle semantics, tap toggles; `leading` stays after the checkbox); `emphasis` (title `bodyStrong`, an 8dp `accent` dot before the title for unread — described "Unread"); `subtitleMaxLines` 1–2; `meta` third line under subtitle (`caption`, wraps; typically `WeaveMetaChip`s); `a11yActions` (forwarded, e.g. swipe alternatives). Height grows to content (min `rowHeight`). `selected` (radio check) keeps RadioButton role. Disabled: `textDisabled`, no ripple, checkbox disabled.
**Unlocks:** rich lists, long-press, metadata line, third line, unread/strong title, selection mode rows.

**Catalog:** title only; subtitle 1/2 lines; value; chevron; leading avatar/icon tile; trailing switch; control slot; meta line with 3 chips; emphasis unread; selection mode off/on/checked; long-press demo; disabled; quiet; compact theme param.
**Accept:** [ ] long-press fires and haptic once; [ ] checked mode semantics = checkbox; [ ] unread described; [ ] font 2.0 three-line row snapshot.
**Verify:** C13, M=`components`, `*WeaveListRowTest` + demo.

### W1-12 · Groups, lazy groups, sections
**Wave 1 · L · core** · Depends on: P0 (F-A11Y, F-INTERACT `Expand`) · Implements: C-GROUP
**Owns:** SF(WeaveGroup, core), SF(WeaveSectionHeader, core), SF(WeaveFootnote, core), SF(WeaveDivider, core), plus `components/src/main/kotlin/com/muthukumar/weave/components/WeaveLazyGroup.kt` and `components/src/test/kotlin/com/muthukumar/weave/components/WeaveLazyGroupTest.kt`, `components/src/test/snapshots/WeaveLazyGroup/`, `CAT/demos/WeaveLazyGroupDemo.kt` + demo test
**Shared:** CAT(WeaveLazyGroup, Layout)

**`LazyListScope.weaveGroup`.** Emits one lazy item per element with `weaveItemShape()` position-aware corners (first/middle/last/single) and `Gap` (2dp) or `Divider` separators, identical to `WeaveGroup` visually; items animate with `animateWeaveItem`. Horizontal gutter applied by caller (`contentPadding`).
**`LazyListScope.weaveSection`.** Emits a header item (`WeaveSectionHeader`) — `stickyHeader` when `sticky` (ground `background`, `WeaveZ.sticky`) — then `content` unless `collapsed == true`. Collapsible header shows a chevron rotating 0/−90° (`snappy`) and uses `Expand` semantics. `count` renders after the title in `textTertiary`.
**WeaveSectionHeader.** `weaveHeading()`; collapsible and count params; `trailing` slot already exists.
**Unlocks:** lazy grouped lists, sticky and collapsible section headers.

**Catalog:** grouped LazyColumn of 200 rows in 10 sticky sections; collapsible sections with counts; divider vs gap groups; footnotes.
**Accept:** [ ] corner shapes correct for 1, 2, 3+ items (snapshot); [ ] sticky header stays pinned (test scroll + bounds); [ ] collapse removes items and announces state; [ ] headings marked.
**Verify:** C13, M=`components`, tests `*WeaveGroupTest`, `*WeaveSectionHeaderTest`, `*WeaveLazyGroupTest`, `*WeaveFootnoteTest`, `*WeaveDividerTest` + demos.

### W1-13 · Cards
**Wave 1 · S · core, ext** · Depends on: P0 (F-INTERACT, F-SPACE `cardInset`, F-STROKE) · Implements: C-CARD
**Owns:** SF(WeaveCard, core), SF(WeaveThumbnailCard, ext)

**WeaveCard.** Padding `cardInset`. `selected`: border becomes `stroke.emphasis` in `accent` (one line, grown — not a second outline). `enabled = false`: content colour `textDisabled`, no ripple. `onLongClick`. In selection mode, callers pass `selected`; semantics become Toggle when both `onClick` and `selected` are used for selection — document: for selection use `onClick = { state.toggle(key) }` and `selected = state.isSelected(key)`; the card then reports selected state.
**WeaveThumbnailCard.** No API change. Ratio from `metrics.thumbnailRatio`; verify focus ring and hover.

**Catalog:** static, clickable, selected, disabled, long-press; thumbnail card grid.
**Accept:** [ ] selected border snapshot in all themes; [ ] disabled blocks clicks.
**Verify:** C13 M=`components` (`*WeaveCardTest`) and M=`components-extended` (`*WeaveThumbnailCardTest`) + demos.

### W1-14 · Dialog
**Wave 1 · S · core** · Depends on: P0 (F-OVERLAY, F-A11Y, F-SIZE) · Implements: C-DIALOG
**Owns:** SF(WeaveDialog, core)

**Spec.** Padding `sheetInset`; max width `dialogMaxWidth`; optional `icon` (iconXl in `accentText`, or `dangerText` when `danger`) centred above the title; title `weaveHeading()`; confirm button honours `confirmEnabled` and `confirmLoading` (dismiss button disabled while loading; scrim and Back do not dismiss while loading); pane title = title.
**Catalog:** plain; with text; danger; checkbox; custom content; icon; confirm disabled until checkbox ticked; confirm loading.
**Accept:** [ ] Back ignored while loading (test); [ ] heading semantics; [ ] window snapshots for icon and loading.
**Verify:** C13, M=`components`, `*WeaveDialogTest` + demo.

### W1-15 · Sheets
**Wave 1 · L · core, ext** · Depends on: P0 (F-OVERLAY, F-WINDOW, F-METRICS, F-INTERACT `Select(Option)`) · Implements: C-SHEET
**Owns:** SF(WeaveSheet, core), SF(WeaveSheetPages, core), SF(WeaveFullScreenSheet, core), SF(WeaveOptionSheet, ext)

**WeaveSheet.** `detents`: `Content` (wraps content up to `sheetMaxHeight`), `Half` (50% of window height), `Full` (`sheetMaxHeight`). With several detents the sheet opens at the smallest, drags between them (settle with `gentle()`, nearest by position + velocity), and content scrolls only at the largest. `modal = false`: no scrim, content behind stays interactive and readable, the sheet cannot be dismissed by outside tap, only by drag below its smallest detent or a close action (a persistent panel). Wide screens (Medium/Expanded): sheet is centred with max width `sheetMaxWidth`. Title `weaveHeading()`; pane title = title. Handle has a11y actions "Expand"/"Collapse" when detents > 1.
**WeaveSheetPages.** Pages slide with `sharedAxis(X)` (unchanged); back row uses `back` icon; heading on each page title.
**WeaveFullScreenSheet.** Expanded width: centred panel `contentMaxWidth` × 92% height with `dialog` shape, scrim behind.
**WeaveOptionSheet.** Rows use `Select(Option)` (announce "Selected"); search field appears automatically when options > 12 (`WeaveSearchField`, filters by `label`).

**Catalog:** sheet content/half/full detents; non-modal persistent panel over a list; sheet at tablet width; sheet pages; full-screen sheet phone vs tablet; option sheet with 40 options + search.
**Accept:** [ ] detent settle tests (drag + fling); [ ] non-modal leaves content clickable (test); [ ] tablet snapshots; [ ] option rows announce selection.
**Verify:** C13 M=`components` (three tests) and M=`components-extended` (`*WeaveOptionSheetTest`) + demos.

### W1-16 · Menus and context menu
**Wave 1 · L · core** · Depends on: P0 (F-OVERLAY `WeavePopup`, F-INTERACT `Click(onLongClick)`, `Select(Option)`) · Implements: C-MENU
**Owns:** SF(WeaveMenu, core), SF(WeaveMenuItem, core), SF(WeaveMenuSection, core), SF(WeaveMenuDivider, core), SF(WeaveSubmenuItem, core), SF(WeaveContextMenu, core)
**Shared:** CAT(WeaveMenuSection, Overlays), CAT(WeaveMenuDivider, Overlays), CAT(WeaveSubmenuItem, Overlays), CAT(WeaveContextMenu, Overlays); SPEC(Core, each); LINT(`DropdownMenu` → `WeaveMenu`)

**WeaveMenu.** Built on `WeavePopup` + `WeavePopupPanel` (min width 200dp, written as `Weave.space.space18 * 2 + Weave.space.space14`). `position`. Keyboard: arrows move, Enter activates, Escape closes, type-ahead jumps to first item starting with the letter.
**WeaveMenuItem.** `enabled` (ink `textDisabled`, skipped by arrows), `shortcut` (`caption`, `textTertiary`, end-aligned, e.g. "Ctrl+D"), `selected` → `Select(Option)` + check at end.
**WeaveMenuSection.** Optional title (`overline`/`label` per theme `uppercaseHeaders`), items below; `weaveHeading()` on title.
**WeaveMenuDivider.** Hairline `divider` with `space1` vertical margin.
**WeaveSubmenuItem.** Row with trailing chevron. Touch: tapping replaces the menu content with the submenu (`sharedAxis(X)`) and a back row ("Back", the parent label); pointer: hovering opens a cascading popup to the end side. `Expand` semantics.
**Modifier.weaveContextMenu.** Long-press (touch, haptic `longPress()`) or secondary click (pointer) opens a `WeaveMenu` at the press position (`WeavePopupPosition.AtOffset`). Adds an a11y custom action with `label`. Does not consume normal clicks.
**Unlocks:** menu sections, dividers, submenus, disabled items, shortcuts, context menus.

**Catalog:** menu with icons, subtitles, selected, danger, disabled, shortcuts; sections and dividers; submenu (touch and pointer); context menu on a list row and on an image.
**Accept:** [ ] keyboard navigation test; [ ] submenu both modes; [ ] context menu opens at offset (bounds test); [ ] a11y action present.
**Verify:** C13, M=`components`, six tests + demos.

### W1-17 · Snackbar and banner
**Wave 1 · M · core** · Depends on: P0 (F-A11Y, F-TIMING, F-MOTION `countdown`, F-COL) · Implements: C-SNACK
**Owns:** SF(WeaveSnackbar, core), SF(WeaveSnackbarHost, core), SF(WeaveBanner, core)

**WeaveSnackbar.** `tone` tints: Neutral keeps today's inverted look (`text` ground); other tones keep the inverted ground and colour only the icon (status colour) — contrast stays valid. `icon` before the message. `countdownProgress`: a hairline along the bottom edge shrinking from end to start (Northstar's countdown border), drawn in `background` at `opacity.dimmed`. Live region polite.
**WeaveSnackbarHost / state.** `duration`: Auto = `timing.snackbarShort`, or `snackbarLong` with action; Short/Long explicit; Indefinite until action or swipe. `countdown = true` drives progress with `motion.countdown(duration)`. Swipe sideways to dismiss (a11y action "Dismiss"). Newest replaces (unchanged). Pauses timer while touched or focused.
**WeaveBanner.** Content colours from `*Text`; `weaveLiveRegion()`; title `bodyStrong`.

**Catalog:** snackbar plain/action/tones/icon/countdown undo/indefinite; banner every tone with title, action, dismiss.
**Accept:** [ ] durations asserted with test clock; [ ] pause on touch; [ ] live region semantics; [ ] contrast test for banner text on each tone ground in all themes.
**Verify:** C13, M=`components`, three tests + demos.

### W1-18 · Progress and loading
**Wave 1 · M · core, ext** · Depends on: P0 (F-OPACITY, F-A11Y, F-MOTION) · Implements: C-PROGRESS
**Owns:** SF(WeaveProgressBar, core), SF(WeaveSpinner, core), SF(WeaveSkeleton, core), SF(WeaveProgressRing, ext)

**WeaveProgressBar.** `null` = indeterminate: a segment sweeps start→end with `ambientLoop()` (reduce motion: the loop holds still as a static 30% segment in the middle of the track). `buffer`: second fill in `border` behind progress. `label` (`caption`) above start, `showValue` percent above end (`WeaveFormat.percent`). Semantics: range info, label as content description; indeterminate announces "<label>, in progress".
**WeaveSpinner.** Track alpha from `opacity.track`. No API change.
**WeaveSkeleton.** Covered content `weaveHidden()`; the skeleton node announces `loadingLabel` once per group (outermost skeleton only: nested skeletons inside a loading skeleton are silent).
**WeaveProgressRing.** `null` = indeterminate spinning arc (`spin()`); centre number hidden when indeterminate.

**Catalog:** bar 0/40/100%, buffer, label + value, indeterminate, custom colour; spinner sizes; skeleton list → content fade; ring determinate/indeterminate/custom centre.
**Accept:** [ ] indeterminate semantics; [ ] reduce-motion still frame; [ ] skeleton hides covered text from a11y tree (test).
**Verify:** C13 M=`components` (three tests), M=`components-extended` (`*WeaveProgressRingTest`) + demos.

### W1-19 · Avatar, badge, meta chip
**Wave 1 · M · core, ext** · Depends on: P0 (F-SIZE avatars, F-SHAPE `round`, F-COL, F-BADGE) · Implements: C-AVATAR, C-BADGE
**Owns:** SF(WeaveAvatar, core), SF(WeaveBadge, core), SF(WeaveMetaChip, ext)
**Shared:** MIG(`WeaveAvatar(size = 44.dp)` → `WeaveAvatar(size = WeaveAvatarSize.Md)`); MIG(`WeaveMetaChip` no longer has a ground)

**WeaveAvatar.** Size enum; initials (1–2 letters, `label`→`titleSmall`→`title` by size, computed so the text fills 40% of the diameter and **scales with size, not with font scale**); `round` always; picture crops centre; `presence` dot (25% of diameter, `round`, colours: Online `success`, Away `warning`, Busy `danger`, Offline `borderStrong`) at bottom-end with a 2dp ring in `background`; `onEdit` adds a small `round` camera button (iconXs on `surfaceRaised`) at bottom-end (presence moves to top-end) with its own target and description "Change photo". A11y: name (+ presence label).
**WeaveBadge.** Tone `*Text` on tone grounds; `solid`: status fill with `contentOn`. Shim not needed.
**WeaveMetaChip.** Ground-less: icon (iconSm) + `caption` text in `color` (default `textSecondary`); spacing `space1`. Non-interactive.

**Catalog:** avatar 5 sizes × initials/picture, colours, presence 5 states, edit; badges 6 tones × soft/solid; meta chips with/without icon, custom colour.
**Accept:** [ ] initials do not grow at font 2.0 (snapshot); [ ] presence described; [ ] badge contrast test ≥ 4.5 all themes.
**Verify:** C13 M=`components` (`*WeaveAvatarTest`, `*WeaveBadgeTest`), M=`components-extended` (`*WeaveMetaChipTest`) + demos.

### W1-20 · Image, icon, icon tile
**Wave 1 · S · core, ext** · Depends on: P0 (F-OPACITY) · Implements: C-IMAGE
**Owns:** SF(WeaveImage, core), SF(WeaveIcon, core), SF(WeaveIconTile, ext)

**WeaveImage.** `error = true`: ground `surfaceRaised` with a centred `image` icon (iconLg, `textTertiary`) and `errorDescription` as description; crossfades from placeholder with `enter()`.
**WeaveIcon.** No change beyond tokens; verify filled icons render.
**WeaveIconTile.** No API change. Ground alpha `opacity.tileGround`; shape stays `control`.

**Catalog:** image loading/loaded/error, shapes, content scales; icon sizes and tints incl. filled; icon tile tints.
**Verify:** C13 M=`components`, M=`components-extended` + demos.

### W1-21 · Dropdown field
**Wave 1 · S · ext** · Depends on: P0 (F-INTERACT `Expand`, F-COL) · Implements: C-DROPDOWN
**Owns:** SF(WeaveDropdownField, ext)
**Spec.** Same field visuals as `WeaveTextField` (label above, box, helper/error below). `expanded` rotates the chevron 180° (`snappy`) and sets `Expand` semantics; `enabled = false` disables; `error` shows 2dp `danger` border + `dangerText` message; focus ring via Layer 0 (2dp `focusRing`, same as text field).
**Catalog:** empty (placeholder), with value, expanded, error, disabled, helper; wired to WeaveMenu (anchor width) and to WeaveOptionSheet.
**Accept:** [ ] expanded semantics; [ ] error read; [ ] visual parity with text field (side-by-side snapshot).
**Verify:** C13, M=`components-extended`, `*WeaveDropdownFieldTest` + demo.

### W1-22 · Sliders and stepper
**Wave 1 · M · ext** · Depends on: P0 (F-METRICS, F-FORMAT) · Implements: C-SLIDER
**Owns:** SF(WeaveSlider, ext), SF(WeaveRangeSlider, ext), SF(WeaveStepper, ext)
**Shared:** CAT(WeaveRangeSlider, Inputs); SPEC(Extended, WeaveRangeSlider)

**WeaveSlider.** `label` as a11y label; `valueText` used for state description and for a value bubble (`caption` on `text` ground, `control` shape) above the thumb while dragging or keyboard-focused; disabled ignores `setProgress` and key input. Keyboard: arrows step (or 1%), PageUp/Down 10%, Home/End.
**WeaveRangeSlider (new).** Two thumbs on one track; fill between them in `accent`; a thumb clamps at the other thumb and never crosses it; each thumb is its own a11y node ("Minimum <label>", "Maximum <label>") with range info. Steps as slider. Unlocks: range filters (price, duration).
**WeaveStepper.** `label`; value announced as state description on change (polite live region); `enabled`.

**Catalog:** slider continuous/stepped/disabled/with value text; range slider price filter with ₹ formatting; stepper limits/disabled.
**Accept:** [ ] disabled setProgress no-op (test); [ ] keyboard steps; [ ] range thumbs clamp; [ ] two a11y nodes.
**Verify:** C13, M=`components-extended`, three tests + demos.

### W1-23 · Date picker, calendar month, day picker
**Wave 1 · L · ext** · Depends on: P0 (F-MODELS `WeaveDateRange`, F-FORMAT, F-STROKE, F-A11Y) · Implements: C-DATE
**Owns:** SF(WeaveDatePicker, ext), SF(WeaveCalendarMonth, ext), SF(WeaveDayPicker, ext)
**Shared:** MIG(`WeaveDatePicker(onConfirm: (Long?) -> Unit, initialMillis)` → `onConfirm: (LocalDate?) -> Unit, initial: LocalDate?`)

**WeaveCalendarMonth.** `showHeader`: month title (`titleSmall`) with previous/next icon buttons ("Previous month"/"Next month") calling `onMonthChange`; swipe sideways also changes month (`sharedAxis(X)`). `showAdjacentDays`: leading/trailing days in `textTertiary`, selectable only if within min/max and they switch month on select. `range`: start and end circles filled `accent` (ink `onAccent`), days between on an `accentSubtle` band joined edge to edge; `min`/`max` disable days outside (`textDisabled`, not focusable). Today: ring `stroke.emphasis` in `focusRing` (fixes Tide invisibility) plus state description "Today". `dayContent` renders under the number (dots or bars, max 3); replaces `marked` dots when given (`marked` still supported). Each day's a11y label: full date ("Monday, 14 December 2026"), states "Today", "Selected", "Range start/end", marked "Has events".
**WeaveDatePicker.** `LocalDate` API; `min`/`max`; tapping the month title switches to a year/month grid (3 columns, `sharedAxis(Z)`), scrolls to current year; `quickPicks` render as a chip row above the calendar (selecting one selects the date; "Clear" chip when `clearable` returns null on confirm); `firstDay`. Shim: millis overload.
**WeaveDayPicker.** `enabled`; locale first day; each day reads full name ("Monday") not one letter.
**Unlocks:** date picker min/max, year jump, clear, quick picks, first weekday; calendar month header, adjacent days, ranges, event content, today emphasis.

**Catalog:** month plain/header/adjacent/range/min-max/dayContent dots/bars; picker with quick picks (Today, Tomorrow, Next week), clearable, min/max, year grid; day picker Monday-first, disabled.
**Accept:** [ ] full date labels; [ ] today ring visible in Tide (snapshot); [ ] year grid flow test; [ ] range band snapshot across week rows; [ ] shim compiles.
**Verify:** C13, M=`components-extended`, three tests + demos.

### W1-24 · Disclosure (replaces Accordion and DisclosureRow)
**Wave 1 · S · ext** · Depends on: P0 (F-INTERACT `Expand`, F-MOTION) · Implements: C-DISCLOSURE
**Owns:** SF(WeaveDisclosure, ext); deletes `E/WeaveAccordion.kt` and `E/WeaveDisclosureRow.kt` **after** moving their bodies into deprecated shims inside `WeaveDisclosure.kt`; their tests/snapshots/demos: `SF(WeaveAccordion, ext)`, `SF(WeaveDisclosureRow, ext)` (delete)
**Shared:** CAT(WeaveDisclosure, Layout); UNCAT(WeaveAccordion); UNCAT(WeaveDisclosureRow); SPEC(Extended, +WeaveDisclosure −WeaveAccordion −WeaveDisclosureRow); MIG(`WeaveAccordion(...)` → `WeaveDisclosure(style = Card, ...)`; `WeaveDisclosureRow(text, …)` → `WeaveDisclosure(title = text, style = Quiet, …)`)

**Spec.** One chevron (rotates 0→90° with `snappy`), one spring (`expandCollapse()`), two looks: Card (header min `rowHeight` on `surface` card with `container` shape; subtitle; optional progress bar under the header; leading icon tile) and Quiet (one line `callout` in `textSecondary` + chevron, no ground — "Ran 4 commands ›"). `Expand` semantics; header is one focus stop.
**Catalog:** card collapsed/expanded, with subtitle, progress, leading icon; quiet collapsed/expanded with nested content.
**Verify:** C13, M=`components-extended`, `*WeaveDisclosureTest` + demo.

### W1-25 · Swipe actions and pull to refresh
**Wave 1 · M · ext** · Depends on: P0 (F-METRICS, F-A11Y) · Implements: C-SWIPE
**Owns:** SF(WeaveSwipeActions, ext), SF(WeavePullToRefresh, ext)
**Shared:** MIG(`startAction`/`endAction` → `startActions`/`endActions` lists)

**WeaveSwipeActions.** Up to 2 actions per side. One action: as today. Two actions: crossing `swipeThreshold` arms the first (icon grows by `swipeIconGrowth`, ground its tone colour, haptic `threshold()`), crossing `swipeSecondStage` arms the second (ground and icon switch with `color()`, haptic `threshold()` again); release triggers the armed one (haptic `confirm()`). Below threshold: settles back with `snappy()`. Every action is also an a11y custom action on the row. Shim for single-action API.
**WeavePullToRefresh.** Adds a11y action `refreshLabel`; announces "Refreshing" (polite) when `refreshing` turns true.
**Unlocks:** several actions per side, two-stage swipe, accessible alternative.

**Catalog:** end delete; start archive + end (schedule short, delete long); a11y actions demo; pull to refresh.
**Accept:** [ ] two-stage thresholds with touch input; [ ] haptic sequence; [ ] a11y actions call the same callbacks.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W1-26 · Reorderable list
**Wave 1 · S · ext** · Depends on: P0 (F-REORDER, F-INTERACT `WeaveLift.Dragging`) · Implements: C-REORDER
**Owns:** SF(WeaveReorderableList, ext)
**Spec.** Reimplement on `rememberWeaveReorderState` + `weaveReorderItem` + handle/long-press modifiers. `handle = true` shows a trailing `dragHandle` icon (iconMd, `textTertiary`) that starts drag immediately; otherwise long-press anywhere. Raw shadow removed (lift from theme). Auto-scroll, a11y moves and haptics come from the primitive. Doc: for an existing `LazyColumn` (sections, headers), use the modifiers directly — demo shows this.
**Catalog:** long-press list; handle list; sectioned list using modifiers with `canMove` inside section.
**Verify:** C13, M=`components-extended`, `*WeaveReorderableListTest` + demo.

### W1-27 · Drawer and drawer items
**Wave 1 · M · ext** · Depends on: P0 (F-WINDOW, F-METRICS, F-BADGE, F-A11Y) · Implements: C-DRAWER
**Owns:** SF(WeaveDrawer, ext), SF(WeaveNavDrawerItem, ext)
**Shared:** CAT(WeaveNavDrawerItem, Navigation); SPEC(Extended, WeaveNavDrawerItem); MIG(`WeaveDrawer(open, onOpenChange, …)` → `WeaveDrawer(visible, onVisibleChange, …)`)

**WeaveDrawer.** Edge drag from start edge opens (when `gesturesEnabled`; the band covered by the `WindowInsets.systemGestures` start inset is left to the system; the drag starts just inside it), drag closes; settle `gentle()`. Width `min(metrics.drawerWidth × window, size.drawerMaxWidth)`. Content behind is `weaveHidden()` while open. `permanent`: drawer is a fixed start pane (no scrim, no gestures), content beside it (Expanded width default). Shim.
**WeaveNavDrawerItem (new).** Row 56dp, icon + label (`body`), selected on `navSelected` pill (`pill` shape, full row width minus `space3` insets) with `onNavSelected` ink; optional badge at end (count as `caption` text, dot as `WeaveBadgedBox`). Select(Tab) semantics.
**Catalog:** modal drawer with items and sections; permanent at tablet width; edge drag.
**Accept:** [ ] edge drag test; [ ] content hidden from a11y while open; [ ] permanent snapshot at Tablet.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W1-28 · Code block, inline code, copy button, link
**Wave 1 · L · data, ext** · Depends on: P0 (F-COL syntax roles, `codeInline*`, F-TIMING, F-A11Y) · Implements: C-CODE
**Owns:** SF(WeaveCodeBlock, data), SF(WeaveInlineCode, data), SF(WeaveLink, data), SF(WeaveCopyButton, ext), plus `components-data/src/main/kotlin/com/muthukumar/weave/components/WeaveSyntax.kt` (public highlighter) and `components-data/src/test/kotlin/com/muthukumar/weave/components/WeaveSyntaxTest.kt`
**Shared:** none (WeaveSyntax has no demo of its own; it is shown via CodeBlock)

**WeaveSyntax (new, public).** `public fun weaveHighlight(code: String, language: String?): AnnotatedString` using `syntax*` roles from a passed `WeaveColors` (signature: `weaveHighlight(code: String, language: String?, colors: WeaveColors): AnnotatedString`). In-house regex/state-machine lexers for: kotlin, java, javascript/typescript, json, python, bash/shell, go, swift, rust, sql, yaml, xml/html, markdown, diff (diff lines use `successText`/`dangerText`). Unknown language → plain. Must handle 2,000 lines in < 50 ms on JVM (benchmark test).
**WeaveCodeBlock.** `highlight` via `weaveHighlight` (computed off the main thread with `produceState`, plain text first); `lineNumbers` (gutter in `textTertiary`, `mono`, right-aligned, not selectable, hidden from a11y); `wrap` (no sideways scroll); `copyable` → header row with `language` caption and `WeaveCopyButton` (single implementation); `maxHeight` clamps with vertical scroll and a bottom fade. Ground `surfaceRaised`, shape `container`.
**WeaveInlineCode.** `codeInline` on `codeInlineGround`, shape `indicator`.
**WeaveCopyButton.** Hold from `timing.confirmHold`; "Copied" announced (polite live region); haptic `confirm()`.
**WeaveLink.** Focus ring uses `indicator` shape around the text; underline in `accentText`.

**Catalog:** code block for 6 languages; line numbers; wrap vs scroll; max height; inline code in a sentence; copy button; links external/internal.
**Accept:** [ ] lexer golden tests per language (token class per span); [ ] performance test; [ ] copied announcement test; [ ] syntax colour contrast test.
**Verify:** C13 M=`components-data` (`*WeaveCodeBlockTest`, `*WeaveInlineCodeTest`, `*WeaveLinkTest`, `*WeaveSyntaxTest`), M=`components-extended` (`*WeaveCopyButtonTest`) + demos.

### W1-29 · Line and bar charts
**Wave 1 · L · data** · Depends on: P0 (F-CHART, F-COL chart roles, F-FORMAT) · Implements: C-CHARTS (line, bar)
**Owns:** SF(WeaveLineChart, data), SF(WeaveBarChart, data)
**Shared:** MIG(`WeaveLineChart(series, height, legend)` → add `description`; `WeaveSeries` fields now `values: List<Float?>`, `style`); MIG(`WeaveBarChart(values, labels)` → `WeaveBarChart(series = listOf(WeaveSeries(name, values)), labels, description)`)

**WeaveLineChart.** Built on `WeaveChartFrame`. y-axis with nice ticks and gridlines (`chartGrid`), x labels (thinned to fit: first, last and evenly spaced, never overlapping); multiple series; `Dashed` series for comparison periods; gaps for `null`; `area` fills under each line with the series colour at `opacity.tileGround` (gradient to transparent at the baseline); negatives supported (baseline at 0 drawn in `border`). Draw-in on first show (`enter()` progress, read in draw); on data change lines morph point-wise with `gentle()`. Inspection: tooltip shows the x label and each series' value; guide line; dots on each series at that index. Status Loading shows the skeleton plot; Empty shows the message centred. A11y: `description` + one traversable node per x index ("Mar: Spend 1,200, Budget 1,500").
**WeaveBarChart.** Grouped (bars side by side per label, gap 2dp → `space05`) or Stacked (segments with 1px `background` separators); Vertical or Horizontal (horizontal: labels at start, values at end of each bar, for long category names); negative values extend below/left of the zero baseline; corners `metrics.chartBarCorner` on the value end only; width `metrics.chartBarWidth` of the slot. Inspection and a11y as the line chart.
**Unlocks:** axis values, touch inspection, area, grouped bars, negatives, empty/loading, descriptions, comparison.

**Catalog:** line 1 series, 3 series + legend, comparison dashed, area, negatives, gaps, loading, empty, inspected; bar single, grouped, stacked, horizontal with long labels, negatives, loading, empty.
**Accept:** [ ] axis tick snapshot for ranges crossing zero; [ ] x-label thinning test (no overlap measured); [ ] a11y nodes per index; [ ] inspection haptics.
**Verify:** C13, M=`components-data`, two tests + demos.

### W1-30 · Sparkline, heatmap, stacked bar
**Wave 1 · M · data** · Depends on: P0 (F-CHART, F-METRICS) · Implements: C-CHARTS (sparkline, heatmap, stacked bar)
**Owns:** SF(WeaveSparkline, data), SF(WeaveHeatmap, data), SF(WeaveStackedBar, data)
**Shared:** MIG(add `description` to `WeaveSparkline`, `WeaveHeatmap`, `WeaveStackedBar`)

**WeaveSparkline.** Required `description`; last point dot; colour default `accent`, callers may pass `trendUp`/`trendDown`. Empty list draws a flat `border` hairline.
**WeaveHeatmap.** Required `description`; `labels` gives each cell's a11y text (cells are not individual nodes unless `labels` is given; then a traversable grid with row/column info); empty cells use `weaveTrackColor()`; 5 intensity steps from track to `color`.
**WeaveStackedBar.** Required `description`; legend rows merge swatch, name and value ("Food, ₹4,200, 34%"); segments < 2% merge into "Other".
**Catalog:** each with realistic data; heatmap of 26 weeks with labels; stacked bar with 6 parts.
**Verify:** C13, M=`components-data`, three tests + demos.

### W1-31 · *(moved to Wave 2 as W2-39)*

### W1-32 · Rolling number, stat row, page dots, carousel, swatch picker
**Wave 1 · M · core, ext** · Depends on: P0 (F-A11Y, F-OPACITY, F-METRICS) · Implements: C-ROLLING, C-STATROW, C-SWATCH
**Owns:** SF(WeaveRollingNumber, core), SF(WeaveStatRow, ext), SF(WeavePageDots, ext), SF(WeaveCarousel, ext), SF(WeaveSwatchPicker, ext)
**Shared:** MIG(`WeaveSwatchPicker(swatches, selected: Int, onSelect: (Int)->Unit)` → value-based with `swatch = { it }`)

- **WeaveRollingNumber:** one merged text node reading the final value (or `contentDescription`); characters stay visual-only.
- **WeaveStatRow:** each stat is one merged node "Label, value, caption".
- **WeavePageDots:** state description "Page 2 of 5"; dots `round`.
- **WeaveCarousel:** neighbour dim uses `opacity.dimmed`, scale `metrics.carouselScale`; a11y "Page n of m".
- **WeaveSwatchPicker:** value-based; `enabled`; `Select(Radio)`.
**Catalog:** each component's existing demo plus a11y-focused states (disabled swatch picker).
**Verify:** C13 M=`components` (`*WeaveRollingNumberTest`), M=`components-extended` (four tests) + demos.

### W1-33 · Tooltips, thinking indicator, onboarding page, theme reveal
**Wave 1 · M · ext** · Depends on: P0 (F-OVERLAY `WeavePopup`, F-TIMING, F-A11Y, F-WINDOW) · Implements: C-TOOLTIP
**Owns:** SF(WeaveTooltip, ext), SF(WeaveRichTooltip, ext), SF(WeaveThinking, ext), SF(WeaveOnboardingPage, ext), SF(WeaveThemeReveal, ext)
**Shared:** CAT(WeaveRichTooltip, Feedback); SPEC(Extended, WeaveRichTooltip)

- **WeaveTooltip:** shows on long-press (haptic `longPress()`), on pointer hover after `timing.tooltipHold / 3`, and on keyboard focus; hides after `timing.tooltipHold` (touch) or on hover exit / blur. Built on `WeavePopup(position = Above)`. The anchor gets the tooltip text as its a11y description if it has none.
- **WeaveRichTooltip (new):** title (`bodyStrong`), text (`callout`), optional action (Text button); stays open until dismissed (tap outside, Escape) on touch; on pointer it stays while hovered. `surfaceOverlay`, lift Overlay, `control` shape, max width `size.dialogMaxWidth * 0.75`.
- **WeaveThinking:** verb text is a polite live region announcing only when the verb changes, at most once per `timing.snackbarShort`; dots use `opacity.thinkingMin`.
- **WeaveOnboardingPage:** content scrolls when taller than the screen (actions stay pinned at the bottom); title `weaveHeading()`; on Expanded width content is capped with `weaveContentWidth`.
- **WeaveThemeReveal:** no API change; verify reduce motion uses `crossDissolve`.
**Catalog:** tooltip touch/hover/focus; rich tooltip with action; thinking with cycling verbs; onboarding page short/long at font 2.0; theme reveal.
**Verify:** C13, M=`components-extended`, five tests + demos.

### W1-34 · Screens and detail groups
**Wave 1 · M · core** · Depends on: P0 (F-MOTION, F-A11Y) · Implements: C-SCREENS, C-DETAIL
**Owns:** SF(WeaveScreens, core), SF(WeaveDetailGroup, core), SF(WeaveDetailRow, core)

- **WeaveScreens:** `predictiveBack` uses `PredictiveBackHandler` (activity-compose, already a dependency): during the back gesture the top screen follows `screenPush(forward = false)` progress and the previous screen is shown beneath; cancel springs back with `snappy()`; commit completes. `sharedBounds()` is available to callers through a `SharedTransitionLayout` the component provides as `LocalWeaveSharedTransitionScope` (new public `val LocalWeaveSharedTransitionScope: ProvidableCompositionLocal<SharedTransitionScope?>`) and `LocalWeaveAnimatedVisibilityScope`.
- **WeaveDetailGroup / row:** `emphasis` row for totals (`bodyStrong` label and value, hairline `divider` above). Label and value merged into one node ("Amount, ₹1,200").
**Catalog:** screens stack with predictive back (manual progress slider in demo), shared-bounds card → detail; detail group stacked/inline with a totals row.
**Accept:** [ ] back progress test via `PredictiveBackHandler` fake events; [ ] merged semantics test.
**Verify:** C13, M=`components`, three tests + demos.

### W1-35 · Status dot, amount text, trend
**Wave 1 · M · core** · Depends on: P0 (F-COL, F-FORMAT, F-MODELS `WeaveStatus`, F-SHAPE)
**Owns:** SF(WeaveStatusDot, core), SF(WeaveAmountText, core), SF(WeaveTrend, core)
**Shared:** CAT(WeaveStatusDot, Display), CAT(WeaveAmountText, Display), CAT(WeaveTrend, Display); SPEC(Core, each)

**WeaveStatusDot.**
```kotlin
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["status", "presence", "online", "health", "indicator"])
@Composable public fun WeaveStatusDot(status: WeaveStatus, modifier: Modifier = Modifier, label: String? = status.label, pulse: Boolean = status == WeaveStatus.Running)
@Composable public fun WeaveStatusDot(color: Color, modifier: Modifier = Modifier, label: String? = null)   // generic colour dot (tags, projects)
```
8dp `round` dot in the status tone colour (Idle/Cancelled `borderStrong`); with `label`, the label (`caption`, `textSecondary`) follows after `space1`. `pulse` loops a soft halo with `pulse()` (still under reduce motion). A11y: label or status label. Unlocks: status dot, presence dot, generic dot (Northstar `ColorDot`), health dashboards.

**WeaveAmountText.**
```kotlin
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["amount", "money", "currency", "price", "transaction", "balance"])
@Composable public fun WeaveAmountText(
    minor: Long, currency: String, modifier: Modifier = Modifier,
    style: TextStyle = Weave.type.bodyStrong, sign: WeaveSign = WeaveSign.Negative,
    colored: Boolean = false,            // true: positive trendUp, negative trendDown (text roles)
    pending: Boolean = false,            // italic-free: textSecondary + "Pending" in a11y
    compact: Boolean = false, rolling: Boolean = false,   // rolling uses WeaveRollingNumber
)
// + BigDecimal overload with identical options
```
Always tabular figures (falls back to `style.copy(fontFeatureSettings = "tnum")`). Strikethrough is not used for pending. A11y: spoken as "minus ₹1,200" (not "hyphen"). Unlocks: amount style, sign, pending; currency display everywhere (prices, balances, totals).

**WeaveTrend.**
```kotlin
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["delta", "change", "trend", "kpi", "percent"])
@Composable public fun WeaveTrend(change: Double, modifier: Modifier = Modifier, format: WeaveTrendFormat = WeaveTrendFormat.Percent, goodWhenUp: Boolean = true, label: String? = null)
public enum class WeaveTrendFormat { Percent, Number }
```
Arrow icon (`trendUp`/`trendDown`, iconSm) + value (`caption` w/ tnum), tinted `trendUp` when good, `trendDown` when bad, `textSecondary` when 0 ("No change"). `label` follows ("vs last month"). A11y: "Up 12% vs last month, good".

**Catalog:** dots for all 8 statuses, with/without label, pulse, colour dots palette; amounts positive/negative/zero, sign modes, coloured, pending, compact, BigDecimal, rolling change; trend up good, up bad, down, zero, number format.
**Accept:** [ ] `en-IN` and `en-US` amount snapshots; [ ] a11y strings; [ ] tnum enforced.
**Verify:** C13, M=`components`, three tests + demos.

### W1-36 · Date header, highlighted text, linkified text
**Wave 1 · M · core** · Depends on: P0 (F-COL `highlight`, F-FORMAT, F-A11Y)
**Owns:** SF(WeaveDateHeader, core), SF(WeaveHighlightedText, core), SF(WeaveLinkifiedText, core)
**Shared:** CAT ×3 (Text for the two text ones, Layout for DateHeader); SPEC(Core, each)

**WeaveDateHeader.**
```kotlin
@Composable public fun WeaveDateHeader(date: LocalDate, modifier: Modifier = Modifier, today: LocalDate = LocalDate.now(), trailing: (@Composable () -> Unit)? = null)
@Composable public fun WeaveDateHeader(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null)
```
Row with `WeaveFormat.relativeDate` text (overline/label per theme like section headers) and a trailing slot (day total `WeaveAmountText`, count). Heading semantics. Use inside `weaveSection(sticky = true)` or message lists (centred variant not needed: messages use `WeaveMessageList` separators). Unlocks: date separators, day totals, time grouping.

**WeaveHighlightedText.**
```kotlin
@Composable public fun WeaveHighlightedText(text: String, query: String, modifier: Modifier = Modifier, style: TextStyle = Weave.textStyle, color: Color = Weave.contentColor, maxLines: Int = Int.MAX_VALUE, ignoreCase: Boolean = true, ignoreAccents: Boolean = true)
```
Every match of each whitespace-separated query term gets `highlight` ground (via `SpanStyle(background)`) and `text` ink; matching ignores case and accents (`Normalizer`). When `maxLines` cuts the first match, the text is windowed to start a few words before it with a leading "…". Unlocks: result highlighting.

**WeaveLinkifiedText.**
```kotlin
@Composable public fun WeaveLinkifiedText(text: String, modifier: Modifier = Modifier, style: TextStyle = Weave.textStyle, onLink: (WeaveTextLink) -> Unit, detect: Set<WeaveLinkKind> = WeaveLinkKind.entries.toSet(), maxLines: Int = Int.MAX_VALUE)
public enum class WeaveLinkKind { Url, Email, Phone, Mention, Hashtag }
@Immutable public data class WeaveTextLink(val kind: WeaveLinkKind, val value: String)
```
Detects URLs (incl. bare "example.com"), emails, phone numbers, `@mentions`, `#hashtags`; styles them `accentText` (URLs underlined); each is a `LinkAnnotation.Clickable` (accessible link). Unlocks: mentions highlight, bare links in comments/messages/posts.

**Catalog:** date headers today/yesterday/weekday/date with totals; highlight multi-term + accents + windowing; linkified post text with all five kinds.
**Accept:** [ ] detection unit tests (≥ 30 cases); [ ] windowing test; [ ] link a11y.
**Verify:** C13, M=`components`, three tests + demos.

### W1-37 · Breadcrumbs
**Wave 1 · S · core** · Depends on: P0 (F-INTERACT, F-ICONS)
**Owns:** SF(WeaveBreadcrumbs, core)
**Shared:** CAT(WeaveBreadcrumbs, Navigation); SPEC(Core, WeaveBreadcrumbs)

```kotlin
@WeaveComponent(WeaveCategory.Navigation, since = "0.2.0", keywords = ["breadcrumbs", "path", "folder", "hierarchy", "ancestor"])
@Composable public fun <T> WeaveBreadcrumbs(path: List<T>, onSelect: (T) -> Unit, label: (T) -> String, modifier: Modifier = Modifier, icon: (T) -> ImageVector? = { null })
```
Horizontal path "Home › Projects › Weave"; last item is current (`textSecondary`, not clickable, state "Current"). Each earlier item is a `label`-type text button (48dp target) with ripple only. When it doesn't fit: first item, a "…" button opening a `WeaveMenu` with the hidden ancestors, then the last two; it never scrolls sideways. Unlocks: breadcrumbs, path display, jump to ancestor.
**Catalog:** 2, 4, 8 levels; overflow menu; with folder icons.
**Verify:** C13, M=`components`, test + demo.

### W1-38 · Rating
**Wave 1 · S · ext** · Depends on: P0 (F-ICONS filled, F-INTERACT)
**Owns:** SF(WeaveRating, ext)
**Shared:** CAT(WeaveRating, Inputs); SPEC(Extended, WeaveRating)

```kotlin
@Composable public fun WeaveRating(value: Float, onValueChange: ((Float) -> Unit)?, modifier: Modifier = Modifier, max: Int = 5, allowHalf: Boolean = false, size: Dp = Weave.size.iconLg, label: String = "Rating", enabled: Boolean = true)
```
`onValueChange == null` = read-only display (half stars clipped from `starFilled`). Input: tap a star (tap again on the same value clears to 0), drag across to scrub (haptic `tick()` per step). Colour `warning` for filled, `borderStrong` outline for empty. A11y: one slider-like node with range info "3 of 5 stars", adjustable by actions. Unlocks: rating, feedback flows.
**Verify:** C13, M=`components-extended`, test + demo.

### W1-39 · QR code
**Wave 1 · L · data** · Depends on: P0 (F-COL)
**Owns:** SF(WeaveQrCode, data), plus `components-data/src/main/kotlin/com/muthukumar/weave/components/internal/QrEncoder.kt` and `components-data/src/test/kotlin/com/muthukumar/weave/components/QrEncoderTest.kt`
**Shared:** CAT(WeaveQrCode, Display); SPEC(Data, WeaveQrCode)

```kotlin
@Composable public fun WeaveQrCode(content: String, description: String, modifier: Modifier = Modifier, errorCorrection: WeaveQrLevel = WeaveQrLevel.M, quietZone: Boolean = true)
public enum class WeaveQrLevel { L, M, Q, H }
```
In-house encoder: byte mode (UTF-8), versions 1–20, all four EC levels, mask selection by penalty score (ISO/IEC 18004). The code is always dark modules on a light ground, because scanners need it: modules use `colors.text` in light mode and `colors.background` in dark mode, and the ground uses the opposite role. Shape `container`, with a 4-module quiet zone when `quietZone`. Content too long → `WeaveImage`-style error box "Too long for a QR code". A11y: `description`. Unlocks: QR display (scanning is out of scope).
**Accept:** [ ] encoder golden tests against known matrices (versions 1, 5, 10, 20; levels L/H); [ ] decode-round-trip test is not possible without a dependency, so golden matrices are mandatory.
**Verify:** C13, M=`components-data`, `*WeaveQrCodeTest`, `*QrEncoderTest` + demo.

### W1-40 · Audio: waveform, audio bar, record button
**Wave 1 · M · ext** · Depends on: P0 (F-FORMAT `duration`, F-INTERACT, F-A11Y)
**Owns:** SF(WeaveWaveform, ext), SF(WeaveAudioBar, ext), SF(WeaveRecordButton, ext)
**Shared:** CAT ×3 (Media); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveWaveform(amplitudes: List<Float>, modifier: Modifier = Modifier, progress: Float = 0f, onSeek: ((Float) -> Unit)? = null, color: Color = Weave.colors.textTertiary, playedColor: Color = Weave.colors.accent, description: String = "Waveform")
@Composable public fun WeaveAudioBar(playing: Boolean, onPlayPause: () -> Unit, position: Duration, duration: Duration, onSeek: (Duration) -> Unit, modifier: Modifier = Modifier, amplitudes: List<Float>? = null, speed: Float? = null, onSpeedChange: ((Float) -> Unit)? = null)
@Composable public fun WeaveRecordButton(recording: Boolean, onStart: () -> Unit, onStop: () -> Unit, modifier: Modifier = Modifier, elapsed: Duration = Duration.ZERO, level: Float = 0f, holdToRecord: Boolean = false, onCancel: (() -> Unit)? = null)
```
Waveform: rounded vertical bars (width `space05`, gap `space05`), resampled to fit; played part in `playedColor`; drag to seek (slider semantics). AudioBar: play/pause icon button, waveform or progress bar, elapsed/total time (`caption` tnum), optional speed chip (1×, 1.5×, 2×). RecordButton: `round` 56dp `danger` button with `mic` icon; recording: pulses with `level` (scale from 1 to 1.15 read in draw), shows elapsed time beside; `holdToRecord` starts on press, stops on release, slide toward start cancels (`onCancel`, haptic `reject()`). A11y: "Record" / "Stop recording, 0:12"; hold mode exposes start/stop actions. Unlocks: audio recording and playback UI (audio engine stays in the app).
**Verify:** C13, M=`components-extended`, three tests + demos.

### W1-41 · Limit bar, segmented progress, step indicator
**Wave 1 · M · core** · Depends on: P0 (F-COL, F-FORMAT, F-A11Y)
**Owns:** SF(WeaveLimitBar, core), SF(WeaveSegmentedProgress, core), SF(WeaveStepIndicator, core)
**Shared:** CAT ×3 (Feedback); SPEC(Core, each)

```kotlin
@Composable public fun WeaveLimitBar(value: Float, limit: Float, modifier: Modifier = Modifier, label: String? = null, valueText: String? = null, limitText: String? = null, warnAt: Float = 0.8f, markers: List<Float> = emptyList())
@Composable public fun WeaveSegmentedProgress(total: Int, completed: Int, modifier: Modifier = Modifier, current: Int? = completed, states: List<WeaveStepState>? = null, label: String = "Progress")
@Composable public fun WeaveStepIndicator(steps: List<String>, current: Int, modifier: Modifier = Modifier, completed: Set<Int> = (0 until current).toSet(), onStepClick: ((Int) -> Unit)? = null, orientation: Orientation = Orientation.Horizontal)
public enum class WeaveStepState { Upcoming, Current, Done, Correct, Incorrect, Skipped }
```
LimitBar: 8dp track; fill `accent` below `warnAt × limit`, `warning` from there, `danger` over the limit, with the overflow drawn past a limit tick (the bar scale extends to `max(value, limit)`); label row above ("Groceries" · "₹8,200 of ₹10,000"); markers as hairline ticks. `warnAt` is a fraction, not a literal size. SegmentedProgress: `total` equal segments with `space05` gaps; done `accent`, current `accentText` at 50% fill animated, upcoming track; `states` overrides colours (Correct `success`, Incorrect `danger`, Skipped `borderStrong`) for quizzes/sessions; collapses to a continuous bar above 40 segments. StepIndicator: numbered `round` nodes joined by lines; done nodes show `check`; current filled `accent`; labels under (horizontal) or beside (vertical); clickable completed steps when `onStepClick`. A11y: "Step 2 of 4, Details, current". Unlocks: budget bars (over-budget, limit marker, labels), quota meters, session/quiz progress, wizard steps, milestones.
**Verify:** C13, M=`components`, three tests + demos.

### W1-42 · Donut chart, gauge, uptime bar
**Wave 1 · M · data** · Depends on: P0 (F-CHART, F-COL)
**Owns:** SF(WeaveDonutChart, data), SF(WeaveGauge, data), SF(WeaveUptimeBar, data)
**Shared:** CAT ×3 (Charts); SPEC(Data, each)

```kotlin
@Composable public fun WeaveDonutChart(segments: List<WeaveSegment>, description: String, modifier: Modifier = Modifier, size: Dp = Weave.space.space18 * 2, center: (@Composable () -> Unit)? = null, legend: Boolean = true, format: (Float) -> String = { WeaveFormat.number(it.toDouble()) }, status: WeaveChartStatus = WeaveChartStatus.Ready)
@Composable public fun WeaveGauge(value: Float, range: ClosedFloatingPointRange<Float>, description: String, modifier: Modifier = Modifier, unit: String = "", thresholds: List<WeaveGaugeThreshold> = emptyList(), size: Dp = Weave.space.space18 * 2, label: String? = null)
@Immutable public data class WeaveGaugeThreshold(val from: Float, val tone: WeaveTone)
@Composable public fun WeaveUptimeBar(days: List<WeaveStatus>, description: String, modifier: Modifier = Modifier, labels: List<String>? = null, summary: String? = null)
```
`WeaveSegment` is the existing stacked-bar model (reuse). Donut: ring width 18% of size, 1px `background` gaps, segments draw in clockwise with `enter()`; tap a segment to highlight it and show its value in the centre (when `center` is null); legend as stacked bar. Gauge: 240° arc track (`weaveTrackColor()`), value arc tinted by the threshold tone the value falls in (`accent` without thresholds), value text (`figure`) + unit in the centre, min/max captions at the arc ends; value changes animate with `gentle()`. UptimeBar: one thin bar per day coloured by status (Success `success`, Warning `warning`, Failed `danger`, Idle `weaveTrackColor()`), `summary` ("99.9% uptime") above; tap/inspect a day shows its label tooltip. Unlocks: donut, arc gauge with thresholds and units (device gauges), uptime/status dashboards.
**Verify:** C13, M=`components-data`, three tests + demos.

### W1-43 · *(merged into W1-42 and W2-38)*

### W1-44 · Code field, keypad, PIN dots
**Wave 1 · M · ext** · Depends on: P0 (F-FIELD `contentType`, F-SHAPE, F-TIMING)
**Owns:** SF(WeaveCodeField, ext), SF(WeaveKeypad, ext), SF(WeavePinDots, ext)
**Shared:** CAT ×3 (Inputs); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveCodeField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, length: Int = 6, onComplete: (String) -> Unit = {}, error: String? = null, enabled: Boolean = true, secure: Boolean = false, label: String = "Verification code", keyboardType: KeyboardType = KeyboardType.NumberPassword)
@Composable public fun WeaveKeypad(onDigit: (Char) -> Unit, onBackspace: () -> Unit, modifier: Modifier = Modifier, leftKey: (@Composable () -> Unit)? = null, enabled: Boolean = true)
@Composable public fun WeavePinDots(length: Int, filled: Int, modifier: Modifier = Modifier, error: Boolean = false, label: String = "PIN")
```
CodeField: one hidden `WeaveBasicField` (`contentType = SmsOtpCode` for autofill) drawn as `length` cells (48dp square, `control` shape, `surface`, hairline `border`; active cell 2dp `focusRing`; filled cells show the digit or a dot when `secure`); paste fills all cells; `onComplete` fires once when full; error shakes the row horizontally once with `snappy()` (reduce motion: no shake), borders `danger`, message below in `dangerText` (live region assertive), haptic `reject()`. Keypad: 3×4 grid of 64dp `round` keys (`figure` digits, `controlGround` ground, PressScale), bottom-left slot (`leftKey`, e.g. biometric button), bottom-right backspace (description "Delete"); haptic `tick()` per key. PinDots: `length` 12dp `round` dots, filled `text`, empty hairline `borderStrong`; error → `danger` + shake; a11y "PIN, 3 of 6 entered". Unlocks: OTP input, PIN/passcode, lock screen.
**Verify:** C13, M=`components-extended`, three tests + demos.

### W1-45 · Colour dots and colour picker
**Wave 1 · M · ext** · Depends on: P0 (F-COL palette, F-SHAPE, F-FIELD)
**Owns:** SF(WeaveColorDots, ext), SF(WeaveColorPicker, ext)
**Shared:** CAT ×2 (Inputs); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveColorDots(colors: List<Color>, selected: Color?, onSelect: (Color) -> Unit, modifier: Modifier = Modifier, names: List<String>? = null, onCustom: (() -> Unit)? = null)
@Composable public fun WeaveColorPicker(color: Color, onColorChange: (Color) -> Unit, modifier: Modifier = Modifier, showHex: Boolean = true)
```
ColorDots: wrapping grid of 32dp `round` dots (48dp targets), selected shows a 2dp `text` ring outside a 2dp `background` gap and a check; optional final "+" dot (`onCustom`). Defaults: callers pass `(0 until 8).map { Weave.colors.paletteColor(it) }`. A11y: Radio role with names ("Blue"). ColorPicker: saturation/value square, hue strip, hex `WeaveTextField` (`mono`, prefix "#", validates 6 hex digits), preview swatch; drag thumbs `round` with 2dp white-or-black ring (`contentOn`). A11y: hue and saturation/value exposed as two adjustable nodes; hex field is the accessible path. Unlocks: compact dot grid, custom colour.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W1-46 · Password strength and countdown text
**Wave 1 · S · core** · Depends on: P0 (F-TIMING, F-FORMAT, F-A11Y)
**Owns:** SF(WeavePasswordStrength, core), SF(WeaveCountdownText, core)
**Shared:** CAT ×2 (Feedback); SPEC(Core, each)

```kotlin
@Composable public fun WeavePasswordStrength(strength: WeaveStrength, modifier: Modifier = Modifier, hints: List<String> = emptyList())
public enum class WeaveStrength { None, Weak, Fair, Good, Strong }
public fun weaveEstimateStrength(password: String): WeaveStrength   // length + character classes + common-pattern list (in-house, ≤ 200 entries)
@Composable public fun WeaveCountdownText(until: Instant, modifier: Modifier = Modifier, format: (Duration) -> String = { "Resend in ${WeaveFormat.duration(it, WeaveDurationStyle.Clock)}" }, finished: @Composable () -> Unit)
```
Strength: 4 segments (`WeaveSegmentedProgress` look drawn locally — do not depend on W1-41; draw 4 bars) coloured Weak `danger`, Fair `warning`, Good/Strong `success`; label "Weak"… in matching `*Text`; hints as `caption` bullets; live region polite on level change. Countdown: ticks each second (a `LaunchedEffect` delay loop is allowed here: it is a clock, not an animation), then swaps to `finished` (e.g. a "Resend code" text button) with `fadeThrough`. Unlocks: strength meter, resend timer.
**Verify:** C13, M=`components`, two tests + demos.

### W1-47 · Privacy cover and secure window
**Wave 1 · S · core** · Depends on: P0 (F-OPACITY, F-MOTION)
**Owns:** SF(WeavePrivacyCover, core), SF(WeaveSecureWindow, core)
**Shared:** CAT ×2 (Layout); SPEC(Core, each)

```kotlin
@Composable public fun WeavePrivacyCover(covered: Boolean, modifier: Modifier = Modifier, cover: @Composable () -> Unit = { /* brand icon on background */ }, content: @Composable () -> Unit)
@Composable public fun rememberWeaveAppInBackground(): State<Boolean>         // true while the process lifecycle is below RESUMED
public fun Modifier.weaveSecureWindow(enabled: Boolean = true): Modifier      // sets FLAG_SECURE on the host window while composed and enabled
```
Cover fades over content with `instant`-speed `crossDissolve` (must be fast: recents snapshot), content `weaveHidden()` while covered. Secure window restores the previous flag on dispose. Unlocks: lock or privacy cover for sensitive apps.
**Verify:** C13, M=`components`, two tests + demos.

### W1-48 · Table
**Wave 1 · L · data** · Depends on: P0 (F-INTERACT, F-A11Y, F-SELECT, F-WINDOW, F-Z)
**Owns:** SF(WeaveTable, data)
**Shared:** CAT(WeaveTable, Content); SPEC(Data, WeaveTable)

```kotlin
@Immutable public data class WeaveColumn<T>(
    val key: String, val title: String,
    val cell: @Composable (T) -> Unit = {},        // default: text(T)
    val text: (T) -> String = { "" },              // used for default cell, a11y and sorting fallback
    val width: WeaveColumnWidth = WeaveColumnWidth.Flexible(1f),
    val align: WeaveColumnAlign = WeaveColumnAlign.Start,   // End for numbers
    val sortable: Boolean = false,
)
public sealed interface WeaveColumnWidth { data class Fixed(val width: Dp); data class Flexible(val weight: Float, val min: Dp = Weave.size.touchMin * 2) }
public enum class WeaveColumnAlign { Start, Center, End }

@Composable public fun <T> WeaveTable(
    rows: List<T>, columns: List<WeaveColumn<T>>, rowKey: (T) -> Any, description: String,
    modifier: Modifier = Modifier,
    sort: Pair<String, WeaveSortDirection>? = null, onSortChange: ((String, WeaveSortDirection) -> Unit)? = null,
    onRowClick: ((T) -> Unit)? = null, selection: WeaveSelectionState<Any>? = null,
    stickyFirstColumn: Boolean = true, dense: Boolean = false,
    loadState: WeaveLoadState = WeaveLoadState.Idle, onRetry: () -> Unit = {},
    empty: @Composable () -> Unit = {},
)
```
Lazy rows, sticky header row (`WeaveZ.sticky`, ground `surface`, `caption` titles, sort arrow `arrowUp`/`arrowDown`), header and first column stay put while the body scrolls both ways (one shared horizontal scroll state). Row height `rowHeight` (`rowCompact` when `dense`); zebra none; hairline `divider` between rows. Selection column with checkboxes and a header tri-state checkbox. Row ripple, focus and hover from Layer 0. Number cells use tnum. Loading/end/error footer like lists. A11y: table semantics via `CollectionInfo`/`CollectionItemInfo` (row, column), header cells announce sort state, sortable headers are buttons ("Sort by Amount, ascending"). On Compact width, callers may prefer a list; document. Unlocks: tables and data grids.
**Catalog:** 50 rows × 6 columns, sort, selection, sticky first column, dense, loading, empty, tablet width.
**Verify:** C13, M=`components-data`, test + demo (add Tablet width variant).

### W1-49 · Tree
**Wave 1 · M · ext** · Depends on: P0 (F-INTERACT `Expand`, F-A11Y)
**Owns:** SF(WeaveTree, ext)
**Shared:** CAT(WeaveTree, Layout); SPEC(Extended, WeaveTree)

```kotlin
@Immutable public data class WeaveTreeNode<K : Any>(val key: K, val label: String, val children: List<WeaveTreeNode<K>> = emptyList(), val icon: ImageVector? = null, val meta: String? = null)
@Composable public fun <K : Any> WeaveTree(
    roots: List<WeaveTreeNode<K>>, expanded: Set<K>, onExpandedChange: (K, Boolean) -> Unit,
    modifier: Modifier = Modifier, selected: K? = null, onSelect: ((K) -> Unit)? = null,
    indent: Dp = Weave.space.space5, guides: Boolean = true,
    nodeContent: (@Composable (WeaveTreeNode<K>, depth: Int) -> Unit)? = null,
)
```
Lazy, flattened visible nodes; each row: indent × depth, chevron (rotates) for parents, icon, label, meta; optional vertical guide lines in `divider`; selected row on `accentSubtle`. Expand/collapse animates children with `expandCollapse()`. Keyboard: Right expands/enters, Left collapses/goes to parent, Up/Down move. A11y: Expand semantics, "level 2, 3 items" state description. Unlocks: tree view, nested folders/subtasks/outlines.
**Verify:** C13, M=`components-extended`, test + demo.

### W1-Z · Remove shims and migrate callers (runs alone, after all other Wave 1 packages merge)
**Wave 1Z · M · catalog + all component modules** · Depends on: every W1 package.
**Owns:** every `@Deprecated` shim declaration added in Wave 1 (only those declarations, inside their files); `CAT/recipes/*.kt` (existing six), `CAT/PatternsScreen.kt`, `CAT/CatalogScreens.kt` (replace hand-built `GroupedRow` with `weaveGroup`), any other catalog file calling a removed API; tests that call shims.
**Shared:** MIG notes already filed by each package — verify each removed shim has one; list any missing.
**Do:** delete shims; migrate every caller to the C-contract API; no behaviour change in recipes beyond the API move.
**Accept:** [ ] `grep -R "@Deprecated" components*/src/main` returns only intentional, documented deprecations (none expected); [ ] `weaveCheck` green.
**Verify:** `./gradlew weaveCheck`.

---

## Wave 2 — New building blocks (depend on Wave 1)

All Wave 2 packages start from the integration branch after W1-Z merged. They may use any Wave 1 API as specified in its package.

### W2-01 · State views and paging footer
**Wave 2 · M · core** · Depends on: W1-01 (WeaveButton), W1-18 (WeaveSpinner), P0 (F-A11Y, F-MODELS `WeaveLoadState`, F-WINDOW)
**Owns:** SF(WeaveEmptyState, core), SF(WeaveErrorState, core), SF(WeaveSuccessState, core), SF(WeaveLoadState, core) (file `WeaveLoadState.kt` holds the `LazyListScope` extension; the model stays in foundation)
**Shared:** CAT(WeaveErrorState, Feedback), CAT(WeaveSuccessState, Feedback), CAT(WeaveLoadState, Feedback); SPEC(Core, each)

```kotlin
// redesign: appended params
@Composable public fun WeaveEmptyState(title: String, modifier: Modifier = Modifier, message: String? = null, icon: ImageVector? = null, actionText: String? = null, onAction: (() -> Unit)? = null, illustration: (@Composable () -> Unit)? = null, secondaryText: String? = null, onSecondary: (() -> Unit)? = null)
@Composable public fun WeaveErrorState(title: String, modifier: Modifier = Modifier, message: String? = null, details: String? = null, retryText: String = "Try again", onRetry: (() -> Unit)? = null, secondaryText: String? = null, onSecondary: (() -> Unit)? = null, icon: ImageVector = Weave.icons.alert)
@Composable public fun WeaveSuccessState(title: String, modifier: Modifier = Modifier, message: String? = null, actionText: String? = null, onAction: (() -> Unit)? = null, secondaryText: String? = null, onSecondary: (() -> Unit)? = null, celebrate: Boolean = true)
public fun LazyListScope.weaveLoadState(state: WeaveLoadState, onRetry: () -> Unit, key: Any = "weave-load-state", endText: String? = "You're all caught up")
```
Shared anatomy: centred column, max width `contentMaxWidth`, padding `space8`; icon (iconXl in a 64dp `round` tile on `surfaceRaised`) or `illustration`; title `title` with `weaveHeading()`; message `callout` `textSecondary`; primary action (Primary button) then secondary (Text button). ErrorState: icon tinted `dangerText`; `details` sit behind a "Show details" text button that expands a `caption` `mono` block (local state, `expandCollapse()`; core cannot use the extended `WeaveDisclosure`); title is a polite live region. SuccessState: `success` check that draws in (path trim, `gentle()`) with a one-shot ring burst when `celebrate` (reduce motion: static check), haptic `confirm()` once on first composition. `weaveLoadState`: Loading → centred 48dp row with `WeaveSpinner`; Error → `callout` message + "Retry" Text button; End → `caption` `textTertiary` `endText` (omitted when null); Idle → nothing. Footer changes cross-fade. Unlocks: empty states with illustration and secondary action, error page with details, success page/completion moment, infinite/paginated lists.
**Catalog:** empty with icon/illustration/two actions; error with details and retry; success with and without celebrate; lazy list paging through Loading → Error → Retry → End.
**Verify:** C13, M=`components`, four tests + demos.

### W2-02 · Bottom action bar and selection bar
**Wave 2 · M · core** · Depends on: W1-01, W1-02, W1-10 (selection pattern), P0 (F-SELECT, F-MODELS `WeaveIconAction`, F-A11Y)
**Owns:** SF(WeaveBottomActionBar, core), SF(WeaveSelectionBar, core)
**Shared:** CAT ×2 (Navigation); SPEC(Core, each)

```kotlin
@Composable public fun WeaveBottomActionBar(modifier: Modifier = Modifier, divider: Boolean = true, leading: (@Composable RowScope.() -> Unit)? = null, actions: @Composable RowScope.() -> Unit)
@Composable public fun WeaveSelectionBar(count: Int, onClear: () -> Unit, actions: List<WeaveIconAction>, modifier: Modifier = Modifier, onSelectAll: (() -> Unit)? = null, overflow: List<WeaveIconAction> = emptyList())
```
BottomActionBar: sticky bar for ordinary screens (checkout total + "Pay", detail "Edit"/"Share"); ground `background`, top hairline when `divider`, padding `screenGutter`, respects navigation-bar and IME insets; `leading` for a summary (e.g. `WeaveAmountText` total), `actions` end-aligned (one Primary button, optionally a Secondary). SelectionBar: replaces the nav bar during selection (Northstar `BulkBar`): close button, "<count> selected" (rolling, live region), optional "All", up to 4 labelled icon actions (icon over `caption`), overflow into a `WeaveMenu`; slides up with `modalSheet()`-direction motion swap against the nav bar (caller swaps; demo shows `AnimatedContent(fadeThrough)`). Installs BackHandler → `onClear`. Unlocks: sticky bottom action bar, bulk selection + action bar.
**Verify:** C13, M=`components`, two tests + demos.

### W2-03 · Popover and split button
**Wave 2 · S · core** · Depends on: P0 (F-OVERLAY), W1-16 (WeaveMenu, WeaveMenuItem), W1-01
**Owns:** SF(WeavePopover, core), SF(WeaveSplitButton, core)
**Shared:** CAT(WeavePopover, Overlays), CAT(WeaveSplitButton, Actions); SPEC(Core, each)

```kotlin
@Composable public fun WeavePopover(expanded: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, position: WeavePopupPosition = WeavePopupPosition.Auto, title: String? = null, content: @Composable ColumnScope.() -> Unit)
@Composable public fun WeaveSplitButton(text: String, onClick: () -> Unit, menuExpanded: Boolean, onMenuExpandedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, kind: WeaveButtonKind = WeaveButtonKind.Primary, size: WeaveButtonSize = WeaveButtonSize.Medium, enabled: Boolean = true, menuDescription: String = "More options", menu: @Composable ColumnScope.() -> Unit)
```
Popover: free content anchored to its parent `Box` (like `WeaveMenu`), `WeavePopupPanel` with padding `space4`, max width `dialogMaxWidth`, optional title (`titleSmall`, heading); focus moves in, Escape/outside tap closes. Use for small forms at the trigger (quick reminder, colour choice). Don't use for lists of actions (use `WeaveMenu`). SplitButton: one button shape split by a hairline into main action and a chevron segment (min 48dp) that opens `menu` (a `WeaveMenu` anchored to the whole button, end-aligned). Both segments share one surface; press feedback is a ripple per segment, with no scale. A11y: two buttons; chevron is `Expand`. Unlocks: popover, split button.
**Verify:** C13, M=`components`, two tests + demos.

### W2-04 · List-detail and supporting pane
**Wave 2 · L · core** · Depends on: P0 (F-WINDOW, F-MOTION), W1-34 (WeaveScreens)
**Owns:** SF(WeaveListDetail, core), SF(WeaveSupportingPane, core)
**Shared:** CAT ×2 (Layout); SPEC(Core, each)

```kotlin
@Composable public fun <T : Any> WeaveListDetail(
    selected: T?, onSelectedChange: (T?) -> Unit,
    list: @Composable () -> Unit, detail: @Composable (T) -> Unit,
    modifier: Modifier = Modifier,
    emptyDetail: @Composable () -> Unit = {},   // shown in the detail pane when nothing is selected (two-pane only)
    listPaneWidth: Dp = Weave.size.listPaneWidth,
)
@Composable public fun WeaveSupportingPane(
    visible: Boolean, onVisibleChange: (Boolean) -> Unit,
    main: @Composable () -> Unit, pane: @Composable () -> Unit,
    modifier: Modifier = Modifier, paneTitle: String? = null,
)
```
ListDetail: Compact → single pane; selecting pushes detail with `screenPush`, Back clears selection (predictive). Medium/Expanded → list pane (`listPaneWidth`) + vertical hairline + detail pane filling the rest; detail swaps with `fadeThrough`; Back clears selection only if the app wants (it calls `onSelectedChange(null)` on Back when a selection exists in Medium; on Expanded Back is not intercepted). Detail pane content capped with `weaveContentWidth(readingMaxWidth)`. Rotation/resizing keeps selection. SupportingPane: Expanded → pane docked at end (width `listPaneWidth`), toggled with motion `expandCollapse()` horizontally; Compact/Medium → the pane opens as a `WeaveSheet(detents = Half, Full)` with `paneTitle`. Unlocks: multi-pane / master-detail, panes, window-size logic, assistant side panel, inspector panels.
**Catalog:** inbox list-detail at Phone, Foldable, Tablet; supporting pane (info panel) both modes.
**Accept:** [ ] width-variant snapshots; [ ] Back behaviour per width class (tests); [ ] selection survives width change (state test).
**Verify:** C13, M=`components`, two tests + demos (width variants).

### W2-05 · Check row
**Wave 2 · L · core** · Depends on: W1-11 (row anatomy reference; `meta` is a slot because `WeaveMetaChip` lives in extended), P0 (F-INTERACT, F-MOTION, F-A11Y)
**Owns:** SF(WeaveCheckRow, core)
**Shared:** CAT(WeaveCheckRow, Inputs); SPEC(Core, WeaveCheckRow)

```kotlin
@WeaveComponent(WeaveCategory.Inputs, since = "0.2.0", keywords = ["task", "todo", "checklist", "subtask", "complete", "item"])
@Composable public fun WeaveCheckRow(
    title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null, onLongClick: (() -> Unit)? = null,
    subtitle: String? = null,
    meta: (@Composable () -> Unit)? = null,            // wrapping footer: due chip, tags, subtask count
    flag: WeaveTone? = null,                           // priority: check ring tinted with the tone colour
    indent: Int = 0,                                   // nesting depth for subtasks (× space6)
    strikeWhenChecked: Boolean = true,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    a11yActions: List<WeaveA11yAction> = emptyList(),
)
```
Anatomy: 24dp `round` check (2dp ring `borderStrong`, or the flag tone colour; checked: filled `accent` with `onAccent` check) inside a 48dp target at the start; title `body` (wraps up to 3 lines); subtitle `caption`; `meta` FlowRow below; trailing slot. Checking: the circle fills (scale 0.6→1 with `snappy()`), the check path draws, then the title's strikethrough line draws across from start to end and the title fades to `textTertiary` (`color()`), haptic `toggle(true)` (Northstar `TaskCheck` behaviour). Unchecking reverses without haptic flourish (`toggle(false)`). Tapping the row body calls `onClick` (open detail) when given, otherwise toggles. Two focus stops when `onClick` is set (check, row). A11y: check is a Checkbox ("Complete <title>"); row is a button; checked state also in row state description ("Done"). Skeleton shape provided via `WeaveSkeleton` default. Do: one row per item; use `indent` + `WeaveTree` for deep outlines. Don't: use for settings (use `WeaveCheckbox` in `WeaveListRow`). Unlocks: task/todo item (round check, strikethrough, priority, metadata), subtasks nesting.
**Catalog:** unchecked/checked, flags (Danger/Warning/Accent), meta with date and tags, indent 0–2, long title at font 2.0, disabled, inside `weaveGroup`, animated check.
**Verify:** C13, M=`components`, test + demo.

### W2-06 · Add row and secret value
**Wave 2 · M · core, ext** · Depends on: W1-04 (field visuals), W1-28 (WeaveCopyButton), P0 (F-FIELD, F-TIMING, F-A11Y)
**Owns:** SF(WeaveAddRow, core), SF(WeaveSecretValue, ext)
**Shared:** CAT(WeaveAddRow, Inputs), CAT(WeaveSecretValue, Display); SPEC(Core, WeaveAddRow); SPEC(Extended, WeaveSecretValue)

```kotlin
@Composable public fun WeaveAddRow(onAdd: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Add item", keepOpen: Boolean = true, leading: ImageVector = Weave.icons.add)
@Composable public fun WeaveSecretValue(value: String, modifier: Modifier = Modifier, label: String? = null, revealed: Boolean? = null, onRevealedChange: ((Boolean) -> Unit)? = null, maskChar: Char = '•', copyable: Boolean = true, autoHide: Boolean = true, mono: Boolean = true, grouping: Int = 0)
```
AddRow: a row that reads "+ Add item" (`textSecondary`); tapping turns it into an inline `WeaveBasicField` in place (`fadeThrough`), IME Done/Enter calls `onAdd(trimmed)` when not blank, clears, and stays open (`keepOpen`) for the next item; Escape/blur with empty text closes. Unlocks: inline "add another" row. SecretValue: masked text (fixed 8 mask chars, not the real length) with a reveal icon toggle (`visible`/`hidden`) and copy button; revealed text in `mono`, `grouping` inserts spaces every n chars (card numbers); auto-hides after `timing.secretAutoHide`; copying a secret does not reveal it; uncontrolled when `revealed == null`. A11y: masked state reads "<label>, hidden"; revealed reads the value. Covered content hidden when app goes to background is the app's job (`WeavePrivacyCover`). Unlocks: secure/secret value with mask, reveal, copy, auto-hide.
**Verify:** C13 M=`components` (`*WeaveAddRowTest`), M=`components-extended` (`*WeaveSecretValueTest`) + demos.

### W2-07 · Form, form state, error summary
**Wave 2 · L · core** · Depends on: W1-04, W1-17 (WeaveBanner), P0 (F-A11Y)
**Owns:** SF(WeaveForm, core), SF(WeaveErrorSummary, core); `WeaveFormState` and `rememberWeaveFormState` live in `WeaveForm.kt`
**Shared:** CAT(WeaveForm, Inputs), CAT(WeaveErrorSummary, Feedback); SPEC(Core, each)

```kotlin
@Stable public class WeaveFormState internal constructor() {
    public fun field(key: String, validate: (String) -> String?): WeaveFieldState   // registers once; returns stable holder
    public val fields: List<WeaveFieldState>
    public val errors: List<Pair<String, String>>        // key to message, visible errors only
    public val submitted: Boolean
    public fun validateAll(): Boolean                    // marks all touched, returns true when valid, focuses first error
    public fun reset()
}
@Stable public class WeaveFieldState internal constructor() {
    public var value: String
    public val error: String?          // shown only after blur or submit
    public val touched: Boolean
    public val focusRequester: FocusRequester
    public val bringIntoViewRequester: BringIntoViewRequester
    public fun onFocusChanged(focused: Boolean)
}
@Composable public fun rememberWeaveFormState(): WeaveFormState
public fun Modifier.weaveFormField(field: WeaveFieldState): Modifier   // wires focus requester, bring-into-view, blur tracking

@Composable public fun WeaveForm(state: WeaveFormState, modifier: Modifier = Modifier, summary: Boolean = true, content: @Composable ColumnScope.() -> Unit)
@Composable public fun WeaveErrorSummary(errors: List<Pair<String, String>>, onErrorClick: (String) -> Unit, modifier: Modifier = Modifier, title: String = "Fix these to continue")
```
Rules: validate after first blur, then on every change; on submit `validateAll()` shows every error, scrolls to and focuses the first invalid field, announces the summary (assertive live region), haptic `reject()`. `WeaveForm` lays out fields with `space4` gaps and shows `WeaveErrorSummary` at the top after a failed submit (a `WeaveBanner(Danger)`-styled block listing errors as links that focus their field). Works with any field: callers pass `field.value`, `field.error` to `WeaveTextField` and add `Modifier.weaveFormField(field)`. Unlocks: form container, error summary, focus first error, validation after touch.
**Catalog:** sign-up form with 5 fields, conditional field, submit with errors, fixed → summary disappears.
**Accept:** [ ] focus-first-error test; [ ] blur-then-change rule test; [ ] summary links focus fields.
**Verify:** C13, M=`components`, two tests + demos.

### W2-08 · Filter summary and sort control
**Wave 2 · S · core** · Depends on: W1-07 (WeaveChip removable), W1-16 (WeaveMenu)
**Owns:** SF(WeaveFilterSummary, core), SF(WeaveSortControl, core)
**Shared:** CAT ×2 (Inputs); SPEC(Core, each)

```kotlin
@Immutable public data class WeaveActiveFilter(val key: Any, val label: String)
@Composable public fun WeaveFilterSummary(filters: List<WeaveActiveFilter>, onRemove: (WeaveActiveFilter) -> Unit, onClearAll: () -> Unit, onOpenFilters: () -> Unit, modifier: Modifier = Modifier, style: WeaveFilterSummaryStyle = WeaveFilterSummaryStyle.Chips)
public enum class WeaveFilterSummaryStyle { Chips, Link }
@Composable public fun <T> WeaveSortControl(options: List<T>, selected: T, onSelect: (T) -> Unit, direction: WeaveSortDirection, onDirectionChange: (WeaveSortDirection) -> Unit, label: (T) -> String, modifier: Modifier = Modifier)
```
FilterSummary Chips: a sideways-scrolling row starting with a "Filters" chip with `sliders` icon and count badge (opens filters), then each active filter as a removable selected chip, then a "Clear" text button; Link: one `callout` line "3 filters · Clear" (both parts tappable). Hidden (collapsed) when no filters. SortControl: a text button "Sort: Due date ↓" opening a `WeaveMenu` of options (selected checked) with a final "Ascending/Descending" toggle row; tapping the arrow alone flips direction. `WeaveSortDirection` is the foundation model (F-MODELS). Unlocks: filter summary, sort with direction toggle, active filter count.
**Verify:** C13, M=`components`, two tests + demos.

### W2-09 · Option card and choice list
**Wave 2 · M · core** · Depends on: W1-06 (WeaveRadio, WeaveCheckbox), P0 (F-INTERACT `Select`, F-STROKE)
**Owns:** SF(WeaveOptionCard, core), SF(WeaveChoiceList, core)
**Shared:** CAT ×2 (Inputs); SPEC(Core, each)

```kotlin
@Composable public fun WeaveOptionCard(title: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, value: String? = null, badge: String? = null, features: List<String> = emptyList(), icon: ImageVector? = null, multi: Boolean = false, enabled: Boolean = true)
public enum class WeaveChoiceState { Idle, Selected, Correct, Incorrect, Missed }
@Composable public fun <T> WeaveChoiceList(options: List<T>, label: (T) -> String, state: (T) -> WeaveChoiceState, onSelect: (T) -> Unit, modifier: Modifier = Modifier, multi: Boolean = false, locked: Boolean = false, explanation: (T) -> String? = { null })
```
OptionCard: a card with radio/checkbox at the top-end, title `bodyStrong`, `value` (`figure`, e.g. price "₹499/mo"), subtitle, `badge` (`WeaveBadge(Accent)` "Popular") at the top-start, features as check-bulleted `callout` lines; selected: `stroke.emphasis` `accent` border and `accentSubtle` ground. Use in rows (2–3 per row on Medium+) or stacked. A11y: Select(Radio) or Toggle with the whole card merged. Unlocks: plan/paywall cards, shipping/option choices, onboarding choices. ChoiceList: answer options as full-width outlined rows with a letter-free leading radio/checkbox; states colour the row: Correct (`successSubtle` ground, `success` border, `success` icon, "Correct"), Incorrect (`dangerSubtle`, `danger`, "Incorrect"), Missed (correct answer the user didn't pick: `success` dashed border, "Correct answer"); `locked` disables changes after answering; `explanation` expands under the row when non-null and the row is not Idle. Haptic: `confirm()` on Correct, `reject()` on Incorrect, fired by the state change. Unlocks: quizzes (answer states, feedback), surveys.
**Verify:** C13, M=`components`, two tests + demos.

### W2-10 · Content card and reaction bar
**Wave 2 · L · ext** · Depends on: W1-19 (WeaveAvatar), W1-02 (icon toggle), W1-36 (WeaveLinkifiedText), W1-20 (WeaveImage), W1-16 (context menu), P0 (F-FORMAT `relativeTime`)
**Owns:** SF(WeaveContentCard, ext), SF(WeaveReactionBar, ext)
**Shared:** CAT ×2 (Content); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveContentCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,     // usually WeaveContentHeader
    media: (@Composable () -> Unit)? = null,      // full-bleed inside the card, ratio by caller
    body: (@Composable () -> Unit)? = null,       // text (WeaveLinkifiedText), quote, link preview
    actions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,     // e.g. "View 12 comments"
    style: WeaveContentCardStyle = WeaveContentCardStyle.Card,
)
public enum class WeaveContentCardStyle { Card, Flat }   // Flat: no ground, divider between items (dense feeds)
@Composable public fun WeaveContentHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null, avatar: (@Composable () -> Unit)? = null, time: Instant? = null, onMore: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null)

@Immutable public data class WeaveReaction(val key: String, val emoji: String? = null, val icon: ImageVector? = null, val count: Int, val reacted: Boolean, val label: String)
@Composable public fun WeaveReactionBar(reactions: List<WeaveReaction>, onToggle: (WeaveReaction) -> Unit, modifier: Modifier = Modifier, onAdd: (() -> Unit)? = null, compact: Boolean = false)
```
ContentCard: generic rich card for feed posts, products, articles, events. Card style uses `WeaveCard` look (`cardInset`); media is full-bleed (edge to edge inside the card, `container` top corners when first). Header: avatar (`avatarMd`), title `bodyStrong`, subtitle and relative time `caption` ("@ana · 2h"), more button. Actions row: icon buttons with counts (`caption` tnum) — callers use `WeaveIconToggleButton` for like/bookmark. Whole card is one click target (except nested controls), long-press via `weaveContextMenu` by caller. ReactionBar: chips with emoji/icon + count (rolling), reacted chips on `accentSubtle` with `accentText`, toggling animates count; `onAdd` shows a `reaction` icon chip. `compact`: only reactions with count > 0. A11y: chip "Thumbs up, 3 reactions, you reacted". Unlocks: feed post, reactions, share/action row, link/media cards (social, commerce, news).
**Catalog:** text post, image post (16:9), article with link preview body, product card (price via `WeaveAmountText`), flat feed style, reactions with add.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W2-11 · Message bubble, message group, jump to latest
**Wave 2 · L · ext** · Depends on: W1-19, W1-36, W1-20, P0 (F-FORMAT, F-SHAPE, F-A11Y)
**Owns:** SF(WeaveMessageBubble, ext), SF(WeaveMessageGroup, ext), SF(WeaveJumpToLatest, ext)
**Shared:** CAT ×3 (Content); SPEC(Extended, each)

```kotlin
public enum class WeaveMessageSide { Incoming, Outgoing }
public enum class WeaveDelivery { Sending, Sent, Delivered, Read, Failed }
@Immutable public data class WeaveReplyPreview(val author: String, val text: String)

@Composable public fun WeaveMessageBubble(
    side: WeaveMessageSide, modifier: Modifier = Modifier,
    text: String? = null,                         // rendered with WeaveLinkifiedText
    position: WeaveGroupPosition = WeaveGroupPosition.Single,   // existing Layer 0 enum (first/middle/last/single)
    time: LocalTime? = null, delivery: WeaveDelivery? = null,
    replyTo: WeaveReplyPreview? = null, edited: Boolean = false,
    media: (@Composable () -> Unit)? = null,     // image/file/audio
    reactions: (@Composable () -> Unit)? = null, // usually WeaveReactionBar(compact = true)
    onLongClick: (() -> Unit)? = null, onRetry: (() -> Unit)? = null, onLinkClick: (WeaveTextLink) -> Unit = {},
)
@Composable public fun WeaveMessageGroup(side: WeaveMessageSide, modifier: Modifier = Modifier, author: String? = null, avatar: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)
@Composable public fun WeaveJumpToLatest(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, unread: Int = 0)
```
Bubble: max width 80% of the list width (75% on Medium+, capped at `readingMaxWidth`); Outgoing on `accentSubtle` with `text` ink (Quill: tonal), aligned end; Incoming on `surface` aligned start; corner radius `container`, with the corner nearest the next bubble in the group reduced to `indicator` (position-aware like grouped rows). Time + delivery icon (`check`, double-check drawn as two checks, `clock` for sending, `alert` for failed in `danger`) as `caption` `textTertiary` in the bubble's end-bottom corner, wrapped inline after the last line when it fits. Failed: tap opens retry (`onRetry`). Reply preview: a quoted strip (2dp `accent` start bar, author `caption` bold, 1-line text) inside the top. Edited: "edited" before the time. Group: incoming groups show the avatar once at the bottom and the author name once at the top (group chats); `space05` between bubbles in a group, `space3` between groups. JumpToLatest: a `round` 40dp button with `chevronDown` floating above the composer at the end, with a count badge; appears with `enter()` + slide. A11y: each bubble one node: "<author or You>, <text>, <time>, <delivery>"; long-press has a11y action "Message options". Unlocks: chat bubbles, grouping, delivery status, reply, jump to latest.
**Verify:** C13, M=`components-extended`, three tests + demos.

### W2-12 · Comment row and thread
**Wave 2 · M · ext** · Depends on: W1-19, W1-36, P0 (F-FORMAT, F-INTERACT `Expand`)
**Owns:** SF(WeaveCommentRow, ext), SF(WeaveThread, ext)
**Shared:** CAT ×2 (Content); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveCommentRow(author: String, text: String, time: Instant, modifier: Modifier = Modifier, avatar: (@Composable () -> Unit)? = null, depth: Int = 0, onReply: (() -> Unit)? = null, reactions: (@Composable () -> Unit)? = null, badge: String? = null, edited: Boolean = false, highlighted: Boolean = false, onLinkClick: (WeaveTextLink) -> Unit = {}, onLongClick: (() -> Unit)? = null)
@Immutable public data class WeaveThreadNode<K : Any>(val key: K, val children: List<WeaveThreadNode<K>> = emptyList(), val hiddenReplies: Int = 0)
@Composable public fun <K : Any> WeaveThread(roots: List<WeaveThreadNode<K>>, collapsed: Set<K>, onCollapsedChange: (K, Boolean) -> Unit, modifier: Modifier = Modifier, maxDepth: Int = 3, onLoadMore: ((K) -> Unit)? = null, comment: @Composable (key: K, depth: Int) -> Unit)
```
CommentRow: avatar `avatarSm`, author `bodyStrong` + optional `badge` ("Author") + time `caption`, text with mentions/links (`WeaveLinkifiedText`), action line ("Reply" text button, reactions slot). `highlighted` (deep-linked comment) uses `accentSubtle` ground fading out over `timing.snackbarShort`. Indentation `depth × space6` with a hairline thread line in `divider` (lazy-safe). Thread: lazy flattening of the tree; collapsing a comment hides its subtree and shows "Show 4 replies" (`Expand` semantics); beyond `maxDepth` shows "Continue thread ›" via `onLoadMore`. Unlocks: comments/threads, nested replies, mentions, reactions.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W2-13 · Timeline
**Wave 2 · M · ext** · Depends on: W1-41 (`WeaveStepState`), P0 (F-SHAPE `round`, F-MODELS `WeaveStatus`)
**Owns:** SF(WeaveTimeline, ext)
**Shared:** CAT(WeaveTimeline, Display); SPEC(Extended, WeaveTimeline)

```kotlin
@Immutable public data class WeaveTimelineItem(val key: Any, val title: String, val subtitle: String? = null, val time: String? = null, val icon: ImageVector? = null, val tone: WeaveTone = WeaveTone.Neutral, val state: WeaveStepState? = null)
@Composable public fun WeaveTimeline(items: List<WeaveTimelineItem>, modifier: Modifier = Modifier, onItemClick: ((WeaveTimelineItem) -> Unit)? = null, itemContent: (@Composable (WeaveTimelineItem) -> Unit)? = null, connector: WeaveTimelineConnector = WeaveTimelineConnector.Solid)
public fun LazyListScope.weaveTimeline(items: List<WeaveTimelineItem>, onItemClick: ((WeaveTimelineItem) -> Unit)? = null, itemContent: (@Composable (WeaveTimelineItem) -> Unit)? = null)
public enum class WeaveTimelineConnector { Solid, Dashed, None }
```
Each item: a node column (24dp `round` node: tone ground + icon, or a 10dp dot when no icon; `state` overrides: Done = `accent` fill + check, Current = `accent` ring with pulse, Upcoming = hairline ring, locked items show `lock`) with a 2dp connector to the next node (`border`; done segments `accent`), then the content (title `body`, subtitle `caption`, time `caption` `textTertiary` at the end or under the title on narrow widths), or custom `itemContent`. A11y: "Step 3 of 7, Shipped, 12 Dec, done". Unlocks: timeline/activity feed (connector, nodes), learning path (locked/current/done), order tracking, history.
**Verify:** C13, M=`components-extended`, test + demo.

### W2-14 · Step list and job row
**Wave 2 · M · ext** · Depends on: W1-35 (WeaveStatusDot), W1-24 (WeaveDisclosure), W1-18, P0 (F-MODELS `WeaveStatus`, F-FORMAT `duration`)
**Owns:** SF(WeaveStepList, ext), SF(WeaveJobRow, ext)
**Shared:** CAT ×2 (Content); SPEC(Extended, each)

```kotlin
@Immutable public data class WeaveRunStep(val key: Any, val title: String, val status: WeaveStatus, val detail: String? = null, val duration: Duration? = null, val children: List<WeaveRunStep> = emptyList(), val needsApproval: Boolean = false)
@Composable public fun WeaveStepList(steps: List<WeaveRunStep>, modifier: Modifier = Modifier, expanded: Set<Any> = emptySet(), onExpandedChange: (Any, Boolean) -> Unit = { _, _ -> }, onApprove: ((WeaveRunStep) -> Unit)? = null, onDeny: ((WeaveRunStep) -> Unit)? = null, detailContent: (@Composable (WeaveRunStep) -> Unit)? = null)
@Composable public fun WeaveJobRow(title: String, status: WeaveStatus, modifier: Modifier = Modifier, subtitle: String? = null, progress: Float? = null, time: String? = null, onRetry: (() -> Unit)? = null, onCancel: (() -> Unit)? = null, onClick: (() -> Unit)? = null)
```
StepList: agent/tool-call steps. Each step: status icon (Running = small `WeaveSpinner`; Success `check` in `successText`; Failed `close` in `dangerText`; Pending `pending`; Blocked `lock`), title `callout`, duration `caption` tnum at end, expandable detail (`Quiet` disclosure look; detail in `detailContent` or `mono` text). Children indent one level. `needsApproval` steps show an approval card under the title: `warningSubtle` ground, message, "Approve" (Primary Small) and "Deny" (Secondary Small), status Blocked until decided. Running steps announce on completion (polite). JobRow: a `WeaveListRow`-like row with status dot + label, determinate/indeterminate progress bar under the title while Running, time/ETA at end, Retry (Failed) and Cancel (Running/Pending) icon buttons. Unlocks: agent/tool-call steps (status, duration, nesting, approval), task/job queue status (status set, retry/cancel), sync jobs, uploads queue.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W2-15 · Sync indicator, connection row, notification row
**Wave 2 · M · ext** · Depends on: W1-35, W1-19, W1-11, P0 (F-FORMAT, F-MODELS)
**Owns:** SF(WeaveSyncIndicator, ext), SF(WeaveConnectionRow, ext), SF(WeaveNotificationRow, ext)
**Shared:** CAT ×3 (Feedback, Content, Content); SPEC(Extended, each)

```kotlin
public enum class WeaveSyncState { Synced, Syncing, Pending, Offline, Failed }
@Composable public fun WeaveSyncIndicator(state: WeaveSyncState, modifier: Modifier = Modifier, lastSynced: Instant? = null, pendingCount: Int = 0, onRetry: (() -> Unit)? = null, style: WeaveSyncStyle = WeaveSyncStyle.Pill)
public enum class WeaveSyncStyle { Pill, Inline, Icon }
public enum class WeaveConnectionState { Connected, Disconnected, Connecting, Error, NeedsAttention }
@Composable public fun WeaveConnectionRow(name: String, state: WeaveConnectionState, onAction: () -> Unit, modifier: Modifier = Modifier, icon: (@Composable () -> Unit)? = null, detail: String? = null, actionText: String? = null, onClick: (() -> Unit)? = null)
@Composable public fun WeaveNotificationRow(title: String, time: Instant, modifier: Modifier = Modifier, body: String? = null, unread: Boolean = false, leading: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null, actions: (@Composable RowScope.() -> Unit)? = null, onDismiss: (() -> Unit)? = null)
```
SyncIndicator (Northstar `SyncPill`): Pill = `pill` chip with icon + text ("Synced · 5m ago", "Syncing…" with spinning `refresh`, "3 pending", "Offline" `cloudOff`, "Sync failed · Retry" in `dangerText`); Inline = `caption` text; Icon = icon only with description. Relative time updates each minute. ConnectionRow: integration row with icon (app logo slot, 40dp), name, status line (dot + label + `detail`), and action button whose default text follows state (Connect / Disconnect / Reconnect / Fix). NotificationRow: unread dot + `bodyStrong` title when unread, body (2 lines), relative time, leading avatar or icon tile, inline actions (e.g. "Accept"/"Decline"), swipe-to-dismiss via caller's `WeaveSwipeActions` (a11y action "Dismiss" when `onDismiss`). Unlocks: sync/offline indicator (syncing, pending, failed, last-synced), stale-data indicator, integrations/connected accounts, notification centre rows.
**Verify:** C13, M=`components-extended`, three tests + demos.

### W2-16 · File row, file drop zone, image picker tile
**Wave 2 · M · ext** · Depends on: W1-18, W1-20, P0 (F-FORMAT `fileSize`, F-MODELS)
**Owns:** SF(WeaveFileRow, ext), SF(WeaveFileDropZone, ext), SF(WeaveImagePickerTile, ext)
**Shared:** CAT ×3 (Media); SPEC(Extended, each)

```kotlin
public enum class WeaveTransferState { None, Queued, Uploading, Downloading, Done, Failed, Paused }
@Composable public fun WeaveFileRow(name: String, modifier: Modifier = Modifier, sizeBytes: Long? = null, mimeType: String? = null, subtitle: String? = null, preview: Painter? = null, transfer: WeaveTransferState = WeaveTransferState.None, progress: Float? = null, onClick: (() -> Unit)? = null, onCancel: (() -> Unit)? = null, onRetry: (() -> Unit)? = null, onRemove: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null)
@Composable public fun WeaveFileDropZone(onPick: () -> Unit, onDrop: (List<Uri>) -> Unit, modifier: Modifier = Modifier, title: String = "Add files", subtitle: String? = "Tap to choose or drop here", accept: Set<String> = setOf("*/*"), enabled: Boolean = true)
@Composable public fun WeaveImagePickerTile(onPick: () -> Unit, modifier: Modifier = Modifier, image: Painter? = null, label: String = "Add photo", onRemove: (() -> Unit)? = null, aspectRatio: Float = 1f)
```
FileRow: icon tile by type (`file`, `image`, `video`, `code`, `receipt` for pdf… chosen from mime or extension), name (middle-ellipsized so the extension stays visible), size via `WeaveFormat.fileSize` + subtitle, transfer line (progress bar + "1.2 of 4 MB" / "Queued" / "Failed" in `dangerText`), actions by state (cancel, retry, remove). DropZone: dashed `borderStrong` `container` box with `upload` icon, title, subtitle; tap → `onPick` (caller launches the system picker); external drag-and-drop via Compose `dragAndDropTarget` (accepts `accept` mime types; hovering highlights border `accent` + `accentSubtle` ground; haptic `threshold()`). ImagePickerTile: empty = dashed box with `camera`/`image` icon and label; filled = image with a `round` remove button. Unlocks: file list (types, size, transfer state), file upload/drag-drop, image picker (system picker launched by the app).
**Verify:** C13, M=`components-extended`, three tests + demos.

### W2-17 · Media grid and video thumbnail
**Wave 2 · M · ext** · Depends on: W1-20, P0 (F-SELECT, F-METRICS, F-FORMAT `duration`)
**Owns:** SF(WeaveMediaGrid, ext), SF(WeaveVideoThumb, ext)
**Shared:** CAT ×2 (Media); SPEC(Extended, each)

```kotlin
@Composable public fun <T : Any> WeaveMediaGrid(items: List<T>, key: (T) -> Any, modifier: Modifier = Modifier, columns: Int? = null /* null = adaptive: 3 / 4 / 6 by width class */, selection: WeaveSelectionState<Any>? = null, onClick: (T) -> Unit = {}, onLongClick: ((T) -> Unit)? = null, state: LazyGridState = rememberLazyGridState(), header: (LazyGridScope.() -> Unit)? = null, item: @Composable (T) -> Unit)
@Composable public fun WeaveVideoThumb(thumbnail: Painter?, duration: Duration, modifier: Modifier = Modifier, contentDescription: String? = null, aspectRatio: Float = Weave.metrics.mediaRatio, onPlay: (() -> Unit)? = null)
```
Grid: square cells with `space05` gaps, lazy; long-press enters selection (`selection.enter()` + toggle); selected cells shrink to 0.9 scale (read in layer) with a filled `accent` check circle at top-end and `accentSubtle` showing at the edges; drag-to-select across cells after long-press (Google Photos style) using pointer input; `header` lets callers insert sticky date headers (`LazyGridScope.stickyHeader` used by the caller). VideoThumb: `WeaveImage` + centred play button (`round`, 48dp, `scrim` ground, `play` icon) + duration pill (`caption` on `scrim`) at bottom-end; playback is the app's. Unlocks: media gallery grid, selection, video tiles.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W2-18 · Media viewer
**Wave 2 · L · ext** · Depends on: P0 (F-OVERLAY, F-MOTION, F-METRICS, F-A11Y), W1-02
**Owns:** SF(WeaveMediaViewer, ext)
**Shared:** CAT(WeaveMediaViewer, Media); SPEC(Extended, WeaveMediaViewer)

```kotlin
@Composable public fun WeaveMediaViewer(
    visible: Boolean, onDismiss: () -> Unit, pageCount: Int, initialPage: Int = 0,
    modifier: Modifier = Modifier,
    page: @Composable (index: Int) -> Painter?,           // null = loading; images or rendered document pages
    description: (Int) -> String,
    title: ((Int) -> String)? = null,
    actions: (@Composable RowScope.(index: Int) -> Unit)? = null,  // share, delete…
    mode: WeaveViewerMode = WeaveViewerMode.Pager,          // Pager (photos) or Scroll (document pages stacked vertically)
)
```
Full-screen overlay. The ground is the darkest role available: `colors.text` in light mode and `colors.background` in dark mode, chrome (top bar with close, title "3 of 12", actions) in `contentOn(ground)`; tap toggles chrome (fade). Pinch and double-tap zoom (1×–4×, double-tap toggles 1×/2.5× at the tap point), pan when zoomed with edge resistance, fling; swipe down (when not zoomed) dismisses with background fading by drag distance (`sheetDismissDistance`); Pager mode swipes pages (only when not zoomed); Scroll mode stacks pages vertically with zoom applying to all. Loading page shows `WeaveSpinner`. Reduce motion: no zoom animation (snaps). A11y: page description, "Page 3 of 12", actions "Zoom in", "Zoom out", "Next page", "Previous page", "Close". Unlocks: full-screen viewer for images and PDF pages (rendered by the app with `PdfRenderer`), gallery zoom.
**Verify:** C13, M=`components-extended`, test (gesture tests with `performTouchInput` pinch) + demo.

### W2-19 · Image cropper
**Wave 2 · M · ext** · Depends on: P0 (F-METRICS, F-A11Y), W1-01
**Owns:** SF(WeaveImageCropper, ext)
**Shared:** CAT(WeaveImageCropper, Media); SPEC(Extended, WeaveImageCropper)

```kotlin
@Stable public class WeaveCropState internal constructor() { public val cropRect: Rect /* in image pixels */; public val rotation: Int /* 0, 90, 180, 270 */; public fun rotate(); public fun reset() }
@Composable public fun rememberWeaveCropState(imageSize: IntSize, aspectRatio: Float? = 1f): WeaveCropState
@Composable public fun WeaveImageCropper(painter: Painter, state: WeaveCropState, modifier: Modifier = Modifier, shape: WeaveCropShape = WeaveCropShape.Rect, contentDescription: String? = null)
public enum class WeaveCropShape { Rect, Circle }
```
The image pans and zooms under a fixed crop frame (frame centred, 90% of the smaller dimension, outside dimmed with `scrim`, rule-of-thirds hairlines while dragging, `Circle` shows a round mask for avatars); minimum zoom fills the frame. Rotation button handled by caller (`state.rotate()`); the app applies `cropRect` + `rotation` to the bitmap. A11y: actions "Zoom in", "Zoom out", "Move left/right/up/down", "Rotate". Unlocks: image cropper (avatar edit, receipts).
**Verify:** C13, M=`components-extended`, test + demo.

### W2-20 · Avatar stack and hero header
**Wave 2 · M · core** · Depends on: W1-19, W1-01, W1-35, P0 (F-SIZE, F-A11Y, F-MOTION `sharedBounds`)
**Owns:** SF(WeaveAvatarStack, core), SF(WeaveHeroHeader, core)
**Shared:** CAT(WeaveAvatarStack, Display), CAT(WeaveHeroHeader, Layout); SPEC(Core, each)

```kotlin
@Composable public fun WeaveAvatarStack(names: List<String>, modifier: Modifier = Modifier, pictures: List<Painter?> = emptyList(), size: WeaveAvatarSize = WeaveAvatarSize.Sm, max: Int = 4, total: Int = names.size, onClick: (() -> Unit)? = null)
@Immutable public data class WeaveHeroStat(val label: String, val value: String, val onClick: (() -> Unit)? = null)
@Composable public fun WeaveHeroHeader(
    title: String, modifier: Modifier = Modifier,
    subtitle: String? = null, meta: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,       // avatar (Xl), icon tile, or app logo
    media: (@Composable () -> Unit)? = null,         // cover image band behind/above (ratio mediaRatio)
    stats: List<WeaveHeroStat> = emptyList(),
    actions: (@Composable RowScope.() -> Unit)? = null,
    alignment: WeaveHeroAlignment = WeaveHeroAlignment.Start,
)
public enum class WeaveHeroAlignment { Start, Center }
```
AvatarStack: overlapping avatars (overlap 20%, a 2dp gap cut out between them), "+N" `round` tile when `total > max`; a11y "Ana, Ben and 5 others". HeroHeader: detail/profile top. Optional cover `media` band with the `leading` avatar overlapping its bottom edge by half; title `headline` (`weaveHeading()`), subtitle `callout`, `meta` (chips, status dot, amount), stats row (each stat `figure` value + `caption` label, merged nodes, clickable when `onClick` — followers/following), actions row (e.g. Follow `WeaveToggleButton` + Message). On Medium+ the stats sit to the end of the title block. Collapses naturally under a `WeaveTopBar` with `scrollBehavior` (the title appears in the bar). Unlocks: detail page hero header, profile header, avatar groups (overlap, +N), stats/followers.
**Verify:** C13, M=`components`, two tests + demos.

### W2-21 · Stat tile and tile grid
**Wave 2 · M · ext** · Depends on: W1-35 (WeaveTrend), W1-32 (rolling), W1-41 (LimitBar), P0 (F-TYPE `figure`, F-WINDOW)
**Owns:** SF(WeaveStatTile, ext), SF(WeaveTileGrid, ext)
**Shared:** CAT ×2 (Display, Layout); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveStatTile(label: String, value: String, modifier: Modifier = Modifier, trend: (@Composable () -> Unit)? = null, caption: String? = null, chart: (@Composable () -> Unit)? = null, goal: Float? = null, icon: ImageVector? = null, onClick: (() -> Unit)? = null, loading: Boolean = false)
@Composable public fun WeaveTileGrid(modifier: Modifier = Modifier, minTileWidth: Dp = Weave.space.space18 * 2 + Weave.space.space10, spacing: Dp = Weave.space.space3, content: WeaveTileGridScope.() -> Unit)
public interface WeaveTileGridScope { public fun tile(span: Int = 1, key: Any? = null, content: @Composable () -> Unit) }
```
StatTile: card (`cardInset`), label `caption` with optional icon, value `figure` (rolling on change), `trend` slot (usually `WeaveTrend`), caption, optional `chart` slot (sparkline from data tier) under the value, optional `goal` progress bar at the bottom; loading = skeleton shaped like the tile. One merged node "Revenue, ₹4.2L, up 12% vs last month". TileGrid: non-lazy adaptive grid; column count = floor(width / minTileWidth) clamped 2…6; tiles can span columns; equal heights per row. Unlocks: stats/KPI tiles with delta/trend/goal, dashboard layout.
**Verify:** C13, M=`components-extended`, two tests + demos (width variants for the grid).

### W2-22 · Combobox and tag field
**Wave 2 · L · ext** · Depends on: P0 (F-FIELD, F-OVERLAY `WeavePopup`), W1-04 (field visuals), W1-07 (removable chip), W1-36 (WeaveHighlightedText)
**Owns:** SF(WeaveCombobox, ext), SF(WeaveTagField, ext)
**Shared:** CAT ×2 (Inputs); SPEC(Extended, each)

```kotlin
@Composable public fun <T> WeaveCombobox(
    query: String, onQueryChange: (String) -> Unit,
    options: List<T>, onSelect: (T) -> Unit, label: (T) -> String,
    modifier: Modifier = Modifier,
    fieldLabel: String? = null, placeholder: String? = null, error: String? = null, enabled: Boolean = true,
    selected: T? = null, loading: Boolean = false,
    emptyText: String = "No matches", onCreate: ((String) -> Unit)? = null,   // "Create “query”" row
    subtitle: (T) -> String? = { null }, leading: (@Composable (T) -> Unit)? = null,
)
@Composable public fun WeaveTagField(
    tags: List<String>, onTagsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null, placeholder: String = "Add tag", suggestions: List<String> = emptyList(),
    allowCreate: Boolean = true, maxTags: Int? = null, error: String? = null, enabled: Boolean = true,
    separators: Set<Char> = setOf(',', '\n'),
)
```
Combobox: a text field that filters; the caller filters `options` (debounce `timing.searchDebounce` is the caller's; demo shows it); a `WeavePopup(matchAnchorWidth)` list under the field with matches highlighted (`WeaveHighlightedText`), keyboard Up/Down/Enter, `loading` row with spinner, empty row, optional create row. Selecting closes the popup and sets the field to `label(selected)`. A11y: field announces "<n> suggestions"; list items are Select(Option). Unlocks: combobox (type-to-filter select), assignee/project pickers. TagField: field box containing removable chips followed by an inline input; typing a separator or IME Done commits a tag (trimmed, de-duplicated, case-insensitive), Backspace on empty input focuses then removes the last chip; suggestion popup like the combobox; wraps (FlowRow) and grows. Unlocks: chip/tag input (tokens in a field, create, remove), recipients, labels.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W2-23 · Multi-select sheet, multi-select field, facet group
**Wave 2 · M · ext** · Depends on: W1-15 (WeaveSheet), W1-06 (WeaveCheckbox tri-state), W1-21 (field visuals), W1-05 (WeaveSearchField)
**Owns:** SF(WeaveMultiSelectSheet, ext), SF(WeaveMultiSelectField, ext), SF(WeaveFacetGroup, ext)
**Shared:** CAT ×3 (Inputs); SPEC(Extended, each)

```kotlin
@Composable public fun <T> WeaveMultiSelectSheet(visible: Boolean, onDismiss: () -> Unit, title: String, options: List<T>, selected: Set<T>, onSelectedChange: (Set<T>) -> Unit, label: (T) -> String, modifier: Modifier = Modifier, selectAll: Boolean = true, searchable: Boolean = options.size > 12, doneText: String = "Done")
@Composable public fun <T> WeaveMultiSelectField(selected: List<T>, label: (T) -> String, onClick: () -> Unit, modifier: Modifier = Modifier, fieldLabel: String? = null, placeholder: String = "Choose", enabled: Boolean = true, error: String? = null, maxShown: Int = 3)
@Immutable public data class WeaveFacet(val key: Any, val label: String, val count: Int? = null)
@Composable public fun WeaveFacetGroup(title: String, facets: List<WeaveFacet>, selected: Set<Any>, onSelectedChange: (Set<Any>) -> Unit, modifier: Modifier = Modifier, collapsedCount: Int = 5, style: WeaveFacetStyle = WeaveFacetStyle.Checkboxes)
public enum class WeaveFacetStyle { Checkboxes, Chips }
```
MultiSelectSheet: lazy checkbox rows, a "Select all" row with tri-state checkbox at the top, optional search, a footer Done button (count in label: "Done (3)"); changes apply live (caller decides; demo keeps a draft). MultiSelectField: dropdown-field look showing chosen labels joined ("Work, Home +2"). FacetGroup: titled group of facets with counts (`caption` `textTertiary` at the end), "Show 12 more" `Expand` toggle beyond `collapsedCount`, facets with count 0 disabled, Chips style for short lists. Unlocks: multi-select sheet/field, select-all, faceted filters with counts.
**Verify:** C13, M=`components-extended`, three tests + demos.

### W2-24 · Search suggestions, scopes, saved views
**Wave 2 · M · ext** · Depends on: W1-11, W1-07, W1-16, W1-36
**Owns:** SF(WeaveSearchSuggestions, ext), SF(WeaveSearchScopes, ext), SF(WeaveSavedViews, ext)
**Shared:** CAT ×3 (Inputs); SPEC(Extended, each)

```kotlin
@Immutable public data class WeaveSuggestion(val key: Any, val text: String, val kind: WeaveSuggestionKind = WeaveSuggestionKind.Suggestion, val subtitle: String? = null, val icon: ImageVector? = null)
public enum class WeaveSuggestionKind { Recent, Suggestion, Result }
@Composable public fun WeaveSearchSuggestions(query: String, suggestions: List<WeaveSuggestion>, onSelect: (WeaveSuggestion) -> Unit, modifier: Modifier = Modifier, onFill: ((WeaveSuggestion) -> Unit)? = null, onRemoveRecent: ((WeaveSuggestion) -> Unit)? = null, onClearRecents: (() -> Unit)? = null)
@Composable public fun <T> WeaveSearchScopes(scopes: List<T>, selected: T, onSelect: (T) -> Unit, label: (T) -> String, modifier: Modifier = Modifier, count: (T) -> Int? = { null })
@Immutable public data class WeaveSavedView(val key: Any, val name: String, val icon: ImageVector? = null, val count: Int? = null)
@Composable public fun WeaveSavedViews(views: List<WeaveSavedView>, selected: Any?, onSelect: (WeaveSavedView) -> Unit, modifier: Modifier = Modifier, onSaveCurrent: (() -> Unit)? = null, onRename: ((WeaveSavedView) -> Unit)? = null, onDelete: ((WeaveSavedView) -> Unit)? = null)
```
Suggestions: lazy-friendly column of rows; Recent rows have `history` icon and a remove × (`onRemoveRecent`), suggestion rows `search` icon, with the query part highlighted; `onFill` shows a trailing "↖" button that copies the text into the field without searching; "Recent" section header with "Clear" action. Scopes: single-choice chip row ("All", "Tasks 12", "Notes 3") under the search bar. SavedViews: chip row of saved filters (single-select), each with a context menu (rename, delete) and a trailing "+ Save view" chip when the current filters are unsaved. Unlocks: search suggestions, recents, scopes, saved views.
**Verify:** C13, M=`components-extended`, three tests + demos.

### W2-25 · Command palette and keyboard shortcuts
**Wave 2 · L · ext** · Depends on: P0 (F-OVERLAY, F-WINDOW `keyboard`), W1-05, W1-12, W1-36, W1-15 (sheet for help)
**Owns:** SF(WeaveCommandPalette, ext), SF(WeaveShortcuts, ext), SF(WeaveShortcutHelp, ext)
**Shared:** CAT ×3 (Navigation, Actions, Overlays); SPEC(Extended, each)

```kotlin
@Immutable public data class WeaveShortcut(val key: Key, val ctrl: Boolean = false, val shift: Boolean = false, val alt: Boolean = false, val meta: Boolean = false) { public val label: String }   // "Ctrl+Shift+K"
@Immutable public data class WeaveCommand(val key: Any, val title: String, val group: String? = null, val icon: ImageVector? = null, val shortcut: WeaveShortcut? = null, val keywords: List<String> = emptyList(), val enabled: Boolean = true, val onRun: () -> Unit)
public fun Modifier.weaveShortcuts(commands: List<WeaveCommand>): Modifier   // handles hardware key events for commands with shortcuts (onPreviewKeyEvent at the screen root)
@Composable public fun WeaveCommandPalette(visible: Boolean, onDismiss: () -> Unit, commands: List<WeaveCommand>, modifier: Modifier = Modifier, placeholder: String = "Type a command", recent: List<Any> = emptyList())
@Composable public fun WeaveShortcutHelp(visible: Boolean, onDismiss: () -> Unit, commands: List<WeaveCommand>, modifier: Modifier = Modifier, title: String = "Keyboard shortcuts")
```
CommandPalette: centred overlay near the top (Expanded/Medium: width `dialogMaxWidth`, at 15% from top; Compact: full-width sheet from top), search field focused, fuzzy-ranked results (subsequence match on title + keywords; in-house scorer), grouped by `group` with section headers, recent commands first when query is empty, each row: icon, highlighted title, shortcut label at end; Up/Down/Enter/Escape; running a command closes first, then runs. Opens on Ctrl/Cmd+K when the caller wires `WeaveCommand` for it (demo shows). ShortcutHelp: sheet (Compact) or dialog (Medium+) listing commands with shortcuts by group; opened with Ctrl+/ in the demo. Shortcut labels use "Ctrl" on Android (Meta shown as "Meta"). A11y: palette is a dialog with a pane title; results announce count. Unlocks: command palette, keyboard shortcuts (handling, hints, help).
**Verify:** C13, M=`components-extended`, three tests (key-event tests) + demos.

### W2-26 · Date range picker
**Wave 2 · M · ext** · Depends on: W1-23 (WeaveCalendarMonth `range`, WeaveQuickDate), P0 (F-MODELS `WeaveDateRange`, F-FORMAT `dateRange`)
**Owns:** SF(WeaveDateRangePicker, ext)
**Shared:** CAT(WeaveDateRangePicker, Inputs); SPEC(Extended, WeaveDateRangePicker)

```kotlin
@Immutable public data class WeaveQuickRange(val label: String, val range: WeaveDateRange)
@Composable public fun WeaveDateRangePicker(visible: Boolean, onDismiss: () -> Unit, onConfirm: (WeaveDateRange?) -> Unit, modifier: Modifier = Modifier, initial: WeaveDateRange? = null, title: String = "Pick dates", min: LocalDate? = null, max: LocalDate? = null, firstDay: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek, quickRanges: List<WeaveQuickRange> = emptyList(), maxLength: Int? = null, withTimes: Boolean = false, onConfirmWithTimes: ((WeaveDateRange, LocalTime, LocalTime) -> Unit)? = null)
```
Full-screen sheet on Compact (vertically scrolling months, lazy, 24 months around initial), dialog with two months side by side on Medium+. First tap sets start, second sets end (if before start, it becomes the new start); the band previews while choosing; header shows the formatted range ("12–18 Dec") or "Start date – End date"; quick ranges as chips (This week, Last 30 days); `maxLength` disables days beyond start + max; `withTimes` adds start/end time rows (open `WeaveTimePicker`). A11y: each day announces "Start date"/"End date"/"In range". Unlocks: range picker (date and time ranges), period filters, bookings.
**Verify:** C13, M=`components-extended`, test + demo (Phone and Tablet widths).

### W2-27 · Recurrence editor
**Wave 2 · L · ext** · Depends on: W1-23 (WeaveDayPicker, WeaveDatePicker), W1-08 (WeaveSegmented), W1-22 (WeaveStepper), W1-11
**Owns:** SF(WeaveRecurrenceEditor, ext) (file also holds the model and `weaveRecurrenceSummary`)
**Shared:** CAT(WeaveRecurrenceEditor, Inputs); SPEC(Extended, WeaveRecurrenceEditor)

```kotlin
public enum class WeaveFrequency { Daily, Weekly, Monthly, Yearly }
public sealed interface WeaveRecurrenceEnd { data object Never : WeaveRecurrenceEnd; data class On(val date: LocalDate) : WeaveRecurrenceEnd; data class After(val count: Int) : WeaveRecurrenceEnd }
public sealed interface WeaveMonthlyRule { data class DayOfMonth(val day: Int) : WeaveMonthlyRule; data class NthWeekday(val nth: Int /* 1..4, -1 = last */, val day: DayOfWeek) : WeaveMonthlyRule }
@Immutable public data class WeaveRecurrence(val frequency: WeaveFrequency, val interval: Int = 1, val days: Set<DayOfWeek> = emptySet(), val monthly: WeaveMonthlyRule? = null, val end: WeaveRecurrenceEnd = WeaveRecurrenceEnd.Never)
public fun weaveRecurrenceSummary(rule: WeaveRecurrence?, start: LocalDate): String   // "Every 2 weeks on Mon, Thu · until 31 Mar"
public fun WeaveRecurrence.nextOccurrences(start: LocalDate, count: Int): List<LocalDate>
@Composable public fun WeaveRecurrenceEditor(rule: WeaveRecurrence?, onRuleChange: (WeaveRecurrence?) -> Unit, start: LocalDate, modifier: Modifier = Modifier, presets: Boolean = true)
```
Editor (designed to sit in a sheet): presets row (Doesn't repeat, Daily, Weekdays, Weekly on <day>, Monthly on the <nth>, Yearly, Custom) as a radio list; Custom expands: "Every [stepper] [frequency segmented]", weekly day picker, monthly radio (on day 14 / on the second Monday), end radio (Never / On date → date picker / After [stepper] times); live summary line and the next 3 dates (`caption`) at the bottom. Unlocks: recurrence picker (frequency, interval, end rule), repeating tasks/events/bills.
**Accept:** [ ] summary and next-occurrence unit tests (≥ 25 cases, incl. leap years, 31st in short months → last day, last Friday).
**Verify:** C13, M=`components-extended`, test + demo.

### W2-28 · Time grid and week strip
**Wave 2 · L · ext** · Depends on: P0 (F-WINDOW, F-FORMAT, F-Z, F-DND for drag-move), W1-23
**Owns:** SF(WeaveTimeGrid, ext), SF(WeaveWeekStrip, ext)
**Shared:** CAT ×2 (Display); SPEC(Extended, each)

```kotlin
@Immutable public data class WeaveEvent(val key: Any, val title: String, val start: LocalDateTime, val end: LocalDateTime, val color: Color = Color.Unspecified, val allDay: Boolean = false, val subtitle: String? = null)
@Composable public fun WeaveTimeGrid(
    days: List<LocalDate>, events: List<WeaveEvent>, modifier: Modifier = Modifier,
    hourRange: IntRange = 0..23, hourHeight: Dp = Weave.space.space14,
    now: LocalDateTime? = LocalDateTime.now(),
    onEventClick: (WeaveEvent) -> Unit = {}, onSlotClick: ((LocalDateTime) -> Unit)? = null,
    onEventMove: ((WeaveEvent, LocalDateTime) -> Unit)? = null,   // long-press drag in 15-minute steps
    scrollTo: LocalTime = LocalTime.of(8, 0),
    eventContent: (@Composable (WeaveEvent) -> Unit)? = null,
)
@Composable public fun WeaveWeekStrip(selected: LocalDate, onSelect: (LocalDate) -> Unit, modifier: Modifier = Modifier, firstDay: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek, marked: Set<LocalDate> = emptySet(), today: LocalDate = LocalDate.now())
```
TimeGrid: day (1 column), 3-day or week (7) view by the size of `days`; sticky header row with weekday + date (today emphasised with `round` `accent` ground); all-day row; hour labels (`caption` `textTertiary`) in a start gutter; hairline hour lines in `chartGrid`; events laid out side by side when overlapping (column packing), `control` shape, ground = colour at `opacity.tileGround`-mixed over `surface` with a 3dp start bar in full colour, title `caption` bold; now line in `danger` with a dot; vertical scroll shared across columns; horizontal swipe changes the visible days is the caller's (pager). Tap empty slot → `onSlotClick` rounded down to 15 minutes; long-press event + drag moves (snaps 15 min, haptic `tick()` per step, `WeaveLift.Dragging`). A11y: each event "Standup, 9:00 to 9:15, Monday"; a11y actions "Move 15 minutes later/earlier". WeekStrip: 7 day cells (weekday letter + date) swipeable by week (pager), selected day `accent` `round` ground, today ring, marked dot. Unlocks: calendar day and week views (time grid, events, week strip), scheduling surfaces.
**Verify:** C13, M=`components-extended`, two tests + demos (Phone and Tablet).

### W2-29 · Countdown (timer)
**Wave 2 · M · ext** · Depends on: P0 (F-MOTION `countdown`, F-TYPE `figure`, F-FORMAT `duration`), W1-01, W1-02
**Owns:** SF(WeaveCountdown, ext)
**Shared:** CAT(WeaveCountdown, Feedback); SPEC(Extended, WeaveCountdown)

```kotlin
public enum class WeaveTimerState { Idle, Running, Paused, Finished }
@Composable public fun WeaveCountdown(remaining: Duration, total: Duration, state: WeaveTimerState, onStart: () -> Unit, onPause: () -> Unit, onReset: () -> Unit, modifier: Modifier = Modifier, label: String? = null, sessions: Int = 0, completedSessions: Int = 0, onSkip: (() -> Unit)? = null, size: Dp = Weave.space.space18 * 3)
```
The app owns the clock and passes `remaining`. Ring: track + progress arc (`accent`, `warning` in the last 10%, `success` when Finished) drawn from the remaining fraction; centre: time `numeral` (Clock style "24:59", rolling digits) + `label` (`caption`, "Focus"); below: session dots (filled per completed session); controls: Reset (icon), Start/Pause (large `round` Primary icon button, icon swaps), Skip (icon). Finished: haptic `confirm()`, centre text "Done" with `fadeThrough`. A11y: one node "Focus, 24 minutes 59 seconds remaining, running"; live region announces each whole minute and at finish. Unlocks: timers/pomodoro (countdown, controls, sessions).
**Verify:** C13, M=`components-extended`, test + demo.

### W2-30 · Flip card and swipe deck
**Wave 2 · L · ext** · Depends on: P0 (F-MOTION `flip`, F-METRICS, F-A11Y), W1-13 (card look)
**Owns:** SF(WeaveFlipCard, ext), SF(WeaveSwipeDeck, ext)
**Shared:** CAT ×2 (Content); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveFlipCard(flipped: Boolean, onFlippedChange: (Boolean) -> Unit, front: @Composable () -> Unit, back: @Composable () -> Unit, modifier: Modifier = Modifier, frontLabel: String = "Question", backLabel: String = "Answer")
public enum class WeaveSwipeDirection { Start, End, Up }
@Immutable public data class WeaveSwipeOutcome(val direction: WeaveSwipeDirection, val label: String, val tone: WeaveTone, val icon: ImageVector)
@Stable public class WeaveSwipeDeckState internal constructor() { public val index: Int; public suspend fun swipe(direction: WeaveSwipeDirection); public suspend fun undo() }
@Composable public fun rememberWeaveSwipeDeckState(initialIndex: Int = 0): WeaveSwipeDeckState
@Composable public fun <T> WeaveSwipeDeck(items: List<T>, state: WeaveSwipeDeckState, outcomes: List<WeaveSwipeOutcome>, onSwiped: (T, WeaveSwipeDirection) -> Unit, modifier: Modifier = Modifier, visibleCards: Int = 3, empty: @Composable () -> Unit = {}, card: @Composable (T) -> Unit)
```
FlipCard: tap flips with `flip()` (rotationY with camera distance, faces swap at 90°, back face counter-rotated so text isn't mirrored); reduce motion: crossfade. Card look (`container`, `surface`, lift Raised); default size `fillMaxWidth()` + `aspectRatio(metrics.thumbnailRatio)`, callers may override with `modifier`. A11y: one node with "Question: …" or "Answer: …" and action "Flip". SwipeDeck: stacked cards (next ones scaled down 4% each and offset `space2`), drag the top card: it rotates up to 8° with horizontal offset; outcome overlays fade in by distance (tinted label stamp "Again"/"Got it" in the outcome tone); release past `swipeThreshold` of width (or fling) commits (`gentle()` fly-out, haptic `confirm()`), else springs back (`snappy()`); `Up` direction supported when an outcome declares it. Programmatic `swipe()` for buttons; `undo()` brings the last card back. A11y: custom actions per outcome; announces "Card 3 of 20". Unlocks: flashcards (flip, swipe to grade), triage/review sessions (Northstar ReviewScreen), card-by-card decisions.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W2-31 · Grade bar and answer feedback
**Wave 2 · S · ext** · Depends on: W1-01, P0 (F-COL, F-A11Y)
**Owns:** SF(WeaveGradeBar, ext), SF(WeaveAnswerFeedback, ext)
**Shared:** CAT ×2 (Inputs, Feedback); SPEC(Extended, each)

```kotlin
@Immutable public data class WeaveGrade(val key: Any, val label: String, val hint: String? = null, val tone: WeaveTone)
@Composable public fun WeaveGradeBar(grades: List<WeaveGrade>, onGrade: (WeaveGrade) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)
@Composable public fun WeaveAnswerFeedback(correct: Boolean, modifier: Modifier = Modifier, title: String = if (correct) "Correct" else "Not quite", message: String? = null, actionText: String = "Continue", onAction: () -> Unit)
```
GradeBar: 2–4 equal-width buttons in a row (Again / Hard / Good / Easy), each label `label` + hint `caption` ("<1m", "2d") on a tone-subtle ground with tone `*Text`; keyboard 1–4 shortcuts. AnswerFeedback: a bottom panel that slides up (`modalSheet()` direction, inline, not a window) on `successSubtle`/`dangerSubtle` with icon, title, message and a full-width action; assertive live region; haptic per result. Unlocks: spaced-repetition grade buttons, quiz feedback.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W2-32 · Amount field and period switcher
**Wave 2 · M · ext** · Depends on: P0 (F-FIELD, F-FORMAT), W1-04 (field visuals), W1-08 (WeaveSegmented), W1-35 (WeaveAmountText)
**Owns:** SF(WeaveAmountField, ext), SF(WeavePeriodSwitcher, ext)
**Shared:** CAT ×2 (Inputs); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveAmountField(minor: Long?, onMinorChange: (Long?) -> Unit, currency: String, modifier: Modifier = Modifier, label: String? = null, style: WeaveAmountFieldStyle = WeaveAmountFieldStyle.Field, allowNegative: Boolean = false, max: Long? = null, error: String? = null, helper: String? = null, enabled: Boolean = true)
public enum class WeaveAmountFieldStyle { Field, Hero }   // Hero: large centred amount entry
public enum class WeavePeriod { Day, Week, Month, Quarter, Year, Custom }
@Composable public fun WeavePeriodSwitcher(period: WeavePeriod, anchor: LocalDate, onChange: (WeavePeriod, LocalDate) -> Unit, modifier: Modifier = Modifier, periods: List<WeavePeriod> = listOf(WeavePeriod.Week, WeavePeriod.Month, WeavePeriod.Year), onCustom: (() -> Unit)? = null, today: LocalDate = LocalDate.now())
```
AmountField: digits-only input that formats live with grouping and the currency symbol (prefix), stores minor units (no floating point), decimal places from `Currency.defaultFractionDigits`; Field style = text-field look; Hero style = `numeral`-sized amount centred with the symbol, caret at end, used on "Add expense"/"Send" screens; `max` blocks overflow; negative toggle chip when allowed. PeriodSwitcher: segmented control of periods above a "‹ December 2026 ›" row (previous/next icon buttons, title from period + anchor; "This week"/"Today" labels for current), disables next beyond the current period; title tap returns to current. Unlocks: currency/amount input, period switcher (statements, dashboards, analytics).
**Verify:** C13, M=`components-extended`, two tests + demos (`en-IN` and `en-US`).

### W2-33 · Markdown (expanded) and streaming text
**Wave 2 · L · data** · Depends on: W1-28 (WeaveCodeBlock, WeaveInlineCode, WeaveLink, `weaveHighlight`), W1-36 (link detection), W1-06 (WeaveCheckbox), P0 (F-A11Y, F-COL)
**Owns:** SF(WeaveMarkdown, data), SF(WeaveStreamingText, data); `components-data/src/main/kotlin/com/muthukumar/weave/components/internal/MarkdownParser.kt` and its test `components-data/src/test/kotlin/com/muthukumar/weave/components/MarkdownParserTest.kt`
**Shared:** CAT(WeaveStreamingText, Text); SPEC(Data, WeaveStreamingText); MIG(`WeaveMarkdown` gains params; fences now render `WeaveCodeBlock`)

```kotlin
@Composable public fun WeaveMarkdown(markdown: String, modifier: Modifier = Modifier, onLinkClick: (String) -> Unit = {}, imageContent: (@Composable (url: String, alt: String) -> Unit)? = null, onTaskToggle: ((index: Int, checked: Boolean) -> Unit)? = null, streaming: Boolean = false, selectable: Boolean = true)
@Composable public fun WeaveStreamingText(text: String, streaming: Boolean, modifier: Modifier = Modifier, style: TextStyle = Weave.type.prose, cursor: Boolean = true)
```
Parser (in-house, CommonMark subset + GFM): headings h1–h6 (h1–h3 styled `title`/`titleSmall`/`bodyStrong`, h4–h6 `bodyStrong`; all `weaveHeading()`), paragraphs with soft and hard line breaks, emphasis/strong/strikethrough, inline code (`WeaveInlineCode` style via spans with `codeInline*`), links and bare URLs/emails, images (via `imageContent`; without it shows the alt text as a link), block quotes (2dp `border` start bar, `textSecondary`, nested), ordered and unordered lists nested to 4 levels, task lists (`WeaveCheckbox`; read-only unless `onTaskToggle`), horizontal rules (`WeaveDivider`), fenced code (`WeaveCodeBlock` with language, copy), tables (horizontal scroll, header row `bodyStrong`, alignment from the delimiter row, hairline grid). `streaming = true`: parse incrementally by block — completed blocks are cached by source offset and never re-parsed; only the last block re-parses on each update; an unterminated fence renders as a code block in progress; a blinking-free cursor (`text`-coloured 2dp bar, `pulse()`) at the end. Rendering is not lazy; KDoc tells callers to split very long documents into blocks inside their own lazy list. A11y: headings, lists ("list, 3 items"), tables (collection info), task checkboxes. StreamingText: plain text that appends with the cursor, for non-Markdown streams; new characters fade in per chunk with `enter()` (reduce motion: instant). Unlocks: Markdown tables, quotes, images, task lists, nested lists, rules, bare links, line breaks; streaming text (incremental rendering, cursor).
**Accept:** [ ] parser golden tests (≥ 60 cases); [ ] incremental parse test: appending 1 char re-parses only the last block (count spy); [ ] 20 KB document parse < 30 ms on JVM.
**Verify:** C13, M=`components-data`, three tests + demos.

### W2-34 · Diff view and log view
**Wave 2 · L · data** · Depends on: W1-28 (`weaveHighlight`), P0 (F-COL diff/syntax roles, F-FORMAT)
**Owns:** SF(WeaveDiffView, data), SF(WeaveLogView, data)
**Shared:** CAT ×2 (Content); SPEC(Data, each)

```kotlin
@Composable public fun WeaveDiffView(unifiedDiff: String, modifier: Modifier = Modifier, language: String? = null, wrap: Boolean = false, contextLines: Int = 3, fileName: String? = null)
@Composable public fun WeaveDiffView(old: String, new: String, modifier: Modifier = Modifier, language: String? = null, wrap: Boolean = false, contextLines: Int = 3, fileName: String? = null)   // in-house Myers line diff
public enum class WeaveLogLevel { Verbose, Debug, Info, Warn, Error }
@Immutable public data class WeaveLogLine(val key: Any, val text: String, val level: WeaveLogLevel = WeaveLogLevel.Info, val time: Instant? = null, val source: String? = null)
@Composable public fun WeaveLogView(lines: List<WeaveLogLine>, modifier: Modifier = Modifier, follow: Boolean = true, onFollowChange: (Boolean) -> Unit = {}, minLevel: WeaveLogLevel = WeaveLogLevel.Verbose, query: String = "", wrap: Boolean = false, showTime: Boolean = true)
```
DiffView: header with file name and "+12 −4" (`successText`/`dangerText`); unified layout: two line-number gutters, +/− marker, added lines on `diffAddedGround`, removed on `diffRemovedGround`, syntax highlighting inside lines; unchanged runs longer than 2 × `contextLines` collapse into "⋯ 24 unchanged lines" (`Expand` row). Lazy. LogView: lazy monospace lines (`mono` small: `caption` size with mono family via `Weave.type.mono.copy(fontSize = Weave.type.caption.fontSize)`), level badge colour (Warn `warningText`, Error `dangerText`, Debug/Verbose `textTertiary`), time and source columns, filter by `minLevel` and highlighted `query`; `follow` keeps scrolled to the bottom (tail) and turns off when the user scrolls up — a "Jump to latest" button (same look as `WeaveJumpToLatest` but local) turns it back on. Unlocks: diff view, logs/terminal output (live tail, levels, filter).
**Verify:** C13, M=`components-data`, two tests + demos.

### W2-35 · Theme mode picker
**Wave 2 · S · ext** · Depends on: W1-32 (WeaveSwatchPicker), W1-33 (WeaveThemeReveal), W1-08
**Owns:** SF(WeaveThemeModePicker, ext)
**Shared:** CAT(WeaveThemeModePicker, Inputs); SPEC(Extended, WeaveThemeModePicker)

```kotlin
public enum class WeaveThemeMode { System, Light, Dark }
@Composable public fun WeaveThemeModePicker(mode: WeaveThemeMode, onModeChange: (WeaveThemeMode) -> Unit, modifier: Modifier = Modifier, style: WeaveThemeModeStyle = WeaveThemeModeStyle.Swatches, revealState: WeaveThemeRevealState? = null)
public enum class WeaveThemeModeStyle { Swatches, Segmented }
```
Swatches: three preview cards (mini screen drawn from the light/dark colour sets of the current theme; System shows a diagonal split) with labels and `sun`/`moon`/`system` icons; Segmented: compact control. With `revealState`, the change starts a `WeaveThemeReveal` from the tapped card centre. Unlocks: packaged system/light/dark theme switcher.
**Verify:** C13, M=`components-extended`, test + demo.

### W2-36 · AI parts: suggestion chips, feedback row, source list
**Wave 2 · M · ext** · Depends on: W1-02 (icon toggle), W1-28 (copy), W1-07, W1-16
**Owns:** SF(WeaveSuggestionChips, ext), SF(WeaveFeedbackRow, ext), SF(WeaveSourceList, ext)
**Shared:** CAT ×3 (Content); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveSuggestionChips(suggestions: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier, layout: WeaveSuggestionLayout = WeaveSuggestionLayout.Row, icon: ImageVector? = Weave.icons.sparkles)
public enum class WeaveSuggestionLayout { Row, Stack, Grid }
public enum class WeaveFeedbackValue { None, Up, Down }
@Composable public fun WeaveFeedbackRow(modifier: Modifier = Modifier, copyText: String? = null, feedback: WeaveFeedbackValue = WeaveFeedbackValue.None, onFeedback: ((WeaveFeedbackValue) -> Unit)? = null, onRegenerate: (() -> Unit)? = null, onShare: (() -> Unit)? = null, onMore: (() -> Unit)? = null, meta: String? = null)
@Immutable public data class WeaveSource(val key: Any, val title: String, val domain: String? = null, val icon: Painter? = null, val index: Int)
@Composable public fun WeaveSourceList(sources: List<WeaveSource>, onOpen: (WeaveSource) -> Unit, modifier: Modifier = Modifier, collapsedCount: Int = 3, style: WeaveSourceStyle = WeaveSourceStyle.Chips)
public enum class WeaveSourceStyle { Chips, List }
@Composable public fun WeaveCitation(index: Int, onClick: () -> Unit, modifier: Modifier = Modifier)   // inline numbered chip
```
SuggestionChips: prompt starters; Row scrolls sideways, Stack is full-width outlined rows (`callout`), Grid is 2-column cards on Medium+. FeedbackRow: small icon buttons (Small size): copy, thumbs up/down (toggles, filled when chosen; choosing Down calls back so the app can ask why), regenerate, share, more; `meta` caption at end ("Sonnet · 2.1s"). SourceList: numbered source chips (index `caption` in a `round` tile, favicon slot, title ellipsized, domain), "+4" chip expanding the rest; List style shows rows. Citation: superscript-sized numbered chip for inline use. Unlocks: AI assistant panel pieces (suggestions, feedback row, sources).
**Verify:** C13, M=`components-extended`, three tests (+ `WeaveCitation` covered in SourceList test) + demos.

### W2-37 · Board (kanban)
**Wave 2 · L · ext** · Depends on: P0 (F-DND, F-WINDOW, F-Z), W1-13 (WeaveCard), W1-12 (section header look)
**Owns:** SF(WeaveBoard, ext)
**Shared:** CAT(WeaveBoard, Layout); SPEC(Extended, WeaveBoard)

```kotlin
@Immutable public data class WeaveBoardColumn<C : Any, K : Any>(val key: C, val title: String, val items: List<K>, val limit: Int? = null, val tone: WeaveTone? = null)
@Composable public fun <C : Any, K : Any> WeaveBoard(
    columns: List<WeaveBoardColumn<C, K>>, onMove: (item: K, from: C, to: C, index: Int) -> Unit,
    modifier: Modifier = Modifier, columnWidth: Dp = Weave.size.listPaneWidth * 0.8f,
    itemLabel: (K) -> String, onAdd: ((C) -> Unit)? = null, collapsedColumns: Set<C> = emptySet(),
    columnHeader: (@Composable (WeaveBoardColumn<C, K>) -> Unit)? = null,
    item: @Composable (K) -> Unit,
)
```
Horizontally scrolling columns (Compact: snapping, one column + peek; Medium+: free scroll; Expanded: columns share the width when they fit), each a lazy list on `surfaceRaised` with `container` shape: header (title, count / limit — `warningText` when over limit, optional tone dot, add button), items with `rowGap`, an "Add card" row at the end when `onAdd`. Cross-column drag via `WeaveDragDropState` (long-press lifts the card with `WeaveLift.Dragging`, drop indicator line between cards, auto-scroll vertically in the column and horizontally at board edges); a11y "Move <item> to <column>" actions for every other column. Collapsed columns show as narrow vertical strips with rotated title and count. `0.8f` is a layout factor on a token; allowed. Unlocks: kanban board (columns, cross-column drag), pipeline/status boards.
**Verify:** C13, M=`components-extended`, test + demo (Phone and Tablet).

### W2-38 · Streak and level meter
**Wave 2 · S · ext** · Depends on: P0 (F-ICONS `flame`, `award`, F-TYPE), W1-41
**Owns:** SF(WeaveStreak, ext), SF(WeaveLevelMeter, ext)
**Shared:** CAT ×2 (Display); SPEC(Extended, each)

```kotlin
@Composable public fun WeaveStreak(days: Int, modifier: Modifier = Modifier, week: List<Boolean?> = emptyList() /* Mon..Sun: true done, false missed, null future */, best: Int? = null, label: String = "day streak", active: Boolean = true)
@Composable public fun WeaveLevelMeter(level: Int, maxLevel: Int, modifier: Modifier = Modifier, labels: List<String>? = null /* e.g. New, Learning, Familiar, Mastered */, progressInLevel: Float? = null, style: WeaveLevelStyle = WeaveLevelStyle.Bars)
public enum class WeaveLevelStyle { Bars, Dots, Badge }
```
Streak: `flame` icon (tinted `warning` when `active`, `textTertiary` when broken) + count `figure` (rolling) + label; optional week row of 7 `round` dots with weekday initials (done filled `warning`, missed hairline `danger`, future hairline `border`), "Best: 21" caption; milestone counts (7, 30, 100, 365) trigger a one-shot burst animation and haptic `confirm()` when `days` changes to them. LevelMeter: mastery as ascending bars or dots filled to `level`, current level label; Badge style is an `award` icon tile with "Level 3". A11y: "12 day streak, best 21"; "Familiar, level 3 of 4". Unlocks: streak counter, milestones, mastery levels, learning progress.
**Verify:** C13, M=`components-extended`, two tests + demos.

### W2-39 · Composer (redesign)
**Wave 2 · L · ext** · Depends on: P0 (F-FIELD), W1-07 (removable chip), W1-02, W1-18, W1-20 · Implements: C-COMPOSER
**Owns:** SF(WeaveComposer, ext)
**Shared:** MIG(`WeaveComposer(contextLabel, onRemoveContext: () -> Unit)` → `contexts = listOf(WeaveContextChip(key, label))`, `onRemoveContext = { chip -> … }`); keeps a `@Deprecated` shim for the old signature (removed by W5-06)

**Spec.** Rebuilt on `WeaveBasicField` with `semanticLabel = label`. Anatomy (top to bottom inside one `surface` `container` with hairline border, lift None): attachment strip (horizontal row of 56dp previews: image thumbnails via `preview` painter, or file tiles with name; per-item progress ring overlay while `progress` < 1, failed overlay with retry icon; each with a `round` remove button), context chips row (removable `WeaveChip`s with icons), the text field (grows to 6 lines, then scrolls), and the action row: add (`onAdd`), voice (`onVoice`), spacer, send/stop circle (40dp, `primary`; Stop while `busy`; disabled when `!sendEnabled`). `suggestions` renders in a `WeavePopup(position = Above, matchAnchorWidth = true)` anchored to the composer (mentions, slash commands). Keyboard: Enter sends on pointer/keyboard devices (`Weave.window.keyboard`), Shift+Enter newline; on touch, Enter inserts a newline. IME insets handled by the caller's scaffold. A11y: field labelled; send "Send"/"Stop generating"; attachments "Photo, uploading 40%", remove "Remove <name>". Unlocks: message composer with attachment previews, mentions (via suggestions), several context chips.
**Verify:** C13, M=`components-extended`, test + demo.

### W2-40 · Agenda list and event row
**Wave 2 · M · ext** · Depends on: W1-12 (`weaveSection`), W1-36 (WeaveDateHeader). It defines its own `WeaveAgendaItem` model because W2-28's `WeaveEvent` lands in the same wave
**Owns:** SF(WeaveAgendaList, ext), SF(WeaveEventRow, ext)
**Shared:** CAT ×2 (Display); SPEC(Extended, each)

```kotlin
@Immutable public data class WeaveAgendaItem(val key: Any, val title: String, val date: LocalDate, val start: LocalTime? = null, val end: LocalTime? = null, val color: Color = Color.Unspecified, val subtitle: String? = null, val allDay: Boolean = start == null)
@Composable public fun WeaveEventRow(item: WeaveAgendaItem, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, is24Hour: Boolean = false, trailing: (@Composable () -> Unit)? = null)
@Composable public fun WeaveAgendaList(items: List<WeaveAgendaItem>, modifier: Modifier = Modifier, state: LazyListState = rememberLazyListState(), today: LocalDate = LocalDate.now(), onItemClick: (WeaveAgendaItem) -> Unit = {}, emptyDay: (@Composable (LocalDate) -> Unit)? = null, showEmptyDays: Boolean = false, scrollToToday: Boolean = true)
```
EventRow: time column (start/end `caption` tnum, or "All day"), a 3dp colour bar, title `body` and subtitle `caption`. AgendaList: lazy, items grouped by date under sticky `WeaveDateHeader`s ("Today", "Tomorrow", "Mon 14 Dec"), today's header emphasised; optional empty days ("Nothing planned"); initial scroll to today. `WeaveEvent` (W2-28) converts with a one-line mapping in templates. Unlocks: calendar agenda (date-grouped event list), schedules, upcoming lists.
**Verify:** C13, M=`components-extended`, two tests + demos.

---

## Wave 3 — Composites (depend on Wave 2)

### W3-01 · Message list
**Wave 3 · L · ext** · Depends on: W2-11 (bubble, group, jump), W1-36 (WeaveDateHeader), W1-33 (thinking dots for typing), P0 (F-FORMAT)
**Owns:** SF(WeaveMessageList, ext)
**Shared:** CAT(WeaveMessageList, Content); SPEC(Extended, WeaveMessageList)

```kotlin
@Immutable public data class WeaveMessage(val key: Any, val authorKey: Any, val author: String, val time: Instant, val side: WeaveMessageSide, val text: String? = null, val delivery: WeaveDelivery? = null, val replyTo: WeaveReplyPreview? = null, val edited: Boolean = false)
@Composable public fun WeaveMessageList(
    messages: List<WeaveMessage>,                 // oldest first
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    unreadFromKey: Any? = null,                   // draws an "Unread messages" divider before it
    typing: List<String> = emptyList(),           // names typing → typing bubble
    loadState: WeaveLoadState = WeaveLoadState.Idle, onLoadOlder: () -> Unit = {},
    groupWindow: Duration = Duration.ofMinutes(5),
    avatar: (@Composable (WeaveMessage) -> Unit)? = null,
    media: (@Composable (WeaveMessage) -> Unit)? = null,
    reactions: (@Composable (WeaveMessage) -> Unit)? = null,
    onLongClick: (WeaveMessage) -> Unit = {}, onRetry: (WeaveMessage) -> Unit = {}, onLinkClick: (WeaveTextLink) -> Unit = {},
)
```
Reverse-layout lazy list (newest at the bottom, keeps position when older pages prepend), groups consecutive messages by author within `groupWindow`, sets each bubble's group position, inserts centred date separators (pill `caption` on `surfaceRaised`: "Today", "Yesterday", "12 Dec") and the unread divider, shows a typing bubble with three dots (`WeaveThinking` dots without the verb) and "Ana is typing" a11y, loads older at the top (`weaveLoadState` at the top end). Shows `WeaveJumpToLatest` when the user is more than one screen from the bottom, with a count of messages that arrived meanwhile; new messages auto-scroll only when already at the bottom. Unlocks: chat thread (bubbles, grouping, date separators, scroll-to-latest, typing).
**Verify:** C13, M=`components-extended`, test + demo (1,000 messages, paging).

### W3-02 · Assistant turn
**Wave 3 · L · data** · Depends on: W2-33 (Markdown streaming), W2-14 (WeaveStepList), W2-36 (sources, feedback), W1-33 (WeaveThinking), W1-24 (WeaveDisclosure), W2-11 (user bubble)
**Owns:** SF(WeaveAssistantTurn, data)
**Shared:** CAT(WeaveAssistantTurn, Content); SPEC(Data, WeaveAssistantTurn)

```kotlin
public enum class WeaveTurnPhase { Thinking, Working, Streaming, Done, Failed, Stopped }
@Composable public fun WeaveAssistantTurn(
    phase: WeaveTurnPhase, markdown: String, modifier: Modifier = Modifier,
    thinkingVerbs: List<String> = listOf("Thinking"),
    reasoning: String? = null,                         // collapsible "Thought for 12s"
    reasoningDuration: Duration? = null,
    steps: List<WeaveRunStep> = emptyList(), onApprove: ((WeaveRunStep) -> Unit)? = null, onDeny: ((WeaveRunStep) -> Unit)? = null,
    sources: List<WeaveSource> = emptyList(), onOpenSource: (WeaveSource) -> Unit = {},
    feedback: WeaveFeedbackValue = WeaveFeedbackValue.None, onFeedback: ((WeaveFeedbackValue) -> Unit)? = null,
    onRegenerate: (() -> Unit)? = null, onRetry: (() -> Unit)? = null,
    meta: String? = null, onLinkClick: (String) -> Unit = {},
    attachments: (@Composable () -> Unit)? = null,     // artifacts, files, cards the turn produced
)
```
Layout (full width, no bubble, `prose` type): Thinking phase shows `WeaveThinking`; reasoning as a Quiet disclosure ("Thought for 12s"); steps as a Quiet disclosure "Ran 4 steps" containing `WeaveStepList` — expanded automatically while any step needs approval; the answer as `WeaveMarkdown(streaming = phase == Streaming)`; Failed shows an inline `dangerText` message with Retry; Stopped shows "Stopped" caption; on Done: sources (`WeaveSourceList`), attachments slot, then `WeaveFeedbackRow` (copy uses `markdown`). Phase changes cross-fade; nothing pops. A11y: the answer is announced once when Done (polite), not per token. Unlocks: AI assistant panel turn layout, agent steps with approval, streaming answer, sources, feedback.
**Verify:** C13, M=`components-data`, test + demo (simulated stream with a coroutine in the demo).

### W3-03 · Markdown editor
**Wave 3 · L · data** · Depends on: W2-33 (WeaveMarkdown), P0 (F-FIELD), W1-08 (WeaveSegmented), W1-02
**Owns:** SF(WeaveMarkdownEditor, data)
**Shared:** CAT(WeaveMarkdownEditor, Inputs); SPEC(Data, WeaveMarkdownEditor)

```kotlin
public enum class WeaveEditorMode { Write, Preview, Split }
@Composable public fun WeaveMarkdownEditor(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, modifier: Modifier = Modifier, mode: WeaveEditorMode = WeaveEditorMode.Write, onModeChange: ((WeaveEditorMode) -> Unit)? = null, placeholder: String = "Write something", toolbar: Boolean = true, minLines: Int = 6, label: String = "Editor")
```
Toolbar (scrolls sideways, sticks above the IME): bold, italic, strikethrough, heading, bullet list, numbered list, checklist, quote, code, link, undo, redo — each toggles/inserts Markdown around the selection (bold wraps `**`, list prefixes lines, link inserts `[text](url)` with the url selected); keyboard shortcuts Ctrl+B/I/K/Z/Shift+Z; list continuation on Enter (next bullet/number/checkbox, empty item ends the list). Live syntax dimming in Write mode (markers in `textTertiary`, headings bold) via a `VisualTransformation`-free `AnnotatedString` output transformation. Preview renders `WeaveMarkdown`; Split (Expanded only) shows both side by side. Undo stack in the component (50 steps). A11y: toolbar buttons with descriptions and toggle state (e.g. "Bold, on" when the selection is bold). Unlocks: rich-text/Markdown editor (toolbar, formatting, preview).
**Verify:** C13, M=`components-data`, test + demo.

### W3-04 · Filter sheet
**Wave 3 · M · ext** · Depends on: W2-23 (WeaveFacetGroup), W2-02 (WeaveBottomActionBar), W1-15 (WeaveSheet), W1-22 (WeaveRangeSlider), W2-08 (`WeaveActiveFilter`)
**Owns:** SF(WeaveFilterSheet, ext)
**Shared:** CAT(WeaveFilterSheet, Overlays); SPEC(Extended, WeaveFilterSheet)

```kotlin
@Composable public fun WeaveFilterSheet(visible: Boolean, onDismiss: () -> Unit, activeCount: Int, onApply: () -> Unit, onReset: () -> Unit, modifier: Modifier = Modifier, title: String = "Filters", resultCount: Int? = null, content: @Composable ColumnScope.() -> Unit)
```
A `WeaveSheet(detents = Half, Full)` with title + "Reset" text action (enabled when `activeCount > 0`), scrolling content (callers place `WeaveFacetGroup`s, range sliders, date range fields, toggles, separated by `WeaveDivider` and `sectionGap`), and a sticky `WeaveBottomActionBar` with "Show 24 results" (or "Apply (3)") primary button. On Medium and Expanded widths it stays a centred sheet (`WeaveSheet` handles the width). Unlocks: filter panel/sheet with apply/reset footer and active count.
**Verify:** C13, M=`components-extended`, test + demo.

### W3-05 · Wizard
**Wave 3 · M · core** · Depends on: W1-41 (WeaveStepIndicator), W2-02 (WeaveBottomActionBar), W1-01, P0 (F-MOTION `sharedAxis`)
**Owns:** SF(WeaveWizard, core)
**Shared:** CAT(WeaveWizard, Layout); SPEC(Core, WeaveWizard)

```kotlin
@Stable public class WeaveWizardState internal constructor() { public val step: Int; public val canGoBack: Boolean; public fun next(); public fun back(); public fun goTo(step: Int) }
@Composable public fun rememberWeaveWizardState(stepCount: Int, initial: Int = 0): WeaveWizardState
@Composable public fun WeaveWizard(state: WeaveWizardState, steps: List<String>, modifier: Modifier = Modifier, nextText: (step: Int) -> String = { if (it == steps.lastIndex) "Finish" else "Next" }, nextEnabled: Boolean = true, nextLoading: Boolean = false, onNext: () -> Boolean = { true } /* return false to block, e.g. validation */, onFinish: () -> Unit, onCancel: (() -> Unit)? = null, indicator: WeaveWizardIndicator = WeaveWizardIndicator.Steps, content: @Composable (step: Int) -> Unit)
public enum class WeaveWizardIndicator { Steps, Progress, None }
```
Indicator at top (`WeaveStepIndicator` or `WeaveSegmentedProgress`), step content slides on the X axis with `sharedAxis(X, forward)`, bottom bar with Back (Text, hidden on step 0) and Next/Finish (Primary). System Back goes to the previous step, then `onCancel`. Each step's title is a heading and focus moves to it on step change. Unlocks: multi-step wizard (step indicator, back/next bar).
**Verify:** C13, M=`components`, test + demo.

### W3-06 · Time slot picker
**Wave 3 · M · ext** · Depends on: W2-28 (WeaveWeekStrip), W1-07, P0 (F-FORMAT)
**Owns:** SF(WeaveTimeSlotPicker, ext)
**Shared:** CAT(WeaveTimeSlotPicker, Inputs); SPEC(Extended, WeaveTimeSlotPicker)

```kotlin
@Immutable public data class WeaveTimeSlot(val start: LocalDateTime, val end: LocalDateTime, val available: Boolean = true, val note: String? = null)
@Composable public fun WeaveTimeSlotPicker(date: LocalDate, onDateChange: (LocalDate) -> Unit, slots: List<WeaveTimeSlot>, selected: WeaveTimeSlot?, onSelect: (WeaveTimeSlot) -> Unit, modifier: Modifier = Modifier, availableDates: Set<LocalDate>? = null, is24Hour: Boolean = false, loading: Boolean = false, emptyText: String = "No times available")
```
Week strip on top (days without availability dimmed when `availableDates` given), then slots grouped Morning / Afternoon / Evening as a wrapping grid of chip-like buttons ("9:30"), unavailable slots disabled with strikethrough-free `textDisabled`, selected slot `accent` filled. Loading: skeleton chips. A11y: "9:30 to 10:00, available". Unlocks: scheduling (time slots, availability).
**Verify:** C13, M=`components-extended`, test + demo.

### W3-07 · Search bar (expanded search)
**Wave 3 · M · ext** · Depends on: W1-05, W2-24 (suggestions, scopes), P0 (F-OVERLAY, F-MOTION)
**Owns:** SF(WeaveSearchBar, ext)
**Shared:** CAT(WeaveSearchBar, Navigation); SPEC(Extended, WeaveSearchBar)

```kotlin
@Composable public fun WeaveSearchBar(query: String, onQueryChange: (String) -> Unit, expanded: Boolean, onExpandedChange: (Boolean) -> Unit, onSearch: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Search", scopes: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit /* suggestions or results */)
```
Collapsed: the `WeaveSearchField` trigger in a top bar. Expanded: grows into a full-screen layer (Compact) or a large popover under the bar (Medium+, width `dialogMaxWidth`) with the field focused at the top (back arrow collapses), optional scopes row, and `content` (suggestions while typing, results after search). Motion: `sharedBounds()` from the trigger to the expanded field; `fadeThrough` for content. Back/Escape collapse; collapsing keeps the query. Unlocks: search page with suggestions, recents, scopes, results in one place.
**Verify:** C13, M=`components-extended`, test + demo (Phone and Tablet).

---

## Wave 4 — Screen templates

Every template package owns `ST(<Template>)` for each of its templates (C2): the template, its test, snapshots, the recipe, the recipe test and `docs/patterns/templates/<Template>.md`. Template rules:

1. Templates own layout, scrolling, insets, adaptive behaviour, transitions between states, and the wiring of Weave state holders. Apps own data, navigation and business logic.
2. Templates take **plain data and callbacks**, plus slots for anything domain-specific. No template knows a domain.
3. Every template handles: loading (skeleton shaped like content), empty, error with retry, content, and (where relevant) offline/stale, at Phone, Foldable and Tablet widths, at font scale 2.0, with reduce motion.
4. Recipes are full runnable screens with realistic fake data from at least two app types (e.g. the list recipe shows a task list and a transaction list). They are what agents copy. Recipes use only public Weave APIs.
5. The doc page has: purpose, when to use / not use, slot table, state table, adaptive table, a copy-paste minimal example, and a link to the recipe.
6. Snapshots: each template × {content, loading, empty, error} × widths {Phone, Tablet} × all themes at font 1.0, plus Phone content at font 2.0.
7. Annotation: `@WeaveTemplate(kind, since = "0.2.0", keywords = [...])`.

Shared-file requests for every template: `TPL(<Template>, <Kind>)`; `SPEC(Templates, <Template>)`.
Verify for every template package (M = `templates`): C13 with tests `*<Template>Test` and recipe tests `*<Template>RecipeTest`.

### W4-01 · App shell and list-detail screen
**Wave 4 · L** · Depends on: W1-09, W1-27, W2-02, W2-04, W1-17, W1-34
**Owns:** ST(WeaveAppShell), ST(WeaveListDetailScreen) · Kinds: Shell, Collection

```kotlin
@Immutable public data class WeaveDestination<T : Any>(val key: T, val label: String, val icon: ImageVector, val selectedIcon: ImageVector = icon, val badge: WeaveBadgeValue? = null)
public enum class WeaveShellNav { Auto, Bar, FloatingBar, Rail, Drawer }
@Composable public fun <T : Any> WeaveAppShell(
    destinations: List<WeaveDestination<T>>, selected: T, onSelect: (T) -> Unit,
    modifier: Modifier = Modifier, nav: WeaveShellNav = WeaveShellNav.Auto,
    primaryAction: WeaveIconAction? = null,                 // floating bar's + / rail header FAB
    secondaryDestinations: List<WeaveDestination<T>> = emptyList(),   // drawer/rail footer (Settings, Help)
    snackbarHostState: WeaveSnackbarHostState? = null,
    selectionBar: (@Composable () -> Unit)? = null,         // replaces the bottom bar while non-null
    drawerHeader: (@Composable () -> Unit)? = null,
    screen: @Composable (T) -> Unit,                         // each destination's own WeaveScreens stack
)
@Composable public fun <T : Any> WeaveListDetailScreen(
    title: String, selected: T?, onSelectedChange: (T?) -> Unit,
    list: @Composable () -> Unit, detail: @Composable (T) -> Unit,
    modifier: Modifier = Modifier, emptyDetailTitle: String = "Nothing selected", emptyDetailMessage: String? = "Choose an item to see it here.",
    actions: @Composable RowScope.() -> Unit = {},
)
```
AppShell Auto: Compact → `WeaveNavBar` (Docked; Floating when `primaryAction` given), Medium → `WeaveNavRail` (`primaryAction` as header FAB), Expanded → permanent `WeaveDrawer` with `WeaveNavDrawerItem`s when destinations + secondary > 5, else rail. Tab switching uses `WeaveTabScreens` (cross-dissolve) and keeps each destination's state. Re-selecting the current destination scrolls its content to top (exposed via `LocalWeaveReselect` composition local event — define `public val LocalWeaveReselect: ProvidableCompositionLocal<Flow<Unit>>`). ListDetailScreen wraps `WeaveListDetail` with top bars for each pane. Recipe: "Planner" app with 4 destinations, badges, selection bar swap, and a mail-style list-detail. Unlocks: app shell, side nav, multi-pane.

### W4-02 · List screen and dated list screen
**Wave 4 · L** · Depends on: W1-10, W1-11, W1-12, W1-25, W2-01, W2-02, W2-08, W1-03, W1-18, W1-36, W1-35
**Owns:** ST(WeaveListScreen), ST(WeaveDatedListScreen) · Kinds: Collection

```kotlin
@Immutable public data class WeaveFabSpec(val icon: ImageVector, val contentDescription: String, val text: String? = null, val onClick: () -> Unit)
@Composable public fun <T : Any> WeaveListScreen(
    title: String, items: List<T>, key: (T) -> Any, modifier: Modifier = Modifier,
    status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {},
    loadState: WeaveLoadState = WeaveLoadState.Idle, onLoadMore: () -> Unit = {},
    query: String? = null, onQueryChange: ((String) -> Unit)? = null,
    filters: List<WeaveActiveFilter> = emptyList(), onRemoveFilter: (WeaveActiveFilter) -> Unit = {}, onClearFilters: () -> Unit = {}, onOpenFilters: (() -> Unit)? = null,
    selection: WeaveSelectionState<Any>? = null, selectionActions: List<WeaveIconAction> = emptyList(),
    refreshing: Boolean = false, onRefresh: (() -> Unit)? = null,
    fab: WeaveFabSpec? = null, onBack: (() -> Unit)? = null, largeTitle: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    section: ((T) -> String)? = null,                       // sticky sections by key
    grouped: Boolean = true,                                // rows in weaveGroup cards vs plain
    empty: @Composable () -> Unit = {}, noResults: @Composable () -> Unit = {},
    skeletonItem: @Composable () -> Unit = {},
    item: @Composable LazyItemScope.(item: T, selected: Boolean) -> Unit,
)
public enum class WeaveScreenStatus { Loading, Content, Empty, Error, Offline }
@Composable public fun <T : Any> WeaveDatedListScreen(
    title: String, items: List<T>, key: (T) -> Any, date: (T) -> LocalDate, modifier: Modifier = Modifier,
    status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {},
    loadState: WeaveLoadState = WeaveLoadState.Idle, onLoadMore: () -> Unit = {},
    summary: (@Composable () -> Unit)? = null,              // header card: balance, totals, period switcher
    dayTrailing: (@Composable (LocalDate, List<T>) -> Unit)? = null,   // day total
    query: String? = null, onQueryChange: ((String) -> Unit)? = null,
    filters: List<WeaveActiveFilter> = emptyList(), onRemoveFilter: (WeaveActiveFilter) -> Unit = {}, onClearFilters: () -> Unit = {}, onOpenFilters: (() -> Unit)? = null,
    selection: WeaveSelectionState<Any>? = null, selectionActions: List<WeaveIconAction> = emptyList(),
    refreshing: Boolean = false, onRefresh: (() -> Unit)? = null,
    fab: WeaveFabSpec? = null, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {},
    empty: @Composable () -> Unit = {}, noResults: @Composable () -> Unit = {}, skeletonItem: @Composable () -> Unit = {},
    item: @Composable LazyItemScope.(item: T, selected: Boolean) -> Unit,
)
```
ListScreen: collapsing top bar with search row (when `onQueryChange`), filter summary under it, pull to refresh, sticky sections, skeleton list (8 rows) while Loading, `WeaveEmptyState` vs `noResults` (when query or filters active), `WeaveErrorState`, Offline = content with a warning banner (or StatusScreen offline when empty), paging footer, FAB with hide-on-scroll, long-press enters selection → top bar selection mode + `WeaveSelectionBar` on Compact. DatedListScreen: same, grouped by day under sticky `WeaveDateHeader(trailing = dayTrailing)`, `summary` scrolls away under the bar. Recipes: tasks list (check rows, swipe complete/delete with undo) and transactions (amounts, day totals, period summary). Unlocks: simple/rich/grouped/sectioned lists, infinite lists, transaction list with day totals, search page basics, bulk selection.

### W4-03 · Detail screen and profile screen
**Wave 4 · M** · Depends on: W2-20, W1-10, W1-34, W2-02, W1-16, W1-14, W1-08 (`WeaveTabPager`)
**Owns:** ST(WeaveDetailScreen), ST(WeaveProfileScreen) · Kinds: Detail

```kotlin
@Composable public fun WeaveDetailScreen(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {}, hero: (@Composable () -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}, menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null, bottomBar: (@Composable () -> Unit)? = null, skeleton: @Composable () -> Unit = {}, content: LazyListScope.() -> Unit)
@Composable public fun <T> WeaveProfileScreen(name: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, header: @Composable () -> Unit, tabs: List<T> = emptyList(), selectedTab: T? = null, onTabSelect: (T) -> Unit = {}, tab: (T) -> WeaveTab = { WeaveTab(it.toString()) }, status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {}, actions: @Composable RowScope.() -> Unit = {}, page: @Composable (T) -> Unit)
```
Detail: top bar whose title fades in once the hero scrolls under (uses `scrollBehavior` + hero bounds), overflow `menu`, content as lazy sections with `sectionGap`, sticky `bottomBar` (`WeaveBottomActionBar`), reading width capped on Medium+. Profile: hero header (cover, avatar, stats, follow/message actions passed in `header`), sticky tab row (`WeaveTabPager`) pinned under the top bar, tab pages. Recipes: an item detail (record with meta, detail group, markdown notes, delete dialog) and a person profile (posts/likes tabs). Unlocks: detail page with hero header, profile (header, edit photo), stats.

### W4-04 · Form screen and wizard screen
**Wave 4 · M** · Depends on: W2-07, W1-15 (full-screen sheet), W1-14, W3-05
**Owns:** ST(WeaveFormScreen), ST(WeaveWizardScreen) · Kinds: Form

```kotlin
@Composable public fun WeaveFormScreen(visible: Boolean, title: String, form: WeaveFormState, onSave: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier, saveText: String = "Save", saving: Boolean = false, dirty: Boolean = false, discardTitle: String = "Discard changes?", content: @Composable ColumnScope.() -> Unit)
@Composable public fun WeaveWizardScreen(title: String, state: WeaveWizardState, steps: List<String>, onFinish: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier, nextEnabled: Boolean = true, nextLoading: Boolean = false, onNext: () -> Boolean = { true }, content: @Composable (step: Int) -> Unit)
```
FormScreen: `WeaveFullScreenSheet` (X close, one verb action) + `WeaveForm`; Save runs `form.validateAll()` first and only calls `onSave` when valid; closing with `dirty` asks `WeaveDialog(danger)` "Discard changes?"; `saving` shows the action loading and blocks dismissal. WizardScreen: full-screen `WeaveWizard` with a top bar (close asks to discard after step 0). Recipes: "New task" form (text, dropdown → option sheet, date picker with quick picks, recurrence, conditional reminder section) and a 3-step "Create account" wizard. Unlocks: form layout + validation, multi-step wizard, discard prompt.

### W4-05 · Settings, about and changelog screens
**Wave 4 · M** · Depends on: W1-12, W1-11, W2-35, W1-14, W2-15
**Owns:** ST(WeaveSettingsScreen), ST(WeaveAboutScreen), ST(WeaveChangelogScreen) · Kinds: Settings

```kotlin
@Composable public fun WeaveSettingsScreen(title: String = "Settings", modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, query: String? = null, onQueryChange: ((String) -> Unit)? = null, content: LazyListScope.() -> Unit)
@Immutable public data class WeaveLicense(val name: String, val license: String, val url: String? = null)
@Composable public fun WeaveAboutScreen(appName: String, version: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, icon: (@Composable () -> Unit)? = null, links: List<Pair<String, () -> Unit>> = emptyList(), licenses: List<WeaveLicense> = emptyList(), onCopyVersion: (() -> Unit)? = null, footer: String? = null)
@Immutable public data class WeaveRelease(val version: String, val date: LocalDate, val highlights: List<String>, val markdown: String? = null)
@Composable public fun WeaveChangelogScreen(releases: List<WeaveRelease>, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, current: String? = null, onUpdate: (() -> Unit)? = null)
```
Settings: top bar (optional search filtering by section/row titles — rows provide titles through `weaveSection` + `WeaveListRow`), lazy sections; recipe shows account, appearance (`WeaveThemeModePicker`), notifications with dependent rows, data (`WeaveConnectionRow`s, import/export entry), danger zone (delete account dialog with typed confirmation). About: icon, name, version (long-press/tap copies, confirm haptic), links rows, licences in a `WeaveOptionSheet`-style list (rows open the URL). Changelog: "What's new" list of releases with highlights bullets, current version badge, "Update available" banner when `onUpdate`. Unlocks: settings list patterns, preferences, theme switcher, about/version/licences, what's-new/changelog, update-available.

### W4-06 · Search screen
**Wave 4 · M** · Depends on: W3-07, W2-24, W1-36, W2-01
**Owns:** ST(WeaveSearchScreen) · Kind: Search

```kotlin
@Composable public fun <S, T : Any> WeaveSearchScreen(
    query: String, onQueryChange: (String) -> Unit, onSearch: (String) -> Unit, modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    suggestions: List<WeaveSuggestion> = emptyList(), onSuggestion: (WeaveSuggestion) -> Unit = {}, onRemoveRecent: ((WeaveSuggestion) -> Unit)? = null, onClearRecents: (() -> Unit)? = null,
    scopes: List<S> = emptyList(), scope: S? = null, onScopeChange: (S) -> Unit = {}, scopeLabel: (S) -> String = { it.toString() },
    results: List<T> = emptyList(), resultKey: (T) -> Any = { it }, status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {},
    loadState: WeaveLoadState = WeaveLoadState.Idle, onLoadMore: () -> Unit = {},
    noResultsTitle: String = "No results", noResultsMessage: String? = "Try different words or fewer filters.",
    result: @Composable LazyItemScope.(T) -> Unit,
)
```
States: empty query → recents + suggestions; typing → live suggestions; submitted → scopes + results (highlighted via `WeaveHighlightedText` in recipe rows) / skeleton / no results (with "Clear filters" when relevant) / error. Recipe: universal search over tasks, notes, people. Unlocks: search page (recents, scopes, no-results), result highlighting.

### W4-07 · Onboarding flow, launch screen, permission screen
**Wave 4 · M** · Depends on: W1-33 (onboarding page), W1-32 (carousel, page dots), W2-01
**Owns:** ST(WeaveOnboardingFlow), ST(WeaveLaunchScreen), ST(WeavePermissionScreen) · Kind: Entry

```kotlin
@Immutable public data class WeaveOnboardingStep(val title: String, val bullets: List<WeaveBullet> = emptyList(), val illustration: (@Composable () -> Unit)? = null, val message: String? = null)
@Composable public fun WeaveOnboardingFlow(steps: List<WeaveOnboardingStep>, onFinish: () -> Unit, modifier: Modifier = Modifier, onSkip: (() -> Unit)? = onFinish, finishText: String = "Get started", nextText: String = "Next")
@Composable public fun WeaveLaunchScreen(ready: Boolean, modifier: Modifier = Modifier, brand: @Composable () -> Unit, content: @Composable () -> Unit)
public enum class WeavePermissionState { NotAsked, Denied, DeniedForever, Granted }
@Composable public fun WeavePermissionScreen(title: String, message: String, state: WeavePermissionState, onRequest: () -> Unit, onOpenSettings: () -> Unit, onSkip: (() -> Unit)?, modifier: Modifier = Modifier, icon: ImageVector = Weave.icons.bell, bullets: List<WeaveBullet> = emptyList(), allowText: String = "Allow", skipText: String = "Not now")
```
OnboardingFlow: pager of pages (swipe or Next), page dots/progress, Skip top-end, last page Finish; pages scroll at font 2.0. LaunchScreen: in-app branded hand-off — shows `brand` centred on `background` until `ready`, then `crossDissolve` to `content` (the system splash is the app's theme `windowBackground`; the doc page shows the XML to match `background`). PermissionScreen: rationale (icon, title, message, bullets) with Allow / Not now; `Denied` changes copy to a second explanation; `DeniedForever` swaps Allow for "Open settings". Recipe: 3-page onboarding + notification permission. Unlocks: splash hand-off, onboarding/walkthrough (multi-page, skip, progress), permission rationale and denied-forever templates.

### W4-08 · Auth, code verification, lock screen
**Wave 4 · L** · Depends on: W1-04 (password field), W2-07, W1-44 (code field, keypad, pin dots), W1-46, W1-01, W1-17
**Owns:** ST(WeaveAuthScreen), ST(WeaveCodeVerifyScreen), ST(WeaveLockScreen) · Kind: Entry

```kotlin
public enum class WeaveAuthMode { SignIn, SignUp, ForgotPassword, ResetSent }
@Immutable public data class WeaveAuthProvider(val key: Any, val label: String /* "Continue with Google" */, val icon: Painter? = null)
@Composable public fun WeaveAuthScreen(mode: WeaveAuthMode, onModeChange: (WeaveAuthMode) -> Unit, form: WeaveFormState, onSubmit: () -> Unit, modifier: Modifier = Modifier, title: String? = null /* null = default per mode */, brand: (@Composable () -> Unit)? = null, submitting: Boolean = false, error: String? = null, providers: List<WeaveAuthProvider> = emptyList(), onProvider: (WeaveAuthProvider) -> Unit = {}, fields: @Composable ColumnScope.(WeaveAuthMode) -> Unit, legal: (@Composable () -> Unit)? = null)
@Composable public fun WeaveCodeVerifyScreen(destination: String, code: String, onCodeChange: (String) -> Unit, onVerify: (String) -> Unit, onResend: () -> Unit, resendAvailableAt: Instant, modifier: Modifier = Modifier, length: Int = 6, verifying: Boolean = false, error: String? = null, onBack: (() -> Unit)? = null, onChangeDestination: (() -> Unit)? = null)
@Composable public fun WeaveLockScreen(title: String, modifier: Modifier = Modifier, pinLength: Int = 6, entered: Int = 0, onDigit: (Char) -> Unit = {}, onBackspace: () -> Unit = {}, onBiometric: (() -> Unit)? = null, biometricIcon: ImageVector = Weave.icons.fingerprint, error: String? = null, subtitle: String? = null, onForgot: (() -> Unit)? = null, passphrase: Boolean = false, passphraseValue: String = "", onPassphraseChange: (String) -> Unit = {}, onSubmitPassphrase: () -> Unit = {})
```
Auth: brand, title per mode ("Welcome back", "Create your account", "Reset password", "Check your email"), `fields` slot (recipe uses email + `WeavePasswordField` + `WeavePasswordStrength` on sign-up), error banner, submit (loading), provider buttons as Secondary full-width buttons with icon painters (no trademarks shipped), mode switch links, legal text; ResetSent shows a success state with "Open email app"/"Back to sign in". CodeVerify: "Enter the code sent to ana@…", `WeaveCodeField` (auto-verify on complete), `WeaveCountdownText` resend, change-destination link, error shake. Lock: centred title/subtitle, `WeavePinDots` + `WeaveKeypad` with the biometric key (app calls BiometricPrompt itself), or a passphrase `WeavePasswordField` mode (Seal), error shake, "Forgot?" link; pairs with `WeavePrivacyCover`. Unlocks: sign in/up, forgot password (template and sent state), OTP (code cells, resend timer, autofill), biometric/PIN lock screen.

### W4-09 · Status screen
**Wave 4 · S** · Depends on: W2-01, W2-15
**Owns:** ST(WeaveStatusScreen) · Kind: Status

```kotlin
public enum class WeaveStatusKind { Error, Offline, Success, Empty, Maintenance, NotFound, Forbidden, RateLimited, QuotaReached, UpdateRequired }
@Composable public fun WeaveStatusScreen(kind: WeaveStatusKind, modifier: Modifier = Modifier, title: String? = null, message: String? = null, details: String? = null, primaryText: String? = null, onPrimary: (() -> Unit)? = null, secondaryText: String? = null, onSecondary: (() -> Unit)? = null, onBack: (() -> Unit)? = null, retryAt: Instant? = null, usage: (@Composable () -> Unit)? = null)
```
`null` title, message and primary text use the English default for the kind. Full-page state with a top bar (back), centred content from `WeaveErrorState`/`WeaveSuccessState`/`WeaveEmptyState` by kind, with per-kind icons and English defaults ("You're offline" / "Showing what's saved on this device."; "Too many requests" with `WeaveCountdownText` until `retryAt`; "You've used this month's limit" with `usage` slot for a `WeaveLimitBar` and "See plans"). Recipe: gallery of every kind. Unlocks: page error with details, offline page, success page, rate-limit/quota/paywall states, maintenance, update required.

### W4-10 · Chat screen and thread screen
**Wave 4 · L** · Depends on: W3-01, W2-39, W2-12, W1-10, W2-36
**Owns:** ST(WeaveChatScreen), ST(WeaveThreadScreen) · Kind: Conversation

```kotlin
@Composable public fun WeaveChatScreen(title: String, messages: List<WeaveMessage>, composerText: TextFieldValue, onComposerTextChange: (TextFieldValue) -> Unit, onSend: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, avatar: (@Composable () -> Unit)? = null, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}, typing: List<String> = emptyList(), unreadFromKey: Any? = null, loadState: WeaveLoadState = WeaveLoadState.Idle, onLoadOlder: () -> Unit = {}, attachments: List<WeaveAttachment> = emptyList(), onAdd: (() -> Unit)? = null, onRemoveAttachment: (WeaveAttachment) -> Unit = {}, replyTo: WeaveReplyPreview? = null, onCancelReply: () -> Unit = {}, suggestions: (@Composable () -> Unit)? = null, messageMedia: (@Composable (WeaveMessage) -> Unit)? = null, messageReactions: (@Composable (WeaveMessage) -> Unit)? = null, onMessageLongClick: (WeaveMessage) -> Unit = {}, status: WeaveScreenStatus = WeaveScreenStatus.Content, empty: @Composable () -> Unit = {})
@Composable public fun <K : Any> WeaveThreadScreen(title: String, header: @Composable () -> Unit, roots: List<WeaveThreadNode<K>>, collapsed: Set<K>, onCollapsedChange: (K, Boolean) -> Unit, comment: @Composable (K, Int) -> Unit, replyText: TextFieldValue, onReplyTextChange: (TextFieldValue) -> Unit, onSendReply: () -> Unit, modifier: Modifier = Modifier, replyingTo: String? = null, onCancelReply: () -> Unit = {}, onBack: (() -> Unit)? = null, loadState: WeaveLoadState = WeaveLoadState.Idle, onLoadMore: () -> Unit = {})
```
Chat: top bar with avatar + title + subtitle (status), message list, reply preview bar above the composer, composer with IME padding; long-press message opens a context `WeaveMenu` (recipe: reply, copy, react, delete) and a reaction strip. Thread: original content (`header`, e.g. a `WeaveContentCard`) then the thread, composer pinned with "Replying to Ana ×". Recipes: two-person chat with attachments and reactions; post with nested comments and mention suggestions. Unlocks: chat thread, comments/threads, mentions.

### W4-11 · Assistant screen
**Wave 4 · L** · Depends on: W3-02, W2-39, W2-36, W2-04 (supporting pane), W2-11 (user bubble)
**Owns:** ST(WeaveAssistantScreen) · Kind: Conversation

```kotlin
@Immutable public data class WeaveAssistantExchange(val key: Any, val prompt: String, val attachments: List<WeaveAttachment> = emptyList())
@Composable public fun WeaveAssistantScreen(
    exchanges: List<WeaveAssistantExchange>, composerText: TextFieldValue, onComposerTextChange: (TextFieldValue) -> Unit, onSend: () -> Unit,
    modifier: Modifier = Modifier, title: String = "Assistant", onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {},
    busy: Boolean = false, onStop: () -> Unit = {},
    welcome: (@Composable () -> Unit)? = null, suggestions: List<String> = emptyList(), onSuggestion: (String) -> Unit = {},
    contexts: List<WeaveContextChip> = emptyList(), onRemoveContext: (WeaveContextChip) -> Unit = {},
    attachments: List<WeaveAttachment> = emptyList(), onAdd: (() -> Unit)? = null, onVoice: (() -> Unit)? = null,
    panel: (@Composable () -> Unit)? = null, panelVisible: Boolean = false, onPanelVisibleChange: (Boolean) -> Unit = {},
    turn: @Composable (WeaveAssistantExchange) -> Unit,      // usually WeaveAssistantTurn
)
```
Empty state: welcome slot + suggestion chips (Stack on Compact, Grid on Medium+) + composer; conversation: user prompts as outgoing bubbles, assistant turns full width, reading width capped, auto-follow while streaming unless the user scrolls up (jump-to-latest); `panel` (artifact/canvas/sources) as `WeaveSupportingPane` (side on Expanded, sheet otherwise). Recipe: simulated agent with thinking → steps needing approval → streamed Markdown with a table and code → sources → feedback; plus `WeaveCanvas`-style panel. Unlocks: AI assistant panel (layout, suggestions, feedback row, sources), streaming, agent steps.

### W4-12 · Feed screen and notifications screen
**Wave 4 · M** · Depends on: W2-10, W2-15, W1-25, W2-01, W1-12
**Owns:** ST(WeaveFeedScreen), ST(WeaveNotificationsScreen) · Kinds: Feed

```kotlin
@Composable public fun <T : Any> WeaveFeedScreen(title: String, items: List<T>, key: (T) -> Any, modifier: Modifier = Modifier, status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {}, refreshing: Boolean = false, onRefresh: (() -> Unit)? = null, loadState: WeaveLoadState = WeaveLoadState.Idle, onLoadMore: () -> Unit = {}, newItems: Int = 0, onShowNew: () -> Unit = {}, header: (@Composable () -> Unit)? = null, tabs: (@Composable () -> Unit)? = null, fab: WeaveFabSpec? = null, actions: @Composable RowScope.() -> Unit = {}, empty: @Composable () -> Unit = {}, skeletonItem: @Composable () -> Unit = {}, item: @Composable LazyItemScope.(T) -> Unit)
@Composable public fun <T : Any> WeaveNotificationsScreen(items: List<T>, key: (T) -> Any, time: (T) -> Instant, modifier: Modifier = Modifier, title: String = "Notifications", onBack: (() -> Unit)? = null, unreadCount: Int = 0, onMarkAllRead: (() -> Unit)? = null, filter: (@Composable () -> Unit)? = null, status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {}, loadState: WeaveLoadState = WeaveLoadState.Idle, onLoadMore: () -> Unit = {}, onDismiss: ((T) -> Unit)? = null, empty: @Composable () -> Unit = {}, item: @Composable LazyItemScope.(T) -> Unit)
```
Feed: lazy cards with `rowGap`, a single centred column capped at `readingMaxWidth` on Medium+ (no masonry), "12 new posts" pill at the top when `newItems > 0` (tap scrolls to top and calls `onShowNew`), pull to refresh, paging. Notifications: grouped by Today / This week / Earlier, unread first styling, "Mark all read" action, swipe to dismiss, filter chips slot (All / Mentions). Recipes: social feed (text, image, link posts with reactions) and a notification centre. Unlocks: feed, notification centre (inbox, unread, grouping).

### W4-13 · Dashboard screen
**Wave 4 · M** · Depends on: W2-21, W2-32 (period switcher), W1-29, W1-30, W1-42, W2-01
**Owns:** ST(WeaveDashboardScreen) · Kind: Dashboard

```kotlin
@Composable public fun WeaveDashboardScreen(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, period: (@Composable () -> Unit)? = null, status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {}, refreshing: Boolean = false, onRefresh: (() -> Unit)? = null, lastUpdated: Instant? = null, actions: @Composable RowScope.() -> Unit = {}, tiles: WeaveTileGridScope.() -> Unit, sections: LazyListScope.() -> Unit = {})
```
Period switcher under the bar, KPI tile grid (2 columns Compact, 3–4 Medium, 4–6 Expanded), then sections of charts (each chart in a card with title, description and "See all"), `WeaveSyncIndicator(Inline)` "Updated 5m ago". Loading: tile and chart skeletons. Recipes: spending dashboard (budget limit bars, donut by category, trend line vs last month) and usage analytics (requests, errors, uptime bar, gauges). Unlocks: usage analytics (dashboard layout, period picker, comparison), stats/KPI, statement/summary views, device gauges dashboard, health/status dashboard.

### W4-14 · Calendar screen
**Wave 4 · L** · Depends on: W1-23, W2-28, W2-40, W1-08, W1-03
**Owns:** ST(WeaveCalendarScreen) · Kind: Calendar

```kotlin
public enum class WeaveCalendarView { Month, Week, Day, Agenda }
@Composable public fun WeaveCalendarScreen(view: WeaveCalendarView, onViewChange: (WeaveCalendarView) -> Unit, date: LocalDate, onDateChange: (LocalDate) -> Unit, events: List<WeaveEvent>, modifier: Modifier = Modifier, title: String? = null, onEventClick: (WeaveEvent) -> Unit = {}, onCreate: ((LocalDateTime) -> Unit)? = null, onEventMove: ((WeaveEvent, LocalDateTime) -> Unit)? = null, views: List<WeaveCalendarView> = WeaveCalendarView.entries, status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {})
```
Top bar: month title (tap → month/year picker), Today button, view switch (segmented or menu on Compact). Month: `WeaveCalendarMonth(showHeader = false, dayContent = event dots)` with the selected day's agenda under it (Compact) or beside it (Expanded). Week: `WeaveTimeGrid` showing 7 day columns on Medium+ and 3 on Compact, with a pager for next/previous. Day: one column + `WeaveWeekStrip`. Agenda: `WeaveAgendaList`. FAB "New event" calls `onCreate` with the selected slot. Transitions between views use `fadeThrough`; paging uses `sharedAxis(X)`. Recipe: personal calendar with recurring events, drag to move. Unlocks: calendar month/day/week/agenda, scheduling.

### W4-15 · Board screen
**Wave 4 · S** · Depends on: W2-37, W1-10, W2-08
**Owns:** ST(WeaveBoardScreen) · Kind: Board

```kotlin
@Composable public fun <C : Any, K : Any> WeaveBoardScreen(title: String, columns: List<WeaveBoardColumn<C, K>>, onMove: (K, C, C, Int) -> Unit, itemLabel: (K) -> String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, filters: (@Composable () -> Unit)? = null, onAdd: ((C) -> Unit)? = null, onItemClick: (K) -> Unit = {}, status: WeaveScreenStatus = WeaveScreenStatus.Content, onRetry: () -> Unit = {}, actions: @Composable RowScope.() -> Unit = {}, item: @Composable (K) -> Unit)
```
Top bar + filter summary + full-height board; empty columns show "No cards" placeholders accepting drops. Recipe: project board (To do / Doing / Review / Done with a WIP limit). Unlocks: kanban board.

### W4-16 · Card session screen and question screen
**Wave 4 · M** · Depends on: W2-30, W2-31, W1-41, W2-09, W2-01
**Owns:** ST(WeaveCardSessionScreen), ST(WeaveQuestionScreen) · Kind: Session

```kotlin
@Composable public fun <T> WeaveCardSessionScreen(items: List<T>, deck: WeaveSwipeDeckState, outcomes: List<WeaveSwipeOutcome>, onSwiped: (T, WeaveSwipeDirection) -> Unit, modifier: Modifier = Modifier, title: String? = null, onClose: () -> Unit = {}, grades: List<WeaveGrade> = emptyList(), onGrade: ((T, WeaveGrade) -> Unit)? = null, revealToGrade: Boolean = true, progressStates: List<WeaveStepState>? = null, summary: @Composable () -> Unit, card: @Composable (item: T, revealed: Boolean) -> Unit)
@Composable public fun <T> WeaveQuestionScreen(question: String, options: List<T>, label: (T) -> String, state: (T) -> WeaveChoiceState, onSelect: (T) -> Unit, onSubmit: () -> Unit, onContinue: () -> Unit, modifier: Modifier = Modifier, index: Int, total: Int, answered: Boolean = false, correct: Boolean? = null, multi: Boolean = false, explanation: String? = null, media: (@Composable () -> Unit)? = null, onClose: () -> Unit = {}, progressStates: List<WeaveStepState>? = null)
```
CardSession: close button + `WeaveSegmentedProgress` top bar; card area (flip to reveal when `revealToGrade`), grade bar appears after reveal (or swipe outcomes when no grades); finishing shows `summary` (recipe: `WeaveSuccessState` with counts, `WeaveStreak`, "Review mistakes"). QuestionScreen: progress, question (`title`), optional media, `WeaveChoiceList`, "Check" button → `WeaveAnswerFeedback` panel → Continue. Recipes: flashcard review with spaced-repetition grades; triage of inbox items (swipe archive/keep, Northstar review); 5-question quiz with score summary; a survey (no correctness). Unlocks: flashcards, quizzes, spaced-repetition session (grades, progress, summary), learning progress.

### W4-17 · Timer screen and plan picker screen
**Wave 4 · M** · Depends on: W2-29, W2-09, W1-41, W2-02
**Owns:** ST(WeaveTimerScreen), ST(WeavePlanPickerScreen) · Kinds: Utility

```kotlin
@Composable public fun WeaveTimerScreen(remaining: Duration, total: Duration, state: WeaveTimerState, onStart: () -> Unit, onPause: () -> Unit, onReset: () -> Unit, modifier: Modifier = Modifier, label: String? = null, modes: List<String> = emptyList(), mode: String? = null, onModeChange: (String) -> Unit = {}, sessions: Int = 0, completedSessions: Int = 0, onSkip: (() -> Unit)? = null, task: (@Composable () -> Unit)? = null, history: (@Composable () -> Unit)? = null, onBack: (() -> Unit)? = null)
@Immutable public data class WeavePlan(val key: Any, val name: String, val price: String, val period: String? = null, val features: List<String>, val badge: String? = null, val note: String? = null)
@Composable public fun WeavePlanPickerScreen(plans: List<WeavePlan>, selected: Any?, onSelect: (WeavePlan) -> Unit, onContinue: () -> Unit, modifier: Modifier = Modifier, title: String = "Choose a plan", subtitle: String? = null, hero: (@Composable () -> Unit)? = null, billingCycles: List<String> = emptyList(), billingCycle: String? = null, onBillingCycleChange: (String) -> Unit = {}, continueText: String = "Continue", loading: Boolean = false, onRestore: (() -> Unit)? = null, legal: String? = null, onClose: (() -> Unit)? = null)
```
Timer: mode segmented (Focus / Short break / Long break), large `WeaveCountdown`, current task slot, today's sessions history slot; keeps screen on while running (`View.keepScreenOn` via a modifier inside the template). PlanPicker: hero, billing cycle segmented (Monthly / Yearly "Save 20%"), `WeaveOptionCard` per plan (side by side on Medium+), sticky continue bar with price summary, restore purchases link, legal caption. Price strings are passed in (the app formats store prices). Recipes: pomodoro; paywall with 3 plans. Unlocks: timers/pomodoro, paywall/plan choice.

### W4-18 · Transfer screen
**Wave 4 · M** · Depends on: W2-16, W1-18, W2-01, W2-14
**Owns:** ST(WeaveTransferScreen) · Kind: Utility

```kotlin
public enum class WeaveTransferPhase { Choose, Review, Running, Done, Failed }
@Composable public fun WeaveTransferScreen(phase: WeaveTransferPhase, title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, choose: @Composable () -> Unit, review: (@Composable () -> Unit)? = null, progress: Float? = null, progressLabel: String? = null, items: (@Composable () -> Unit)? = null, onStart: () -> Unit = {}, startText: String = "Start", onCancel: (() -> Unit)? = null, summary: (@Composable () -> Unit)? = null, onDone: () -> Unit = {}, error: String? = null, onRetry: () -> Unit = {})
```
Choose (drop zone / format options) → Review (what will happen: counts, conflicts) → Running (progress bar with label, per-item `WeaveJobRow`s or `WeaveFileRow`s, cancel) → Done (`WeaveSuccessState` with summary: "Imported 248 items, 3 skipped" + details) or Failed (`WeaveErrorState` with retry). Back during Running asks to cancel. Recipes: import CSV; export backup. Unlocks: data import/export (flow, progress, summary).

---

## Wave 5 — Example flows, docs, coverage

### Flow package rules (W5-01 … W5-04)

A flow is a runnable multi-screen journey in the catalog's Flows tab, built only from templates and components, with in-memory fake state (a small `ViewModel`-free state holder in the flow file). Each flow:

- lives in `CAT/flows/<FlowName>.kt` with its fake data in `CAT/flows/fake/<FlowName>Data.kt`;
- has a UI test `catalog/src/test/kotlin/com/muthukumar/weave/catalog/flows/<FlowName>Test.kt` that walks the whole journey with semantics actions (no sleeps), runs `assertWeaveA11y()` on every screen, and records one snapshot per screen at Phone (and Tablet where the flow says so) under `catalog/src/test/snapshots/<FlowName>/`;
- has a doc page `docs/patterns/flows/<FlowName>.md`: the journey as numbered steps, each step naming the template/components used and linking the recipe.

Shared-file request per flow: `FLOW(<Title>, <FlowName>)`. Verify: `./gradlew :catalog:compileDebugKotlin :catalog:testDebugUnitTest --tests '*<FlowName>Test' :catalog:recordRoborazziDebug --tests '*<FlowName>Test'` then look at every image.

### W5-01 · Flows F1–F3
**Wave 5 · L** · Depends on: all of Wave 4
**Owns:** flow file sets for `RecordsCrudFlow`, `EntryFlow`, `AdaptiveShellFlow`
- **F1 Records CRUD:** `WeaveAppShell` → `WeaveListScreen` (search, filter sheet, sort, sticky sections) → `WeaveDetailScreen` → edit with `WeaveFormScreen` (validation error then fix) → delete with confirm dialog → snackbar Undo restores → long-press selection → archive 3 items with `WeaveSelectionBar` → undo countdown.
- **F2 Entry:** `WeaveLaunchScreen` → `WeaveOnboardingFlow` (skip on page 2 tested, finish tested) → `WeaveAuthScreen` sign-up with strength meter → `WeaveCodeVerifyScreen` (wrong code shake, resend after countdown) → `WeavePermissionScreen` (deny, then denied-forever) → shell.
- **F3 Adaptive shell:** the F1 app at Phone, Foldable and Tablet: bar → rail → permanent drawer + `WeaveListDetailScreen`; selection survives resize (test changes `WeaveTestWidth` mid-test). Tablet snapshots required.

### W5-02 · Flows F4–F6
**Wave 5 · L** · Depends on: all of Wave 4
**Owns:** flow file sets for `ConversationFlow`, `AssistantFlow`, `FeedThreadFlow`
- **F4 Conversation:** chat list (`WeaveListScreen` with `WeaveNotificationRow`-style unread rows) → `WeaveChatScreen`: send, attach a photo (progress → sent), reply to a message, react, scroll up and jump to latest, failed message retry.
- **F5 Assistant:** `WeaveAssistantScreen` empty state → tap a suggestion → thinking → steps where one needs approval (approve) → streamed Markdown answer with a table and a code block → sources → thumbs down → regenerate; open the side panel at Tablet width.
- **F6 Feed and thread:** `WeaveFeedScreen` → like (toggle) → open thread (`WeaveThreadScreen`) → reply with an `@mention` from composer suggestions → open author `WeaveProfileScreen` → Follow toggle → back.

### W5-03 · Flows F7–F9
**Wave 5 · L** · Depends on: all of Wave 4
**Owns:** flow file sets for `PlannerFlow`, `MoneyFlow`, `StudyFlow`
- **F7 Planner:** list of `WeaveCheckRow`s with subtasks → complete one (strike animation) → add with `WeaveAddRow` → set due date with quick pick → set recurrence "Every 2 weeks on Mon" → `WeaveCalendarScreen` week view shows it → drag to another day → `WeaveBoardScreen` move across columns → pomodoro `WeaveTimerScreen` on a task.
- **F8 Money:** `WeaveDatedListScreen` of transactions with day totals and a period summary → switch period → filter by category facets → add expense with `WeaveAmountField(Hero)` → budget `WeaveLimitBar` goes over limit → `WeaveDashboardScreen` with donut and trend → transaction detail with totals row.
- **F9 Study:** deck list → `WeaveCardSessionScreen` (flip, grade 10 cards, one swipe-mode deck) → summary with `WeaveStreak` milestone → `WeaveQuestionScreen` quiz with feedback → learning path `WeaveTimeline` with locked/current/done → `WeaveLevelMeter`.

### W5-04 · Flows F10–F12
**Wave 5 · L** · Depends on: all of Wave 4
**Owns:** flow file sets for `SettingsSafetyFlow`, `OfflineSyncFlow`, `FilesMediaFlow`
- **F10 Settings and safety:** `WeaveSettingsScreen` search → theme mode with reveal → secret value reveal → auto-hide → copy → app to background shows `WeavePrivacyCover` → `WeaveLockScreen` PIN (wrong then right) → `WeaveAboutScreen` licences → `WeaveChangelogScreen`.
- **F11 Offline and sync:** list with `WeaveSyncIndicator` synced → go offline (banner + stale "Updated 12m ago") → make an edit (pending 1) → sync fails (`WeaveJobRow` failed, retry) → synced; empty cache offline shows `WeaveStatusScreen(Offline)`; rate-limited shows `RateLimited` with countdown.
- **F12 Files and media:** `WeaveTransferScreen` import (drop zone pick → review → progress → done with 3 skipped) → `WeaveMediaGrid` multi-select with drag-select → `WeaveMediaViewer` zoom/pan/swipe-dismiss → document pages in Scroll mode → crop an avatar with `WeaveImageCropper`.

### W5-05 · Pattern documentation and agent guide
**Wave 5 · M** · Depends on: Wave 4 (reads templates and recipes)
**Owns:** `docs/patterns/README.md`, `docs/patterns/<pattern>.md` for every pattern in Part 1 §1.4 (file names: kebab-case of the pattern name), `docs/patterns/notifications.md`, `docs/using-weave.md`, `docs/choosing.md` (new: choosing an overlay, transition, list type, selection control, input for a value type, feedback for a message type — tables)
**Do:** write each pattern page (when, anatomy, Weave pieces, do/don't, recipe and flow links). Rewrite `docs/using-weave.md` for app-building agents: install, theme, the rule "never build UI that Weave has; search `docs/index.md` by keyword first; start screens from a template recipe; if nothing fits, compose from components, never from Material or raw modifiers; if a needed piece is missing, report it to the Weave owner instead of inventing it". `notifications.md`: notification channels, small icon rules (single-colour, 24dp, Lucide-derived), colour from theme `accent`, copy voice; this is guidance only.
**Accept:** [ ] every component and template is linked from at least one pattern or choosing table (doc test in W5-07 checks); [ ] no code samples use non-public APIs (compile-check: samples are copied into `catalog/src/test/kotlin/com/muthukumar/weave/catalog/docs/DocSamplesTest.kt`, owned here, which must compile).
**Verify:** `./gradlew :catalog:testDebugUnitTest --tests '*DocSamplesTest'`.

### W5-06 · Legacy cleanup, stale docs, migration guide
**Wave 5 · M** · Depends on: W5-01…W5-04 merged
**Owns:** `docs/migration-0.2.md` (final edit pass: group by component, add before/after code for every BREAK), `AGENTS.md`, `PLAN.md`, `PROGRESS.md`, `docs/tokens.md`, `docs/recipes/README.md`, the composer shim declaration in `E/WeaveComposer.kt`, `CAT/recipes/ListRecipe.kt`, `DetailRecipe.kt`, `FormRecipe.kt`, `SettingsRecipe.kt`, `StatesRecipe.kt` (delete — superseded by template recipes), `CAT/PatternsScreen.kt`
**Shared:** `SPEC.md` corrections from the audit's stale-documentation table (exact edits listed in the report); `lint/…/MaterialDetector.kt` message fix (`WeaveTextField(secure = true)` → `WeavePasswordField`) as a LINT request.
**Do:** fix every row of the audit's stale-documentation table in files it owns; delete superseded recipes and their `Demo(…)` lines; remove the composer shim; make `docs/recipes/README.md` list template recipes and flows.
**Verify:** `./gradlew weaveCheck`.

### W5-07 · Coverage audit
**Wave 5 · M** · Depends on: W5-05, W5-06
**Owns:** `docs/coverage.md`, `architecture/src/test/kotlin/com/muthukumar/weave/architecture/CoverageDocTest.kt`
**Do:** produce the final coverage matrix (Part 7 format) from the code, not from this spec: for each archetype list the components/templates/recipes/flows that cover it. The test parses `docs/coverage.md` and fails if any named symbol is missing from `docs/components.json`, if any archetype is not `Covered` or `Out of scope (owner decision)`, or if any public component/template is not referenced by `docs/coverage.md` or `docs/patterns/**`.
**Verify:** `./gradlew :architecture:test --tests '*CoverageDocTest'`, then `./gradlew weaveCheck`.

---

# Part 5 — Wave plan

## 5.1 Waves

| Wave | Packages | Count | Parallel? | Recommended max workers | Gate to start |
|---|---|---|---|---|---|
| 0 | P0-01 → P0-13 | 13 | **No** (strict order) | 1 | owner approves Part 0 defaults |
| 1 | W1-01 … W1-49 (no W1-31, W1-43) | 47 | Yes | **6** | tag `phase0-frozen` |
| 1Z | W1-Z | 1 | No | 1 | all Wave 1 merged |
| 2 | W2-01 … W2-40 | 40 | Yes | **6** | tag `wave1-done` |
| 3 | W3-01 … W3-07 | 7 | Yes | **4** | tag `wave2-done` |
| 4 | W4-01 … W4-18 | 18 | Yes | **5** | tag `wave3-done` |
| 5a | W5-01 … W5-05 | 5 | Yes | **4** | tag `wave4-done` |
| 5b | W5-06, then W5-07 | 2 | No | 1 | 5a merged |

Total: **133 packages**. At one Sonnet session each (S/M packages often finish early), with 6 workers and review turnaround, expect roughly: Phase 0 ≈ 13 sequential sessions; Wave 1 ≈ 8 rounds; Wave 2 ≈ 7 rounds; Waves 3–5 ≈ 6 rounds.

Why 6 at most: every package adds catalog registry lines and regenerated API/docs that Opus must apply and verify one merge at a time; above six, reviews queue and workers idle. Wave 3 has only seven packages with deep dependencies, so four is enough.

## 5.2 Dependency graph (waves and the main edges)

```mermaid
flowchart TD
  P0[Phase 0: P0-01 split → 02 scaffold → 03 testing → 04 colour → 05 tokens → 06 window → 07 motion → 08 icons → 09 Layer 0 → 10 field+overlay → 11 state/format/badge → 12 reorder/DnD → 13 chart core]
  P0 --> W1[Wave 1: 47 redesigns + new atoms]
  W1 --> W1Z[W1-Z remove shims]
  W1Z --> W2[Wave 2: 40 building blocks]
  W2 --> W3[Wave 3: 7 composites]
  W3 --> W4[Wave 4: 18 templates]
  W4 --> W5a[Wave 5a: flows F1–F12, pattern docs]
  W5a --> W5b[W5-06 cleanup → W5-07 coverage]

  subgraph keyedges[Main cross-wave edges]
    W1_11[W1-11 ListRow] --> W2_05[W2-05 CheckRow]
    W1_23[W1-23 Calendar] --> W2_26[W2-26 RangePicker]
    W1_23 --> W2_28[W2-28 TimeGrid]
    W2_28 --> W3_06[W3-06 TimeSlotPicker]
    W1_28[W1-28 CodeBlock+Syntax] --> W2_33[W2-33 Markdown]
    W1_28 --> W2_34[W2-34 Diff/Log]
    W2_33 --> W3_02[W3-02 AssistantTurn]
    W2_33 --> W3_03[W3-03 MarkdownEditor]
    W2_14[W2-14 StepList] --> W3_02
    W2_36[W2-36 AI parts] --> W3_02
    W2_11[W2-11 Bubbles] --> W3_01[W3-01 MessageList]
    W2_23[W2-23 Facets] --> W3_04[W3-04 FilterSheet]
    W2_02[W2-02 BottomActionBar] --> W3_04
    W2_02 --> W3_05[W3-05 Wizard]
    W1_41[W1-41 StepIndicator] --> W3_05
    W2_24[W2-24 Suggestions] --> W3_07[W3-07 SearchBar]
    W3_01 --> W4_10[W4-10 Chat]
    W3_02 --> W4_11[W4-11 Assistant]
    W3_07 --> W4_06[W4-06 Search]
    W3_04 --> W4_02[W4-02 List]
    W3_05 --> W4_04[W4-04 Form/Wizard]
    W2_04[W2-04 ListDetail] --> W4_01[W4-01 Shell]
  end
```

## 5.3 Dispatch order inside a wave

Within a parallel wave there are no code dependencies, but dispatching the most-depended-on packages first shortens the next wave's wait for review.

- **Wave 1 first batch (6):** W1-01, W1-04, W1-08, W1-11, W1-23, W1-28. Then W1-02, W1-06, W1-07, W1-09, W1-12, W1-16; then W1-18, W1-19, W1-35, W1-36, W1-41, W1-33; then the rest in ID order.
- **Wave 2 first batch:** W2-02, W2-11, W2-14, W2-23, W2-24, W2-33. Then W2-28, W2-36, W2-04, W2-01, W2-07, W2-08; then the rest.
- **Wave 3:** W3-02, W3-01, W3-04, W3-05 first; then W3-03, W3-06, W3-07.
- **Wave 4:** W4-01, W4-02, W4-04, W4-09, W4-08 first (most flows use them); then the rest.

---

# Part 6 — Orchestrator playbook (Opus)

## 6.1 Your role

You plan, dispatch, review and integrate. You **never write component, template, recipe, flow or test code**, and you never fix a worker's code. Your only edits to the repository are:

- shared files: `tokens/*.tokens.json`, `CAT/CatalogEntries.kt`, `CAT/TemplateEntries.kt`, `CAT/FlowEntries.kt`, `CAT/PatternsScreen.kt` `Demo(…)` lines, `docs/recipes/README.md` rows, `SPEC.md`, `docs/migration-0.2.md` (until W5-06 takes it), lint `REPLACEMENTS` entries, release version files;
- generated files you regenerate: `<module>/api/*.api`, `docs/components.md`, `docs/components.json`, `docs/index.md`;
- merges and tags.

Weave has no barrel or index exports: a public declaration in the module package is exported automatically. The ".api" dumps and generated docs play that role and you regenerate them.

Program bookkeeping lives **outside the repo** in `../weave-program/`: `STATUS.md` (the board), `owned/<ID>.txt` (one path or glob per line, copied from the package's Owns list with SF/ST expanded), `briefs/<ID>.md`, `reviews/<ID>-<round>.md`.

## 6.2 Setup (once)

```bash
cd weave
git checkout -b weave-0.2 b07ad0f
mkdir -p reports && git commit --allow-empty -m "program: start weave 0.2"
printf '# Migrating to Weave 0.2\n\n' > docs/migration-0.2.md && git add docs/migration-0.2.md && git commit -m "program: migration guide stub"
mkdir -p ../weave-program/{owned,briefs,reviews} ../wt
```

`STATUS.md` columns: ID · Title · Wave · Size · State (`queued`, `dispatched`, `in review r1/r2/r3`, `merged`, `blocked`) · Branch · Last note.

## 6.3 Git strategy: one branch and worktree per package

```bash
# dispatch
git -C weave worktree add ../wt/<ID> -b pkg/<ID> weave-0.2
# the worker works only in ../wt/<ID> and commits on pkg/<ID>

# review
git -C weave diff --stat weave-0.2...pkg/<ID>
check_owned() {   # usage: check_owned <ID>; prints every changed path the package does not own
  local id=$1 bad=0 f p ok
  mapfile -t pats < ../weave-program/owned/$id.txt     # exact paths or globs, e.g. components/src/test/snapshots/WeaveCheckRow/*
  pats+=("reports/$id.md")
  while read -r f; do
    ok=0; for p in "${pats[@]}"; do [[ $f == $p ]] && { ok=1; break; }; done   # unquoted $p = glob match
    [[ $ok == 1 ]] || { echo "NOT OWNED: $f"; bad=1; }
  done < <(git -C weave diff --name-only weave-0.2...pkg/$id)
  return $bad
}
check_owned <ID>

# integrate (after approval)
cd weave && git checkout weave-0.2 && git merge --no-ff pkg/<ID> -m "merge <ID>: <title>"
# then shared-file commit, then regenerate (6.7), then integration verify (6.9)
git worktree remove ../wt/<ID> && git branch -d pkg/<ID>
```

Rules:
- Branch from the current `weave-0.2` tip at dispatch time. Never rebase a worker's branch yourself; if `weave-0.2` moved and the package needs newer code (it shouldn't inside a wave), ask the worker to `git merge weave-0.2` on its branch.
- Because owned files are disjoint within a wave, merges cannot conflict except in generated files — never hand-merge those; take `weave-0.2`'s side and regenerate.
- Merge one package at a time; finish its shared-file commit and integration verify before the next merge.
- Tag at each gate: `phase0-frozen`, `wave1-done`, `wave2-done`, `wave3-done`, `wave4-done`, `v0.2.0-rc`.

## 6.4 Worker brief (send exactly this, filled in)

```markdown
You are a Sonnet worker implementing ONE work package for the Weave Android design system.

## Your workspace
- Repository worktree: `../wt/<ID>` (already on branch `pkg/<ID>`, based on `weave-0.2` at <sha>).
- Commit only on this branch. Do not push. Do not touch any other worktree or branch.

## What you have
1. The conventions sheet (below). Follow it exactly.
2. The frozen contracts (below). You may use them; you may never change them.
3. Your package (below). Implement all of it and nothing else.

## Rules that matter most
- Edit/create ONLY the files listed under "Owns" (SF/ST expand per C2) plus `reports/<ID>.md`.
- Anything you need in a shared file goes into your done report as a shared-file request. Opus applies it.
- No literals, no banned APIs, no new dependencies (C6, C16).
- If a contract is wrong or missing, or you need something outside your files: STOP and report (C15).
- Look at every snapshot you record.
- Finish with the done report (C17), saved as `reports/<ID>.md` and pasted as your final message.

## Existing code you may read
Everything in the repository. Start by reading the files your package redesigns (if any), `F/WeaveSurface.kt`, `F/WeaveAction.kt`, one comparable existing component and its test, and `CAT/demos/` for one demo.

---
<Part 2 — Conventions sheet, verbatim>
---
<Part 3 §3.1 F-contracts and §3.2 C-contracts, verbatim>
---
<Published APIs of the packages listed in "Depends on" that are from earlier waves: paste their "API" blocks verbatim from Part 4>
---
<The package section, verbatim>
```

Keep briefs in `../weave-program/briefs/<ID>.md`.

## 6.5 Review checklist (every package, every round)

Open the done report first, then check in this order. Record each item as pass/fail with evidence in `reviews/<ID>-<round>.md`.

1. **Status.** DONE, PARTIAL or BLOCKED. BLOCKED → go to 6.8.
2. **Ownership.** Run the 6.3 check. Any unowned path is an automatic reject.
3. **Spec conformance.** Public API matches the package spec character for character: names, parameter order, types, defaults, nullability, models. Every component in the package exists. No extra public API without a reported deviation you accept.
4. **Contracts.** No frozen contract altered (diff the foundation and earlier packages' files: they must be untouched).
5. **Conventions.** KDoc complete with keywords and annotation; naming; parameter order; slots; selection by value; java.time; state hoisting; previews present.
6. **Tokens only.** `git diff weave-0.2...pkg/<ID> | grep -nE '[0-9]+(\.[0-9]+)?\.(dp|sp)\b|Color\(0x|alpha *= *0\.|tween\(|spring\(|\b[0-9]{3,}L?\b'` — every hit must be justified token arithmetic or an allowed literal (C6).
7. **States.** Every state in the spec is implemented, in the preview set and in the demo. Compare the demo's sections to the package's Catalog list.
8. **Accessibility.** Tests assert the semantics the spec lists; `assertWeaveA11y` runs on every demo state; headings, live regions, custom actions as specified; font 2.0 snapshot exists.
9. **Motion.** Only `Weave.motion` members; animated values read in draw/layout (look for `.value` reads in composition); reduce-motion test present.
10. **Visual review.** Open the recorded snapshots (all themes, both modes, font 2.0, widths). Check against the identity rules: one border line, correct grounds, tone text contrast, spacing on the 4dp grid, no clipping, Tide's square pills where `pill` is used and circles where `round` is used, Northstar hairlines, Quill tonal steps. Note anything off with the file name.
11. **Catalog coverage.** Demo shows every variant, size and state; demo test exists and passes.
12. **Verify commands.** Re-run C13 steps 1, 3, 4, 5, 6 yourself in the worktree. They must pass.
13. **Shared-file requests.** Complete and exact (CAT lines, SPEC, MIG for every BREAK, LINT where a Material equivalent exists).
14. **Unlocks.** The archetypes the package claims are really served (e.g. "two-stage swipe" actually has two stages in a test).

Verdict: **Accept** only if 1–14 all pass. Otherwise **Reject** with feedback (6.6).

## 6.6 Rejecting work and writing feedback

Send feedback to the **same worker session** (it keeps context). Never fix the code yourself. Format:

```markdown
# Review <ID> — round <n> — REJECTED

Fix these, re-run the C13 verify steps, update reports/<ID>.md, and reply with the updated done report.

1. [Spec] `WeaveCheckRow`: parameter `flag` is `WeaveTone` in the spec, you used `Color`. Change the type. (Part 4 W2-05 API)
2. [A11y] Unread dot is not described. Spec: "unread dot ... described 'Unread'". Add a state description; add an assertion in WeaveListRowTest.
3. [Tokens] WeaveCheckRow.kt:142 `24.dp` → use `Weave.size.iconLg` (24dp). 
4. [Visual] quill_dark_font2.0.png: subtitle overlaps the meta row. Meta must start below the subtitle at all font scales.

Do not change anything not listed. If you disagree with an item, say so in "Open questions" instead of changing it.
```

Rules:
- Each finding: category tag, exact location (file:line or snapshot file), what the spec requires (cite the section), what to do. One fix per item.
- Group all findings from one review into one message. Don't drip-feed.
- Round limit: **3**. After a third rejection, stop dispatching that package and ask the owner (6.8) with the three review files attached.
- A worker's reasoned disagreement in "Open questions" is resolved by you if the spec is ambiguous and the choice does not touch a frozen contract; otherwise it goes to the owner.
- Partial work: accept nothing partial. A PARTIAL package that is too big gets split: write two new package sections (IDs `<ID>a`, `<ID>b`) with disjoint owned files and tell the owner.

## 6.7 Applying shared-file requests

After merging a package, in one commit `shared(<ID>): …`:

1. **Catalog registries.** Insert imports directly above the `// weave:…-imports` marker and entries directly above the `// weave:…-entries` marker, keeping the existing order (append order = merge order). Never remove the markers. For `UNCAT`, delete both the import and entry lines.
2. **Tokens JSON** (Phase 0 only). Apply exactly the values listed; run `./gradlew -p build-logic test` and the theme codegen; if the validator fails, reject back to the package with the failing pair.
3. **SPEC.md.** Add/remove names in the tier list alphabetically; apply motion rows (P0-07) and the W5-06 corrections verbatim.
4. **migration-0.2.md.** Append the MIG bullets under a heading per component (`## WeaveTabs`), creating the heading if needed.
5. **Lint REPLACEMENTS.** Add the pair; run `./gradlew :lint:test`.
6. **PatternsScreen / recipes README.** Add or remove the exact lines requested.

Then regenerate, in a second commit `gen(<ID>)`:

```bash
./gradlew weaveDocs
./gradlew :foundation:weaveAbiUpdate :components:weaveAbiUpdate :components-extended:weaveAbiUpdate :components-data:weaveAbiUpdate :templates:weaveAbiUpdate
git add docs/components.md docs/components.json docs/index.md */api/*.api && git commit -m "gen(<ID>): api and docs"
```

Review the `.api` diff: it must contain exactly the API the package spec lists (this is your second API conformance check).

## 6.8 When to stop and ask the owner (Muthu)

Stop dispatching the affected packages and ask, with a short written summary and your recommendation, when:

1. A worker reports a frozen contract is wrong or insufficient (C15), or two packages need a contract change.
2. Anything would add a dependency, a module, a token role, an icon role, a motion member, a haptic, or change the closed motion vocabulary.
3. A package fails review three times.
4. A visual result is technically to spec but looks wrong against a theme's identity, and the fix would change the spec.
5. The spec is ambiguous in a way that changes public API.
6. `weaveCheck` stays red at a wave gate for a reason not attributable to one package.
7. A package turns out bigger than one session and must be split (tell, then proceed with your split unless the owner objects).
8. Before tagging `phase0-frozen` (confirm the Part 0 defaults) and before releasing 0.2.0.

Do **not** ask about: choosing between two spec-compliant implementations, review findings, ordering inside a wave, or anything the conventions decide.

## 6.9 Integration verify and wave gates

After every merge (on `weave-0.2`):

```bash
./gradlew :<module>:testDebugUnitTest :<module>:verifyRoborazziDebug :catalog:testDebugUnitTest --tests '*CatalogSmokeTest' :architecture:test
```

At each wave gate:

```bash
./gradlew weaveCheck
./gradlew :catalog:installRelease && adb shell am start -n com.muthukumar.weave.catalog/.CatalogActivity
```

Then walk the catalog on a device in the release build (motion is judged only in release): every new entry, light and dark, one theme per pass, plus Tablet width on an emulator for adaptive pieces. Log issues as new review rounds on the responsible packages (they reopen even if merged; fixes go on a new branch `pkg/<ID>-fix` owned by the same files). Tag the gate when clean.

## 6.10 Release

After W5-07: bump `weave.version` in `gradle.properties`, the version in `gradle/libs.versions.toml`, and `versionName` in `catalog/build.gradle.kts` to `0.2.0`; run `weaveCheck`; ask the owner (6.8 #8); tag `v0.2.0` to publish.

---

# Part 7 — Definition of done

Weave 0.2.0 is done when **all** of the following are true on the `weave-0.2` branch, checked by Opus and confirmed by the owner:

1. **Every package merged.** All 133 packages are `merged` on the status board; none `blocked`; every package has an accepted review file and a `reports/<ID>.md`.
2. **Coverage.** `docs/coverage.md` (W5-07) matches the matrix below. Every archetype is **Covered**, except the ones marked **Out of scope (owner decision)** in §0.3. `CoverageDocTest` passes.
3. **Green build.** `./gradlew weaveCheck` passes, with no `@Ignore`d tests and no suppressed Weave lint rules (`grep -R "@Ignore\|@Suppress(\"Weave" */src` returns nothing).
4. **Catalog complete.** Every public component appears in the Components tab, every template in the Templates tab and all 12 flows in the Flows tab. `CatalogSmokeTest`, every `*DemoTest`, `*RecipeTest` and flow test pass, and the catalog search finds each component by its keywords.
5. **Visual sign-off.** At the Wave 5 gate, the owner has walked the release catalog on a phone (light and dark, all three themes) and a tablet emulator, and has logged no open issues.
6. **Accessibility.** `assertWeaveA11y` runs in every demo, recipe and flow test. Every finding in the audit's accessibility list (§7, items 1–11) is fixed, with a test naming it.
7. **Contrast.** The token validator enforces the new rules, and the audit's 13 failing pairs now pass in every theme and mode.
8. **No shims.** No `@Deprecated` declarations from the program remain (W1-Z, W5-06).
9. **Docs.** `docs/components.md/json`, `docs/index.md` and the `.api` dumps are regenerated and committed. `docs/migration-0.2.md` covers every BREAK with before/after code. Every pattern, template and flow has a doc page. The stale-documentation rows from the audit are corrected, and `docs/using-weave.md` carries the agent rules.
10. **Released.** Version 0.2.0 is in all three version files, tag `v0.2.0` exists, and the CI publish job succeeded.

## 7.1 Final coverage matrix

Columns: **Archetype** (from the audit, §8) · **Before** (audit rating) · **After** · **Weave pieces** · **Packages**.

### App structure & navigation
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| App shell | Covered | Covered | `WeaveAppShell`, `WeaveScaffold`, `WeaveNavBar`, `WeaveNavRail`, `WeaveTabScreens`, `WeaveScreens` | W1-09, W1-34, W4-01 |
| Top app bar | Partial | Covered | `WeaveTopBar` (collapsing large title, scrolled-under, selection mode), `WeaveScrollBehavior` | P0-11, W1-10 |
| Bottom nav / tab bar | Covered | Covered | `WeaveNavBar` Docked + Floating, hide on scroll | W1-09 |
| Side nav / nav rail | Missing | Covered | `WeaveNavRail`, `WeaveDrawer(permanent)`, `WeaveNavDrawerItem` | W1-09, W1-27, W4-01 |
| Tabs | Partial | Covered | `WeaveTabs` (scrollable, icons, badges, disabled), `WeaveTabPager` | W1-08 |
| Segmented control | Covered | Covered | `WeaveSegmented` (icons, disabled) | W1-08 |
| Breadcrumbs | Missing | Covered | `WeaveBreadcrumbs` | W1-37 |
| Drawer | Partial | Covered | `WeaveDrawer` (edge drag, permanent), `WeaveNavDrawerItem` | W1-27 |
| Command palette | Missing | Covered | `WeaveCommandPalette`, `Modifier.weaveShortcuts` | W2-25 |
| Multi-pane / master-detail | Missing | Covered | `Weave.window`, `WeaveListDetail`, `WeaveSupportingPane`, `WeaveListDetailScreen` | P0-06, W2-04, W4-01 |
| Deep hierarchy navigation | Partial | Covered | `WeaveBreadcrumbs`, `WeaveScreens(predictiveBack)`, `WeaveSheetPages`, `WeaveTree` | W1-34, W1-37, W1-15, W1-49 |

### Entry flows
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Splash | Missing | Covered | `WeaveLaunchScreen` (in-app hand-off) + system splash guidance | W4-07 |
| Onboarding / walkthrough | Partial | Covered | `WeaveOnboardingFlow`, `WeaveOnboardingPage` (scrolls), `WeavePageDots` | W1-33, W4-07 |
| Sign in / up | Partial | Covered | `WeaveAuthScreen`, `WeavePasswordField`, `WeavePasswordStrength`, provider buttons | W1-04, W1-46, W4-08 |
| OTP | Missing | Covered | `WeaveCodeField` (autofill), `WeaveCountdownText`, `WeaveCodeVerifyScreen` | W1-44, W1-46, W4-08 |
| Forgot password | Partial | Covered | `WeaveAuthScreen(ForgotPassword, ResetSent)` | W4-08 |
| Biometric prompt | Missing | Covered | `WeaveLockScreen`, `WeaveKeypad`, `WeavePinDots`, `fingerprint`/`face` icons (BiometricPrompt call stays in the app) | P0-08, W1-44, W4-08 |
| Permission request screens | Partial | Covered | `WeavePermissionScreen` (rationale, denied, denied forever) | W4-07 |

### Data display
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Simple lists | Covered | Covered | `WeaveListRow`, `WeaveGroup`, `weaveGroup` | W1-11, W1-12 |
| Rich lists | Partial | Covered | `WeaveListRow` (long-press, meta line, 3 lines, emphasis, checkable) | W1-11 |
| Grouped lists | Partial | Covered | `LazyListScope.weaveGroup` | W1-12 |
| Sectioned lists | Partial | Covered | `LazyListScope.weaveSection` (sticky, collapsible, count) | W1-12 |
| Swipe actions | Partial | Covered | `WeaveSwipeActions` (2 per side, two-stage, a11y actions) | W1-25 |
| Reorderable lists | Partial | Covered | `WeaveReorderState` modifiers, `WeaveReorderableList` (handle, auto-scroll, sections) | P0-12, W1-26 |
| Infinite / paginated lists | Missing | Covered | `WeaveLoadState`, `LazyListScope.weaveLoadState` | P0-11, W2-01 |
| Tables / data grids | Missing | Covered | `WeaveTable` (sort, selection, sticky header/column, dense) | W1-48 |
| Cards | Covered | Covered | `WeaveCard` (selected, disabled, long-press), `WeaveThumbnailCard`, `WeaveContentCard` | W1-13, W2-10 |
| Detail page | Covered | Covered | `WeaveDetailScreen`, `WeaveHeroHeader`, `WeaveDetailGroup` (totals) | W1-34, W2-20, W4-03 |
| Key-value rows | Covered | Covered | `WeaveDetailGroup`, `WeaveDetailRow` (merged a11y) | W1-34 |
| Timeline / activity feed | Missing | Covered | `WeaveTimeline`, `weaveTimeline`, `WeaveDateHeader` | W1-36, W2-13 |
| Tree view | Missing | Covered | `WeaveTree` | W1-49 |
| Kanban board | Missing | Covered | `WeaveBoard`, `WeaveDragDropState`, `WeaveBoardScreen` | P0-12, W2-37, W4-15 |
| Calendar: month | Partial | Covered | `WeaveCalendarMonth` (header, adjacent days, ranges, day content, today ring) | W1-23 |
| Calendar: day | Missing | Covered | `WeaveTimeGrid` (1 day), `WeaveWeekStrip`, `WeaveCalendarScreen` | W2-28, W4-14 |
| Calendar: week | Missing | Covered | `WeaveTimeGrid` (3/7 days), `WeaveWeekStrip` | W2-28, W4-14 |
| Calendar: agenda | Missing | Covered | `WeaveAgendaList`, `WeaveEventRow` | W2-40, W4-14 |
| Stats / KPI tiles | Partial | Covered | `WeaveStatTile`, `WeaveTrend`, `WeaveTileGrid`, `WeaveStatRow` | W1-35, W1-32, W2-21 |
| Charts | Partial | Covered | chart core; `WeaveLineChart`, `WeaveBarChart`, `WeaveDonutChart`, `WeaveSparkline`, `WeaveHeatmap`, `WeaveStackedBar` (axes, inspection, area, grouped, negatives, empty/loading, descriptions) | P0-13, W1-29, W1-30, W1-42 |
| Progress / streaks | Partial | Covered | `WeaveStreak`, `WeaveSegmentedProgress`, `WeaveProgressBar`, `WeaveProgressRing`, `WeaveLevelMeter` | W1-18, W1-41, W2-38 |
| Badges / tags / chips | Covered | Covered | `WeaveBadge`, `WeaveBadgedBox`, `WeaveMetaChip`, `WeaveChip(onRemove)` | P0-11, W1-07, W1-19 |
| Avatars | Partial | Covered | `WeaveAvatar` (sizes, presence, edit, scaling initials) | W1-19 |
| Avatar groups | Missing | Covered | `WeaveAvatarStack` | W2-20 |
| Media gallery | Partial | Covered | `WeaveMediaGrid` (selection, drag-select), `WeaveMediaViewer` (zoom), `WeaveVideoThumb` (playback stays in the app) | W2-17, W2-18 |
| File list | Partial | Covered | `WeaveFileRow` (type, size, transfer state) | W2-16 |
| Markdown rendering | Partial | Covered | `WeaveMarkdown` (tables, quotes, images, task lists, nesting, rules, bare links, line breaks, streaming) | W2-33 |
| Code rendering | Partial | Covered | `WeaveCodeBlock` (highlighting, line numbers, wrap), `weaveHighlight` | W1-28 |
| Diff view | Missing | Covered | `WeaveDiffView` | W2-34 |

### Input
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Text field variants | Partial | Covered | `WeaveTextField` (prefix/suffix, counter, clear, read-only, success), `WeavePasswordField` | W1-04 |
| Textarea | Covered | Covered | `WeaveTextField(singleLine = false, maxLines, maxLength)` | W1-04 |
| Rich-text / Markdown editor | Missing | Covered | `WeaveMarkdownEditor` | W3-03 |
| Search with suggestions | Partial | Covered | `WeaveSearchField(onSearch)`, `WeaveSearchSuggestions`, `WeaveSearchBar` | W1-05, W2-24, W3-07 |
| Select | Covered | Covered | `WeaveDropdownField` (error, disabled, expanded) + `WeaveMenu` / `WeaveOptionSheet` | W1-21, W1-15, W1-16 |
| Combobox | Missing | Covered | `WeaveCombobox` | W2-22 |
| Multi-select | Partial | Covered | `WeaveMultiSelectSheet`, `WeaveMultiSelectField`, tri-state `WeaveCheckbox` | W1-06, W2-23 |
| Date picker | Partial | Covered | `WeaveDatePicker` (LocalDate, min/max, year jump, clear, quick picks, first day) | W1-23 |
| Time picker | Covered | Covered | `WeaveTimePicker` (unchanged) | — |
| Range picker | Missing | Covered | `WeaveDateRangePicker` (with times), `WeaveRangeSlider` | W1-22, W2-26 |
| Recurrence picker | Missing | Covered | `WeaveRecurrenceEditor`, `WeaveRecurrence`, `weaveRecurrenceSummary` | W2-27 |
| Slider | Partial | Covered | `WeaveSlider` (label, value bubble), `WeaveRangeSlider` | W1-22 |
| Stepper | Covered | Covered | `WeaveStepper` (label, enabled, announced value) | W1-22 |
| Switch / checkbox / radio | Covered | Covered | `WeaveSwitch`, `WeaveCheckbox` (indeterminate, error), `WeaveRadio`, `WeaveRadioList` (per-option disabled) | W1-06 |
| Chip / tag input | Missing | Covered | `WeaveTagField` | W2-22 |
| File upload / drag-drop | Missing | Covered | `WeaveFileDropZone` (picker + external drop), `WeaveFileRow` | W2-16 |
| Image picker / cropper | Missing | Covered | `WeaveImagePickerTile` (app launches the system picker), `WeaveImageCropper` | W2-16, W2-19 |
| Colour picker | Partial | Covered | `WeaveColorDots`, `WeaveColorPicker`, `WeaveSwatchPicker` | W1-32, W1-45 |
| Rating | Missing | Covered | `WeaveRating` | W1-38 |
| OTP input | Missing | Covered | `WeaveCodeField` | W1-44 |
| Form layout + validation | Partial | Covered | `WeaveForm`, `WeaveFormState`, `WeaveErrorSummary`, `WeaveFormScreen` | W2-07, W4-04 |
| Multi-step wizard | Missing | Covered | `WeaveWizard`, `WeaveStepIndicator`, `WeaveWizardScreen` | W1-41, W3-05, W4-04 |
| Inline edit | Covered | Covered | `WeaveInlineTextField`, `WeaveAddRow` | W1-05, W2-06 |

### Actions
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Button hierarchy | Covered | Covered | `WeaveButton` (trailing icon, Large), `WeaveToggleButton` | W1-01 |
| Icon buttons | Covered | Covered | `WeaveIconButton` (size, badge, loading), `WeaveIconToggleButton`, `WeaveIconButtonPair` | W1-02 |
| FAB | Covered | Covered | `WeaveFab` (hide on scroll), `WeaveFabMenu` | W1-03 |
| Split button | Missing | Covered | `WeaveSplitButton` | W2-03 |
| Menus | Partial | Covered | `WeaveMenu`, `WeaveMenuItem` (disabled, shortcut), `WeaveMenuSection`, `WeaveMenuDivider`, `WeaveSubmenuItem` | W1-16 |
| Context menus | Missing | Covered | `Modifier.weaveContextMenu` (long press, secondary click) | W1-16 |
| Bulk selection + action bar | Missing | Covered | `WeaveSelectionState`, `WeaveSelectionBar`, `WeaveTopBar(selection)`, `WeaveListRow(checked)` | P0-11, W1-10, W1-11, W2-02 |
| Undo | Covered | Covered | snackbar `countdown` | W1-17 |
| Drag and drop | Missing | Covered | `WeaveDragDropState` (cross-container), `WeaveFileDropZone` (external) | P0-12, W2-16, W2-37 |
| Keyboard shortcuts | Missing | Covered | `Modifier.weaveShortcuts`, `WeaveShortcutHelp`, menu shortcut hints | W1-16, W2-25 |

### Feedback & status
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Toast / snackbar | Covered | Covered | `WeaveSnackbar` (tone, icon, durations, countdown, live region) | W1-17 |
| Banner | Covered | Covered | `WeaveBanner` (live region, `*Text`) | W1-17 |
| Dialog / alert / confirmation | Covered | Covered | `WeaveDialog` (confirm loading/disabled, icon) | W1-14 |
| Bottom sheet | Partial | Covered | `WeaveSheet` (detents, non-modal, wide screens) | W1-15 |
| Popover | Missing | Covered | `WeavePopover`, `WeavePopup` | P0-10, W2-03 |
| Tooltip | Partial | Covered | `WeaveTooltip` (hover, focus), `WeaveRichTooltip` | W1-33 |
| Spinner | Covered | Covered | `WeaveSpinner` | W1-18 |
| Skeleton | Covered | Covered | `WeaveSkeleton` (hidden from screen readers) | W1-18 |
| Progress bar | Partial | Covered | `WeaveProgressBar` (indeterminate, buffer, label) | W1-18 |
| Empty states | Covered | Covered | `WeaveEmptyState` (illustration, secondary action) | W2-01 |
| Error: inline | Covered | Covered | field `error`, `WeaveBanner(Danger)`, `WeaveErrorSummary` | W1-04, W2-07 |
| Error: page | Partial | Covered | `WeaveErrorState` (details), `WeaveStatusScreen(Error/NotFound/Forbidden)` | W2-01, W4-09 |
| Error: offline | Partial | Covered | `WeaveStatusScreen(Offline)`, offline banner + `WeaveSyncIndicator` stale pattern | W2-15, W4-09 |
| Success states | Partial | Covered | `WeaveSuccessState`, `WeaveStatusScreen(Success)` | W2-01, W4-09 |
| Sync / offline indicator | Missing | Covered | `WeaveSyncIndicator` | W2-15 |
| Notification center | Missing | Covered | `WeaveNotificationRow`, `WeaveNotificationsScreen` | W2-15, W4-12 |
| Count badges | Partial | Covered | `WeaveBadgedBox` on any icon or avatar | P0-11 |

### Search & filter
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Search page | Partial | Covered | `WeaveSearchScreen`, `WeaveSearchScopes`, recents | W2-24, W4-06 |
| Filter panel / sheet | Partial | Covered | `WeaveFilterSheet`, `WeaveFilterSummary` | W2-08, W3-04 |
| Sort | Covered | Covered | `WeaveSortControl` (direction) | W2-08 |
| Faceted filters | Missing | Covered | `WeaveFacetGroup` | W2-23 |
| Saved views | Missing | Covered | `WeaveSavedViews` | W2-24 |
| Result highlighting | Partial | Covered | `WeaveHighlightedText`, `highlight` role | P0-04, W1-36 |

### Communication & AI
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Chat thread | Missing | Covered | `WeaveMessageList`, `WeaveMessageBubble`, `WeaveMessageGroup`, `WeaveJumpToLatest`, `WeaveChatScreen` | W2-11, W3-01, W4-10 |
| Message composer | Covered | Covered | `WeaveComposer` (attachments, contexts, mention suggestions) | W2-39 |
| Streaming text | Missing | Covered | `WeaveMarkdown(streaming)`, `WeaveStreamingText` | W2-33 |
| AI assistant panel | Missing | Covered | `WeaveAssistantTurn`, `WeaveSuggestionChips`, `WeaveFeedbackRow`, `WeaveSourceList`, `WeaveAssistantScreen` | W2-36, W3-02, W4-11 |
| Agent / tool-call steps | Partial | Covered | `WeaveStepList` (status, duration, nesting, approval) | W2-14 |
| Task / job queue status | Missing | Covered | `WeaveJobRow`, `WeaveStatus` | P0-11, W2-14 |
| Comments / threads | Missing | Covered | `WeaveCommentRow`, `WeaveThread`, `WeaveThreadScreen`, `WeaveLinkifiedText` (mentions) | W1-36, W2-12, W4-10 |

### Productivity
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Task / todo item | Partial | Covered | `WeaveCheckRow` | W2-05 |
| Subtasks | Missing | Covered | `WeaveCheckRow(indent)`, `WeaveTree` | W1-49, W2-05 |
| Due dates / reminders | Partial | Covered | `WeaveFormat.relativeDate`, `WeaveDatePicker` quick picks, `WeavePopover` reminder editor, `WeaveMetaChip` with `dangerText` overdue | P0-11, W1-23, W2-03 |
| Timers / pomodoro | Missing | Covered | `WeaveCountdown`, `WeaveTimerScreen` | W2-29, W4-17 |
| Scheduling | Missing | Covered | `WeaveTimeSlotPicker`, `WeaveTimeGrid` | W2-28, W3-06 |

### Learning
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Flashcards | Missing | Covered | `WeaveFlipCard`, `WeaveSwipeDeck` | W2-30 |
| Quizzes | Missing | Covered | `WeaveChoiceList`, `WeaveAnswerFeedback`, `WeaveQuestionScreen` | W2-09, W2-31, W4-16 |
| Spaced-repetition session | Missing | Covered | `WeaveGradeBar`, `WeaveSegmentedProgress`, `WeaveCardSessionScreen` | W1-41, W2-31, W4-16 |
| Learning progress | Partial | Covered | `WeaveTimeline` (locked/current/done path), `WeaveLevelMeter`, `WeaveStreak` | W2-13, W2-38 |

### Finance & data-heavy
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Transaction list | Partial | Covered | `WeaveAmountText` (sign, pending), `WeaveDateHeader(trailing)`, `WeaveDatedListScreen` | W1-35, W1-36, W4-02 |
| Currency / amount formatting | Missing | Covered | `WeaveFormat.amount`, `WeaveAmountText`, `WeaveAmountField` | P0-11, W1-35, W2-32 |
| Budget bars | Partial | Covered | `WeaveLimitBar` | W1-41 |
| Statement / summary views | Partial | Covered | `WeaveDetailGroup` totals row, `WeavePeriodSwitcher`, `WeaveStatRow` | W1-34, W2-32 |

### System & dev tooling
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Logs / terminal output | Missing | Covered | `WeaveLogView` | W2-34 |
| Health / status dashboard | Missing | Covered | `WeaveStatusDot`, `WeaveUptimeBar`, `WeaveDashboardScreen` | W1-35, W1-42, W4-13 |
| Device gauges (CPU / temp) | Partial | Covered | `WeaveGauge` (thresholds, units) | W1-42 |
| Usage analytics | Partial | Covered | `WeaveDashboardScreen`, `WeavePeriodSwitcher`, comparison series (`Dashed`) | W1-29, W2-32, W4-13 |

### Settings & account
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Settings list patterns | Covered | Covered | `WeaveSettingsScreen` | W4-05 |
| Profile | Partial | Covered | `WeaveHeroHeader`, `WeaveAvatar(onEdit)`, `WeaveProfileScreen` | W1-19, W2-20, W4-03 |
| Preferences | Covered | Covered | `WeaveSettingsScreen` recipe | W4-05 |
| Theme switcher | Partial | Covered | `WeaveThemeModePicker` | W2-35 |
| Integrations / connected accounts | Missing | Covered | `WeaveConnectionRow` | W2-15 |
| Data import / export | Missing | Covered | `WeaveTransferScreen` | W4-18 |
| About / version | Missing | Covered | `WeaveAboutScreen` (licences) | W4-05 |

### Platform & quality
| Archetype | Before | After | Weave pieces | Packages |
|---|---|---|---|---|
| Responsive: phone | Covered | Covered | `WeaveScaffold(contentWindowInsets)` adds landscape and cutout insets | W1-09 |
| Responsive: tablet | Missing | Covered | `Weave.window`, `weaveContentWidth`, panes, rail, wide sheets/dialogs, tablet snapshots | P0-03, P0-06, W1-09, W1-15, W2-04 |
| Responsive: desktop (Android desktop mode, ChromeOS) | Missing | Covered | focus ring, hover, context menu on secondary click, shortcuts, command palette, `compact` density | P0-09, W1-16, W2-25 |
| Home-screen widgets | Missing | **Out of scope (owner decision)** | Glance would add a dependency (D2) | — |
| System notifications | Missing | Covered (guidance) | `docs/patterns/notifications.md` | W5-05 |
| Desktop window chrome / menu bar / tray | Missing | **Out of scope (owner decision)** | Android only (D1) | — |
| Dark mode | Covered | Covered | two modes per theme; contrast gaps fixed | P0-04 |
| Font scaling | Partial | Covered | font 2.0 snapshots everywhere; avatar initials fixed; nav label cap documented | P0-03, W1-19, W1-09 |
| Screen readers | Partial | Covered | Layer 0 roles, a11y modifiers, `assertWeaveA11y` in every test | P0-03, P0-09, all |
| Reduced motion | Covered | Covered | `Weave.motion` + per-component reduce-motion tests | all |
| RTL / i18n | Missing | **Out of scope (owner decision)** | strings stay English (D7); new code uses start/end | — |

### Additional gaps from audit §9
| Gap | After | Weave pieces | Packages |
|---|---|---|---|
| Opacity, z-index, window size, disabled treatment tokens | Covered | `Weave.opacity`, `WeaveZ`, `Weave.window`, C5 disabled rule | P0-05, P0-06 |
| `dangerText`-style role | Covered | `*Text` roles | P0-04 |
| Trend and chart colours | Covered | `trendUp/Down`, `chartGrid/Axis` | P0-04 |
| Focus-visible / hover in Layer 0 | Covered | F-INTERACT | P0-09 |
| Overlay host that keeps content while closing | Covered | `rememberWhileOpen` | P0-10 |
| Generic popup / window primitive | Covered | `WeavePopup`, `WeaveOverlayWindow` | P0-10 |
| Status, presence and generic dot | Covered | `WeaveStatusDot`, avatar presence | W1-35, W1-19 |
| Filter summary | Covered | `WeaveFilterSummary` | W2-08 |
| Secure / secret value | Covered | `WeaveSecretValue` | W2-06 |
| Full-screen image/PDF viewer | Covered | `WeaveMediaViewer` (Pager / Scroll) | W2-18 |
| Sticky bottom action bar | Covered | `WeaveBottomActionBar` | W2-02 |
| Inline "add another" row | Covered | `WeaveAddRow` | W2-06 |
| Lock / privacy cover | Covered | `WeavePrivacyCover`, `weaveSecureWindow`, `WeaveLockScreen` | W1-47, W4-08 |
| What's new, update available, feedback flows | Covered | `WeaveChangelogScreen`, `WeaveRating` + form recipe | W1-38, W4-05 |
| Rate-limit, quota, paywall | Covered | `WeaveStatusScreen(RateLimited, QuotaReached)`, `WeavePlanPickerScreen` | W4-09, W4-17 |
| Audio recording and playback | Covered (UI) | `WeaveRecordButton`, `WeaveAudioBar`, `WeaveWaveform` | W1-40 |
| Map / location display | **Out of scope (owner decision)** | maps need a dependency (D2) | — |
| QR / barcode display and scan | Display: Covered · Scan: **Out of scope** | `WeaveQrCode` | W1-39 |
| Print / share preview | Covered | `WeaveContentCard` preview + `WeaveBottomActionBar` share recipe in F12 | W5-04 |
| Automated accessibility test | Covered | `assertWeaveA11y` | P0-03 |
| RTL, landscape, tablet, long-text screenshots | Landscape/tablet/long text: Covered · RTL: **Out of scope** | `WeaveTestWidth`, font 2.0 | P0-03 |
| `components-data` unproven | Covered | used by templates and flows | Waves 4–5 |
