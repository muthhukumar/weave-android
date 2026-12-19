package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveIconTile

/** The catalog demo of [WeaveIconTile]: the accent tone and the status tones. */
@Composable
internal fun WeaveIconTileDemo() {
    DemoColumn {
        DemoSection("Tones") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconTile(Weave.icons.calendar)
                WeaveIconTile(Weave.icons.check, tint = Weave.colors.success)
                WeaveIconTile(Weave.icons.alert, tint = Weave.colors.danger)
                WeaveIconTile(Weave.icons.bell, tint = Weave.colors.warning)
            }
        }
    }
}
