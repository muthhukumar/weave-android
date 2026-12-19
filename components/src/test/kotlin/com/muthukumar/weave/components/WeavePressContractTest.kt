package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** Presses on real controls: the travel cap, the ink scale and reduce motion. */
@RunWith(RobolectricTestRunner::class)
class WeavePressContractTest {
    @get:Rule val compose = createComposeRule()

    private fun close(a: Color, b: Color): Boolean =
        abs(a.red - b.red) <= 2.5f / 255f && abs(a.green - b.green) <= 2.5f / 255f && abs(a.blue - b.blue) <= 2.5f / 255f

    @Test
    fun aPressOnAWideButtonMovesNoEdgeByMoreThanThreeDp() {
        var bg = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = false) {
                bg = Weave.colors.background
                Box(Modifier.size(400.dp, 120.dp).background(bg).testTag("frame"), contentAlignment = Alignment.Center) {
                    WeaveButton("Save", {}, Modifier.width(360.dp).testTag("button"))
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("frame").fetchSemanticsNode().layoutInfo.density.density
        fun edge(image: PixelMap): Int {
            for (x in 0 until image.width) if (!close(bg, image[x, (60f * density).toInt()])) return x
            error("no button edge")
        }
        val rest = edge(compose.onNodeWithTag("frame").captureToImage().toPixelMap())
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("button").performTouchInput { down(center) }
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        val pressed = edge(compose.onNodeWithTag("frame").captureToImage().toPixelMap())
        compose.onNodeWithTag("button").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        val movedDp = (pressed - rest) / density
        assertTrue("the wide button edge moved " + movedDp + " dp, more than 3 dp", movedDp <= 3.05f)
        assertTrue("the wide button did not shrink at all (" + movedDp + " dp)", movedDp >= 2.5f)
    }

    @Test
    fun aSmallIconButtonStillScalesFully() {
        var bg = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = false) {
                bg = Weave.colors.background
                Box(Modifier.size(120.dp).background(bg).testTag("frame"), contentAlignment = Alignment.Center) {
                    WeaveIconButton(
                        Weave.icons.close, "Close", {}, Modifier.testTag("icon"),
                        ground = true, size = WeaveIconButtonSize.Small,
                    )
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("frame").fetchSemanticsNode().layoutInfo.density.density
        fun span(image: PixelMap): Int {
            val y = (60f * density).toInt()
            var first = -1
            var last = -1
            for (x in 0 until image.width) if (!close(bg, image[x, y])) {
                if (first < 0) first = x
                last = x
            }
            return last - first + 1
        }
        val rest = span(compose.onNodeWithTag("frame").captureToImage().toPixelMap())
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("icon").performTouchInput { down(center) }
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        val pressed = span(compose.onNodeWithTag("frame").captureToImage().toPixelMap())
        compose.onNodeWithTag("icon").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        val ratio = pressed.toFloat() / rest
        assertTrue("the small icon button scaled to " + ratio + " instead of 0.88 (rest " + rest + "px, pressed " + pressed + "px)", ratio in 0.85f..0.91f)
    }

    @Test
    fun aPressedSegmentedCellScalesItsInkAndNotItsGround() {
        var bg = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = false) {
                bg = Weave.colors.background
                Box(Modifier.size(260.dp, 80.dp).background(bg), contentAlignment = Alignment.Center) {
                    WeaveSegmented(
                        listOf("Day", "Week", "Month"), "Day", {},
                        label = { it }, modifier = Modifier.width(240.dp).testTag("seg"),
                    )
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("seg").fetchSemanticsNode().layoutInfo.density.density
        fun inkSpan(image: PixelMap): Int {
            val left = (image.width * 0.55f).toInt()
            val right = image.width - 4
            val top = (image.height * 0.25f).toInt()
            val bottom = (image.height * 0.75f).toInt()
            var minX = Int.MAX_VALUE
            var maxX = -1
            for (x in left until right) for (y in top until bottom) {
                val c = image[x, y]
                if (c.red > 0.45f && c.green > 0.45f && c.blue > 0.45f) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
            }
            return if (maxX < 0) 0 else maxX - minX + 1
        }
        val restImage = compose.onNodeWithTag("seg").captureToImage().toPixelMap()
        val restInk = inkSpan(restImage)
        assertTrue("Week's ink was not found: " + restInk, restInk > 8)
        val restEdge = restImage[0, (40f * density).toInt()]
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("seg").performTouchInput { down(Offset(width * 0.75f, height * 0.5f)) }
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        val pressedImage = compose.onNodeWithTag("seg").captureToImage().toPixelMap()
        compose.onNodeWithTag("seg").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        val pressedInk = inkSpan(pressedImage)
        assertTrue("the pressed cell's ink did not scale: " + restInk + " -> " + pressedInk, pressedInk < restInk)
        assertTrue("the pressed cell's ink shrank too far: " + restInk + " -> " + pressedInk, pressedInk >= restInk * 0.90f)
        assertTrue("the control's ground moved: " + restEdge + " -> " + pressedImage[0, (40f * density).toInt()], close(restEdge, pressedImage[0, (40f * density).toInt()]))
    }

    @Test
    fun reduceMotionKeepsAPressedCellStill() {
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = true) {
                Box(Modifier.size(260.dp, 80.dp), contentAlignment = Alignment.Center) {
                    WeaveSegmented(
                        listOf("Day", "Week", "Month"), "Day", {},
                        label = { it }, modifier = Modifier.width(240.dp).testTag("seg"),
                    )
                }
            }
        }
        compose.waitForIdle()
        val rest = compose.onNodeWithTag("seg").captureToImage().toPixelMap()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("seg").performTouchInput { down(Offset(width * 0.75f, height * 0.5f)) }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        val pressed = compose.onNodeWithTag("seg").captureToImage().toPixelMap()
        compose.onNodeWithTag("seg").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        var changed = 0
        for (x in 0 until rest.width) for (y in 0 until rest.height) if (!close(rest[x, y], pressed[x, y])) changed++
        assertTrue("under reduce motion a pressed cell redrew " + changed + " pixels", changed == 0)
    }
}
