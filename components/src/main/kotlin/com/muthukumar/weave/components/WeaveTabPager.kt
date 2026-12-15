package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Tabs over a row of pages that can also be swiped: profile tabs, category tabs, a record's sections. The underline
 * follows the finger — at half a page it is half way — and the row and the pages are one choice, so the tab, the page
 * and [selected] never disagree.
 *
 * The caller owns the page. A tap or a swipe calls [onSelect] once, when the page settles, never for the pages passed
 * on the way, and only by a touch: a change the caller makes itself is silent (no haptic, no callback). A caller that
 * refuses a change — it does not move [selected] within a moment — gets the old page back.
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
 *   Each value is also the key its page's state is saved under, so it must fit in a `Bundle`: a String, a number, an
 *   enum or a Parcelable. Any other type crashes when the page is first shown.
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
    val motionNow = rememberUpdatedState(Weave.motion)
    val scope = rememberCoroutineScope()
    // The page the caller says is open; -1 while `selected` is not one of the tabs, which marks nothing.
    val index = tabs.indexOf(selected)
    val pager = rememberPagerState(initialPage = index.coerceAtLeast(0)) { tabs.size }
    val selectNow = rememberUpdatedState(onSelect)
    val selectedNow = rememberUpdatedState(index)
    val tabsNow = rememberUpdatedState(tabs)
    // How far along the pages the pager is, in page space: the finger leads, so this is the pager's own position.
    val position: () -> Float = { pager.currentPage + pager.currentPageOffsetFraction }

    // The tab whose tap was felt already, so its page arrives in silence.
    val felt = remember { IntArray(1) { -1 } }

    // One loop decides who moved, and only while the pages are at rest, so a finger is never fought and neither side
    // can be left behind: a page the caller asked for is silent, any other page is the person's choice.
    LaunchedEffect(pager) {
        // A finger may catch the pages on their way; then the next page they rest on is the person's.
        suspend fun go(to: Int) {
            try {
                pager.animateScrollToPage(to, animationSpec = motionNow.value.gentle())
            } catch (_: CancellationException) {
                currentCoroutineContext().ensureActive()
            }
        }
        var rest = pager.settledPage
        var known = selectedNow.value
        // The page the caller was told about and has not taken yet.
        var told = -1
        while (true) {
            snapshotFlow {
                val page = pager.settledPage
                !pager.isScrollInProgress && (page != rest || selectedNow.value != known || (known in tabsNow.value.indices && page != known))
            }.first { it }
            if (selectedNow.value != known) {
                // When the list changes too, the pager finds its page's new place in this frame.
                withFrameNanos { }
                known = selectedNow.value
                val late = known == told
                told = -1
                if (!late && known in tabsNow.value.indices && known != pager.settledPage) go(known)
                if (!late) rest = known.takeIf { it >= 0 } ?: pager.settledPage
                continue
            }
            val page = pager.settledPage
            rest = page
            if (page == known || page !in tabsNow.value.indices) continue
            if (felt[0] != page) haptics.tick()
            felt[0] = -1
            told = page
            selectNow.value(tabsNow.value[page])
            // The caller owns the answer, and may ask a database first. No answer is a no.
            val answered = withTimeoutOrNull(ANSWER_MILLIS) {
                snapshotFlow { selectedNow.value != known || pager.isScrollInProgress }.first { it }
            }
            if (answered == null && known in tabsNow.value.indices) {
                told = -1
                go(known)
            }
        }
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
            onSelectIndex = { i ->
                if (i != pager.targetPage) {
                    haptics.tick()
                    felt[0] = i
                }
                scope.launch { pager.animateScrollToPage(i, animationSpec = motionNow.value.gentle()) }
            },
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

/** How long a caller may take to move `selected` before its silence is a no. Longer than a database write, shorter than a doubt. */
private const val ANSWER_MILLIS = 400L

@Preview
@Composable
private fun TabPagerPreview() {
    WeavePreview {
        WeaveTabPager(listOf("Overview", "Tasks"), "Overview", {}, tab = { WeaveTab(it) }) { WeaveText(it) }
    }
}