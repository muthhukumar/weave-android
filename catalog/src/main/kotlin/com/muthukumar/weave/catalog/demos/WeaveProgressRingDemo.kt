package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveProgressRing
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveProgressRing]: known, unknown, and with a centre of its own. */
@Composable
internal fun WeaveProgressRingDemo() {
    var unknown by remember { mutableStateOf<Float?>(null) }
    DemoColumn {
        DemoSection("Known") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveProgressRing(0.42f)
                WeaveProgressRing(0.994f)
                WeaveProgressRing(1f)
            }
        }
        DemoSection("Unknown length") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    WeaveProgressRing(unknown)
                    WeaveProgressRing(null, size = Weave.size.iconLg, showNumber = false)
                    WeaveProgressRing(null, color = Weave.colors.danger, center = { WeaveText("3/5", style = Weave.type.caption) })
                }
                WeaveButton(if (unknown == null) "Size found: 42%" else "Size unknown again", { unknown = if (unknown == null) 0.42f else null })
            }
        }
        DemoSection("Centre") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveProgressRing(0.6f, center = { WeaveIcon(Weave.icons.check, null, tint = Weave.colors.accentText) })
                WeaveProgressRing(0.6f, center = { WeaveText("3/5", style = Weave.type.caption) })
                WeaveProgressRing(0.8f, size = Weave.size.iconLg, showNumber = false)
            }
        }
    }
}
