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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Fields, toggles, choices and pickers. */
@RunWith(RobolectricTestRunner::class)
class WeaveInputsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun fields() = compose.weaveSnapshot("WeaveTextField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveTextField("", {}, label = "Title", placeholder = "What needs doing?", helper = "Keep it short")
            WeaveTextField("ab", {}, label = "Name", error = "At least 3 letters")
            WeaveSearchField("milk", {})
            WeaveDropdownField("Weekly", {}, label = "Repeat")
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
    fun pickers() = compose.weaveSnapshot("WeavePickers", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveSlider(0.4f, {})
            WeaveStepper(3, {})
            WeaveDayPicker(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), {})
            WeaveSwatchPicker(
                listOf(
                    WeaveSwatch("Light", listOf(Weave.colors.background, Weave.colors.accent)),
                    WeaveSwatch("Dark", listOf(Weave.colors.text, Weave.colors.accent)),
                ),
                selected = 0,
                onSelect = {},
            )
        }
    }

    @Test
    fun radioList() = compose.weaveSnapshot("WeaveRadioList", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveGroup { WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }, subtitle = { o -> "Follows the device".takeIf { o == "System" } }) }
    }

    @Test
    fun switchAndStepperReportChanges() {
        var on by mutableStateOf(false)
        var n by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveSwitch(on, { on = it }, Modifier.testTag("switch"))
                    WeaveStepper(n, { n = it }, range = 0..1)
                }
            }
        }
        compose.onNodeWithTag("switch").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("0").assertExists()
        compose.onNode(androidx.compose.ui.test.hasContentDescription("Increase")).performClick()
        compose.onNode(androidx.compose.ui.test.hasContentDescription("Increase")).performClick()
        assertEquals(1, n) // capped at the end of the range
    }

    @Test
    fun datePickersOpenInADialog() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDatePicker(visible = true, onDismiss = {}, onConfirm = {})
                WeaveTimePicker(visible = true, onDismiss = {}, onConfirm = { _, _ -> })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Pick a date").assertExists()
        compose.onNodeWithText("Pick a time").assertExists()
    }
}
