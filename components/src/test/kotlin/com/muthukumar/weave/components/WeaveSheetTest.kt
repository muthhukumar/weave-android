package com.muthukumar.weave.components

import androidx.activity.ComponentDialog
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** The bottom sheet: its window, its drag, its detents, its pages, and the scrim around it. */
@RunWith(RobolectricTestRunner::class)
class WeaveSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun sheetWindow() = compose.weaveWindowSnapshot("WeaveSheet", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveSheet(true, {}, title = "Sort by") {
            WeaveRadioList(listOf("Due date", "Priority", "Title"), "Due date", {}, { it })
            WeaveButton("Apply", {}, fullWidth = true)
        }
    }

    /** The default sheet at the largest font scale: the header, rows and action grow without clipping. */
    @Test
    fun sheetWindowFont2() = compose.weaveWindowSnapshot("WeaveSheet", weaveVariants(TestThemes.all, fontScales = listOf(2f))) {
        WeaveSheet(true, {}, title = "Sort by") {
            WeaveRadioList(listOf("Due date", "Priority", "Title"), "Due date", {}, { it })
            WeaveButton("Apply", {}, fullWidth = true)
        }
    }

    /** Wide windows: the sheet is centred at sheetMaxWidth on a tablet, foldable and phone on its side. */
    @Test
    fun sheetWideWindow() = compose.weaveWindowSnapshot(
        "WeaveSheet_wide",
        weaveVariants(
            TestThemes.all,
            fontScales = listOf(1f),
            widths = listOf(WeaveTestWidth.PhoneLandscape, WeaveTestWidth.Foldable, WeaveTestWidth.Tablet),
        ),
    ) {
        WeaveSheet(
            true, {}, title = "Filters",
            action = { WeaveButton("Reset", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small) },
        ) {
            WeaveRadioList(listOf("Due date", "Priority", "Title"), "Due date", {}, { it })
            WeaveButton("Apply", {}, fullWidth = true)
        }
    }

    /** A persistent panel over a page, without a modal window or scrim. */
    @Test
    fun sheetNonModalWindow() = compose.weaveSnapshot(
        "WeaveSheet_panel",
        weaveVariants(TestThemes.all, fontScales = listOf(1f)),
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth()) {
                WeaveListRow("Today", onClick = {})
                WeaveListRow("Upcoming", onClick = {})
                WeaveListRow("Completed", onClick = {})
            }
            WeaveSheet(
                visible = true, onDismiss = {}, title = "Filters", modal = false,
                detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Half, WeaveSheetDetent.Full),
            ) {
                WeaveRadioList(listOf("Due date", "Priority", "Title"), "Due date", {}, { it })
            }
        }
    }

    /** The handle is a keyboard-focusable button; its focus ring comes from Layer 0. */
    @Test
    fun sheetHandleFocus() = compose.weaveKeyboardFocusSnapshot("WeaveSheet_focus", SHEET_HANDLE_TAG) {
        Box(Modifier.width(320.dp).height(300.dp)) {
            WeaveSheet(
                visible = true, onDismiss = {}, title = "Filters", modal = false,
                detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Half, WeaveSheetDetent.Full),
            ) { Box(Modifier.fillMaxWidth().height(120.dp)) }
        }
    }

    @Test
    fun sheetShowsAndLeavesWithMotion() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(visible, { visible = false }, title = "Sort by") { WeaveText("Due date") }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Due date").assertExists()
        compose.onNodeWithText("Sort by").assertExists()
        visible = false
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Due date").assertExists() // still sliding away
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Due date").assertDoesNotExist()
    }

    /** Only the scrim dismisses: a tap on an overlay's own empty area (its padding, the space under a form) does nothing. */
    @Test
    fun tapsOnAPanelNeverReachTheScrim() {
        var dismissed = 0
        var which by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(which == 0, { dismissed++ }, "Dialog", Modifier.testTag("panel0"))
                WeaveSheet(which == 1, { dismissed++ }, Modifier.testTag("panel1"), title = "Sheet") { WeaveText("Body") }
                WeaveFullScreenSheet(which == 2, { dismissed++ }, "Full", null, {}, Modifier.testTag("panel2")) { WeaveText("Body") }
            }
        }
        for (i in 0..2) {
            which = i
            compose.waitForIdle()
            compose.onNodeWithTag("panel$i").performTouchInput { click(Offset(width / 2f, height - if (i == 0) 24f else 4f)) }
            compose.waitForIdle()
            assertEquals("overlay $i", 0, dismissed)
        }
        which = 0
        compose.waitForIdle()
        compose.onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }
        assertEquals("the scrim still dismisses", 1, dismissed)
    }

    /** The frame a closing sheet leaves on with the 0.3 motion tokens (22; 17 on the old v2 springs): it may not grow. */
    @Test
    fun aClosingSheetLeavesOnTheFrameItAlwaysHas() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveSheet(visible, { visible = false }, title = "Sort by") { WeaveText("Due date") } }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.advanceTimeByFrame()
        visible = false
        Snapshot.sendApplyNotifications()
        var frames = 0
        val window: SemanticsMatcher = isDialog()
        while (compose.onAllNodes(window, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() && frames < 500) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        assertEquals(22, frames)
    }

    /** System Back does what the header's button does: one page back while there is one, then the sheet away. */
    @Test
    fun systemBackPopsOneSheetPageBeforeClosing() {
        var open by mutableStateOf(true)
        var pages by mutableStateOf(listOf("Filter", "Project", "Inbox"))
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(open, { open = false }, title = pages.last(), onBack = { pages = pages.dropLast(1) }.takeIf { pages.size > 1 }) {
                    WeaveSheetPages(pages) { WeaveText("Page " + it) }
                }
            }
        }
        val seen = List(3) {
            compose.waitForIdle()
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
            compose.waitForIdle()
            pages.size to open
        }
        assertEquals(listOf(2 to true, 1 to true, 1 to false), seen)
    }

    /** Drilling in, the sheet's title leaves and arrives with the page under it, instead of swapping at once. */
    @Test
    fun theSheetTitleChangesOnThePagesBeat() {
        var pages by mutableStateOf(listOf("Filter"))
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(true, {}, title = pages.last()) { WeaveSheetPages(pages) { WeaveText("Page " + it) } }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        pages = listOf("Filter", "Project")
        Snapshot.sendApplyNotifications()
        fun shown(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        var frames = 0
        while (!shown("Page Project")) { compose.mainClock.advanceTimeByFrame(); assertTrue("no new page", frames++ < 10) }
        assertTrue("the old title is cut as the new page starts to arrive", shown("Filter"))
        assertTrue("the new title is not on its way", shown("Project"))
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue("the old title stays", !shown("Filter"))
        compose.onNodeWithText("Project").assertExists()
    }


    private fun rootHeight(): Float = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot.height

    private fun sheetTop(tag: String = "panel"): Float =
        compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    private fun visibleHeight(tag: String = "panel"): Float = rootHeight() - sheetTop(tag)

    private fun handle() = compose.onNodeWithTag(SHEET_HANDLE_TAG)

    private fun expand() {
        handle().performSemanticsAction(SemanticsActions.Expand) { it() }
        compose.waitForIdle()
    }

    private fun collapse() {
        handle().performSemanticsAction(SemanticsActions.Collapse) { it() }
        compose.waitForIdle()
    }

    private fun dragPanel(startY: Float, endY: Float, durationMillis: Long, steps: Int = 10, tag: String = "panel") {
        val panel = compose.onNodeWithTag(tag)
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        val step = (endY - startY) / steps
        val wait = (durationMillis / steps).coerceAtLeast(1L)
        panel.performTouchInput {
            down(Offset(width / 2f, startY))
            repeat(steps) { moveBy(Offset(0f, step), wait) }
            up()
        }
        compose.waitForIdle()
    }

    /** A set in any order opens at its smallest stop; the handle steps up and down and never dismisses. */
    @Test
    fun detentsOpenAtTheSmallestAndTheHandleWalksEveryStop() {
        var dismissals = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    true, { dismissals++ }, Modifier.testTag("panel"), title = "Sort by",
                    detents = setOf(WeaveSheetDetent.Full, WeaveSheetDetent.Half, WeaveSheetDetent.Content),
                ) { Box(Modifier.fillMaxWidth().height(120.dp)) }
            }
        }
        compose.waitForIdle()
        val contentHeight = visibleHeight()
        assertTrue("opens at Content, not Half or Full: " + contentHeight, contentHeight in 100f..310f)
        handle().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
        handle().assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Sheet handle")))
        handle().assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
        handle().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Collapse))

        expand()
        assertEquals(320f, visibleHeight(), 1f)
        handle().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
        handle().assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
        handle().assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))

        expand()
        assertEquals(589f, visibleHeight(), 1f)
        handle().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Expand))
        handle().assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))

        collapse()
        assertEquals(320f, visibleHeight(), 1f)
        collapse()
        assertEquals(contentHeight, visibleHeight(), 1f)
        assertEquals("Collapse on the smallest stop is not a dismiss", 0, dismissals)
        handle().performClick()
        compose.waitForIdle()
        assertEquals("a tap on the smallest stop expands", 320f, visibleHeight(), 1f)
        assertEquals(0, dismissals)
    }

    /** Empty detents mean Content; a single stop has no handle button and no Expand or Collapse action. */
    @Test
    fun emptyDetentsMeanContentAndASingleStopHasNoHandleActions() {
        var detents by mutableStateOf(emptySet<WeaveSheetDetent>())
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(true, {}, Modifier.testTag("panel"), title = "Empty", detents = detents) {
                    WeaveText("Only one stop")
                }
            }
        }
        compose.waitForIdle()
        val contentHeight = visibleHeight()
        assertTrue("empty detents wrap the content, not Full: " + contentHeight, contentHeight in 48f..310f)
        compose.onAllNodesWithTag(SHEET_HANDLE_TAG).assertCountEquals(0)
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)).assertCountEquals(0)
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse)).assertCountEquals(0)

        detents = setOf(WeaveSheetDetent.Half)
        compose.waitForIdle()
        assertEquals(320f, visibleHeight(), 1f)
        compose.onAllNodesWithTag(SHEET_HANDLE_TAG).assertCountEquals(0)
    }

    /** Content taller than Half orders the stops by height: Half is smaller and opens first. */
    @Test
    fun contentTallerThanHalfOrdersStopsByHeight() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    true, {}, Modifier.testTag("panel"), title = "Tall",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Content),
                ) { Box(Modifier.fillMaxWidth().height(420.dp)) }
            }
        }
        compose.waitForIdle()
        assertEquals("Half is the smaller stop", 320f, visibleHeight(), 1f)
        expand()
        assertTrue("Content is now the taller stop: " + visibleHeight(), visibleHeight() > 480f)
        collapse()
        assertEquals(320f, visibleHeight(), 1f)
    }

    /** Stops within 8dp of each other collapse to the taller one, leaving one stop and no handle button. */
    @Test
    fun nearEqualStopsCollapseToTheTallerOne() {
        var contentHeight by mutableStateOf(0.dp)
        var detents by mutableStateOf(setOf(WeaveSheetDetent.Content))
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(true, {}, Modifier.testTag("panel"), title = "Near", detents = detents) {
                    Box(Modifier.fillMaxWidth().height(contentHeight))
                }
            }
        }
        compose.waitForIdle()
        val base = visibleHeight()
        val extra = (316f - base).coerceAtLeast(0f)
        assertTrue("base height fits the test window: " + base, extra > 0f)
        contentHeight = extra.dp
        detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Half)
        compose.waitForIdle()
        assertEquals("the taller Half stop wins", 320f, visibleHeight(), 1f)
        compose.onAllNodesWithTag(SHEET_HANDLE_TAG).assertCountEquals(0)
    }

    /** Content that grows while open makes the sheet follow smoothly and keeps it on its stop. */
    @Test
    fun contentGrowthFollowsSmoothlyAndKeepsTheDetent() {
        var height by mutableStateOf(120.dp)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(true, {}, Modifier.testTag("panel"), title = "Grow") {
                    Box(Modifier.fillMaxWidth().height(height))
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        val before = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot.height
        height = 220.dp
        Snapshot.sendApplyNotifications()
        val seen = mutableListOf<Float>()
        repeat(80) {
            compose.mainClock.advanceTimeByFrame()
            seen += compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot.height
        }
        assertTrue("the sheet follows over several frames: " + seen.distinct().size, seen.distinct().size > 4)
        assertTrue("it grew to the new content height", seen.last() > before + 40f)
        assertEquals("it came to rest", seen.last(), seen.takeLast(10).last(), 0.5f)
    }

    @Test
    fun contentGrowthStaysOnHalf() {
        var height by mutableStateOf(120.dp)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    true, {}, Modifier.testTag("panel"), title = "Stay",
                    detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { Box(Modifier.fillMaxWidth().height(height)) }
            }
        }
        compose.waitForIdle()
        expand()
        assertEquals(320f, visibleHeight(), 1f)
        height = 280.dp
        compose.waitForIdle()
        assertEquals("still at Half, not the taller Content stop", 320f, visibleHeight(), 1f)
    }

    /** A downward drag settles on the nearest stop; only a fling dragged below the smallest dismisses. */
    @Test
    fun dragAndFlingSettleByPositionAndVelocity() {
        var dismissals = 0
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    open, { dismissals++; open = false }, Modifier.testTag("panel"), title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    LazyColumn(Modifier.fillMaxWidth().testTag("list")) {
                        items(40) { WeaveText("Row " + it, Modifier.fillMaxWidth().height(48.dp)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(320f, visibleHeight(), 1f)
        expand()
        assertEquals(589f, visibleHeight(), 1f)

        // A fast fling from Full that stays above the smallest stop settles at Half instead of dismissing.
        dragPanel(startY = 100f, endY = 300f, durationMillis = 120, steps = 5)
        assertEquals("a hard fling from Full settles lower", 320f, visibleHeight(), 1f)
        assertEquals(0, dismissals)

        // From Half, a hard fling dragged below Half dismisses once.
        dragPanel(startY = 100f, endY = 320f, durationMillis = 100, steps = 5)
        compose.waitForIdle()
        assertEquals(1, dismissals)
        compose.onNodeWithText("Sheet").assertDoesNotExist()
    }

    @Test
    fun refusedDismissRestoresTheSheetToItsStop() {
        var dismissals = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    true, { dismissals++ }, Modifier.testTag("panel"), title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { Box(Modifier.fillMaxWidth().height(600.dp)) }
            }
        }
        compose.waitForIdle()
        expand()
        assertEquals(589f, visibleHeight(), 1f)
        dragPanel(startY = 100f, endY = 560f, durationMillis = 1_200, steps = 12)
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        assertEquals("called once for the refused dismissal", 1, dismissals)
        assertEquals("it returns to its stop instead of hanging half out", 589f, visibleHeight(), 2f)
        compose.onNodeWithText("Sheet").assertExists()
        dragPanel(startY = 100f, endY = 560f, durationMillis = 1_200, steps = 12)
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        assertEquals("a later dismissal is reported again", 2, dismissals)
        assertEquals(589f, visibleHeight(), 2f)
    }

    /** A LazyColumn raises the sheet first, then scrolls at Full, and pulling down at the top lowers it. */
    @Test
    fun aLazyColumnSharesOneGestureWithTheSheet() {
        var dismissals = 0
        lateinit var listState: LazyListState
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val state = rememberLazyListState()
                listState = state
                WeaveSheet(
                    true, { dismissals++ }, Modifier.testTag("panel"), title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    LazyColumn(state = state, modifier = Modifier.fillMaxWidth().testTag("list")) {
                        items(40) { WeaveText("Row " + it, Modifier.fillMaxWidth().height(48.dp)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(320f, visibleHeight(), 1f)

        fun swipeList(startScreenY: Float, endScreenY: Float, durationMillis: Long) {
            val bounds = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
            val startY = startScreenY - bounds.top
            val endY = endScreenY - bounds.top
            val steps = 10
            val step = (endY - startY) / steps
            val wait = (durationMillis / steps).coerceAtLeast(1L)
            compose.onNodeWithTag("list").performTouchInput {
                down(Offset(bounds.width / 2f, startY))
                repeat(steps) { moveBy(Offset(0f, step), wait) }
                up()
            }
            compose.waitForIdle()
        }

        swipeList(560f, 340f, 300)
        assertEquals("an upward drag on the list raises the sheet first", 589f, visibleHeight(), 1f)
        assertEquals("and does not scroll the list yet", 0, listState.firstVisibleItemIndex)

        swipeList(250f, 450f, 600)
        assertEquals("pulling down at the top lowers the sheet", 320f, visibleHeight(), 1f)
        assertEquals("without scrolling the list away from the top", 0, listState.firstVisibleItemIndex)
        assertEquals(0, dismissals)

        expand()
        swipeList(560f, 200f, 300)
        assertEquals(589f, visibleHeight(), 1f)
        assertTrue("at Full the list scrolls", listState.firstVisibleItemIndex > 0)
    }

    /** A fling that reaches the top of the list does not throw the sheet away. */
    @Test
    fun aFlingThatReachesTheTopDoesNotDismiss() {
        var dismissals = 0
        lateinit var listState: LazyListState
        lateinit var scope: CoroutineScope
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val state = rememberLazyListState()
                val cs = rememberCoroutineScope()
                listState = state
                scope = cs
                WeaveSheet(
                    true, { dismissals++ }, Modifier.testTag("panel"), title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    LazyColumn(state = state, modifier = Modifier.fillMaxWidth().testTag("list")) {
                        items(40) { WeaveText("Row " + it, Modifier.fillMaxWidth().height(48.dp)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        expand()
        compose.runOnIdle { scope.launch { listState.scrollToItem(6) } }
        compose.waitForIdle()
        assertTrue(listState.firstVisibleItemIndex >= 5)
        val bounds = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
        val startY = 300f - bounds.top
        val endY = 420f - bounds.top
        compose.onNodeWithTag("list").performTouchInput {
            down(Offset(bounds.width / 2f, startY))
            repeat(4) { moveBy(Offset(0f, (endY - startY) / 4f), 20) }
            up()
        }
        compose.waitForIdle()
        assertEquals("the fling reached the top", 0, listState.firstVisibleItemIndex)
        assertEquals("it never dismissed the sheet", 0, dismissals)
        assertEquals(589f, visibleHeight(), 1f)
    }

    /** A horizontal row and a text field keep their own gestures inside the sheet. */
    @Test
    fun horizontalContentAndFieldsKeepTheirGestures() {
        var text by mutableStateOf("")
        var dismissals = 0
        lateinit var rowState: LazyListState
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val chips = rememberLazyListState()
                rowState = chips
                WeaveSheet(
                    true, { dismissals++ }, Modifier.testTag("panel"), title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    LazyRow(state = chips, modifier = Modifier.fillMaxWidth().testTag("chips")) {
                        items(20) { WeaveText("Tag " + it, Modifier.width(90.dp).height(48.dp)) }
                    }
                    WeaveTextField(text, { text = it }, Modifier.fillMaxWidth().testTag("field"))
                }
            }
        }
        compose.waitForIdle()
        assertEquals(320f, visibleHeight(), 1f)
        compose.onNodeWithTag("chips").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertTrue("the row scrolled sideways", rowState.firstVisibleItemIndex > 0)
        assertEquals("the sheet did not move", 320f, visibleHeight(), 1f)
        val editable = compose.onNode(hasSetTextAction())
        editable.performClick()
        editable.performTextInput("Water the plants")
        compose.waitForIdle()
        assertEquals("Water the plants", text)
        assertEquals(320f, visibleHeight(), 1f)
        assertEquals(0, dismissals)
    }

    /** A finger grabs the sheet in the middle of a settle, twice, and it follows both times. */
    @Test
    fun aFingerInterruptsASettleTwice() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    true, {}, Modifier.testTag("panel"), title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { WeaveText("Body") }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val panel = compose.onNodeWithTag("panel")
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        fun startSettle() {
            handle().performSemanticsAction(SemanticsActions.Expand) { it() }
            repeat(4) { compose.mainClock.advanceTimeByFrame() }
        }
        repeat(2) {
            startSettle()
            val before = panel.fetchSemanticsNode().boundsInRoot.top
            panel.performTouchInput {
                down(Offset(width / 2f, 80f))
                moveBy(Offset(0f, 40f), 30)
            }
            compose.mainClock.advanceTimeByFrame()
            val grabbed = panel.fetchSemanticsNode().boundsInRoot.top
            assertTrue("the sheet follows the finger: " + before + " -> " + grabbed, grabbed > before + 5f)
            panel.performTouchInput { up() }
            compose.mainClock.advanceTimeBy(2_000)
            if (handle().fetchSemanticsNode().config.getOrNull(SemanticsActions.Collapse) != null) {
                handle().performSemanticsAction(SemanticsActions.Collapse) { it() }
                compose.mainClock.autoAdvance = true
                compose.waitForIdle()
                compose.mainClock.autoAdvance = false
            }
            assertEquals("it settles back to the smallest stop", 320f, visibleHeight(), 2f)
        }
    }


    @Test
    fun nonModalPanelLeavesThePageClickableFocusedAndBackFree() {
        var notes by mutableStateOf("")
        var pageClicks = 0
        var dismissals = 0
        var backCalls = 0
        var sheetOpen by mutableStateOf(false)
        var dispatcher: androidx.activity.OnBackPressedDispatcher? = null
        lateinit var pageList: LazyListState
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
                val state = rememberLazyListState()
                pageList = state
                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        WeaveTextField(notes, { notes = it }, Modifier.fillMaxWidth().testTag("pageField"))
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            LazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
                                items(40) { i ->
                                    WeaveListRow("Page row " + i, Modifier.testTag("pageRow" + i), onClick = { pageClicks++ })
                                }
                            }
                        }
                    }
                    WeaveSheet(
                        sheetOpen, { dismissals++ }, Modifier.testTag("panel"), title = "Filters", modal = false,
                    ) { Box(Modifier.fillMaxWidth().height(120.dp)) }
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle {
            dispatcher?.addCallback(object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() { backCalls++ }
            })
        }
        val pageField = compose.onNode(hasSetTextAction())
        pageField.performClick()
        pageField.assert(SemanticsMatcher.expectValue(SemanticsProperties.Focused, true))
        sheetOpen = true
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Focused, true))
        compose.onNode(hasSetTextAction()).performTextInput("still typing")
        assertEquals("still typing", notes)
        assertTrue("no modal window was opened", compose.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Filters").assertExists()

        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        val rootHeight = compose.onRoot().fetchSemanticsNode().boundsInRoot.height
        compose.onRoot().performTouchInput { click(Offset(panel.center.x, panel.top - 4f)) }
        compose.waitForIdle()
        assertEquals("the page is clickable right up to the panel's edge", 1, pageClicks)
        compose.onRoot().performTouchInput { click(Offset(panel.left + 8f, panel.bottom - 6f)) }
        compose.waitForIdle()
        assertEquals("a tap on the panel's empty area does not reach the page", 1, pageClicks)
        assertEquals("an outside tap never dismisses a persistent panel", 0, dismissals)

        compose.onRoot().performTouchInput {
            down(Offset(panel.center.x, rootHeight - 300f))
            repeat(10) { moveBy(Offset(0f, -20f), 30) }
            up()
        }
        compose.waitForIdle()
        assertTrue("the page list scrolls behind the panel", pageList.firstVisibleItemIndex > 0)

        compose.runOnIdle { dispatcher?.onBackPressed() }
        assertEquals("Back is not taken by the non-modal panel", 1, backCalls)
        assertEquals(0, dismissals)
        compose.onNodeWithText("Filters").assertExists()
    }

    @Test
    fun nonModalPanelDismissesOnlyByDragOrCloseAction() {
        var dismissals = 0
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.fillMaxSize()) {
                    WeaveText("Page")
                    WeaveSheet(
                        open, { dismissals++; open = false }, Modifier.testTag("panel"), title = "Filters", modal = false,
                    ) { Box(Modifier.fillMaxWidth().height(120.dp)) }
                }
            }
        }
        compose.waitForIdle()
        val root = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        compose.onRoot().performTouchInput { click(Offset(root.left + 20f, root.top - 10f)) }
        compose.waitForIdle()
        assertEquals(0, dismissals)
        dragPanel(startY = 20f, endY = 180f, durationMillis = 300)
        compose.waitForIdle()
        assertEquals(1, dismissals)
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun wideSheetIsCentredWithAWholeWindowScrimAndEdgeDrag() {
        var dismissals = 0
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    open, { dismissals++; open = false }, Modifier.testTag("panel"), title = "Filters",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { WeaveText("Body") }
            }
        }
        compose.waitForIdle()
        val root = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        assertEquals(1280f, root.width, 1f)
        assertEquals(640f, panel.width, 1f)
        assertEquals(640f, panel.center.x, 1f)
        assertEquals(400f, visibleHeight(), 2f)
        compose.onNode(isDialog()).performTouchInput { click(Offset(50f, 50f)) }
        compose.waitForIdle()
        assertEquals("the scrim covers the whole window", 1, dismissals)
        open = true
        compose.waitForIdle()
        val width = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot.width
        val edge = compose.onNodeWithTag("panel")
        edge.performTouchInput {
            down(Offset(width - 8f, 40f))
            repeat(10) { moveBy(Offset(0f, 18f), 40) }
            up()
        }
        compose.waitForIdle()
        assertEquals("dragging beside the content lowers the sheet", 2, dismissals)
    }

    @Config(qualifiers = "w673dp-h841dp-mdpi")
    @Test
    fun sheetContentStaysClearOfSideAndBottomInsets() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(true, {}, Modifier.testTag("panel"), title = "Filters") {
                    WeaveText("Body", Modifier.fillMaxWidth().testTag("body"))
                }
            }
        }
        compose.waitForIdle()
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(32, 0, 24, 20))
                .setVisible(WindowInsetsCompat.Type.navigationBars(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(ShadowDialog.getLatestDialog().window!!.decorView, insets)
        }
        compose.waitForIdle()
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        val close = compose.onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInRoot
        val body = compose.onNodeWithTag("body").fetchSemanticsNode().boundsInRoot
        // Clear of the bars themselves, which are the window's: the centred panel starts 16dp in, half way over them.
        assertTrue("close stays clear of the start inset: " + close.left, close.left >= 31f)
        assertTrue("content stays clear of the start inset", body.left >= 31f)
        assertTrue("content stays clear of the end inset", body.right <= 673f - 23f)
        assertTrue("content stays clear of the bottom inset", body.bottom <= panel.bottom - 19f)
    }

    @Config(qualifiers = "w891dp-h411dp-mdpi")
    @Test
    fun sheetStaysUsableOnAPhoneOnItsSide() {
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    open, { open = false }, Modifier.testTag("panel"), title = "Filters",
                    action = { WeaveButton("Apply", { open = false }, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small) },
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    LazyColumn(Modifier.fillMaxWidth().testTag("list")) {
                        items(30) { WeaveText("Row " + it, Modifier.fillMaxWidth().height(48.dp)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        assertEquals(640f, panel.width, 1f)
        assertEquals(445.5f, panel.center.x, 1f)
        compose.onNodeWithText("Filters").assertIsDisplayed()
        compose.onNodeWithText("Apply").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close").assertIsDisplayed()
        compose.onNodeWithText("Row 0").assertIsDisplayed()
    }

    @Test
    fun sheetWithKeyboardKeepsHalfOfTheAvailableHeight() {
        var text by mutableStateOf("")
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    true, {}, Modifier.testTag("panel"), title = "Rename",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { WeaveTextField(text, { text = it }, Modifier.fillMaxWidth().testTag("field")) }
            }
        }
        compose.waitForIdle()
        assertEquals(320f, visibleHeight(), 1f)
        compose.onNodeWithTag("field").performClick()
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 300))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(ShadowDialog.getLatestDialog().window!!.decorView, insets)
        }
        compose.waitForIdle()
        val field = compose.onNodeWithTag("field").fetchSemanticsNode().boundsInRoot
        assertTrue("the field is above the keyboard", field.bottom <= 341f)
        assertEquals("Half follows the available height above the keyboard", 170f, sheetTop(), 2f)
    }


    @Test
    fun titleHeadingPaneTitleAndHandleActions() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSheet(
                true, {}, Modifier.testTag("panel"), title = "Choose how tasks are sorted",
                action = { WeaveButton("Reset all", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small) },
                detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Half, WeaveSheetDetent.Full),
            ) { Box(Modifier.fillMaxWidth().height(120.dp)) }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Choose how tasks are sorted").assert(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit))
        val titles = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals("Choose how tasks are sorted", titles.single().config[SemanticsProperties.PaneTitle])
        compose.assertWeaveA11y()
    }

    @Test
    fun longTitleAndActionFitAtLargeText() {
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveSheet(
                    true, {}, Modifier.testTag("panel"), title = "Choose how tasks are sorted and grouped in this view",
                    action = { WeaveButton("Reset all", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small) },
                    detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    WeaveText("A longer option label that wraps onto more than one line at large text")
                    WeaveButton("Apply", {}, fullWidth = true)
                }
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        val action = compose.onNodeWithText("Reset all").fetchSemanticsNode().boundsInRoot
        val handle = compose.onNodeWithTag(SHEET_HANDLE_TAG).fetchSemanticsNode().boundsInRoot
        assertFalse("the action stays clear of the handle", action.overlaps(handle))
    }

    @Test
    fun theHandleIsReachableWithAKeyboard() {
        var manager: InputModeManager? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val input = LocalInputModeManager.current
                SideEffect { manager = input }
                Box(Modifier.fillMaxSize()) {
                    WeaveSheet(
                        true, {}, Modifier.testTag("panel"), title = "Sort by", modal = false,
                        detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                    ) { Box(Modifier.fillMaxWidth().height(120.dp)) }
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle { manager?.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        handle().requestFocus()
        compose.waitForIdle()
        assertEquals(true, handle().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
        handle().performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(320f, sheetTop(), 1f)
    }

    /** Right to left mirrors the header's close and action around the centred title. */
    @Test
    fun rightToLeftMirrorsHeaderAndKeepsContentInBounds() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.fillMaxSize()) {
                        WeaveSheet(
                            true, {}, Modifier.testTag("panel"), title = "Filters", modal = false,
                            action = { WeaveButton("Reset", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small) },
                        ) { WeaveText("Body") }
                    }
                }
            }
        }
        compose.waitForIdle()
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        val close = compose.onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInRoot
        val reset = compose.onNodeWithText("Reset").fetchSemanticsNode().boundsInRoot
        assertTrue("close is at the start (right) edge: " + close + " in " + panel, close.left > panel.center.x)
        assertTrue("the action is at the end (left) edge: " + reset + " in " + panel, reset.right < panel.center.x)
        assertTrue("the header stays inside the panel: " + close, close.top >= panel.top && close.bottom <= panel.bottom)
    }

    @Test
    fun reduceMotionSnapsDetentChangesOnOneFrame() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(
                    true, {}, Modifier.testTag("panel"), title = "Sort by",
                    detents = setOf(WeaveSheetDetent.Content, WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { Box(Modifier.fillMaxWidth().height(120.dp)) }
            }
        }
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        val before = visibleHeight()
        assertTrue(before < 310f)
        handle().performSemanticsAction(SemanticsActions.Expand) { it() }
        val frames = (0 until 5).map { compose.mainClock.advanceTimeByFrame(); visibleHeight() }
        assertEquals(320f, frames.last(), 1f)
        assertTrue("no animated heights under reduce motion: " + frames, frames.distinct().size <= 2)
    }

    /** Catching a falling sheet: the finger takes over where it is, and releasing up settles open with a full scrim. */
    @Test
    fun catchingAFallingSheetHoldsAndReleasingUpSettlesOpen() {
        compose.mainClock.autoAdvance = false
        var dismissals = 0
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    open,
                    { dismissals++; open = false },
                    Modifier.testTag("panel"),
                    title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { Box(Modifier.fillMaxWidth().height(400.dp)) }
            }
        }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(320f, visibleHeight(), 2f)
        fun scrimAlpha() = compose.onNode(isDialog()).captureToImage().toPixelMap()[4, 4].alpha
        val fullScrim = scrimAlpha()
        val panel = compose.onNodeWithTag("panel")
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        panel.performTouchInput {
            down(Offset(width / 2f, 100f))
            moveBy(Offset(0f, 30f), 25)
            moveBy(Offset(0f, 30f), 25)
            up()
        }
        var mid = 0f
        var guard = 0
        while (guard++ < 80) {
            compose.mainClock.advanceTimeByFrame()
            val h = visibleHeight()
            if (h in 215f..270f) {
                mid = h
                break
            }
            if (h <= 1f) break
        }
        assertTrue("caught while falling: $mid", mid in 215f..270f)
        panel.performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 24f), 16)
        }
        compose.mainClock.advanceTimeByFrame()
        val heldStart = visibleHeight()
        assertTrue("the finger takes the sheet from where it was: " + mid + " -> " + heldStart, heldStart > 40f && heldStart < mid + 10f)
        val held = List(8) {
            compose.mainClock.advanceTimeByFrame()
            visibleHeight()
        }
        assertTrue("held frames follow the finger without a jump: $held", held.all { abs(it - heldStart) <= 2f })
        panel.performTouchInput {
            moveBy(Offset(0f, -50f), 20)
            up()
        }
        repeat(100) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("released upwards it does not dismiss", 0, dismissals)
        assertTrue("it settles open at a stop: " + visibleHeight(), visibleHeight() >= 300f)
        assertEquals("with the full scrim", fullScrim, scrimAlpha(), 0.02f)
        compose.mainClock.autoAdvance = true
    }

    /** Catching a falling sheet and releasing down dismisses it exactly once. */
    @Test
    fun catchingAFallingSheetAndReleasingDownDismissesOnce() {
        compose.mainClock.autoAdvance = false
        var dismissals = 0
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    open,
                    { dismissals++; open = false },
                    Modifier.testTag("panel"),
                    title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { Box(Modifier.fillMaxWidth().height(400.dp)) }
            }
        }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        val panel = compose.onNodeWithTag("panel")
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        panel.performTouchInput {
            down(Offset(width / 2f, 100f))
            repeat(4) { moveBy(Offset(0f, 30f), 25) }
            up()
        }
        var mid = 0f
        var guard = 0
        while (guard++ < 80) {
            compose.mainClock.advanceTimeByFrame()
            val h = visibleHeight()
            if (h in 110f..200f) {
                mid = h
                break
            }
            if (h <= 1f) break
        }
        assertTrue("caught while falling: $mid", mid in 110f..200f)
        panel.performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 24f), 16)
        }
        compose.mainClock.advanceTimeByFrame()
        val heldStart = visibleHeight()
        assertTrue("the finger holds the sheet where it was: $mid -> $heldStart", heldStart > 40f)
        val held = List(6) {
            compose.mainClock.advanceTimeByFrame()
            visibleHeight()
        }
        assertTrue("held frames stay put: $held", held.all { abs(it - heldStart) <= 2f })
        panel.performTouchInput {
            moveBy(Offset(0f, 60f), 10)
            up()
        }
        repeat(120) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("released downwards it dismisses once", 1, dismissals)
        assertEquals("the sheet window is gone", 0, compose.onAllNodes(isDialog()).fetchSemanticsNodes().size)
        compose.mainClock.autoAdvance = true
    }

    /** Dragging from Full down to Half leaves the scrim untouched; only below the lowest stop may it lighten. */
    @Test
    fun draggingFromFullToHalfLeavesTheScrimUnchanged() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(
                    true,
                    {},
                    Modifier.testTag("panel"),
                    title = "Sheet",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) { Box(Modifier.fillMaxWidth().height(400.dp)) }
            }
        }
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        handle().performSemanticsAction(SemanticsActions.Expand) { it() }
        Snapshot.sendApplyNotifications()
        compose.waitForIdle()
        repeat(60) { compose.mainClock.advanceTimeByFrame(); visibleHeight() }
        assertEquals(589f, visibleHeight(), 2f)
        fun scrimAlpha() = compose.onNode(isDialog()).captureToImage().toPixelMap()[4, 4].alpha
        val full = scrimAlpha()
        val panel = compose.onNodeWithTag("panel")
        val width = panel.fetchSemanticsNode().boundsInRoot.width
        panel.performTouchInput {
            down(Offset(width / 2f, 100f))
            moveBy(Offset(0f, 40f), 30)
        }
        val moved = visibleHeight()
        panel.performTouchInput {
            moveBy(Offset(0f, moved - 320f), 120)
        }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the sheet reached Half", 320f, visibleHeight(), 3f)
        val dragged = scrimAlpha()
        assertEquals("the scrim does not lighten from Full to Half", full, dragged, 0.01f)
        panel.performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
