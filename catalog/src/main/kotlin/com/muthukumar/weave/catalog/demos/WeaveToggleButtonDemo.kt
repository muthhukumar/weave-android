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
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveToggleButton

/** The catalog demo of [WeaveToggleButton]: a label that says the state, with and without an icon, every size. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeaveToggleButtonDemo() {
    var following by remember { mutableStateOf(false) }
    var subscribed by remember { mutableStateOf(true) }
    var saved by remember { mutableStateOf(false) }
    val gap = Weave.space.space3
    val rowGap = Weave.space.space2
    DemoColumn {
        DemoSection("Labels") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(rowGap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following")
                WeaveToggleButton("Subscribe", subscribed, { subscribed = it }, checkedText = "Subscribed")
                WeaveToggleButton("Save", saved, { saved = it }, checkedText = "Saved")
            }
        }
        DemoSection("With an icon") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(rowGap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveToggleButton(
                    "Save",
                    saved,
                    { saved = it },
                    checkedText = "Saved",
                    icon = Weave.icons.bookmark,
                    checkedIcon = Weave.icons.check,
                )
                WeaveToggleButton(
                    "Alerts",
                    checked = true,
                    onCheckedChange = {},
                    checkedText = "Alerts on",
                    icon = Weave.icons.bell,
                )
            }
        }
        DemoSection("Sizes") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(rowGap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following", size = WeaveButtonSize.Small)
                WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following")
                WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following", size = WeaveButtonSize.Large)
            }
        }
        DemoSection("States") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(rowGap), itemVerticalAlignment = Alignment.CenterVertically) {
                WeaveToggleButton("Follow", checked = false, onCheckedChange = {})
                WeaveToggleButton("Following", checked = true, onCheckedChange = {})
                WeaveToggleButton("Follow", checked = false, onCheckedChange = {}, enabled = false)
                WeaveToggleButton("Following", checked = true, onCheckedChange = {}, enabled = false)
            }
        }
    }
}