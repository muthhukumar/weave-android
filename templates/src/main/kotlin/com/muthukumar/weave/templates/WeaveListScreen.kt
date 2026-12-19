package com.muthukumar.weave.templates

import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.WeaveSelectionState
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.WeaveZ
import com.muthukumar.weave.components.WeaveActiveFilter
import com.muthukumar.weave.components.WeaveBanner
import com.muthukumar.weave.components.WeaveDateHeader
import com.muthukumar.weave.components.WeaveErrorState
import com.muthukumar.weave.components.WeaveFab
import com.muthukumar.weave.components.WeaveFilterSummary
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeavePullToRefresh
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSelectionBar
import com.muthukumar.weave.components.WeaveSkeletonGroup
import com.muthukumar.weave.components.WeaveSkeletonRow
import com.muthukumar.weave.components.WeaveSkeletonText
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveTopBarSelection
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.components.weaveLoadState
import com.muthukumar.weave.components.weaveSection
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHidden
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * What the floating action on a [WeaveListScreen] or [WeaveDatedListScreen] is: its icon, its label for screen
 * readers, an optional extended label and the tap action. The template places it at the bottom end, clears the
 * navigation bar and the list's last row, and slides it away while the list scrolls down or a selection is active.
 * While TalkBack is on or the button has keyboard focus, scrolling doesn't slide it away.
 *
 * @param icon a role from `Weave.icons`, usually `add`.
 * @param contentDescription what the action does, read by screen readers.
 * @param text an optional extended label; null keeps the round button.
 * @param onClick called when the action is tapped.
 */
@Immutable
public data class WeaveFabSpec(
    val icon: ImageVector,
    val contentDescription: String,
    val text: String? = null,
    val onClick: () -> Unit,
)

