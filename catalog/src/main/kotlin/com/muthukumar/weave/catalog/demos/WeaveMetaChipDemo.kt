package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveMetaChip]. */
@Composable
internal fun WeaveMetaChipDemo() {
    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        WeaveMetaChip("Dec 11", icon = Weave.icons.calendar)
        WeaveMetaChip("Overdue", icon = Weave.icons.warning, color = Weave.colors.danger)
    }
}
