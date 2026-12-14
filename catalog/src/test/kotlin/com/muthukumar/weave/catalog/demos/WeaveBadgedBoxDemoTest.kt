package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveBadgedBox demo composes in every theme and its count buttons still work. */
@RunWith(RobolectricTestRunner::class)
class WeaveBadgedBoxDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveBadgedBoxDemo() }

    /** The count is the demo's own state, and the badge follows it: four, then none. */
    @Test
    fun itsButtonsChangeTheCount() {
        compose.setWeaveContent { WeaveBadgedBoxDemo() }
        assertBadgeSays("3 new")
        compose.onNodeWithText("Add one").performClick()
        assertBadgeSays("4 new")
        compose.onNodeWithText("Clear").performClick()
        // No count left: the icon is bare and says only what it is.
        assertEquals("nothing is announced beside the name", 0, compose.onAllNodesWithContentDescription("4 new").fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("Messages").assertExists()
    }

    /** The demo names the content only ("Inbox"); the badge adds the count to the same node. */
    private fun assertBadgeSays(count: String) {
        compose.onNodeWithContentDescription("Messages").assert(
            SemanticsMatcher("the badge says $count") { node ->
                node.config[SemanticsProperties.ContentDescription].any { it == count }
            },
        )
    }
}
