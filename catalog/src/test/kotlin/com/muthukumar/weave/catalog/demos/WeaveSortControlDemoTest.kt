package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveSortControl demo composes in every theme, the arrow flips the tasks, and the menu sorts by another key. */
@RunWith(RobolectricTestRunner::class)
class WeaveSortControlDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSortControlDemo() } }

    @Test
    fun theArrowFlipsTheOrderAndTheMenuSortsByAnotherOption() {
        compose.setWeaveContent { ScrollableDemo { WeaveSortControlDemo() } }
        val firstAscending = compose.onNodeWithText("Call कविता about renewal").getBoundsInRoot().top
        val lastAscending = compose.onNodeWithText("Buy groceries for வீடு").getBoundsInRoot().top
        assertTrue("due date ascending starts with the task due today", firstAscending < lastAscending)
        compose.onNodeWithContentDescription("Change to descending").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Sort by Due date, descending").assertExists()
        val firstDescending = compose.onNodeWithText("Buy groceries for வீடு").getBoundsInRoot().top
        val lastDescending = compose.onNodeWithText("Call कविता about renewal").getBoundsInRoot().top
        assertTrue("descending starts with the last task", firstDescending < lastDescending)
        compose.onNodeWithContentDescription("Sort by Due date, descending").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Priority").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Sort by Priority, descending").assertExists()
    }
}
