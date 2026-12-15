package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveHeightClass
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.WeaveWindow
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val PLACEHOLDER = "Search people, notes and tasks"
private val SUGGESTIONS = listOf(
    WeaveSuggestion(1, "Chai Point, MG Road", WeaveSuggestionKind.Recent),
    WeaveSuggestion(2, "Chai with Meera", WeaveSuggestionKind.Suggestion, subtitle = "Note"),
    WeaveSuggestion(3, "Ravi Kulkarni", WeaveSuggestionKind.Result, subtitle = "Person"),
)

@Composable
private fun Suggestions(query: String = "") {
    WeaveSearchSuggestions(query, SUGGESTIONS, onSelect = {})
}

@Composable
private fun Scopes() {
    WeaveSearchScopes(
        scopes = listOf("All", "People", "Notes", "Tasks"),
        selected = "Notes",
        onSelect = {},
        label = { it },
        count = { if (it == "All") 42 else if (it == "People") 12 else if (it == "Notes") 7 else 23 },
    )
}

@Composable
private fun Bar(
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
    query: String = "",
    onQueryChange: (String) -> Unit = {},
    onSearch: (String) -> Unit = {},
    scopes: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    WeaveSearchBar(query, onQueryChange, expanded, onExpandedChange, onSearch, placeholder = PLACEHOLDER, scopes = scopes, content = content)
}

/** One caller-owned state that answers every change at once, like a screen's own state. */
@Composable
private fun LiveBar(
    startExpanded: Boolean = false,
    scopes: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.(query: String) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(startExpanded) }
    var query by remember { mutableStateOf("") }
    Bar(expanded, { expanded = it }, query, { query = it }, scopes = scopes, content = { content(query) })
}

private class FakeKeyboard : SoftwareKeyboardController {
    var shows = 0
    var hides = 0
    override fun show() { shows++ }
    override fun hide() { hides++ }
}

@RunWith(RobolectricTestRunner::class)
class WeaveSearchBarTest {
    @get:Rule val compose = createComposeRule()

