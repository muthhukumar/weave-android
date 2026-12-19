package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.DayOfWeek
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The day picker and swatch picker: visible grounds, colour blends, rings and fixed layout. */
@RunWith(RobolectricTestRunner::class)
class WeavePickersBehaviorTest {
    @get:Rule val compose = createComposeRule()

    private fun Color.close(other: Color, tolerance: Float = 0.06f): Boolean =
        abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue) <= tolerance

    private fun between(mid: Color, a: Color, b: Color, margin: Float = 0.08f): Boolean {
        fun d(x: Color, y: Color) = abs(x.red - y.red) + abs(x.green - y.green) + abs(x.blue - y.blue)
        return d(mid, a) > margin && d(mid, b) > margin
    }

    @Test
    fun unselectedDaysHaveAVisibleGroundAndBorder() {
        var ground = Color.Unspecified
        var border = Color.Unspecified
        var background = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                ground = Weave.colors.controlGround
                border = Weave.colors.border
                background = Weave.colors.background
                Box(Modifier.fillMaxSize().background(background)) {
                    WeaveDayPicker(setOf(DayOfWeek.MONDAY), {})
                }
            }
        }
        val map = compose.onNodeWithTag(dayPickerTag(DayOfWeek.TUESDAY)).captureToImage().toPixelMap()
        var edge = 0
        var inside = 0
        for (y in 0 until map.height) for (x in 0 until map.width) {
            val c = map[x, y]
            if (c.close(border, 0.08f)) edge++
            if (c.close(ground, 0.06f)) inside++
        }
        assertTrue("the unselected day shows its control ground (matching pixels " + inside + ")", inside > map.width * 2)
        assertTrue("the unselected day has a visible hairline border (matching pixels " + edge + ")", edge > 4)
        assertTrue("the ground is not the page background", !ground.close(background, 0.02f))
    }

    @Test
    fun selectionBlendsInsteadOfJumping() {
        var selected by mutableStateOf(setOf<DayOfWeek>())
        var ground = Color.Unspecified
        var accent = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                ground = Weave.colors.controlGround
                accent = Weave.colors.accent
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    WeaveDayPicker(selected, { selected = it })
                }
            }
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
        fun sample(): Color {
            val node = compose.onNodeWithTag(dayPickerTag(DayOfWeek.TUESDAY))
            val map = node.captureToImage().toPixelMap()
            val density = node.fetchSemanticsNode().layoutInfo.density.density
            return map[(map.width * 0.22f).toInt().coerceIn(0, map.width - 1), (map.height * 0.5f).toInt()]
        }
        val before = sample()
        assertTrue("starts on the control ground: " + before, before.close(ground, 0.08f))
        compose.onNodeWithTag(dayPickerTag(DayOfWeek.TUESDAY)).performClick()
        var blended = false
        var after = before
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            val c = sample()
            after = c
            if (between(c, ground, accent, 0.12f)) blended = true
        }
        assertTrue("the ground passes through a blend on its way to accent", blended)
        assertTrue("it ends on accent: " + after, after.close(accent, 0.08f))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun theDayPickerIsASevenDayCheckboxGroup() {
        var selected by mutableStateOf(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDayPicker(selected, { selected = it })
            }
        }
        val monday = compose.onNodeWithTag(dayPickerTag(DayOfWeek.MONDAY))
        assertEquals(Role.Checkbox, monday.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        assertEquals(ToggleableState.On, monday.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ToggleableState))
        compose.onNodeWithTag(dayPickerTag(DayOfWeek.TUESDAY)).performClick()
        compose.waitForIdle()
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY), selected)
        compose.onNodeWithTag(dayPickerTag(DayOfWeek.MONDAY)).performClick()
        compose.waitForIdle()
        assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY), selected)
        compose.assertWeaveA11y()
    }

    @Test
    fun swatchUsesAHairlineForRestAndAnEmphasisRingWithAGapForSelected() {
        var accent = Color.Unspecified
        var border = Color.Unspecified
        var background = Color.Unspecified
        var surface = Color.Unspecified
        var selected by mutableStateOf(0)
        val swatches = listOf(
            WeaveSwatch("Light", listOf(Color.White, Color.Gray)),
            WeaveSwatch("Dark", listOf(Color.Black, Color.Gray)),
        )
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                accent = Weave.colors.accent
                border = Weave.colors.border
                background = Weave.colors.background
                surface = Weave.colors.surface
                Box(Modifier.fillMaxSize().background(background)) {
                    Column {
                        WeaveSwatchPicker(swatches, selected, { selected = it })
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag(swatchPickerTag(0)).fetchSemanticsNode().layoutInfo.density.density
        fun map(index: Int) = compose.onNodeWithTag(swatchPickerTag(index)).captureToImage().toPixelMap()
        val chosen = map(0)
        val rest = map(1)
        val gapY = (3f * density).toInt()
        val cardY = (4f * density).toInt() + 1
        val chosenGap = chosen[chosen.width / 2, gapY]
        val chosenCard = chosen[chosen.width / 2, cardY]
        val chosenTop = (0..minOf(2, chosen.height - 1)).map { chosen[chosen.width / 2, it] }
        assertTrue("the selected ring is in accent at the edge: " + chosenTop, chosenTop.any { it.close(accent, 0.12f) })
        assertTrue("a small gap shows the page between ring and card: " + chosenGap, chosenGap.close(background, 0.08f))
        assertTrue("the inner card starts inside the gap: " + chosenCard, chosenCard.close(surface, 0.1f) || chosenCard.close(border, 0.15f))
        val cornerX = (8f * density).toInt()
        val cornerY = (8f * density).toInt()
        assertTrue(
            "the inner card's corner is concentric with the outer ring (12dp inside a 16dp ring): " + chosen[cornerX, cornerY] + " vs surface " + surface + " background " + background,
            chosen[cornerX, cornerY].close(surface, 0.08f),
        )
        val restTop = (0 until minOf(rest.height, (7f * density).toInt())).flatMap { y -> (0 until rest.width).map { x -> rest[x, y] } }
        assertTrue("an unselected swatch has no accent ring", restTop.none { it.close(accent, 0.12f) })
        assertTrue("an unselected swatch has its hairline card border", restTop.any { it.close(border, 0.12f) })

        val beforeBounds = (0..1).map { compose.onNodeWithTag(swatchPickerTag(it)).fetchSemanticsNode().boundsInRoot }
        compose.onNodeWithTag(swatchPickerTag(1)).performClick()
        compose.waitForIdle()
        assertEquals(1, selected)
        val afterBounds = (0..1).map { compose.onNodeWithTag(swatchPickerTag(it)).fetchSemanticsNode().boundsInRoot }
        assertEquals("selecting another swatch shifts nothing", beforeBounds, afterBounds)
        assertEquals(Role.RadioButton, compose.onNodeWithTag(swatchPickerTag(1)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        compose.onNodeWithTag(swatchPickerTag(1)).assertIsSelected()
        compose.assertWeaveA11y()
    }
}
