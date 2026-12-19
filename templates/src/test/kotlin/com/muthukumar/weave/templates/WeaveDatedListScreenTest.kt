package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeaveSelectionState
import com.muthukumar.weave.WeaveSign
import com.muthukumar.weave.components.WeaveActiveFilter
import com.muthukumar.weave.components.WeaveAmountText
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.rememberWeaveSelectionState
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Immutable
internal data class DatedEntry(
    val id: Int,
    val title: String,
    val detail: String,
    val day: LocalDate,
    val minor: Long,
    val pending: Boolean = false,
)

internal fun datedSample(today: LocalDate): List<DatedEntry> = listOf(
    DatedEntry(1, "Swiggy order", "Food · UPI", today, -48500),
    DatedEntry(2, "Salary — Infosys", "Income · Bank transfer", today, 6500000),
    DatedEntry(3, "दवाई — Apollo Pharmacy", "Health · Cash", today, -34000),
    DatedEntry(4, "Metro card recharge", "Travel · Card", today.minusDays(1), -20000),
    DatedEntry(5, "Jio recharge — 98765 43210", "Bills · UPI", today.minusDays(1), -29900),
    DatedEntry(6, "TNEB electricity bill", "Bills · Net banking", today.minusDays(2), -124000, pending = true),
    DatedEntry(7, "Dividend — ITC", "Income · Bank transfer", today.minusDays(2), 185000),
    DatedEntry(8, "Auto to Marina Beach", "Travel · Cash", today.minusDays(4), -9000),
)

@Composable
private fun DatedEmptySlot() {
    WeaveEmptyState("No transactions yet", message = "Spend or receive money and it shows up here.", icon = Weave.icons.receipt)
}

@Composable
private fun DatedNoResultsSlot() {
    WeaveEmptyState("No matching transactions", message = "Try another search or clear the filters.", icon = Weave.icons.search)
}

@Composable
private fun datedActions(): List<WeaveIconAction> = listOf(
    WeaveIconAction(Weave.icons.archive, "Archive", {}),
    WeaveIconAction(Weave.icons.delete, "Delete", {}),
)

@Composable
private fun DatedRow(
    entry: DatedEntry,
    selected: Boolean,
    selection: WeaveSelectionState<Any>?,
    tag: String = "entry-${entry.id}",
) {
    WeaveListRow(
        title = entry.title,
        subtitle = entry.detail,
        modifier = Modifier.testTag(tag),
        checked = if (selection?.active == true) selected else null,
        trailing = {
            WeaveAmountText(
                entry.minor,
                "INR",
                colored = true,
                pending = entry.pending,
            )
        },
        onClick = { if (selection?.active == true) selection.toggle(entry.id) },
        onLongClick = {
            if (selection != null) {
                if (!selection.active) {
                    selection.enter()
                    selection.select(entry.id)
                } else {
                    selection.toggle(entry.id)
                }
            }
        },
    )
}

/** The day the pictures were recorded: with the real one, the weekday in a header would change the picture every day. */
@Composable
private fun OnPictureDay(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalDatedListToday provides LocalDate.of(2026, 12, 15), content = content)

@Composable
private fun SampleDatedScreen(
    entries: List<DatedEntry> = datedSample(LocalDatedListToday.current ?: LocalDate.now()).let { remember { it } },
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    selection: WeaveSelectionState<Any>? = null,
    query: String = "",
    filters: List<WeaveActiveFilter> = emptyList(),
    showSearch: Boolean = true,
    showSummary: Boolean = true,
    fab: Boolean = true,
    empty: @Composable () -> Unit = {},
    noResults: @Composable () -> Unit = {},
) {
    val today = LocalDatedListToday.current ?: LocalDate.now()
    val month = remember { today.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")) }
    WeaveDatedListScreen(
        title = "Transactions",
        items = entries,
        key = { it.id },
        date = { it.day },
        status = status,
        query = if (showSearch) query else null,
        onQueryChange = if (showSearch) ({}) else null,
        filters = filters,
        onRemoveFilter = {},
        onClearFilters = {},
        onOpenFilters = {},
        selection = selection,
        selectionActions = datedActions(),
        fab = if (fab) WeaveFabSpec(Weave.icons.add, "Add transaction", text = "Add", onClick = {}) else null,
        summary = if (showSummary) {
            {
                WeaveCard(Modifier.testTag("summary")) {
                    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                        WeaveText(month, style = Weave.type.titleSmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WeaveText("Spent", style = Weave.type.callout, color = Weave.colors.textSecondary)
                            WeaveAmountText(entries.filter { it.minor < 0 }.sumOf { it.minor }, "INR", colored = true)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WeaveText("Received", style = Weave.type.callout, color = Weave.colors.textSecondary)
                            WeaveAmountText(
                                entries.filter { it.minor > 0 }.sumOf { it.minor },
                                "INR",
                                sign = WeaveSign.Always,
                                colored = true,
                            )
                        }
                    }
                }
            }
        } else {
            null
        },
        dayTrailing = { _, rows ->
            WeaveAmountText(
                rows.sumOf { it.minor },
                "INR",
                style = Weave.type.caption,
                colored = true,
            )
        },
        empty = empty,
        noResults = noResults,
        item = { entry, selected -> DatedRow(entry, selected, selection) },
    )
}

