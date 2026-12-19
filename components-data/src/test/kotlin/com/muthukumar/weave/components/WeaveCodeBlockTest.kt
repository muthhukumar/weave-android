package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.WeaveMode
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveCodeBlock: compact form, animated copy, horizontal fade and snapshots. */
@RunWith(RobolectricTestRunner::class)
class WeaveCodeBlockTest {
    @get:Rule val compose = createComposeRule()

    private val light: WeaveMode = TestThemes.default.modes.first { !it.isDark }

    private fun setDefault(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) { content() }
            }
        }
    }

    private fun Color.dist(other: Color): Float =
        abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue)

    private fun nodesWithDescription(description: String) = compose.onAllNodes(
        SemanticsMatcher("description $description") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it == description } == true
        },
        useUnmergedTree = true,
    ).fetchSemanticsNodes()

    @Test
    fun codeBlocks() = compose.weaveSnapshot("WeaveCodeBlock", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveCodeBlock(
                "fun main() = println(\"a long line that keeps going past the edge of the block so the fade shows where the rest is\")",
                language = "kotlin",
            )
            WeaveCodeBlock("val note = \"no language, compact form\"")
        }
    }

    @Test
    fun compactFormDropsHeaderAndKeepsCopyClearOfCode() {
        var density = 1f
        var touchMin = 0f
        setDefault {
            density = LocalDensity.current.density
            touchMin = Weave.size.touchMin.value
            Column(Modifier.padding(Weave.space.space4)) {
                Box(Modifier.testTag("lang")) { WeaveCodeBlock("val first = 1", language = "kotlin") }
                Spacer(Modifier.height(Weave.space.space3))
                Box(Modifier.testTag("compact")) {
                    WeaveCodeBlock("val aLongName = \"a long compact code line that reaches across the whole block and past it\"")
                }
            }
        }
        compose.assertWeaveA11y()
        val langBounds = compose.onNodeWithTag("lang").fetchSemanticsNode().boundsInRoot
        val compactBounds = compose.onNodeWithTag("compact").fetchSemanticsNode().boundsInRoot
        val langHeight = langBounds.bottom - langBounds.top
        val compactHeight = compactBounds.bottom - compactBounds.top
        assertTrue("compact has no header row (height $compactHeight vs $langHeight)", langHeight - compactHeight > 25f * density)
        assertTrue("compact is about one touch target tall ($compactHeight)", compactHeight < 56f * density)
        val buttons = nodesWithDescription("Copy code").sortedBy { it.boundsInRoot.top }
        assertEquals("a copy button in each block", 2, buttons.size)
        val compactCopy = buttons.last()
        assertTrue("the compact copy button sits at the top (${compactCopy.boundsInRoot.top} vs ${compactBounds.top})",
            compactCopy.boundsInRoot.top - compactBounds.top < 1f * density)
        assertTrue("the compact copy button sits at the end (${compactCopy.boundsInRoot.right} vs ${compactBounds.right})",
            compactBounds.right - compactCopy.boundsInRoot.right < 1f * density)
        assertTrue("the copy target is 48dp tall", compactCopy.boundsInRoot.bottom - compactCopy.boundsInRoot.top >= touchMin * density - 0.5f)
        val codeNode = compose.onAllNodes(
            SemanticsMatcher("code text") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.startsWith("val aLongName") } == true
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes().first()
        assertTrue("code never runs under the copy button (${codeNode.boundsInRoot.right} vs ${compactCopy.boundsInRoot.left})",
            codeNode.boundsInRoot.right <= compactCopy.boundsInRoot.left + 0.5f)
        assertTrue("no language label on a compact block", compose.onAllNodesWithText("kotlin", useUnmergedTree = true).fetchSemanticsNodes().filter {
            it.boundsInRoot.top in compactBounds.top..compactBounds.bottom
        }.isEmpty())
    }

    @Test
    fun copyIconSwapsThroughFramesAndReturns() {
        val haptics = mutableListOf<HapticFeedbackType>()
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                haptics += hapticFeedbackType
            }
        }
        var ground = Color.Unspecified
        var confirmHold = 0L
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                    ground = Weave.colors.surfaceRaised
                    confirmHold = Weave.timing.confirmHold
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        Box(Modifier.padding(Weave.space.space4).width(Weave.space.space18 * 3).testTag("code")) {
                            WeaveCodeBlock("val x = 1")
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val before = compose.onNodeWithTag("code").captureToImage().toPixelMap()
        compose.onNodeWithContentDescription("Copy code", useUnmergedTree = true).performClick()
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the button says Copied", nodesWithDescription("Copied").isNotEmpty())
        val frames = mutableListOf<PixelMap>()
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            frames += compose.onNodeWithTag("code").captureToImage().toPixelMap()
        }
        compose.mainClock.advanceTimeBy(500)
        val settled = compose.onNodeWithTag("code").captureToImage().toPixelMap()
        fun diff(a: PixelMap, b: PixelMap): Int {
            var count = 0
            for (y in 0 until a.height) for (x in 0 until a.width) if (a[x, y].dist(b[x, y]) > 0.08f) count++
            return count
        }
        val between = frames.count { diff(it, before) > 3 && diff(it, settled) > 3 }
        assertTrue("the copy icon changes through in-between frames ($between)", between >= 1)
        assertTrue("the settled check differs from the copy icon", diff(before, settled) > 5)
        assertEquals("copy plays the confirm haptic once", listOf(HapticFeedbackType.Confirm), haptics.toList())
        compose.mainClock.advanceTimeBy(confirmHold + 200)
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the button returns to Copy code", nodesWithDescription("Copy code").isNotEmpty())
    }

    private fun bandMaxContrast(map: PixelMap, ground: Color, x0: Int, x1: Int, y0: Int, y1: Int): Float {
        var max = 0f
        for (y in y0.coerceAtLeast(0) until y1.coerceAtMost(map.height)) for (x in x0.coerceAtLeast(0) until x1.coerceAtMost(map.width)) {
            val d = map[x, y].dist(ground)
            if (d > max) max = d
        }
        return max
    }

    @Test
    fun longCodeLineFadesOnlyOnTheSideWithMore() {
        var ground = Color.Unspecified
        setDefault {
            ground = Weave.colors.surfaceRaised
            Box(Modifier.padding(Weave.space.space4)) {
                Box(Modifier.width(Weave.space.space18 * 4).testTag("code")) {
                    WeaveCodeBlock("val longLine = \"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\"", language = "kotlin")
                }
            }
        }
        val map = compose.onNodeWithTag("code").captureToImage().toPixelMap()
        val mid = bandMaxContrast(map, ground, map.width / 3, map.width / 2, 0, map.height)
        val right = bandMaxContrast(map, ground, map.width - 4, map.width, 0, map.height)
        val left = bandMaxContrast(map, ground, 0, 3, 0, map.height)
        assertTrue("the long line has ink in the middle ($mid)", mid > 0.1f)
        assertTrue("the right edge fades to the ground ($right vs $mid)", right < mid * 0.45f)
        var rightColumnGround = true
        val yFrom = (map.height * 0.58f).toInt()
        val yTo = (map.height * 0.78f).toInt()
        for (y in yFrom until yTo) if (map[map.width - 2, y].dist(ground) > 0.2f) rightColumnGround = false
        assertTrue("the faded right edge is mostly ground", rightColumnGround)
        assertTrue("the left edge does not fade before any scroll ($left)", left <= mid + 0.01f)

        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy)).performSemanticsAction(SemanticsActions.ScrollBy) { it(80f, 0f) }
        compose.waitForIdle()
        val scrolled = compose.onNodeWithTag("code").captureToImage().toPixelMap()
        var leftColumnGround = true
        for (y in yFrom until yTo) if (scrolled[1, y].dist(ground) > 0.2f) leftColumnGround = false
        var rightColumnStillGround = true
        for (y in yFrom until yTo) if (scrolled[scrolled.width - 2, y].dist(ground) > 0.2f) rightColumnStillGround = false
        assertTrue("after scrolling the left edge fades", leftColumnGround)
        assertTrue("more remains on the right, so it still fades", rightColumnStillGround)
    }
}