    private val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }

    private fun boundsOf(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun fieldFocused(): Boolean =
        compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true

    private fun scrollOf(tag: String): Float =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke() ?: -1f

    // ---- pictures ---------------------------------------------------------------------------------

    @Test
    fun searchBar() = compose.weaveSnapshot("WeaveSearchBar", weaveVariants(TestThemes.all)) {
        Bar()
    }

    @Test
    fun searchBarWithQuery() = compose.weaveSnapshot("WeaveSearchBar_query", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Bar(query = "chai")
    }

    @Test
    fun expandedWithSuggestions() = compose.weaveWindowSnapshot("WeaveSearchBar_expanded", weaveVariants(TestThemes.all)) {
        Bar(expanded = true, query = "chai", content = { Suggestions("chai") })
    }

    @Test
    fun expandedWithScopesAndResults() = compose.weaveWindowSnapshot(
        "WeaveSearchBar_expandedScopes",
        weaveVariants(TestThemes.all, fontScales = listOf(1f)),
    ) {
        Bar(expanded = true, query = "chai", scopes = { Scopes() }) {
            WeaveSearchSuggestions("chai", SUGGESTIONS.filter { it.kind == WeaveSuggestionKind.Result }, onSelect = {})
        }
    }

    @Test
    fun expandedEmpty() = compose.weaveWindowSnapshot(
        "WeaveSearchBar_expandedEmpty",
        weaveVariants(TestThemes.all, fontScales = listOf(1f)),
    ) {
        Bar(expanded = true)
    }

    @Test
    fun popoverOnWideWindows() = compose.weaveWindowSnapshot(
        "WeaveSearchBar_popover",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Foldable, WeaveTestWidth.Tablet)),
        window = isPopup(),
    ) {
        Bar(expanded = true, query = "chai", scopes = { Scopes() }, content = { Suggestions("chai") })
    }

    /** One frame halfway through the growing, for a person to look at the motion. */
    @Test
    fun halfwayThroughTheGrowing() {
        var expanded by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Bar(expanded, { expanded = it }, query = "chai", content = { Suggestions("chai") })
            }
        }
        compose.mainClock.advanceTimeBy(300)
        val trigger = boundsOf(SEARCH_TRIGGER_TAG)
        expanded = true
        Snapshot.sendApplyNotifications()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
        var frames = 0
        var field: Rect? = null
        while (frames < 80) {
            compose.mainClock.advanceTimeByFrame()
            field = runCatching { boundsOf(SEARCH_FIELD_TAG) }.getOrNull()
            frames++
            if (field != null && field.width > 0f && field.width <= trigger.width - 40f) break
        }
        compose.waitForIdle()
        compose.onNode(androidx.compose.ui.test.isDialog()).captureRoboImage(
            "src/test/snapshots/WeaveSearchBar_growing/northstar_geistLight_font1.0_halfway.png",
            roborazziOptions = com.muthukumar.weave.testing.WeaveRoborazziOptions,
        )
    }

    // ---- the trigger and who decides ---------------------------------------------------------------

    @Test
    fun theTriggerOnlyAsksForExpandedAndTwoQuickTapsAskOnce() {
        var calls = 0
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = true) { Bar(onExpandedChange = { calls++ }) } }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        assertEquals(1, calls)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        assertEquals("a second tap inside the double-tap time asks nothing", 1, calls)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        assertEquals("after the double-tap time a tap asks again", 2, calls)
    }

    @Test
    fun aCallerThatAnswersLateOpensThenAndOneThatNeverAnswersChangesNothing() {
        var expanded by mutableStateOf(false)
        var answerLater by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val scope = rememberCoroutineScope()
                Bar(
                    expanded = expanded,
                    onExpandedChange = { want ->
                        if (answerLater) scope.launch { delay(200); expanded = want }
                    },
                )
            }
        }
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithTag(SEARCH_FIELD_TAG).assertDoesNotExist()
        // Nothing opens by itself when the caller never answers.
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithTag(SEARCH_FIELD_TAG).assertDoesNotExist()
        // A caller that answers 200 ms later opens it then.
        answerLater = true
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        compose.mainClock.advanceTimeBy(250)
        compose.waitForIdle()
        compose.onNodeWithTag(SEARCH_FIELD_TAG).assertExists()
    }

    // ---- the field ---------------------------------------------------------------------------------

    @Test
    fun theFieldTakesFocusAndShowsTheKeyboardOncePerOpening() {
        val keyboard = FakeKeyboard()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) { LiveBar() }
            }
        }
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        compose.waitForIdle()
        assertTrue("the field is focused", fieldFocused())
        assertEquals("the keyboard is asked once", 1, keyboard.shows)
        compose.onNodeWithContentDescription("Back").requestFocus()
        compose.waitForIdle()
        assertEquals("no second ask while it stays open", 1, keyboard.shows)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        compose.waitForIdle()
        assertEquals("once per opening", 2, keyboard.shows)
    }

    @Test
    fun theCursorIsAtTheEndOfTheQuery() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { LiveBar(startExpanded = true) } }
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performTextInput("chai")
        compose.waitForIdle()
        val range = compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.TextSelectionRange)
        assertEquals("the cursor is after the last letter", 4, range?.end)
    }

    @Test
    fun escapeCollapsesOnceAndLeavesTheQueryAlone() {
        var calls = 0
        var query by mutableStateOf("chai")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Bar(expanded = true, query = query, onQueryChange = { query = it }, onExpandedChange = { calls++ })
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onNode(editable, useUnmergedTree = true).performKeyInput { pressKey(Key.Escape) }
        assertEquals("Escape asks to collapse once", 1, calls)
        assertEquals("and does not clear the query", "chai", query)
        compose.mainClock.advanceTimeByFrame()
        compose.onNode(editable, useUnmergedTree = true).performKeyInput { pressKey(Key.Escape) }
        assertEquals("the second Escape inside the double-tap time asks nothing", 1, calls)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNode(editable, useUnmergedTree = true).performKeyInput { pressKey(Key.Escape) }
        assertEquals("a refused collapse can be asked again", 2, calls)
    }

    @Test
    fun theBackArrowWaitsUntilTheFieldHasArrived() {
        var expanded by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = false) { Bar(expanded, { expanded = it }) } }
        compose.mainClock.advanceTimeBy(300)
        expanded = true
        Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").assertIsNotEnabled()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithContentDescription("Back").assertIsEnabled()
    }

    @Test
    fun backArrowCollapsesOnce() {
        var calls = 0
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = true) { Bar(expanded = true, onExpandedChange = { calls++ }) } }
        compose.mainClock.advanceTimeBy(500)
        val back = compose.onNodeWithContentDescription("Back")
        back.performClick()
        assertEquals(1, calls)
        compose.mainClock.advanceTimeByFrame()
        back.performClick()
        assertEquals("a second tap inside the double-tap time asks nothing", 1, calls)
    }

    @Test
    fun systemBackCollapses() {
        var calls = 0
        compose.setContent { NorthstarTheme(reduceMotion = true) { Bar(expanded = true, onExpandedChange = { calls++ }) } }
        compose.waitForIdle()
        compose.runOnUiThread { org.robolectric.shadows.ShadowDialog.getLatestDialog().onBackPressed() }
        assertEquals(1, calls)
    }

    @Test
    fun collapsingKeepsTheQueryAndTheTriggerShowsIt() {
        var expanded by mutableStateOf(true)
        var query by mutableStateOf("chai")
        compose.setContent { NorthstarTheme(reduceMotion = true) { Bar(expanded, { expanded = it }, query, { query = it }) } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertFalse(expanded)
        assertEquals("chai", query)
        compose.onNodeWithText("chai", useUnmergedTree = true).assertExists()
    }

    @Test
    fun theSearchKeySearchesTheTextOfThatMomentKeepsTheLayerOpenAndHidesTheKeyboard() {
        val keyboard = FakeKeyboard()
        var searched: String? = null
        var query by mutableStateOf("")
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                    Bar(expanded = true, query = query, onQueryChange = { query = it }, onSearch = { searched = it })
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performTextInput("chai")
        compose.onNode(editable, useUnmergedTree = true).performImeAction()
        compose.waitForIdle()
        assertEquals("chai", searched)
        assertEquals("the keyboard is hidden", 1, keyboard.hides)
        compose.onNodeWithTag(SEARCH_FIELD_TAG).assertExists()
    }

    // ---- what changes while it is open --------------------------------------------------------------

    @Test
    fun rotationKeepsExpandedTheQueryAndTheCursor() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            NorthstarTheme(reduceMotion = false) {
                var expanded by rememberSaveable { mutableStateOf(true) }
                var query by rememberSaveable { mutableStateOf("chai") }
                Bar(expanded, { expanded = it }, query, { query = it })
            }
        }
        compose.waitForIdle()
        val trigger = boundsOf(SEARCH_TRIGGER_TAG)
        for (round in 1..2) {
            compose.mainClock.autoAdvance = false
            restoration.emulateSavedInstanceStateRestore()
            compose.mainClock.advanceTimeByFrame()
            compose.mainClock.advanceTimeByFrame()
            val field = boundsOf(SEARCH_FIELD_TAG)
            val slot = boundsOf(SEARCH_SLOT_TAG)
            assertEquals("round $round: the field is at its place, not on the way from the trigger: $field vs $slot", slot.left, field.left, 1f)
            assertEquals(slot.top, field.top, 1f)
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            val config = compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode().config
            assertEquals("the query is kept", "chai", config.getOrNull(SemanticsProperties.EditableText)?.text)
            assertEquals("the cursor is kept at the end", 4, config.getOrNull(SemanticsProperties.TextSelectionRange)?.end)
        }
    }

    @Test
    fun aSearchBarThatStartsOpenIsDrawnAtItsPlaceWithoutAnOpeningAnimation() {
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = false) { Bar(expanded = true) } }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val trigger = boundsOf(SEARCH_TRIGGER_TAG)
        val field = boundsOf(SEARCH_FIELD_TAG)
        val slot = boundsOf(SEARCH_SLOT_TAG)
        val there = (field.left - trigger.left) / (slot.left - trigger.left)
        assertTrue("it is drawn at its place, not on the way from the trigger: $field vs $slot", there > 0.9f)
        val down = (field.top - trigger.top) / (slot.top - trigger.top)
        assertTrue("and at its height: $field vs $slot", down > 0.9f)
    }

    @Test
    fun aWindowThatChangesStaysExpandedWithQueryAndScroll() {
        var wide by mutableStateOf(false)
        var query by mutableStateOf("chai") // another query would start at the top
        compose.setContent {
            val window = if (wide) {
                WeaveWindow(WeaveWidthClass.Expanded, WeaveHeightClass.Medium, 1280.dp, 800.dp, pointer = false, keyboard = false)
            } else {
                WeaveWindow(WeaveWidthClass.Compact, WeaveHeightClass.Medium, 411.dp, 891.dp, pointer = false, keyboard = false)
            }
            WeavePreview(window = window) {
                var expanded by remember { mutableStateOf(true) }
                WeaveSearchBar(query, { query = it }, expanded, { expanded = it }, {}, placeholder = PLACEHOLDER) {
                    repeat(60) { WeaveText("Row " + it) }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(SEARCH_CONTENT_TAG, useUnmergedTree = true).performTouchInput { swipeUp() }
        compose.waitForIdle()
        val scrolled = scrollOf(SEARCH_CONTENT_TAG)
        assertTrue("the content scrolled: $scrolled", scrolled > 0f)
        wide = true
        compose.waitForIdle()
        compose.onNodeWithTag(SEARCH_FIELD_TAG).assertExists()
        assertTrue("the field still has the focus", fieldFocused())
        assertEquals("the scroll place is kept", scrolled, scrollOf(SEARCH_CONTENT_TAG), 1f)
        assertEquals(
            "the query is kept",
            "chai",
            compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode()
                .config.getOrNull(SemanticsProperties.EditableText)?.text,
        )
    }

    // ---- motion ------------------------------------------------------------------------------------

    @Test
    fun theFieldGrowsFromTheTriggerAndGoesBackToIt() {
        var expanded by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = false) { Bar(expanded, { expanded = it }) } }
        compose.mainClock.advanceTimeBy(300)
        expanded = true
        Snapshot.sendApplyNotifications()
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(2_000)
        val trigger = boundsOf(SEARCH_TRIGGER_TAG)
        val arrived = boundsOf(SEARCH_FIELD_TAG)
        assertTrue("it arrived narrower than the trigger: " + arrived.width, arrived.width < trigger.width - 10)
        assertTrue("it arrived lower than the trigger: " + arrived.top, arrived.top > trigger.top)
        expanded = false
        Snapshot.sendApplyNotifications()
        val all = compose.weaveFrames(80) { runCatching { boundsOf(SEARCH_FIELD_TAG) }.getOrNull() }.filterNotNull()
        val widths = all.map { it.width }
        val reach = widths.indexOfFirst { it >= trigger.width - 1f }
        val path = if (reach >= 0) widths.take(reach + 1) else widths
        assertTrue("it leaves from where it was: " + path.first() + " from " + arrived.width, kotlin.math.abs(path.first() - arrived.width) < 30f)
        assertTrue("it moves through more than four widths: " + path.distinct(), path.distinct().size > 4)
        assertTrue("it only widens on the way back: $path", path.zipWithNext().all { (a, b) -> b >= a - 0.5f })
        assertTrue("it comes back to the trigger: " + path.last() + " of " + trigger.width, path.last() >= trigger.width - 1f)
    }

    @Test
    fun reduceMotionSnapsToTheEndWithoutTravel() {
        var expanded by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = true) { Bar(expanded, { expanded = it }) } }
        compose.mainClock.advanceTimeBy(300)
        val trigger = boundsOf(SEARCH_TRIGGER_TAG)
        expanded = true
        Snapshot.sendApplyNotifications()
        val frames = compose.weaveFrames(8) { boundsOf(SEARCH_FIELD_TAG) }
        val widths = frames.map { it.width }.filter { it > 0f }.distinct()
        val slot = boundsOf(SEARCH_SLOT_TAG)
        assertTrue("it snaps: no width between the trigger's and its place: $widths", widths.all { it == trigger.width || kotlin.math.abs(it - slot.width) < 1f })
    }

    @Test
    fun turningRoundHalfwayStartsWhereItIs() {
        var expanded by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = false) { Bar(expanded, { expanded = it }) } }
        compose.mainClock.advanceTimeBy(300)
        expanded = true
        Snapshot.sendApplyNotifications()
        val opening = compose.weaveFrames(80) { runCatching { boundsOf(SEARCH_FIELD_TAG) }.getOrNull() }.filterNotNull()
        expanded = false
        Snapshot.sendApplyNotifications()
        val closing = compose.weaveFrames(3) { runCatching { boundsOf(SEARCH_FIELD_TAG) }.getOrNull() }.filterNotNull()
        val turned = closing.first().width - opening.last().width
        assertTrue("no jump when it turns: " + opening.last().width + " then " + closing.first().width, kotlin.math.abs(turned) < 40f)
        assertTrue("it goes back: " + closing.last().width + " from " + opening.last().width, closing.last().width > opening.last().width)
        expanded = true
        Snapshot.sendApplyNotifications()
        val again = compose.weaveFrames(3) { runCatching { boundsOf(SEARCH_FIELD_TAG) }.getOrNull() }.filterNotNull()
        assertTrue("and turns again without a jump: " + closing.last().width + " then " + again.first().width, kotlin.math.abs(again.first().width - closing.last().width) < 40f)
    }

    @Test
    fun backGoesToTheTriggerPlaceAtThatMoment() {
        var expanded by mutableStateOf(true)
        var shifted by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Column(Modifier.padding(top = if (shifted) 80.dp else 0.dp)) { Bar(expanded, { expanded = it }) }
            }
        }
        compose.mainClock.advanceTimeBy(600)
        shifted = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(400)
        val trigger = boundsOf(SEARCH_TRIGGER_TAG)
        expanded = false
        Snapshot.sendApplyNotifications()
        val frames = compose.weaveFrames(120) { runCatching { boundsOf(SEARCH_FIELD_TAG) }.getOrNull() }.filterNotNull()
        // The window's own exit scales what is left after the return; the return is what reaches its widest.
        val last = frames.maxBy { it.width }
        assertEquals("it returns to the moved trigger's left", trigger.left, last.left, 5f)
        assertEquals("it returns to the moved trigger's top", trigger.top, last.top, 5f)
        assertEquals("and its width", trigger.width, last.width, 5f)
    }

    @Test
    fun theFieldEndsExactlyOnItsSlot() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { LiveBar(startExpanded = true) } }
        compose.waitForIdle()
        val slot = boundsOf(SEARCH_SLOT_TAG)
        val field = boundsOf(SEARCH_FIELD_TAG)
        assertEquals(slot.left, field.left, 0.5f)
        assertEquals(slot.top, field.top, 0.5f)
        assertEquals(slot.width, field.width, 0.5f)
        assertEquals(slot.height, field.height, 0.5f)
    }

    // ---- content -----------------------------------------------------------------------------------

    @Test
    fun theScopesStayWhileTheContentScrolls() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                LiveBar(startExpanded = true, scopes = { Scopes() }) { repeat(60) { WeaveText("Row " + it) } }
            }
        }
        compose.waitForIdle()
        val scopes = compose.onNodeWithTag("weave-scope-0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag(SEARCH_CONTENT_TAG, useUnmergedTree = true).performTouchInput { swipeUp() }
        compose.waitForIdle()
        val after = compose.onNodeWithTag("weave-scope-0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals("the scopes did not move", scopes.top, after.top, 0.5f)
        assertTrue("the content did scroll", scrollOf(SEARCH_CONTENT_TAG) > 0f)
    }

    @Test
    fun aLazyListWithAFixedHeightWorksInTheContent() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                LiveBar(startExpanded = true) {
                    LazyColumn(Modifier.height(200.dp)) { items(100) { WeaveText("Row " + it) } }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Row 0").assertExists()
    }

    @Test
    fun anEmptyQuerySearchesAsTheFieldDoes() {
        var searched: String? = null
        compose.setContent { NorthstarTheme(reduceMotion = true) { Bar(expanded = true, onSearch = { searched = it }) } }
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performImeAction()
        assertEquals("an empty search is still a search", "", searched)
    }

    @Test
    fun rightToLeftPutsTheFieldBesideTheBackArrow() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl,
                ) {
                    LiveBar(startExpanded = true)
                }
            }
        }
        compose.waitForIdle()
        val back = compose.onNodeWithContentDescription("Back", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val field = boundsOf(SEARCH_FIELD_TAG)
        val slot = boundsOf(SEARCH_SLOT_TAG)
        assertTrue("the back arrow is on the right in a right-to-left layout: $back", back.left > 180f)
        assertTrue("the field is left of it: $field then $back", field.right <= back.left + 0.5f)
        assertEquals("and on its slot", slot.left, field.left, 0.5f)
        assertEquals(slot.width, field.width, 0.5f)
    }

    @Test
    fun thePopoverIsDialogMaxWidthAndFitsTheWindow() {
        var expected = 0f
        var pad = 0f
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            expected = with(androidx.compose.ui.platform.LocalDensity.current) { (Weave.size.dialogMaxWidth + Weave.space.space1 * 2).toPx() }
            pad = with(androidx.compose.ui.platform.LocalDensity.current) { Weave.space.space2.toPx() }
            LiveBar(startExpanded = true, scopes = { Scopes() }) { Suggestions("chai") }
        }
        compose.waitForIdle()
        val panel = boundsOf(SEARCH_PANEL_TAG)
        assertEquals("the popover surface is dialogMaxWidth wide, the node adds its shadow margin", expected, panel.width, 1f)
        val window = compose.onAllNodes(androidx.compose.ui.test.isRoot())[0].fetchSemanticsNode().boundsInRoot
        assertTrue(
            "it stays inside the window: $panel in $window",
            panel.left >= 0f && panel.right <= window.width + 0.5f && panel.bottom <= window.height + 0.5f,
        )
        assertEquals("the field sits at the top of the panel: $panel", panel.top + pad, boundsOf(SEARCH_FIELD_TAG).top, 2f)
    }

    @Test
    fun theTriggerKeepsItsRoomButThereIsOnlyOneFieldWhileOpen() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { LiveBar() } }
        compose.waitForIdle()
        val room = boundsOf(SEARCH_TRIGGER_TAG)
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        compose.waitForIdle()
        assertEquals("the trigger keeps its room", room, boundsOf(SEARCH_TRIGGER_TAG))
        assertEquals(
            "one field",
            1,
            compose.onAllNodes(androidx.compose.ui.test.hasSetTextAction(), useUnmergedTree = true).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun aFilledTriggerShowsTheQueryToTheReader() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { Bar(query = "chai") } }
        val probe = compose.weaveProbe()
        assertTrue("the query is the trigger's words:\n" + probe, probe.contains("text=chai"))
    }

    @Test
    fun indianTextGoesThroughWhole() {
        var searched: String? = null
        var query by mutableStateOf("")
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Bar(expanded = true, query = query, onQueryChange = { query = it }, onSearch = { searched = it })
            }
        }
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performTextInput("சாய் கடை 98765 43210 ₹240")
        compose.onNode(editable, useUnmergedTree = true).performImeAction()
        compose.waitForIdle()
        assertEquals("சாய் கடை 98765 43210 ₹240", searched)
    }

    @Test
    fun theFocusGoesBackToTheTriggerAfterCollapsing() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val input = androidx.compose.ui.platform.LocalInputModeManager.current
                LaunchedEffect(input) { input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
                LiveBar()
            }
        }
        compose.waitForIdle()
        fun focused() = compose.onNodeWithTag(SEARCH_TRIGGER_TAG, useUnmergedTree = true)
            .fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG, useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        assertTrue("the trigger starts with the focus", focused())
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        compose.waitForIdle()
        assertTrue("the layer takes it", fieldFocused())
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertTrue("the trigger has the focus again", focused())
    }

    // ---- what a screen reader gets -----------------------------------------------------------------

    @Test
    fun theLayerIsAPaneTitledByThePlaceholderAndTheTriggerIsNotOfferedWhileOpen() {
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) { LiveBar() }
        compose.waitForIdle()
        val before = compose.weaveProbe()
        assertTrue("the trigger is offered before:\n" + before, !before.contains("NOT OFFERED"))
        compose.onNodeWithTag(SEARCH_TRIGGER_TAG).performClick()
        compose.waitForIdle()
        val open = compose.weaveProbe()
        val triggerLine = open.lines().first { SEARCH_TRIGGER_TAG in it }
        assertTrue("the trigger keeps its room but is not offered: " + triggerLine, "NOT OFFERED" in triggerLine)
        val titles = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(PLACEHOLDER, titles.single().config[SemanticsProperties.PaneTitle])
        assertTrue("the field is offered:\n" + open, open.contains(SEARCH_FIELD_TAG))
    }
}
