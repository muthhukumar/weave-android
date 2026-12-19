package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveThumbnailCard

/** The catalog demo of [WeaveThumbnailCard]: rest, tappable and a long title. */
@Composable
internal fun WeaveThumbnailCardDemo() {
    DemoColumn {
        DemoSection("Cards") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveThumbnailCard("Plan", meta = "2 h ago") { WeaveIcon(Weave.icons.file, null) }
                WeaveThumbnailCard("Brand notes", meta = "Yesterday", onClick = {}) { WeaveIcon(Weave.icons.file, null) }
            }
        }
        DemoSection("Long title") {
            WeaveThumbnailCard(
                "Quarterly planning workshop notes and attachments",
                meta = "Edited 12 Dec 2026",
                onClick = {},
            ) { WeaveIcon(Weave.icons.file, null) }
        }
    }
}
