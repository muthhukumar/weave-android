# Date-grouped history

A list of things that happened, newest first, with one heading per day and the
day's total beside it. Bank statements, orders, activity, expenses.

## When

- Use it when the order of records is time and the person reads it by day.
- Don't group by day when the list is sorted by something else (amount, name):
  the groups would be scattered.
- Don't use it for a chat: messages read as one conversation, not as a ledger.

## Anatomy

```
┌──────────────────────────────────┐
│ October summary                  │  optional summary card
│ Spent ₹18,240   Received ₹65,000 │
├──────────────────────────────────┤
│ Today                    −₹485  │  sticky day header + total
│ Swiggy order             −₹485  │
│ Salary                +₹65,000  │
├──────────────────────────────────┤
│ Yesterday                 −₹200 │
│ Metro card               −₹200  │
└──────────────────────────────────┘
```

## Weave pieces

| Piece | What for |
|---|---|
| `WeaveDatedListScreen` | The whole screen: grouped by day, sticky headers, search, paging, refresh. |
| `WeaveDateHeader` | One day's heading: "Today", "Yesterday", "Monday", "12 Dec", with a trailing total. |
| `WeaveListRow` | One record: title, subtitle, value. |
| `WeaveAmountText` | The amount, in the theme's figures, with a sign. |
| `WeaveStatRow` | The summary numbers at the top. |
| `WeaveCard` | A summary card above the list. |
| `WeaveEmptyState` | No records at all. |
| `WeaveFormat` | `relativeDate`, `amount`, `dateRange` for the words. |

## Sample

```kotlin
@Composable
private fun DatedHistorySample() {
    val today = remember { LocalDate.now() }
    val entries = remember(today) {
        listOf(
            Triple("Swiggy order", today, -485_00L),
            Triple("Salary", today, 65_000_00L),
            Triple("Metro card", today.minusDays(1), -200_00L),
        )
    }
    WeaveDatedListScreen(
        title = "Transactions",
        items = entries,
        key = { it.first },
        date = { it.second },
        onBack = {},
        empty = { WeaveEmptyState(title = "No transactions yet", message = "Payments show up here.", icon = Weave.icons.receipt) },
        item = { entry, _ ->
            WeaveListRow(entry.first, value = WeaveFormat.amount(entry.third, "INR"), onClick = {})
        },
    )
}
```

## Do / Don't

- Do pass a real `date` for each item and a stable `key`; the screen groups with
  both, so a list the app changes in place is grouped again.
- Do give each day its total in `dayTrailing` when the person is reading money.
- Do use `WeaveFormat.amount` for money: with the `en-IN` locale it groups rupees the
  Indian way (₹1,24,560).
- Don't format dates by hand: `WeaveFormat.relativeDate` says Today, Yesterday,
  the weekday within a week, then "12 Dec".
- Don't put the day in the row subtitle as well as in the header: it is said twice.

## Templates

[WeaveDatedListScreen](templates/WeaveDatedListScreen.md) ·
[WeaveDetailScreen](templates/WeaveDetailScreen.md) for one record opened from it.
