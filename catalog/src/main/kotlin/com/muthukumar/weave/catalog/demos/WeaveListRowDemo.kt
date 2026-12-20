package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*
import com.muthukumar.weave.rememberWeaveSelectionState

/** The catalog demo of [WeaveListRow]: every kind of row, and the states each one has. */
@Composable
internal fun WeaveListRowDemo() {
    var quietHours by remember { mutableStateOf(true) }
    var volume by remember { mutableStateOf(0.6f) }
    var picked by remember { mutableStateOf("Long-press a row to pick it up") }
    val selection = rememberWeaveSelectionState<Int>()
    DemoColumn {
        DemoSection("Title, subtitle and value") {
            WeaveGroup {
                item { WeaveListRow("Notifications", chevron = true, onClick = {}) }
                item { WeaveListRow("Reminders", subtitle = "At 9:00 on the due date", onClick = {}) }
                item {
                    WeaveListRow(
                        "Board meeting notes",
                        subtitle = "Two lines by default: the agenda, the decisions and who took the actions",
                        onClick = {},
                    )
                }
                item {
                    WeaveListRow(
                        "Standup notes, one line",
                        subtitle = "One line only, ending in an ellipsis instead of growing the row",
                        subtitleMaxLines = 1,
                        onClick = {},
                    )
                }
                item { WeaveListRow("Storage plan", value = "Pro", chevron = true, onClick = {}) }
                item { WeaveListRow("Reconcile the quarterly supplier invoices for the north region", value = "₹1,24,560.00", chevron = true, onClick = {}) }
            }
        }
        DemoSection("Leading and trailing") {
            WeaveGroup {
                item { WeaveListRow("Ana Ruiz", subtitle = "Design", leading = { WeaveAvatar("Ana Ruiz") }, chevron = true, onClick = {}) }
                item { WeaveListRow("Inbox", subtitle = "12 items", leading = { WeaveIcon(Weave.icons.inbox, null) }, chevron = true, onClick = {}) }
                item {
                    WeaveListRow(
                        "Quiet hours",
                        subtitle = "Silence notifications at night",
                        trailing = { WeaveSwitch(quietHours, { quietHours = it }, Modifier.semantics { contentDescription = "Quiet hours" }) },
                    )
                }
                item {
                    WeaveListRow(
                        "Media volume",
                        subtitle = "A control on a line of its own",
                        control = { WeaveSlider(volume, { volume = it }) },
                    )
                }
            }
        }
        DemoSection("Unread") {
            WeaveGroup {
                item { WeaveListRow("Daily standup notes", subtitle = "Today, 9:04", emphasis = true, chevron = true, onClick = {}) }
                item { WeaveListRow("Weekly review", subtitle = "Yesterday", chevron = true, onClick = {}) }
                item { WeaveListRow("Ana Ruiz", subtitle = "Re: the new spacing scale", emphasis = true, leading = { WeaveAvatar("Ana Ruiz") }, onClick = {}) }
                item { WeaveListRow("Ben Okafor", subtitle = "Re: the new spacing scale", leading = { WeaveAvatar("Ben Okafor") }, onClick = {}) }
            }
        }
        DemoSection("Selection mode") {
            WeaveFootnote("Long-press a row to start selecting, then tap rows to tick them.")
            WeaveGroup {
                listOf(204, 205, 206).forEach { invoice ->
                    item(key = invoice) {
                        WeaveListRow(
                            "Invoice $invoice",
                            subtitle = "Due on the 30th",
                            checked = if (selection.active) selection.isSelected(invoice) else null,
                            onClick = { if (selection.active) selection.toggle(invoice) },
                            onLongClick = {
                                selection.enter()
                                selection.select(invoice)
                            },
                        )
                    }
                }
            }
            WeaveGroup {
                item { WeaveListRow("Invoice 207", subtitle = "Outside selection mode", onClick = {}) }
                item { WeaveListRow("Invoice 208", subtitle = "In it, not ticked", checked = false, onClick = {}) }
                item { WeaveListRow("Invoice 209", subtitle = "In it, ticked", checked = true, onClick = {}) }
                item { WeaveListRow("Invoice 210", subtitle = "Disabled", checked = false, enabled = false, onClick = {}) }
            }
        }
        DemoSection("Meta line") {
            WeaveGroup {
                item {
                    WeaveListRow(
                        "Design review",
                        subtitle = "Notes from Thursday",
                        meta = { WeaveMetaChip("12 Oct", icon = Weave.icons.calendar); WeaveMetaChip("Home"); WeaveMetaChip("Ana Ruiz") },
                        chevron = true,
                        onClick = {},
                    )
                }
                item {
                    WeaveListRow(
                        "Reconcile the quarterly supplier invoices",
                        subtitle = "Waiting on the north region team",
                        meta = {
                            WeaveMetaChip("Overdue", color = Weave.colors.dangerText)
                            WeaveMetaChip("Finance")
                            WeaveMetaChip("2 attachments")
                            WeaveMetaChip("High")
                        },
                        onClick = {},
                    )
                }
            }
        }
        DemoSection("Long press") {
            WeaveGroup {
                item { WeaveListRow("Pick up this row", subtitle = "Long-press or right-click it", onLongClick = { picked = "Picked up: Pick up this row" }) }
                item { WeaveListRow("Drag by long press", subtitle = "This one has no tap action at all", onLongClick = { picked = "Picked up: Drag by long press" }) }
            }
            WeaveFootnote(picked)
        }
        DemoSection("States") {
            WeaveGroup {
                item { WeaveListRow("Add deadline", quiet = true, chevron = true, onClick = {}) }
                item { WeaveListRow("Must", selected = true, onClick = {}) }
                item { WeaveListRow("Archived", subtitle = "Disabled", enabled = false, onClick = {}) }
            }
        }
        DemoSection("Compact rows") {
            WeaveTheme(Weave.theme, mode = Weave.mode, reduceMotion = Weave.motion.reduced, compact = true) {
                WeaveGroup {
                    item { WeaveListRow("Compact row", subtitle = "A denser list", chevron = true, onClick = {}) }
                    item { WeaveListRow("Compact with a value", value = "Pro", onClick = {}) }
                }
            }
        }
        DemoSection("Highlighted search results") {
            WeaveGroup {
                item { WeaveListRow("Pay the electricity bill", subtitle = "Today · ₹1,240", highlight = "elec", onClick = {}) }
                item { WeaveListRow("Tamil class notes", subtitle = "Edited yesterday · Anna Nagar", highlight = "tamil", onClick = {}) }
                item { WeaveListRow("Café on the corner", subtitle = "Open until late · Indiranagar", highlight = "cafe", onClick = {}) }
            }
        }
    }
}