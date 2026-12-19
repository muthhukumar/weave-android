package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveCard]: rest, tappable and long copy. */
@Composable
internal fun WeaveCardDemo() {
    DemoColumn {
        DemoSection("Cards") {
            WeaveCard {
                WeaveText("Weekly review", style = Weave.type.title)
                WeaveText("3 tasks done, 2 carried over.", style = Weave.type.callout, color = Weave.colors.textSecondary)
            }
            WeaveCard(onClick = {}) {
                WeaveText("Open the project", style = Weave.type.bodyStrong)
                WeaveText("Tap the card: the whole card takes the press.", style = Weave.type.callout, color = Weave.colors.textSecondary)
            }
            WeaveCard {
                WeaveText("A longer note that wraps over several lines", style = Weave.type.title)
                WeaveText(
                    "Cards keep their content inset and spacing however long the title or body grows, at 200% text too.",
                    style = Weave.type.body,
                    color = Weave.colors.textSecondary,
                )
                WeaveButton("View details", {}, kind = WeaveButtonKind.Text)
            }
        }
    }
}
