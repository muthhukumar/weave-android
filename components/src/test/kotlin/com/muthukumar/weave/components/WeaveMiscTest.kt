package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Gestures at rest, the composer, charts and the patterns. */
@RunWith(RobolectricTestRunner::class)
class WeaveMiscTest {
    @get:Rule val compose = createComposeRule()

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
    fun charts() = compose.weaveSnapshot("WeaveCharts", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f)), WeaveSeries("Added", listOf(3f, 3f, 5f, 4f))), height = Weave.space.space18)
            WeaveBarChart(listOf(3f, 5f, 2f, 6f, 4f), listOf("M", "T", "W", "T", "F"), height = Weave.space.space14)
            WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f)))
            WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 6f))
        }
    }

    @Test
    fun calendarAndHeatmap() = compose.weaveSnapshot("WeaveCalendarMonth", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveCalendarMonth(YearMonth.of(2026, 12), selected = LocalDate.of(2026, 12, 11), marked = setOf(LocalDate.of(2026, 12, 14)))
            WeaveHeatmap(List(14) { (it % 5) / 4f }, columns = 7)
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
}
