package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveDateHeader
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveText
import java.time.LocalDate

/** The catalog demo of [WeaveDateHeader]: every day the words can say, with a total, and beside a section header. */
@Composable
internal fun WeaveDateHeaderDemo() {
    val today = LocalDate.now()
    DemoColumn {
        DemoSection("Days") {
            WeaveDateHeader(today, trailing = { WeaveText(WeaveFormat.amount(120_050, "INR")) })
            WeaveDateHeader(today.minusDays(1), trailing = { WeaveText(WeaveFormat.amount(45_000, "INR")) })
            WeaveDateHeader(today.minusDays(3), trailing = { WeaveText("4 items") })
            WeaveDateHeader(today.minusMonths(2), trailing = { WeaveText(WeaveFormat.amount(900_000, "INR")) })
            WeaveDateHeader("This morning", trailing = { WeaveText("12") })
        }
        DemoSection("In a list") {
            Column {
                WeaveDateHeader(today, trailing = { WeaveText(WeaveFormat.amount(12_000, "INR")) })
                WeaveGroup {
                    item { WeaveListRow("Coffee on the way in", value = WeaveFormat.amount(12_000, "INR")) }
                    item { WeaveListRow("Metro card top-up", value = WeaveFormat.amount(45_000, "INR")) }
                }
                WeaveDateHeader(today.minusDays(1), trailing = { WeaveText(WeaveFormat.amount(45_000, "INR")) })
                WeaveGroup {
                    item { WeaveListRow("Groceries", value = WeaveFormat.amount(45_000, "INR")) }
                }
            }
        }
        DemoSection("With a section header") {
            // The two are the same line of a list: the date says when, the header says what.
            WeaveSectionHeader("Recent", trailing = { WeaveText("2") }, actionText = "See all", onAction = {})
            WeaveGroup {
                item { WeaveListRow("Water the plants", value = "Today") }
                item { WeaveListRow("Book the van", value = "Today") }
            }
        }
    }
}
