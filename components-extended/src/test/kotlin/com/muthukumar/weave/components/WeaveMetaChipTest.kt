package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveMetaChip: fine print with no ground, no padding of its own, and its icon on the caption's centre line. */
@RunWith(RobolectricTestRunner::class)
class WeaveMetaChipTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun metaChip() = compose.weaveSnapshot("WeaveMetaChip", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveMetaChip("Dec 11", icon = Weave.icons.calendar)
                WeaveMetaChip("Ada Lovelace")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveMetaChip("Overdue", icon = Weave.icons.warning, color = Weave.colors.dangerText)
                WeaveMetaChip("A long piece of meta text that ellipsizes")
            }
        }
    }

    /** No ground of its own: whatever colour the surface under the chip is, the chip lets it show through. */
    @Test
    fun theChipDrawsNoGround() {
        var page = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            page = Weave.colors.danger
            WeaveSurface(ground = Weave.colors.danger) {
                Box(Modifier.padding(Weave.space.space2)) {
                    WeaveMetaChip("Dec 11", Modifier.testTag("chip"), icon = Weave.icons.calendar)
                }
            }
        }
        val image = pixels("chip")
        // One dp below the chip's top edge, over the caption: above the letters, and inside the old pill's ground.
        val pixel = image[image.width / 2, (density() * 1).toInt()]
        assertTrue("the chip's own bounds are the red surface under it, not a ground: $pixel", near(pixel, page))
    }

    /** No horizontal padding either: without an icon the chip starts on its first letter. */
    @Test
    fun theChipStartsOnItsText() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveMetaChip("Dec 11", Modifier.testTag("chip"))
        }
        val chip = compose.onNodeWithTag("chip").getBoundsInRoot()
        val text = compose.onNodeWithText("Dec 11").getBoundsInRoot()
        assertEquals("no padding before the caption", 0f, (text.left - chip.left).value, 0.5f)
        assertEquals("and none after it", 0f, (chip.right - text.right).value, 0.5f)
    }

    /** The icon sits on the caption's centre line, and it takes no line of its own. */
    @Test
    fun theIconSitsOnTheCaptionsCentreLine() {
        var tint = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            tint = Weave.colors.textSecondary
            // At a 2.0 text size, an icon that is not centred would sit far above the middle of the line.
            Scaled(2f) {
                WeaveMetaChip("Dec 11", Modifier.testTag("chip"), icon = FullBox, color = Weave.colors.textSecondary)
            }
        }
        val image = pixels("chip")
        val icon = iconRows(image, tint)
        val centre = (icon.first + icon.last) / 2f
        val line = image.height / 2f
        assertTrue("the icon's middle is at $centre px, the line's at $line px", abs(centre - line) <= 1.5f)
        assertEquals(
            "the click is as tall as the caption alone: the icon adds no line",
            compose.onNodeWithTag("chip").getBoundsInRoot().height.value,
            compose.onNodeWithText("Dec 11").getBoundsInRoot().height.value,
            0.5f,
        )
    }

    /** A chip is a label, not a control: it says its text and takes no tap. */
    @Test
    fun theWordGlidesAllTheWayWhenTheIconLeaves() {
        var icon by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent { WeaveMetaChip("Dec 11", icon = if (icon) Weave.icons.calendar else null) }
        compose.mainClock.advanceTimeBy(500)
        icon = false
        fun word() = compose.onNodeWithText("Dec 11", useUnmergedTree = true).getBoundsInRoot().left.value
        val places = List(60) { compose.mainClock.advanceTimeByFrame(); word() }
        assertEquals(0f, places.last(), 0.5f)
        val lastStep = places.zipWithNext { a, b -> a - b }.last { it > 0.1f }
        assertTrue("it jumps $lastStep dp at the end: $places", lastStep < 3f)
    }

    @Test
    fun theChipPassesTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveMetaChip("Dec 11", icon = Weave.icons.calendar)
                WeaveMetaChip("Overdue", icon = Weave.icons.warning, color = Weave.colors.dangerText)
                WeaveMetaChip("Ada Lovelace")
            }
        }
        compose.assertWeaveA11y()
    }

    @Composable
    private fun Scaled(fontScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), content = content)
    }

    /** The rows of the icon's own ink in the chip's left 15dp, where only the icon can be. */
    private fun iconRows(image: PixelMap, tint: Color): IntRange {
        val limit = (15 * image.width / compose.onNodeWithTag("chip").getBoundsInRoot().width.value).toInt()
        val rows = (0 until image.height).filter { y ->
            (0 until minOf(limit, image.width)).any { x -> near(image[x, y], tint) }
        }
        assertTrue("the icon was not drawn", rows.isNotEmpty())
        return rows.first()..rows.last()
    }

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun density(): Float = compose.onNodeWithTag("chip").fetchSemanticsNode().layoutInfo.density.density

    private fun near(a: Color, b: Color): Boolean =
        abs(a.red - b.red) < 0.03f && abs(a.green - b.green) < 0.03f && abs(a.blue - b.blue) < 0.03f && a.alpha > 0.9f

    /** A picture that fills its 24-unit box edge to edge, so its ink is exactly the icon's box. */
    private val FullBox: ImageVector = ImageVector.Builder("full-box", 24.dp, 24.dp, 24f, 24f)
        .addPath(addPathNodes("M0,0 H24 V24 H0 Z"), fill = SolidColor(Color.Black))
        .build()
}