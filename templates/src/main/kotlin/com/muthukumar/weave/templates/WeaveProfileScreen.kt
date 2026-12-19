package com.muthukumar.weave.templates

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.verticalScrollAxisRange
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveBanner
import com.muthukumar.weave.components.WeaveDivider
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveErrorState
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSkeletonGroup
import com.muthukumar.weave.components.WeaveSkeletonHeader
import com.muthukumar.weave.components.WeaveSkeletonRow
import com.muthukumar.weave.components.WeaveSkeletonText
import com.muthukumar.weave.components.WeaveTab
import com.muthukumar.weave.components.WeaveTabPager
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.rememberWeaveTabRowMetrics
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHidden
import kotlin.math.roundToInt

/**
 * A profile screen: a top bar with the person's name, a hero header the person's app fills, a pinned tab row over
 * swipeable pages, and Loading, Empty, Error, Content and Offline states.
 *
 * The bar shows [name] only once the header's own heading (a `WeaveHeroHeader`'s title) has scrolled under
 * it, so the name is on screen once. Without such a heading, and without content, the bar always shows it.
 *
 * The header scrolls away with the selected page, then the tab row stays under the top bar and the page scrolls on.
 * One finger movement drives it without a stop: the header collapses first and the rest of the scroll goes to the
 * page; scrolling back reaches the top of the page and then brings the header back. A finger
 * may start on the header or the tabs too; once the header is gone such a movement ends there. A header taller than
 * the window scrolls like the rest. Each tab keeps its own scroll position,
 * and switching tabs leaves the header where it is. Horizontal swipes switch tabs, horizontal content in a page
 * scrolls itself, and the system Back edge gesture is untouched because the template only consumes vertical scroll.
 *
 * [tabs] are found by value; each tab's label, icon and badge come from [tab]. The tab row is the one
 * `WeaveTabPager` brings, pinned under the header because the pager sits under the collapsing header in the same
 * column. What shows in the awkward cases:
 * - `tabs` empty: no tab row and no page is shown; [header] fills the body in a vertical scroll, and [page] is not
 *   called.
 * - one tab: the row shows one tab and its page; swiping cannot move away from it.
 * - [selectedTab] null, or not in [tabs]: no tab is marked and the pager shows its first page; a tap still reports
 *   [onTabSelect].
 * - `tabs` changing while shown: the pager re-finds the selected value's page; a removed selected value marks
 *   nothing and shows the first page; an empty list leaves the header alone. Nothing crashes.
 *
 * Without content (Loading, Empty, Error) the header, tabs and pages are not shown: Loading shimmers over [header]
 * with built-in skeleton shapes and announces "Loading" once; Empty shows "Nothing here yet"; Error shows "Couldn't load this
 * profile" with [onRetry]. Offline keeps [header], the tabs and the pages with a warning banner above them and keeps
 * the page scroll position across Content, Offline, Content. The top bar, its name and Back stay the same node in
 * every status. Safe-drawing horizontal and bottom insets (including the keyboard) are applied once around the body,
 * and the content is capped at `Weave.size.contentMaxWidth` and centred on wide windows while the ground fills the
 * window.
 *
 * @param name the person's name, shown in the top bar once the header's own heading has scrolled under it.
 * @param modifier applied to the screen.
 * @param onBack called by the Back button; null hides the button.
 * @param header the profile's hero, usually a `WeaveHeroHeader` with cover, avatar, stats and actions.
 * @param tabs the tab values, found by equality with [selectedTab].
 * @param selectedTab the open tab; null or a value not in [tabs] marks no tab and shows the first page.
 * @param onTabSelect called with the value of a tab the person tapped or swiped to.
 * @param tab the label, icon and badge of a tab value; by default the value's text.
 * @param status what the screen is doing; drives the body and its states.
 * @param onRetry called by the Retry button in the Error state.
 * @param actions the top bar's actions at the end of the row.
 * @param page the content of one tab; it may hold its own `LazyColumn`.
 */
