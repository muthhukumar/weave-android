package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The saved views demo renders in every theme; its views select, save, rename and delete. */
@RunWith(RobolectricTestRunner::class)
class WeaveSavedViewsDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSavedViewsDemo() } }

    @Test
    fun aViewSelectsAndTappingTheChosenOneAgainClearsIt() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveSavedViewsDemo() } }
        compose.waitForIdle()
        compose.onNodeWithText("Selected: Overdue").assertExists()
        compose.onNodeWithContentDescription("Chai, 2").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Selected: Chai").assertExists()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithContentDescription("Chai, 2").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("No view selected").assertExists()
    }

    @Test
    fun saveViewAddsAndSelectsAView() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveSavedViewsDemo() } }
        compose.waitForIdle()
        compose.onNodeWithText("Save view").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("New view, 0").assertExists()
        compose.onNodeWithText("Selected: New view").assertExists()
    }

    @Test
    fun deleteInTheContextMenuRemovesTheView() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveSavedViewsDemo() } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Overdue, 4").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("No view selected").assertExists()
        compose.onAllNodesWithText("Overdue 4", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun renameInTheContextMenuRenamesTheView() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveSavedViewsDemo() } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Chai, 2").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Rename").performClick()
        compose.waitForIdle()
        val field = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
        field.requestFocus()
        field.performTextReplacement("This month")
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("This month, 2").assertExists()
    }
}
