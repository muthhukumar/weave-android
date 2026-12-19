package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.up
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** Phase 3 extended surfaces: drawer tier and drag, and quiet tone colours for sync rows. */
@RunWith(RobolectricTestRunner::class)
class WeavePhase3ExtendedTest {
    @get:Rule val compose = createComposeRule()

    private fun near(a: Color, b: Color, tolerance: Float = 0.02f): Boolean =
        abs(a.red - b.red) < tolerance && abs(a.green - b.green) < tolerance && abs(a.blue - b.blue) < tolerance

    private fun leans(map: PixelMap, ink: Color, ground: Color, fromX: Int = 0, toX: Int = map.width): Float {
        val vr = ink.red - ground.red
        val vg = ink.green - ground.green
        val vb = ink.blue - ground.blue
        val len = vr * vr + vg * vg + vb * vb
        if (len < 1e-4f) return 1f
        var best = 0f
        for (y in 0 until map.height) for (x in fromX until toX) {
            val p = map[x, y]
            val along = ((p.red - ground.red) * vr + (p.green - ground.green) * vg + (p.blue - ground.blue) * vb) / len
            if (along > best) best = along
        }
        return best
    }

    @Test
    fun drawerUsesSheetGroundAndTheRaisedTier() {
        var seen: WeaveColors? = null
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = true,
                        onOpenChange = {},
                        drawerContent = {
                            seen = Weave.colors
                            WeaveText("Menu")
                        },
                    ) { WeaveText("Screen") }
                }
            }
        }
        compose.waitForIdle()
        val raised = seen!!
        val base = NorthstarTheme.definition.defaultDark.colors
        assertTrue("background is sheetGround", near(raised.background, base.sheetGround))
        assertTrue("surface is surfaceRaised", near(raised.surface, base.surfaceRaised))
        assertTrue("surfaceRaised is surfaceOverlay", near(raised.surfaceRaised, base.surfaceOverlay))
        val map = compose.onNodeWithTag("page").captureToImage().toPixelMap()
        assertTrue("the drawer panel paints sheetGround", near(map[2, map.height / 2], base.sheetGround, 0.04f))
    }

    @Test
    fun draggingTheDrawerMovesPanelAndScrimTogether() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag("page")) {
                    WeaveDrawer(
                        open = open,
                        onOpenChange = { open = it },
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(Weave.colors.background)) }
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        fun rightPixel(): Color {
            val map = compose.onNodeWithTag("page").captureToImage().toPixelMap()
            return map[map.width - 4, map.height / 2]
        }
        val rest = rightPixel()
        val panel = compose.onNodeWithTag(DRAWER_PANEL_TAG)
        panel.performTouchInput {
            down(center)
            advanceEventTime(500)
            moveBy(Offset(-width * 0.15f, 0f))
        }
        compose.mainClock.advanceTimeByFrame()
        val dragged = rightPixel()
        assertTrue("the scrim lightens while the drawer slides away: $rest -> $dragged", dragged.luminance() > rest.luminance() + 0.02f)
        panel.performTouchInput { up() }
        repeat(70) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("a slow partial drag settles open again", open)
        assertTrue("the scrim returns with the panel", near(rightPixel(), rest, 0.04f))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun syncIndicatorPillUsesSubtleGroundToneIconAndTextInk() {
        var ground = Color.Unspecified
        var iconInk = Color.Unspecified
        var textInk = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                val tone = WeaveTone.Info.colors()
                ground = tone.ground
                iconInk = tone.content
                textInk = Weave.colors.text
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveSyncIndicator(WeaveSyncState.Syncing, Modifier.testTag("sync"))
                }
            }
        }
        compose.waitForIdle()
        val map = compose.onNodeWithTag("sync").captureToImage().toPixelMap()
        var groundPixels = 0
        for (y in 0 until map.height) for (x in 0 until map.width) if (near(map[x, y], ground, 0.03f)) groundPixels++
        assertTrue("the pill takes the subtle tone ground ($groundPixels pixels)", groundPixels > 30)
        assertTrue("the icon takes the tone ink", leans(map, iconInk, ground, 0, map.width / 3) > 0.3f)
        assertTrue("the words take the text ink", leans(map, textInk, ground, map.width / 3, map.width) > 0.35f)
    }

    @Test
    fun connectionRowUsesSubtleGroundWithTextInksAndToneStatus() {
        var ground = Color.Unspecified
        var textInk = Color.Unspecified
        var secondaryInk = Color.Unspecified
        var dotInk = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                ground = WeaveTone.Warning.colors().ground
                textInk = Weave.colors.text
                secondaryInk = Weave.colors.textSecondary
                dotInk = Weave.colors.warning
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveConnectionRow(
                        name = "Storage",
                        state = WeaveConnectionState.NeedsAttention,
                        onAction = {},
                        modifier = Modifier.testTag("row"),
                        detail = "Storage is full",
                    )
                }
            }
        }
        compose.waitForIdle()
        val map = compose.onNodeWithTag("row").captureToImage().toPixelMap()
        var groundPixels = 0
        for (y in 0 until map.height) for (x in 0 until map.width) if (near(map[x, y], ground, 0.03f)) groundPixels++
        assertTrue("the row takes the subtle warning ground ($groundPixels pixels)", groundPixels > 100)
        assertTrue("the title takes text ink", leans(map, textInk, ground) > 0.4f)
        assertTrue("the status takes textSecondary", leans(map, secondaryInk, ground) > 0.3f)
        assertTrue("the status dot keeps the strong warning tone", leans(map, dotInk, ground) > 0.35f)
    }

    @Test
    fun underReduceMotionTheDrawerOnlyFadesIntoPlace() {
        compose.mainClock.autoAdvance = false
        var page = Color.Unspecified
        var panel = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistDark, reduceMotion = true) {
                page = Weave.colors.background
                panel = Weave.colors.sheetGround
                Box(Modifier.fillMaxSize().background(page).testTag("page")) {
                    WeaveDrawer(
                        open = true,
                        onOpenChange = {},
                        drawerContent = { WeaveText("Menu") },
                    ) { Box(Modifier.fillMaxSize().background(page)) }
                }
            }
        }
        val alphas = mutableListOf<Float>()
        repeat(10) {
            compose.mainClock.advanceTimeByFrame()
            val map = compose.onNodeWithTag("page").captureToImage().toPixelMap()
            alphas += map[8, map.height / 2].let { c ->
                val a = page.red; val b = panel.red
                if (abs(a - b) < 0.01f) 0f else ((c.red - a) / (b - a)).coerceIn(0f, 1f)
            }
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the drawer fades through intermediate opacities: $alphas", alphas.any { it > 0.05f && it < 0.95f })
        assertTrue("and ends opaque", alphas.last() > 0.9f)
    }
}
