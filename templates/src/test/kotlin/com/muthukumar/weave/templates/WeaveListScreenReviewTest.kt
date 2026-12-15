package com.muthukumar.weave.templates

import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.rememberWeaveSelectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Faults found in the review of W4-02. */
@RunWith(RobolectricTestRunner::class)
class WeaveListScreenReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun tasks(count: Int) = (1..count).map { ListTask(it, "Task number $it", "Today") }

    /** A refresh or a new search after the last page: the app goes from End straight to Idle with a first page. */
    @Test
    fun pagingStartsAgainWhenARefreshTurnsTheEndBackToIdle() {
        var items by mutableStateOf(tasks(30))
        var load by mutableStateOf<WeaveLoadState>(WeaveLoadState.End)
        var asked = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen("Tasks", items, { it.id }, loadState = load, onLoadMore = { asked++ }, item = { t, _ -> WeaveListRow(t.title) })
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.waitForIdle()
        assertEquals(0, asked)
        compose.runOnIdle { items = tasks(25); load = WeaveLoadState.Idle }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(24)
        compose.waitForIdle()
        assertEquals("the new list has a next page", 1, asked)
    }

    @Test
    fun aListTheAppChangesInPlaceShowsItsNewRows() {
        val items = mutableStateListOf(*tasks(2).toTypedArray())
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen("Tasks", items, { it.id }, item = { t, _ -> WeaveListRow(t.title) })
        }
        compose.runOnIdle { items += ListTask(9, "Added later", "Today") }
        compose.onNodeWithText("Added later").assertExists()
        compose.runOnIdle { items.removeAt(0) }
        assertEquals(0, compose.onAllNodesWithText("Task number 1").fetchSemanticsNodes().size)
    }

    @Test
    @Config(sdk = [30])
    fun backClearsTheSearchThenLeavesOnOlderAndroidToo() {
        var query by mutableStateOf("milk")
        var backs = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen("Tasks", tasks(3), { it.id }, query = query, onQueryChange = { query = it }, onBack = { backs++ }, item = { t, _ -> WeaveListRow(t.title) })
        }
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals("", query)
        assertEquals(0, backs)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, backs)
    }

    @Test
    fun anEmptyListCanBePulledToRefresh() {
        var refreshes = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen("Tasks", emptyList<ListTask>(), { it.id }, Modifier.testTag("screen"), onRefresh = { refreshes++ }, empty = { WeaveEmptyState("Nothing here") }, item = { t, _ -> WeaveListRow(t.title) })
        }
        compose.onNodeWithTag("screen").performTouchInput {
            down(Offset(centerX, height * 0.4f))
            repeat(12) { moveBy(Offset(0f, height * 0.04f), delayMillis = 8) }
            up()
        }
        compose.waitForIdle()
        assertEquals(1, refreshes)
    }

    @Test
    fun onAPhoneTheSelectionIsSaidOnce() {
        compose.setWeaveContent(reduceMotion = true) {
            val selection = rememberWeaveSelectionState<Any>()
            WeaveListScreen("Tasks", tasks(3), { it.id }, selection = selection, item = { t, selected ->
                WeaveListRow(t.title, Modifier.testTag("row-${t.id}"), checked = if (selection.active) selected else null, onClick = {}, onLongClick = { selection.enter(); selection.select(t.id) })
            })
        }
        compose.onNodeWithTag("row-1").performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithContentDescription("1 selected", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun withTalkBackScrollingDoesNotTakeTheFabAway() {
        val manager = compose.activity.getSystemService(AccessibilityManager::class.java)
        shadowOf(manager).setTouchExplorationEnabled(true)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen("Tasks", tasks(40), { it.id }, fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}), item = { t, _ -> WeaveListRow(t.title) })
        }
        compose.onNode(hasScrollToIndexAction()).performTouchInput {
            down(Offset(centerX, height * 0.8f))
            repeat(10) { moveBy(Offset(0f, -height * 0.05f), delayMillis = 16) }
            advanceEventTime(300)
            up()
        }
        compose.waitForIdle()
        val fab = compose.onNodeWithContentDescription("New task").fetchSemanticsNode()
        assertTrue("on the screen, or Android doesn't offer it: ${fab.boundsInRoot}", fab.boundsInRoot.height > 10f)
    }

    @Test
    fun aFabWithKeyboardFocusComesBackIntoView() {
        lateinit var modes: InputModeManager
        compose.setWeaveContent(reduceMotion = true) {
            modes = LocalInputModeManager.current
            WeaveListScreen("Tasks", tasks(40), { it.id }, fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}), item = { t, _ -> WeaveListRow(t.title) })
        }
        compose.onNode(hasScrollToIndexAction()).performTouchInput {
            down(Offset(centerX, height * 0.8f))
            repeat(10) { moveBy(Offset(0f, -height * 0.05f), delayMillis = 16) }
            advanceEventTime(300)
            up()
        }
        compose.waitForIdle()
        val button = compose.onNode(hasClickAction() and hasAnyDescendant(hasContentDescription("New task")) or (hasClickAction() and hasContentDescription("New task")))
        assertEquals("it has slid away", 0f, button.fetchSemanticsNode().boundsInRoot.height)
        compose.runOnIdle { modes.requestInputMode(InputMode.Keyboard) }
        button.requestFocus()
        compose.waitForIdle()
        assertTrue(button.fetchSemanticsNode().boundsInRoot.height > 10f)
    }
}
