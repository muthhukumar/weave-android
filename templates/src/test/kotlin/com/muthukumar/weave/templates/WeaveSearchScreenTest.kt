package com.muthukumar.weave.templates

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSuggestion
import com.muthukumar.weave.components.WeaveSuggestionKind
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** One result row in the search-screen tests. */
@Immutable
private data class Hit(val id: Int, val title: String, val note: String = "")

private val sampleHits = listOf(
    Hit(1, "Pay TNEB electricity bill", "Today · ₹1,240"),
    Hit(2, "Chai tapri near Jayanagar", "Tea stall · 800 m"),
    Hit(3, "Tamil class notes", "Edited yesterday"),
    Hit(4, "Call Amma", "Tomorrow"),
    Hit(5, "Recharge Jio — 98765 43210", "Tomorrow · ₹299"),
    Hit(6, "दवाई लेनी है", "Today · 6:00 PM"),
)

private val manyHits = (1..30).map { Hit(it, "Task number $it", "Note $it") }

/** A scope type a caller might use instead of strings. */
private enum class TestScope { All, Tasks }

/** The app-side state of one test, held outside the composition like an app's own state. */
private class SearchControl {
    var query by mutableStateOf("")
    var status by mutableStateOf(WeaveScreenStatus.Content)
    var results: List<Hit> by mutableStateOf(emptyList())
    var scope: String? by mutableStateOf("All")
    var loadState: WeaveLoadState by mutableStateOf(WeaveLoadState.Idle)
    val recents = mutableStateListOf("pay electricity bill", "tamil class notes")
    val searches = mutableListOf<String>()
    val queryChanges = mutableListOf<String>()
    val suggestionTaps = mutableListOf<WeaveSuggestion>()
    val opened = mutableListOf<Int>()
    val scopeChanges = mutableListOf<String>()
    var counts: Map<String, Int?> = mapOf("All" to 12, "Tasks" to 8, "Notes" to 3)
    var backCalls = 0
    var retryCalls = 0
    var loadMoreCalls = 0
    var onSearchHook: (String) -> Unit = {}
    var onSuggestionHook: (WeaveSuggestion) -> Unit = {}
    var onScopeHook: (String) -> Unit = {}
    var onLoadMoreHook: () -> Unit = {}
    var onRetryHook: () -> Unit = {}
}

/** What an app would offer for [query]: recents when blank, then live suggestions and one result. */
private fun suggestionsFor(query: String, control: SearchControl): List<WeaveSuggestion> {
    if (query.isBlank()) {
        return control.recents.map { WeaveSuggestion(it, it, WeaveSuggestionKind.Recent) }
    }
    val words = query.trim()
    val pool = listOf(
        WeaveSuggestion("s1", "chai tapri Indiranagar", WeaveSuggestionKind.Suggestion, subtitle = "Tea stall"),
        WeaveSuggestion("s2", "chai biscuit recipe", WeaveSuggestionKind.Suggestion, subtitle = "From your notes"),
        WeaveSuggestion("s3", "Chai Point, MG Road", WeaveSuggestionKind.Result, subtitle = "Open until 11 pm"),
        WeaveSuggestion("s4", "தமிழ் பாடல் பட்டியல்", WeaveSuggestionKind.Suggestion, subtitle = "Playlist"),
        WeaveSuggestion("s5", "Recharge Jio — 98765 43210", WeaveSuggestionKind.Suggestion, subtitle = "Tasks"),
        WeaveSuggestion("s6", "pay electricity bill ₹1,240", WeaveSuggestionKind.Suggestion, subtitle = "Tasks"),
    )
    return pool.filter { it.text.contains(words, ignoreCase = true) }
}

