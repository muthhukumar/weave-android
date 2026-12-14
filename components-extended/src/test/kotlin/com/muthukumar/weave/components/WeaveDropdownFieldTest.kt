package com.muthukumar.weave.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The field-shaped choice: its look, and the value it shows. */
@RunWith(RobolectricTestRunner::class)
class WeaveDropdownFieldTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun dropdown() = compose.weaveSnapshot("WeaveDropdownField", weaveVariants(TestThemes.all)) {
        WeaveDropdownField("Weekly", {}, label = "Repeat")
    }
    /** The current choice is on the field at rest, changes with the selection, and shares the chevron's centreline. */
    @Test
    fun dropdownShowsItsValueAndTheNextOne() {
        var repeat by mutableStateOf<String?>(null)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveDropdownField(repeat, { repeat = "Weekly" }, label = "Repeat", placeholder = "Never") }
        }
        compose.onNodeWithText("Never").assertIsDisplayed().performClick()
        compose.onNodeWithText("Weekly").assertIsDisplayed()
        compose.onNodeWithText("Never").assertDoesNotExist()
        val text = compose.onNodeWithText("Weekly", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val chevron = compose.onNodeWithTag(DROPDOWN_CHEVRON_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(text.center.y, chevron.center.y, 1f)
        assertTrue("the text has room to show: $text", text.width > 20f)
    }
}
