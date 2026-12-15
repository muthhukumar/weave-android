package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveTextField

/** The catalog demo of [WeaveTextField]: every anatomy part, state and affordance. */
@Composable
internal fun WeaveTextFieldDemo() {
    var title by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("ab") }
    var amount by remember { mutableStateOf("1250") }
    var weight by remember { mutableStateOf("72") }
    var counter by remember { mutableStateOf("Water the plants every morning.") }
    var search by remember { mutableStateOf("milk") }
    var notes by remember { mutableStateOf("Bring the blue folder and the signed form to the office on Monday.") }
    DemoColumn {
        DemoSection("Label, placeholder and helper") {
            WeaveTextField(
                title,
                { title = it },
                label = "Title",
                placeholder = "What needs doing?",
                helper = "Keep it short",
            )
        }
        DemoSection("Prefix, suffix and leading icon") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveTextField(
                    amount,
                    { amount = it.filter { ch -> ch.isDigit() } },
                    Modifier.weight(1f),
                    label = "Amount",
                    prefix = "₹",
                    leadingIcon = Weave.icons.wallet,
                )
            }
            WeaveTextField(
                weight,
                { weight = it },
                label = "Weight",
                suffix = "kg",
            )
            WeaveTextField(
                "",
                {},
                label = "Pincode",
                placeholder = "6 digits",
                prefix = "#",
            )
        }
        DemoSection("Counter") {
            WeaveTextField(
                counter,
                { counter = it },
                label = "Notes",
                placeholder = "What should we remember?",
                helper = "Shown on the task card",
                maxLength = 80,
            )
        }
        DemoSection("Clearable") {
            WeaveTextField(
                search,
                { search = it },
                label = "Search terms",
                placeholder = "Milk, bread, rice",
                clearable = true,
            )
        }
        DemoSection("States") {
            WeaveTextField("₹1,250", {}, label = "Amount paid", success = true)
            WeaveTextField(name, { name = it }, label = "Name", error = "At least 3 letters")
            WeaveTextField("Locked value", {}, label = "Disabled", enabled = false)
            WeaveTextField("INV-2048", {}, label = "Invoice number", readOnly = true)
        }
        DemoSection("Multi-line") {
            WeaveTextField(
                notes,
                { notes = it },
                label = "Notes",
                placeholder = "Add delivery instructions",
                singleLine = false,
                minLines = 3,
                maxLines = 4,
                helper = "Scrolls after four lines",
            )
        }
        DemoSection("Monospace") {
            WeaveTextField("KS-98765 43210", {}, label = "Reference code", mono = true, prefix = "#")
        }
    }
}
