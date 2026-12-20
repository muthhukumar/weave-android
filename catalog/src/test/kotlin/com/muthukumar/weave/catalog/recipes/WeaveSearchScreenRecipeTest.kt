package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The search recipe renders everywhere, and searching, scopes, paging, recents and retry work in it. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private fun field() = compose.onNode(hasSetTextAction(), useUnmergedTree = true)

    private fun search(text: String) {
        field().performTextInput(text)
        compose.waitForIdle()
        field().performImeAction()
        compose.waitForIdle()
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveSearchScreenRecipe(delayMillis = 0) }

    @Test
    fun searchingShowsHighlightedResultsWithScopeCounts() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSearchScreenRecipe(delayMillis = 0) }
        search("chai")
        compose.onNodeWithTag("recipe-hit-11").assertIsDisplayed()
        val row = compose.onNodeWithTag("recipe-hit-11").fetchSemanticsNode().config[SemanticsProperties.Text]
        assertEquals(
            listOf("Chai tapri near Jayanagar — best prices", "Notes · Saved notes"),
            row.map { it.text },
        )
        assertTrue("the highlighted matches are spoken unmarked", row.all { it.spanStyles.isEmpty() })
        val people = compose.onNodeWithTag("weave-scope-3").fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
        assertEquals("People, 0", people)
        val notes = compose.onNodeWithTag("weave-scope-2").fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
        assertEquals("Notes, 1", notes)
    }

    @Test
    fun pagingLoadsTheLaterPagesToTheEnd() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSearchScreenRecipe(delayMillis = 0) }
        search("a")
        compose.onNodeWithTag("recipe-hit-1").assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(11)
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(17)
        compose.waitForIdle()
        compose.onNodeWithTag("recipe-hit-20").assertIsDisplayed()
        compose.onNodeWithText("You're all caught up").assertIsDisplayed()
    }

    @Test
    fun recentsCanBeRemovedAndCleared() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSearchScreenRecipe(delayMillis = 0) }
        compose.onNodeWithText("pay electricity bill").assertIsDisplayed()
        compose.onNodeWithContentDescription("Remove pay electricity bill from recents").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("pay electricity bill").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Clear").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("tamil class notes").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theFailingQueryWorksOnRetry() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSearchScreenRecipe(delayMillis = 0) }
        search("passport")
        compose.onNodeWithText("Couldn't load").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("recipe-hit-3").assertIsDisplayed()
    }

    @Test
    fun choosingAScopeFiltersTheResults() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSearchScreenRecipe(delayMillis = 0) }
        search("pay")
        compose.onNodeWithTag("recipe-hit-1").assertIsDisplayed()
        compose.onNodeWithTag("weave-scope-2").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("recipe-hit-13").assertIsDisplayed()
        compose.onNodeWithTag("recipe-hit-1").assertDoesNotExist()
    }

    @Test
    fun tappingAResultSuggestionOpensItWithoutSearching() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSearchScreenRecipe(delayMillis = 0) }
        field().performTextInput("suresh")
        compose.waitForIdle()
        compose.onNodeWithTag("weave-suggestion-0").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("recipe-opened").assertIsDisplayed()
        compose.onNodeWithTag("recipe-hit-15").assertDoesNotExist()
    }
}