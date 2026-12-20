# WeaveSearchScreen

A whole search page: a field at the top, recents and live suggestions while typing, and scope chips over the
results once a search is made. Use it for a screen that is the search page itself; for a field that opens over
another page use `WeaveSearchBar` instead.

Kind: Search · Since 0.2.0.

## Slots and parameters

- `query` / `onQueryChange` — the search text, hoisted. The template also calls `onQueryChange` with a tapped
  recent's or suggestion's text (before `onSuggestion`), never for a tapped result.
- `onSearch` — called once with the text as it is when the keyboard's search key is pressed.
- `onBack` — shows the back arrow and handles system Back at once, also from the results; null shows no arrow and
  leaves system Back untouched. Two quick presses act once. The first system Back may only close the keyboard.
- `suggestions` — recents for an empty query, live suggestions while typing, and results offered as suggestions.
  `onRemoveRecent` and `onClearRecents` wire the recents' remove and Clear actions; null hides them.
- `scopes` / `scope` / `onScopeChange` / `scopeLabel` / `scopeCount` — the scope chips under the field, shown only
  with results. `scope` may be null (none chosen). `scopeCount` is how many results a scope has in all: shown after its name, and announced.
- `results` / `resultKey` — the current search's rows; repeated keys are made unique inside the list.
- `status` / `onRetry` — loading, content, empty, error or offline for the search as a whole.
- `loadState` / `onLoadMore` — paging, exactly as in `WeaveListScreen`.
- `noResultsTitle` / `noResultsMessage` — the empty-results heading and line; the line starts
  with "Nothing matches “chai”." and the message follows as advice; null shows that sentence alone.
- `result` — one result row. A `WeaveListRow` marks the matched words when given `highlight = query`; a custom row
  can use `WeaveHighlightedText` against `query`.

## When are results shown?

There is no "submitted" flag. The template remembers (saved across a rotation) the text last searched, set by the
keyboard's search key and by a tap on a recent or suggestion, and shows scopes and results exactly while `query`
equals it. Any other text — including a cleared field — shows suggestions. A screen that first appears with a query
and results, or with a query and a status other than Content, starts with the results (a link into a search). With
nothing typed the search key changes nothing: the recents stay. A tapped result
only calls `onSuggestion`; the page does not change. A late answer to an earlier search never appears under a
newer query: keep `status` at Loading until the answer to the current search is ready.

## States

- **Recents:** an empty query shows the app's recents (and any suggestions it gives for an empty query).
- **Typing:** any other unsearched text shows live suggestions; the field keeps focus and no count is announced.
- **Loading:** skeleton rows shaped like results under one "Loading" announcement. Never "No results".
- **Content:** results in a group card with the paging footer; with none, `noResultsTitle` and a message naming
  the searched words, plus "Show all" (to the first scope) only while a scope other than the first is chosen.
- **Empty status:** like Content with no results.
- **Error:** `WeaveErrorState` with retry calling `onRetry`.
- **Offline:** loaded results under an offline banner; with none, an offline error state with retry.
- **Scopes:** fixed under the field, shown only in the results pages. Another scope keeps the query and starts at
  the top; another search starts at the top; more pages and coming back keep the place.
- **Keyboard:** the search key, a tapped recent and scrolling the results put it away; the suggestions scroll clear of it.
- **Field:** focused with the keyboard up only when the page opens empty, once — not again after a rotation.
  Scrolling the results hides the keyboard. The field never moves or loses focus while pages change.
- **Announcements:** once per search, politely — "12 results", "1 result", or the no-results title — never while
  typing and not again when a further page arrives.
- **Transitions:** pages cross-fade with `fadeThrough`; the page that leaves keeps its own content, is hidden from
  screen readers and cannot be tapped.
- **Widths and insets:** the reading column is capped at `Weave.size.contentMaxWidth` from wider windows while the
  background and field fill the window; status bar, navigation bar, keyboard and cutouts are applied once and the
  lists pad for them.

## Recipe

[`WeaveSearchScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveSearchScreenRecipe.kt) shows universal search over tasks, notes and people: recents that can be removed and cleared, live suggestions, results whose matches are marked with `WeaveListRow(highlight = query)`, counts on scopes, two pages of results and one query that fails first and works on retry.