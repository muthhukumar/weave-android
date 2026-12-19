package com.muthukumar.weave.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** State pages in the templates: at 40% of a tall window's free height, and scrollable to their last action in a short window at double text. */
@RunWith(RobolectricTestRunner::class)
class WeaveStatePageTest {
    @get:Rule val compose = createComposeRule()

    private enum class Screen(val title: String, val topPad: Boolean) {
        List("Couldn't load", true),
        DatedList("Couldn't load", true),
        Search("Couldn't load", true),
        Detail("Couldn't load this page", false),
        Profile("Couldn't load this profile", false),
    }

    @Composable
    private fun ErrorScreen(screen: Screen, onRetry: () -> Unit, modifier: Modifier) {
        when (screen) {
            Screen.List -> WeaveListScreen<String>(
                title = "Tasks",
                items = emptyList(),
                key = { it },
                modifier = modifier,
                status = WeaveScreenStatus.Error,
                onRetry = onRetry,
                item = { _, _ -> },
            )
            Screen.DatedList -> WeaveDatedListScreen<String>(
                title = "Spending",
                items = emptyList(),
                key = { it },
                date = { LocalDate.of(2026, 1, 1) },
                modifier = modifier,
                status = WeaveScreenStatus.Error,
                onRetry = onRetry,
                item = { _, _ -> },
            )
            Screen.Search -> WeaveSearchScreen<String, String>(
                query = "task",
                onQueryChange = {},
                onSearch = {},
                modifier = modifier,
                results = listOf("one"),
                status = WeaveScreenStatus.Error,
                onRetry = onRetry,
                result = {},
            )
            Screen.Detail -> WeaveDetailScreen(
                title = "Project",
                modifier = modifier,
                status = WeaveScreenStatus.Error,
                onRetry = onRetry,
                content = {},
            )
            Screen.Profile -> WeaveProfileScreen<String>(
                name = "Ananya Iyer",
                modifier = modifier,
                header = {},
                status = WeaveScreenStatus.Error,
                onRetry = onRetry,
                page = {},
            )
        }
    }

    private fun scrollAncestor(node: SemanticsNode): SemanticsNode {
        var current: SemanticsNode? = node
        while (current != null && !current.config.contains(SemanticsProperties.VerticalScrollAxisRange)) current = current.parent
        return requireNotNull(current) { "no scrollable ancestor for ${node.config}" }
    }

    private fun assertFortyPercent(screen: Screen) {
        var contentTop = 0.dp
        var statePadDp = 0.dp
        var leadingDp = 0.dp
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                contentTop = if (screen.topPad) Weave.space.space2 else 0.dp
                statePadDp = Weave.space.space8
                leadingDp = Weave.space.space14 + Weave.space.space2
                Box(Modifier.width(360.dp).height(600.dp).background(Weave.colors.background).testTag("window")) {
                    ErrorScreen(screen, {}, Modifier.fillMaxSize())
                }
            }
        }
        compose.waitForIdle()
        val titleNode = compose.onNodeWithText(screen.title, useUnmergedTree = true).fetchSemanticsNode()
        val title = titleNode.boundsInRoot
        val action = compose.onNodeWithText("Try again").fetchSemanticsNode().boundsInRoot
        val viewport = scrollAncestor(titleNode).boundsInRoot
        val density = titleNode.layoutInfo.density.density
        val px = { dp: Float -> dp * density }
        val topPad = px(contentTop.value)
        val bottomPad = topPad
        val statePad = px(statePadDp.value)
        val leading = px(leadingDp.value)
        val blockTop = title.top - leading
        val blockBottom = action.bottom
        val innerTop = viewport.top + topPad + statePad
        val innerHeight = viewport.height - topPad - bottomPad - 2 * statePad
        val blockHeight = blockBottom - blockTop
        val free = innerHeight - blockHeight
        assertTrue("the block is shorter than the window: $blockHeight of $innerHeight in $viewport", free > 0f)
        val share = (blockTop - innerTop) / free
        assertTrue("${screen.name}: the free space above the block is ${share * 100}% of the free height, not about 40% (block $blockTop..$blockBottom in $viewport)", share in 0.34f..0.46f)
    }

    private fun assertScrollsToLastButton(screen: Screen) {
        var retries = 0
        var touchMin = 0.dp
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    touchMin = Weave.size.touchMin
                    Box(Modifier.width(320.dp).height(400.dp).background(Weave.colors.background).testTag("window")) {
                        ErrorScreen(screen, { retries++ }, Modifier.fillMaxSize())
                    }
                }
            }
        }
        compose.waitForIdle()
        val initial = compose.onNodeWithText(screen.title, useUnmergedTree = true).fetchSemanticsNode()
        val viewport = scrollAncestor(initial).boundsInRoot
        val action = compose.onNodeWithText("Try again")
        action.performScrollTo()
        compose.waitForIdle()
        val node = action.fetchSemanticsNode()
        val bounds = node.boundsInRoot
        val minButton = with(node.layoutInfo.density) { touchMin.toPx() }
        assertTrue(
            "${screen.name}: the last button keeps its full touch height: ${bounds.height}dp < ${minButton}px high at ${node.layoutInfo.density.density}x",
            bounds.height >= minButton - 0.5f,
        )
        assertTrue(
            "${screen.name}: the last button scrolls into the state viewport: $bounds in $viewport",
            bounds.top >= viewport.top - 1f && bounds.bottom <= viewport.bottom + 1f,
        )
        action.performClick()
        compose.waitForIdle()
        assertEquals("${screen.name}: the scrolled-to button is tappable", 1, retries)
    }

    @Test fun listStateSitsAtFortyPercentInATallWindow() = assertFortyPercent(Screen.List)
    @Test fun datedListStateSitsAtFortyPercentInATallWindow() = assertFortyPercent(Screen.DatedList)
    @Test fun searchStateSitsAtFortyPercentInATallWindow() = assertFortyPercent(Screen.Search)
    @Test fun detailStateSitsAtFortyPercentInATallWindow() = assertFortyPercent(Screen.Detail)
    @Test fun profileStateSitsAtFortyPercentInATallWindow() = assertFortyPercent(Screen.Profile)

    @Test fun listStateScrollsToLastButtonInAShortWindowAtDoubleText() = assertScrollsToLastButton(Screen.List)
    @Test fun datedListStateScrollsToLastButtonInAShortWindowAtDoubleText() = assertScrollsToLastButton(Screen.DatedList)
    @Test fun searchStateScrollsToLastButtonInAShortWindowAtDoubleText() = assertScrollsToLastButton(Screen.Search)
    @Test fun detailStateScrollsToLastButtonInAShortWindowAtDoubleText() = assertScrollsToLastButton(Screen.Detail)
    @Test fun profileStateScrollsToLastButtonInAShortWindowAtDoubleText() = assertScrollsToLastButton(Screen.Profile)
}
