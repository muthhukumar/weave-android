package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveMetaChip

/** The catalog demo of [WeaveMetaChip]: with and without an icon, in a custom colour, and in a real card footer. */
@Composable
internal fun WeaveMetaChipDemo() {
    DemoColumn {
        DemoSection("With and without an icon") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                    WeaveMetaChip("Dec 11", icon = Weave.icons.calendar)
                    WeaveMetaChip("Ada Lovelace")
                }
                WeaveMetaChip("Berlin", icon = Weave.icons.pin)
            }
        }
        DemoSection("Custom colour") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveMetaChip("Overdue", icon = Weave.icons.warning, color = Weave.colors.dangerText)
                WeaveMetaChip("Paid", icon = Weave.icons.check, color = Weave.colors.successText)
                WeaveMetaChip("A long piece of meta text that ellipsizes")
            }
        }
        DemoSection("In a footer") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                WeaveMetaChip("3 min read", icon = Weave.icons.file)
                WeaveMetaChip("Updated today")
            }
        }
    }
}