package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.MenuCard
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveMenuItem]. */
@Composable
internal fun WeaveMenuItemDemo() {
    MenuCard {
        WeaveMenuItem("Last opened", {}, icon = Weave.icons.clock, selected = true)
        WeaveMenuItem("Last edited", {}, icon = Weave.icons.edit)
        WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
    }
}