@Composable
private fun Harness(
    control: SearchControl,
    onBack: (() -> Unit)? = { control.backCalls++ },
    keyboardMode: Boolean = false,
) {
    if (keyboardMode) {
        val inputMode = LocalInputModeManager.current
        LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
    }
    WeaveSearchScreen(
        query = control.query,
        onQueryChange = { control.queryChanges.add(it); control.query = it },
        onSearch = { control.searches.add(it); control.onSearchHook(it) },
        onBack = onBack,
        suggestions = suggestionsFor(control.query, control),
        onSuggestion = { control.suggestionTaps.add(it); control.onSuggestionHook(it) },
        onRemoveRecent = { control.recents.remove(it.text) },
        onClearRecents = { control.recents.clear() },
        scopes = listOf("All", "Tasks", "Notes"),
        scope = control.scope,
        onScopeChange = { control.scopeChanges.add(it); control.scope = it; control.onScopeHook(it) },
        scopeLabel = { it },
        scopeCount = { control.counts[it] },
        results = control.results,
        resultKey = { it.id },
        status = control.status,
        onRetry = { control.retryCalls++; control.onRetryHook() },
        loadState = control.loadState,
        onLoadMore = { control.loadMoreCalls++; control.onLoadMoreHook() },
        result = { hit ->
            WeaveListRow(
                title = hit.title,
                subtitle = hit.note,
                modifier = Modifier.testTag("hit-${hit.id}"),
                onClick = { control.opened.add(hit.id) },
            )
        },
    )
}

@Composable
private fun StaticScreen(keyboardMode: Boolean = false, init: SearchControl.() -> Unit) {
    val control = remember { SearchControl().apply(init) }
    Harness(control, keyboardMode = keyboardMode)
}

