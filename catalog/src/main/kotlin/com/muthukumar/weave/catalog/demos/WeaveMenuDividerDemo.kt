package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.MenuCard
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveMenuDivider]: the hairline between groups of rows. */
@Composable
internal fun WeaveMenuDividerDemo() {
    MenuCard {
        WeaveMenuItem("Cut", {})
        WeaveMenuItem("Copy", {})
        WeaveMenuDivider()
        WeaveMenuItem("Paste", {})
        WeaveMenuDivider()
        WeaveMenuItem("Delete", {}, danger = true)
    }
}
