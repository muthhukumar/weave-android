package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveDetailGroup
import com.muthukumar.weave.components.WeaveDetailLayout
import com.muthukumar.weave.components.WeaveIconButton

/** The catalog demo of [WeaveDetailGroup]: both layouts, a totals row, an action and a long Indian amount. */
@Composable
internal fun WeaveDetailGroupDemo() {
    DemoColumn {
        DemoSection("Stacked") {
            WeaveDetailGroup {
                row("Issuer", "HDFC Bank")
                row("Account number", "•••• 9012", mono = true) {
                    WeaveIconButton(Weave.icons.copy, "Copy account number", onClick = {})
                }
                row("IFSC", "HDFC0000123", mono = true)
                row("Available balance", "₹12,34,56,789.00", mono = true, emphasis = true)
            }
        }
        DemoSection("Inline") {
            WeaveDetailGroup(layout = WeaveDetailLayout.Inline) {
                row("Appearance", "System")
                row("Language", "English")
                row("Last backup", "Yesterday at 23:58, over Wi-Fi")
                row("Total spent", "₹1,200", emphasis = true)
            }
        }
        DemoSection("Emphasis first") {
            // A totals row that comes first gets no divider above it.
            WeaveDetailGroup {
                row("Total due", "₹4,500", emphasis = true)
                row("Due date", "18 Dec 2026")
            }
        }
    }
}
