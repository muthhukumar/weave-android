package com.muthukumar.weave.templates

import android.graphics.Insets
import android.os.Bundle
import android.os.Parcel
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.platform.app.InstrumentationRegistry
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSuggestion
import com.muthukumar.weave.components.WeaveSuggestionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the review of the search screen found: each test failed on the screen as it was handed in. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchScreenReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private data class Place(val id: Int, val name: String)

    private var query by mutableStateOf("")
    private var results by mutableStateOf(emptyList<Place>())
    private var status by mutableStateOf(WeaveScreenStatus.Content)
    private var loadState by mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle)
    private var scope by mutableStateOf("All")
    private var total by mutableStateOf<Int?>(null)
    private var suggestions by mutableStateOf(emptyList<WeaveSuggestion>())
    private var loadMoreCalls by mutableIntStateOf(0)
    private val keyboard = mutableListOf<String>()

    private fun places(range: IntRange) = range.map { Place(it, "Place $it") }

    private fun show() {
        val recorder = object : SoftwareKeyboardController {
            override fun show() { keyboard += "show" }
            override fun hide() { keyboard += "hide" }
        }
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides recorder) {
                WeaveSearchScreen(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = {},
                    suggestions = suggestions,
                    scopes = listOf("All", "People"),
                    scope = scope,
                    onScopeChange = { scope = it },
                    scopeCount = { total },
                    results = results,
                    status = status,
                    loadState = loadState,
                    onLoadMore = { loadMoreCalls++ },
                    result = { place ->
                        var opened by rememberSaveable { mutableStateOf(place.id) }
                        WeaveListRow(place.name, Modifier.testTag("place-${place.id}"), onClick = { opened++ })
                    },
                )
            }
        }
        compose.waitForIdle()
    }

    private fun set(block: () -> Unit) {
        compose.runOnUiThread(block)
        compose.waitForIdle()
    }

    private fun toEnd(index: Int) {
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(index)
        compose.waitForIdle()
    }

    @Test
    fun aListWhosePageIsThereAtOnceAsksForTheNextOne() {
        results = places(1..30)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveListScreen(
                title = "Places",
                items = results,
                key = { it.id },
                loadState = loadState,
                onLoadMore = { loadMoreCalls++ },
                empty = {},
                item = { place, _ -> WeaveListRow(place.name) },
            )
        }
        toEnd(29)
        assertEquals(1, loadMoreCalls)
        set { results = places(1..60) }
        toEnd(59)
        assertEquals(2, loadMoreCalls)
    }

    private fun announcement() = compose.onNodeWithTag(SEARCH_ANNOUNCE_TAG).fetchSemanticsNode()
        .config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString().orEmpty()

    @Test
    fun rowsWithoutAKeyOfTheirOwnSurviveTheAppBeingPutAway() {
        query = "place"
        results = places(1..5)
        show()
        compose.onNodeWithText("Place 1").performClick()
        compose.waitForIdle()
        // What Android does with a screen it puts away: its state has to fit into a parcel.
        compose.runOnUiThread {
            val state = Bundle()
            InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(compose.activity, state)
            val parcel = Parcel.obtain()
            try {
                parcel.writeBundle(state)
            } finally {
                parcel.recycle()
            }
        }
    }

    @Test
    fun theLastPageIsTheLastPage() {
        query = "place"
        results = places(1..30)
        show()
        toEnd(29)
        assertEquals(1, loadMoreCalls)
        set { results = places(1..32); loadState = WeaveLoadState.End }
        toEnd(31)
        assertEquals("nothing is asked for after the end", 1, loadMoreCalls)
    }

    @Test
    fun rowsThatArriveBeforeTheirLoadStateDontAskTwice() {
        query = "place"
        results = places(1..30)
        show()
        toEnd(29)
        set { loadState = WeaveLoadState.Loading }
        set { results = places(1..32) }
        toEnd(31)
        assertEquals(1, loadMoreCalls)
    }

    @Test
    fun aNewSearchPagesAgain() {
        query = "place"
        results = places(1..30)
        show()
        toEnd(29)
        assertEquals(1, loadMoreCalls)
        // The page never came, because the person searched for something else.
        set { query = "pla" }
        compose.onNode(hasSetTextAction()).performImeAction()
        set { results = places(101..120) }
        toEnd(19)
        assertEquals(2, loadMoreCalls)
    }

    @Test
    fun theSameNumberIsSaidAgainForAnotherSearch() {
        query = "place"
        results = places(1..6)
        show()
        assertEquals("6 results", announcement())
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { scope = "People"; results = places(11..16) }
        val said = List(12) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            announcement()
        }
        assertTrue("a screen reader only speaks when the words change: $said", said.contains("") && said.last() == "6 results")
    }

    @Test
    fun theAnnouncementSaysHowManyThereAreNotHowManyAreLoaded() {
        query = "place"
        results = places(1..6)
        total = 24
        show()
        assertEquals("24 results", announcement())
    }

    @Test
    fun anEmptySearchLeavesTheRecentsWhereTheyAre() {
        suggestions = listOf(WeaveSuggestion("r", "chai near Jayanagar", WeaveSuggestionKind.Recent))
        show()
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.waitForIdle()
        compose.onNodeWithText("chai near Jayanagar").assertExists()
        compose.onNodeWithText("No results").assertDoesNotExist()
    }

    @Test
    fun aTappedRecentPutsTheKeyboardAway() {
        suggestions = listOf(WeaveSuggestion("r", "chai near Jayanagar", WeaveSuggestionKind.Recent))
        show()
        keyboard.clear()
        compose.onNodeWithText("chai near Jayanagar").performClick()
        compose.waitForIdle()
        assertEquals("hide", keyboard.lastOrNull())
    }

    @Test
    fun theLastSuggestionScrollsAboveTheKeyboard() {
        suggestions = (1..20).map { WeaveSuggestion("r$it", "recent $it", WeaveSuggestionKind.Recent) }
        show()
        val density = compose.activity.resources.displayMetrics.density
        val ime = (300 * density).toInt()
        compose.runOnUiThread {
            compose.activity.window.decorView.dispatchApplyWindowInsets(
                WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, ime))
                    .setVisible(WindowInsets.Type.ime(), true)
                    .build(),
            )
        }
        compose.waitForIdle()
        repeat(4) { compose.onNode(hasScrollAction() and hasAnyDescendant(hasText("recent 20"))).performTouchInput { swipeUp() } }
        compose.waitForIdle()
        val bottom = compose.onNodeWithText("recent 20").fetchSemanticsNode().boundsInRoot.bottom
        val room = compose.activity.window.decorView.height - ime
        assertTrue("bottom $bottom, keyboard starts at $room", bottom <= room)
    }
}
