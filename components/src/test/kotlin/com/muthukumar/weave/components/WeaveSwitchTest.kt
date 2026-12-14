package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The switch: its look in every theme and the state it reports. */
@RunWith(RobolectricTestRunner::class)
class WeaveSwitchTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun toggles() = compose.weaveSnapshot("WeaveSwitch", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row {
                WeaveSwitch(true, {})
                WeaveSwitch(false, {})
                WeaveSwitch(true, {}, enabled = false)
                WeaveSearchField("", {}, collapsible = true)
            }
            Row {
                WeaveCheckbox(true, {}, label = "Done")
                WeaveCheckbox(false, {}, label = "Todo")
            }
            WeaveChipRow {
                WeaveChip("All", selected = true, onClick = {})
                WeaveChip("Open", selected = false, onClick = {}, icon = Weave.icons.clock)
                WeaveChip("Work", selected = false, onClick = {}, leading = {
                    WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
                })
            }
            WeaveSegmented(listOf("Day", "Week", "Month"), 1, {})
        }
    }
    @Test
    fun switchReportsChanges() {
        var on by mutableStateOf(false)
            compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSwitch(on, { on = it }, Modifier.testTag("switch"))
            }
        }
        compose.onNodeWithTag("switch").assertIsOff().performClick().assertIsOn()
    }
}
