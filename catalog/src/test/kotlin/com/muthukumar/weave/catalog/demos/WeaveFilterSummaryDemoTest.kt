package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

/** The WeaveFilterSummary demo composes in every theme, its filters really narrow the tasks, and both styles work. */
@RunWith(RobolectricTestRunner::class)
class WeaveFilterSummaryDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveFilterSummaryDemo() } }

    /** Removing or adding a filter really changes the task list, and clearing hides the summary. */
    @Test
    fun itsFiltersReallyFilterTheTasks() {
        compose.setWeaveContent { ScrollableDemo { WeaveFilterSummaryDemo() } }
        compose.onNodeWithText("2 of 5 tasks").assertExists()
        compose.onNodeWithContentDescription("Filters, 2 active").assertExists()
        // Opening the chooser and adding "வீடு" narrows the two matching tasks to one.
        compose.onNodeWithContentDescription("Filters, 2 active").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("வீடு").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("1 of 5 tasks").assertExists()
        compose.onNodeWithContentDescription("Filters, 3 active").assertExists()
        // Removing a filter chip takes its filter off the list again.
        compose.onNode(hasText("Due today") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Filters, 2 active").assertExists()
        // Clear empties the filters and the summary takes no room.
        compose.onAllNodesWithText("Clear")[0].performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("5 of 5 tasks").assertExists()
        compose.onAllNodesWithContentDescription("Filters, 2 active").assertCountEquals(0)
    }

    /** The link style shows the count, opens the chooser from the count, and clears from "Clear". */
    @Test
    fun bothStylesWorkAndTheLinkOpensTheChooser() {
        compose.setWeaveContent { ScrollableDemo { WeaveFilterSummaryDemo() } }
        compose.onNodeWithText("Link").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("2 filters").assertExists()
        compose.onNodeWithText("2 filters").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Due today").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("1 filter")[0].assertExists()
        compose.onAllNodesWithText("Clear")[0].performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("5 of 5 tasks").assertExists()
        compose.onAllNodesWithText("2 filters").assertCountEquals(0)
    }
}
