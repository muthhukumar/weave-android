package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveDropdownField
import com.muthukumar.weave.components.WeaveMenu
import com.muthukumar.weave.components.WeaveMenuItem

/** The catalog demo of [WeaveDropdownField]: chosen, empty placeholder, long value and an open menu. */
@Composable
internal fun WeaveDropdownFieldDemo() {
    var repeat by remember { mutableStateOf("Weekly") }
    var open by remember { mutableStateOf(false) }
    DemoColumn {
        DemoSection("Choose") {
            Box {
                WeaveDropdownField(repeat, { open = true }, label = "Repeat")
                WeaveMenu(open, { open = false }, matchAnchorWidth = true) {
                    listOf("Never", "Daily", "Weekly", "Monthly").forEach {
                        WeaveMenuItem(it, { repeat = it; open = false }, selected = it == repeat)
                    }
                }
            }
        }
        DemoSection("Empty and long values") {
            WeaveDropdownField(null, {}, label = "Priority", placeholder = "Choose a priority")
            WeaveDropdownField(
                "Every weekday morning at half past seven, India Standard Time",
                {},
                label = "When",
            )
        }
    }
}
