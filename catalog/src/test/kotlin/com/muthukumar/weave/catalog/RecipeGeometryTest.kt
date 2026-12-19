package com.muthukumar.weave.catalog

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.catalog.recipes.FormRecipe
import com.muthukumar.weave.catalog.recipes.SettingsRecipe
import com.muthukumar.weave.catalog.recipes.StatesRecipe
import com.muthukumar.weave.catalog.recipes.sampleTasks
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Grouped rows keep one rhythm on real screens (the test screen is mdpi: 1 px = 1 dp). */
@RunWith(RobolectricTestRunner::class)
class RecipeGeometryTest {
    @get:Rule val compose = createComposeRule()

    private fun textBounds(text: String): Rect = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun bounds(matcher: SemanticsMatcher): Rect = compose.onNode(matcher).fetchSemanticsNode().boundsInRoot

    /** Settings: same insets on both sides of every row, same row height, and no oversized gap around the slider. */
    @Test
    fun settingsRowsShareTheirInsetsAndRhythm() {
        compose.setContent { WeaveTheme(catalogThemes.first(), reduceMotion = true) { SettingsRecipe {} } }
        val theme = bounds(hasText("Theme")) // a tappable row: its node is the whole row
        val inset = 16f
        val slider = bounds(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
        assertEquals("slider start", theme.left + inset, slider.left, 0f)
        assertEquals("slider end", theme.right - inset, slider.right, 0f)
        val switch = bounds(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        assertEquals("switch end", theme.right - inset, switch.right, 0f)
        assertEquals("titles start together", textBounds("Theme").left, textBounds("Text size").left, 0f)
        assertEquals("the conditional row lines up with the rest", textBounds("Theme").left, textBounds("Quiet hours").left, 0f)

        assertEquals("a row is 56 tall", 56f, theme.height, 0f)
        for (row in listOf("Export", "Delete account")) assertEquals(row, 56, compose.onNode(hasText(row)).fetchSemanticsNode().size.height)
        // The title of the slider's row sits where a title sits in every row: 28 below the row's top (2 is the gap).
        assertEquals("Text size title", theme.bottom + 2 + 28, textBounds("Text size").center.y, 1f)
        // The thumb is 19 of the slider's 48, so this leaves 14 of space above it and 14 below.
        assertEquals("slider follows its title's line", theme.bottom + 2 + 48, slider.top, 1f)
        val nextHeader = textBounds("Notifications")
        // The row keeps 12 under its control, the same as every row keeps above its title.
        assertEquals("12 under the slider", textBounds("Appearance").top - bounds(hasText("Ada Lovelace")).bottom + 12, nextHeader.top - slider.bottom, 1f)
    }

    /** Inbox: rows keep one pitch and one start, and loading rows are exactly as tall as the rows they stand for. */
    @Test
    fun inboxRowsKeepTheirPlaceWhileLoading() {
        compose.setContent { WeaveTheme(catalogThemes.first(), reduceMotion = true) { StatesRecipe {} } }
        fun titles() = sampleTasks.take(4).map { textBounds(it.title) }
        compose.onNodeWithText("Loading").performClick()
        val loading = titles()
        compose.onNodeWithText("Content").performClick()
        compose.waitForIdle()
        val content = titles()
        assertEquals(loading, content)
        assertEquals("one start", 1, content.map { it.left }.distinct().size)
        assertEquals("one pitch", 1, content.zipWithNext { a, b -> b.top - a.top }.distinct().size)
    }

    /** Create task: the form opens over the list, its menu over the form, and what is picked shows in the field. */
    @Test
    fun createTaskPicksValidatesAndCreates() {
        compose.setContent { WeaveTheme(catalogThemes.first(), reduceMotion = true) { FormRecipe {} } }
        compose.onNodeWithText("New task").performClick()
        compose.onNodeWithText("Create").performClick()
        compose.onNodeWithText("Give the task a title").assertExists()
        compose.onNode(hasSetTextAction() and hasText("What needs doing?")).performTextInput("Water the plants")
        compose.onNodeWithText("Inbox").performClick()
        compose.onNodeWithText("Errands").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Errands").assertExists()
        compose.onNodeWithText("Create").performClick()
        compose.mainClock.advanceTimeBy(3_000)
        compose.onNodeWithText("Water the plants").assertExists()
        compose.onNodeWithText("Create").assertDoesNotExist()
    }
}