/**
 * A collection screen: a collapsing top bar with search, active filters, pull to refresh, grouped or plain rows,
 * sticky sections, paging, selection mode, empty, error and offline states and a floating action.
 *
 * Use it for any list of things an app shows, searches, filters and pages through; use [WeaveDatedListScreen] when
 * the list is grouped by day. The template puts finished Weave parts together and owns the screen's layout, scroll
 * and state plumbing; the app owns the data, filtering and what one row looks like.
 *
 * **Status.** [status] describes the whole screen: [WeaveScreenStatus.Loading] shows eight skeleton rows under one
 * "Loading" announcement, [WeaveScreenStatus.Empty] shows [empty],
 * [WeaveScreenStatus.Error] shows [WeaveErrorState] for the whole screen even when [items] still holds something,
 * and [WeaveScreenStatus.Offline] keeps the list with a warning [WeaveBanner] when there are items or shows an
 * offline error state with retry when there are none. [WeaveScreenStatus.Content] with no items shows [empty], or
 * [noResults] when a query or filter is active. A failed next page is [loadState], not [status]. Changing status
 * cross-fades and the top bar stays the same node; the list keeps its scroll position across Content, Offline and
 * Content.
 *
 * **Search, filters and empty states.** With [onQueryChange] the top bar carries a [WeaveSearchField]; typing keeps
 * its focus and keyboard while the results change, also when they become empty. Active [filters] show a
 * [WeaveFilterSummary] under the top bar; without [onOpenFilters] its Filters chip is still shown when filters are
 * active but does nothing. [noResults] is shown when the shown list is empty and [query] is not blank or [filters] is
 * not empty; [empty] is shown otherwise. The app filters [items] itself.
 *
 * **Paging.** When the end of the list comes within three rows, [onLoadMore] is called once, only while [status] is
 * Content, the list page is shown and [loadState] is Idle. It is called again only after [loadState] left
 * Idle and came back (a page arrived, or a refresh started an ended list again), never while Loading, Error or End, and
 * once per answer for a list that does not fill the screen. The footer is [weaveLoadState]; its Retry and [onRetry] of that footer call [onLoadMore].
 *
 * **Selection.** The template owns the selection chrome and the rules around it: [WeaveSelectionBar] at the bottom on
 * Compact, where the top bar keeps its title, and [WeaveTopBarSelection] in the top bar of wider windows, the FAB sliding away while selection is active, Back leaving selection before clearing the
 * search before calling [onBack], and keys that disappear from [items] being dropped from [selection]. The app wires
 * each row's gesture and look because [item] receives only the item and whether it is selected: use
 * `checked = if (selection.active) selected else null` (or your own selected look), `onClick = { if (selection.active)
 * selection.toggle(key(item)) }`, and `onLongClick = { if (!selection.active) { selection.enter(); selection.select(key(item)) } }`
 * (or `selection.toggle` when already active). A long press enters selection and selects that row; a tap then toggles.
 *
 * **Sections.** With [section], rows are grouped under sticky headers in the order they arrive; adjacent rows with
 * the same name share a section, and equal names that are not adjacent get separate sections with unique keys.
 * [grouped] puts rows in `weaveGroup` cards; false renders plain rows. [key], [section] and [date] should depend only
 * on the item and stay stable; the grouping work runs once per change of [items].
 *
 * **Insets.** Status bar, navigation bar, keyboard and cutout are applied once; the list scrolls clear of the bars,
 * the FAB and the bottom selection bar, the reading width is capped from Medium on while the background fills the
 * window, and side cutouts inset the list, state pages and FAB.
 *
 * @param title the screen title in the top bar.
 * @param items the rows to show, already filtered and ordered by the app.
 * @param key a stable, unique key for a row; it is also the key in [selection].
 * @param modifier applied to the outer screen.
 * @param status what the whole screen is doing; [WeaveScreenStatus.Error] means the whole screen failed, not one page.
 * @param onRetry called by the error and offline error states' retry button.
 * @param loadState the state of the next page, shown by the paging footer.
 * @param onLoadMore asked once when the end comes near and again after [loadState] cycles through Loading and Idle; also the footer Retry action.
 * @param query the current search text; null means no text. The app filters [items].
 * @param onQueryChange when given, shows the search field in the top bar and calls it with the new text; typing keeps focus.
 * @param filters the active filters shown in the filter summary; the app filters [items].
 * @param onRemoveFilter called when a filter chip is removed.
 * @param onClearFilters called when Clear is tapped in the filter summary.
 * @param onOpenFilters called when the Filters chip or count is tapped; null keeps the summary usable but that control does nothing.
 * @param selection the hoisted selection mode state; null disables selection.
 * @param selectionActions the bulk actions shown in the selection bar on Compact or the top bar on wider windows.
 * @param refreshing true while a pull-to-refresh runs.
 * @param onRefresh when given, wraps the list in pull to refresh and calls it on a pull; null disables pulling. An empty list can be pulled too.
 * @param fab the floating action; null leaves it out.
 * @param onBack when given, shows the back button and is called when Back leaves the screen after selection and search.
 * @param largeTitle true shows the large collapsing title; false keeps the compact bar.
 * @param actions the top bar's icon actions; hidden while the top bar shows a selection (wider windows).
 * @param section groups rows under sticky headers by this name; null shows one flat list.
 * @param grouped true puts rows in grouped cards; false shows plain rows.
 * @param empty the slot shown when loaded and empty without an active query or filter; empty by default.
 * @param noResults the slot shown when a query or filter is active and nothing matches; empty by default.
 * @param skeletonItem an optional custom row shape for the eight loading rows; null draws [WeaveSkeletonRow]s that
 *   match the list's rows and share one highlight clock.
 * @param item one row, given the item and whether it is selected; the app wires the row's look and gestures through [selection].
 */
@WeaveTemplate(
    WeaveTemplateKind.Collection,
    since = "0.2.0",
    keywords = ["list", "collection", "search", "filters", "paging", "selection", "sections", "task list"],
)
@Composable
public fun <T : Any> WeaveListScreen(
    title: String,
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    onRetry: () -> Unit = {},
    loadState: WeaveLoadState = WeaveLoadState.Idle,
    onLoadMore: () -> Unit = {},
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
    largeTitle: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    section: ((T) -> String)? = null,
    grouped: Boolean = true,
    empty: @Composable () -> Unit = {},
    noResults: @Composable () -> Unit = {},
    skeletonItem: (@Composable () -> Unit)? = null,
    item: @Composable LazyItemScope.(item: T, selected: Boolean) -> Unit,
) {
    // Derived, so a list the app changes in place (a SnapshotStateList) is grouped again too.
    val groups by remember(items, section != null) { derivedStateOf { weaveGroupList(items, key, section) } }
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
        largeTitle = largeTitle,
        actions = actions,
        summary = null,
        dayTrailing = null,
        today = null,
        dated = false,
        grouped = grouped,
        empty = empty,
        noResults = noResults,
        skeletonItem = skeletonItem,
        item = item,
    )
}

