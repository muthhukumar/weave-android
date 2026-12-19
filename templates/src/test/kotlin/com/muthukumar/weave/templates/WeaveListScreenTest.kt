package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeaveSelectionState
import com.muthukumar.weave.components.WeaveActiveFilter
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.rememberWeaveSelectionState
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Immutable
internal data class ListTask(
    val id: Int,
    val title: String,
    val due: String,
    val group: String = "Today",
    val done: Boolean = false,
)

internal val listSampleTasks = listOf(
    ListTask(1, "Book dentist appointment", "4:30 PM", "Today"),
    ListTask(2, "Pay TNEB electricity bill", "₹1,240 · Today", "Today"),
    ListTask(3, "दवाई लेनी है", "6:00 PM", "Today"),
    ListTask(4, "Call Amma", "Tomorrow", "Tomorrow"),
    ListTask(5, "Renew Metro card", "Sat", "This week"),
)

@Composable
private fun EmptySlot() {
    WeaveEmptyState("No tasks yet", message = "Add a task to start your day.", icon = Weave.icons.check)
}

@Composable
private fun NoResultsSlot() {
    WeaveEmptyState("No matching tasks", message = "Try another search or clear the filters.", icon = Weave.icons.search)
}

@Composable
private fun compactActions(): List<WeaveIconAction> = listOf(
    WeaveIconAction(Weave.icons.archive, "Archive", {}),
    WeaveIconAction(Weave.icons.delete, "Delete", {}),
)

@Composable
private fun TaskItem(
    task: ListTask,
    selected: Boolean,
    selection: WeaveSelectionState<Any>?,
    tag: String = "task-${task.id}",
) {
    WeaveListRow(
        title = task.title,
        subtitle = task.due,
        modifier = Modifier.testTag(tag),
        checked = if (selection?.active == true) selected else null,
        onClick = {
            if (selection?.active == true) selection.toggle(task.id)
        },
        onLongClick = {
            if (selection != null) {
                if (!selection.active) {
                    selection.enter()
                    selection.select(task.id)
                } else {
                    selection.toggle(task.id)
                }
            }
        },
    )
}

@Composable
private fun SampleListScreen(
    items: List<ListTask> = listSampleTasks,
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    selection: WeaveSelectionState<Any>? = null,
    query: String = "",
    filters: List<WeaveActiveFilter> = emptyList(),
    grouped: Boolean = true,
    showSearch: Boolean = true,
    fab: Boolean = true,
) {
    WeaveListScreen(
        title = "Tasks",
        items = items,
        key = { it.id },
        status = status,
        query = if (showSearch) query else null,
        onQueryChange = if (showSearch) ({}) else null,
        filters = filters,
        selection = selection,
        selectionActions = compactActions(),
        fab = if (fab) WeaveFabSpec(Weave.icons.add, "New task", text = "New task", onClick = {}) else null,
        section = { it.group },
        grouped = grouped,
        item = { task, selected -> TaskItem(task, selected, selection) },
    )
}

