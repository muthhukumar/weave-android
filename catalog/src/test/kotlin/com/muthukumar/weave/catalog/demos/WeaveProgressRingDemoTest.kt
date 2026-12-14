package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveProgressRing demo composes in every theme: 42%, 99% and 100% known, the rest unknown or centred. */
@RunWith(RobolectricTestRunner::class)
class WeaveProgressRingDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveProgressRingDemo() }

    @Test
    fun knownRingsShowTheirWholePercents() {
        compose.setWeaveContent(reduceMotion = true) { WeaveProgressRingDemo() }
        compose.waitForIdle()
        // One % digit node per known ring (42%, 99% and 100%); the unknown and numberless rings have none.
        assertEquals(3, compose.onAllNodesWithText("%", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(2, compose.onAllNodesWithText("3/5", useUnmergedTree = true).fetchSemanticsNodes().size)
    }
}
