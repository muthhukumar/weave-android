package com.muthukumar.weave.templates

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSelectionState
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveActiveFilter
import com.muthukumar.weave.components.WeaveAmountText
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSkeletonRow
import com.muthukumar.weave.components.WeaveText
import java.time.LocalDate

/**
 * A list screen grouped by day: the same list engine as [WeaveListScreen] with sticky [WeaveDateHeader]s, an
 * optional day total at each header and an optional summary card above the days that scrolls away under the bar.
 *
 * Use it for a transaction history, a log or any dated collection. Everything [WeaveListScreen] documents about
 * status, search, filters, paging, selection, the floating action, insets and empty states applies here too; the
 * rows are grouped into contiguous days in the order they arrive, and equal days that are not adjacent become
 * separate sections. Days are labelled with the date header's own clock, captured when the screen is shown, so
 * "Today" changes at midnight only when the screen appears again. The top bar uses the same root title as
 * [WeaveListScreen], and the summary scrolls away under it. [date] should depend only on the item and stay stable;
 * the grouping work runs once per change of [items].
 *
 * **Selection.** As in [WeaveListScreen], the template owns the selection bar, the top bar's selection mode, Back,
 * the hidden FAB and dropping keys that leave [items]; [item] receives whether the row is selected and the app wires
 * the row's tap and long press through [selection], for example with
 * `checked = if (selection.active) selected else null`, `onClick = { if (selection.active) selection.toggle(key(item)) }`
 * and `onLongClick = { if (!selection.active) { selection.enter(); selection.select(key(item)) } }`.
 *
 * @param title the screen title in the top bar.
 * @param items the rows to show, already filtered and ordered by the app.
 * @param key a stable, unique key for a row; it is also the key in [selection].
 * @param date the day a row belongs to; adjacent rows with the same day share a section.
 * @param modifier applied to the outer screen.
 * @param status what the whole screen is doing; [WeaveScreenStatus.Error] means the whole screen failed, not one page.
 * @param onRetry called by the error and offline error states' retry button.
 * @param loadState the state of the next page, shown by the paging footer.
 * @param onLoadMore asked once when the end comes near and again after [loadState] cycles through Loading and Idle.
 * @param summary a header card above the days (balance, totals, period switcher); it scrolls with the list; null leaves it out.
 * @param dayTrailing the trailing slot of a day's header, given the day and its items (a day total); null leaves it out.
 * @param query the current search text; null means no text. The app filters [items].
 * @param onQueryChange when given, shows the search field in the top bar and calls it with the new text.
 * @param filters the active filters shown in the filter summary; the app filters [items].
 * @param onRemoveFilter called when a filter chip is removed.
 * @param onClearFilters called when Clear is tapped in the filter summary.
 * @param onOpenFilters called when the Filters chip or count is tapped; null leaves that control doing nothing.
 * @param selection the hoisted selection mode state; null disables selection.
 * @param selectionActions the bulk actions shown in the selection bar on Compact or the top bar on wider windows.
 * @param refreshing true while a pull-to-refresh runs.
 * @param onRefresh when given, wraps the list in pull to refresh and calls it on a pull; null disables pulling. An empty list can be pulled too.
 * @param fab the floating action; null leaves it out.
 * @param onBack when given, shows the back button and is called when Back leaves the screen after selection and search.
 * @param actions the top bar's icon actions; hidden while the top bar shows a selection (wider windows).
 * @param empty the slot shown when loaded and empty without an active query or filter; empty by default.
 * @param noResults the slot shown when a query or filter is active and nothing matches; empty by default.
 * @param skeletonItem an optional custom row shape for the eight loading rows; null draws [WeaveSkeletonRow]s that
 *   match the rows and share one highlight clock.
 * @param item one row, given the item and whether it is selected; the app wires the row's look and gestures through [selection].
 */
@WeaveTemplate(
    WeaveTemplateKind.Collection,
    since = "0.2.0",
    keywords = ["transactions", "history", "dated list", "day groups", "day totals", "monthly summary", "ledger"],
)
@Composable
public fun <T : Any> WeaveDatedListScreen(
    title: String,
    items: List<T>,
    key: (T) -> Any,
    date: (T) -> LocalDate,
    modifier: Modifier = Modifier,
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    onRetry: () -> Unit = {},
    loadState: WeaveLoadState = WeaveLoadState.Idle,
    onLoadMore: () -> Unit = {},
    summary: (@Composable () -> Unit)? = null,
    dayTrailing: (@Composable (LocalDate, List<T>) -> Unit)? = null,
    query: String? = null,
    onQueryChange: ((String) -> Unit)? = null,
    filters: List<WeaveActiveFilter> = emptyList(),
    onRemoveFilter: (WeaveActiveFilter) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onOpenFilters: (() -> Unit)? = null,
    selection: WeaveSelectionState<Any>? = null,
    selectionActions: List<WeaveIconAction> = emptyList(),
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    fab: WeaveFabSpec? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    empty: @Composable () -> Unit = {},
    noResults: @Composable () -> Unit = {},
    skeletonItem: (@Composable () -> Unit)? = null,
    item: @Composable LazyItemScope.(item: T, selected: Boolean) -> Unit,
) {
    val groups by remember(items) { derivedStateOf { weaveDateGroupList(items, key, date) } }
    val fixedToday = LocalDatedListToday.current
    val today = fixedToday ?: remember { LocalDate.now() }
    WeaveListScreenEngine(
        title = title,
        groups = groups,
        modifier = modifier,
        status = status,
        onRetry = onRetry,
        loadState = loadState,
        onLoadMore = onLoadMore,
        query = query,
        onQueryChange = onQueryChange,
        filters = filters,
        onRemoveFilter = onRemoveFilter,
        onClearFilters = onClearFilters,
        onOpenFilters = onOpenFilters,
        selection = selection,
        selectionActions = selectionActions,
        refreshing = refreshing,
        onRefresh = onRefresh,
        fab = fab,
        onBack = onBack,
        largeTitle = true,
        actions = actions,
        summary = summary,
        dayTrailing = dayTrailing,
        today = today,
        dated = true,
        grouped = true,
        empty = empty,
        noResults = noResults,
        skeletonItem = skeletonItem,
        item = item,
    )
}

/** The day the headers count from when it is not the real one: tests set it, so a picture never depends on the day it runs. */
internal val LocalDatedListToday = staticCompositionLocalOf<LocalDate?> { null }

private data class PreviewEntry(val title: String, val day: LocalDate, val minor: Long)

@Preview
@Composable
private fun WeaveDatedListScreenPreview() {
    WeavePreview {
        val today = LocalDate.now()
        val entries = listOf(
            PreviewEntry("Swiggy order", today, -48500),
            PreviewEntry("Salary", today, 6500000),
            PreviewEntry("Metro card", today.minusDays(1), -20000),
        )
        WeaveDatedListScreen(
            title = "Transactions",
            items = entries,
            key = { it.title },
            date = { it.day },
            summary = {
                WeaveCard {
                    WeaveText("October", style = Weave.type.label)
                    WeaveAmountText(entries.sumOf { it.minor }, "INR")
                }
            },
            dayTrailing = { _, rows ->
                WeaveAmountText(rows.sumOf { it.minor }, "INR", style = Weave.type.caption)
            },
            item = { entry, _ ->
                WeaveListRow(entry.title, value = WeaveFormat.amount(entry.minor, "INR"), onClick = {})
            },
        )
    }
}