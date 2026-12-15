package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's own scrolling column, which is what the page gives it (see `ComponentPage`). */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveButton demo composes in every theme, and its loading button keeps its width and says what it is doing. */
@RunWith(RobolectricTestRunner::class)
class WeaveButtonDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveButtonDemo() } }

    /** Saving is shown without moving anything: the label stays, the button is as wide as it was, and it is disabled. */
    @Test
    fun savingKeepsTheButtonInPlaceAndSaysSo() {
        compose.setWeaveContent { ScrollableDemo { WeaveButtonDemo() } }
        val before = compose.onNodeWithText("Save project").getBoundsInRoot().width
        compose.onNodeWithText("Save project").performClick()
        compose.waitForIdle()
        assertEquals("the button is as wide as it was", before, compose.onNodeWithText("Save project").getBoundsInRoot().width)
        compose.onNodeWithText("Save project").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Loading"))
        compose.onNodeWithText("Save project").assert(SemanticsMatcher("disabled") { it.config.contains(SemanticsProperties.Disabled) })
        // The demo's reset is only usable while it is saving.
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()
        assertFalse("nothing says Loading any more", compose.onNodeWithText("Save project").fetchSemanticsNode().config.contains(SemanticsProperties.StateDescription))
    }
}