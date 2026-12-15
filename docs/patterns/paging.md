# Paging

A list longer than one screen loads a few rows at a time, and more when the person
reaches the end. The list stays put; only the footer changes.

## When

- Use it for a list that can grow without a known end (invoices, messages, search).
- Don't page a short, fixed list: load it once.
- Don't replace the list with a spinner when page two loads: the person is reading.

## Anatomy

```
┌──────────────────────────────────┐
│ Invoice 1                 ₹1,200 │
│ Invoice 2                 ₹1,450 │
│ …                                │
│ Invoice 8                 ₹2,000 │
├──────────────────────────────────┤
│          (  )  loading more      │  footer: spinner
│   or  Couldn't load · Retry      │  footer: error
│   or  You're all caught up       │  footer: end
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveLoadState` | `Idle`, `Loading`, `Error(message)`, `End` for the footer. |
| `weaveLoadState` | The one lazy-list footer: spinner, error with Retry, or the end line. |
| `WeaveSpinner` | The footer while the next page loads. |
| `WeaveButton` | A "Load more" button, when the list does not load by itself. |
| `WeaveProgressBar` | A known part, when the total is known. |
| `WeaveListScreen` | Takes `loadState` and `onLoadMore`; the whole screen already pages. |
| `WeaveDatedListScreen` | The same engine, grouped by day. |
| `WeaveErrorState` | A first page that failed (not a footer). |
| `WeaveEmptyState` | A first page with no rows at all. |

## Sample

```kotlin
@Composable
private fun PagingSample() {
    val invoices = remember { (1..40).map { "Invoice $it" } }
    var loaded by remember { mutableIntStateOf(8) }
    var state by remember { mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle) }
    LaunchedEffect(state) {
        if (state == WeaveLoadState.Loading) {
            delay(800)
            loaded = (loaded + 8).coerceAtMost(invoices.size)
            state = if (loaded == invoices.size) WeaveLoadState.End else WeaveLoadState.Idle
        }
    }
    Column(Modifier.fillMaxSize()) {
        WeaveText(
            "$loaded of ${invoices.size} shown",
            Modifier.padding(Weave.space.space2),
            style = Weave.type.caption,
            color = Weave.colors.textSecondary,
        )
        // In a real screen the list calls this when its end comes into view.
        WeaveButton(
            "Load more",
            { state = WeaveLoadState.Loading },
            kind = WeaveButtonKind.Secondary,
            enabled = state == WeaveLoadState.Idle,
        )
        LazyColumn(Modifier.fillMaxSize()) {
            items(invoices.take(loaded), key = { it }) { invoice ->
                WeaveListRow(invoice, subtitle = "₹1,200", onClick = {})
            }
            weaveLoadState(state, onRetry = { state = WeaveLoadState.Loading })
        }
    }
}
```

## Do / Don't

- Do keep a stable `key` per row, so an inserted page does not move the scroll.
- Do keep the rows you have when a page fails: show the error in the footer with a retry.
- Do ignore a second "load more" while one is running: load only from `WeaveLoadState.Idle`.
- Do stop at the end: `WeaveLoadState.End` shows one line, not an endless spinner.
- Don't throw away the typed search when a page arrives.
- Do load the next page when the first one does not fill the screen: its end is already
  in view, so no scroll will ask for it. `WeaveListScreen` does this for you.

## Templates

[WeaveListScreen](templates/WeaveListScreen.md) ·
[WeaveDatedListScreen](templates/WeaveDatedListScreen.md).
Both take `loadState` and `onLoadMore`; leave `onLoadMore` empty to load everything at once.
