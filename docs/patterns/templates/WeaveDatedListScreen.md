# WeaveDatedListScreen

A list screen grouped by day: the same list engine as `WeaveListScreen` with sticky `WeaveDateHeader`s, an optional
day total at each header and an optional summary card above the days that scrolls away under the same large root
title as `WeaveListScreen`, which collapses to the compact title in the top bar. Use it for a transaction history,
an activity log or any dated collection; the app fills every row and header slot.

Kind: Collection · Since 0.2.0.

## Slots

- `title` — the root title, shown large at the top and collapsing into the compact top bar while the summary and day headers scroll under it.
- `items` — the rows to show, already filtered and ordered by the app; contiguous rows with the same `date` form one
  day, and equal days that are not adjacent become separate sections.
- `key` — a stable unique key for a row; it is also the key in `selection`.
- `date` — the day a row belongs to; grouping runs once per change of `items`.
- `summary` — a header card above the days (balance, totals, period switcher) that scrolls with the list; null
  leaves it out.
- `dayTrailing` — the trailing slot of a day's header, given the day and its items (a day total); null leaves it out.
- `actions` — the top bar's icon actions; hidden while the top bar shows a selection (wider windows).
- `fab` — a `WeaveFabSpec` for the floating action, hidden on scroll down and during selection and returned at the
  list's ends; TalkBack can always reach it.
- `empty` — the slot shown when loaded and empty without an active query or filter; empty by default.
- `noResults` — the slot shown when a query (not blank) or a filter is active and nothing matches; empty by default.
- `skeletonItem` — the content of one of the eight loading skeleton rows; an empty slot still shows the row shimmer
  at row height.
- `item` — one row, given the item and whether it is selected. The app wires the row's looks and gestures through
  `selection` with `checked = if (selection.active) selected else null`,
  `onClick = { if (selection.active) selection.toggle(key(item)) }` and
  `onLongClick = { if (!selection.active) { selection.enter(); selection.select(key(item)) } }`.

## Selection and Back

Compact shows `WeaveSelectionBar` at the bottom and the top bar keeps its title; wider windows show the count and the
actions in the top bar. Back leaves selection first, then clears a non-blank search,
then calls `onBack`. Keys that leave `items` are dropped from `selection`; when none remain the selection ends.
Days are labelled with the clock captured when the screen is shown, so "Today" changes at midnight only when the
screen appears again. Without `onOpenFilters` the filter summary's Filters chip still appears but does nothing.

## Recipe

[`WeaveDatedListScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveDatedListScreenRecipe.kt) shows the screen with sample data.

## States

- **Loading:** eight skeleton rows under one "Loading" announcement; the top bar and search stay.
- **Empty:** the `empty` slot (or nothing when omitted) sits in the content area and can be pulled to refresh; the FAB stays reachable.
- **No results:** `noResults` shows when the list is empty and the query is non-blank or a filter is active.
- **Error:** `status = Error` means the whole screen failed, even with items loaded; `WeaveErrorState` offers retry.
- **Offline:** with items the list stays with a warning `WeaveBanner`; without items an offline error state offers
  retry. A failed next page is `loadState`, shown by the `weaveLoadState` footer.
- **Content:** changing status cross-fades without losing scroll position and the top bar stays the same node;
  sticky day headers are opaque, pin under the bar and never cover the focused row.
- **Widths:** from Medium on the reading column is capped at `Weave.size.contentMaxWidth` while the background fills
  the window; the list, summary and filter chips share the same centred edge. At 200 % on a 320 dp window rows and
  long amounts grow with their text and nothing clips; right-to-left mirrors the chrome and FAB.
- **Insets:** status bar, navigation bar, keyboard and cutouts are applied once; the last row scrolls clear of the
  bars and the FAB.
- **Paging:** `onLoadMore` is called once when the end comes within three rows and again only after `loadState`
  left Idle and came back (a page arrived, or a refresh started an ended list again); it is not called while Loading, Error, End or when status is not Content.
