package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveDetailGroup
import com.muthukumar.weave.components.WeaveDetailLayout
import com.muthukumar.weave.components.WeaveDetailRow

/** The catalog demo of [WeaveDetailRow]: a plain row, an emphasis row and a blank value. */
@Composable
internal fun WeaveDetailRowDemo() {
    DemoColumn {
        DemoSection("Variants") {
            WeaveDetailRow("IFSC", "HDFC0000123", mono = true)
            WeaveDetailRow("Amount", "₹1,200")
            WeaveDetailRow("Total", "₹12,34,56,789.00", mono = true, emphasis = true)
            WeaveDetailRow("Branch", "")
        }
        DemoSection("Inline") {
            // Inline is the group's choice, so the row is shown inside one.
            WeaveDetailGroup(layout = WeaveDetailLayout.Inline) {
                row("Name", "Priya Raman")
                row("Phone", "98765 43210", mono = true)
            }
        }
    }
}