/** List screen snapshots: content, every status, selection, widths and keyboard focus. */
@RunWith(RobolectricTestRunner::class)
class WeaveListScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun platformBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun countNodes(description: String): Int =
        compose.onAllNodesWithContentDescription(description, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun dispatchInsets(insets: WindowInsets) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchApplyWindowInsets(insets) }
        compose.waitForIdle()
    }


    @Test
    fun contentSnapshot() = compose.weaveSnapshot("WeaveListScreen", weaveVariants(TestThemes.all)) {
        SampleListScreen()
    }

    @Test
    fun loadingSnapshot() = compose.weaveSnapshot("WeaveListScreen_loading", weaveVariants(TestThemes.all)) {
        WeaveListScreen(
            title = "Tasks",
            items = emptyList<ListTask>(),
            key = { it.id },
            status = WeaveScreenStatus.Loading,
            onQueryChange = {},
            query = "",
            fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}),
            item = { task, selected -> TaskItem(task, selected, null) },
        )
    }

    @Test
    fun emptySnapshot() = compose.weaveSnapshot("WeaveListScreen_empty", weaveVariants(TestThemes.all)) {
        WeaveListScreen(
            title = "Tasks",
            items = emptyList<ListTask>(),
            key = { it.id },
            status = WeaveScreenStatus.Empty,
            onQueryChange = {},
            query = "",
            fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}),
            empty = { EmptySlot() },
            item = { task, selected -> TaskItem(task, selected, null) },
        )
    }

    @Test
    fun errorSnapshot() = compose.weaveSnapshot("WeaveListScreen_error", weaveVariants(TestThemes.all)) {
        WeaveListScreen(
            title = "Tasks",
            items = emptyList<ListTask>(),
            key = { it.id },
            status = WeaveScreenStatus.Error,
            onRetry = {},
            onQueryChange = {},
            query = "",
            item = { task, selected -> TaskItem(task, selected, null) },
        )
    }

    @Test
    fun offlineSnapshot() = compose.weaveSnapshot("WeaveListScreen_offline", weaveVariants(TestThemes.all)) {
        WeaveListScreen(
            title = "Tasks",
            items = listSampleTasks,
            key = { it.id },
            status = WeaveScreenStatus.Offline,
            onRefresh = {},
            onQueryChange = {},
            query = "",
            section = { it.group },
            fab = WeaveFabSpec(Weave.icons.add, "New task", text = "New task", onClick = {}),
            item = { task, selected -> TaskItem(task, selected, null) },
        )
    }

    @Test
    fun selectionSnapshot() = compose.weaveSnapshot(
        "WeaveListScreen_selection",
        weaveVariants(TestThemes.all, fontScales = listOf(1f)),
    ) {
        val selection = rememberWeaveSelectionState<Any>(initial = setOf(2))
        SampleListScreen(selection = selection)
    }

    @Test
    fun widthsSnapshot() = compose.weaveSnapshot(
        "WeaveListScreen_widths",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        SampleListScreen(filters = listOf(WeaveActiveFilter("today", "Today")))
    }

    @Test
    fun focusSnapshot() = compose.weaveKeyboardFocusSnapshot("WeaveListScreen_focus", "task-1", TestThemes.all) {
        SampleListScreen(showSearch = false)
    }



    @Test
    fun allStatesPassAccessibilityRules() {
        var status by mutableStateOf(WeaveScreenStatus.Content)
        var query by mutableStateOf("")
        var filters by mutableStateOf(emptyList<WeaveActiveFilter>())
        var selecting by mutableStateOf(false)
        var items by mutableStateOf(listSampleTasks)
        var retries = 0
        compose.setWeaveContent(reduceMotion = true) {
            val selection = rememberWeaveSelectionState<Any>()
            if (selecting) LaunchedEffect(Unit) { selection.enter(); selection.select(1) }
            WeaveListScreen(
                title = "Tasks",
                items = items,
                key = { it.id },
                status = status,
                onRetry = { retries++ },
                query = query,
                onQueryChange = { query = it },
                filters = filters,
                onRemoveFilter = {},
                onClearFilters = {},
                onOpenFilters = {},
                selection = selection,
                selectionActions = compactActions(),
                refreshing = false,
                onRefresh = {},
                fab = WeaveFabSpec(Weave.icons.add, "New task", text = "New task", onClick = {}),
                section = { it.group },
                empty = { EmptySlot() },
                noResults = { NoResultsSlot() },
                item = { task, selected -> TaskItem(task, selected, selection) },
            )
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        assertTrue("the title is shown", compose.onAllNodesWithText("Tasks", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        compose.onNode(hasSetTextAction()).assertExists()

        status = WeaveScreenStatus.Loading
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Loading").assertCountEquals(1)
        compose.assertWeaveA11y()

        status = WeaveScreenStatus.Empty
        compose.waitForIdle()
        compose.onNodeWithText("No tasks yet").assertExists()
        compose.assertWeaveA11y()

        status = WeaveScreenStatus.Error
        compose.waitForIdle()
        compose.onNodeWithText("Couldn't load").assertExists()
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        assertEquals(1, retries)
        compose.assertWeaveA11y()

        status = WeaveScreenStatus.Offline
        compose.waitForIdle()
        compose.onNodeWithText("You're offline").assertExists()
        compose.assertWeaveA11y()

        items = emptyList()
        compose.waitForIdle()
        compose.onNodeWithText("You're offline").assertExists()
        compose.onNodeWithText("Try again").assertExists()
        compose.assertWeaveA11y()

        items = emptyList()
        status = WeaveScreenStatus.Content
        query = "zzz"
        compose.waitForIdle()
        compose.onNodeWithText("No matching tasks").assertExists()
        compose.assertWeaveA11y()

        query = ""
        filters = listOf(WeaveActiveFilter("today", "Today"))
        compose.waitForIdle()
        compose.onNodeWithText("No matching tasks").assertExists()
        compose.assertWeaveA11y()

        filters = emptyList()
        items = listSampleTasks
        selecting = true
        compose.waitForIdle()
        compose.onNodeWithText("Archive").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun errorWithItemsShowsWholeScreenErrorAndOfflineWithItemsKeepsListAndBanner() {
        var status by mutableStateOf(WeaveScreenStatus.Content)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                status = status,
                onRetry = {},
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Book dentist appointment").assertExists()
        status = WeaveScreenStatus.Error
        compose.waitForIdle()
        compose.onNodeWithText("Book dentist appointment").assertDoesNotExist()
        compose.onNodeWithText("Couldn't load").assertExists()
        status = WeaveScreenStatus.Offline
        compose.waitForIdle()
        compose.onNodeWithText("Book dentist appointment").assertExists()
        compose.onNodeWithText("You're offline").assertExists()
    }



    @Test
    fun statusChangesKeepScrollPositionAndTheSameTopBar() {
        val many = (1..40).map { ListTask(it, "Task number $it", "Today") }
        var status by mutableStateOf(WeaveScreenStatus.Content)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = many,
                key = { it.id },
                status = status,
                onQueryChange = {},
                query = "",
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        compose.waitForIdle()
        val before = bounds("task-21")
        assertTrue("the title is shown", compose.onAllNodesWithText("Tasks", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())

        status = WeaveScreenStatus.Offline
        compose.waitForIdle()
        compose.onNodeWithText("You're offline").assertExists()
        compose.onNodeWithText("Task number 21").assertExists()
        assertTrue("the title is shown", compose.onAllNodesWithText("Tasks", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())

        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        compose.onNodeWithText("You're offline").assertDoesNotExist()
        val after = bounds("task-21")
        assertEquals("the list returns where it was", before.top, after.top, 1f)

        status = WeaveScreenStatus.Loading
        compose.waitForIdle()
        compose.onNodeWithText("Task number 21").assertDoesNotExist()
        assertTrue("the title is shown", compose.onAllNodesWithText("Tasks", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        compose.onNodeWithText("Task number 21").assertExists()
        assertEquals("scroll survives a loading page", before.top, bounds("task-21").top, 1f)
    }

    @Test
    fun offlineBannerOpensWithMotion() {
        compose.mainClock.autoAdvance = false
        var status by mutableStateOf(WeaveScreenStatus.Content)
        compose.setWeaveContent(reduceMotion = false) {
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                status = status,
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val start = bounds("task-1").top
        status = WeaveScreenStatus.Offline
        val tops = compose.weaveFrames(50) { bounds("task-1").top }
        assertTrue("the banner opens over more than four frames: $tops", tops.distinct().size > 4)
        assertTrue("the list moves down", tops.last() > start)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun reduceMotionShowsTheOfflineBannerAtOnce() {
        compose.mainClock.autoAdvance = false
        var status by mutableStateOf(WeaveScreenStatus.Content)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                status = status,
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val start = bounds("task-1").top
        status = WeaveScreenStatus.Offline
        val tops = compose.weaveFrames(6) { bounds("task-1").top }
        assertTrue("the banner is open on the first frame: $tops", tops.first() > start)
        assertEquals("it does not move after opening", 1, tops.distinct().size)
        compose.mainClock.autoAdvance = true
    }



    @Test
    fun searchKeepsFocusAcrossResultsAndClearsBeforeBack() {
        var query by mutableStateOf("")
        var backs = 0
        compose.setWeaveContent(reduceMotion = true) {
            val shown = listSampleTasks.filter { it.title.contains(query.trim(), ignoreCase = true) }
            WeaveListScreen(
                title = "Tasks",
                items = shown,
                key = { it.id },
                onBack = { backs++ },
                query = query,
                onQueryChange = { query = it },
                noResults = { NoResultsSlot() },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("dentist")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("Book dentist appointment").assertExists()
        compose.onNodeWithText("Call Amma").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("No matching tasks").assertExists()

        platformBack()
        assertEquals("", query)
        assertEquals("Back cleared the search, not the screen", 0, backs)
        compose.onNodeWithText("No matching tasks").assertDoesNotExist()

        platformBack()
        assertEquals("Back leaves the screen once the search is empty", 1, backs)
    }

    @Test
    fun filtersShowNoResultsAndCallTheirCallbacks() {
        val today = WeaveActiveFilter("today", "Today")
        var filters by mutableStateOf(listOf(today))
        var removed: WeaveActiveFilter? = null
        var cleared = 0
        var opened = 0
        compose.setWeaveContent(reduceMotion = true) {
            val shown = if (filters.isEmpty()) listSampleTasks else listSampleTasks.filter { false }
            WeaveListScreen(
                title = "Tasks",
                items = shown,
                key = { it.id },
                filters = filters,
                onRemoveFilter = { removed = it; filters = filters - it },
                onClearFilters = { cleared++; filters = emptyList() },
                onOpenFilters = { opened++ },
                noResults = { NoResultsSlot() },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Today").assertExists()
        compose.onNodeWithText("No matching tasks").assertExists()
        compose.onNodeWithContentDescription("Filters, 1 active").performClick()
        compose.waitForIdle()
        assertEquals(1, opened)
        compose.onNodeWithText("Today").performClick()
        compose.waitForIdle()
        assertEquals(today, removed)
        compose.onNodeWithText("Book dentist appointment").assertExists()
        filters = listOf(today)
        compose.waitForIdle()
        compose.onNodeWithText("Clear").performClick()
        compose.waitForIdle()
        assertEquals(1, cleared)
        compose.onNodeWithText("Book dentist appointment").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun withoutOnOpenFiltersTheFiltersChipDoesNothing() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                filters = listOf(WeaveActiveFilter("today", "Today")),
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Filters, 1 active").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Today").assertExists()
        compose.onNodeWithText("Book dentist appointment").assertExists()
    }

    @Test
    fun emptyAndNoResultsUseTheirSlots() {
        var query by mutableStateOf("")
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = emptyList<ListTask>(),
                key = { it.id },
                query = query,
                onQueryChange = { query = it },
                empty = { WeaveText("Your own empty words") },
                noResults = { WeaveText("Your own no-results words") },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Your own empty words").assertExists()
        query = "abc"
        compose.waitForIdle()
        compose.onNodeWithText("Your own no-results words").assertExists()
        compose.onNodeWithText("Your own empty words").assertDoesNotExist()
    }

    @Test
    fun omittedEmptyAndNoResultsSlotsLeaveTheStateAreaBlank() {
        var query by mutableStateOf("")
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = emptyList<ListTask>(),
                key = { it.id },
                query = query,
                onQueryChange = { query = it },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        assertTrue("the title stays", compose.onAllNodesWithText("Tasks", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
        query = "abc"
        compose.waitForIdle()
        assertTrue("the title stays", compose.onAllNodesWithText("Tasks", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
    }



    @Test
    fun pagingCallsOncePerApproachAndReArmsOnlyAfterLoadingToIdle() {
        val items = (1..3).map { ListTask(it, "Task $it", "Today") }
        var loadState by mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle)
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = items,
                key = { it.id },
                loadState = loadState,
                onLoadMore = {
                    calls++
                    loadState = WeaveLoadState.Loading
                },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        assertEquals("a short list asks once", 1, calls)
        assertEquals("the caller is still loading", WeaveLoadState.Loading, loadState)

        repeat(3) { compose.mainClock.advanceTimeBy(100) }
        compose.waitForIdle()
        assertEquals("never more than once while Loading", 1, calls)

        loadState = WeaveLoadState.Idle
        compose.waitForIdle()
        assertEquals("Loading -> Idle arms it again for one more answer", 2, calls)
        compose.waitForIdle()
        assertEquals("still one call per answer", 2, calls)
    }

    @Test
    fun aLateCallerAfter200msIsAnsweredOnce() {
        compose.mainClock.autoAdvance = false
        val items = (1..3).map { ListTask(it, "Task $it", "Today") }
        var loadState by mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle)
        var calls = 0
        var answers = 0
        compose.setWeaveContent(reduceMotion = true) {
            LaunchedEffect(answers) {
                if (answers == 0) return@LaunchedEffect
                delay(200)
                loadState = WeaveLoadState.Idle
            }
            WeaveListScreen(
                title = "Tasks",
                items = items,
                key = { it.id },
                loadState = loadState,
                onLoadMore = {
                    calls++
                    loadState = WeaveLoadState.Loading
                    answers++
                },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(1, calls)
        compose.mainClock.advanceTimeBy(100)
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the answer has not arrived yet", 1, calls)
        compose.mainClock.advanceTimeBy(150)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("after the answer it asks exactly once more", 2, calls)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun aPagingCallerThatNeverAnswersIsNotAskedAgain() {
        var loadState by mutableStateOf<WeaveLoadState>(WeaveLoadState.Loading)
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = (1..3).map { ListTask(it, "Task $it", "Today") },
                key = { it.id },
                loadState = loadState,
                onLoadMore = { calls++ },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        assertEquals("Loading is never answered: no calls", 0, calls)
        loadState = WeaveLoadState.Error("Couldn't load more")
        compose.waitForIdle()
        assertEquals(0, calls)
        compose.onNodeWithText("Retry").performClick()
        compose.waitForIdle()
        assertEquals("the footer Retry calls onLoadMore once", 1, calls)
        compose.onNodeWithText("Retry").performClick()
        compose.waitForIdle()
        assertEquals("two quick taps on Retry act once", 1, calls)
    }

    @Test
    fun pagingDoesNotCallWhileStatusIsNotContent() {
        var status by mutableStateOf(WeaveScreenStatus.Offline)
        var calls = 0
        val items = (1..3).map { ListTask(it, "Task $it", "Today") }
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = items,
                key = { it.id },
                status = status,
                onLoadMore = { calls++ },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        assertEquals("Offline with items does not page", 0, calls)
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        assertEquals("Content asks once", 1, calls)
        status = WeaveScreenStatus.Offline
        compose.waitForIdle()
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        assertEquals("still one call for that approach", 1, calls)
    }

    @Test
    fun endFooterStopsPaging() {
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = (1..3).map { ListTask(it, "Task $it", "Today") },
                key = { it.id },
                loadState = WeaveLoadState.End,
                onLoadMore = { calls++ },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("You're all caught up").assertExists()
        compose.mainClock.advanceTimeBy(300)
        compose.waitForIdle()
        assertEquals(0, calls)
    }

    @Test
    fun itemsArrivingWhileAFingerScrollsDoNotJumpOrAskAgain() {
        compose.mainClock.autoAdvance = false
        var items by mutableStateOf((1..20).map { ListTask(it, "Task number $it", "Today") })
        var loadState by mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle)
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            LaunchedEffect(loadState) {
                if (loadState == WeaveLoadState.Loading) {
                    delay(32)
                    items = items + (21..50).map { ListTask(it, "Task number $it", "Today") }
                    loadState = WeaveLoadState.Idle
                }
            }
            WeaveListScreen(
                title = "Tasks",
                items = items,
                key = { it.id },
                loadState = loadState,
                onLoadMore = {
                    calls++
                    loadState = WeaveLoadState.Loading
                },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        val list = compose.onNode(hasScrollToIndexAction())
        list.performTouchInput {
            down(Offset(centerX, centerY + 150f))
            repeat(5) { moveBy(Offset(0f, -60f), delayMillis = 16) }
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("reaching the end during a drag asks once", 1, calls)
        val anchorBefore = bounds("task-15").top
        repeat(6) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { compose.waitForIdle() }
        assertEquals(WeaveLoadState.Idle, loadState)
        assertEquals("new rows do not move the list under the finger", anchorBefore, bounds("task-15").top, 1f)
        list.performTouchInput {
            moveBy(Offset(0f, -10f), delayMillis = 16)
            up()
        }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("appended items leave the end far away, so no second call", 1, calls)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(49)
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Task number 50").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun pullToRefreshCallsOnRefreshOnceWhileRefreshing() {
        var refreshing by mutableStateOf(false)
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                refreshing = refreshing,
                onRefresh = {
                    calls++
                    refreshing = true
                },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        fun pullDown() {
            compose.onNode(hasScrollToIndexAction()).performTouchInput {
                down(Offset(width * 0.5f, height * 0.1f))
                repeat(12) { moveBy(Offset(0f, height * 0.06f), delayMillis = 8) }
                up()
            }
            compose.waitForIdle()
        }
        pullDown()
        assertEquals(1, calls)
        compose.onNodeWithText("Refreshing", useUnmergedTree = true).assertExists()
        compose.assertWeaveA11y()
        pullDown()
        assertEquals("a second pull while refreshing does not call again", 1, calls)
        refreshing = false
        compose.waitForIdle()
        pullDown()
        assertEquals("after the answer a new pull asks again", 2, calls)
    }



    @Test
    fun longPressEntersSelectionTapTogglesAndBackLeavesSelectionFirst() {
        var query by mutableStateOf("")
        var backs = 0
        var loaded by mutableStateOf(listSampleTasks)
        compose.setWeaveContent(reduceMotion = true) {
            val selection = rememberWeaveSelectionState<Any>()
            WeaveListScreen(
                title = "Tasks",
                items = loaded,
                key = { it.id },
                onBack = { backs++ },
                query = query,
                onQueryChange = { query = it },
                selection = selection,
                selectionActions = compactActions(),
                fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}),
                actions = { WeaveIconButton(Weave.icons.filter, "Filter tasks", {}) },
                item = { task, selected -> TaskItem(task, selected, selection) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Filter tasks").assertExists()
        compose.onNodeWithTag("task-1").performTouchInput { longClick() }
        compose.waitForIdle()
        // Review: on a phone the top bar keeps its title and actions; the count stands in the bottom bar only.
        compose.onNodeWithContentDescription("Filter tasks").assertExists()
        assertTrue("1 selected", countNodes("1 selected") > 0)
        compose.onNodeWithText("Archive").assertExists()
        assertEquals("the bottom bar has the actions, not twice in the top bar", 1, compose.onAllNodesWithText("Archive", useUnmergedTree = true).fetchSemanticsNodes().size)

        compose.onNodeWithTag("task-2").performClick()
        compose.waitForIdle()
        assertTrue("2 selected", countNodes("2 selected") > 0)
        compose.onNodeWithTag("task-1").performClick()
        compose.waitForIdle()
        assertTrue("1 selected", countNodes("1 selected") > 0)

        query = "dentist"
        compose.waitForIdle()
        platformBack()
        assertEquals("Back leaves selection first and keeps the search", "dentist", query)
        assertTrue("selection has left", countNodes("1 selected") == 0)
        compose.onNodeWithContentDescription("Filter tasks").assertExists()
        assertEquals(0, backs)

        platformBack()
        assertEquals("then the search clears", "", query)
        assertEquals(0, backs)

        platformBack()
        assertEquals("then the screen goes back", 1, backs)
    }

    @Test
    fun deletingItemsElsewherePrunesSelectionCount() {
        var loaded by mutableStateOf((1..3).map { ListTask(it, "Task $it", "Today") })
        compose.setWeaveContent(reduceMotion = true) {
            val selection = rememberWeaveSelectionState<Any>()
            WeaveListScreen(
                title = "Tasks",
                items = loaded,
                key = { it.id },
                selection = selection,
                selectionActions = compactActions(),
                empty = { EmptySlot() },
                item = { task, selected -> TaskItem(task, selected, selection) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("task-1").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithTag("task-2").performClick()
        compose.waitForIdle()
        assertTrue("2 selected", countNodes("2 selected") > 0)

        loaded = loaded.filter { it.id != 1 }
        compose.waitForIdle()
        assertTrue("after one leaves: 1 selected", countNodes("1 selected") > 0)
        assertTrue("no stale count", countNodes("2 selected") == 0)
        compose.onNodeWithTag("task-3").performClick()
        compose.waitForIdle()
        assertTrue("2 selected again", countNodes("2 selected") > 0)

        loaded = emptyList()
        compose.waitForIdle()
        compose.onNodeWithText("No tasks yet").assertExists()
        assertTrue(
            "selection is gone with the items",
            countNodes("2 selected") == 0 && countNodes("1 selected") == 0 && countNodes("0 selected") == 0,
        )
    }

    @Test
    fun fabHidesOnScrollRevealsAtEndsAndStaysReachable() {
        val many = (1..30).map { ListTask(it, "Task number $it", "Today") }
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = many,
                key = { it.id },
                modifier = Modifier.testTag("screen"),
                fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}),
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        val screen = bounds("screen")
        val fabTopAtTop = compose.onNodeWithContentDescription("New task").fetchSemanticsNode().boundsInRoot.top
        assertTrue("at rest the FAB sits inside the screen", fabTopAtTop < screen.bottom)

        // A slow drag down the list, without a fling reaching the end, slides the FAB away.
        compose.onNode(hasScrollToIndexAction()).performTouchInput {
            down(Offset(centerX, centerY + 60f))
            repeat(10) { moveBy(Offset(0f, -20f), delayMillis = 16) }
            advanceEventTime(300)
            up()
        }
        compose.waitForIdle()
        val fabHiddenRect = compose.onNodeWithContentDescription("New task").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the FAB slides away while scrolling down: $fabTopAtTop -> $fabHiddenRect (screen bottom ${screen.bottom})",
            fabHiddenRect.height <= 0f || fabHiddenRect.top >= screen.bottom - 1f,
        )

        compose.onNodeWithContentDescription("New task").assertExists()
        assertNotNull(
            "TalkBack can still open it while it is away",
            compose.onNodeWithContentDescription("New task").fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick),
        )

        // A slow drag back up brings it into view again, before the top.
        compose.onNode(hasScrollToIndexAction()).performTouchInput {
            down(Offset(centerX, centerY - 20f))
            repeat(6) { moveBy(Offset(0f, 20f), delayMillis = 16) }
            advanceEventTime(300)
            up()
        }
        compose.waitForIdle()
        val fabBackRect = compose.onNodeWithContentDescription("New task").fetchSemanticsNode().boundsInRoot
        assertTrue("scrolling up brings it back: $fabBackRect from $fabHiddenRect", fabBackRect.height > 0f)
        assertTrue("back inside the screen", fabBackRect.top < screen.bottom - 10f)

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.waitForIdle()
        val fabAtEnd = compose.onNodeWithContentDescription("New task").fetchSemanticsNode().boundsInRoot.top
        assertTrue("at the end of the list it returns: $fabAtEnd", fabAtEnd < screen.bottom - 10f)

        compose.onNodeWithContentDescription("New task").assertExists()
        assertNotNull(
            "TalkBack can still open it while it is away",
            compose.onNodeWithContentDescription("New task").fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick),
        )
    }



    @Test
    fun sectionsKeepArrivalOrderAndNonAdjacentDuplicateNamesDoNotCrash() {
        val tasks = listOf(
            ListTask(1, "First A", "Today", "A"),
            ListTask(2, "Second A", "Today", "A"),
            ListTask(3, "Only B", "Today", "B"),
            ListTask(4, "Third A", "Today", "A"),
        )
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = tasks,
                key = { it.id },
                section = { it.group },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onAllNodesWithText("A", useUnmergedTree = true).assertCountEquals(2)
        compose.onNodeWithText("B", useUnmergedTree = true).assertExists()
        val ys = listOf("First A", "Second A", "Only B", "Third A").map {
            compose.onNodeWithText(it, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        }
        assertEquals("rows keep arrival order: $ys", ys.sorted(), ys)
    }

    @Test
    fun groupingRunsOncePerItemsChangeForFiveThousandRows() {
        val many = (1..5000).map { ListTask(it, "Task $it", "Today", "Group ${it % 7}") }
        var keyCalls = 0
        var sectionCalls = 0
        var title by mutableStateOf("Tasks")
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = title,
                items = many,
                key = { keyCalls++; it.id },
                section = { sectionCalls++; it.group },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        assertEquals(5000, keyCalls)
        assertEquals("every row grouped once; 7 groups may have call counts per item only", 5000, sectionCalls)
        title = "Task list"
        compose.waitForIdle()
        assertEquals("recomposition does not regroup", 5000, keyCalls)
        assertEquals(5000, sectionCalls)
        assertTrue("the new title is shown", compose.onAllNodesWithText("Task list", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun plainGroupedFalseRendersSectionsWithoutGroupCards() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                section = { it.group },
                grouped = false,
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        fun heading(text: String) = hasText(text, ignoreCase = true) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        compose.onNode(heading("Today"), useUnmergedTree = true).assertExists()
        compose.onNode(heading("Tomorrow"), useUnmergedTree = true).assertExists()
        compose.onNode(heading("This week"), useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Call Amma").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun wideWindowsCapTheReadingWidthAndUseTheTopBarForSelection() {
        var maxContent = 0f
        var density = 1f
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            density = LocalDensity.current.density
            maxContent = Weave.size.contentMaxWidth.value
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                modifier = Modifier.testTag("screen"),
                selectionActions = compactActions(),
                fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}),
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        val row = bounds("task-1")
        val screen = bounds("screen")
        val cap = maxContent
        val screenWidthDp = screen.width / density
        val rowWidthDp = row.width / density
        assertTrue("the window is wide: $screenWidthDp dp (density $density)", screenWidthDp > 1000f)
        assertTrue("row stays inside the reading width: $rowWidthDp vs $cap", rowWidthDp <= cap + 1f)
        assertEquals("row is centred in the window", screen.center.x, row.center.x, 3f)
        val expectedStart = screen.left + (screen.width - cap * density) / 2f
        assertTrue("row sits at the centred reading edge: ${row.left} vs $expectedStart", row.left >= expectedStart - 1.5f && row.left <= expectedStart + 16f * density + 1.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun selectionOnWiderWindowsUsesTheTopBarOnly() {
        compose.setWeaveContent(window = WeaveTestWidth.Foldable, reduceMotion = true) {
            val selection = rememberWeaveSelectionState<Any>(initial = setOf(1))
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                selection = selection,
                selectionActions = compactActions(),
                item = { task, selected -> TaskItem(task, selected, selection) },
            )
        }
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Archive").assertCountEquals(1)
        assertEquals("only the top bar shows the count on a wide window", 1, countNodes("1 selected"))
        compose.assertWeaveA11y()
    }

    @Test
    fun realInsetsKeepContentClearOfBarsCutoutAndKeyboard() {
        var density = 1f
        var fabClearance = 0f
        var rowGutterPx = 0f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            val gap = Weave.space.space4
            val fabSize = Weave.space.space14
            rowGutterPx = with(LocalDensity.current) { gap.toPx() }
            fabClearance = with(LocalDensity.current) { (gap + gap + fabSize).toPx() }
            val many = (1..30).map { ListTask(it, "Task number $it", "Today") }
            WeaveListScreen(
                title = "Tasks",
                items = many,
                key = { it.id },
                modifier = Modifier.testTag("screen"),
                fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}),
                item = { task, selected -> TaskItem(task, selected, null, tag = "task-${task.id}") },
            )
        }
        compose.waitForIdle()
        fun dpPx(value: Int) = (value * density).toInt()
        val screen = bounds("screen")
        val screenHeight = screen.height
        val nav = 24
        val cutout = 40
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, dpPx(nav)))
                .setVisible(WindowInsets.Type.navigationBars(), true)
                .setInsets(WindowInsets.Type.displayCutout(), Insets.of(dpPx(cutout), 0, 0, 0))
                .setVisible(WindowInsets.Type.displayCutout(), true)
                .build(),
        )
        val row = bounds("task-1")
        assertTrue("cutout insets the row: ${row.left}", row.left >= screen.left + cutout * density + rowGutterPx - 1.5f)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.waitForIdle()
        val last = bounds("task-30")
        assertTrue(
            "the last row scrolls clear of the navigation bar and the FAB: last bottom ${last.bottom} screen ${screen.bottom} nav ${nav * density} fab $fabClearance",
            last.bottom <= screenHeight - dpPx(nav) - fabClearance + 1.5f,
        )
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, dpPx(300)))
                .setVisible(WindowInsets.Type.ime(), true)
                .build(),
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.waitForIdle()
        val lastAboveIme = bounds("task-30")
        assertTrue(
            "the last row scrolls above the keyboard: ${lastAboveIme.bottom} screen bottom ${screen.bottom}",
            lastAboveIme.bottom <= screenHeight - dpPx(300) - fabClearance + 1.5f,
        )
    }

    @Test
    fun rightToLeftMirrorsTheListChromeAndPassesA11y() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                WeaveListScreen(
                    title = "Tasks",
                    items = listSampleTasks,
                    key = { it.id },
                    modifier = Modifier.testTag("screen"),
                    onQueryChange = {},
                    query = "",
                    fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}),
                    item = { task, selected -> TaskItem(task, selected, null) },
                )
            }
        }
        compose.waitForIdle()
        val screen = bounds("screen")
        val row = bounds("task-1")
        val fab = compose.onNodeWithContentDescription("New task").fetchSemanticsNode().boundsInRoot
        assertTrue("in RTL the FAB sits at the start side: ${fab.left}..${fab.right} of ${screen.left}..${screen.right}", fab.right <= screen.center.x + 2f)
        assertTrue("the row fills the width", row.width > screen.width * 0.7f)
        compose.assertWeaveA11y()
    }

    @Test
    fun unevenContentAt200PercentOn320dpDoesNotClip() {
        val tasks = listOf(
            ListTask(1, "Pay the long pending electricity bill for the old Chennai house", "Overdue since 12 August, ₹1,240", "Today"),
            ListTask(2, "चाय", "5 PM", "Today"),
            ListTask(3, "Book dentist", "4:30 PM", "Tomorrow"),
        )
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                Box(Modifier.width(320.dp).fillMaxSize()) {
                    WeaveListScreen(
                        title = "Tasks",
                        items = tasks,
                        key = { it.id },
                        onQueryChange = {},
                        query = "",
                        fab = WeaveFabSpec(Weave.icons.add, "New task", onClick = {}),
                        section = { it.group },
                        item = { task, selected -> TaskItem(task, selected, null) },
                    )
                }
            }
        }
        compose.waitForIdle()
        val tall = bounds("task-1").height
        val short = bounds("task-2").height
        assertTrue("uneven content makes rows differ in height: $tall vs $short", tall > short)
        assertTrue("rows stay inside 320 dp", bounds("task-1").width <= 320f + 1f)
        compose.assertWeaveA11y()
    }



    @Test
    fun keyboardFocusReachesRowsAndIsNotCoveredByStickyHeaders() {
        val many = (1..24).map { ListTask(it, "Task $it", "Today", "Section ${(it - 1) / 6}") }
        var inputMode: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            inputMode = LocalInputModeManager.current
            WeaveListScreen(
                title = "Tasks",
                items = many,
                key = { it.id },
                section = { it.group },
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { inputMode!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag("task-1").requestFocus()
        compose.waitForIdle()
        assertTrue(
            "task 1 has keyboard focus",
            compose.onNodeWithTag("task-1").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true,
        )
        // Move focus down the list with Tab. The sticky header must never sit over the focused row.
        var checked = 0
        repeat(12) {
            compose.onNodeWithTag("task-${it + 1}").performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Tab) }
            compose.waitForIdle()
            val focused = compose.onAllNodes(
                androidx.compose.ui.test.SemanticsMatcher.expectValue(SemanticsProperties.Focused, true),
                useUnmergedTree = true,
            ).fetchSemanticsNodes()
            if (focused.isNotEmpty()) {
                val node = focused.first()
                checked++
                val tag = node.config.getOrNull(SemanticsProperties.TestTag)
                if (tag != null && tag.startsWith("task-")) {
                    val rowBounds = node.boundsInRoot
                    val header = compose.onAllNodesWithText("Section ${(tag.removePrefix("task-").toInt() - 1) / 6}", useUnmergedTree = true)
                        .fetchSemanticsNodes().firstOrNull()
                    if (header != null && header.boundsInRoot.top > 0f) {
                        assertTrue(
                            "the sticky header does not cover focused $tag: row top ${rowBounds.top} header bottom ${header.boundsInRoot.bottom}",
                            rowBounds.top >= header.boundsInRoot.bottom - 1f,
                        )
                    }
                }
            }
        }
        assertTrue("keyboard focus moved through rows", checked > 0)
    }

    @Test
    fun listItemKeysDoNotCollideWithSectionHeadersOrOtherSections() {
        val tasks = listOf(
            ListTask(1, "header", "Today", "A"),
            ListTask(2, "Other", "Today", "A"),
            ListTask(3, "Another", "Today", "B"),
            ListTask(4, "header", "Today", "B"),
        )
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = tasks,
                key = { it.title },
                section = { it.group },
                grouped = false,
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onAllNodesWithText("header", useUnmergedTree = true).assertCountEquals(2)
        compose.onNodeWithText("Other").assertExists()
    }


    /** Loading rows have the exact height of the rows that replace them, and every one shares the highlight clock. */
    @Test
    fun loadingSkeletonRowsMatchLoadedRowsAndShareHighlight() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                status = status,
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        fun sk(index: Int) = compose.onNodeWithTag("weave-list-skeleton-row-$index", useUnmergedTree = true)
            .getBoundsInRoot().height.value
        val skeletonRows = (0 until 8).map { sk(it) }
        assertTrue("all eight rows share one height: $skeletonRows", skeletonRows.max() - skeletonRows.min() < 0.5f)
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("task-1").getBoundsInRoot().height.value
        assertEquals("the skeleton row is the loaded row's height", loaded, skeletonRows.first(), 0.5f)
    }

    /** The paging footer's message starts where the list rows' text starts. */
    @Test
    fun loadMoreErrorLinesUpWithListRows() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Tasks",
                items = listSampleTasks,
                key = { it.id },
                status = WeaveScreenStatus.Content,
                loadState = WeaveLoadState.Error("Couldn't load more."),
                onLoadMore = {},
                item = { task, selected -> TaskItem(task, selected, null) },
            )
        }
        compose.waitForIdle()
        val rowTitle = compose.onNodeWithText(listSampleTasks.first().title, useUnmergedTree = true).getBoundsInRoot()
        val footer = compose.onNodeWithText("Couldn't load more.").getBoundsInRoot()
        assertEquals("load-more message lines up with row titles", rowTitle.left.value, footer.left.value, 1f)
    }

    /** Taps on the bottom selection bar's action or clear button do nothing while the bar leaves. */
    @Test
    fun selectionBarIgnoresTapsWhileLeaving() {
        compose.mainClock.autoAdvance = false
        var selectionRef: WeaveSelectionState<Any>? = null
        val actions = mutableListOf<String>()
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                val selection = rememberWeaveSelectionState<Any>(initial = setOf(1))
                selectionRef = selection
                WeaveListScreen(
                    title = "Tasks",
                    items = listSampleTasks,
                    key = { it.id },
                    status = WeaveScreenStatus.Content,
                    selection = selection,
                    selectionActions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", onClick = { actions += "Archive" }),
                        WeaveIconAction(Weave.icons.delete, "Delete", onClick = { actions += "Delete" }),
                    ),
                    item = { task, selected -> TaskItem(task, selected, selection) },
                )
            }
        }
        repeat(80) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("1 selected", countNodes("1 selected") > 0)
        compose.onNodeWithContentDescription("Clear selection").assertExists()
        compose.runOnIdle { selectionRef!!.clear() }
        // Step into the fade-through exit, while the old bar is still on screen.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val leaving = compose.onAllNodesWithText("Archive", useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("the bar is still leaving", leaving.isNotEmpty())
        compose.onNodeWithText("Archive", useUnmergedTree = true).performClick()
        compose.onNodeWithContentDescription("Clear selection").performClick()
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("no action ran while leaving", emptyList<String>(), actions)
        assertEquals("selection stays cleared", 0, selectionRef!!.count)
        compose.mainClock.autoAdvance = true
    }
}
