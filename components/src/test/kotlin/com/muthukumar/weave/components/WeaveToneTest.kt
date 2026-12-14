package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.contentOn
import com.muthukumar.weave.preview.TemplateTheme
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The colour roles this package adds, measured from the themes' own colours: a tone's ink on its tinted
 * ground, status ink on its own subtle ground and on every surface, `borderStrong` on both surfaces, the
 * focus ring, text on a search highlight, code on a raised block, and the theme cross-fade covering every role.
 *
 * Every rule is checked in every theme and every mode of it, because a role only has to fail in one mode to be
 * wrong: the audit's failing badge pairs were each a single mode of a single theme.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveToneTest {
    @get:Rule val compose = createComposeRule()

    /** Every theme Weave ships: the three app themes a component screenshot covers, plus the template. */
    private val themes = TestThemes.all + TemplateTheme.definition

    /** WCAG 2.2 contrast of [ink] on [ground], both composited over the page as the token validator does. */
    private fun ratio(ink: Color, ground: Color, page: Color): Double {
        val g = ground.compositeOver(page)
        val f = ink.compositeOver(g)
        val a = f.luminance().toDouble()
        val b = g.luminance().toDouble()
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun fail(where: String, what: String, ink: Color, ground: Color, r: Double, min: Double) =
        "${where}: ${what} ${ink} on ${ground} is ${"%.2f".format(r)}:1, below ${min}:1"

    /** The status inks of one mode, by status role name. */
    private fun statusInks(c: WeaveColors) = mapOf(
        "danger" to c.dangerText,
        "success" to c.successText,
        "warning" to c.warningText,
        "info" to c.infoText,
    )

    /** The tinted grounds of one mode, by status role name. */
    private fun statusGrounds(c: WeaveColors) = mapOf(
        "danger" to c.dangerSubtle,
        "success" to c.successSubtle,
        "warning" to c.warningSubtle,
        "info" to c.infoSubtle,
    )

    @Test
    fun everyToneInkReaches45OnItsGroundInEveryThemeAndMode() {
        // The audit measured 11 of these below 4.5:1 (Northstar light success 4.24, Tide foam info 3.04,
        // Quill dark danger 3.41 …); each one is a badge or banner label.
        val measured = mutableMapOf<String, Triple<Color, Color, Color>>()
        compose.setContent {
            Column {
                for (theme in themes) {
                    for (mode in theme.modes) {
                        WeaveTheme(theme, mode) {
                            val page = Weave.colors.background
                            for (tone in WeaveTone.entries) {
                                val colors = tone.colors()
                                measured["${theme.name} ${mode.key} ${tone.name}"] =
                                    Triple(colors.content, colors.ground, page)
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(
            "every theme and mode is measured for every tone",
            themes.sumOf { it.modes.size } * WeaveTone.entries.size,
            measured.size,
        )
        for ((where, triple) in measured) {
            val (ink, ground, page) = triple
            val r = ratio(ink, ground, page)
            assertTrue(fail(where, "tone ink", ink, ground, r, 4.5), r >= 4.5)
        }
    }

    @Test
    fun everyStatusTextReaches45OnItsOwnSubtleGroundAndOnEverySurfaceInEveryThemeAndMode() {
        for (theme in themes) {
            for (mode in theme.modes) {
                val c = mode.colors
                val where = "${theme.name} ${mode.key}"
                for ((status, ink) in statusInks(c)) {
                    val ground = statusGrounds(c).getValue(status)
                    val r = ratio(ink, ground, c.background)
                    assertTrue(fail(where, "${status}Text on ${status}Subtle", ink, ground, r, 4.5), r >= 4.5)
                    for ((name, surface) in listOf(
                        "background" to c.background,
                        "surface" to c.surface,
                        "surfaceOverlay" to c.surfaceOverlay,
                    )) {
                        val onSurface = ratio(ink, surface, c.background)
                        assertTrue(fail(where, "${status}Text on $name", ink, surface, onSurface, 4.5), onSurface >= 4.5)
                    }
                }
            }
        }
    }

    @Test
    fun borderStrongReaches3OnSurfaceAndSurfaceRaisedInEveryThemeAndMode() {
        // It outlines unchecked boxes, so it is a control edge, not text: the audit found Quill dark at 2.51
        // on surfaceRaised and Northstar light at 2.91.
        for (theme in themes) {
            for (mode in theme.modes) {
                val c = mode.colors
                for ((name, surface) in listOf("surface" to c.surface, "surfaceRaised" to c.surfaceRaised)) {
                    val r = ratio(c.borderStrong, surface, c.background)
                    assertTrue(fail("${theme.name} ${mode.key}", "borderStrong on $name", c.borderStrong, surface, r, 3.0), r >= 3.0)
                }
            }
        }
    }

    @Test
    fun focusRingReaches3OnBackgroundAndSurfaceInEveryThemeAndMode() {
        for (theme in themes) {
            for (mode in theme.modes) {
                val c = mode.colors
                for ((name, ground) in listOf("background" to c.background, "surface" to c.surface)) {
                    val r = ratio(c.focusRing, ground, c.background)
                    assertTrue(fail("${theme.name} ${mode.key}", "focusRing on $name", c.focusRing, ground, r, 3.0), r >= 3.0)
                }
            }
        }
    }

    @Test
    fun textReaches45OnHighlightInEveryThemeAndMode() {
        for (theme in themes) {
            for (mode in theme.modes) {
                val c = mode.colors
                val r = ratio(c.text, c.highlight, c.background)
                assertTrue(fail("${theme.name} ${mode.key}", "text on highlight", c.text, c.highlight, r, 4.5), r >= 4.5)
            }
        }
    }

    @Test
    fun everySyntaxColourReaches45OnSurfaceRaisedInEveryThemeAndMode() {
        for (theme in themes) {
            for (mode in theme.modes) {
                val c = mode.colors
                val syntax = mapOf(
                    "syntaxKeyword" to c.syntaxKeyword,
                    "syntaxString" to c.syntaxString,
                    "syntaxNumber" to c.syntaxNumber,
                    "syntaxComment" to c.syntaxComment,
                    "syntaxType" to c.syntaxType,
                    "syntaxFunction" to c.syntaxFunction,
                )
                for ((role, ink) in syntax) {
                    val r = ratio(ink, c.surfaceRaised, c.background)
                    assertTrue(fail("${theme.name} ${mode.key}", role, ink, c.surfaceRaised, r, 4.5), r >= 4.5)
                }
            }
        }
    }

    @Test
    fun contentOnPicksBlackOrWhiteByContrast() {
        val anyColors = NorthstarTheme.GeistDark.colors
        // A yellow solid fill takes black ink, a deep blue one white.
        assertEquals(Color.Black, anyColors.contentOn(Color(0xFFFFB224)))
        assertEquals(Color.White, anyColors.contentOn(Color(0xFF1F63BE)))
        // Both ends of the scale, and the exact middle in favour of white.
        assertEquals(Color.Black, anyColors.contentOn(Color.White))
        assertEquals(Color.White, anyColors.contentOn(Color.Black))
    }

    @Test
    fun contentOnMeasuresATranslucentGroundAsOpaque() {
        val anyColors = NorthstarTheme.GeistDark.colors
        val warning = Color(0xFFFFB224)
        val halfOverBlack = warning.copy(alpha = 0.5f)
        // Measured as it looks over black the half-opaque yellow would take white ink; measured as the opaque
        // fill it is (what a solid status fill actually paints) it takes black.
        assertNotEquals(Color.White, anyColors.contentOn(halfOverBlack))
        assertEquals(anyColors.contentOn(warning), anyColors.contentOn(halfOverBlack))
    }

    /** Every colour role of [WeaveColors] by property name, read through the class's own getters. */
    private val colorGetters = WeaveColors::class.java.methods
        .filter { it.name.startsWith("get") && it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType }
        .sortedBy { it.name }

    /** A distinct sentinel colour for every role, so a role left out of a copy keeps another role's colour. */
    private fun sentinelColors() = WeaveColors(
        background = sentinel(1), surface = sentinel(2), surfaceRaised = sentinel(3),
        surfaceOverlay = sentinel(4), scrim = sentinel(5), divider = sentinel(6), border = sentinel(7),
        borderStrong = sentinel(8), text = sentinel(9), textSecondary = sentinel(10), textTertiary = sentinel(11),
        textDisabled = sentinel(12), accent = sentinel(13), accentSubtle = sentinel(14), onAccent = sentinel(15),
        accentText = sentinel(16), primary = sentinel(17), onPrimary = sentinel(18), danger = sentinel(19),
        dangerSubtle = sentinel(20), dangerText = sentinel(21), onDanger = sentinel(22), success = sentinel(23),
        successSubtle = sentinel(24), successText = sentinel(25), warning = sentinel(26),
        warningSubtle = sentinel(27), warningText = sentinel(28), info = sentinel(29), infoSubtle = sentinel(30),
        infoText = sentinel(31), focusRing = sentinel(32), selection = sentinel(33), highlight = sentinel(34),
        chartGrid = sentinel(35), chartAxis = sentinel(36), codeInline = sentinel(37),
        codeInlineGround = sentinel(38), diffAddedGround = sentinel(39), diffRemovedGround = sentinel(40),
        syntaxKeyword = sentinel(41), syntaxString = sentinel(42), syntaxNumber = sentinel(43),
        syntaxComment = sentinel(44), syntaxType = sentinel(45), syntaxFunction = sentinel(46),
        trendUp = sentinel(47), trendDown = sentinel(48), controlGround = sentinel(49),
        navSelected = sentinel(50), onNavSelected = sentinel(51), brand = sentinel(52), skeleton = sentinel(53),
        sheetGround = sentinel(54), palette = listOf(sentinel(101), sentinel(102)),
    )

    private fun sentinel(i: Int) = Color(0xFF000000.toInt() or (i shl 16) or (i shl 8) or i)

    @Test
    fun everyColourRoleCrossFadesWhenTheModeChanges() {
        // A role missing from animatedColors falls back to its default (or another role) and snaps while the
        // rest fade: give every role its own colour, run the theme with the cross-fade on, and no role may
        // come out as anything but its own colour.
        val sentinel = sentinelColors()
        val mode = WeaveMode("sentinel", isDark = true, colors = sentinel)
        val definition = NorthstarTheme.definition.copy(modes = listOf(mode), defaultDark = mode, defaultLight = mode)
        var seen: WeaveColors? = null
        compose.setContent { WeaveTheme(definition, mode) { seen = Weave.colors } }
        compose.waitForIdle()
        val actual = requireNotNull(seen) { "the theme provided no colours" }
        val missed = colorGetters.filter { it.invoke(actual) != it.invoke(sentinel) }.map { it.name }
        assertTrue(
            "WeaveTheme.animatedColors does not cross-fade ${missed.size} of ${colorGetters.size} roles: $missed. " +
                "A missed role snaps to the new mode while the rest fade.",
            missed.isEmpty(),
        )
    }
}
