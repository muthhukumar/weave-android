package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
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
        compose.onNodeWithContentDescription("Inbox, 3 new").assertExists()
        compose.onNodeWithText("Add one").performClick()
        compose.onNodeWithContentDescription("Inbox, 4 new").assertExists()
        compose.onNodeWithText("Clear").performClick()
        compose.onNodeWithContentDescription("Inbox, nothing new").assertExists()
        assertTrue(compose.onAllNodesWithContentDescription("Inbox, 8 new").fetchSemanticsNodes().isEmpty())
    }
}
