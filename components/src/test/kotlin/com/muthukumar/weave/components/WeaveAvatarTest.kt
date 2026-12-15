package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveAvatar: its monogram, its sizes, the picture, the presence dot and the change-photo button. */
@RunWith(RobolectricTestRunner::class)
class WeaveAvatarTest {
    @get:Rule val compose = createComposeRule()

    /** Every size with initials, and the names the initials have to survive: emoji, joined script, none, a picture. */
    @Test
    fun avatar() = compose.weaveSnapshot("WeaveAvatar", weaveVariants(TestThemes.all)) {
        val picture = remember { SplitPainter() }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                for (size in WeaveAvatarSize.entries) WeaveAvatar("Ada Lovelace", size = size)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                // Two words take the first letter of each; one word takes one; an emoji and a joined script are one
                // grapheme; no words at all is the person icon.
                WeaveAvatar("Grace Hopper")
                WeaveAvatar("🎉")
                WeaveAvatar("க்ஷ")
                WeaveAvatar(" ")
                WeaveAvatar("Ada Lovelace", picture = picture)
            }
        }
    }

    /** Every presence on the page, and the same dots on a raised card: the gap shows the card, not the page. */
    @Test
    fun presence() = compose.weaveSnapshot("WeaveAvatar/presence", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                for (state in WeavePresence.entries) WeaveAvatar("Ada Lovelace", presence = state)
            }
            WeaveSurface(ground = Weave.colors.surfaceRaised, shape = Weave.shapes.container) {
                Row(
                    Modifier.padding(Weave.space.space3),
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
                ) {
                    for (state in WeavePresence.entries) WeaveAvatar("Ada Lovelace", presence = state)
                }
            }
        }
    }

    /** The camera button on the sizes that can carry it. */
    @Test
    fun edit() = compose.weaveSnapshot("WeaveAvatar/edit", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
            WeaveAvatar("Ada Lovelace", size = WeaveAvatarSize.Md, onEdit = {})
            WeaveAvatar("Grace Hopper", size = WeaveAvatarSize.Lg, presence = WeavePresence.Online, onEdit = {})
            WeaveAvatar("Katherine Johnson", size = WeaveAvatarSize.Xl, onEdit = {})
        }
    }

    /** A picture at every size, cropped to its centre. */
    @Test
    fun picture() = compose.weaveSnapshot("WeaveAvatar/picture", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        val picture = remember { SplitPainter() }
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
            for (size in WeaveAvatarSize.entries) WeaveAvatar("Ada Lovelace", size = size, picture = picture)
        }
    }

    /** The initials are the first letters of the first and the last word, never of the middle ones. */
    @Test
    fun theInitialsAreTheFirstAndLastInitial() {
        assertEquals("AL", weaveAvatarInitials("Ada Byron Lovelace"))
        assertEquals("AL", weaveAvatarInitials("Ada Lovelace"))
        assertEquals("A", weaveAvatarInitials("Ada"))
        assertEquals("AL", weaveAvatarInitials("  ada   lovelace  "))
    }

    /** A grapheme is never cut in half: an emoji, a joined family, an Indic conjunct and an accent each stay whole. */
    @Test
    fun aGraphemeIsNeverCut() {
        assertEquals("🎉", weaveAvatarInitials("🎉"))
        assertEquals("🎉P", weaveAvatarInitials("🎉 Party"))
        assertEquals("👨‍👩‍👧N", weaveAvatarInitials("👨‍👩‍👧 Night"))
        // The conjunct is one letter, not "க்" and a leftover "ஷ".
        assertEquals("க்ஷ", weaveAvatarInitials("க்ஷ"))
        assertEquals("க்ஷN", weaveAvatarInitials("க்ஷ Night"))
        // A decomposed accent belongs to its letter, which is not joined to the letter after it.
        assertEquals("e\u0301".uppercase(), weaveAvatarInitials("e\u0301clair"))
    }

    /** A vowel sign belongs to its own letter: only a joining mark takes the next letter with it. */
    @Test
    fun aVowelSignDoesNotTakeTheNextLetter() {
        assertEquals("மீ", weaveAvatarInitials("மீனா"))
        assertEquals("சுர", weaveAvatarInitials("சுந்தர் ரவி"))
        assertEquals("सु", weaveAvatarInitials("सुनील"))
        assertEquals("ஸ்ரீ", weaveAvatarInitials("ஸ்ரீதர்"))
        assertEquals("प्रि", weaveAvatarInitials("प्रिया"))
    }

    /** Brackets and quotes are not initials, and a phone number is nobody's monogram. */
    @Test
    fun onlyLettersMakeInitials() {
        assertEquals("PW", weaveAvatarInitials("Priya (Work)"))
        assertEquals("P", weaveAvatarInitials("Priya -"))
        assertEquals("T7", weaveAvatarInitials("Team 7"))
        assertEquals("", weaveAvatarInitials("+91 98765 43210"))
        assertEquals("", weaveAvatarInitials("..."))
    }

    /** Wide initials are drawn smaller, inside the circle: never an ellipsis, never over the edge. */
    @Test
    fun wideInitialsFitTheCircle() {
        for (name in listOf("க்ஷ", "W M", "👨‍👩‍👧 👨‍👩‍👧", "ஸ்ரீதர் ஸ்ரீ")) assertTrue("$name has initials", weaveAvatarInitials(name).isNotEmpty())
        var name by mutableStateOf("W M")
        compose.setWeaveContent(reduceMotion = true) { WeaveAvatar(name, Modifier.testTag("avatar"), color = Weave.colors.background) }
        for (next in listOf("W M", "க்ஷ", "ஸ்ரீதர் ஸ்ரீ")) {
            name = next
            compose.waitForIdle()
            val image = pixels("avatar")
            val ground = image[image.width / 2, 2]
            val inked = (0 until image.width).filter { x -> (0 until image.height).any { y -> !closeTo(image[x, y], ground) && inside(x, y, image.width) } }
            assertTrue("$next draws something", inked.isNotEmpty())
            val left = inked.first().toFloat() / image.width
            val right = 1f - (inked.last() + 1f) / image.width
            assertTrue("$next is in the middle of its circle: $left and $right", left > 0.1f && abs(left - right) < 0.08f)
        }
    }

    /** Well inside the circle, away from its soft edge. */
    private fun inside(x: Int, y: Int, size: Int): Boolean {
        val r = size / 2f
        return hypot(x + 0.5f - r, y + 0.5f - r) < r - 2f
    }

    /** A name with no words has no initials, which is what draws the person icon instead. */
    @Test
    fun aNameWithNoWordsHasNoInitials() {
        assertEquals("", weaveAvatarInitials(""))
        assertEquals("", weaveAvatarInitials("   "))
        assertEquals("", weaveAvatarInitials("\n\t "))
    }

    /** The text size is 40% of the diameter, so a capital (0.7 of its text size) is about 28% of the circle. */
    @Test
    fun theInitialsAreSizedByTheDiameter() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAvatar("Ada Lovelace", Modifier.testTag("avatar"), color = Weave.colors.background)
        }
        val image = pixels("avatar")
        val rows = inkRows(image)
        val ratio = (rows.last - rows.first + 1).toFloat() / image.height
        assertTrue("the capitals are ${"%.2f".format(ratio)} of the diameter, not 0.28", abs(ratio - 0.28f) <= 0.04f)
    }

    /** A reader's 2.0 text size grows the words beside the avatar and leaves the monogram exactly as it was. */
    @Test
    fun theInitialsDoNotGrowWithTheFontScale() {
        var md = 0f
        compose.setWeaveContent(reduceMotion = true) {
            md = Weave.size.avatarMd.value
            Row(verticalAlignment = Alignment.CenterVertically) {
                Scaled(1f) { WeaveAvatar("Ada Lovelace", Modifier.testTag("one"), color = Weave.colors.background) }
                Box(Modifier.size(Weave.space.space2))
                Scaled(2f) { WeaveAvatar("Ada Lovelace", Modifier.testTag("two"), color = Weave.colors.background) }
            }
        }
        val one = inkRows(pixels("one"))
        val two = inkRows(pixels("two"))
        assertTrue(
            "the monogram keeps its height at font 2.0: ${one.last - one.first} then ${two.last - two.first} px",
            abs((one.last - one.first) - (two.last - two.first)) <= 1,
        )
        val node = compose.onNodeWithTag("one").fetchSemanticsNode()
        assertEquals(
            "and the avatar keeps its size at font 2.0",
            node.size,
            compose.onNodeWithTag("two").fetchSemanticsNode().size,
        )
        assertEquals("and both are the Md token", md, node.size.width / node.layoutInfo.density.density, 1f)
    }

    /** The name is said once, the presence after it, with or without a picture, and the initials are never said. */
    @Test
    fun theNameIsReadOnceAndTheInitialsNever() {
        compose.setWeaveContent {
            val picture = remember { SplitPainter() }
            Row {
                WeaveAvatar("Ada Lovelace", presence = WeavePresence.Online)
                WeaveAvatar("Grace Hopper", picture = picture)
            }
        }
        assertEquals(
            "the name and its presence are one node",
            1,
            compose.onAllNodesWithContentDescription("Ada Lovelace, Online").fetchSemanticsNodes().size,
        )
        assertEquals(
            "a picture adds no second node saying the name",
            1,
            compose.onAllNodesWithContentDescription("Grace Hopper", useUnmergedTree = true).fetchSemanticsNodes().size,
        )
        assertTrue("the initials are never read", compose.onAllNodesWithText("AL").fetchSemanticsNodes().isEmpty())
        assertTrue("the initials are never read", compose.onAllNodesWithText("GH").fetchSemanticsNodes().isEmpty())
        compose.assertWeaveA11y()
    }

    /** Every presence reaches TalkBack in words, and no presence says nothing extra. */
    @Test
    fun thePresenceIsReadAfterTheName() {
        val expected = mapOf(
            WeavePresence.None to "Ada Lovelace",
            WeavePresence.Online to "Ada Lovelace, Online",
            WeavePresence.Away to "Ada Lovelace, Away",
            WeavePresence.Busy to "Ada Lovelace, Busy",
            WeavePresence.Offline to "Ada Lovelace, Offline",
        )
        compose.setWeaveContent {
            Column {
                for (state in WeavePresence.entries) WeaveAvatar("Ada Lovelace", presence = state)
            }
        }
        for ((state, words) in expected) {
            assertEquals(
                "$state is said after the name",
                1,
                compose.onAllNodesWithContentDescription(words).fetchSemanticsNodes().size,
            )
        }
    }

    /** The camera button says what it does, takes a 48dp target and leaves the avatar's own size alone. */
    @Test
    fun theCameraButtonSaysWhatItDoesAndTakes48dp() {
        compose.setWeaveContent {
            WeaveAvatar("Ada Lovelace", Modifier.testTag("avatar"), onEdit = {})
        }
        val button = compose.onNodeWithContentDescription("Change photo")
        button.assertHasClickAction()
        val node = button.fetchSemanticsNode()
        val density = node.layoutInfo.density.density
        assertEquals("the target is 48dp wide", 48f, node.size.width / density, 0.5f)
        assertEquals("and 48dp tall", 48f, node.size.height / density, 0.5f)
        val target = button.getBoundsInRoot()
        val avatar = compose.onNodeWithTag("avatar").getBoundsInRoot()
        assertEquals("the avatar stays 40dp", 40f, avatar.width.value, 1f)
        assertTrue(
            "the 48dp target is not clipped by the avatar: it reaches past the avatar's corner",
            target.right > avatar.right && target.bottom > avatar.bottom,
        )
        compose.assertWeaveA11y()
    }

    /** Two quick taps on the camera are two edits: nothing swallows the second press. */
    @Test
    fun theCameraButtonCallsOnEdit() {
        var edits = 0
        compose.setWeaveContent {
            WeaveAvatar("Ada Lovelace", size = WeaveAvatarSize.Lg, onEdit = { edits++ })
        }
        val button = compose.onNodeWithContentDescription("Change photo")
        button.performClick()
        button.performClick()
        assertEquals("two taps, two edits", 2, edits)
    }

    /** Every state of the avatar passes the accessibility rules: presence, a picture, the button, no name. */
    @Test
    fun everyAvatarStatePassesTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            val picture = remember { SplitPainter() }
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    for (state in WeavePresence.entries) WeaveAvatar("Ada Lovelace", presence = state)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    WeaveAvatar("Ada Lovelace", size = WeaveAvatarSize.Lg, onEdit = {})
                    WeaveAvatar("Grace Hopper", size = WeaveAvatarSize.Lg, presence = WeavePresence.Busy, onEdit = {})
                    WeaveAvatar("Katherine Johnson", picture = picture)
                    WeaveAvatar(" ", picture = picture)
                }
            }
        }
        compose.assertWeaveA11y()
    }

    /** Under reduce motion the dot is at its full size on the frame it arrives; movement snaps. */
    @Test
    fun thePresenceDotAppearsAtFullSizeUnderReduceMotion() {
        var state by mutableStateOf(WeavePresence.None)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAvatar("Ada Lovelace", Modifier.testTag("avatar"), size = WeaveAvatarSize.Lg, presence = state)
        }
        val drawing = arrival { state = it }.dropWhile { it == 0 }
        assertTrue("the dot is drawn", drawing.isNotEmpty())
        assertTrue("full size at once: $drawing", drawing.indexOf(drawing.max()) <= 2)
    }

    /** With motion on it grows into place over several frames instead of popping. */
    @Test
    fun thePresenceDotGrowsIntoPlaceWithMotionOn() {
        var state by mutableStateOf(WeavePresence.None)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveAvatar("Ada Lovelace", Modifier.testTag("avatar"), size = WeaveAvatarSize.Lg, presence = state)
        }
        val counts = arrival { state = it }
        assertTrue("it grows over several frames: $counts", counts.indexOf(counts.max()) > 2)
    }

    /** A presence change in the middle of the dot's arrival ends on the new colour: no stale dot is left behind. */
    @Test
    fun aPresenceChangeMidFadeEndsOnTheNewColour() {
        var state by mutableStateOf(WeavePresence.None)
        var danger = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            danger = Weave.colors.danger
            WeaveAvatar("Ada Lovelace", Modifier.testTag("avatar"), size = WeaveAvatarSize.Lg, presence = state)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { state = WeavePresence.Online }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        // Busy before the first colour has settled.
        compose.runOnIdle { state = WeavePresence.Busy }
        compose.mainClock.advanceTimeBy(2_000)
        val dot = at(pixels("avatar"), 56f - RIM * 56f, 56f - RIM * 56f, 56f)
        assertTrue("the dot ends on the danger colour: $dot", closeTo(dot, danger))
    }

    /**
     * The gap round the dot is cut out of the avatar, so it shows whatever ground the avatar sits on. The same avatar
     * on the page and on a red card shows two different gaps; a ring painted in the page colour would show one.
     */
    @Test
    fun theGapRoundTheDotShowsTheGroundUnderTheAvatar() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                WeaveAvatar(
                    "Ada Lovelace",
                    Modifier.testTag("page"),
                    size = WeaveAvatarSize.Lg,
                    presence = WeavePresence.Online,
                )
                WeaveSurface(ground = Weave.colors.danger, shape = Weave.shapes.container) {
                    Box(Modifier.padding(Weave.space.space3)) {
                        WeaveAvatar(
                            "Ada Lovelace",
                            Modifier.testTag("card"),
                            size = WeaveAvatarSize.Lg,
                            presence = WeavePresence.Online,
                        )
                    }
                }
            }
        }
        val gap = 56f - RIM * 56f - 8f * 0.7071f
        val onPage = at(pixels("page"), gap, gap, 56f)
        val onCard = at(pixels("card"), gap, gap, 56f)
        assertNotEquals("the gap follows the ground it is cut out of: $onPage and $onCard", onPage, onCard)
    }

    /** Right to left, the dot hangs on the start of the avatar, mirrored, and not left on the end side. */
    @Test
    fun theDotHangsOnTheOtherSideInRightToLeft() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        var success = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            success = Weave.colors.success
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                WeaveAvatar(
                    "Ada Lovelace",
                    Modifier.testTag("avatar"),
                    size = WeaveAvatarSize.Lg,
                    presence = WeavePresence.Online,
                )
            }
        }
        val end = 56f - RIM * 56f
        val start = RIM * 56f
        assertTrue("in LTR the dot is on the end side", closeTo(at(pixels("avatar"), end, end, 56f), success))
        direction = LayoutDirection.Rtl
        compose.waitForIdle()
        assertTrue("in RTL the dot mirrors to the start side", closeTo(at(pixels("avatar"), start, end, 56f), success))
        assertTrue("and the end side is empty", !closeTo(at(pixels("avatar"), end, end, 56f), success))
    }

    /** A picture that arrives late fades in over the initials: the change passes through several frames. */
    @Test
    fun aPictureThatArrivesLateCrossFadesOverTheInitials() {
        val painter = SplitPainter()
        var picture: Painter? by mutableStateOf(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveAvatar("Ada Lovelace", Modifier.testTag("avatar"), size = WeaveAvatarSize.Lg, picture = picture)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { picture = painter }
        // The picture's own band, beside the initials: its colour is the blend of the picture and the monogram's ground.
        val blends = LinkedHashSet<Color>()
        repeat(100) {
            // Four-millisecond samples: the enter spring is quick, and a hard cut would show as one step.
            compose.mainClock.advanceTimeBy(4)
            blends += at(pixels("avatar"), 56f * 0.3f, 56f / 2f, 56f)
        }
        assertTrue("the picture fades in through more than four frames: ${blends.size}", blends.size > 4)
    }

    /** Drives the presence in and returns the dot's drawn width on every frame of its arrival. */
    private fun arrival(show: (WeavePresence) -> Unit): List<Int> {
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { show(WeavePresence.Online) }
        val widths = mutableListOf<Int>()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            widths += dotWidth(pixels("avatar"))
        }
        return widths
    }

    /** How wide the dot is drawn: the columns holding a green pixel, which the page's greys and the monogram never do. */
    private fun dotWidth(image: PixelMap): Int {
        val columns = (0 until image.width).filter { x ->
            (0 until image.height).any { y -> isDot(image[x, y]) }
        }
        return if (columns.isEmpty()) 0 else columns.last() - columns.first() + 1
    }

    @Composable
    private fun Scaled(fontScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), content = content)
    }

    /** Rows of the image that hold a dark, opaque pixel: the monogram, drawn in `text` on a page-coloured ground. */
    private fun inkRows(image: PixelMap): IntRange {
        val rows = (0 until image.height).filter { y ->
            (0 until image.width).any { x ->
                val pixel = image[x, y]
                pixel.alpha > 0.9f && pixel.red < 0.5f && pixel.green < 0.5f && pixel.blue < 0.5f
            }
        }
        assertTrue("no ink was drawn in the avatar", rows.isNotEmpty())
        return rows.first()..rows.last()
    }

    /** The pixel at a point given in dp from the avatar's start edge. */
    private fun at(image: PixelMap, x: Float, y: Float, diameter: Float): Color {
        val scale = image.width / diameter
        return image[(x * scale).toInt().coerceIn(0, image.width - 1), (y * scale).toInt().coerceIn(0, image.height - 1)]
    }

    private fun closeTo(a: Color, b: Color): Boolean =
        abs(a.red - b.red) < 0.02f && abs(a.green - b.green) < 0.02f &&
            abs(a.blue - b.blue) < 0.02f && abs(a.alpha - b.alpha) < 0.02f

    /** The box the dot is drawn in, in pixels: the pixels of its own green. */
    private fun dotBox(image: PixelMap): IntRect {
        val columns = (0 until image.width).filter { x ->
            (0 until image.height).any { y -> isDot(image[x, y]) }
        }
        val rows = (0 until image.height).filter { y ->
            (0 until image.width).any { x -> isDot(image[x, y]) }
        }
        assertTrue("the dot was not drawn", columns.isNotEmpty() && rows.isNotEmpty())
        return IntRect(columns.first(), rows.first(), columns.last(), rows.last())
    }

    /** A green pixel of the dot's colour, at whatever alpha the fade has reached. */
    private fun isDot(pixel: Color): Boolean =
        pixel.alpha > 0.02f && pixel.green - pixel.red > 0.02f && pixel.green - pixel.blue > 0.02f

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    /** A 2:1 picture: cropped to its centre in a round avatar, the two bands keep their middle. */
    private class SplitPainter : Painter() {
        override val intrinsicSize: Size = Size(200f, 100f)

        override fun DrawScope.onDraw() {
            drawRect(Color(0xFF2D6FC4))
            drawRect(Color(0xFFD3961C), topLeft = Offset(size.width / 2f, 0f), size = Size(size.width / 2f, size.height))
        }
    }

    /** The 45° point of the rim, as a fraction of the diameter: where the dot hangs. */
    private val RIM = 0.1464f
}