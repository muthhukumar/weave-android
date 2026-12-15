package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveProgressBar demo composes in every theme, and its unknown bar hands over to a known one. */
@RunWith(RobolectricTestRunner::class)
class WeaveProgressBarDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveProgressBarDemo() }

    @Test
    fun findingTheSizeHandsOverTo40Percent() {
        compose.setWeaveContent(reduceMotion = true) { WeaveProgressBarDemo() }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithText("Finding the size", useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNodeWithText("Size found: 40%").performClick()
        compose.waitForIdle()
        assertEquals("the 40% bar and the buffered 40% bar", 2, compose.onAllNodesWithText("40%", useUnmergedTree = true).fetchSemanticsNodes().size)
    }
}
