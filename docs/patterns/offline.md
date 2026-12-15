# Offline

The phone loses the network all the time. The app should keep working on what it
has, say what is happening, and send the rest later.

## When

- Use it when the app reads or writes data that can wait (notes, tasks, drafts).
- Don't hide the app behind a full-screen error because one request failed:
  show what is saved and a line saying it is old.
- Don't pretend a change was sent when it is still waiting.

## Anatomy

```
┌──────────────────────────────────┐
│ ⚠ You're offline                 │  banner: stays while true
│   Changes are saved on this      │
│   device and sync when you       │
│   reconnect.          [ Retry ]  │
├──────────────────────────────────┤
│ ⟳ 2 changes waiting  ·  Offline  │  sync indicator
├──────────────────────────────────┤
│ Pay the electricity bill ₹1,240 │  content still works
│ Book the cab                    │
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveBanner` | A staying message at the top, with a tone and an optional action. |
| `WeaveSyncIndicator` | The sync state in words: synced, syncing, pending, offline, failed. |
| `WeaveSyncState` | The state model behind it. |
| `WeaveStatusScreen` | A whole page for offline when there is nothing saved to show. |
| `WeaveSnackbar` | A short "Saved on this device" with an action. |
| `WeaveButton` | Retry, or "Work offline". |

## Sample

```kotlin
@Composable
private fun OfflineSample() {
    var online by remember { mutableStateOf(false) }
    var pending by remember { mutableIntStateOf(2) }
    Column {
        if (!online) {
            WeaveBanner(
                message = "Changes are saved on this device and sync when you reconnect.",
                title = "You're offline",
                tone = WeaveTone.Warning,
                actionText = "Retry",
                onAction = { online = true },
            )
        }
        // Offline has no count: the count belongs to Pending, Weave's word for queued changes.
        WeaveSyncIndicator(
            state = if (online) WeaveSyncState.Synced else WeaveSyncState.Pending,
            pendingCount = pending,
        )
        WeaveListRow("Pay the electricity bill", value = "₹1,240", onClick = { pending++ })
    }
}
```

## Do / Don't

- Do keep the last saved data on screen and mark it old; an empty screen is worse.
- Do queue writes and count them: "2 changes waiting" beats a silent hope.
- Do use words for the state, not only a colour: the sync indicator always has its
  words, so a person who cannot see the dot still knows.
- Don't show the offline banner when the app is online: it is a state, not a toast.
- Don't retry in a loop with no pause; retry when the person asks or the network returns.
- Don't lose a draft because the save failed: keep it on the device first.

## Whole journey

[Offline and sync](flows/OfflineSyncFlow.md) walks notes offline, a failed sync and
a retry as one runnable flow.

## Templates

[WeaveStatusScreen](templates/WeaveStatusScreen.md) has an Offline kind for the page
that has nothing to show; [WeaveListScreen](templates/WeaveListScreen.md) keeps the
list and its refresh.
