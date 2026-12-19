package com.muthukumar.weave.components

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val SEARCH_ROWS = listOf(
    WeaveSuggestion("r1", "chai near Jayanagar", WeaveSuggestionKind.Recent),
    WeaveSuggestion("s1", "chai tapri Indiranagar", WeaveSuggestionKind.Suggestion, subtitle = "Tea stall"),
    WeaveSuggestion("s2", "chai from the office", WeaveSuggestionKind.Suggestion),
    WeaveSuggestion("p1", "Chai Point, MG Road", WeaveSuggestionKind.Result, subtitle = "Open until 11 pm"),
)

@Composable
private fun AsKeyboard(content: @Composable () -> Unit) {
    val input = LocalInputModeManager.current
    LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
    content()
}

private fun ImageBitmap.diffPixels(other: ImageBitmap): Int {
    val a = toPixelMap()
    val b = other.toPixelMap()
    var changed = 0
    for (y in 0 until minOf(a.height, b.height)) {
        for (x in 0 until minOf(a.width, b.width)) {
            if (a[x, y] != b[x, y]) changed++
        }
    }
    return changed
}

private fun ImageBitmap.inkCentroidX(): Float {
    val map = toPixelMap()
    val bg = map[0, 0]
    var weight = 0f
    var sum = 0f
    for (y in 0 until map.height) {
        for (x in 0 until map.width) {
            val c = map[x, y]
            val d = abs(c.red - bg.red) + abs(c.green - bg.green) + abs(c.blue - bg.blue)
            if (d > 0.08f) {
                weight += d
                sum += d * x
            }
        }
    }
    return if (weight == 0f) map.width / 2f else sum / weight
}

