# Records CRUD (F1)

A runnable journey: household bills in a searchable, filterable list grouped by month, a detail screen, an edit
form that refuses a blank title and saves the fix, a delete that asks first and can be undone where the bill
stood, and a multi-select archive with an Undo of its own.

Code: [RecordsCrudFlow.kt](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows/RecordsCrudFlow.kt)
and its fake data and state in
[RecordsCrudFlowData.kt](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/flows/fake/RecordsCrudFlowData.kt).

## The journey

1. **Bills** — [`WeaveListScreen`](../templates/WeaveListScreen.md) with the bills already filtered and sorted by
   the app, search in its top bar, sticky sections by month, and the bills themselves as `WeaveListRow`s. The
   filter icon opens the sheet in step 2, the sort icon the sort sheet; a long press enters selection (the row
   also carries a "Select …" accessibility action, for TalkBack users who cannot long-press).
2. **Filter and sort** — a `WeaveSheet` ("Filter bills") holds a `WeaveRadioList` for All / Due / Paid; the active
   choice also shows as a removable filter chip on the list. Sorting is a `WeaveOptionSheet`; months always stay
   newest first, so a sort never splits a month across two sections.
3. **Detail** — tapping a row pushes [`WeaveDetailScreen`](../templates/WeaveDetailScreen.md): a
   `WeaveHeroHeader` (title, payee and due line, status and category chips), a `WeaveDetailGroup` with the full
   title, amount, due date and note, and a `WeaveBottomActionBar` (amount, Edit, Delete). The overflow menu offers
   Edit and Archive.
4. **Edit** — Edit pushes [`WeaveFormScreen`](../templates/WeaveFormScreen.md) as the top screen, with Title
   (required — a blank or all-spaces title shows its error and stays), Paid to and Note fields. Save starts a
   save in the state (the words are captured when Save is tapped); when it lands, the form pops back to the
   detail, which shows the new words. Leaving with unsaved changes asks first, whoever asks — the form's own X
   and the flow's Back handler over the edit screen both open the same "Discard changes?" question.
5. **Delete and Undo** — Delete asks in a `WeaveDialog` ("Delete bill?"), then the flow pops to the list and a
   snackbar with Undo shows what was removed. Undo restores the bill at its old index. The Undo itself lives in
   the state (`PendingUndo`: the bills, their places, and the moment it expires), so a rotation brings the same
   Undo back with its remaining time, and a tap after that moment is refused.
6. **Select and archive** — a long press enters selection, taps toggle, and the list's selection bar offers
   Archive (a `WeaveIconAction`). Archiving removes the chosen bills and shows one snackbar whose Undo brings
   them all back. Only the newest removal can be undone: deleting a second bill replaces the first Undo, and the
   first bill stays deleted.

## What to copy from here

- **State**: one `@Stable` holder (`RecordsCrudState`) with plain functions (`openBill`, `requestSave`,
  `finishSave`, `deleteBill`, `archiveBills`, `undoPending`), and a `rememberSaveable` saver that also keeps a
  running save's captured words and the Undo on offer — so both start again after a rotation instead of waiting
  forever. Time is the holder's clock parameter; the save delay is a parameter of the flow.
- **Undo**: keep the removed items, their indices and an expiry in the holder, show them from one effect keyed
  by an undo token, and let the holder — the same code on a tap, a timeout or a refusal — decide whether Undo is
  still honest. A second removal replaces the token; the first item stays gone unless its own Undo was used.
- **Back**: the stack is a plain list in the holder, handed to `WeaveScreens`; the list keeps its scroll, search,
  filter and selection while covered. The edit screen carries its own `BackHandler` (registered after the
  stack's) so Back asks about unsaved words instead of popping under the form.
- **Tests**: walk the whole journey by the words on screen, `assertWeaveA11y()` on every screen, stop the test
  clock while a snackbar is up (an idle wait would run its seconds out), and double-tap Save, Delete and Archive
  to prove each acts once. See the flow's test for the pattern.