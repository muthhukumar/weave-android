package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSign
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveAmountText
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveText
import java.math.BigDecimal

/** The catalog demo of [WeaveAmountText]: every sign and state, the roll, and a row that gives way in the title. */
@Composable
internal fun WeaveAmountTextDemo() {
    DemoColumn {
        DemoSection("Amounts") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveAmountText(1200_00, "INR")
                WeaveAmountText(-450_50, "INR")
                WeaveAmountText(0, "INR")
            }
        }
        DemoSection("Signs") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveAmountText(-1200_00, "INR", sign = WeaveSign.Negative)
                WeaveAmountText(1200_00, "INR", sign = WeaveSign.Always)
                WeaveAmountText(-1200_00, "INR", sign = WeaveSign.Never)
            }
        }
        DemoSection("States") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveAmountText(-1200_00, "INR", colored = true)
                WeaveAmountText(1200_00, "INR", colored = true)
                WeaveAmountText(-1200_00, "INR", pending = true)
                WeaveAmountText(150_000_00, "INR", compact = true)
                WeaveAmountText(BigDecimal("1200.50"), "INR")
            }
        }
        DemoSection("Rolling") {
            var minor by remember { mutableStateOf(1200_00L) }
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WeaveText("Balance", Modifier.weight(1f), style = Weave.type.body, color = Weave.colors.textSecondary)
                    WeaveAmountText(minor, "INR", rolling = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveButton("Add ₹500", { minor += 500_00 }, kind = WeaveButtonKind.Secondary)
                    WeaveButton("Refund", { minor -= 500_00 }, kind = WeaveButtonKind.Secondary)
                    WeaveButton("Reset", { minor = 1200_00 }, kind = WeaveButtonKind.Text)
                }
            }
        }
        DemoSection("A narrow row gives way in the title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeaveText(
                    "Transfer to the joint savings account",
                    Modifier.weight(1f),
                    maxLines = 1,
                    style = Weave.type.body,
                )
                WeaveAmountText(-125_000_00, "INR", style = Weave.type.bodyStrong)
            }
        }
    }
}