@WeaveTemplate(
    WeaveTemplateKind.Detail,
    since = "0.2.0",
    keywords = ["profile", "person", "account page", "posts", "likes", "followers", "header", "tabs"],
)
@Composable
public fun <T> WeaveProfileScreen(
    name: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    header: @Composable () -> Unit,
    tabs: List<T> = emptyList(),
    selectedTab: T? = null,
    onTabSelect: (T) -> Unit = {},
    tab: (T) -> WeaveTab = { WeaveTab(it.toString()) },
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    onRetry: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    page: @Composable (T) -> Unit,
) {
    val motion = Weave.motion
    val bodyStatus = if (status == WeaveScreenStatus.Offline) WeaveScreenStatus.Content else status
    val offline = status == WeaveScreenStatus.Offline
    val heroTitle = rememberHeroTitle(inHero = bodyStatus == WeaveScreenStatus.Content)

    WeaveScaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier,
        topBar = {
            WeaveTopBar(name, heroTitle.bar, onBack = onBack, actions = actions, titleAlpha = heroTitle.alpha)
        },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        ) {
            AnimatedContent(
                targetState = bodyStatus,
                modifier = Modifier.fillMaxSize().weaveContentWidth(),
                transitionSpec = { motion.fadeThrough() },
                label = "weave-profile-body",
            ) { shown ->
                Box(Modifier.fillMaxSize().weaveHidden(shown != bodyStatus)) {
                    when (shown) {
                        WeaveScreenStatus.Loading -> ProfileLoading(tabCount = tabs.size)
                        WeaveScreenStatus.Empty -> ProfileMessage {
                            WeaveEmptyState(
                                "Nothing here yet",
                                message = "This profile has nothing to show yet.",
                                icon = Weave.icons.user,
                            )
                        }
                        WeaveScreenStatus.Error -> ProfileMessage {
                            WeaveErrorState(
                                title = "Couldn't load this profile",
                                message = "Check your connection and try again.",
                                onRetry = onRetry,
                            )
                        }
                        WeaveScreenStatus.Content, WeaveScreenStatus.Offline -> ProfileContent(
                            header = { Box(Modifier.fillMaxWidth().then(heroTitle.hero)) { header() } },
                            tabs = tabs,
                            selectedTab = selectedTab,
                            onTabSelect = onTabSelect,
                            tab = tab,
                            page = page,
                            offline = offline,
                        )
                    }
                }
            }
        }
    }
}

/** The loaded profile: the optional banner, the collapsing header, and the pager with its pinned tab row. */
@Composable
private fun <T> ProfileContent(
    header: @Composable () -> Unit,
    tabs: List<T>,
    selectedTab: T?,
    onTabSelect: (T) -> Unit,
    tab: (T) -> WeaveTab,
    page: @Composable (T) -> Unit,
    offline: Boolean,
) {
    if (tabs.isEmpty()) {
        Column(Modifier.fillMaxSize()) {
            ProfileOfflineBanner(offline)
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) { header() }
        }
        return
    }
    val offset = rememberSaveable { mutableFloatStateOf(0f) }
    val headerHeight = remember { mutableIntStateOf(0) }
    val collapse = remember { HeaderCollapse(offset, headerHeight) }
    val scrollable = rememberScrollableState { collapse.by(it) }
    val collapsed by remember {
        derivedStateOf { headerHeight.intValue > 0 && offset.floatValue >= headerHeight.intValue }
    }
    val pageFloor = Weave.size.touchMin * 4
    Column(Modifier.fillMaxSize()) {
        ProfileOfflineBanner(offline)
        Layout(
            contents = listOf(
                { Box(Modifier.fillMaxWidth().weaveHidden(collapsed)) { header() } },
                { ProfileTabPager(tabs, selectedTab, onTabSelect, tab, page) },
            ),
            // The whole body scrolls, so a finger that starts on the header or the tabs moves it as well.
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
                .nestedScroll(collapse)
                .semantics {
                    verticalScrollAxisRange = ScrollAxisRange({ offset.floatValue }, { headerHeight.intValue.toFloat() })
                    scrollBy { _, y -> collapse.by(-y) != 0f }
                }
                .scrollable(scrollable, Orientation.Vertical),
        ) { (headers, pagers), constraints ->
            // The header keeps its own height, also when it is taller than the window.
            val head = headers.first().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
            headerHeight.intValue = head.height
            val shown = head.height - offset.floatValue.roundToInt().coerceIn(0, head.height)
            // The page takes the rest. Under a tall header that could be nothing: then it keeps enough for the tab row
            // and the first lines, and stands partly below the window until the header has scrolled away.
            val room = maxOf(constraints.maxHeight - shown, minOf(constraints.maxHeight, pageFloor.roundToPx()))
            val pager = pagers.first().measure(constraints.copy(minHeight = room, maxHeight = room))
            layout(constraints.maxWidth, constraints.maxHeight) {
                head.placeRelative(0, shown - head.height)
                pager.placeRelative(0, shown)
            }
        }
    }
}

