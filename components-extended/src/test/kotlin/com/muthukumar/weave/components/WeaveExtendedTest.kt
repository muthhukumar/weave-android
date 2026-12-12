package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Tier 2 (components-extended): opt-in widgets, pickers, gestures and patterns. */
@RunWith(RobolectricTestRunner::class)
class WeaveExtendedTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun tilesChipsAndCopy() = compose.weaveSnapshot("WeaveIconTile", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconTile(Weave.icons.calendar)
                WeaveIconTile(Weave.icons.warning, tint = Weave.colors.warning)
                WeaveMetaChip("Sun", icon = Weave.icons.calendar)
                WeaveMetaChip("Overdue", icon = Weave.icons.warning, color = Weave.colors.danger)
            }
            WeaveCopyButton("npm install")
        }
    }

    @Test
    fun pickers() = compose.weaveSnapshot("WeavePickers", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveSlider(0.4f, {})
            WeaveStepper(3, {})
            WeaveDayPicker(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), {})
            WeaveSwatchPicker(
                listOf(
                    WeaveSwatch("Light", listOf(Weave.colors.background, Weave.colors.accent)),
                    WeaveSwatch("Dark", listOf(Weave.colors.text, Weave.colors.accent)),
                ),
                selected = 0,
                onSelect = {},
            )
        }
    }

    @Test
    fun dropdown() = compose.weaveSnapshot("WeaveDropdownField", weaveVariants(TestThemes.all)) {
        WeaveDropdownField("Weekly", {}, label = "Repeat")
    }

    @Test
    fun calendar() = compose.weaveSnapshot("WeaveCalendarMonth", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        CompositionLocalProvider(LocalWeaveToday provides LocalDate.of(2026, 12, 9)) {
            WeaveCalendarMonth(YearMonth.of(2026, 12), selected = LocalDate.of(2026, 12, 11), marked = setOf(LocalDate.of(2026, 12, 14)))
        }
    }

    @Test
    fun progressExtras() = compose.weaveSnapshot("WeaveProgressRing", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveProgressRing(0.42f)
                WeaveProgressRing(0.8f, size = Weave.size.iconLg, showNumber = false)
                WeaveProgressRing(0.6f, center = { WeaveIcon(Weave.icons.check, null, tint = Weave.colors.accentText) })
                WeaveProgressRing(0.6f, center = { WeaveText("3/5", style = Weave.type.caption) })
            }
            WeaveThinking(verbs = listOf("Thinking"))
        }
    }

    @Test
    fun tooltip() = compose.weaveSnapshot("WeaveTooltip", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveTooltip("Pin to top") { WeaveIcon(Weave.icons.pin, "Pin") }
    }

    @Test
    fun cards() = compose.weaveSnapshot("WeaveThumbnailCard", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveThumbnailCard("Plan", Modifier.width(Weave.space.space18 * 2), meta = "2 h ago") { WeaveIcon(Weave.icons.file, null) }
                WeaveCanvas(Modifier.width(Weave.space.space18 * 2)) { WeaveText("Panel", Modifier) }
            }
            WeaveStatRow(listOf(WeaveStat("Done", "12"), WeaveStat("Streak", "5 d", caption = "best 9"), WeaveStat("Focus", "3 h")))
        }
    }

    @Test
    fun expandables() = compose.weaveSnapshot("WeaveAccordion", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveAccordion("Week 1", expanded = true, onExpandedChange = {}, subtitle = "3 of 6", progress = 0.5f) { WeaveText("Read chapter 1") }
            WeaveAccordion("Week 2", expanded = false, onExpandedChange = {}) { WeaveText("Hidden") }
            WeaveDisclosureRow("Ran 4 commands", expanded = true, onExpandedChange = {}) { WeaveText("git status", style = Weave.type.mono) }
        }
    }

    @Test
    fun carousel() = compose.weaveSnapshot("WeaveCarousel", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        val state = rememberPagerState(initialPage = 1) { 3 }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveCarousel(state) { WeaveCard { WeaveText("Card ${it + 1}", style = Weave.type.title) } }
            WeavePageDots(count = 3, current = 1)
        }
    }

    @Test
    fun drawer() = compose.weaveSnapshot("WeaveDrawer", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveDrawer(open = false, onOpenChange = {}, drawerContent = { WeaveText("Projects") }, modifier = Modifier.height(Weave.space.space18 * 4)) {
            WeaveScaffold(topBar = { WeaveTopBar("Today") }) { WeaveText("Content", Modifier) }
        }
    }

    @Test
    fun gestures() = compose.weaveSnapshot("WeaveGestures", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveSwipeActions(endAction = WeaveSwipeAction(Weave.icons.delete, "Delete") {}) { WeaveListRow("Swipe to delete") }
            WeaveReorderableList(listOf("First", "Second"), key = { it }, onMove = { _, _ -> }, modifier = Modifier.height(Weave.space.space18 * 2)) { item, _ -> WeaveListRow(item) }
            WeavePullToRefresh(refreshing = false, onRefresh = {}) { WeaveText("Pull to refresh") }
        }
    }

    /** Every swipe triggers once, and a row its action keeps glides back, ready for the next swipe. */
    @Test
    fun everySwipeTriggersAndAKeptRowComesBack() {
        var triggered = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(Modifier.testTag("swipe"), endAction = WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ }) { WeaveListRow("Swipe me") }
            }
        }
        repeat(5) { turn ->
            compose.onNodeWithTag("swipe").performTouchInput {
                down(Offset(width * 0.9f, height / 2f))
                repeat(8) { moveBy(Offset(-width * 0.1f, 0f), delayMillis = 8) }
                up()
            }
            compose.waitForIdle()
            assertEquals("swipe ${turn + 1}", turn + 1, triggered)
        }
    }

    @Test
    fun composer() = compose.weaveSnapshot("WeaveComposer", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveComposer("", {}, {}, onVoice = {}, onAdd = {})
            WeaveComposer("Summarise this", {}, {}, onAdd = {}, contextLabel = "design.pdf")
            WeaveComposer("", {}, {}, busy = true)
        }
    }

    @Test
    fun patterns() = compose.weaveSnapshot("WeaveOnboardingPage", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveThemeReveal(rememberWeaveThemeRevealState(), Modifier.height(Weave.space.space18 * 5)) {
            WeaveOnboardingPage(
                "Plan your day",
                actionText = "Get started",
                onAction = {},
                bullets = listOf(WeaveBullet(Weave.icons.calendar, "See today at a glance"), WeaveBullet(Weave.icons.clock, "Reminders that fit")),
                secondaryText = "Not now",
            )
        }
    }

    /** The dots rest level with the words: both are centred on one line, in one word or while the verb changes. */
    @Test
    fun thinkingDotsShareTheWordsCentreline() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveThinking(Modifier.testTag("row"), verbs = listOf("Thinking")) }
        }
        compose.mainClock.advanceTimeBy(500)
        val dots = compose.onNodeWithTag(THINKING_DOTS_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val text = compose.onNodeWithText("Thinking").fetchSemanticsNode().boundsInRoot
        assertEquals("dots and text boxes (1 px = 1 dp)", text.center.y, dots.center.y, 1f)
        // And what is painted: the resting dots' own middle, not just their canvas.
        val pixels = compose.onNodeWithTag(THINKING_DOTS_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val ground = pixels[pixels.width - 1, 0]
        val third = pixels.width * 5 / 6 // the last dot: it has not started to hop at the start of the clock
        val painted = (0 until pixels.height).filter { y -> (third until pixels.width).any { x -> pixels[x, y] != ground } }
        assertEquals("painted rows $painted", pixels.height / 2f, (painted.first() + painted.last() + 1) / 2f, 1f)
    }

    /** The current choice is on the field at rest, changes with the selection, and shares the chevron's centreline. */
    @Test
    fun dropdownShowsItsValueAndTheNextOne() {
        var repeat by mutableStateOf<String?>(null)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveDropdownField(repeat, { repeat = "Weekly" }, label = "Repeat", placeholder = "Never") }
        }
        compose.onNodeWithText("Never").assertIsDisplayed().performClick()
        compose.onNodeWithText("Weekly").assertIsDisplayed()
        compose.onNodeWithText("Never").assertDoesNotExist()
        val text = compose.onNodeWithText("Weekly", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val chevron = compose.onNodeWithTag(DROPDOWN_CHEVRON_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(text.center.y, chevron.center.y, 1f)
        assertTrue("the text has room to show: $text", text.width > 20f)
    }

    /** Every overlay built on a dialog or sheet inherits its closing motion: none disappears in one frame. */
    @Test
    fun pickersAndOptionSheetsPlayTheirExit() {
        var open by mutableStateOf(true)
        var which by mutableStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveDatePicker(open && which == 0, {}, {}, title = "Overlay 0")
                WeaveTimePicker(open && which == 1, {}, { _, _ -> }, title = "Overlay 1")
                WeaveOptionSheet(open && which == 2, {}, "Overlay 2", listOf("English", "Tamil"), "English", {}, { it })
            }
        }
        for (i in 0..2) {
            which = i
            open = true
            Snapshot.sendApplyNotifications()
            // The window attaches once the main thread is idle; only then does its opening run on the test clock.
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithText("Overlay $i").assertExists()
            compose.mainClock.advanceTimeBy(2_000)
            open = false
            Snapshot.sendApplyNotifications()
            val seen = List(40) {
                compose.mainClock.advanceTimeByFrame()
                compose.onAllNodesWithText("Overlay $i").fetchSemanticsNodes().size
            }
            assertTrue("overlay $i left at once: $seen", seen.take(8).all { it == 1 })
            compose.mainClock.advanceTimeBy(2_000)
            compose.onNodeWithText("Overlay $i").assertDoesNotExist()
        }
    }

    /** The reveal captures the old look, applies the change once, and ends with nothing drawn over the new one. */
    @Test
    fun themeRevealAppliesTheChangeAndCleansUp() {
        val state = WeaveThemeRevealState()
        var label by mutableStateOf("Light")
        var changes = 0
        lateinit var scope: CoroutineScope
        compose.setContent {
            scope = rememberCoroutineScope()
            NorthstarTheme { WeaveThemeReveal(state) { WeaveText(label) } }
        }
        compose.waitForIdle()
        val done = compose.runOnUiThread { scope.async { state.reveal(Offset.Zero) { label = "Dark"; changes++ } } }
        compose.waitUntil(5_000) { done.isCompleted }
        assertEquals(1, changes)
        compose.onNodeWithText("Dark").assertExists()
        assertEquals(null, state.snapshot)
        assertEquals(false, state.capturing)
    }

    @Test
    fun stepperStopsAtTheEndOfItsRange() {
        var n by mutableStateOf(0)
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveStepper(n, { n = it }, range = 0..1) } }
        compose.onNodeWithText("0").assertExists()
        compose.onNode(hasContentDescription("Increase")).performClick()
        compose.onNode(hasContentDescription("Increase")).performClick()
        assertEquals(1, n)
    }

    @Test
    fun accordionOpensItsBody() {
        var open by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveAccordion("Week 1", open, { open = it }) { WeaveText("Body") } }
        }
        compose.onNodeWithText("Body").assertDoesNotExist()
        compose.onNodeWithText("Week 1").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Body").assertExists()
    }

    @Test
    fun datePickersOpenInADialog() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDatePicker(visible = true, onDismiss = {}, onConfirm = {})
                WeaveTimePicker(visible = true, onDismiss = {}, onConfirm = { _, _ -> })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Pick a date").assertExists()
        compose.onNodeWithText("Pick a time").assertExists()
    }

    /** The clock reads Weave's roles even when an app has changed Material's scheme, and its face shows on the dialog. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun theClockIsReadableInEveryMode() {
        fun ratio(a: Color, b: Color): Float {
            val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
            return (hi + 0.05f) / (lo + 0.05f)
        }
        val cases = TestThemes.all.flatMap { theme -> theme.modes.map { theme to it } }
        assertEquals(6, cases.size)
        var case by mutableStateOf(cases.first())
        val failures = mutableListOf<String>()
        compose.setContent {
            key(case) {
                WeaveTheme(case.first, mode = case.second, reduceMotion = true, animateColors = false) {
                    MaterialTheme(MaterialTheme.colorScheme.copy(primary = Color(0xFF8A6100), onPrimary = Color.Black)) {
                        val c = weaveTimePickerColors()
                        val name = "${case.first.name}/${case.second.key}"
                        val selected = ratio(c.clockDialSelectedContentColor, c.selectorColor)
                        if (selected < 4.5f) failures += "$name: selected hour $selected:1"
                        val hour = ratio(c.timeSelectorSelectedContentColor, c.timeSelectorSelectedContainerColor)
                        if (hour < 4.5f) failures += "$name: hour field $hour:1"
                        if (c.clockDialColor == Weave.colors.surfaceOverlay) failures += "$name: the clock face is the dialog's colour"
                    }
                }
            }
        }
        for (next in cases) { case = next; compose.waitForIdle() }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun optionSheetReportsThePick() {
        var picked: String? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOptionSheet(true, {}, "Language", listOf("English", "Tamil"), "English", { picked = it }, { it })
            }
        }
        compose.onNodeWithText("Tamil").performClick()
        assertEquals("Tamil", picked)
    }
}