@Preview
@Composable
private fun WeaveListScreenPreview() {
    WeavePreview {
        WeaveListScreen(
            title = "Tasks",
            items = listOf("Book the dentist", "Pay electricity bill", "Call Amma"),
            key = { it },
            grouped = true,
            fab = WeaveFabSpec(Weave.icons.add, "New task", text = "New task", onClick = {}),
            item = { task, _ -> WeaveListRow(task, onClick = {}) },
        )
    }
}

/** One row of a remembered group: the item and its key, computed once for the list. */
@Immutable
internal data class WeaveListRowData<T : Any>(val item: T, val key: Any)

/** One group of rows, remembered until the items change. */
@Immutable
internal data class WeaveListGroupData<T : Any>(
    val key: String,
    val title: String?,
    val date: LocalDate?,
    val rows: List<WeaveListRowData<T>>,
    val items: List<T>,
)

/** The grouped rows and all row keys of a list, computed once per items change. */
@Immutable
internal data class WeaveListGroupsData<T : Any>(
    val groups: List<WeaveListGroupData<T>>,
    val keys: Set<Any>,
)

/** Groups [items] into contiguous runs by [section], keeping arrival order and giving every run a unique key. */
internal fun <T : Any> weaveGroupList(
    items: List<T>,
    key: (T) -> Any,
    section: ((T) -> String)?,
): WeaveListGroupsData<T> {
    if (items.isEmpty()) return WeaveListGroupsData(emptyList(), emptySet())
    val keys = HashSet<Any>(items.size)
    if (section == null) {
        val rows = ArrayList<WeaveListRowData<T>>(items.size)
        val original = ArrayList<T>(items.size)
        for (item in items) {
            val rowKey = key(item)
            rows += WeaveListRowData(item, rowKey)
            keys += rowKey
            original += item
        }
        return WeaveListGroupsData(
            listOf(WeaveListGroupData("weave-all", null, null, rows, original)),
            keys,
        )
    }
    val groups = ArrayList<WeaveListGroupData<T>>()
    var title: String? = null
    var rows = ArrayList<WeaveListRowData<T>>()
    var original = ArrayList<T>()
    var started = false
    fun flush() {
        if (!started) return
        groups += WeaveListGroupData("weave-rows-${groups.size}", title, null, rows, original)
        started = false
    }
    for (item in items) {
        val name = section(item)
        if (!started || name != title) {
            flush()
            started = true
            title = name
            rows = ArrayList()
            original = ArrayList()
        }
        val rowKey = key(item)
        rows += WeaveListRowData(item, rowKey)
        keys += rowKey
        original += item
    }
    flush()
    return WeaveListGroupsData(groups, keys)
}

/** Groups [items] into contiguous runs by [date], keeping arrival order and giving every run a unique key. */
internal fun <T : Any> weaveDateGroupList(
    items: List<T>,
    key: (T) -> Any,
    date: (T) -> LocalDate,
): WeaveListGroupsData<T> {
    if (items.isEmpty()) return WeaveListGroupsData(emptyList(), emptySet())
    val keys = HashSet<Any>(items.size)
    val groups = ArrayList<WeaveListGroupData<T>>()
    var day: LocalDate? = null
    var rows = ArrayList<WeaveListRowData<T>>()
    var original = ArrayList<T>()
    var started = false
    fun flush() {
        if (!started) return
        groups += WeaveListGroupData("weave-day-${groups.size}", null, day, rows, original)
        started = false
    }
    for (item in items) {
        val itemDate = date(item)
        if (!started || itemDate != day) {
            flush()
            started = true
            day = itemDate
            rows = ArrayList()
            original = ArrayList()
        }
        val rowKey = key(item)
        rows += WeaveListRowData(item, rowKey)
        keys += rowKey
        original += item
    }
    flush()
    return WeaveListGroupsData(groups, keys)
}

/** What the content area is showing right now; status changes cross over this. */
private sealed interface ListPage {
    data object List : ListPage
    data object Loading : ListPage
    data object Error : ListPage
    data object OfflineError : ListPage
    data class Empty(val noResults: Boolean) : ListPage
}

private const val SKELETON_ROWS = 8
private const val PAGE_PREFETCH = 3

