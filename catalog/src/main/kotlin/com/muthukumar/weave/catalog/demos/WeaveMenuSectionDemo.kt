package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.MenuCard
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveMenuSection]: titled groups, and one with nothing in it that shows nothing. */
@Composable
internal fun WeaveMenuSectionDemo() {
    MenuCard {
        WeaveMenuSection("Sort") {
            WeaveMenuItem("Newest first", {}, selected = true)
            WeaveMenuItem("Oldest first", {})
        }
        WeaveMenuDivider()
        WeaveMenuSection("View") {
            WeaveMenuItem("List", {}, icon = Weave.icons.list)
            WeaveMenuItem("Grid", {}, icon = Weave.icons.grid)
        }
        WeaveMenuSection("Nothing to show") {
            // An empty section draws neither its title nor a gap.
        }
    }
}
