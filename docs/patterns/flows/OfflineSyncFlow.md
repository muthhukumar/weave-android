# Offline and sync (F11)

A runnable journey: notes in a list screen with a sync indicator, going offline, editing while offline,
a first sync that fails and a retry that works — plus the empty-cache and rate-limited screens.

Code: [OfflineSyncFlow.kt](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows/OfflineSyncFlow.kt)
and its fake data and state in
[OfflineSyncFlowData.kt](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows/fake/OfflineSyncFlowData.kt).

## The journey

1. **Notes** — [`WeaveListScreen`](../templates/WeaveListScreen.md) with the notes, and a
   `WeaveSyncIndicator` pill ("Synced") plus the overflow menu in its top bar.
2. **Go offline** — the menu's "Go offline" flips the screen to `WeaveScreenStatus.Offline`: the template
   shows its own warning banner ("You're offline — Showing saved items") over the saved notes, and the
   indicator reads "Offline".
3. **Edit offline** — tapping a note opens [`WeaveFormScreen`](../templates/WeaveFormScreen.md) over the
   list (title required, unsaved words ask before discarding). Saving on the phone marks the note pending;
   the indicator reads "1 pending", then "2 pending" after a second edit. A note edited after a successful
   sync says so in its subtitle ("Edited just now").
4. **Go online, fail once** — "Go online" starts a sync; the first one fails on purpose, and the pill
   becomes the retry button ("Sync failed · Retry"). That is the retry this component is built for: its
   documentation sends a single sync of the current screen to `WeaveSyncIndicator`, reserving
   `WeaveConnectionRow` for integrations that connect and disconnect.
5. **Retry** — tapping the pill syncs for real: the pending notes clear and the pill reads "Synced" again.
   A retry (or a second "Go online") while a sync is running does nothing.
6. **Empty cache** — "Show an empty cache" in the menu pushes
   [`WeaveStatusScreen`](../templates/WeaveStatusScreen.md) (Offline): no notes are saved on the phone yet,
   and its "Go online" button reconnects and returns.
7. **Too many requests** — "Too many requests" pushes the same template as RateLimited, with a countdown
   (`retryAt`); the primary button stays disabled until the countdown ends, then works.

## What to copy from here

- **State**: one `@Stable` holder (`OfflineSyncState`) with plain functions; where the sync stands
  (`syncing`, `syncFailed`, `failNextSync`) lives there, and the pending count is counted from the notes
  themselves, so it can never disagree with them.
- **Time and delays are parameters**: the holder takes a `now` clock and the flow takes sync/save delays,
  so tests pin the clock and set the delays to zero — no network, no permission, no sleeps. A running sync
  or save is driven by a `LaunchedEffect`; going offline cancels it cleanly, and starting again restarts it.
- **A sync knows what it sent**: only the notes it took along are cleared when it succeeds. A note edited
  meanwhile stays pending and goes out next. After a rotation a running sync starts again, so no edit waits
  forever.
- **Back**: screens are a stack in `WeaveScreens`; the edit form is an overlay on the notes screen, not a
  screen, so closing it never disturbs the list's scroll.
- **Tests**: walk the journey by the words on screen (menu entries included), `assertWeaveA11y()` on every
  screen, and interrupt a sync twice from the test's own state writes. See the flow's test.
