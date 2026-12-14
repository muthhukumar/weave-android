package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The option sheet reports the pick. */
@RunWith(RobolectricTestRunner::class)
class WeaveOptionSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun optionSheetReportsThePick() {
        var picked: String? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", listOf("English", "Tamil"), "English", { picked = it }, { it })
            }
        }
        compose.onNodeWithText("Tamil").performClick()
        assertEquals("Tamil", picked)
    }
}
