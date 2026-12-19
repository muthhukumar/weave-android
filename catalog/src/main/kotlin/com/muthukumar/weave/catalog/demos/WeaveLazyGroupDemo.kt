package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.components.weaveSection
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection

/** One task in the demo's long list. */
private data class DemoTasks(val section: String, val rows: List<String>)

private val sections: List<DemoTasks> = listOf(
    "Today", "Tomorrow", "This week", "Next week", "Work", "Home", "Errands", "Reading", "Later", "Someday",
).mapIndexed { s, name ->
    DemoTasks(
        name,
        listOf(
            "Call the plumber", "Send the March invoices", "Send a copy of the lease", "Book the dentist",
            "Move the standing desk", "Send ₹4,500 to Ravi", "Review the Tamil translation", "Renew the library books",
            "Plan the Delhi trip", "Reply to Meena about the wedding gift",
        ).mapIndexed { i, title -> "$title (${s * 10 + i + 1})" },
    )
}

/** The catalog demo of [WeaveLazyGroup] and the two lazy list sections. */
@Composable
internal fun WeaveLazyGroupDemo() {
    var closed by rememberSaveable { mutableStateOf(false) }
    DemoColumn {
        DemoSection("200 rows in 10 sticky sections") {
            LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 3), contentPadding = PaddingValues(vertical = Weave.space.space1)) {
                sections.forEachIndexed { index, section ->
                    weaveSection(
                        key = section.section,
                        title = section.section,
                        sticky = true,
                        collapsed = if (index == 0) closed else null,
                        onCollapsedChange = if (index == 0) ({ collapsedNow: Boolean -> closed = collapsedNow }) else null,
                        count = section.rows.size * 10,
                    ) {
                        weaveGroup(
                            key = section.section,
                            items = section.rows,
                            itemKey = { it },
                            separator = if (index % 2 == 0) WeaveGroupSeparator.Gap else WeaveGroupSeparator.Divider,
                        ) { title ->
                            WeaveListRow(title, value = "₹${1_200 + title.length * 37}", onClick = {})
                        }
                    }
                }
            }
        }
        DemoSection("Rows that stay the same when the ends change") {
            var rows by remember { mutableStateOf(listOf("Gap group: one", "Gap group: two", "Gap group: three")) }
            LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 2)) {
                weaveGroup(key = "ends", items = rows, itemKey = { it }) { title ->
                    WeaveListRow(title, value = "Add a row below", onClick = { rows = rows + "Row ${rows.size + 1}" })
                }
            }
            WeaveListRow("Clear the added rows", value = "${rows.size} rows", onClick = { rows = rows.take(3) })
        }
        DemoSection("Divider group") {
            LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 2)) {
                weaveGroup(
                    key = "divider",
                    items = listOf("Account", "Appearance", "Notifications"),
                    itemKey = { it },
                    separator = WeaveGroupSeparator.Divider,
                ) { title ->
                    WeaveListRow(
                        title,
                        leading = {
                            WeaveIconTile(
                                when (title) {
                                    "Account" -> Weave.icons.user
                                    "Appearance" -> Weave.icons.palette
                                    else -> Weave.icons.bell
                                },
                            )
                        },
                        chevron = true,
                        onClick = {},
                    )
                }
                item { WeaveFootnote("Dividers start where each row's title does, past its leading icon.") }
            }
        }
        DemoLazySelection()
    }
}

/** A lazy group in selection mode: a long press enters it and every visible row's box slides in together. */
@Composable
private fun DemoLazySelection() {
    val invoices = remember { listOf("Invoice 204", "Invoice 205", "Invoice 206", "Invoice 207", "Invoice 208", "Invoice 209") }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    DemoSection("Selection mode") {
        WeaveText(
            if (selecting) "${selected.size} selected" else "Long press an invoice to select it",
            color = Weave.colors.textSecondary,
        )
        if (selecting) {
            WeaveListRow("Done", onClick = { selecting = false; selected = emptySet() })
        }
        LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 5)) {
            weaveGroup(key = "invoices", items = invoices, itemKey = { it }) { title ->
                WeaveListRow(
                    title,
                    value = if (title in selected) "Selected" else null,
                    checked = if (selecting) title in selected else null,
                    onClick = {
                        if (selecting) selected = if (title in selected) selected - title else selected + title
                    },
                    onLongClick = { selecting = true; selected = selected + title },
                )
            }
        }
    }
}
