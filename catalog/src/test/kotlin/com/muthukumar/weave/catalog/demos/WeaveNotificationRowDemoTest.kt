package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's own scrolling column, which is what the page gives it (see `ComponentPage`). */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveNotificationRow demo composes in every theme, marks read, runs actions safely and dismisses from the list. */
@RunWith(RobolectricTestRunner::class)
class WeaveNotificationRowDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveNotificationRowDemo() } }

    @Test
    fun tappingAnUnreadRowMarksItRead() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveNotificationRowDemo() } }
        compose.onNodeWithText("Read state: unread").assertExists()
        compose.onNodeWithText("Priya shared the October budget").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Read state: read").assertExists()
    }

    @Test
    fun tappingAnActionRunsItWithoutOpeningTheRow() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveNotificationRowDemo() } }
        compose.onNodeWithText("Last action: None · Row opens: 0").assertExists()
        compose.onNodeWithText("Accept").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Last action: Accepted · Row opens: 0").assertExists()
        compose.onNodeWithText("Design review moved to 4:00").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Last action: Accepted · Row opens: 1").assertExists()
    }

    @Test
    fun theDismissActionRemovesANoticeFromTheList() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveNotificationRowDemo() } }
        compose.onNodeWithText("Daily standup notes").assertExists()
        val row = compose.onNodeWithText("Daily standup notes").fetchSemanticsNode()
        val dismiss = requireNotNull(
            row.config.getOrNull(SemanticsActions.CustomActions)?.firstOrNull { it.label == "Dismiss" },
        ) { "the swipeable notice offers Dismiss" }
        assertTrue(dismiss.action())
        compose.waitForIdle()
        compose.onNodeWithText("Daily standup notes").assertDoesNotExist()
    }
}
