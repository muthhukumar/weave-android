package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Fields, toggles and choices. */
@RunWith(RobolectricTestRunner::class)
class WeaveInputsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun fields() = compose.weaveSnapshot("WeaveTextField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveTextField("", {}, label = "Title", placeholder = "What needs doing?", helper = "Keep it short")
            WeaveTextField("ab", {}, label = "Name", error = "At least 3 letters")
            WeaveSearchField("milk", {})
        }
    }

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
            }
            WeaveSegmented(listOf("Day", "Week", "Month"), 1, {})
        }
    }

    @Test
    fun radioList() = compose.weaveSnapshot("WeaveRadioList", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveGroup { WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }, subtitle = { o -> "Follows the device".takeIf { o == "System" } }) }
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
