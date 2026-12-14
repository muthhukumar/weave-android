package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlin.math.hypot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveBadgedBox: what it draws, what it says, and the room it does not take. */
@RunWith(RobolectricTestRunner::class)
class WeaveBadgedBoxTest {
    @get:Rule val compose = createComposeRule()

    /**
     * The badge sheet: no badge, a dot, one, three, more than ninety-nine, and a count on an avatar-sized
     * content — one cell per theme, mode and font scale.
     */
    @Test
    fun badgedBox() = compose.weaveSnapshot("WeaveBadgedBox", weaveVariants(TestThemes.all)) {
        // Padded, so the badges that hang over an edge stay inside the captured box: they take no room.
        Column(
            Modifier.padding(Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
        ) {
            // Generous gaps: at font scale 2 the pills grow, and a badge hangs past its icon.
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space14), verticalAlignment = Alignment.CenterVertically) {
                WeaveBadgedBox(null) { WeaveIcon(Weave.icons.bell, "Alerts") }
                WeaveBadgedBox(WeaveBadgeValue.Dot) { WeaveIcon(Weave.icons.bell, "Alerts") }
                WeaveBadgedBox(WeaveBadgeValue.Count(1)) { WeaveIcon(Weave.icons.bell, "Alerts") }
                WeaveBadgedBox(WeaveBadgeValue.Count(3)) { WeaveIcon(Weave.icons.bell, "Alerts") }
                WeaveBadgedBox(WeaveBadgeValue.Count(128)) { WeaveIcon(Weave.icons.bell, "Alerts") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space14), verticalAlignment = Alignment.CenterVertically) {
                // Large avatars, because the initials grow with the font and the avatar does not.
                WeaveBadgedBox(WeaveBadgeValue.Count(12)) { WeaveAvatar("Ada Lovelace", size = Weave.size.avatarLg) }
                WeaveBadgedBox(WeaveBadgeValue.Dot) { WeaveAvatar("Grace Hopper", size = Weave.size.avatarLg) }
            }
        }
    }

    /** A badge appearing or leaving never moves the icon it marks. */
    @Test
    fun aBadgeTakesNoRoom() {
        var badge by mutableStateOf<WeaveBadgeValue?>(null)
        compose.setWeaveContent {
            WeaveBadgedBox(badge, Modifier.testTag("box")) { WeaveIcon(Weave.icons.bell, "Alerts", Modifier.testTag("icon")) }
        }
        val before = compose.onNodeWithTag("box").getBoundsInRoot()
        for (value in listOf(WeaveBadgeValue.Dot, WeaveBadgeValue.Count(3), WeaveBadgeValue.Count(128), null)) {
            badge = value
            compose.waitForIdle()
            assertEquals("badge $value moved the box", before, compose.onNodeWithTag("box").getBoundsInRoot())
        }
    }

    /** The content and the badge merge into one node, and the count is heard as a sentence, not as digits. */
    @Test
    fun theBadgeIsHeardAfterTheContent() {
        compose.setWeaveContent {
            WeaveBadgedBox(WeaveBadgeValue.Count(3)) { WeaveIcon(Weave.icons.bell, "Alerts") }
        }
        compose.onNodeWithContentDescription("Alerts").assert(
            SemanticsMatcher("the merged node says the count") { node ->
                node.config[SemanticsProperties.ContentDescription].any { it == "3 new" }
            },
        )
        assertEquals("the digits are not a second node", 0, compose.onAllNodesWithText("3").fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun aDotIsHeardAsNew() {
        compose.setWeaveContent {
            WeaveBadgedBox(WeaveBadgeValue.Dot) { WeaveIcon(Weave.icons.bell, "Alerts") }
        }
        compose.onNodeWithContentDescription("Alerts").assert(
            SemanticsMatcher("the merged node says a dot is new") { node ->
                node.config[SemanticsProperties.ContentDescription].any { it == "New" }
            },
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun aCountAtOrBelowZeroDrawsNothingAndSaysNothing() {
        compose.setWeaveContent {
            WeaveBadgedBox(WeaveBadgeValue.Count(0)) { WeaveIcon(Weave.icons.bell, "Alerts") }
        }
        compose.waitForIdle()
        assertEquals("nothing red is drawn", 0, drawnWidth())
        compose.onNodeWithContentDescription("Alerts").assert(
            SemanticsMatcher("no badge was announced") { node ->
                node.config[SemanticsProperties.ContentDescription].none { it.endsWith("new") }
            },
        )
        assertTrue(compose.onAllNodesWithText("0").fetchSemanticsNodes().isEmpty())
    }

    private fun middle(bounds: androidx.compose.ui.unit.DpRect) = (bounds.left + bounds.right) / 2

    /** Right to left, the badge hangs on the other corner, mirrored, never off the wrong side. */
    @Test
    fun theBadgeFollowsRightToLeft() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Box(Modifier.testTag("frame")) {
                    WeaveBadgedBox(WeaveBadgeValue.Count(3)) { WeaveIcon(Weave.icons.bell, "Alerts", Modifier.testTag("content")) }
                }
            }
        }
        val content = compose.onNodeWithTag("content", useUnmergedTree = true).getBoundsInRoot()
        val ltr = compose.onNodeWithContentDescription("3 new", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("in LTR the badge is on the end (right) edge", middle(ltr) > middle(content))

        direction = LayoutDirection.Rtl
        compose.waitForIdle()
        val contentRtl = compose.onNodeWithTag("content", useUnmergedTree = true).getBoundsInRoot()
        val rtl = compose.onNodeWithContentDescription("3 new", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("in RTL the badge is on the start (left) edge", middle(rtl) < middle(contentRtl))
        assertEquals("it is the same badge, mirrored", ltr.width.value, rtl.width.value, 0.5f)
    }

    @Test
    fun theSameBadgeIsUsedInARow() {
        compose.setWeaveContent {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeaveBadgedBox(WeaveBadgeValue.Count(4)) { WeaveIcon(Weave.icons.mail, "Inbox") }
                WeaveBadgedBox(null) { WeaveIcon(Weave.icons.check, "Today") }
                WeaveBadgedBox(WeaveBadgeValue.Dot) { WeaveAvatar("Ada Lovelace", size = Weave.size.avatarSm) }
            }
        }
        compose.assertWeaveA11y()
    }

    /**
     * How wide the badge is actually drawn, in pixels, from the red of its ground: a scale in flight draws a
     * narrower badge than the settled pill, and the fade only makes the red paler.
     */
    private fun drawnWidth(): Int {
        val map = compose.onRoot().captureToImage().toPixelMap()
        var first = -1
        var last = -1
        for (x in 0 until map.width) {
            val badge = (0 until map.height).any { y ->
                val pixel = map[x, y]
                pixel.alpha > 0.05f && pixel.red > 0.45f && pixel.green < 0.45f && pixel.blue < 0.45f
            }
            if (badge) {
                if (first < 0) first = x
                last = x
            }
        }
        return if (last < 0) 0 else last - first + 1
    }

    /** Drives the badge in and returns the drawn width on every frame of its arrival. */
    private fun arrivalWidths(show: (WeaveBadgeValue?) -> Unit): List<Int> {
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { show(WeaveBadgeValue.Count(3)) }
        val widths = mutableListOf<Int>()
        repeat(30) { compose.mainClock.advanceTimeByFrame(); widths += drawnWidth() }
        return widths
    }

    /** Under reduce motion the badge is at its full size on the first frame: a scale is movement, so it snaps. */
    /** Under reduce motion a scale is movement, so the badge is at its full width on the first frame it appears. */
    @Test
    fun aBadgeAppearsAtFullSizeUnderReduceMotion() {
        var badge by mutableStateOf<WeaveBadgeValue?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveBadgedBox(badge) { WeaveIcon(Weave.icons.bell, "Alerts") }
        }
        val widths = arrivalWidths { badge = it }.dropWhile { it == 0 }
        assertTrue("the badge is drawn", widths.isNotEmpty())
        assertTrue("full size at once: $widths", widths.indexOf(widths.max()) <= 2)
    }

    /** And with motion on it grows into place over several frames. */
    @Test
    fun aBadgeGrowsIntoPlaceWithMotionOn() {
        var badge by mutableStateOf<WeaveBadgeValue?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveBadgedBox(badge) { WeaveIcon(Weave.icons.bell, "Alerts") }
        }
        val widths = arrivalWidths { badge = it }
        assertTrue("it grows from 80% over several frames: $widths", widths.indexOf(widths.max()) > 2)
    }

    /** A badge on its way out keeps the count it is drawing, but stops being announced at once. */
    @Test
    fun aLeavingBadgeIsStillDrawnButNoLongerAnnounced() {
        var badge by mutableStateOf<WeaveBadgeValue?>(WeaveBadgeValue.Count(7))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveBadgedBox(badge) { WeaveIcon(Weave.icons.bell, "Alerts") }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }

        compose.runOnIdle { badge = null }
        // The change is composed and the next frame moves it: the announcement goes at once, the count it drew
        // stays for the short fade.
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("but it says nothing any more", 0, compose.onAllNodesWithContentDescription("7 new").fetchSemanticsNodes().size)
        assertTrue("while the count it drew is still leaving", drawnWidth() > 0)

        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("and then it is gone", 0, drawnWidth())
    }

    /**
     * A dot on a round avatar hangs on its rim, not in the empty corner of the box: the corner of a circle's box
     * is outside the circle, which is what made it float.
     */
    @Test
    fun aDotOnAnAvatarSitsOnItsRim() {
        compose.setWeaveContent {
            WeaveBadgedBox(WeaveBadgeValue.Dot) {
                WeaveAvatar("Ada Lovelace", Modifier.testTag("avatar"), size = Weave.size.avatarMd)
            }
        }
        val avatar = compose.onNodeWithTag("avatar", useUnmergedTree = true).getBoundsInRoot()
        val dot = compose.onNodeWithContentDescription("New", useUnmergedTree = true).getBoundsInRoot()
        val radius = avatar.width.value / 2f
        val dotRadius = dot.height.value / 2f
        val across = middle(dot) - middle(avatar)
        val down = (dot.top + dot.bottom).value / 2f - (avatar.top + avatar.bottom).value / 2f
        val distance = hypot(across.value.toDouble(), down.toDouble()).toFloat()
        assertTrue(
            "the dot straddles the rim: its middle is ${distance}dp from the middle of a ${radius}dp avatar",
            distance <= radius + dotRadius && distance >= radius - dotRadius,
        )
    }
}
