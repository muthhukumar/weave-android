package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveSegmented

/** The catalog demo of [WeaveSegmented]. */
@Composable
internal fun WeaveSegmentedDemo() {
    var two by remember { mutableStateOf("Day") }
    var three by remember { mutableStateOf("Week") }
    var four by remember { mutableStateOf("This year") }
    var chosenIcon by remember { mutableStateOf("Cards") }
    var off by remember { mutableStateOf("Day") }
    val icons = Weave.icons
    DemoColumn {
        DemoSection("Variants") {
            WeaveSegmented(listOf("Day", "Week"), two, { two = it }, label = { it })
            WeaveSegmented(listOf("Day", "Week", "Month"), three, { three = it }, label = { it })
            WeaveSegmented(listOf("Today", "This week", "This month", "This year"), four, { four = it }, label = { it })
        }
        DemoSection("With icons") {
            WeaveSegmented(
                listOf("Cards", "List", "Board"),
                chosenIcon,
                { chosenIcon = it },
                label = { it },
                icon = { option ->
                    when (option) {
                        "Cards" -> icons.grid
                        "List" -> icons.list
                        else -> icons.board
                    }
                },
            )
        }
        DemoSection("States") {
            // The control is off as a whole: the pill stays where the choice is, the ink goes quiet.
            WeaveSegmented(listOf("Day", "Week", "Month"), off, { off = it }, label = { it }, enabled = false)
        }
    }
}