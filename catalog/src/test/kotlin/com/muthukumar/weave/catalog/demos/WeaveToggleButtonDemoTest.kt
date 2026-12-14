package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's own scrolling column, which is what the page gives it (see `ComponentPage`). */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveToggleButton demo composes in every theme and its toggle changes the words it shows. */
@RunWith(RobolectricTestRunner::class)
class WeaveToggleButtonDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveToggleButtonDemo() } }

    /** Following says "Following" everywhere that toggle is drawn, and going back says "Follow" again. */
    @Test
    fun itsToggleChangesItsLabel() {
        compose.setWeaveContent { ScrollableDemo { WeaveToggleButtonDemo() } }
        val before = compose.onAllNodesWithText("Following").fetchSemanticsNodes().size
        compose.onAllNodesWithText("Follow")[0].performClick()
        compose.waitForIdle()
        // The labels row and the three sizes share the demo's one state.
        assertEquals(before + 4, compose.onAllNodesWithText("Following").fetchSemanticsNodes().size)
        compose.onAllNodesWithText("Following")[0].performClick()
        compose.waitForIdle()
        assertEquals("and back to Follow", before, compose.onAllNodesWithText("Following").fetchSemanticsNodes().size)
    }
}