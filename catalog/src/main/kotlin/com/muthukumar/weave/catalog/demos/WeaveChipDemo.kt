package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*

/** A dot with its own colour, in a chip's leading slot. */
@Composable
private fun Dot() {
    WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
}

/** The catalog demo of [WeaveChip]: its variants, its states, and the × that takes it out of a row. */
@Composable
internal fun WeaveChipDemo() {
    var on by remember { mutableStateOf(true) }
    var tags by remember { mutableStateOf(listOf("Design", "Home", "Reading")) }
    DemoColumn {
        DemoSection("Variants") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Today", on, { on = !on })
                WeaveChip("Open", selected = false, onClick = {})
                WeaveChip("Done", selected = false, onClick = {}, icon = Weave.icons.check)
                WeaveChip("Work", selected = true, onClick = {}, leading = { Dot() })
            }
        }
        DemoSection("States") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Enabled", selected = false, onClick = {})
                WeaveChip("Disabled", selected = false, onClick = {}, enabled = false)
                WeaveChip("Chosen", selected = true, onClick = {}, enabled = false)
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
    }
}
