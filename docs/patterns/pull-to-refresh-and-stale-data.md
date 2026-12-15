# Pull to refresh and stale data

The old rows stay on screen while new ones load. A pull is a request, not a reset.

## When

- Use it when the content can change while it is shown (a list, a balance, a feed).
- Don't use it on a form or a detail page being edited: a pull would throw work away.
- Don't empty the list when refreshing: that is the whole point of stale data.

## Anatomy

```
pull down:

     (  )      ← spinner follows the finger
┌──────────────────────────────────┐
│ old rows, still readable         │
│ …                                │
└──────────────────────────────────┘

while refreshing:

┌──────────────────────────────────┐
│ (  )  Refreshing                 │  announced once
├──────────────────────────────────┤
│ old rows                         │
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeavePullToRefresh` | Wraps the scrolling content; calls `onRefresh` on a pull past the threshold. |
| `WeaveSyncIndicator` | The sync state in words: synced, syncing, pending, offline, failed. |
| `WeaveSpinner` | A small busy sign when there is no pull gesture. |
| `WeaveBanner` | A line above the list when it is showing old data because it is offline. |
| `WeaveText` | "Last updated 5 minutes ago", with `WeaveFormat.relativeTime`. |

## Sample

```kotlin
@Composable
private fun PullToRefreshSample() {
    var refreshing by remember { mutableStateOf(false) }
    var nextId by remember { mutableIntStateOf(3) }
    var rows by remember { mutableStateOf(listOf(1 to "₹1,240 · Electricity", 2 to "₹450 · Groceries")) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(800)
            rows = rows + (nextId to "₹2,000 · Rent")
            nextId++
            refreshing = false
        }
    }
    WeavePullToRefresh(refreshing, onRefresh = { refreshing = true }) {
        LazyColumn(Modifier.fillMaxSize()) {
            items(rows, key = { it.first }) { (_, text) -> WeaveListRow(text, onClick = {}) }
        }
    }
}
```

## Do / Don't

- Do drive `refreshing` from your real request, so the spinner stops when the answer
  arrives, however it arrives.
- Do let it announce for you: TalkBack gets a Refresh action, and "Refreshing" is
  said once when a refresh starts.
- Do keep the old data visible while `refreshing` is true, and show a small line when
  it is old ("Last updated …").
- Do show a failure without hiding the list: a banner or a snackbar with Retry.
- Don't call refresh again from inside a refresh: the pull is ignored while one runs.
- Don't swap the list for a skeleton: a skeleton is for the first load.
- Don't scroll the list to the top on refresh: hold the position.

## Templates

[WeaveListScreen](templates/WeaveListScreen.md) takes `refreshing` and `onRefresh` and
already wraps the list; [WeaveDatedListScreen](templates/WeaveDatedListScreen.md) does too.
