package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.MenuCard
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveMenuItem]: every state, with a subtitle, a shortcut and the check's room kept. */
@Composable
internal fun WeaveMenuItemDemo() {
    MenuCard {
        WeaveMenuItem("Last opened", {}, icon = Weave.icons.clock, selected = true)
        WeaveMenuItem("Last edited", {}, icon = Weave.icons.edit, shortcut = "Ctrl+E")
        WeaveMenuItem("Shared with me", {}, icon = Weave.icons.users, subtitle = "12 people")
        WeaveMenuItem("Archived", {}, icon = Weave.icons.archive, enabled = false)
        WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
    }
}
