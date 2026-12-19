package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveIcon

/** The catalog demo of [WeaveIcon]: sizes and tints. */
@Composable
internal fun WeaveIconDemo() {
    DemoColumn {
        DemoSection("Sizes") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                WeaveIcon(Weave.icons.search, "Search", size = Weave.size.iconSm)
                WeaveIcon(Weave.icons.search, "Search")
                WeaveIcon(Weave.icons.search, "Search", size = Weave.size.iconLg)
            }
        }
        DemoSection("Tints") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                WeaveIcon(Weave.icons.bell, "Notifications")
                WeaveIcon(Weave.icons.bell, "Muted notifications", tint = Weave.colors.textSecondary)
                WeaveIcon(Weave.icons.bell, "Quiet", tint = Weave.colors.textTertiary)
                WeaveIcon(Weave.icons.alert, "Alert", tint = Weave.colors.danger)
            }
        }
    }
}
