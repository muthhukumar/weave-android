package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The expandable card and the quiet disclosure line. */
@RunWith(RobolectricTestRunner::class)
class WeaveAccordionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun expandables() = compose.weaveSnapshot("WeaveAccordion", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveAccordion("Week 1", expanded = true, onExpandedChange = {}, subtitle = "3 of 6", progress = 0.5f) { WeaveText("Read chapter 1") }
            WeaveAccordion("Week 2", expanded = false, onExpandedChange = {}) { WeaveText("Hidden") }
            WeaveDisclosureRow("Ran 4 commands", expanded = true, onExpandedChange = {}) { WeaveText("git status", style = Weave.type.mono) }
        }
    }
    @Test
    fun accordionOpensItsBody() {
        var open by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveAccordion("Week 1", open, { open = it }) { WeaveText("Body") } }
        }
        compose.onNodeWithText("Body").assertDoesNotExist()
        compose.onNodeWithText("Week 1").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Body").assertExists()
    }
}
