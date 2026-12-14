package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveSkeleton demo composes in every theme, and showing the content brings its words back. */
@RunWith(RobolectricTestRunner::class)
class WeaveSkeletonDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveSkeletonDemo() }

    @Test
    fun showingTheContentHidesTheCoveredRowsNoMore() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSkeletonDemo() }
        compose.waitForIdle()
        assertTrue("the covered row is hidden from accessibility", isHidden("Book the train to Chennai"))
        assertTrue(compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size >= 1)
        compose.onNodeWithText("Show content").performClick()
        compose.waitForIdle()
        assertTrue("uncovered, the row is back", !isHidden("Book the train to Chennai"))
        assertEquals(0, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
    }

    /** True when the text's node or a semantics ancestor of it is hidden from accessibility. */
    private fun isHidden(text: String): Boolean {
        var node: androidx.compose.ui.semantics.SemanticsNode? =
            compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        while (node != null) {
            if (node.config.contains(SemanticsProperties.HideFromAccessibility)) return true
            node = node.parent
        }
        return false
    }
}