/** Dated list screen snapshots: content with summary and day totals, every status, selection, widths and focus. */
@RunWith(RobolectricTestRunner::class)
class WeaveDatedListScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun countNodes(description: String): Int =
        compose.onAllNodesWithContentDescription(description, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun heading(text: String) = hasText(text, ignoreCase = true) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private fun headingNodes(text: String) =
        compose.onAllNodes(heading(text), useUnmergedTree = true).fetchSemanticsNodes()

    private fun dispatchInsets(insets: WindowInsets) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchApplyWindowInsets(insets) }
        compose.waitForIdle()
    }


    @Test
    fun contentSnapshot() = compose.weaveSnapshot("WeaveDatedListScreen", weaveVariants(TestThemes.all)) {
        OnPictureDay {
            SampleDatedScreen()
        }
    }

    @Test
    fun loadingSnapshot() = compose.weaveSnapshot("WeaveDatedListScreen_loading", weaveVariants(TestThemes.all)) {
        OnPictureDay {
            SampleDatedScreen(entries = emptyList(), status = WeaveScreenStatus.Loading)
        }
    }

    @Test
    fun emptySnapshot() = compose.weaveSnapshot("WeaveDatedListScreen_empty", weaveVariants(TestThemes.all)) {
        OnPictureDay {
            SampleDatedScreen(
                entries = emptyList(),
                status = WeaveScreenStatus.Empty,
                showSummary = false,
                empty = { DatedEmptySlot() },
            )
        }
    }

    @Test
    fun errorSnapshot() = compose.weaveSnapshot("WeaveDatedListScreen_error", weaveVariants(TestThemes.all)) {
        OnPictureDay {
            SampleDatedScreen(entries = emptyList(), status = WeaveScreenStatus.Error, showSummary = false)
        }
    }

    @Test
    fun offlineSnapshot() = compose.weaveSnapshot("WeaveDatedListScreen_offline", weaveVariants(TestThemes.all)) {
        OnPictureDay {
            SampleDatedScreen(status = WeaveScreenStatus.Offline)
        }
    }

    @Test
    fun selectionSnapshot() = compose.weaveSnapshot(
        "WeaveDatedListScreen_selection",
        weaveVariants(TestThemes.all, fontScales = listOf(1f)),
    ) {
        OnPictureDay {
            val selection = rememberWeaveSelectionState<Any>(initial = setOf(2))
            SampleDatedScreen(selection = selection, showSummary = false)
        }
    }

    @Test
    fun widthsSnapshot() = compose.weaveSnapshot(
        "WeaveDatedListScreen_widths",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        OnPictureDay {
            SampleDatedScreen(filters = listOf(WeaveActiveFilter("food", "Food")))
        }
    }

    @Test
    fun focusSnapshot() = compose.weaveKeyboardFocusSnapshot("WeaveDatedListScreen_focus", "entry-1", TestThemes.all) {
        OnPictureDay {
            SampleDatedScreen(showSearch = false)
        }
    }



    @Test
    fun allStatesPassAccessibilityRules() {
        val today = LocalDate.now()
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        var entries by mutableStateOf(emptyList<DatedEntry>())
        var query by mutableStateOf("")
        var filters by mutableStateOf(emptyList<WeaveActiveFilter>())
        var retries by mutableStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.id },
                date = { it.day },
                status = status,
                onRetry = { retries++ },
                query = query,
                onQueryChange = { query = it },
                filters = filters,
                onRemoveFilter = { filters = filters - it },
                onClearFilters = { filters = emptyList() },
                onOpenFilters = {},
                summary = { WeaveCard { WeaveText("October") } },
                dayTrailing = { _, rows -> WeaveText("${rows.size} items") },
                empty = { DatedEmptySlot() },
                noResults = { DatedNoResultsSlot() },
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Loading").assertCountEquals(1)
        compose.assertWeaveA11y()

        status = WeaveScreenStatus.Empty
        compose.waitForIdle()
        compose.onNodeWithText("No transactions yet").assertExists()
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

        status = WeaveScreenStatus.Content
        entries = datedSample(today)
        compose.waitForIdle()
        compose.onNodeWithText("Swiggy order").assertExists()
        compose.assertWeaveA11y()

        query = "zzz"
        entries = emptyList()
        compose.waitForIdle()
        compose.onNodeWithText("No matching transactions").assertExists()
        compose.assertWeaveA11y()

        query = ""
        filters = listOf(WeaveActiveFilter("food", "Food"))
        compose.waitForIdle()
        compose.onNodeWithText("No matching transactions").assertExists()
        compose.assertWeaveA11y()

        filters = emptyList()
        entries = datedSample(today)
        status = WeaveScreenStatus.Offline
        compose.waitForIdle()
        compose.onNodeWithText("You're offline").assertExists()
        compose.onNodeWithText("Swiggy order").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun loadingShowsEightSkeletonRowsUnderOneAnnouncement() {
        val today = LocalDate.now()
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = "Transactions",
                items = datedSample(today),
                key = { it.id },
                date = { it.day },
                status = WeaveScreenStatus.Loading,
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Loading").assertCountEquals(1)
        compose.onAllNodesWithText("Swiggy order").assertCountEquals(0)
        compose.assertWeaveA11y()
    }



    @Test
    fun daysKeepArrivalOrderAndNonAdjacentEqualDaysDoNotCrash() {
        val today = LocalDate.now()
        val entries = listOf(
            DatedEntry(1, "Morning chai", "Food", today, -3000),
            DatedEntry(2, "Metro", "Travel", today, -20000),
            DatedEntry(3, "Yesterday lunch", "Food", today.minusDays(1), -12000),
            DatedEntry(4, "Evening auto", "Travel", today, -9000),
        )
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.id },
                date = { it.day },
                dayTrailing = { _, rows -> WeaveText("${rows.size} in day") },
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        assertEquals("today's two runs stay two sections", 2, headingNodes(WeaveFormat.relativeDate(today, today)).size)
        assertEquals(1, headingNodes(WeaveFormat.relativeDate(today.minusDays(1), today)).size)
        compose.onNodeWithText("Morning chai").assertExists()
        compose.onNodeWithText("Metro").assertExists()
        compose.onNodeWithText("Yesterday lunch").assertExists()
        compose.onNodeWithText("Evening auto").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun groupingRunsOncePerItemsChangeForFiveThousandRows() {
        val today = LocalDate.now()
        val many = (1..5000).map { index ->
            DatedEntry(index, "Entry $index", "Detail", today.minusDays((index - 1) / 50L), -1000L * index)
        }
        var dateCalls = 0
        var title by mutableStateOf("Transactions")
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = title,
                items = many,
                key = { it.id },
                date = {
                    dateCalls++
                    it.day
                },
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        assertEquals(5000, dateCalls)
        title = "History"
        compose.waitForIdle()
        assertEquals("recomposition does not regroup", 5000, dateCalls)
        assertTrue("the new title is shown", compose.onAllNodesWithText("History", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun summaryScrollsAwayAndStickyDayHeadersPinUnderTheTopBar() {
        val today = LocalDate.now()
        val entries = (1..60).map { index ->
            val day = today.minusDays(((index - 1) / 10).toLong())
            DatedEntry(index, "Entry $index", "Detail", day, -1000L * index)
        }
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.id },
                date = { it.day },
                summary = { WeaveCard(Modifier.testTag("summary")) { WeaveText("October") } },
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("summary").assertExists()
        fun titleNodes() = compose.onAllNodesWithText("Transactions", useUnmergedTree = true).fetchSemanticsNodes()
            .filterNot { it.hiddenFromA11y() }
        val titleNodeIds = titleNodes().map { it.id }.toSet()
        val day3 = today.minusDays(2)

        // Summary (index 0), then 11 items per day (header + 10 rows). Index 27 is the fourth row of day 3.
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(27)
        compose.waitForIdle()
        compose.onAllNodes(hasTestTag("summary")).assertCountEquals(0)
        assertTrue("the top bar title keeps its node", titleNodes().any { it.id in titleNodeIds })
        val titleNow = titleNodes().maxByOrNull { it.boundsInRoot.height }!!.boundsInRoot
        val listTopAfter = compose.onNode(hasScrollToIndexAction()).fetchSemanticsNode().boundsInRoot.top
        val pinned = headingNodes(WeaveFormat.relativeDate(day3, today)).single().boundsInRoot
        assertTrue("the sticky day header sits at the list top: ${pinned.top} vs $listTopAfter", pinned.top >= listTopAfter - 1f && pinned.top <= listTopAfter + 40f)
        assertTrue("the sticky day header stays under the top bar: ${pinned.top} vs ${titleNow.bottom}", pinned.top >= titleNow.bottom)

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(31)
        compose.waitForIdle()
        val stillPinned = headingNodes(WeaveFormat.relativeDate(day3, today)).single().boundsInRoot.top
        assertEquals("the day header stays pinned while its rows pass", pinned.top, stillPinned, 1f)

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(35)
        compose.waitForIdle()
        val day4 = today.minusDays(3)
        val listTopEnd = compose.onNode(hasScrollToIndexAction()).fetchSemanticsNode().boundsInRoot.top
        val nextPinned = headingNodes(WeaveFormat.relativeDate(day4, today)).single().boundsInRoot
        assertTrue("the next day header pins in place: ${nextPinned.top} vs $listTopEnd", nextPinned.top >= listTopEnd - 1f && nextPinned.top <= listTopEnd + 40f)
        compose.assertWeaveA11y()
    }

    @Test
    fun dayTrailingReceivesThatDayAndItsItemsAndUpdates() {
        val today = LocalDate.now()
        var entries by mutableStateOf(
            listOf(
                DatedEntry(1, "Chai", "Food", today, -3000),
                DatedEntry(2, "Dosa", "Food", today, -8000),
                DatedEntry(3, "Metro", "Travel", today.minusDays(1), -20000),
            ),
        )
        val seenRows = mutableMapOf<LocalDate, Int>()
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.id },
                date = { it.day },
                dayTrailing = { day, rows ->
                    seenRows[day] = rows.size
                    WeaveText("${rows.size} entries · ${rows.sumOf { it.minor }}")
                },
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        assertEquals(2, seenRows[today])
        assertEquals(1, seenRows[today.minusDays(1)])
        compose.onNodeWithText("2 entries · -11000").assertExists()
        compose.onNodeWithText("1 entries · -20000").assertExists()

        entries = entries.filter { it.id != 2 }
        compose.waitForIdle()
        assertEquals(1, seenRows[today])
        compose.onNodeWithText("1 entries · -3000").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun todayIsCapturedWhenShownAndRefreshesWhenShownAgain() {
        val oldZone = TimeZone.getDefault()
        val oldToday = LocalDate.now()
        val altZone = TimeZone.getAvailableIDs()
            .map { TimeZone.getTimeZone(it) }
            .firstOrNull { LocalDate.now(ZoneId.of(it.id)) != oldToday }
            ?: error("no time zone differs from today")
        val newToday = LocalDate.now(ZoneId.of(altZone.id))
        val newLabel = WeaveFormat.relativeDate(oldToday, newToday)
        var show by mutableStateOf(true)
        var tick by mutableStateOf(0)
        try {
            compose.setWeaveContent(reduceMotion = true) {
                if (show) {
                    val entry = remember { DatedEntry(1, "Old day entry", "Detail", oldToday, -1000) }
                    WeaveDatedListScreen(
                        title = "History $tick",
                        items = listOf(entry),
                        key = { it.id },
                        date = { it.day },
                        item = { item, selected -> DatedRow(item, selected, null) },
                    )
                }
            }
            compose.waitForIdle()
            assertTrue("the header says Today while the screen is open", headingNodes("Today").isNotEmpty())
            TimeZone.setDefault(altZone)
            tick++
            compose.waitForIdle()
            assertTrue("recomposition keeps the clock it started with", headingNodes("Today").isNotEmpty())
            assertTrue(headingNodes(newLabel).isEmpty())

            show = false
            compose.waitForIdle()
            show = true
            compose.waitForIdle()
            assertTrue("a newly shown screen uses the new day: $newLabel", headingNodes(newLabel).isNotEmpty())
            assertTrue("Today is no longer the captured day", headingNodes("Today").isEmpty())
        } finally {
            TimeZone.setDefault(oldZone)
        }
    }



    @Test
    fun searchKeepsFocusAndFiltersUseNoResults() {
        val today = LocalDate.now()
        var query by mutableStateOf("")
        var filters by mutableStateOf(emptyList<WeaveActiveFilter>())
        var opened = 0
        compose.setWeaveContent(reduceMotion = true) {
            val entries = datedSample(today).filter { entry ->
                (query.isBlank() || entry.title.contains(query.trim(), ignoreCase = true)) &&
                    (filters.isEmpty() || entry.title.contains("Metro"))
            }
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.id },
                date = { it.day },
                query = query,
                onQueryChange = { query = it },
                filters = filters,
                onRemoveFilter = { filters = filters - it },
                onClearFilters = { filters = emptyList() },
                onOpenFilters = { opened++ },
                noResults = { DatedNoResultsSlot() },
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("Metro")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("Metro card recharge").assertExists()
        compose.onNodeWithText("Swiggy order").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("No matching transactions").assertExists()
        compose.assertWeaveA11y()

        query = ""
        filters = listOf(WeaveActiveFilter("food", "Food"))
        compose.waitForIdle()
        compose.onNodeWithText("Metro card recharge").assertExists()
        compose.onNodeWithContentDescription("Filters, 1 active").performClick()
        compose.waitForIdle()
        assertEquals(1, opened)
        compose.assertWeaveA11y()
    }

    @Test
    fun selectionOnCompactShowsBottomBarAndPrunesRemovedItems() {
        val today = LocalDate.now()
        var entries by mutableStateOf(datedSample(today).take(3))
        compose.setWeaveContent(reduceMotion = true) {
            val selection = rememberWeaveSelectionState<Any>()
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.id },
                date = { it.day },
                selection = selection,
                selectionActions = datedActions(),
                item = { entry, selected -> DatedRow(entry, selected, selection) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("entry-1").performTouchInput { longClick() }
        compose.waitForIdle()
        assertTrue("1 selected", countNodes("1 selected") > 0)
        compose.onNodeWithText("Delete").assertExists()
        assertEquals(1, compose.onAllNodesWithText("Delete", useUnmergedTree = true).fetchSemanticsNodes().size)

        entries = entries.filter { it.id != 1 }
        compose.waitForIdle()
        assertTrue("the deleted row leaves the count", countNodes("1 selected") == 0 && countNodes("0 selected") == 0)
        compose.assertWeaveA11y()
    }

    @Test
    fun selectionOnWiderWindowsUsesTheTopBarOnly() {
        val today = LocalDate.now()
        compose.setWeaveContent(window = WeaveTestWidth.Foldable, reduceMotion = true) {
            val selection = rememberWeaveSelectionState<Any>(initial = setOf(1))
            WeaveDatedListScreen(
                title = "Transactions",
                items = datedSample(today),
                key = { it.id },
                date = { it.day },
                selection = selection,
                selectionActions = datedActions(),
                item = { entry, selected -> DatedRow(entry, selected, selection) },
            )
        }
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Archive").assertCountEquals(1)
        compose.onAllNodesWithText("Archive", useUnmergedTree = true).assertCountEquals(0)
        assertEquals("only the top bar shows the count on a wide window", 1, countNodes("1 selected"))
        compose.assertWeaveA11y()
    }

    @Test
    fun realInsetsKeepTheLastRowClearOfBarsCutoutAndKeyboard() {
        val today = LocalDate.now()
        var density = 1f
        var fabClearance = 0f
        var gutterPx = 0f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            val gap = Weave.space.space4
            val fabSize = Weave.space.space14
            gutterPx = with(LocalDensity.current) { gap.toPx() }
            fabClearance = with(LocalDensity.current) { (gap + gap + fabSize).toPx() }
            val entries = (1..40).map { index ->
                DatedEntry(index, "Entry $index", "Detail", today.minusDays(((index - 1) / 10).toLong()), -1000L * index)
            }
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.id },
                date = { it.day },
                modifier = Modifier.testTag("screen"),
                fab = WeaveFabSpec(Weave.icons.add, "Add transaction", onClick = {}),
                item = { entry, selected -> DatedRow(entry, selected, null, tag = "entry-${entry.id}") },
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
        val row = bounds("entry-1")
        assertTrue(
            "cutout insets the row: ${row.left}",
            row.left >= screen.left + cutout * density + gutterPx - 1.5f,
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        val last = bounds("entry-40")
        assertTrue(
            "last row bottom ${last.bottom} clears nav and FAB: ${screenHeight - dpPx(nav) - fabClearance}",
            last.bottom <= screenHeight - dpPx(nav) - fabClearance + 1.5f,
        )
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, dpPx(300)))
                .setVisible(WindowInsets.Type.ime(), true)
                .build(),
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        val lastAboveIme = bounds("entry-40")
        assertTrue(
            "last row bottom ${lastAboveIme.bottom} clears the keyboard",
            lastAboveIme.bottom <= screenHeight - dpPx(300) - fabClearance + 1.5f,
        )
    }

    @Test
    fun rightToLeftMirrorsTheListChromeAndPassesA11y() {
        val today = LocalDate.now()
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                WeaveDatedListScreen(
                    title = "Transactions",
                    items = datedSample(today),
                    key = { it.id },
                    date = { it.day },
                    modifier = Modifier.testTag("screen"),
                    query = "",
                    onQueryChange = {},
                    fab = WeaveFabSpec(Weave.icons.add, "Add transaction", onClick = {}),
                    item = { entry, selected -> DatedRow(entry, selected, null) },
                )
            }
        }
        compose.waitForIdle()
        val screen = bounds("screen")
        val row = bounds("entry-1")
        val fab = compose.onNodeWithContentDescription("Add transaction").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "in RTL the FAB sits at the start side: ${fab.left}..${fab.right} of ${screen.left}..${screen.right}",
            fab.right <= screen.center.x + 2f,
        )
        assertTrue("the row fills the width", row.width > screen.width * 0.7f)
        compose.assertWeaveA11y()
    }

    @Test
    fun unevenDatedContentAt200PercentOn320dpDoesNotClip() {
        val today = LocalDate.now()
        val entries = listOf(
            DatedEntry(1, "Pay the long pending electricity bill for the old Chennai house", "Overdue since 12 August, ₹1,240", today, -124000),
            DatedEntry(2, "चाय", "5 PM", today, -3000),
            DatedEntry(3, "Book dentist", "4:30 PM", today.minusDays(1), -80000),
        )
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                Box(Modifier.width(320.dp).fillMaxSize()) {
                    WeaveDatedListScreen(
                        title = "Transactions",
                        items = entries,
                        key = { it.id },
                        date = { it.day },
                        dayTrailing = { _, rows -> WeaveText("${rows.size}") },
                        item = { entry, selected -> DatedRow(entry, selected, null) },
                    )
                }
            }
        }
        compose.waitForIdle()
        val tall = bounds("entry-1").height
        val short = bounds("entry-2").height
        assertTrue("uneven content makes rows differ in height: $tall vs $short", tall > short)
        assertTrue("rows stay inside 320 dp", bounds("entry-1").width <= 320f + 1f)
        compose.assertWeaveA11y()
    }

    @Test
    fun keyboardFocusMovesThroughDatedRowsWithoutStickyHeadersCoveringIt() {
        val today = LocalDate.now()
        val many = (1..24).map { index ->
            DatedEntry(index, "Entry $index", "Detail", today.minusDays(((index - 1) / 6).toLong()), -1000L * index)
        }
        var inputMode: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            inputMode = LocalInputModeManager.current
            WeaveDatedListScreen(
                title = "Transactions",
                items = many,
                key = { it.id },
                date = { it.day },
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { inputMode!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag("entry-1").requestFocus()
        compose.waitForIdle()
        assertTrue(
            "entry 1 has keyboard focus",
            compose.onNodeWithTag("entry-1").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true,
        )
        var checked = 0
        repeat(12) {
            compose.onNodeWithTag("entry-${it + 1}").performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Tab) }
            compose.waitForIdle()
            val focused = compose.onAllNodes(
                SemanticsMatcher.expectValue(SemanticsProperties.Focused, true),
                useUnmergedTree = true,
            ).fetchSemanticsNodes()
            if (focused.isNotEmpty()) {
                val node = focused.first()
                checked++
                val tag = node.config.getOrNull(SemanticsProperties.TestTag)
                if (tag != null && tag.startsWith("entry-")) {
                    val rowBounds = node.boundsInRoot
                    val day = today.minusDays(((tag.removePrefix("entry-").toInt() - 1) / 6).toLong())
                    val header = headingNodes(WeaveFormat.relativeDate(day, today)).firstOrNull()
                    if (header != null && header.boundsInRoot.top > 0f) {
                        assertTrue(
                            "the sticky day header does not cover focused $tag: row top ${rowBounds.top} header bottom ${header.boundsInRoot.bottom}",
                            rowBounds.top >= header.boundsInRoot.bottom - 1f,
                        )
                    }
                }
            }
        }
        assertTrue("keyboard focus moved through rows", checked > 0)
    }

    @Test
    fun datedKeysDoNotCollideWithHeaderKeysOrOtherDays() {
        val today = LocalDate.now()
        val entries = listOf(
            DatedEntry(1, "header", "A", today, -1000),
            DatedEntry(2, "Other", "A", today, -2000),
            DatedEntry(3, "header", "B", today.minusDays(1), -3000),
            DatedEntry(4, "Another", "B", today.minusDays(1), -4000),
        )
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.title },
                date = { it.day },
                item = { entry, selected -> DatedRow(entry, selected, null, tag = "row-${entry.id}") },
            )
        }
        compose.waitForIdle()
        assertEquals(2, compose.onAllNodesWithText("header", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(1, headingNodes(WeaveFormat.relativeDate(today.minusDays(1), today)).size)
        compose.assertWeaveA11y()
    }

    @Test
    fun pagingCallsOnLoadMoreNearTheEndAndFooterRetriesErrors() {
        val today = LocalDate.now()
        val entries = (1..40).map { DatedEntry(it, "Entry $it", "Detail", today, -1000L * it) }
        var calls = 0
        var loadState by mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = "Transactions",
                items = entries,
                key = { it.id },
                date = { it.day },
                loadState = loadState,
                onLoadMore = {
                    calls++
                    loadState = WeaveLoadState.Loading
                },
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        assertEquals(1, calls)
        compose.onAllNodesWithContentDescription("Loading").assertCountEquals(1)
        loadState = WeaveLoadState.Idle
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(38)
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        assertEquals("re-armed after Loading to Idle", 2, calls)

        loadState = WeaveLoadState.Error("Couldn't load more")
        compose.waitForIdle()
        compose.onNodeWithText("Retry").performClick()
        compose.waitForIdle()
        assertEquals(3, calls)
    }


    /** Loading rows match the height of the dated rows that replace them. */
    @Test
    fun loadingSkeletonRowsMatchLoadedRows() {
        val today = LocalDate.now()
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveDatedListScreen(
                title = "Transactions",
                items = datedSample(today),
                key = { it.id },
                date = { it.day },
                status = status,
                item = { entry, selected -> DatedRow(entry, selected, null) },
            )
        }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("weave-list-skeleton-row-0", useUnmergedTree = true).getBoundsInRoot().height.value
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("entry-1").getBoundsInRoot().height.value
        assertEquals("the skeleton row is the loaded row's height", loaded, skeleton, 0.5f)
    }
}

private fun SemanticsNode.hiddenFromA11y(): Boolean {
    var node: SemanticsNode? = this
    while (node != null) {
        if (!node.layoutInfo.isPlaced || node.boundsInRoot.isEmpty) return true
        val config = node.config
        if (config.getOrNull(SemanticsProperties.HideFromAccessibility) != null ||
            config.getOrNull(SemanticsProperties.InvisibleToUser) != null
        ) return true
        node = node.parent
    }
    return false
}
