package com.muthukumar.weave

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** The sheet/full-screen sheet/drawer tier: a sound step up in dark, unchanged in light, never twice, and animated. */
@RunWith(RobolectricTestRunner::class)
class WeaveOverlayTierTest {
    @get:Rule val compose = createComposeRule()

    private val base = TemplateTheme.definition
    private val darkColors = base.defaultDark.colors.copy(
        background = Color(0xFF010101), sheetGround = Color(0xFF020202), surface = Color(0xFF030303),
        surfaceRaised = Color(0xFF040404), surfaceOverlay = Color(0xFF050505), controlGround = Color(0xFF060606),
        divider = Color(0xFF070707), border = Color(0xFF080808),
    )
    private val lightColors = base.defaultLight.colors.copy(
        background = Color(0xFFF1F1F1), sheetGround = Color(0xFFF2F2F2), surface = Color(0xFFF3F3F3),
        surfaceRaised = Color(0xFFF4F4F4), surfaceOverlay = Color(0xFFF5F5F5), controlGround = Color(0xFFF6F6F6),
        divider = Color(0xFFE7E7E7), border = Color(0xFFE8E8E8),
    )
    private val dark = base.defaultDark.copy(colors = darkColors)
    private val light = base.defaultLight.copy(colors = lightColors)
    private val theme = base.copy(modes = listOf(dark, light), defaultDark = dark, defaultLight = light)

    private fun assertColor(what: String, expected: Color, actual: Color) = assertTrue(
        "$what: $actual, expected $expected",
        abs(expected.red - actual.red) < 0.003f && abs(expected.green - actual.green) < 0.003f && abs(expected.blue - actual.blue) < 0.003f,
    )

    @Test
    fun darkRaisesTheOverlayRolesOneTier() {
        var seen: WeaveColors? = null
        compose.setContent {
            WeaveTheme(theme, mode = dark, reduceMotion = true) { WeaveOverlayTier { seen = Weave.colors } }
        }
        compose.waitForIdle()
        val c = seen!!
        assertColor("background becomes sheetGround", darkColors.sheetGround, c.background)
        assertColor("surface becomes surfaceRaised", darkColors.surfaceRaised, c.surface)
        assertColor("surfaceRaised becomes surfaceOverlay", darkColors.surfaceOverlay, c.surfaceRaised)
        assertColor("controlGround becomes surfaceOverlay", darkColors.surfaceOverlay, c.controlGround)
        assertColor("divider becomes border", darkColors.border, c.divider)
        assertColor("text unchanged", darkColors.text, c.text)
        assertColor("sheetGround unchanged", darkColors.sheetGround, c.sheetGround)
    }

    @Test
    fun lightKeepsTheThemeColorsExactly() {
        var seen: WeaveColors? = null
        compose.setContent {
            WeaveTheme(theme, mode = light, reduceMotion = true) { WeaveOverlayTier { seen = Weave.colors } }
        }
        compose.waitForIdle()
        assertEquals(lightColors, seen)
    }

    @Test
    fun aNestedTierDoesNotClimbAgain() {
        var outer: WeaveColors? = null
        var inner: WeaveColors? = null
        compose.setContent {
            WeaveTheme(theme, mode = dark, reduceMotion = true) {
                WeaveOverlayTier {
                    outer = Weave.colors
                    WeaveOverlayTier { inner = Weave.colors }
                }
            }
        }
        compose.waitForIdle()
        assertEquals("the nested overlay climbed another tier", outer, inner)
    }

    @Test
    fun aThemeChangeBlendsInsteadOfJumping() {
        var darkOn by mutableStateOf(false)
        val seen = mutableListOf<Color>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(theme, mode = if (darkOn) dark else light, reduceMotion = false) {
                WeaveOverlayTier {
                    seen += Weave.colors.surface
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val before = seen.last()
        assertColor("start is the light surface", lightColors.surface, before)
        darkOn = true
        Snapshot.sendApplyNotifications()
        val after = mutableListOf<Color>()
        repeat(45) {
            compose.mainClock.advanceTimeByFrame()
            after += seen.last()
        }
        assertTrue("it jumped straight to the dark tier: " + after.first(), !same(after.first(), darkColors.surfaceRaised))
        assertColor("it settles on the raised dark surface", darkColors.surfaceRaised, after.last())
        assertTrue("it cross-faded over frames: " + after.map { it.red }.distinct().size, after.map { it.red }.distinct().size > 4)
        assertTrue(
            "no frame lay between the two ends",
            after.any { !same(it, lightColors.surface) && !same(it, darkColors.surfaceRaised) },
        )
    }

    @Test
    fun aSnappedThemeChangeSnapsTheTierToo() {
        var darkOn by mutableStateOf(false)
        val seen = mutableListOf<Color>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(theme, mode = if (darkOn) dark else light, animateColors = false, reduceMotion = false) {
                WeaveOverlayTier { seen += Weave.colors.surface }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertColor("start is the light surface", lightColors.surface, seen.last())
        darkOn = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertColor("the snap showed the raised dark surface at once", darkColors.surfaceRaised, seen.last())
    }

    private fun same(a: Color, b: Color): Boolean =
        abs(a.red - b.red) < 0.003f && abs(a.green - b.green) < 0.003f && abs(a.blue - b.blue) < 0.003f
}
