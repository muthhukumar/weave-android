package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The carousel and its page dots, with the cards peeking and the dots following the finger. */
@RunWith(RobolectricTestRunner::class)
class WeaveCarouselTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun carousel() = compose.weaveSnapshot("WeaveCarousel", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        val state = rememberPagerState(initialPage = 1) { 3 }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveCarousel(state) { WeaveCard { WeaveText("Card " + (it + 1), style = Weave.type.title) } }
            WeavePageDots(state, Modifier.fillMaxWidth())
        }
    }

    private fun dotGroups(map: PixelMap, background: Color): List<IntRange> {
        val y = map.height / 2
        val xs = (0 until map.width).filter { x ->
            val c = map[x, y]
            abs(c.red - background.red) + abs(c.green - background.green) + abs(c.blue - background.blue) > 0.06f
        }
        val groups = mutableListOf<IntRange>()
        var start = -1
        var prev = -1
        for (x in xs) {
            if (start < 0) start = x else if (x > prev + 1) { groups += start..prev; start = x }
            prev = x
        }
        if (start >= 0) groups += start..prev
        return groups
    }

    @Test
    fun dotsAreCentredAndTheActiveWidthFollowsTheFingerContinuously() {
        var background = Color.Unspecified
        lateinit var pager: androidx.compose.foundation.pager.PagerState
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                background = Weave.colors.background
                pager = rememberPagerState(initialPage = 0) { 3 }
                Box(Modifier.fillMaxSize().background(background)) {
                    Column {
                        WeaveCarousel(pager, Modifier.testTag("carousel")) { WeaveCard { WeaveText("Card " + (it + 1)) } }
                        WeavePageDots(pager, Modifier.testTag("dots").fillMaxWidth())
                    }
                }
            }
        }
        compose.waitForIdle()
        val rest = compose.onNodeWithTag("dots").captureToImage().toPixelMap()
        val restGroups = dotGroups(rest, background)
        assertEquals("three dots", 3, restGroups.size)
        val leftMargin = restGroups.first().first
        val rightMargin = rest.width - 1 - restGroups.last().last
        assertTrue("the dots are centred: left margin " + leftMargin + ", right margin " + rightMargin, abs(leftMargin - rightMargin) <= 2)
        assertTrue("the dots do not start at the left edge", leftMargin > 20)

        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("carousel").performTouchInput {
            down(center)
            moveTo(Offset(center.x - width * 0.30f, center.y), delayMillis = 16)
        }
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        val partly = compose.onNodeWithTag("dots").captureToImage().toPixelMap()
        val partlyGroups = dotGroups(partly, background)
        assertEquals("still three dots while dragging: " + partlyGroups, 3, partlyGroups.size)
        val restActive = restGroups[0].last - restGroups[0].first + 1
        val partlyActive = partlyGroups[0].last - partlyGroups[0].first + 1
        val partlyNext = partlyGroups[1].last - partlyGroups[1].first + 1
        val restNext = restGroups[1].last - restGroups[1].first + 1
        assertTrue("the active dot narrows with the finger: " + restActive + " -> " + partlyActive, partlyActive < restActive)
        assertTrue("the next dot widens with the same finger: " + restNext + " -> " + partlyNext, partlyNext > restNext)
        assertTrue("the row stays centred while dragging", abs(partlyGroups.first().first - (partly.width - 1 - partlyGroups.last().last)) <= 2)

        compose.onNodeWithTag("carousel").performTouchInput { moveTo(Offset(center.x - width * 0.55f, center.y), delayMillis = 16) }
        compose.mainClock.advanceTimeBy(50)
        compose.mainClock.advanceTimeByFrame()
        val further = dotGroups(compose.onNodeWithTag("dots").captureToImage().toPixelMap(), background)
        val furtherActive = further[0].last - further[0].first + 1
        val furtherNext = further[1].last - further[1].first + 1
        assertTrue("continuing the drag keeps changing the widths continuously", furtherActive < partlyActive && furtherNext > partlyNext)
        compose.onNodeWithTag("carousel").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun theNextCardIsVisiblyCutOffAtTheRightEdge() {
        compose.setWeaveContent(reduceMotion = true) {
            val state = rememberPagerState(initialPage = 0) { 3 }
            Column {
                WeaveCarousel(state) { WeaveCard { WeaveText("Card " + (it + 1), style = Weave.type.title) } }
                WeavePageDots(state)
            }
        }
        compose.waitForIdle()
        val root = compose.onRoot().fetchSemanticsNode()
        val current = compose.onNodeWithText("Card 1").fetchSemanticsNode()
        val next = compose.onNodeWithText("Card 2").fetchSemanticsNode()
        val right = root.size.width.toFloat()
        val cur = current.boundsInRoot
        val nxt = next.boundsInRoot
        val dbg = "rootSize=" + root.size + " current=$cur next=$nxt nextSize=" + next.size
        assertTrue("the current card is fully in view: " + dbg, cur.left >= 0f && cur.right <= right)
        assertTrue("the next card has started inside the window: " + dbg, nxt.left < right)
        assertTrue("the next card runs off the right edge so its cut is visible: " + dbg, nxt.left + next.size.width > right + 1f)
        assertTrue("the peek is wide enough to see: " + dbg, right - nxt.left > 1f)
    }

    @Test
    fun dotsMirrorInRightToLeftLayout() {
        var rtl by mutableStateOf(false)
        var background = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                background = Weave.colors.background
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    Box(Modifier.fillMaxSize().background(background)) {
                        WeavePageDots(count = 3, current = 0, modifier = Modifier.testTag("dots").fillMaxWidth())
                    }
                }
            }
        }
        compose.waitForIdle()
        val ltr = compose.onNodeWithTag("dots").captureToImage().toPixelMap()
        val ltrWide = dotGroups(ltr, background).maxBy { it.last - it.first }
        val ltrCentre = (ltrWide.first + ltrWide.last) / 2f
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val rtlMap = compose.onNodeWithTag("dots").captureToImage().toPixelMap()
        val rtlWide = dotGroups(rtlMap, background).maxBy { it.last - it.first }
        val rtlCentre = (rtlWide.first + rtlWide.last) / 2f
        assertTrue("the active first dot is left of centre in LTR: " + ltrCentre, ltrCentre < ltr.width / 2f)
        assertTrue("the active first dot is right of centre in RTL: " + rtlCentre, rtlCentre > rtlMap.width / 2f)
        assertEquals("the dots mirror across the centre", rtlMap.width - 1 - ltrCentre, rtlCentre, 2f)
    }

    @Test
    fun pageDotsWrapTheirContentByDefaultAndCentreWhenGivenFullWidth() {
        var background = Color.Unspecified
        var expectedDp = 0f
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                background = Weave.colors.background
                expectedDp = (Weave.space.space2 * 3 + (Weave.space.space5 - Weave.space.space2) + Weave.space.space1 * 2).value
                Box(Modifier.fillMaxSize().background(background)) {
                    Column {
                        Row(Modifier.fillMaxWidth()) {
                            WeavePageDots(count = 3, current = 0, modifier = Modifier.testTag("inline"))
                            Box(Modifier.size(Weave.space.space6).testTag("after"))
                        }
                        WeavePageDots(count = 3, current = 0, modifier = Modifier.testTag("wide").fillMaxWidth())
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("inline").fetchSemanticsNode().layoutInfo.density.density
        val inline = compose.onNodeWithTag("inline").fetchSemanticsNode().boundsInRoot
        val expected = expectedDp * density
        assertEquals("by default the dots take only the room they need", expected, inline.width, 1.5f)
        assertTrue("a sibling can sit right beside them: " + compose.onNodeWithTag("after").fetchSemanticsNode().boundsInRoot, compose.onNodeWithTag("after").fetchSemanticsNode().boundsInRoot.width > 10f)
        val wide = compose.onNodeWithTag("wide").captureToImage().toPixelMap()
        val groups = dotGroups(wide, background)
        assertEquals("three dots fill the wider row", 3, groups.size)
        val leftMargin = groups.first().first
        val rightMargin = wide.width - 1 - groups.last().last
        assertTrue("the dots are centred in the full width: left " + leftMargin + " right " + rightMargin, abs(leftMargin - rightMargin) <= 2)
    }

    @Test
    fun theTwoArgumentDotsStillRenderAndAnimateToTheNewPage() {
        var current by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeavePageDots(count = 3, current = current, modifier = Modifier.testTag("dots").fillMaxWidth())
            }
        }
        compose.waitForIdle()
        val before = dotGroups(compose.onNodeWithTag("dots").captureToImage().toPixelMap(), Color(0xFFF5F5F5))
        assertEquals(3, before.size)
        current = 2
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(600)
        val after = dotGroups(compose.onNodeWithTag("dots").captureToImage().toPixelMap(), Color(0xFFF5F5F5))
        val restWidth = before[1].last - before[1].first + 1
        val activeWidth = before[0].last - before[0].first + 1
        val movedWidth = after[2].last - after[2].first + 1
        val firstWidth = after[0].last - after[0].first + 1
        assertTrue("the new current dot is the wide pill: " + after, movedWidth > firstWidth + 4)
        assertTrue("the old current dot returns to rest: " + restWidth + " vs " + firstWidth, abs(restWidth - firstWidth) <= 2)
        assertTrue("the new current dot takes the active width: " + activeWidth + " vs " + movedWidth, abs(activeWidth - movedWidth) <= 2)
    }
}
