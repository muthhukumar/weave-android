package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveText]: the type roles, wrapped copy and an ellipsized line. */
@Composable
internal fun WeaveTextDemo() {
    DemoColumn {
        DemoSection("Roles") {
            WeaveText("The quick brown fox", style = Weave.type.title)
            WeaveText("Body copy reads comfortably over several lines.", style = Weave.type.body)
            WeaveText("Secondary note", style = Weave.type.callout, color = Weave.colors.textSecondary)
            WeaveText("CAPTION", style = Weave.type.caption, color = Weave.colors.textTertiary)
        }
        DemoSection("Long text") {
            WeaveText(
                "A long paragraph wraps inside its container and keeps the line height of its role, at 200% text as well.",
                style = Weave.type.body,
            )
            WeaveText(
                "A single long line that is cut with an ellipsis instead of pushing the layout wider than its container",
                style = Weave.type.callout,
                maxLines = 1,
            )
        }
    }
}
