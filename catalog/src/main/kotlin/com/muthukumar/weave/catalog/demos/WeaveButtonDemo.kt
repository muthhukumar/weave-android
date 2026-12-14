package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveButton]. */
@Composable
internal fun WeaveButtonDemo() {
    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
        WeaveButton("Save", {})
        WeaveButton("Small", {}, kind = WeaveButtonKind.Secondary, size = WeaveButtonSize.Small)
        WeaveButton("Add", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small, icon = Weave.icons.add)
        WeaveButton("Empty", {}, kind = WeaveButtonKind.DangerText, size = WeaveButtonSize.Small)
    }
}
