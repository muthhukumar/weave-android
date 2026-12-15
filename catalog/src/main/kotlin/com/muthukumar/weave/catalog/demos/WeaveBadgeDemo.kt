package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveBadge
import com.muthukumar.weave.components.WeaveTone

/** The catalog demo of [WeaveBadge]: every tone, soft and solid, and a couple of real labels. */
@Composable
internal fun WeaveBadgeDemo() {
    DemoColumn {
        DemoSection("Soft") {
            // Two to a row: at a 2.0 text size every label still fits whole.
            for (row in WeaveTone.entries.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
                    for (tone in row) WeaveBadge(tone.name, tone = tone)
                }
            }
        }
        DemoSection("Solid") {
            for (row in WeaveTone.entries.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
                    for (tone in row) WeaveBadge(tone.name, tone = tone, solid = true)
                }
            }
        }
        DemoSection("Labels") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
                WeaveBadge("Pro", tone = WeaveTone.Accent, solid = true)
                WeaveBadge("Beta")
                WeaveBadge("Overdue", tone = WeaveTone.Danger)
                WeaveBadge("3", solid = true)
                WeaveBadge("Done", tone = WeaveTone.Success)
            }
        }
    }
}