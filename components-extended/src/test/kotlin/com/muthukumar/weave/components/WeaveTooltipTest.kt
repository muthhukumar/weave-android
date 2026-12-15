package com.muthukumar.weave.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The tooltip in every theme, and the frame its window leaves on. */
@RunWith(RobolectricTestRunner::class)
class WeaveTooltipTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun tooltip() = compose.weaveSnapshot("WeaveTooltip", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveTooltip("Pin to top") { WeaveIcon(Weave.icons.pin, "Pin") }
    }

    /** Open, which the sheet above never shows: plain ink on its ground, no border and no shadow. */
    @Test
    fun openTooltip() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveTooltip("Pin to top", Modifier.testTag("anchor")) { WeaveIcon(Weave.icons.pin, "Pin") }
            }
        }
        compose.onNodeWithTag("anchor").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNode(isPopup()).captureRoboImage("src/test/snapshots/WeaveTooltip/open.png")
    }

    /**
     * The frame the tooltip's window goes away on: the count starts at the pause, so it carries the rest of the hold
     * plus the exit. Measured on the code the primitives were moved from it was 88, and it is 88 after: it may not grow.
     */
    @Test
    fun aClosingTooltipLeavesOnTheFrameItAlwaysHas() {
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveTooltip("Pin to top", Modifier.testTag("anchor")) { WeaveIcon(Weave.icons.pin, "Pin") }
            }
        }
        compose.onNodeWithTag("anchor").performTouchInput { longClick() }
        compose.waitForIdle()
        assertTrue("the long press shows it", compose.onAllNodes(isPopup()).fetchSemanticsNodes().isNotEmpty())
        compose.mainClock.autoAdvance = false
        var frames = 0
        val window: SemanticsMatcher = isPopup()
        while (compose.onAllNodes(window, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() && frames < 500) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        assertEquals(88, frames)
    }
}
