package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveChipRow]: one-of-many filters, a row of tags that come and go, and one with icons. */
@Composable
internal fun WeaveChipRowDemo() {
    // Single choice: tapping a chip hands the selection over (one owner, never two lit at once).
    var picked by remember { mutableStateOf("All") }
    var tags by remember { mutableStateOf(listOf("Design", "Home", "Reading")) }
    DemoColumn {
        DemoSection("Single choice") {
            WeaveChipRow(singleChoice = true) {
                listOf("All", "Open", "Done", "Flagged").forEach { label ->
                    key(label) { WeaveChip(label, picked == label, { picked = label }) }
                }
            }
        }
        DemoSection("Removable") {
            WeaveChipRow {
                tags.forEach { tag ->
                    key(tag) {
                        WeaveChip(tag, selected = false, onClick = {}, onRemove = { tags = tags - tag })
                    }
                }
            }
        }
        DemoSection("Icons") {
            WeaveChipRow {
                WeaveChip("Week", selected = false, onClick = {}, icon = Weave.icons.clock)
                WeaveChip("Today", selected = true, onClick = {}, icon = Weave.icons.check)
            }
        }
    }
}
