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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveAvatarStack: counting, the cut-out gap, one spoken node, motion and right-to-left. */
@RunWith(RobolectricTestRunner::class)
class WeaveAvatarStackTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun stack() =
        compose.weaveSnapshot("WeaveAvatarStack", weaveVariants(TestThemes.all)) {
            val picture = remember { SplitPainter() }
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveAvatarStack(listOf("Priya Raman", "Anil Sharma", "Meera Nair"))
                WeaveAvatarStack(listOf("Priya Raman", "Anil Sharma", "Meera Nair"), size = WeaveAvatarSize.Md, pictures = listOf(picture, null, picture))
                WeaveAvatarStack(listOf("Priya Raman", "Anil Sharma", "Meera Nair"), size = WeaveAvatarSize.Lg)
                WeaveAvatarStack(listOf("Priya Raman", "Anil Sharma", "Meera Nair", "Kiran Rao"), max = 4, total = 9)
                WeaveAvatarStack(listOf("Priya Raman"))
                WeaveAvatarStack(
                    listOf("முத்து குமார்", "अनिल शर्मा", "Priya Raman"),
                    size = WeaveAvatarSize.Md,
                    max = 3,
                    total = 12,
                )
            }
        }

    @Test
    fun stackOnThreeGrounds() =
        compose.weaveSnapshot("WeaveAvatarStack_grounds", weaveVariants(TestThemes.all)) {
            val names = listOf("Priya Raman", "Anil Sharma", "Meera Nair", "Kiran Rao")
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveAvatarStack(names, max = 3, total = 7)
                WeaveSurface(shape = Weave.shapes.container, ground = Weave.colors.surface) {
                    Box(Modifier.padding(Weave.space.cardInset)) { WeaveAvatarStack(names, max = 3, total = 7) }
                }
                WeaveSurface(shape = Weave.shapes.container, ground = Weave.colors.accent, contentColor = Weave.colors.onAccent) {
                    Box(Modifier.padding(Weave.space.cardInset)) { WeaveAvatarStack(names, max = 3, total = 7) }
                }
            }
        }

    @Test
    fun stackFocus() =
        compose.weaveKeyboardFocusSnapshot("WeaveAvatarStack_focus", "stack", TestThemes.all) {
            WeaveAvatarStack(
                listOf("Priya Raman", "Anil Sharma", "Meera Nair"),
                Modifier.testTag("stack"),
                onClick = {},
            )
        }

    /** max counts every face, the "+N" tile is total minus the faces shown, and a lone "+1" becomes a face. */
    @Test
    fun countingNeverShowsPlusZeroOrAPromotablePlusOne() {
        // (names, total, max) -> (faces shown, overflow on the tile)
        val cases = listOf(
            Triple(0, 0, 4) to (0 to 0),
            Triple(0, 5, 4) to (0 to 5),
            Triple(0, 1, 4) to (0 to 1),
            Triple(1, 1, 4) to (1 to 0),
            Triple(3, 3, 4) to (3 to 0),
            Triple(3, 4, 4) to (3 to 1),
            Triple(4, 4, 4) to (4 to 0),
            Triple(5, 5, 4) to (5 to 0),
            Triple(5, 9, 4) to (4 to 5),
            Triple(4, 5, 4) to (4 to 1),
            Triple(2, 10, 4) to (2 to 8),
            Triple(2, 1000, 4) to (2 to 998),
            Triple(5, 2, 4) to (5 to 0),
            Triple(5, 0, 4) to (5 to 0),
            Triple(3, -1, 4) to (3 to 0),
            Triple(3, 9, 0) to (1 to 8),
            Triple(3, 9, -2) to (1 to 8),
            Triple(1, 1, 0) to (1 to 0),
            Triple(4, 4, 1) to (1 to 3),
            Triple(4, 9, 1) to (1 to 8),
            Triple(2, 2, 1) to (2 to 0),
        )
        for ((input, expected) in cases) {
            val (names, total, max) = input
            val count = avatarStackCount(names, total, max)
            assertEquals("faces for names=$names total=$total max=$max", expected.first, count.facesShown)
            assertEquals("overflow for names=$names total=$total max=$max", expected.second, count.overflow)
            assertTrue("never a negative tile", count.overflow >= 0)
            assertTrue("the tile is never +0/+1 when a named face could stand there", count.overflow != 1 || count.facesShown == names)
        }
    }

    /** "+999" fits the tile; anything larger reads "999+". */
    @Test
    fun theOverflowTextFitsTheTile() {
        assertEquals("", avatarStackOverflowText(0))
        assertEquals("", avatarStackOverflowText(-3))
        assertEquals("+1", avatarStackOverflowText(1))
        assertEquals("+9", avatarStackOverflowText(9))
        assertEquals("+999", avatarStackOverflowText(999))
        assertEquals("999+", avatarStackOverflowText(1000))
        assertEquals("999+", avatarStackOverflowText(1_240_500))
    }

    /** Two names at most, then the count against total; blanks count among the others, never as silence. */
    @Test
    fun theSpokenDescriptionCountsAgainstTotal() {
        assertEquals("", avatarStackDescription(emptyList(), 0))
        assertEquals("Ana", avatarStackDescription(listOf("Ana"), 1))
        assertEquals("Ana and Ben", avatarStackDescription(listOf("Ana", "Ben"), 2))
        assertEquals("Ana, Ben and 1 other", avatarStackDescription(listOf("Ana", "Ben", "Cid"), 3))
        assertEquals("Ana, Ben and 5 others", avatarStackDescription(listOf("Ana", "Ben", "Cid"), 7))
        assertEquals("Ana and 5 others", avatarStackDescription(listOf("Ana"), 6))
        assertEquals("5 others", avatarStackDescription(emptyList(), 5))
        assertEquals("1 other", avatarStackDescription(emptyList(), 1))
        assertEquals("Ben and 1 other", avatarStackDescription(listOf("", "Ben"), 2))
        assertEquals("Ben, Cara and 1 other", avatarStackDescription(listOf("  ", "Ben", "Cara"), 3))
        // Three faces are shown, so three people are told, whatever the total says.
        assertEquals("Ana, Ben and 1 other", avatarStackDescription(listOf("Ana", "Ben", "Cid"), 1))
        assertEquals("Ana and 998 others", avatarStackDescription(listOf("Ana"), 999))
        assertEquals("1 other", avatarStackDescription(listOf(" "), 1))
    }

    /** One node says the whole stack, however many faces it drew; the faces and initials are never read separately. */
    @Test
    fun theWholeStackIsOneSpokenNode() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                WeaveAvatarStack(listOf("Ana Kapoor", "Ben Rao", "Cid Menon"), Modifier.testTag("one"), total = 8)
                WeaveAvatarStack(listOf("Dev Patel"), Modifier.testTag("two"))
                WeaveAvatarStack(listOf("", "Esha Ali"), Modifier.testTag("three"), total = 4)
            }
        }
        assertEquals(1, compose.onAllNodesWithContentDescription("Ana Kapoor, Ben Rao and 6 others").fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithContentDescription("Dev Patel").fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithContentDescription("Esha Ali and 3 others").fetchSemanticsNodes().size)
        assertTrue("no face name is read on its own", compose.onAllNodesWithContentDescription("Ana Kapoor").fetchSemanticsNodes().isEmpty())
        compose.assertWeaveA11y()
    }

    /** With onClick the stack is one button with a 48dp target; without it, it has no tap at all. */
    @Test
    fun clickableStackIsOneButtonWith48dpAndTapTwiceCountsTwice() {
        var taps = 0
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                WeaveAvatarStack(listOf("Ana Kapoor"), Modifier.testTag("tap"), onClick = { taps++ })
                WeaveAvatarStack(listOf("Ben Rao", "Cid Menon"), Modifier.testTag("plain"))
            }
        }
        val tap = compose.onNodeWithTag("tap")
        tap.assertHasClickAction()
        val node = tap.fetchSemanticsNode()
        val density = node.layoutInfo.density.density
        assertTrue("the target is at least 48dp wide: ${node.size.width / density}", node.size.width / density >= 47.5f)
        assertTrue("and at least 48dp tall: ${node.size.height / density}", node.size.height / density >= 47.5f)
        tap.performClick()
        tap.performClick()
        assertEquals("two quick taps act twice", 2, taps)
        val plainConfig = compose.onNodeWithTag("plain").fetchSemanticsNode().config
        assertTrue(
            "without onClick there is no click action",
            plainConfig.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick) == null,
        )
        compose.assertWeaveA11y()
    }

    /** Empty, max 0 and a negative total render something sensible instead of crashing or showing a tile. */
    @Test
    fun awkwardCountsRenderWithoutCrashing() {
        var names by mutableStateOf(listOf("Ana Kapoor", "Ben Rao"))
        var total by mutableStateOf(2)
        var max by mutableStateOf(4)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAvatarStack(names, Modifier.testTag("stack"), max = max, total = total)
        }
        for ((nextNames, nextTotal, nextMax) in listOf(
            Triple(emptyList<String>(), 0, 4),
            Triple(emptyList<String>(), 6, 4),
            Triple(listOf("Ana Kapoor"), 1, 0),
            Triple(listOf("Ana Kapoor", "Ben Rao", "Cid Menon"), -2, 4),
            Triple(listOf("Ana Kapoor", "Ben Rao", "Cid Menon"), 1, 4),
            Triple(listOf("Ana Kapoor"), 5000, -1),
        )) {
            names = nextNames
            total = nextTotal
            max = nextMax
            compose.waitForIdle()
            val bounds = compose.onNodeWithTag("stack").getBoundsInRoot()
            assertTrue("the stack stays on screen for $nextNames/$nextTotal/$nextMax: $bounds", bounds.height.value >= 0f)
        }
        compose.assertWeaveA11y()
    }

    /** The gap between faces is cut out: it shows a red ground through the stack on a card, and the page on the page. */
    @Test
    fun theGapBetweenFacesShowsTheGroundUnderTheStack() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                WeaveAvatarStack(listOf("Ana Kapoor", "Ben Rao"), Modifier.testTag("page"), size = WeaveAvatarSize.Md)
                WeaveSurface(shape = Weave.shapes.container, ground = Weave.colors.danger) {
                    Box(Modifier.padding(12.dp)) {
                        WeaveAvatarStack(listOf("Ana Kapoor", "Ben Rao"), Modifier.testTag("card"), size = WeaveAvatarSize.Md)
                    }
                }
            }
        }
        // Md is 40dp: centres 20 and 48 (step 28). The gap point sits 21dp from the first centre, inside the cut.
        val onPage = at(pixels("page"), 41f, 20f, 68f, 40f)
        val onCard = at(pixels("card"), 41f, 20f, 68f, 40f)
        assertNotEquals("the gap follows the ground: $onPage and $onCard", onPage, onCard)
    }

    /** In LTR the first person stands at the left and on top; in RTL at the right, mirrored. */
    @Test
    fun theFirstPersonIsFirstAndOnTopInBothDirections() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        var first = Color.Unspecified
        var second = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            first = Weave.colors.paletteColor("Ana Kapoor".hashCode())
            second = Weave.colors.paletteColor("Ben Rao".hashCode())
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                WeaveAvatarStack(listOf("Ana Kapoor", "Ben Rao"), Modifier.testTag("stack"), size = WeaveAvatarSize.Md)
            }
        }
        // Near the top of a face the colour is the face ground, clear of the initials and the overlap.
        val leftTop = at(pixels("stack"), 20f, 4f, 68f, 40f)
        val rightTop = at(pixels("stack"), 48f, 36f, 68f, 40f)
        assertTrue("in LTR the first face is at the left: $leftTop vs $first", closeTo(leftTop, first))
        assertTrue("in LTR the second face shows at the right-bottom: $rightTop vs $second", closeTo(rightTop, second))
        direction = LayoutDirection.Rtl
        compose.waitForIdle()
        val rightTopRtl = at(pixels("stack"), 48f, 4f, 68f, 40f)
        assertTrue("in RTL the first face mirrors to the right: $rightTopRtl vs $first", closeTo(rightTopRtl, first))
    }

    /** Adding and removing a person glides the others over several frames; the first frame does not move. */
    @Test
    fun addingAndRemovingAManMovesTheOthersWithMotion() {
        var names by mutableStateOf(listOf("Ana Kapoor", "Ben Rao"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveAvatarStack(names, Modifier.testTag("stack"), size = WeaveAvatarSize.Md)
        }
        compose.mainClock.advanceTimeByFrame()
        val settled = compose.onNodeWithTag("stack").getBoundsInRoot().width.value
        compose.runOnIdle { names = listOf("Ana Kapoor", "Ben Rao", "Cid Menon") }
        val growing = mutableListOf<Float>()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            growing += compose.onNodeWithTag("stack").getBoundsInRoot().width.value
        }
        assertTrue("the width grows through several frames: $growing", growing.filter { it > settled + 0.5f }.size > 1 && growing.toSet().size > 4)
        assertEquals("and ends one step wider", settled + 28f, growing.last(), 1f)
        compose.runOnIdle { names = listOf("Ana Kapoor", "Cid Menon") }
        val shrinking = mutableListOf<Float>()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            shrinking += compose.onNodeWithTag("stack").getBoundsInRoot().width.value
        }
        assertTrue("removing the middle face moves the last one through several widths: $shrinking", shrinking.toSet().size > 4)
        assertEquals("and ends back at the settled width", settled, shrinking.last(), 1f)
    }

    /** Under reduce motion an added face is at its end place on the first frames, with no glide to sample. */
    @Test
    fun addingUnderReduceMotionSnapsToTheEndPlace() {
        var names by mutableStateOf(listOf("Ana Kapoor", "Ben Rao"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAvatarStack(names, Modifier.testTag("stack"), size = WeaveAvatarSize.Md)
        }
        compose.mainClock.advanceTimeByFrame()
        val settled = compose.onNodeWithTag("stack").getBoundsInRoot().width.value
        compose.runOnIdle { names = listOf("Ana Kapoor", "Ben Rao", "Cid Menon") }
        val widths = mutableListOf<Float>()
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            widths += compose.onNodeWithTag("stack").getBoundsInRoot().width.value
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        val width = compose.onNodeWithTag("stack").getBoundsInRoot().width.value
        assertTrue("no glide is sampled under reduce motion: $widths", widths.toSet().size <= 2)
        assertEquals("the end width is reached at once and stays there", settled + 28f, width, 1f)
    }

    /** A change in the middle of the glide retargets cleanly and lands on the new count. */
    @Test
    fun aChangeMidGlideEndsOnTheNewCount() {
        var names by mutableStateOf(listOf("Ana Kapoor", "Ben Rao"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveAvatarStack(names, Modifier.testTag("stack"), size = WeaveAvatarSize.Md)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { names = listOf("Ana Kapoor", "Ben Rao", "Cid Menon", "Dev Patel") }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { names = listOf("Ana Kapoor") }
        compose.mainClock.advanceTimeBy(3_000)
        compose.waitForIdle()
        val width = compose.onNodeWithTag("stack").getBoundsInRoot().width.value
        assertEquals("one face is 40dp at the end", 40f, width, 1f)
        assertEquals(1, compose.onAllNodesWithContentDescription("Ana Kapoor").fetchSemanticsNodes().size)
    }

    /** Every stack state passes the accessibility rules together. */
    @Test
    fun everyStackStatePassesTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            val picture = remember { SplitPainter() }
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveAvatarStack(listOf("Ana Kapoor", "Ben Rao", "Cid Menon", "Dev Patel"), max = 4, total = 42)
                WeaveAvatarStack(listOf("Ana Kapoor"), onClick = {})
                WeaveAvatarStack(listOf("முத்து குமார்", "अनिल शर्मा"), pictures = listOf(picture, picture), size = WeaveAvatarSize.Lg)
                WeaveAvatarStack(emptyList())
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    WeaveAvatarStack(listOf("Ana Kapoor", "Ben Rao"), size = WeaveAvatarSize.Xs)
                    WeaveAvatarStack(listOf("Ana Kapoor", "Ben Rao"), size = WeaveAvatarSize.Xl, max = 1, total = 1000)
                }
            }
        }
        compose.assertWeaveA11y()
    }

    /** A 2:1 picture: blue over gold bands, so a cropped face is easy to recognise. */
    private class SplitPainter : Painter() {
        override val intrinsicSize: Size = Size(200f, 100f)

        override fun DrawScope.onDraw() {
            drawRect(Color(0xFF2D6FC4))
            drawRect(Color(0xFFD3961C), topLeft = Offset(size.width / 2f, 0f), size = Size(size.width / 2f, size.height))
        }
    }

    @Composable
    private fun ScaledUnused(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), content = content)
    }

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    /** The pixel at a point in dp inside a node of the given dp size. */
    private fun at(image: PixelMap, x: Float, y: Float, widthDp: Float, heightDp: Float): Color {
        val px = (x / widthDp * image.width).toInt().coerceIn(0, image.width - 1)
        val py = (y / heightDp * image.height).toInt().coerceIn(0, image.height - 1)
        return image[px, py]
    }

    private fun closeTo(a: Color, b: Color): Boolean =
        abs(a.red - b.red) < 0.04f && abs(a.green - b.green) < 0.04f && abs(a.blue - b.blue) < 0.04f && abs(a.alpha - b.alpha) < 0.04f

    /** `max` is faces; the tile comes after them, and gives its room to the last person rather than say "+1". */
    @Test
    fun maxCountsFacesNotTheTile() {
        assertEquals(AvatarStackCount(4, 5), avatarStackCount(namesSize = 9, total = 9, max = 4))
        assertEquals(AvatarStackCount(5, 0), avatarStackCount(namesSize = 5, total = 5, max = 4))
        assertEquals(AvatarStackCount(1, 8), avatarStackCount(namesSize = 9, total = 9, max = 0))
    }

    /** Someone in the middle leaves: the next face slides into that place in sight, never cut away under them. */
    @Test
    fun theNextFaceStaysInSightWhileTheOneBeforeItLeaves() {
        var names by mutableStateOf(listOf("Ana Kapoor", "Ben Rao", "Ben Rao"))
        var ground = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            ground = Weave.colors.background
            // Someone with the colour of the one who leaves: then what is seen of both is one number.
            val like = Weave.colors.paletteColor("Ben Rao".hashCode())
            val twin = (0..999).map { "Cid $it" }.first { Weave.colors.paletteColor(it.hashCode()) == like }
            Box(Modifier.testTag("ground").size(120.dp, 40.dp)) {
                WeaveAvatarStack(names.mapIndexed { index, name -> if (index == names.lastIndex) twin else name }, size = WeaveAvatarSize.Md)
            }
        }
        fun seen(): Float {
            val pixels = compose.onNodeWithTag("ground").captureToImage().toPixelMap()
            var sum = 0f
            for (x in 0 until pixels.width) for (y in 0 until pixels.height) {
                val p = pixels[x, y]
                sum += maxOf(abs(p.red - ground.red), abs(p.green - ground.green), abs(p.blue - ground.blue))
            }
            return sum
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.runOnIdle { names = listOf("Ana Kapoor", "Ben Rao") }
        val frames = (0 until 60).map { compose.mainClock.advanceTimeByFrame(); seen() }
        assertTrue("a hole opens: $frames", frames.min() > frames.last() * 0.85f)
    }
}
