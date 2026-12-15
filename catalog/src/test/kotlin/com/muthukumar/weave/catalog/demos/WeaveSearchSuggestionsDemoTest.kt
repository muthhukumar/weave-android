package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The search suggestions demo renders in every theme and its field, fill, remove, clear and bring-back work. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchSuggestionsDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSearchSuggestionsDemo() } }

    @Test
    fun theFieldFiltersSuggestionsAndFillCopiesWithoutSelecting() {
        compose.setWeaveContent { ScrollableDemo { WeaveSearchSuggestionsDemo() } }
        compose.waitForIdle()
        val field = compose.onNode(hasSetTextAction())
        field.requestFocus()
        field.performTextInput("chai")
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("chai tapri Indiranagar").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("biryani near Indiranagar").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithContentDescription("Put chai tapri Indiranagar in the search field").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Filled: chai tapri Indiranagar").assertExists()
        assertEquals(
            "chai tapri Indiranagar",
            compose.onNode(hasSetTextAction()).fetchSemanticsNode().config[SemanticsProperties.EditableText].text,
        )
    }

    @Test
    fun aRecentCanBeRemovedAndTheRestClearedAndBroughtBack() {
        compose.setWeaveContent { ScrollableDemo { WeaveSearchSuggestionsDemo() } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Remove water the plants from recents").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("water the plants").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Clear").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Recent").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("chai near Jayanagar").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Bring back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("chai near Jayanagar").assertExists()
        compose.onNodeWithText("pay ₹1,240 electricity bill").assertExists()
    }

    @Test
    fun selectingASuggestionSaysWhatWasSelected() {
        compose.setWeaveContent { ScrollableDemo { WeaveSearchSuggestionsDemo() } }
        compose.waitForIdle()
        compose.onNodeWithText("Chai Point, MG Road").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Selected: Chai Point, MG Road").assertExists()
    }
}
