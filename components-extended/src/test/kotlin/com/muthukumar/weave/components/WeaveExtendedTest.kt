package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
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
        WeaveCalendarMonth(YearMonth.of(2026, 12), selected = LocalDate.of(2026, 12, 11), marked = setOf(LocalDate.of(2026, 12, 14)))
    }

    @Test
    fun progressExtras() = compose.weaveSnapshot("WeaveProgressRing", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveProgressRing(0.42f)
                WeaveProgressRing(0.8f, size = Weave.size.iconLg, showNumber = false)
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
