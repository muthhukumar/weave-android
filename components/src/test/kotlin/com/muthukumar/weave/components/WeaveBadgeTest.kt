package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.contentOn
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveBadge: its label on its ground, in every tone, soft and solid, at 4.5:1 in every theme and mode. */
@RunWith(RobolectricTestRunner::class)
class WeaveBadgeTest {
    @get:Rule val compose = createComposeRule()

    /** Every tone, soft and solid, side by side. */
    @Test
    fun badge() = compose.weaveSnapshot("WeaveBadge", weaveVariants(TestThemes.all)) {
        // Two to a row, so a 2.0 text size still shows every label whole instead of ellipsizing it at the edge.
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            for (row in WeaveTone.entries.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    for (tone in row) WeaveBadge(tone.name, tone = tone)
                }
            }
            for (row in WeaveTone.entries.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    for (tone in row) WeaveBadge(tone.name, tone = tone, solid = true)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveBadge("Pro", tone = WeaveTone.Accent, solid = true)
                WeaveBadge("Beta")
                WeaveBadge("3", solid = true)
            }
        }
    }

    /**
     * Every label reaches 4.5:1 on the ground it is drawn on: the tone's own ink on its tint when soft, and the
     * black-or-white ink picked for the status fill when solid. The pairs are the ones [WeaveBadge] composes, which is
     * why this is measured through the same functions the component uses.
     */
    @Test
    fun everyBadgeInkReaches45OnItsGroundInEveryThemeAndMode() {
        val measured = mutableMapOf<String, Pair<Color, Color>>()
        compose.setContent {
            Column {
                for (theme in TestThemes.all) {
                    for (mode in theme.modes) {
                        WeaveTheme(theme, mode) {
                            for (tone in WeaveTone.entries) {
                                val soft = tone.colors()
                                measured["${theme.name} ${mode.key} ${tone.name} soft"] = soft.content to soft.ground
                                val fill = tone.fill()
                                measured["${theme.name} ${mode.key} ${tone.name} solid"] =
                                    Weave.colors.contentOn(fill) to fill
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(
            "every theme, mode and tone is measured, soft and solid",
            TestThemes.all.sumOf { it.modes.size } * WeaveTone.entries.size * 2,
            measured.size,
        )
        for ((where, pair) in measured) {
            val (ink, ground) = pair
            val ratio = contrast(ink, ground)
            assertTrue("$where: $ink on $ground is ${"%.2f".format(ratio)}:1, below 4.5:1", ratio >= 4.5)
        }
    }

    /** The badge really paints those grounds: a soft badge's fill is the tone's tint, a solid one's is the status fill. */
    @Test
    fun theBadgePaintsTheTonesOwnGrounds() {
        var tint = Color.Unspecified
        var fill = Color.Unspecified
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                tint = WeaveTone.Danger.colors().ground
                fill = WeaveTone.Danger.fill()
                Row(Modifier.padding(Weave.space.space2), horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                    WeaveBadge("Beta", Modifier.testTag("soft"), tone = WeaveTone.Danger)
                    WeaveBadge("Beta", Modifier.testTag("solid"), tone = WeaveTone.Danger, solid = true)
                }
            }
        }
        compose.waitForIdle()
        // Two dp inside the pill's start edge, on its middle line: ground, never a glyph.
        val soft = groundPixel("soft")
        val solid = groundPixel("solid")
        assertTrue("a soft badge is filled with the tone's tint: " + soft + " is not " + tint, near(soft, tint))
        assertTrue("a solid badge is filled with the status fill: " + solid + " is not " + fill, near(solid, fill))
    }

    /** A badge is a label, not a control: it says its words once and takes no tap. */
    @Test
    fun aBadgeIsALabelAndPassesTheAccessibilityCheck() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    for (tone in WeaveTone.entries) WeaveBadge("Soft ${tone.name}", tone = tone)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    for (tone in WeaveTone.entries) WeaveBadge("${tone.name}", tone = tone, solid = true)
                }
            }
        }
        assertEquals("a soft label is said once", 1, compose.onAllNodesWithText("Soft Danger").fetchSemanticsNodes().size)
        assertEquals("a solid label is said once", 1, compose.onAllNodesWithText("Accent").fetchSemanticsNodes().size)
        assertTrue("a badge takes no tap", compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().isEmpty())
        compose.assertWeaveA11y()
    }

    /** The pixel of a badge's ground, two dp inside its start edge on its middle line. */
    private fun groundPixel(tag: String): Color {
        val image = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        val density = compose.onNodeWithTag(tag).fetchSemanticsNode().layoutInfo.density.density
        return image[(2 * density).toInt(), image.height / 2]
    }

    /** WCAG 2.2 contrast, both colours measured as the page sees them. */
    private fun contrast(ink: Color, ground: Color): Double {
        val page = Color.White
        val g = ground.compositeOver(page)
        val f = ink.compositeOver(g)
        val a = f.luminance().toDouble()
        val b = g.luminance().toDouble()
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun near(a: Color, b: Color): Boolean =
        kotlin.math.abs(a.red - b.red) < 0.02f && kotlin.math.abs(a.green - b.green) < 0.02f &&
            kotlin.math.abs(a.blue - b.blue) < 0.02f
}