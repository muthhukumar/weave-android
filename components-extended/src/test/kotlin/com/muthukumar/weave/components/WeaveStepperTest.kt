package com.muthukumar.weave.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The stepper stops at the ends of its range. */
@RunWith(RobolectricTestRunner::class)
class WeaveStepperTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun stepperStopsAtTheEndOfItsRange() {
        var n by mutableStateOf(0)
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveStepper(n, { n = it }, range = 0..1) } }
        compose.onNodeWithText("0").assertExists()
        compose.onNode(hasContentDescription("Increase")).performClick()
        compose.onNode(hasContentDescription("Increase")).performClick()
        assertEquals(1, n)
    }
}