/** Search suggestions: kinds ordered and grouped, highlight, row targets and labels, folds, focus and slow callers. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchSuggestionsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun suggestions() = compose.weaveSnapshot("WeaveSearchSuggestions", weaveVariants(TestThemes.all)) {
        WeaveSearchSuggestions(
            query = "chai",
            suggestions = SEARCH_ROWS,
            onSelect = {},
            onFill = {},
            onRemoveRecent = {},
            onClearRecents = {},
        )
    }

    @Test
    fun withoutRecents() = compose.weaveSnapshot("WeaveSearchSuggestions_withoutRecents", weaveVariants(TestThemes.all)) {
        WeaveSearchSuggestions(
            query = "",
            suggestions = SEARCH_ROWS.filter { it.kind != WeaveSuggestionKind.Recent },
            onSelect = {},
            onFill = {},
        )
    }

    @Test
    fun narrow() = compose.weaveSnapshot("WeaveSearchSuggestions_narrow", weaveVariants(TestThemes.all)) {
        Box(Modifier.width(320.dp)) {
            WeaveSearchSuggestions(
                query = "தமிழ்",
                suggestions = listOf(
                    WeaveSuggestion("ta", "தமிழ் தேடல்", WeaveSuggestionKind.Recent),
                    WeaveSuggestion("hi", "हिन्दी खोज", WeaveSuggestionKind.Suggestion, subtitle = "தமிழ் நோட்டுகள்"),
                    WeaveSuggestion("hi2", "हिन्दी किताबें", WeaveSuggestionKind.Result),
                ),
                onSelect = {},
                onFill = {},
                onRemoveRecent = {},
                onClearRecents = {},
            )
        }
    }

    @Test
    fun focusRing() = compose.weaveKeyboardFocusSnapshot("WeaveSearchSuggestions_focus", "weave-suggestion-0") {
        WeaveSearchSuggestions(
            query = "chai",
            suggestions = SEARCH_ROWS,
            onSelect = {},
            onFill = {},
            onRemoveRecent = {},
            onClearRecents = {},
        )
    }

    @Test
    fun rowsAreGroupedRecentThenSuggestionThenResultInTheGivenOrder() {
        val mixed = listOf(
            WeaveSuggestion("p2", "Result two", WeaveSuggestionKind.Result),
            WeaveSuggestion("s2", "Suggestion two", WeaveSuggestionKind.Suggestion),
            WeaveSuggestion("r2", "Recent two", WeaveSuggestionKind.Recent),
            WeaveSuggestion("p1", "Result one", WeaveSuggestionKind.Result),
            WeaveSuggestion("s1", "Suggestion one", WeaveSuggestionKind.Suggestion),
            WeaveSuggestion("r1", "Recent one", WeaveSuggestionKind.Recent),
        )
        compose.setWeaveContent {
            WeaveSearchSuggestions(query = "", suggestions = mixed, onSelect = {})
        }
        val order = listOf(
            "Recent",
            "Recent two",
            "Recent one",
            "Suggestion two",
            "Suggestion one",
            "Result two",
            "Result one",
        ).map { text ->
            val nodes = compose.onAllNodesWithText(text, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes()
            assertTrue("$text is shown once, got ${nodes.size}", nodes.size == 1)
            nodes.single().boundsInRoot.top
        }
        assertEquals("groups and rows run top to bottom in order", order.sorted(), order)
        assertEquals("no group is empty", 7, order.size)
        compose.assertWeaveA11y()
    }

    @Test
    fun withoutRecentsThereIsNoRecentHeadingOrClear() {
        var clears by mutableIntStateOf(0)
        compose.setWeaveContent {
            WeaveSearchSuggestions(
                query = "",
                suggestions = SEARCH_ROWS.filter { it.kind != WeaveSuggestionKind.Recent },
                onSelect = {},
                onClearRecents = { clears++ },
            )
        }
        assertTrue(compose.onAllNodesWithText("Recent", ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Clear").fetchSemanticsNodes().isEmpty())
        assertEquals(0, clears)
    }

    @Test
    fun recentHeadingOnlyHasClearWhenThereIsACallback() {
        compose.setWeaveContent {
            WeaveSearchSuggestions(query = "", suggestions = SEARCH_ROWS, onSelect = {})
        }
        compose.onNodeWithText("Recent", ignoreCase = true).assertExists()
        assertTrue(compose.onAllNodesWithText("Clear").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun equalKeysInTheSameOrDifferentKindsDoNotCrash() {
        val same = WeaveSuggestion("same", "Same", WeaveSuggestionKind.Recent)
        val picked = mutableListOf<WeaveSuggestion>()
        compose.setWeaveContent {
            WeaveSearchSuggestions(
                query = "",
                suggestions = listOf(same, same, WeaveSuggestion("same", "Same", WeaveSuggestionKind.Suggestion)),
                onSelect = { picked += it },
                onRemoveRecent = {},
            )
        }
        assertEquals(3, compose.onAllNodesWithText("Same", useUnmergedTree = true).fetchSemanticsNodes().count { it.boundsInRoot.height > 0f })
        val rows = (0..2).map { compose.onNodeWithTag("weave-suggestion-$it").fetchSemanticsNode() }
        assertTrue(rows[0].boundsInRoot.top < rows[1].boundsInRoot.top)
        assertTrue(rows[1].boundsInRoot.top < rows[2].boundsInRoot.top)
        compose.assertWeaveA11y()
        compose.onNodeWithTag("weave-suggestion-1").performClick()
        compose.waitForIdle()
        assertEquals(1, picked.size)
    }

    @Test
    fun theQueryMarksMatchesByWeightAndTextInkWithTheRestSecondary() {
        var query by mutableStateOf("")
        var textColor = androidx.compose.ui.graphics.Color.Unspecified
        var secondary = androidx.compose.ui.graphics.Color.Unspecified
        var strong = androidx.compose.ui.text.font.FontWeight.Normal
        compose.setWeaveContent {
            textColor = Weave.colors.text
            secondary = Weave.colors.textSecondary
            strong = Weave.type.bodyStrong.fontWeight ?: strong
            WeaveSearchSuggestions(
                query = query,
                suggestions = listOf(WeaveSuggestion("s", "Chai tapri")),
                onSelect = {},
            )
        }
        fun textImage() = compose.onNodeWithText("Chai tapri", useUnmergedTree = true).captureToImage()
        fun darkest(image: androidx.compose.ui.graphics.ImageBitmap): Float {
            val p = image.toPixelMap()
            var min = 1f
            for (y in 0 until p.height) for (x in 0 until p.width) {
                val c = p[x, y]
                min = minOf(min, (c.red + c.green + c.blue) / 3f)
            }
            return min
        }
        fun lum(c: androidx.compose.ui.graphics.Color) = (c.red + c.green + c.blue) / 3f
        val plain = textImage()
        compose.runOnIdle { query = "zzz" }
        compose.waitForIdle()
        val unmatched = textImage()
        val plainInk = darkest(plain)
        val unmatchedInk = darkest(unmatched)
        assertTrue("a query with no match switches the row to secondary ink", plain.diffPixels(unmatched) > 10)
        assertTrue("with no query the words are drawn in primary ink: plain " + plainInk + " text " + lum(textColor) + " secondary " + lum(secondary), kotlin.math.abs(plainInk - lum(textColor)) < kotlin.math.abs(plainInk - lum(secondary)))
        assertTrue("with a query the unmatched remainder is secondary ink: " + unmatchedInk + " text " + lum(textColor) + " secondary " + lum(secondary), kotlin.math.abs(unmatchedInk - lum(secondary)) < kotlin.math.abs(unmatchedInk - lum(textColor)))
        compose.runOnIdle { query = "chai" }
        compose.waitForIdle()
        val matched = textImage()
        assertTrue("the match changes the text drawing", matched.diffPixels(plain) > 20)
        val styled = compose.onAllNodes(SemanticsMatcher("suggestion text") { node ->
            node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.any { it.text == "Chai tapri" && it.spanStyles.isNotEmpty() } == true
        }, useUnmergedTree = true).fetchSemanticsNodes().single()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].first { it.text == "Chai tapri" }
        val spans = styled.spanStyles
        val match = spans.firstOrNull { it.start == 0 && it.end == 4 }
        assertTrue("the matched word is a span: " + spans, match != null)
        assertEquals("the match uses primary text ink", textColor, match!!.item.color)
        assertEquals("the match is heavier", strong, match.item.fontWeight)
        assertTrue("no amber highlight ground is painted behind the match", spans.all { it.item.background == androidx.compose.ui.graphics.Color.Unspecified })
        val matchedInk = darkest(matched)
        assertTrue(
            "the matched query keeps primary ink on the matched word: " + matchedInk + " text " + lum(textColor) + " secondary " + lum(secondary),
            kotlin.math.abs(matchedInk - lum(textColor)) < kotlin.math.abs(matchedInk - lum(secondary)),
        )
    }

    @Test
    fun matchedSpansStillFoldAccentsAndKeepWholeClusters() {
        compose.setWeaveContent {
            WeaveSearchSuggestions(query = "cafe", suggestions = listOf(WeaveSuggestion("x", "Café on the corner")), onSelect = {})
        }
        compose.waitForIdle()
        val styled = compose.onAllNodes(SemanticsMatcher("suggestion text") { node ->
            node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.any { it.text == "Café on the corner" && it.spanStyles.isNotEmpty() } == true
        }, useUnmergedTree = true).fetchSemanticsNodes().single()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].first { it.text == "Café on the corner" }
        val match = styled.spanStyles.firstOrNull { it.item.color != null && it.item.fontWeight != null }
        assertTrue("the accented word is matched as one span: " + styled.spanStyles, match != null && match.start == 0 && match.end == 4)
    }

    @Test
    fun theSectionTitleSitsAtTheRowsLeadingInset() {
        compose.setWeaveContent {
            Box(Modifier.padding(Weave.space.space4)) {
                WeaveSearchSuggestions(
                    query = "chai",
                    suggestions = listOf(WeaveSuggestion("r", "chai shop", WeaveSuggestionKind.Recent)),
                    onSelect = {},
                    onRemoveRecent = {},
                    onClearRecents = {},
                )
            }
        }
        val heading = compose.onNodeWithText("Recent").getBoundsInRoot().left.value
        val rowTag = compose.onNodeWithTag("weave-suggestion-0", useUnmergedTree = true)
        val rowLeft = rowTag.getBoundsInRoot().left.value
        assertEquals("the section title follows the row's leading inset", rowLeft + 16f, heading, 1f)
    }

    @Test
    fun aSuggestionRowMatchesAListRowInHeightInsetAndType() {
        var expectedStyle: androidx.compose.ui.text.TextStyle? = null
        compose.setWeaveContent {
            expectedStyle = Weave.textStyle
            Column {
                WeaveSearchSuggestions(
                    query = "",
                    suggestions = listOf(WeaveSuggestion("s", "Chai", icon = Weave.icons.history)),
                    onSelect = {},
                    modifier = Modifier.testTag("suggestions"),
                )
                WeaveListRow(
                    title = "Chai",
                    leading = { WeaveIcon(Weave.icons.history, contentDescription = null) },
                    modifier = Modifier.testTag("listRow"),
                )
            }
        }
        val suggestion = compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().boundsInRoot
        val listRow = compose.onNodeWithTag("listRow").fetchSemanticsNode().boundsInRoot
        assertEquals("same row height", listRow.height, suggestion.height, 0.5f)
        val textInSuggestions = compose.onNode(
            SemanticsMatcher("Chai in suggestions") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Chai" } == true &&
                    node.boundsInRoot.top < listRow.top
            },
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        val textInListRow = compose.onNode(
            SemanticsMatcher("Chai in list row") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Chai" } == true &&
                    node.boundsInRoot.top > suggestion.bottom - 1f
            },
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        assertEquals("same title inset", textInListRow.boundsInRoot.left - listRow.left, textInSuggestions.boundsInRoot.left - suggestion.left, 1f)
        val layouts = mutableListOf<TextLayoutResult>()
        textInSuggestions.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertNotNull(layouts.firstOrNull())
        assertEquals(expectedStyle?.fontSize, layouts.first().layoutInput.style.fontSize)
        assertEquals(expectedStyle?.fontWeight, layouts.first().layoutInput.style.fontWeight)
    }

    @Test
    fun aRowShowsAtMostOneButtonAndEachTargetIsSeparateAndReady() {
        var picked by mutableIntStateOf(0)
        var filled by mutableIntStateOf(0)
        var removed by mutableIntStateOf(0)
        var pixelDensity = 1f
        compose.setWeaveContent {
            pixelDensity = androidx.compose.ui.platform.LocalDensity.current.density
            WeaveSearchSuggestions(
                query = "",
                suggestions = SEARCH_ROWS,
                onSelect = { picked++ },
                onFill = { filled++ },
                onRemoveRecent = { removed++ },
            )
        }
        // The recent row has the remove x and no fill button; the other rows have only the fill button.
        assertEquals(1, compose.onAllNodesWithContentDescription("Remove chai near Jayanagar from recents").fetchSemanticsNodes().size)
        assertTrue(compose.onAllNodesWithContentDescription("Put chai near Jayanagar in the search field").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithContentDescription("Remove chai tapri Indiranagar from recents").fetchSemanticsNodes().isEmpty())
        assertEquals(1, compose.onAllNodesWithContentDescription("Put chai tapri Indiranagar in the search field").fetchSemanticsNodes().size)

        val row = compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().boundsInRoot
        val remove = compose.onNodeWithContentDescription("Remove chai near Jayanagar from recents").fetchSemanticsNode().boundsInRoot
        assertTrue("the x does not overlap the row: $row vs $remove", row.right <= remove.left + 0.5f || remove.right <= row.left + 0.5f)
        val minTarget = 48.dp.value * pixelDensity
        assertTrue("row is 48dp tall: $row vs $minTarget density=$pixelDensity", row.height >= minTarget - 0.5f)
        assertTrue("remove is 48dp tall", remove.height >= minTarget - 0.5f)
        assertTrue("remove is 48dp wide", remove.width >= minTarget - 0.5f)

        compose.onNodeWithTag("weave-suggestion-0").performClick()
        compose.waitForIdle()
        assertEquals(listOf(1, 0, 0), listOf(picked, filled, removed))
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithContentDescription("Remove chai near Jayanagar from recents").performClick()
        compose.waitForIdle()
        assertEquals(listOf(1, 0, 1), listOf(picked, filled, removed))
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithContentDescription("Put chai tapri Indiranagar in the search field").performClick()
        compose.waitForIdle()
        assertEquals(listOf(1, 1, 1), listOf(picked, filled, removed))
    }

    @Test
    fun aRecentWithoutRemoveGetsTheFillButtonWhenOnFillIsGiven() {
        var filled by mutableIntStateOf(0)
        compose.setWeaveContent {
            WeaveSearchSuggestions(
                query = "",
                suggestions = listOf(WeaveSuggestion("r", "chai near Jayanagar", WeaveSuggestionKind.Recent)),
                onSelect = {},
                onFill = { filled++ },
            )
        }
        assertTrue(compose.onAllNodesWithContentDescription("Remove chai near Jayanagar from recents").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithContentDescription("Put chai near Jayanagar in the search field").performClick()
        compose.waitForIdle()
        assertEquals(1, filled)
    }

    @Test
    fun withoutEitherTrailingCallbackThereIsNoButton() {
        compose.setWeaveContent {
            WeaveSearchSuggestions(
                query = "",
                suggestions = SEARCH_ROWS,
                onSelect = {},
            )
        }
        assertTrue(compose.onAllNodesWithContentDescription("Remove chai near Jayanagar from recents").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithContentDescription("Put chai near Jayanagar in the search field").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("weave-suggestion-0").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun eachRowSaysItsTextAndKindAndTheButtonsNameTheText() {
        var view: View? = null
        compose.setWeaveContent {
            view = LocalView.current
            WeaveSearchSuggestions(
                query = "",
                suggestions = listOf(
                    WeaveSuggestion("r", "water the plants", WeaveSuggestionKind.Recent),
                    WeaveSuggestion("s", "chai tapri", WeaveSuggestionKind.Suggestion),
                    WeaveSuggestion("p", "Chai Point", WeaveSuggestionKind.Result),
                ),
                onSelect = {},
                onFill = {},
                onRemoveRecent = {},
                onClearRecents = {},
            )
        }
        val expected = listOf("recent search", "suggestion", "result")
        val provider = requireNotNull(view?.accessibilityNodeProvider)
        expected.forEachIndexed { index, kind ->
            val node = compose.onNodeWithTag("weave-suggestion-$index").fetchSemanticsNode()
            assertEquals(kind, node.config.getOrNull(SemanticsProperties.StateDescription))
            val info = provider.createAccessibilityNodeInfo(node.id)
            assertEquals(kind, info?.stateDescription?.toString())
            assertTrue(info?.isClickable == true)
        }
        val remove = compose.onNodeWithContentDescription("Remove water the plants from recents").fetchSemanticsNode()
        assertEquals(listOf("Remove water the plants from recents"), remove.config.getOrNull(SemanticsProperties.ContentDescription))
        val fill = compose.onNodeWithContentDescription("Put chai tapri in the search field").fetchSemanticsNode()
        assertEquals(listOf("Put chai tapri in the search field"), fill.config.getOrNull(SemanticsProperties.ContentDescription))
        compose.assertWeaveA11y()
    }

    @Test
    fun removingARecentFoldsItAwayAndItsWordsStayWhileLeavingAndTapsOnItDoNothing() {
        val recents = listOf(
            WeaveSuggestion("r1", "water the plants", WeaveSuggestionKind.Recent),
            WeaveSuggestion("r2", "buy milk", WeaveSuggestionKind.Recent),
        ).toMutableStateList()
        var picked by mutableIntStateOf(0)
        var removed by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveSearchSuggestions(
                query = "",
                suggestions = recents + WeaveSuggestion("s", "chai", WeaveSuggestionKind.Suggestion),
                onSelect = { picked++ },
                onRemoveRecent = {
                    removed++
                    recents.remove(it)
                },
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val rowBefore = compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().boundsInRoot
        val secondBefore = compose.onNodeWithTag("weave-suggestion-1").fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithContentDescription("Remove water the plants from recents").performClick()
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        // Tap the still-leaving row near its top edge while it folds.
        compose.onRoot().performTouchInput { click(Offset(rowBefore.left + 4f, rowBefore.top + 4f)) }
        assertEquals("a tap on the leaving row does nothing", 0, picked)
        val secondTops = compose.weaveFrames(60) {
            val nodes = compose.onAllNodesWithText("buy milk", useUnmergedTree = true).fetchSemanticsNodes()
            nodes.singleOrNull()?.boundsInRoot?.top ?: secondBefore
        }
        assertEquals(1, removed)
        assertTrue("the next row climbs as the removed one folds: $secondTops", secondTops.distinct().size > 4)
        assertTrue("it ends higher: $secondBefore -> ${secondTops.last()}", secondTops.last() < secondBefore - 10f)
        val visibleRecentKinds = compose.onAllNodes(
            SemanticsMatcher("visible recent row") { node ->
                node.config.getOrNull(SemanticsProperties.StateDescription) == "recent search" &&
                    node.config.getOrNull(SemanticsProperties.HideFromAccessibility) == null
            },
        ).fetchSemanticsNodes()
        assertEquals("no pile of leaving rows: only buy milk is still a recent", 1, visibleRecentKinds.size)
    }

    @Test
    fun aLeavingRowKeepsItsWordsDuringTheFold() {
        val recents = listOf(WeaveSuggestion("r1", "water the plants", WeaveSuggestionKind.Recent)).toMutableStateList()
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveSearchSuggestions(
                query = "",
                suggestions = recents,
                onSelect = {},
                onRemoveRecent = { recents.remove(it) },
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithContentDescription("Remove water the plants from recents").performClick()
        val shown = compose.weaveFrames(20) {
            compose.onAllNodesWithText("water the plants", useUnmergedTree = true).fetchSemanticsNodes().any { it.boundsInRoot.height > 0f }
        }
        assertTrue("its words stay for the first frames: $shown", shown.first())
        compose.mainClock.advanceTimeBy(1000)
        assertTrue(compose.onAllNodesWithTag("weave-suggestion-0").fetchSemanticsNodes().isEmpty())
        assertEquals(0, compose.onAllNodesWithText("water the plants", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun clearFoldsTheWholeRecentGroupWithItsHeadingAndOnlyActsOncePerDoubleTap() {
        val recents = listOf(
            WeaveSuggestion("r1", "one", WeaveSuggestionKind.Recent),
            WeaveSuggestion("r2", "two", WeaveSuggestionKind.Recent),
        ).toMutableStateList()
        var clears by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveSearchSuggestions(
                query = "",
                suggestions = recents + WeaveSuggestion("s", "chai", WeaveSuggestionKind.Suggestion),
                onSelect = {},
                onClearRecents = {
                    clears++
                    recents.clear()
                },
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val chaiBefore = compose.onNodeWithText("chai", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithText("Clear").performTouchInput {
            click(center)
            click(center)
        }
        assertEquals("two quick taps clear once", 1, clears)
        val chaiTops = compose.weaveFrames(60) {
            compose.onAllNodesWithText("chai", useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot.top
        }
        assertTrue("the suggestion climbs into the freed room: $chaiTops", chaiTops.distinct().size > 4)
        assertTrue(chaiTops.last() < chaiBefore - 10f)
        assertTrue(compose.onAllNodesWithText("Recent").fetchSemanticsNodes().isEmpty())
        compose.mainClock.advanceTimeBy(500)
        assertTrue(compose.onAllNodesWithText("Clear").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun clearTwiceWhileTheCallerDoesNothingActsOncePerDoubleTap() {
        var clears by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSearchSuggestions(
                query = "",
                suggestions = SEARCH_ROWS,
                onSelect = {},
                onClearRecents = { clears++ },
            )
        }
        compose.onNodeWithText("Clear").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals(1, clears)
        compose.onNodeWithTag("weave-suggestion-0").assertExists()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Clear").performClick()
        compose.waitForIdle()
        assertEquals(2, clears)
    }

    @Test
    fun fastTypingSwapsSuggestionsAtOnceWithNoLeavingRows() {
        var rows by mutableStateOf(listOf(WeaveSuggestion("a", "first word", WeaveSuggestionKind.Suggestion)))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveSearchSuggestions(query = "f", suggestions = rows, onSelect = {})
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val counts = mutableListOf<Pair<Int, Int>>()
        for (i in 1..6) {
            compose.runOnIdle {
                rows = listOf(WeaveSuggestion("k$i", "word $i", WeaveSuggestionKind.Suggestion))
            }
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeByFrame()
            val nodes = compose.onAllNodesWithText("word $i", useUnmergedTree = true).fetchSemanticsNodes()
            val old = compose.onAllNodesWithText("first word", useUnmergedTree = true).fetchSemanticsNodes()
            counts += old.size to nodes.size
        }
        assertTrue("the old suggestion never lingers: $counts", counts.all { it.first == 0 })
        assertTrue("the new suggestion is there at once: $counts", counts.all { it.second == 1 })
        val totalRows = compose.onAllNodes(SemanticsMatcher("any suggestion row") { node ->
            node.config.getOrNull(SemanticsProperties.StateDescription) == "suggestion"
        }).fetchSemanticsNodes().size
        assertEquals("only one suggestion row remains", 1, totalRows)
    }

    @Test
    fun aRemovedFocusedRowHandsFocusToTheNextAndTheLastHandsItToThePrevious() {
        val recents = listOf(
            WeaveSuggestion("r1", "one", WeaveSuggestionKind.Recent),
            WeaveSuggestion("r2", "two", WeaveSuggestionKind.Recent),
            WeaveSuggestion("r3", "three", WeaveSuggestionKind.Recent),
        ).toMutableStateList()
        compose.setWeaveContent {
            AsKeyboard {
                WeaveSearchSuggestions(
                    query = "",
                    suggestions = recents,
                    onSelect = {},
                    onRemoveRecent = { recents.remove(it) },
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("weave-suggestion-0", useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        assertEquals(
            true,
            compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused),
        )
        compose.onNodeWithContentDescription("Remove one from recents").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        assertEquals("focus moves to the row after it (two)",
            true,
            compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused),
        )
        compose.onNodeWithText("two").assertExists()

        // Focus the last row, remove it; focus goes back to the remaining row.
        compose.onNodeWithTag("weave-suggestion-1", useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Remove three from recents").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        assertEquals("focus goes to the previous row (two)",
            true,
            compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused),
        )
    }

    @Test
    fun aCallerThatNeverRemovesLeavesTheRowAndTheRemoveButtonWorksAgainAfterTheDoubleTapWindow() {
        var removed by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSearchSuggestions(
                query = "",
                suggestions = SEARCH_ROWS,
                onSelect = {},
                onRemoveRecent = { removed++ },
            )
        }
        compose.onNodeWithContentDescription("Remove chai near Jayanagar from recents").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals(1, removed)
        compose.onNodeWithTag("weave-suggestion-0").assertExists()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithContentDescription("Remove chai near Jayanagar from recents").performClick()
        compose.waitForIdle()
        assertEquals(2, removed)
        compose.onNodeWithTag("weave-suggestion-0").assertExists()
    }

    @Test
    fun aCallerThatRemovesTheRowLateStillFoldsItCleanly() {
        val recents = listOf(WeaveSuggestion("r1", "water the plants", WeaveSuggestionKind.Recent)).toMutableStateList()
        var pending by mutableStateOf<WeaveSuggestion?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            LaunchedEffect(pending) {
                val row = pending
                if (row != null) {
                    kotlinx.coroutines.delay(200)
                    recents.remove(row)
                }
            }
            WeaveSearchSuggestions(
                query = "",
                suggestions = recents,
                onSelect = {},
                onRemoveRecent = { pending = it },
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithContentDescription("Remove water the plants from recents").performClick()
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("weave-suggestion-0").assertExists()
        compose.mainClock.advanceTimeBy(150)
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(700)
        assertTrue(
            "it folds once the caller answers late",
            compose.onAllNodesWithText("water the plants", useUnmergedTree = true).fetchSemanticsNodes().all {
                it.config.getOrNull(SemanticsProperties.HideFromAccessibility) != null || it.boundsInRoot.height <= 0f
            },
        )
    }

    @Test
    fun reduceMotionStillRemovesInOneStep() {
        val recents = listOf(WeaveSuggestion("r1", "one", WeaveSuggestionKind.Recent)).toMutableStateList()
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSearchSuggestions(
                query = "",
                suggestions = recents + WeaveSuggestion("s", "chai", WeaveSuggestionKind.Suggestion),
                onSelect = {},
                onRemoveRecent = { recents.remove(it) },
            )
        }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        val readChai = {
            compose.onAllNodesWithText("chai", useUnmergedTree = true).fetchSemanticsNodes()
                .filter { it.boundsInRoot.height > 0f && it.config.getOrNull(SemanticsProperties.HideFromAccessibility) == null }
                .single().boundsInRoot.top
        }
        val before = readChai()
        compose.runOnIdle { recents.clear() }
        val tops = compose.weaveFrames(40) { readChai() }
        assertTrue("the suggestion climbs once the short fade ends: $before -> ${tops.last()}", tops.last() < before - 20f)
        assertEquals("and it stays there without a spring", 1, tops.takeLast(8).distinct().size)
        assertTrue("no spring overshoot", tops.all { it >= tops.last() - 0.5f })
    }

    @Test
    fun rightToLeftPutsTheTrailingButtonAtTheLeftAndMirrorsTheFillArrow() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        val suggestion = listOf(WeaveSuggestion("s", "chai tapri", WeaveSuggestionKind.Suggestion))
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                WeaveSearchSuggestions(query = "", suggestions = suggestion, onSelect = {}, onFill = {})
            }
        }
        val ltr = compose.onNodeWithContentDescription("Put chai tapri in the search field").captureToImage()
        val ltrRow = compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().boundsInRoot
        val ltrButton = compose.onNodeWithContentDescription("Put chai tapri in the search field").fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { direction = LayoutDirection.Rtl }
        compose.waitForIdle()
        val rtl = compose.onNodeWithContentDescription("Put chai tapri in the search field").captureToImage()
        val rtlRow = compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().boundsInRoot
        val rtlButton = compose.onNodeWithContentDescription("Put chai tapri in the search field").fetchSemanticsNode().boundsInRoot
        assertTrue("left to right puts the trailing button right of the row: $ltrButton vs $ltrRow", ltrButton.left >= ltrRow.right - 0.5f)
        assertTrue("right to left puts the trailing button left of the row: $rtlButton vs $rtlRow", rtlButton.right <= rtlRow.left + 0.5f)
        val ltrCentroid = ltr.inkCentroidX()
        val rtlCentroid = rtl.inkCentroidX()
        assertTrue("the arrow points up-left in LTR (centroid $ltrCentroid of ${ltr.width})", ltrCentroid < ltr.width / 2f)
        assertTrue("the arrow is mirrored to point up-right in RTL (centroid $rtlCentroid of ${rtl.width})", rtlCentroid > rtl.width / 2f)
    }

    @Test
    fun longTamilHindiRowsDoNotClipAndAreAnnounced() {
        compose.setWeaveContent {
            Box(Modifier.width(320.dp)) {
                WeaveSearchSuggestions(
                    query = "தமிழ்",
                    suggestions = listOf(
                        WeaveSuggestion("ta", "தமிழ் தேடல்", WeaveSuggestionKind.Recent),
                        WeaveSuggestion("hi", "हिन्दी खोज", WeaveSuggestionKind.Suggestion, subtitle = "தமிழ் நோட்டுகள்"),
                        WeaveSuggestion("hi2", "हिन्दी किताबें", WeaveSuggestionKind.Result),
                    ),
                    onSelect = {},
                    onFill = {},
                    onRemoveRecent = {},
                    onClearRecents = {},
                )
            }
        }
        compose.assertWeaveA11y()
        val layouts = mutableListOf<TextLayoutResult>()
        val layoutNode = compose.onAllNodes(
            SemanticsMatcher("a text node with layout") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.contains("தமிழ்") } == true &&
                    node.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) != null
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes().first()
        layoutNode.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertFalse("no Tamil row is cut", (0 until layouts.first().lineCount).any { layouts.first().isLineEllipsized(it) })
        compose.onNodeWithTag("weave-suggestion-0").assertExists()
    }

    @Test
    fun keyboardFocusReachesRowsAndTrailingButtons() {
        compose.setWeaveContent {
            AsKeyboard {
                WeaveSearchSuggestions(
                    query = "",
                    suggestions = SEARCH_ROWS,
                    onSelect = {},
                    onFill = {},
                    onRemoveRecent = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("weave-suggestion-0", useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        assertEquals(
            true,
            compose.onNodeWithTag("weave-suggestion-0").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused),
        )
        compose.onNodeWithContentDescription("Remove chai near Jayanagar from recents").requestFocus()
        compose.waitForIdle()
        assertEquals(
            true,
            compose.onNodeWithContentDescription("Remove chai near Jayanagar from recents").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused),
        )
    }

    @Test
    fun aParentAskingForIntrinsicHeightGetsTheSameHeightAsAnywhereElse() {
        compose.setWeaveContent {
            Column {
                WeaveSearchSuggestions(
                    query = "",
                    suggestions = SEARCH_ROWS,
                    onSelect = {},
                    onFill = {},
                    onRemoveRecent = {},
                    modifier = Modifier.testTag("direct"),
                )
                Row(Modifier.height(IntrinsicSize.Min)) {
                    WeaveSearchSuggestions(
                        query = "",
                        suggestions = SEARCH_ROWS,
                        onSelect = {},
                        onFill = {},
                        onRemoveRecent = {},
                        modifier = Modifier.testTag("inRow"),
                    )
                }
            }
        }
        val direct = compose.onNodeWithTag("direct", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val inRow = compose.onNodeWithTag("inRow", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(direct.height, inRow.height, 0.5f)
    }

    @Test
    fun emptyListTakesNoRoomAndDoesNotCrash() {
        compose.setWeaveContent {
            WeaveSearchSuggestions(
                query = "chai",
                suggestions = emptyList(),
                onSelect = {},
                modifier = Modifier.testTag("suggestions"),
            )
        }
        val bounds = compose.onNodeWithTag("suggestions", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(0f, bounds.height, 0.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun aSnapshotStateListChangedInPlaceIsSeenWithoutChangingTheListInstance() {
        val rows = SEARCH_ROWS.toMutableStateList()
        compose.setWeaveContent {
            WeaveSearchSuggestions(query = "", suggestions = rows, onSelect = {})
        }
        compose.onNodeWithText("Chai Point, MG Road", useUnmergedTree = true).assertExists()
        compose.runOnIdle { rows.removeAt(rows.lastIndex) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Chai Point, MG Road", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTag(tag: String) =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag))
}
