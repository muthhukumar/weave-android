package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize

/** The catalog demo of [WeaveButton]: every kind, every size, both icons, loading and full width. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeaveButtonDemo() {
    var saving by remember { mutableStateOf(false) }
    val gap = Weave.space.space2
    DemoColumn {
        DemoSection("Kinds") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveButton("Save", {})
                WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary)
                WeaveButton("Share", {}, kind = WeaveButtonKind.Tonal)
                WeaveButton("Cancel", {}, kind = WeaveButtonKind.Text)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveButton("Delete", {}, kind = WeaveButtonKind.Danger, icon = Weave.icons.delete)
                WeaveButton("Empty", {}, kind = WeaveButtonKind.DangerText, icon = Weave.icons.delete)
            }
        }
        DemoSection("Sizes") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveButton("Small", {}, size = WeaveButtonSize.Small)
                WeaveButton("Medium", {})
                WeaveButton("Large", {}, size = WeaveButtonSize.Large)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveButton("Small", {}, kind = WeaveButtonKind.Secondary, size = WeaveButtonSize.Small)
                WeaveButton("Medium", {}, kind = WeaveButtonKind.Secondary)
                WeaveButton("Large", {}, kind = WeaveButtonKind.Secondary, size = WeaveButtonSize.Large)
            }
        }
        DemoSection("Icons") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveButton("Add task", {}, icon = Weave.icons.add)
                WeaveButton("Open", {}, kind = WeaveButtonKind.Secondary, trailingIcon = Weave.icons.external)
                WeaveButton("Continue", {}, icon = Weave.icons.check, trailingIcon = Weave.icons.forward)
                WeaveButton("Finish", {}, size = WeaveButtonSize.Large, icon = Weave.icons.check, trailingIcon = Weave.icons.forward)
            }
        }
        DemoSection("States") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), itemVerticalAlignment = Alignment.CenterVertically) {
                // The label keeps its place while the spinner turns, so the row never jumps.
                WeaveButton("Save project", { saving = true }, loading = saving, icon = Weave.icons.add, trailingIcon = Weave.icons.forward)
                WeaveButton("Done", { saving = false }, kind = WeaveButtonKind.Text, enabled = saving)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveButton("Disabled", {}, enabled = false)
                WeaveButton("Disabled", {}, kind = WeaveButtonKind.Secondary, enabled = false)
                WeaveButton("Disabled", {}, kind = WeaveButtonKind.Text, enabled = false)
            }
        }
        DemoSection("Full width") {
            WeaveButton("Continue", {}, fullWidth = true)
            WeaveButton("Add a payment method", {}, kind = WeaveButtonKind.Secondary, fullWidth = true, icon = Weave.icons.add)
            WeaveButton("Place order", {}, size = WeaveButtonSize.Large, fullWidth = true)
        }
    }
}

