package com.muthukumar.weave.catalog

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.muthukumar.weave.catalog.flows.SettingsSafetyFlow
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** In-app reduce motion reaches the screens inside the catalog's nested themes too: pushes stay still. */
@RunWith(RobolectricTestRunner::class)
class InAppReduceMotionPushTest {
    @get:Rule val compose = createComposeRule()

    private fun assertPushStaysStill(label: String, incomingText: String, scrollTo: String? = null) {
        compose.waitForIdle()
        if (scrollTo != null) {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(scrollTo))
            compose.waitForIdle()
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText(label).performClick()
        val positions = buildList {
            repeat(45) {
                compose.mainClock.advanceTimeByFrame()
                compose.onAllNodesWithText(incomingText).fetchSemanticsNodes().firstOrNull()?.let { add(it.positionInRoot.x) }
            }
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("$label: the incoming screen never appeared", positions.isNotEmpty())
        val travel = positions.max() - positions.min()
        assertTrue("$label: the screen moved horizontally by $travel px: $positions", travel <= 0.5f)
        val settled = compose.onAllNodesWithText(incomingText).fetchSemanticsNodes().first().positionInRoot.x
        assertTrue("$label: the screen starts at ${positions.first()}, settles at $settled", abs(positions.first() - settled) <= 0.5f)
    }

    @Test
    fun patternsScreenTransitionsStayStillUnderInAppReduceMotion() {
        val demo = demos.first { it.name == "Screen transitions" }
        compose.setWeaveContent(reduceMotion = true) { demo.content {} }
        assertPushStaysStill("Book dentist appointment", "Due Today")
    }

    @Test
    fun settingsSafetyFlowPushesStayStillUnderInAppReduceMotion() {
        compose.setWeaveContent(reduceMotion = true) { SettingsSafetyFlow() }
        assertPushStaysStill("About Saanvi", "Saanvi", scrollTo = "About Saanvi")
    }
}
