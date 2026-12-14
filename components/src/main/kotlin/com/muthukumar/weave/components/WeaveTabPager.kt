package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveHidden
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Tabs over a row of pages that can also be swiped: profile tabs, category tabs, a record's sections. The underline
 * follows the finger — at half a page it is half way — and the row and the pages are one choice, so the tab, the page
 * and [selected] never disagree.
 *
 * The caller owns the page. A tap or a swipe calls [onSelect] once, when the page settles, never for the pages passed
 * on the way, and only by a touch: a change the caller makes itself is silent (no haptic, no callback). A caller that
 * refuses a change — it does not move [selected] — gets the old page back.
 *
 * A tap three pages away does not scroll through the pages between in full: like a native pager it jumps and travels
 * the last screen. Each page keeps its own scroll and its typed text while it is away, under its own value, so a
 * reordered list keeps them with the right page. A page on its way out of view is composed (the swipe must be smooth)
 * but a screen reader cannot reach it.
 *
 * `WeaveTab.enabled` is ignored here: every page of a pager stays reachable by swiping, and a tab that cannot be
 * tapped while its page slides in under the finger would leave a screen reader unable to open that page at all. Use
 * [WeaveTabs] where a tab must be out of reach.
 *
 * @param tabs the tabs, found by value; two equal values are a mistake the caller must not make.
 * @param selected the value of the page that is open; a value that is not in [tabs] marks nothing.
 * @param onSelect called once with the value of the page the pager settled on, for a tap or a swipe.
 * @param tab the label, icon and badge of a value.
 * @param modifier applied to the whole block; the pages take the height it is given.
 * @param scrollable true gives each tab the room its label needs and lets the row scroll sideways.
 * @param page the content of a page; it is composed for the page on screen and its neighbours.
 */
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.2.0",
    keywords = ["tab pager", "swipeable tabs", "pages", "view pager", "sections", "category tabs"],
)
@Composable
public fun <T : Any> WeaveTabPager(
    tabs: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    tab: (T) -> WeaveTab,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    page: @Composable (T) -> Unit,
) {
    val haptics = Weave.haptics
    val motion = Weave.motion
    val scope = rememberCoroutineScope()
    // The page the caller says is open; -1 while `selected` is not one of the tabs, which marks nothing.
    val index = tabs.indexOf(selected)
    val pager = rememberPagerState(initialPage = index.coerceAtLeast(0)) { tabs.size }
    val selectNow = rememberUpdatedState(onSelect)
    val selectedNow = rememberUpdatedState(index)
    val tabsNow = rememberUpdatedState(tabs)
    // How far along the pages the pager is, in page space: the finger leads, so this is the pager's own position.
    val position: () -> Float = { pager.currentPage + pager.currentPageOffsetFraction }

    // A settled page the caller does not have is announced once — after the pages passed on the way, and only for a
    // touch: a change the caller made itself settles on the page it asked for, so there is nothing to say.
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }
            // The page it starts on is not a change.
            .drop(1)
            .collect { settled ->
                if (settled == selectedNow.value || settled !in tabsNow.value.indices) return@collect
                haptics.tick()
                selectNow.value(tabsNow.value[settled])
                // The caller owns the answer: give it the frames it composes in, then follow what it says.
                withFrameNanos { }
                withFrameNanos { }
                val answer = selectedNow.value
                if (answer != settled && answer in tabsNow.value.indices) {
                    pager.animateScrollToPage(answer, animationSpec = motion.gentle())
                }
            }
    }
    // The caller owns the page: when it changes `selected` from outside, the pages go there too.
    LaunchedEffect(pager, index) {
        if (index !in tabs.indices) return@LaunchedEffect
        // A finger in charge is never fought: the pager moves when it lets go.
        snapshotFlow { pager.isScrollInProgress }.first { !it }
        if (pager.settledPage != index) pager.animateScrollToPage(index, animationSpec = motion.gentle())
    }
    Column(modifier) {
        TabStrip(
            tabs = tabs,
            tab = tab,
            selectedIndex = index,
            // The row keeps the page under the finger in view, so a swipe brings its tab in as it arrives.
            focusIndex = pager.currentPage,
            position = position,
            shown = { if (index < 0) 0f else 1f },
            scrollable = scrollable,
            // Every page of a pager is reachable: see the KDoc.
            alwaysEnabled = true,
            onSelectIndex = { i -> scope.launch { pager.animateScrollToPage(i, animationSpec = motion.gentle()) } },
            modifier = Modifier.fillMaxWidth(),
        )
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().weight(1f),
            // A neighbour is composed, so a swipe shows a real page and not a hole.
            beyondViewportPageCount = 1,
            // A page is remembered by its value, so its scroll and typed text stay with it when the tabs are reordered.
            key = { i -> tabs[i] },
        ) { at ->
            val value = tabs[at]
            Box(Modifier.fillMaxSize().weaveHidden(at != pager.currentPage)) { page(value) }
        }
    }
}

@Preview
@Composable
private fun TabPagerPreview() {
    WeavePreview {
        WeaveTabPager(listOf("Overview", "Tasks"), "Overview", {}, tab = { WeaveTab(it) }) { WeaveText(it) }
    }
}