/** WeaveSearchScreen: the submitted-text rules, states, scopes, paging, back, announcements and transitions. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()


    @Test
    fun recentsSnapshot() = compose.weaveSnapshot("WeaveSearchScreen", weaveVariants(TestThemes.all)) {
        StaticScreen { }
    }

    @Test
    fun typingSnapshot() = compose.weaveSnapshot(
        "WeaveSearchScreen_typing",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) {
        StaticScreen { query = "cha" }
    }

    @Test
    fun resultsSnapshot() = compose.weaveSnapshot("WeaveSearchScreen_results", weaveVariants(TestThemes.all)) {
        StaticScreen {
            query = "chai"
            results = sampleHits
        }
    }

    @Test
    fun resultsWidthsSnapshot() = compose.weaveSnapshot(
        "WeaveSearchScreen_results_widths",
        weaveVariants(
            listOf(TestThemes.default),
            fontScales = listOf(1f),
            widths = listOf(WeaveTestWidth.Tablet, WeaveTestWidth.PhoneLandscape),
        ),
    ) {
        StaticScreen {
            query = "chai"
            results = sampleHits
        }
    }

    @Test
    fun loadingSnapshot() = compose.weaveSnapshot(
        "WeaveSearchScreen_loading",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) {
        StaticScreen {
            query = "chai"
            status = WeaveScreenStatus.Loading
        }
    }

    @Test
    fun noResultsSnapshot() = compose.weaveSnapshot(
        "WeaveSearchScreen_noresults",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) {
        StaticScreen {
            query = "zzzz"
            status = WeaveScreenStatus.Empty
        }
    }

    @Test
    fun errorSnapshot() = compose.weaveSnapshot(
        "WeaveSearchScreen_error",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) {
        StaticScreen {
            query = "chai"
            status = WeaveScreenStatus.Error
        }
    }

    @Test
    fun focusSnapshot() = compose.weaveKeyboardFocusSnapshot("WeaveSearchScreen_focus", SEARCH_BACK_TAG) {
        StaticScreen { }
    }


    private fun field(): SemanticsNodeInteraction = compose.onNode(hasSetTextAction(), useUnmergedTree = true)

    private fun fieldFocused(): Boolean =
        field().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true

    private fun announcement(): String? =
        compose.onNodeWithTag(SEARCH_ANNOUNCE_TAG).fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()

    private fun frames(count: Int) = repeat(count) { compose.mainClock.advanceTimeByFrame() }

    private fun platformBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun edit(control: SearchControl, block: SearchControl.() -> Unit) {
        compose.runOnUiThread { control.block() }
        compose.waitForIdle()
    }

    private fun submit(text: String) {
        field().performTextInput(text)
        compose.waitForIdle()
        field().performImeAction()
        compose.waitForIdle()
    }

    @Test
    fun opensEmptyAndFocusesTheFieldInKeyboardMode() {
        compose.setWeaveContent { Harness(SearchControl(), keyboardMode = true) }
        compose.waitForIdle()
        assertTrue("the field is focused when the page opens empty", fieldFocused())
    }

    @Test
    fun opensWithResultsAndDoesNotFocusTheField() {
        val control = SearchControl().apply {
            query = "chai"
            results = sampleHits
        }
        compose.setWeaveContent { Harness(control, keyboardMode = true) }
        compose.waitForIdle()
        assertFalse("the field is not focused when the page opens with results", fieldFocused())
        compose.onNodeWithText("Pay TNEB electricity bill").assertIsDisplayed()
    }

    @Test
    fun typingShowsSuggestionsNeverResultsScopesOrAnAnnouncement() {
        val control = SearchControl().apply { results = sampleHits }
        compose.setWeaveContent { Harness(control) }
        field().performTextInput("cha")
        compose.waitForIdle()
        compose.onNodeWithTag("weave-suggestion-0").assertIsDisplayed()
        compose.onNodeWithTag("weave-suggestion-3").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("chai tapri Indiranagar").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("Pay TNEB electricity bill").assertDoesNotExist()
        compose.onNodeWithTag("weave-scope-0").assertDoesNotExist()
        assertEquals("", announcement())
        compose.onNodeWithText("No results").assertDoesNotExist()
    }

    @Test
    fun searchKeySubmitsTheTypedTextOnceAndShowsResultsWithScopes() {
        val control = SearchControl()
        control.onSearchHook = { control.status = WeaveScreenStatus.Content }
        control.results = sampleHits
        compose.setWeaveContent { Harness(control, keyboardMode = true) }
        submit("chai")
        assertEquals(listOf("chai"), control.searches)
        compose.onNodeWithText("Pay TNEB electricity bill").assertIsDisplayed()
        compose.onNodeWithTag("weave-scope-0").assertIsDisplayed()
        compose.onNodeWithTag("weave-scope-1").assertIsDisplayed()
        assertEquals("12 results", announcement())
        assertTrue("the field keeps focus after the search", fieldFocused())
    }

    @Test
    fun searchKeySendsTheTextCommittedInTheSameMoment() {
        val control = SearchControl()
        control.onSearchHook = { control.results = sampleHits }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent { Harness(control) }
        frames(3)
        compose.runOnUiThread {
            field().performTextInput("chai")
            field().performImeAction()
        }
        frames(3)
        assertEquals("the text of that moment is sent, not the last composition's", listOf("chai"), control.searches)
    }

    @Test
    fun clearedFieldShowsRecentsAndHidesScopes() {
        val control = SearchControl().apply {
            query = "chai"
            results = sampleHits
        }
        compose.setWeaveContent { Harness(control) }
        compose.onNodeWithTag("weave-scope-1").assertIsDisplayed()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("pay electricity bill").assertIsDisplayed()
        compose.onNodeWithText("Pay TNEB electricity bill").assertDoesNotExist()
        compose.onNodeWithTag("weave-scope-0").assertDoesNotExist()
    }

    @Test
    fun tappingARecentSearchesItsTextAndKeepsTheFieldFocused() {
        val control = SearchControl()
        control.onSuggestionHook = {
            control.status = WeaveScreenStatus.Content
            control.results = sampleHits
        }
        compose.setWeaveContent { Harness(control, keyboardMode = true) }
        compose.onNodeWithText("pay electricity bill").performClick()
        compose.waitForIdle()
        assertEquals(listOf("pay electricity bill"), control.queryChanges)
        assertEquals(1, control.suggestionTaps.size)
        assertEquals(WeaveSuggestionKind.Recent, control.suggestionTaps[0].kind)
        compose.onNodeWithText("Pay TNEB electricity bill").assertIsDisplayed()
        assertTrue(fieldFocused())
    }

    @Test
    fun tappingASuggestionSearchesItsText() {
        val control = SearchControl()
        control.onSuggestionHook = {
            control.status = WeaveScreenStatus.Content
            control.results = sampleHits
        }
        compose.setWeaveContent { Harness(control) }
        field().performTextInput("cha")
        compose.waitForIdle()
        compose.onNodeWithTag("weave-suggestion-1").performClick()
        compose.waitForIdle()
        assertEquals("cha", control.queryChanges.first())
        assertEquals("chai biscuit recipe", control.queryChanges.last())
        compose.onNodeWithText("Pay TNEB electricity bill").assertIsDisplayed()
    }

    @Test
    fun tappingAResultSuggestionOnlyCallsOnSuggestion() {
        val control = SearchControl()
        compose.setWeaveContent { Harness(control) }
        field().performTextInput("cha")
        compose.waitForIdle()
        val changesBefore = control.queryChanges.size
        compose.onNodeWithTag("weave-suggestion-3").performClick()
        compose.waitForIdle()
        assertEquals(1, control.suggestionTaps.size)
        assertEquals(WeaveSuggestionKind.Result, control.suggestionTaps[0].kind)
        assertEquals(changesBefore, control.queryChanges.size)
        assertEquals("cha", control.query)
        compose.onNodeWithTag("weave-suggestion-0").assertIsDisplayed()
    }

    @Test
    fun recentsCanBeRemovedAndCleared() {
        val control = SearchControl()
        compose.setWeaveContent { Harness(control) }
        compose.onNodeWithContentDescription("Remove pay electricity bill from recents").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        assertEquals(listOf("tamil class notes"), control.recents.toList())
        compose.onNodeWithText("Clear").performClick()
        compose.waitForIdle()
        assertTrue(control.recents.isEmpty())
    }

    @Test
    fun nullScopeChoosesNoChip() {
        val control = SearchControl().apply {
            query = "chai"
            results = sampleHits
            scope = null
        }
        compose.setWeaveContent { Harness(control) }
        compose.onNodeWithTag("weave-scope-0").assertIsDisplayed()
        for (index in 0..2) {
            val selected = compose.onNodeWithTag("weave-scope-$index").fetchSemanticsNode().config
                .getOrNull(SemanticsProperties.Selected)
            assertEquals("chip $index is not selected", false, selected)
        }
    }

    @Test
    fun anotherScopeKeepsTheQueryAndStartsAtTheTop() {
        val control = SearchControl().apply {
            query = "task"
            results = manyHits
        }
        compose.setWeaveContent { Harness(control) }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(10)
        compose.waitForIdle()
        compose.onNodeWithTag("weave-scope-2").performClick()
        compose.waitForIdle()
        assertEquals(listOf("Notes"), control.scopeChanges)
        assertEquals("task", control.query)
        compose.onNodeWithTag("hit-1").assertIsDisplayed()
    }

    @Test
    fun pagingCallsOncePerPageAndSaysTheEndOnce() {
        val control = SearchControl().apply {
            query = "task"
            results = manyHits
        }
        compose.setWeaveContent { Harness(control) }
        compose.waitForIdle()
        assertEquals("no call at the top", 0, control.loadMoreCalls)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.waitForIdle()
        assertEquals(1, control.loadMoreCalls)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.waitForIdle()
        assertEquals("reaching the end again does not call again", 1, control.loadMoreCalls)
        edit(control) { loadState = WeaveLoadState.Loading }
        assertEquals(1, control.loadMoreCalls)
        edit(control) {
            results = results + (31..40).map { Hit(it, "Task number $it", "Note $it") }
            loadState = WeaveLoadState.Idle
        }
        assertEquals("still only once until the new end comes near", 1, control.loadMoreCalls)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        assertEquals(2, control.loadMoreCalls)
        edit(control) { loadState = WeaveLoadState.End }
        compose.onAllNodesWithText("You're all caught up").assertCountEquals(1)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        assertEquals(2, control.loadMoreCalls)
    }

    @Test
    fun pagingErrorRetryCallsLoadMoreAgain() {
        val control = SearchControl().apply {
            query = "task"
            results = manyHits.take(3)
            loadState = WeaveLoadState.Error("Couldn't load more.")
        }
        compose.setWeaveContent { Harness(control) }
        compose.waitForIdle()
        assertEquals(0, control.loadMoreCalls)
        compose.onNodeWithText("Couldn't load more.").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        compose.waitForIdle()
        assertEquals(1, control.loadMoreCalls)
    }

    @Test
    fun duplicateResultKeysDoNotCrashAndBothRowsShow() {
        val control = SearchControl().apply {
            query = "same"
            results = listOf(
                Hit(1, "First with this key", "One"),
                Hit(1, "Second with this key", "Two"),
                Hit(1, "Third with this key", "Three"),
            )
        }
        compose.setWeaveContent { Harness(control) }
        compose.onNodeWithText("First with this key").assertIsDisplayed()
        compose.onNodeWithText("Second with this key").assertIsDisplayed()
        compose.onNodeWithText("Third with this key").assertIsDisplayed()
    }

    @Test
    fun loadingShowsSkeletonRowsAndNeverNoResults() {
        val control = SearchControl()
        control.onSearchHook = { control.status = WeaveScreenStatus.Loading }
        compose.setWeaveContent { Harness(control) }
        submit("chai")
        compose.onNodeWithText("No results").assertDoesNotExist()
        compose.onNodeWithContentDescription("Loading").assertExists()
        edit(control) { status = WeaveScreenStatus.Content }
        compose.onNodeWithText("No results").assertIsDisplayed()
    }

    @Test
    fun errorShowsRetryAndCallsIt() {
        val control = SearchControl()
        control.onSearchHook = { control.status = WeaveScreenStatus.Error }
        compose.setWeaveContent { Harness(control) }
        submit("chai")
        compose.onNodeWithText("Couldn't load").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        assertEquals(1, control.retryCalls)
    }

    @Test
    fun offlineWithResultsKeepsTheListWithABanner() {
        val control = SearchControl().apply {
            query = "chai"
            results = sampleHits
            status = WeaveScreenStatus.Offline
        }
        compose.setWeaveContent { Harness(control) }
        compose.onNodeWithText("You're offline").assertIsDisplayed()
        compose.onNodeWithText("Showing saved results.").assertIsDisplayed()
        compose.onNodeWithText("Pay TNEB electricity bill").assertIsDisplayed()
    }

    @Test
    fun offlineWithoutResultsShowsTheOfflineError() {
        val control = SearchControl().apply {
            query = "chai"
            status = WeaveScreenStatus.Offline
        }
        compose.setWeaveContent { Harness(control) }
        compose.onNodeWithText("You're offline").assertIsDisplayed()
        compose.onNodeWithText("Connect to the internet and try again.").assertIsDisplayed()
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        assertEquals(1, control.retryCalls)
    }

    @Test
    fun noResultsNamesTheSearchedWordsAndShowAllReturnsToTheFirstScope() {
        val control = SearchControl().apply {
            query = "cha"
            scope = "Notes"
            status = WeaveScreenStatus.Empty
        }
        compose.setWeaveContent { Harness(control) }
        compose.onNodeWithText("No results").assertIsDisplayed()
        compose.onNodeWithText("Nothing matches “cha”. Try different words or fewer filters.").assertIsDisplayed()
        assertEquals("No results", announcement())
        compose.onNodeWithText("Show all").performClick()
        compose.waitForIdle()
        assertEquals(listOf("All"), control.scopeChanges)
        edit(control) { scope = "All" }
        compose.onNodeWithText("Show all").assertDoesNotExist()
        edit(control) { scope = null }
        compose.onNodeWithText("Show all").assertDoesNotExist()
    }

    @Test
    fun announcementIsSaidOncePerSearchAndNotWhileTypingOrPaging() {
        val control = SearchControl()
        control.counts = emptyMap() // without counts the loaded rows are what is said
        var firstSearch = true
        control.onSearchHook = {
            control.status = WeaveScreenStatus.Content
            control.results = if (firstSearch) {
                firstSearch = false
                listOf(sampleHits[1])
            } else {
                sampleHits
            }
        }
        compose.setWeaveContent { Harness(control) }
        field().performTextInput("cha")
        compose.waitForIdle()
        assertEquals("", announcement())
        field().performImeAction()
        compose.waitForIdle()
        assertEquals("1 result", announcement())
        edit(control) { results = sampleHits }
        assertEquals("1 result", announcement())
        field().performTextReplacement("chai")
        compose.waitForIdle()
        assertEquals("", announcement())
        field().performImeAction()
        compose.waitForIdle()
        assertEquals("6 results", announcement())
    }

    @Test
    fun backArrowLeavesAtOnceAndTwoQuickTapsActOnce() {
        val control = SearchControl().apply {
            query = "chai"
            results = sampleHits
        }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent { Harness(control) }
        frames(5)
        compose.onNodeWithTag(SEARCH_BACK_TAG).performClick()
        compose.onNodeWithTag(SEARCH_BACK_TAG).performClick()
        assertEquals(1, control.backCalls)
        compose.mainClock.advanceTimeBy(1000)
        frames(5)
        compose.onNodeWithTag(SEARCH_BACK_TAG).performClick()
        assertEquals(2, control.backCalls)
    }

    @Test
    fun systemBackLeavesFromTheResults() {
        val control = SearchControl().apply {
            query = "chai"
            results = sampleHits
        }
        compose.setWeaveContent { Harness(control) }
        platformBack()
        assertEquals(1, control.backCalls)
    }

    @Test
    fun noBackMeansNoArrowAndSystemBackIsUntouched() {
        val control = SearchControl()
        compose.setWeaveContent { Harness(control, onBack = null) }
        compose.onNodeWithTag(SEARCH_BACK_TAG).assertDoesNotExist()
        platformBack()
        assertTrue("system Back falls through to the activity", compose.activity.isFinishing)
    }

    @Test
    fun tapAndBackInTheMiddleOfATransition() {
        val control = SearchControl()
        control.onSearchHook = { control.status = WeaveScreenStatus.Loading }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent { Harness(control) }
        frames(5)
        field().performTextInput("cha")
        frames(5)
        val bounds = compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().boundsInRoot
        val centre = Offset(bounds.center.x, bounds.center.y)
        field().performImeAction()
        frames(1)
        // Midway through the fade to the skeleton: the suggestion that is leaving must not take the tap.
        compose.onRoot().performTouchInput { click(centre) }
        frames(1)
        assertTrue("a tap on the leaving page does nothing", control.suggestionTaps.isEmpty())
        val leavingLine = compose.weaveProbe().lines().firstOrNull { it.contains("weave-suggestion-0") }
        assertTrue("the leaving page is not offered to a screen reader: $leavingLine", leavingLine?.contains("NOT OFFERED") == true)
        platformBack()
        assertEquals(1, control.backCalls)
        edit(control) {
            status = WeaveScreenStatus.Content
            results = sampleHits
        }
        frames(60)
        compose.onNodeWithText("Pay TNEB electricity bill").assertIsDisplayed()
        field().performTextReplacement("coff")
        frames(1)
        val leavingCentre = compose.onNodeWithTag("hit-1").fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { click(Offset(leavingCentre.x, leavingCentre.y)) }
        frames(1)
        assertTrue("a tap on the leaving results page does not open a row", control.opened.isEmpty())
        frames(60)
    }

    @Test
    fun aLateAnswerDoesNotShowUnderANewerQuery() {
        val control = SearchControl()
        control.onSearchHook = { control.status = WeaveScreenStatus.Loading }
        compose.setWeaveContent { Harness(control) }
        submit("chai")
        field().performTextReplacement("coffee")
        compose.waitForIdle()
        edit(control) {
            results = listOf(Hit(9, "Late chai answer", "Too late"))
            status = WeaveScreenStatus.Content
        }
        compose.onNodeWithText("Late chai answer").assertDoesNotExist()
        field().performImeAction()
        compose.waitForIdle()
        edit(control) {
            results = listOf(Hit(10, "Coffee answer", "On time"))
            status = WeaveScreenStatus.Content
        }
        compose.onNodeWithText("Coffee answer").assertIsDisplayed()
        compose.onNodeWithText("Late chai answer").assertDoesNotExist()
    }

    @Test
    fun reduceMotionReachesTheResultsAtOnce() {
        val control = SearchControl()
        control.onSearchHook = {
            control.status = WeaveScreenStatus.Content
            control.results = sampleHits
        }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) { Harness(control) }
        frames(3)
        field().performTextInput("chai")
        frames(3)
        field().performImeAction()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Pay TNEB electricity bill").assertExists()
    }

    @Test
    fun rightToLeftPutsTheBackArrowAtTheEnd() {
        val control = SearchControl()
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Harness(control)
            }
        }
        val back = compose.onNodeWithTag(SEARCH_BACK_TAG).fetchSemanticsNode().boundsInRoot
        val fieldBounds = compose.onNodeWithTag(SEARCH_FIELD_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "back stands to the right of the field in right-to-left",
            back.center.x > fieldBounds.center.x,
        )
    }

    @Test
    fun rotationKeepsTheResultsAndTheScroll() {
        val control = SearchControl().apply {
            query = "task"
            results = manyHits
        }
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                Harness(control, keyboardMode = true)
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(10)
        compose.waitForIdle()
        val before = compose.onNodeWithTag("hit-11").fetchSemanticsNode().boundsInRoot.top
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals("the scroll place survives rotation", before, compose.onNodeWithTag("hit-11").fetchSemanticsNode().boundsInRoot.top, 2f)
        compose.onNodeWithTag("hit-11").assertIsDisplayed()
    }

    @Test
    fun rotationDoesNotFocusTheFieldAgain() {
        val control = SearchControl()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                Harness(control, keyboardMode = true)
            }
        }
        compose.waitForIdle()
        assertTrue("the field is focused on the first, empty opening", fieldFocused())
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertFalse("the field is not focused again after rotation", fieldFocused())
    }

    @Test
    fun regionalAndPhoneTextFindsSuggestions() {
        val control = SearchControl()
        compose.setWeaveContent { Harness(control) }
        field().performTextInput("98765 43210")
        compose.waitForIdle()
        compose.onNodeWithTag("weave-suggestion-0").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Recharge Jio — 98765 43210").fetchSemanticsNodes().isNotEmpty())
        field().performTextReplacement("தமிழ்")
        compose.waitForIdle()
        compose.onNodeWithTag("weave-suggestion-0").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("தமிழ் பாடல் பட்டியல்").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun aLongResultIsOfferedWholeToTheScreenReader() {
        val longTitle = "A very long result title about the ₹1,240 electricity bill for December that goes on and on"
        val control = SearchControl().apply {
            query = "long"
            results = listOf(Hit(1, longTitle, "98765 43210"))
        }
        compose.setWeaveContent { Harness(control) }
        val probe = compose.weaveProbe()
        println(probe)
        assertTrue("the whole long title is in what TalkBack is told", probe.contains(longTitle))
    }

    @Test
    fun everyStatePassesTheAccessibilityRules() {
        val control = SearchControl()
        control.onSearchHook = { control.status = WeaveScreenStatus.Content; control.results = sampleHits }
        compose.setWeaveContent { Harness(control) }
        compose.assertWeaveA11y()
        field().performTextInput("cha")
        compose.waitForIdle()
        compose.assertWeaveA11y()
        field().performImeAction()
        compose.waitForIdle()
        compose.assertWeaveA11y()
        edit(control) { status = WeaveScreenStatus.Loading }
        compose.assertWeaveA11y()
        edit(control) { status = WeaveScreenStatus.Error }
        compose.assertWeaveA11y()
        edit(control) {
            status = WeaveScreenStatus.Offline
            results = emptyList()
        }
        compose.assertWeaveA11y()
        edit(control) { status = WeaveScreenStatus.Content }
        compose.assertWeaveA11y()
    }

    @Test
    fun searchingWithEmptyTextStillSubmits() {
        val control = SearchControl()
        control.onSearchHook = {
            control.status = WeaveScreenStatus.Content
            control.results = sampleHits
        }
        compose.setWeaveContent { Harness(control) }
        field().performImeAction()
        compose.waitForIdle()
        assertEquals(listOf(""), control.searches)
        // Nothing typed is no search: the recents stay (review of W4-06).
        compose.onNodeWithText("pay electricity bill").assertIsDisplayed()
        compose.onNodeWithText("Pay TNEB electricity bill").assertDoesNotExist()
    }

    @Test
    fun enumScopesWithNoneChosenShowNoChipSelected() {
        compose.setWeaveContent {
            WeaveSearchScreen(
                query = "chai",
                onQueryChange = {},
                onSearch = {},
                scopes = listOf(TestScope.All, TestScope.Tasks),
                scope = null,
                scopeLabel = { it.name },
                results = sampleHits,
                resultKey = { it.id },
            ) { hit -> WeaveListRow(hit.title, modifier = Modifier.testTag("enum-hit-${hit.id}")) }
        }
        compose.onNodeWithTag("enum-hit-1").assertIsDisplayed()
        val selected = compose.onNodeWithTag("weave-scope-0").fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.Selected)
        assertEquals(false, selected)
    }

    @Test
    fun theFieldKeepsFocusWhileTypingAndSearching() {
        val control = SearchControl()
        control.onSearchHook = {
            control.status = WeaveScreenStatus.Content
            control.results = sampleHits
        }
        compose.setWeaveContent { Harness(control, keyboardMode = true) }
        field().performTextInput("cha")
        compose.waitForIdle()
        assertTrue(fieldFocused())
        field().performImeAction()
        compose.waitForIdle()
        assertTrue(fieldFocused())
        field().performTextInput("i")
        compose.waitForIdle()
        assertTrue(fieldFocused())
        compose.onNodeWithTag("weave-suggestion-0").assertIsDisplayed()
    }


    /** The loading rows are the height of the result rows that follow. */
    @Test
    fun loadingSkeletonRowsMatchLoadedResultRows() {
        val control = SearchControl().apply {
            query = "chai"
            status = WeaveScreenStatus.Loading
        }
        compose.setWeaveContent(reduceMotion = true) { Harness(control) }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("weave-search-skeleton-row-0", useUnmergedTree = true).getBoundsInRoot().height.value
        edit(control) {
            results = sampleHits
            status = WeaveScreenStatus.Content
        }
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("hit-${sampleHits.first().id}").getBoundsInRoot().height.value
        assertEquals("the skeleton row is the loaded result's height", loaded, skeleton, 0.5f)
    }
}
