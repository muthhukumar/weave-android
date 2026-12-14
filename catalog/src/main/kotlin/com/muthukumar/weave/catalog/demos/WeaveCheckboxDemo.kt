package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.state.ToggleableState
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveCheckbox

/** The catalog demo of [WeaveCheckbox]: on, off, indeterminate, error and disabled states, with labels. */
@Composable
internal fun WeaveCheckboxDemo() {
    var remember by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf(ToggleableState.Indeterminate) }
    var accepted by remember { mutableStateOf(false) }
    DemoColumn {
        DemoSection("Checkboxes") {
            WeaveCheckbox(remember, { remember = it }, label = "Remember this device")
            WeaveCheckbox(
                selected,
                {
                    selected = when (selected) {
                        ToggleableState.On -> ToggleableState.Off
                        ToggleableState.Off -> ToggleableState.On
                        ToggleableState.Indeterminate -> ToggleableState.On
                    }
                },
                label = "Select all downloads",
            )
            WeaveCheckbox(false, {}, label = "Download over mobile data")
        }
        DemoSection("Error") {
            WeaveCheckbox(accepted, { accepted = it }, label = "Accept the terms and privacy policy", error = !accepted)
        }
        DemoSection("States") {
            WeaveCheckbox(true, {}, label = "On")
            WeaveCheckbox(false, {}, label = "Off")
            WeaveCheckbox(ToggleableState.Indeterminate, {}, label = "Indeterminate")
            WeaveCheckbox(false, {}, label = "Error", error = true)
            WeaveCheckbox(true, {}, label = "Disabled on", enabled = false)
            WeaveCheckbox(false, {}, label = "Disabled off", enabled = false)
            WeaveCheckbox(ToggleableState.Indeterminate, {}, label = "Disabled mixed", enabled = false)
        }
    }
}
