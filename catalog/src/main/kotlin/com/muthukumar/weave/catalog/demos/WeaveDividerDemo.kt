package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveDivider
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveDivider]: full width, inset, and the stronger border colour. */
@Composable
internal fun WeaveDividerDemo() {
    DemoColumn {
        DemoSection("Width") {
            Column {
                WeaveText("Full width")
                WeaveDivider()
                WeaveText("Inset, to line up with text past an icon")
                WeaveDivider(inset = Weave.space.space8)
            }
        }
        DemoSection("Colour") {
            Column {
                WeaveText("Divider")
                WeaveDivider()
                WeaveText("Border, a stronger line")
                WeaveDivider(color = Weave.colors.border)
            }
        }
    }
}
