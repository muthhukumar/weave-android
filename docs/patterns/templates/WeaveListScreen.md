# WeaveListScreen

A collection screen for any list an app shows, searches, filters and pages through: a collapsing top bar with a
search field, active filter chips under it, pull to refresh, grouped or plain rows, sticky sections, paging footer,
selection mode, empty, loading, error and offline states and a floating action. Use it instead of composing a
scaffold, top bar, lazy list and paging footer by hand; use `WeaveDatedListScreen` when the list is grouped by day.

Kind: Collection · Since 0.2.0.

## Slots

- `title` — the top bar title, also the compact title when `largeTitle` collapses.
- `items` — the rows to show, already filtered and ordered by the app; grouping runs once per change of this list.
- `key` — a stable unique key for a row; it is also the key in `selection`.
- `actions` — the top bar's icon actions; hidden while the top bar shows a selection (wider windows).
- `section` — groups contiguous rows under sticky headers in arrival order; equal names that are not adjacent become
  separate sections with unique keys.
- `grouped` — true puts rows in `weaveGroup` cards; false renders plain rows.
- `fab` — a `WeaveFabSpec` for the floating action; it hides on scroll down, returns on scroll up and at the ends,
  and slides away during selection. With TalkBack on or keyboard focus on it, scrolling doesn't take it away.
- `empty` — the slot shown when loaded and empty without an active query or filter; empty by default.
- `noResults` — the slot shown when a query (not blank) or a filter is active and nothing matches; empty by default.
- `skeletonItem` — the content of one of the eight loading skeleton rows; an empty slot still shows the row shimmer
  at row height.
- `item` — one row, given the item and whether it is selected. The app owns the row's looks and wires tapping and
  long press through `selection`: `checked = if (selection.active) selected else null`,
  `onClick = { if (selection.active) selection.toggle(key(item)) }` and
  `onLongClick = { if (!selection.active) { selection.enter(); selection.select(key(item)) } }`.

## Selection and Back

On Compact the template shows `WeaveSelectionBar` at the bottom with the count and the bulk actions, and the top bar
keeps its title; wider windows show the count and the actions in the top bar. Back
leaves selection first, then clears a non-blank search, then calls `onBack`. Keys that leave `items` are dropped from
`selection`; when none remain the selection ends. Without `onOpenFilters` the filter summary's Filters chip still
appears but does nothing.

## Recipe

[`WeaveListScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveListScreenRecipe.kt) shows the screen with sample data.

## States

- **Loading:** eight skeleton rows under one "Loading" announcement; the top bar and search stay.
- **Empty:** the `empty` slot (or nothing when omitted) sits in the content area and can be pulled to refresh; the FAB stays reachable.
- **No results:** `noResults` shows when the list is empty and the query is non-blank or a filter is active.
- **Error:** `status = Error` means the whole screen failed, even with items loaded; `WeaveErrorState` offers retry.
- **Offline:** with items the list stays with a warning `WeaveBanner`; without items an offline error state offers
  retry. A failed next page is `loadState`, shown by the `weaveLoadState` footer.
- **Content:** changing status cross-fades without losing scroll position and the top bar stays the same node.
- **Widths:** from Medium on the reading column is capped at `Weave.size.contentMaxWidth` while the background fills
  the window; the list and filter chips share the same centred edge. At 200 % on a 320 dp window rows grow with
  their text and nothing clips; right-to-left mirrors the chrome and FAB.
- **Insets:** status bar, navigation bar, keyboard and cutouts are applied once; the last row scrolls clear of the
  bars and the FAB.
- **Paging:** `onLoadMore` is called once when the end comes within three rows and again only after `loadState`
  left Idle and came back (a page arrived, or a refresh started an ended list again); it is not called while Loading, Error, End or when status is not Content.