@Composable
private fun ProfileOfflineBanner(offline: Boolean) {
    WeaveVisible(Unit.takeIf { offline }, Modifier.fillMaxWidth()) {
        WeaveBanner(
            message = "You're offline. Showing what was loaded before.",
            modifier = Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2),
            tone = WeaveTone.Warning,
            title = "Offline",
        )
    }
}

/**
 * How far the header has scrolled away, in pixels. Scrolling up takes from the header before the page moves; scrolling
 * down gives it back with what the page leaves over, which the body's own `scrollable` passes to [by].
 */
private class HeaderCollapse(private val offset: MutableFloatState, private val height: MutableIntState) : NestedScrollConnection {
    /** Moves the header by [delta], positive downwards, and returns what it used. */
    fun by(delta: Float): Float {
        val now = offset.floatValue.coerceIn(0f, height.intValue.toFloat())
        val next = (now - delta).coerceIn(0f, height.intValue.toFloat())
        offset.floatValue = next
        return now - next
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0f) Offset(0f, by(available.y)) else Offset.Zero
}

/** Bundle-safe page keys by position: stable while the tab list is unchanged and always valid for the pager. */
@Composable
private fun <T> ProfileTabPager(
    tabs: List<T>,
    selectedTab: T?,
    onTabSelect: (T) -> Unit,
    tab: (T) -> WeaveTab,
    page: @Composable (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keys = remember(tabs) { tabs.indices.map { "slot-" + it } }
    val values = remember(keys, tabs) { keys.zip(tabs).toMap() }
    val selectedKey = remember(keys, tabs, selectedTab) {
        val index = if (selectedTab == null) -1 else tabs.indexOf(selectedTab)
        if (index in keys.indices) keys[index] else ""
    }
    WeaveTabPager(
        tabs = keys,
        selected = selectedKey,
        onSelect = { onTabSelect(values.getValue(it)) },
        tab = { key -> tab(values.getValue(key)) },
        modifier = modifier,
        page = { key -> page(values.getValue(key)) },
    )
}

/** While loading, built-in skeleton shapes follow the profile layout and share one highlight clock. */
@Composable
private fun ProfileLoading(tabCount: Int) {
    Box(
        Modifier
            .fillMaxSize()
            .clearAndSetSemantics { contentDescription = "Loading" }
            .verticalScroll(rememberScrollState()),
    ) {
        WeaveSkeletonGroup(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth()) {
                WeaveSkeletonHeader(
                    cover = true,
                    leading = true,
                    stats = 3,
                    actions = 2,
                    avatarSize = Weave.size.avatarXl,
                    meta = true,
                )
                if (tabCount > 0) {
                    ProfileTabsSkeleton(tabCount)
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
                    ) {
                        WeaveGroup {
                            item { WeaveSkeletonRow(Modifier.testTag("weave-profile-skeleton-row-0"), index = 0) }
                            item { WeaveSkeletonRow(Modifier.testTag("weave-profile-skeleton-row-1"), index = 1) }
                        }
                        WeaveSkeletonText(lines = 3)
                        WeaveGroup {
                            item { WeaveSkeletonRow(Modifier.testTag("weave-profile-skeleton-row-2"), index = 2) }
                            item { WeaveSkeletonRow(Modifier.testTag("weave-profile-skeleton-row-3"), index = 3) }
                        }
                    }
                }
            }
        }
    }
}

/** The tab row's height and divider, taken from the real tab row's shared metrics so the skeleton cannot drift. */
@Composable
private fun ProfileTabsSkeleton(tabCount: Int) {
    val metrics = rememberWeaveTabRowMetrics()
    Box(Modifier.fillMaxWidth().heightIn(min = metrics.minHeight).testTag("weave-profile-tabs-skeleton")) {
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            repeat(tabCount) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    WeaveSkeletonText(Modifier.width(Weave.space.space8), lines = 1)
                }
            }
        }
        WeaveDivider(Modifier.align(Alignment.BottomStart))
    }
}

/** Empty and Error sit in a lazy item so they take their full height and scroll in a short window. */
@Composable
private fun ProfileMessage(content: @Composable () -> Unit) {
    WeaveStatePage(Modifier.fillMaxSize()) { content() }
}

@Preview
@Composable
private fun WeaveProfileScreenPreview() {
    WeavePreview {
        WeaveProfileScreen(
            name = "Ananya Iyer",
            onBack = {},
            header = { WeaveText("Ananya Iyer") },
            tabs = listOf("Posts", "Likes"),
            selectedTab = "Posts",
            onTabSelect = {},
            page = { tab -> WeaveText(tab) },
        )
    }
}