@Composable
internal fun <T : Any> WeaveListScreenEngine(
    title: String,
    groups: WeaveListGroupsData<T>,
    modifier: Modifier,
    status: WeaveScreenStatus,
    onRetry: () -> Unit,
    loadState: WeaveLoadState,
    onLoadMore: () -> Unit,
    query: String?,
    onQueryChange: ((String) -> Unit)?,
    filters: List<WeaveActiveFilter>,
    onRemoveFilter: (WeaveActiveFilter) -> Unit,
    onClearFilters: () -> Unit,
    onOpenFilters: (() -> Unit)?,
    selection: WeaveSelectionState<Any>?,
    selectionActions: List<WeaveIconAction>,
    refreshing: Boolean,
    onRefresh: (() -> Unit)?,
    fab: WeaveFabSpec?,
    onBack: (() -> Unit)?,
    largeTitle: Boolean,
    actions: @Composable RowScope.() -> Unit,
    summary: (@Composable () -> Unit)?,
    dayTrailing: (@Composable (LocalDate, List<T>) -> Unit)?,
    today: LocalDate?,
    dated: Boolean,
    grouped: Boolean,
    empty: @Composable () -> Unit,
    noResults: @Composable () -> Unit,
    skeletonItem: (@Composable () -> Unit)?,
    item: @Composable LazyItemScope.(item: T, selected: Boolean) -> Unit,
) {
    val motion = Weave.motion
    val listState = rememberLazyListState()
    val scrollBehavior = rememberWeaveScrollBehavior(
        collapsible = largeTitle,
        hideOnScroll = true,
        atTop = { !listState.canScrollBackward },
    )
    val selectionActive by remember(selection) { derivedStateOf { selection?.active == true } }
    val queryText = query.orEmpty()
    val queryActive = queryText.isNotBlank()
    val filterActive = filters.isNotEmpty()
    val filtering = queryActive || filterActive
    val page: ListPage = when (status) {
        WeaveScreenStatus.Loading -> ListPage.Loading
        WeaveScreenStatus.Error -> ListPage.Error
        WeaveScreenStatus.Offline -> if (groups.groups.isEmpty()) ListPage.OfflineError else ListPage.List
        WeaveScreenStatus.Empty -> ListPage.Empty(noResults = filtering)
        WeaveScreenStatus.Content -> if (groups.groups.isEmpty()) ListPage.Empty(noResults = filtering) else ListPage.List
    }
    val onList = page == ListPage.List
    val banner = status == WeaveScreenStatus.Offline && onList

    val density = LocalDensity.current
    val safeBottom = with(density) { WindowInsets.safeDrawing.getBottom(density).toDp() }
    val navBottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val compact = Weave.window.width == WeaveWidthClass.Compact
    val gutter = if (dated || grouped) Weave.space.screenGutter else Weave.space.space0
    val fabClearance = if (fab != null) {
        Weave.space.space4 + Weave.space.space14 + Weave.space.space4
    } else {
        Weave.space.space2
    }
    val bottomPadding = safeBottom + fabClearance

    // A row deleted or filtered away no longer counts in the selection; when none of the selected rows remain the
    // selection ends, so a bar never lingers with a count of zero.
    LaunchedEffect(groups, selection, status) {
        if (selection != null && selection.selected.isNotEmpty() &&
            status != WeaveScreenStatus.Loading && status != WeaveScreenStatus.Error
        ) {
            var removed = false
            for (key in selection.selected.toList()) {
                if (key !in groups.keys) {
                    selection.deselect(key)
                    removed = true
                }
            }
            if (removed && selection.count == 0) selection.clear()
        }
    }

    // Paging: one call per approach to the end, re-armed when the app comes back to Idle: after a page, or after End or
    // Error when a refresh or a new search starts the list again.
    var pagingArmed by remember { mutableStateOf(loadState == WeaveLoadState.Idle) }
    var seenLoadState by remember { mutableStateOf(loadState) }
    // A page that is there at once can go through Loading between two frames, where nothing sees it: more rows count too.
    var sizeAtCall by remember { mutableIntStateOf(groups.keys.size) }
    val latestSize by rememberUpdatedState(groups.keys.size)
    LaunchedEffect(loadState, groups.keys.size) {
        val previous = seenLoadState
        if (loadState != WeaveLoadState.Idle) {
            pagingArmed = false
        } else if (previous != WeaveLoadState.Idle || groups.keys.size > sizeAtCall) {
            pagingArmed = true
        }
        seenLoadState = loadState
    }
    val latestLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, onList, status, pagingArmed) {
        if (!onList || status != WeaveScreenStatus.Content || !pagingArmed) {
            return@LaunchedEffect
        }
        snapshotFlow { listState.nearEnd() }.distinctUntilChanged().collect { near ->
            if (near && pagingArmed) {
                pagingArmed = false
                sizeAtCall = latestSize
                latestLoadMore()
            }
        }
    }

    ListBackChrome(selection, query, onQueryChange, onBack)

    WeaveScaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier,
        topBar = {
            ListTopBar(
                title = title,
                largeTitle = largeTitle,
                onBack = onBack,
                actions = actions,
                query = queryText,
                onQueryChange = onQueryChange,
                scrollBehavior = scrollBehavior,
                selection = selection,
                selectionActions = selectionActions,
                compact = compact,
            )
        },
        bottomBar = {
            if (selection != null && compact) {
                SelectionBottomBar(selection = selection, actions = selectionActions)
            }
        },
        floatingAction = {
            if (fab != null) {
                ScreenFab(
                    fab = fab,
                    scrollBehavior = scrollBehavior,
                    listState = listState,
                    selection = selection,
                    onListPage = onList,
                    navBottom = navBottom,
                )
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            FilterSummaryChrome(
                filters = filters,
                onRemoveFilter = onRemoveFilter,
                onClearFilters = onClearFilters,
                onOpenFilters = onOpenFilters,
            )
            OfflineBannerChrome(show = banner, refreshable = onRefresh != null)
            AnimatedContent(
                targetState = page,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                transitionSpec = { motion.crossDissolve() },
                label = "weave-list-page",
            ) { shown ->
                Box(
                    modifier = Modifier.fillMaxSize().weaveHidden(shown != page),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when (shown) {
                        ListPage.List -> ListPageContent(
                            groups = groups,
                            listState = listState,
                            scrollBehavior = scrollBehavior,
                            refreshing = refreshing,
                            onRefresh = onRefresh,
                            dated = dated,
                            today = today,
                            dayTrailing = dayTrailing,
                            summary = summary,
                            grouped = grouped,
                            selection = selection,
                            loadState = loadState,
                            onLoadMore = onLoadMore,
                            item = item,
                            modifier = Modifier.fillMaxHeight().weaveContentWidth(),
                            horizontalGutter = gutter,
                            bottomPadding = bottomPadding,
                        )
                        ListPage.Loading -> LoadingPage(
                            skeletonItem = skeletonItem,
                            grouped = grouped,
                            dated = dated,
                            modifier = Modifier.fillMaxHeight().weaveContentWidth(),
                            horizontalGutter = gutter,
                            bottomPadding = bottomPadding,
                        )
                        ListPage.Error -> StatePage(
                            modifier = Modifier.fillMaxHeight().weaveContentWidth(),
                            safeBottom = safeBottom,
                            fabClearance = fabClearance,
                        ) {
                            ErrorPageContent(onRetry = onRetry)
                        }
                        ListPage.OfflineError -> StatePage(
                            modifier = Modifier.fillMaxHeight().weaveContentWidth(),
                            safeBottom = safeBottom,
                            fabClearance = fabClearance,
                        ) {
                            OfflineErrorContent(onRetry = onRetry)
                        }
                        is ListPage.Empty -> Refreshable(
                            refreshing = refreshing,
                            onRefresh = onRefresh,
                            modifier = Modifier.fillMaxHeight().weaveContentWidth(),
                        ) {
                            StatePage(
                                modifier = Modifier.fillMaxSize(),
                                safeBottom = safeBottom,
                                fabClearance = fabClearance,
                            ) {
                                if (shown.noResults) {
                                    noResults()
                                } else {
                                    empty()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The top bar with the search row and the selection mode; reads the selection count here, not in the list. */
@Composable
private fun ListTopBar(
    title: String,
    largeTitle: Boolean,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    query: String,
    onQueryChange: ((String) -> Unit)?,
    scrollBehavior: WeaveScrollBehavior,
    selection: WeaveSelectionState<Any>?,
    selectionActions: List<WeaveIconAction>,
    compact: Boolean,
) {
    // On Compact the bottom bar says the count and holds the actions; saying it here too would be said twice.
    val barSelection = if (selection != null && selection.active && !compact) {
        WeaveTopBarSelection(
            count = selection.count,
            onClear = { selection.clear() },
            actions = selectionActions,
        )
    } else {
        null
    }
    WeaveTopBar(
        title = title,
        onBack = onBack,
        largeTitle = largeTitle,
        actions = actions,
        search = if (onQueryChange != null) {
            {
                WeaveSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                )
            }
        } else {
            null
        },
        scrollBehavior = scrollBehavior,
        selection = barSelection,
    )
}

/**
 * The bottom selection bar on Compact; it swaps with the empty slot through a fade-through, so the bar and the
 * navigation chrome it stands in for never show readable over each other, and it ignores taps while leaving.
 */
@Composable
private fun SelectionBottomBar(
    selection: WeaveSelectionState<Any>,
    actions: List<WeaveIconAction>,
) {
    val motion = Weave.motion
    AnimatedContent(
        targetState = selection.active,
        transitionSpec = { motion.fadeThrough() },
        modifier = Modifier.fillMaxWidth(),
        label = "weave-list-selection-bar-swap",
    ) { active ->
        if (active) {
            // While this old copy leaves, the live selection is already empty: keep the count at zero so the bar
            // only draws its last count and its actions and close button do nothing.
            val live = selection.active
            WeaveSelectionBar(
                count = if (live) selection.count else 0,
                onClear = { if (live) selection.clear() },
                actions = actions,
            )
        } else {
            Box(Modifier.fillMaxWidth())
        }
    }
}

/** The active filters under the top bar; [WeaveFilterSummary] itself takes no room when there are none. */
@Composable
private fun FilterSummaryChrome(
    filters: List<WeaveActiveFilter>,
    onRemoveFilter: (WeaveActiveFilter) -> Unit,
    onClearFilters: () -> Unit,
    onOpenFilters: (() -> Unit)?,
) {
    WeaveFilterSummary(
        filters = filters,
        onRemove = onRemoveFilter,
        onClearAll = onClearFilters,
        onOpenFilters = { onOpenFilters?.invoke() },
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .weaveContentWidth(),
    )
}

/** The offline warning above the saved list. */
@Composable
private fun OfflineBannerChrome(
    show: Boolean,
    refreshable: Boolean,
) {
    WeaveVisible(if (show) true else null) {
        OfflineBanner(
            refreshable = refreshable,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .weaveContentWidth()
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space1),
        )
    }
}

@Composable
private fun OfflineBanner(
    refreshable: Boolean,
    modifier: Modifier = Modifier,
    title: String = "You're offline",
    saved: String = "Showing saved items.",
    hint: String = "Pull to refresh when you're back online.",
) {
    WeaveBanner(
        message = if (refreshable) "$saved $hint" else saved,
        modifier = modifier,
        tone = WeaveTone.Warning,
        title = title,
    )
}

/** The floating action, sliding away on scroll, at the list's ends, while selecting. */
@Composable
private fun ScreenFab(
    fab: WeaveFabSpec,
    scrollBehavior: WeaveScrollBehavior,
    listState: LazyListState,
    selection: WeaveSelectionState<Any>?,
    onListPage: Boolean,
    navBottom: Dp,
) {
    val motion = Weave.motion
    val selectionActive by remember(selection) { derivedStateOf { selection?.active == true } }
    val atEnd by remember(listState) { derivedStateOf { !listState.canScrollForward } }
    val screenReader = rememberTouchExploration()
    var focused by remember { mutableStateOf(false) }
    val selectionHide = animateFloatAsState(
        targetValue = if (selectionActive) 1f else 0f,
        animationSpec = motion.gentle(),
        label = "weave-fab-selection",
    )
    val endReveal = animateFloatAsState(
        targetValue = if (!onListPage || atEnd || screenReader || focused) 1f else 0f,
        animationSpec = motion.gentle(),
        label = "weave-fab-end",
    )
    val density = LocalDensity.current
    val gapPx = with(density) { Weave.space.space4.toPx() }
    val navPx = with(density) { navBottom.toPx() }
    WeaveFab(
        icon = fab.icon,
        contentDescription = fab.contentDescription,
        onClick = fab.onClick,
        modifier = Modifier
            .onFocusChanged { focused = it.hasFocus }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val travel = placeable.height + gapPx + navPx
                layout(placeable.width, placeable.height) {
                    val scrollHidden = scrollBehavior.hiddenFraction
                    val hidden = maxOf(
                        selectionHide.value,
                        scrollHidden * (1f - endReveal.value),
                    ).coerceIn(0f, 1f)
                    placeable.placeRelative(0, (hidden * travel).roundToInt())
                }
            },
        text = fab.text,
    )
}

/** True while TalkBack explores by touch. A button outside the screen doesn't exist for it, so nothing may slide away. */
@Composable
private fun rememberTouchExploration(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var on by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

/** The list itself: pull to refresh, lazy rows, sticky section or date headers, summary and the paging footer. */
@Composable
private fun <T : Any> ListPageContent(
    groups: WeaveListGroupsData<T>,
    listState: LazyListState,
    scrollBehavior: WeaveScrollBehavior,
    refreshing: Boolean,
    onRefresh: (() -> Unit)?,
    dated: Boolean,
    today: LocalDate?,
    dayTrailing: (@Composable (LocalDate, List<T>) -> Unit)?,
    summary: (@Composable () -> Unit)?,
    grouped: Boolean,
    selection: WeaveSelectionState<Any>?,
    loadState: WeaveLoadState,
    onLoadMore: () -> Unit,
    item: @Composable LazyItemScope.(item: T, selected: Boolean) -> Unit,
    modifier: Modifier,
    horizontalGutter: Dp,
    bottomPadding: Dp,
) {
    val contentPadding = PaddingValues(
        start = horizontalGutter,
        end = horizontalGutter,
        top = Weave.space.space2,
        bottom = bottomPadding,
    )
    val firstHeaderTop = Weave.space.space0
    val laterHeaderTop = Weave.space.space5
    val list: @Composable () -> Unit = {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = contentPadding,
        ) {
            if (dated) {
                summary?.let { slot ->
                    item(key = "weave-list-summary", contentType = "summary") {
                        Box(Modifier.padding(bottom = Weave.space.sectionGap)) { slot() }
                    }
                }
                groups.groups.forEach { group ->
                    val date = group.date
                    if (date != null) {
                        stickyHeader(
                            key = "weave-date-header-${group.key}",
                            contentType = "date-header",
                        ) {
                            WeaveSurface(
                                Modifier.fillMaxWidth().zIndex(WeaveZ.sticky),
                                ground = Weave.colors.background,
                            ) {
                                WeaveDateHeader(
                                    date = date,
                                    today = today ?: LocalDate.now(),
                                    trailing = dayTrailing?.let { slot -> { slot(date, group.items) } },
                                )
                            }
                        }
                    }
                    weaveGroup(
                        key = group.key,
                        items = group.rows,
                        itemKey = { it.key },
                    ) { row ->
                        val selected = selection?.isSelected(row.key) == true
                        item(row.item, selected)
                    }
                }
            } else if (groups.groups.any { it.title != null }) {
                groups.groups.forEachIndexed { index, group ->
                    weaveSection(
                        key = "weave-section-${group.key}",
                        title = group.title.orEmpty(),
                        sticky = true,
                        topSpace = if (index == 0) firstHeaderTop else laterHeaderTop,
                    ) {
                        if (grouped) {
                            weaveGroup(
                                key = group.key,
                                items = group.rows,
                                itemKey = { it.key },
                            ) { row ->
                                val selected = selection?.isSelected(row.key) == true
                                item(row.item, selected)
                            }
                        } else {
                            items(
                                items = group.rows,
                                key = { "${group.key}\u0000${it.key}" },
                                contentType = { "row" },
                            ) { row ->
                                val selected = selection?.isSelected(row.key) == true
                                item(row.item, selected)
                            }
                        }
                    }
                }
            } else {
                val group = groups.groups.firstOrNull()
                if (group != null) {
                    if (grouped) {
                        weaveGroup(
                            key = group.key,
                            items = group.rows,
                            itemKey = { it.key },
                        ) { row ->
                            val selected = selection?.isSelected(row.key) == true
                            item(row.item, selected)
                        }
                    } else {
                        items(
                            items = group.rows,
                            key = { "${group.key}\u0000${it.key}" },
                            contentType = { "row" },
                        ) { row ->
                            val selected = selection?.isSelected(row.key) == true
                            item(row.item, selected)
                        }
                    }
                }
            }
            weaveLoadState(
                state = loadState,
                onRetry = onLoadMore,
                key = "weave-list-load-state",
            )
        }
    }
    Refreshable(refreshing, onRefresh, modifier, list)
}

/** [content] in a pull to refresh when the app can refresh, plain otherwise. */
@Composable
private fun Refreshable(refreshing: Boolean, onRefresh: (() -> Unit)?, modifier: Modifier, content: @Composable () -> Unit) {
    if (onRefresh != null) {
        WeavePullToRefresh(refreshing = refreshing, onRefresh = onRefresh, modifier = modifier) { content() }
    } else {
        Box(modifier) { content() }
    }
}

/** The eight loading rows under one "Loading" announcement. */
@Composable
private fun LoadingPage(
    skeletonItem: (@Composable () -> Unit)?,
    grouped: Boolean,
    dated: Boolean = false,
    modifier: Modifier,
    horizontalGutter: Dp,
    bottomPadding: Dp,
    loadingLabel: String = "Loading",
) {
    Box(modifier.clearAndSetSemantics { contentDescription = loadingLabel }) {
        Box(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = horizontalGutter,
                    end = horizontalGutter,
                    top = Weave.space.space2,
                    bottom = bottomPadding,
                ),
        ) {
            WeaveSkeletonGroup {
                Column(Modifier.fillMaxWidth()) {
                    if (dated) {
                        WeaveSkeletonText(
                            Modifier.fillMaxWidth(0.32f).padding(vertical = Weave.space.space2),
                            lines = 1,
                        )
                    }
                    if (grouped) {
                        WeaveGroup {
                            repeat(SKELETON_ROWS) { index ->
                                item(index) {
                                    if (skeletonItem != null) {
                                        skeletonItem()
                                    } else {
                                        WeaveSkeletonRow(Modifier.testTag("weave-list-skeleton-row-$index"), index = index)
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.rowGap)) {
                            repeat(SKELETON_ROWS) { index ->
                                if (skeletonItem != null) {
                                    skeletonItem()
                                } else {
                                    WeaveSkeletonRow(Modifier.testTag("weave-list-skeleton-row-$index"), index = index)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A full-page state that scrolls in a short window and centres in a tall one. */
@Composable
private fun StatePage(
    modifier: Modifier,
    safeBottom: Dp,
    fabClearance: Dp,
    content: @Composable () -> Unit,
) {
    WeaveStatePage(
        modifier = modifier,
        contentPadding = PaddingValues(
            top = Weave.space.space2,
            bottom = safeBottom + fabClearance + Weave.space.space2,
        ),
    ) { content() }
}

@Composable
private fun ErrorPageContent(
    onRetry: () -> Unit,
    title: String = "Couldn't load",
    message: String = "Check your connection and try again.",
) {
    WeaveErrorState(
        title = title,
        message = message,
        onRetry = onRetry,
    )
}

@Composable
private fun OfflineErrorContent(
    onRetry: () -> Unit,
    title: String = "You're offline",
    message: String = "Connect to the internet and try again.",
) {
    WeaveErrorState(
        title = title,
        message = message,
        onRetry = onRetry,
        icon = Weave.icons.cloudOff,
        tone = WeaveTone.Warning,
    )
}

/** Back leaves selection (handled by the bars), then clears the search, then calls [onBack]. */
@Composable
private fun ListBackChrome(
    selection: WeaveSelectionState<Any>?,
    query: String?,
    onQueryChange: ((String) -> Unit)?,
    onBack: (() -> Unit)?,
) {
    val selectionActive by remember(selection) { derivedStateOf { selection?.active == true } }
    val searchActive = !query.isNullOrBlank() && onQueryChange != null
    val enabled = !selectionActive && (searchActive || onBack != null)
    val latestQueryChange by rememberUpdatedState(onQueryChange)
    val latestBack by rememberUpdatedState(onBack)
    BackHandler(enabled) {
        if (searchActive) latestQueryChange?.invoke("") else latestBack?.invoke()
    }
}

/** True when the last visible row is within [PAGE_PREFETCH] rows of the end. */
private fun LazyListState.nearEnd(): Boolean {
    val info = layoutInfo
    if (info.totalItemsCount == 0) return false
    val last = info.visibleItemsInfo.lastOrNull()?.index ?: return false
    return last >= info.totalItemsCount - PAGE_PREFETCH
}