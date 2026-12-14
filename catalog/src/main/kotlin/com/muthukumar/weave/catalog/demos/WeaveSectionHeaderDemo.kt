package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSectionHeader]. */
@Composable
internal fun WeaveSectionHeaderDemo() {
    Column {
        WeaveSectionHeader("Recent", actionText = "See all", onAction = {}, trailing = { WeaveText("12") })
        WeaveSectionHeader("3 from earlier", color = Weave.colors.danger)
        WeaveSectionHeader("Tap to open", onClick = {})
    }
}
