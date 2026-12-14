package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.components.WeaveChip
import com.muthukumar.weave.components.WeaveChipRow
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveTab
import com.muthukumar.weave.components.WeaveTabPager
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveTabPager]. */
@Composable
internal fun WeaveTabPagerDemo() {
    var tab by remember { mutableStateOf("Today") }
    var filter by remember { mutableStateOf("All") }
    val pages = listOf("Today", "Tomorrow", "This week", "Later")
    DemoColumn {
        DemoSection("Four pages") {
            // The pages take the room the box gives them; swipe them, or tap a tab three pages away.
            Box(Modifier.fillMaxWidth().height(Weave.space.space18 * 3)) {
                WeaveTabPager(
                    pages,
                    tab,
                    { tab = it },
                    tab = { page ->
                        WeaveTab(
                            label = page,
                            badge = if (page == "Today") WeaveBadgeValue.Count(2) else null,
                        )
                    },
                ) { page ->
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.space4),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        // A row that scrolls sideways takes the swipe first; the pages keep the rest.
                        WeaveChipRow {
                            for (option in listOf("All", "Work", "Home", "Errands", "Waiting")) {
                                WeaveChip(option, option == filter, { filter = option })
                            }
                        }
                        WeaveListRow("$page: pay the electricity bill", subtitle = "Due on the 18th", onClick = {})
                        WeaveListRow("$page: call the plumber", subtitle = "98765 43210", onClick = {})
                        WeaveText("₹1,200 to settle", style = Weave.type.caption)
                    }
                }
            }
        }
    }
}