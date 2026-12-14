package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The banner: its tone ink, its live-region message, its first-line icon and its slots that open rather than jump. */
@RunWith(RobolectricTestRunner::class)
class WeaveBannerTest {
    @get:Rule val compose = createComposeRule()

    private val wrapped =
        "You're offline. Changes are saved on this device and sync as soon as you are back."

    @Test
    fun snapshots() = compose.weaveSnapshot("WeaveBanner", weaveVariants(TestThemes.all)) {
        WeaveBanner("You're offline. Changes sync when you reconnect.", tone = WeaveTone.Warning)
    }

    /** Every tone, with a title: the same message in each colour a banner can carry. */
    @Test
    fun toneSnapshots() = compose.weaveSnapshot("WeaveBanner_tones", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            for (tone in WeaveTone.entries) {
                WeaveBanner("Changes are saved on this device.", tone = tone, title = tone.name)
            }
        }
    }

    /** A title, an action and a close button together, on a message that wraps. */
    @Test
    fun slotsSnapshot() = compose.weaveSnapshot("WeaveBanner_slots", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveBanner(
                message = wrapped,
                tone = WeaveTone.Warning,
                title = "You're offline",
                actionText = "Retry",
                onAction = {},
                onDismiss = {},
            )
            WeaveBanner(message = "Mobile data is off.", tone = WeaveTone.Danger, actionText = "Turn on data", onAction = {}, onDismiss = {})
        }
    }

    /**
     * The banner's own ink, taken from the theme, reaches 4.5:1 on every tone's ground in every theme and mode; the
     * message is then drawn in it (the pixel check), so the words are readable wherever the banner appears.
     */
    @Test
    fun bannerInkReaches4Point5OnEveryToneGroundInEveryThemeAndMode() {
        val measured = mutableMapOf<String, Triple<Color, Color, Color>>()
        compose.setContent {
            Column {
                for (theme in TestThemes.all) {
                    for (mode in theme.modes) {
                        WeaveTheme(theme, mode) {
                            for (tone in WeaveTone.entries) {
                                val colors = tone.colors()
                                measured["${theme.name} ${mode.key} ${tone.name}"] =
                                    Triple(colors.content, colors.ground, Weave.colors.background)
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(
            "every theme, mode and tone is measured",
            TestThemes.all.sumOf { it.modes.size } * WeaveTone.entries.size,
            measured.size,
        )
        val failing = measured.filterValues { (ink, ground, page) -> ratio(ink, ground, page) < 4.5 }
        assertEquals("banner text must reach 4.5:1 on its ground: $failing", emptyMap<String, Any>(), failing)
    }

    /** The message is drawn in the tone's ink, not in the page's text colour. Drawn at 2x so a stroke has solid pixels. */
    @Test
    fun theMessageIsDrawnInTheToneInk() {
        val inks = mutableMapOf<WeaveTone, Color>()
        compose.setContent {
            val density = LocalDensity.current
            // At 200% the letters are thick enough to have solid pixels of their own colour.
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                        for (tone in WeaveTone.entries) {
                            inks[tone] = tone.colors().content
                            WeaveBanner("Saved", Modifier.testTag("banner ${tone.name}"), tone = tone)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(WeaveTone.entries.size, inks.size)
        for ((tone, ink) in inks) {
            assertTrue("$tone: the words are in the tone's ink", containsInk("banner ${tone.name}", ink))
        }
    }

    /** The message is a polite live region; it is said when it appears, and again when its words change. */
    @Test
    fun theMessageIsAPoliteLiveRegion() {
        var message by mutableStateOf("Saved")
        compose.setWeaveContent { WeaveBanner(message, Modifier.testTag("banner"), tone = WeaveTone.Success) }
        val first = compose.onNodeWithText("Saved", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, first.config[SemanticsProperties.LiveRegion])
        message = "Saved, and backed up"
        compose.waitForIdle()
        val second = compose.onNodeWithText("Saved, and backed up", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, second.config[SemanticsProperties.LiveRegion])
    }

    /** An action on its own stays beside the message, as it always has. */
    @Test
    fun aShortActionStaysBesideTheMessage() {
        compose.setWeaveContent {
            WeaveBanner(wrapped, Modifier.testTag("banner"), tone = WeaveTone.Warning, actionText = "Try again", onAction = {})
        }
        val message = compose.onNodeWithText(wrapped, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithText("Try again", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the action is after the message, not under it", action.left >= message.right - 1f)
    }

    /** The icon stands on the message's line, also when a close button makes the row taller than the words. */
    @Test
    fun theIconIsInLineWithTheMessage() {
        compose.setWeaveContent { WeaveBanner("Mobile data is off.", Modifier.testTag("banner"), tone = WeaveTone.Danger, onDismiss = {}) }
        val top = compose.onNodeWithTag("banner").fetchSemanticsNode().boundsInRoot.top
        val message = compose.onNodeWithText("Mobile data is off.", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(message.center.y - top, inkMiddle("banner", 11, 33), 1f)
    }

    /** The middle of what is drawn between [from] and [to] (pixels from the start), against the ground around it. */
    private fun inkMiddle(tag: String, from: Int, to: Int): Float {
        val image = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val ground = image.getPixel(from, image.height / 2)
        val rows = (4 until image.height - 4).filter { y -> (from until to).any { x -> image.getPixel(x, y) != ground } }
        return (rows.first() + rows.last() + 1) / 2f
    }

    /** An action and a close button both stay beside the words at the default text size, as they always have. */
    @Test
    fun withACloseButtonTheActionStaysBesideTheMessage() {
        compose.setWeaveContent {
            WeaveBanner(wrapped, Modifier.testTag("banner"), tone = WeaveTone.Warning, actionText = "Try again", onAction = {}, onDismiss = {})
        }
        val message = compose.onNodeWithText(wrapped, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithText("Try again", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the action is beside the message", action.left >= message.right - 1f)
    }

    /** At 200% text the action would leave the message a column of broken lines, so it moves under it. */
    @Test
    fun atTwoHundredPercentTheActionMovesUnderTheMessage() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveBanner(wrapped, Modifier.testTag("banner"), tone = WeaveTone.Warning, actionText = "Try again", onAction = {}, onDismiss = {})
                }
            }
        }
        val message = compose.onNodeWithText(wrapped, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithText("Try again", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the action sits under the message: action top ${action.top}, message bottom ${message.bottom}",
            action.top >= message.bottom - 1f,
        )
    }

    /** Composing it again with the same words is not a change: the live-region node is the same one. */
    @Test
    fun aRecompositionWithTheSameWordsIsNotAnnouncedAgain() {
        var unrelated by mutableStateOf(0)
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveBanner("Saved", Modifier.testTag("banner"), tone = WeaveTone.Success)
                WeaveText("Unrelated $unrelated")
            }
        }
        val first = compose.onNodeWithText("Saved", useUnmergedTree = true).fetchSemanticsNode().id
        unrelated = 1
        compose.waitForIdle()
        unrelated = 2
        compose.waitForIdle()
        val second = compose.onNodeWithText("Saved", useUnmergedTree = true).fetchSemanticsNode().id
        assertEquals("the message node was not rebuilt", first, second)
    }

    /** An action opening opens its place sideways: the message narrows over many frames instead of jumping. */
    @Test
    fun anActionOpeningDoesNotJumpTheMessage() {
        compose.mainClock.autoAdvance = false
        var open by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveBanner(
                    message = wrapped,
                    modifier = Modifier.testTag("banner"),
                    tone = WeaveTone.Warning,
                    actionText = if (open) "Retry" else null,
                    onAction = if (open) ({}) else null,
                )
            }
        }
        compose.waitForIdle()
        val widths = mutableListOf<Int>()
        widths += messageWidth(wrapped)
        open = true
        Snapshot.sendApplyNotifications()
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            widths += messageWidth(wrapped)
        }
        assertTrue("the message narrows over more than four steps: $widths", widths.distinct().size > 4)
        assertEquals("it ends at the narrower width", widths.min(), widths.last())
    }

    /** A title opening grows the message down over many frames instead of jumping it. */
    @Test
    fun aTitleOpeningDoesNotJumpTheMessage() {
        compose.mainClock.autoAdvance = false
        var title by mutableStateOf<String?>(null)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveBanner("You're offline", Modifier.testTag("banner"), tone = WeaveTone.Warning, title = title)
            }
        }
        compose.waitForIdle()
        val tops = mutableListOf<Float>()
        tops += messageTop("You're offline")
        title = "No connection"
        Snapshot.sendApplyNotifications()
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            tops += messageTop("You're offline")
        }
        assertTrue("the message moves down over more than four steps: $tops", tops.distinct().size > 4)
    }

    /** Under reduce motion the slots are already open: nothing slides. */
    @Test
    fun underReduceMotionTheSlotsDoNotMove() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveBanner("You're offline", Modifier.testTag("banner"), tone = WeaveTone.Warning, actionText = "Retry", onAction = {})
        }
        val first = messageWidth("You're offline")
        compose.waitForIdle()
        assertEquals(first, messageWidth("You're offline"))
    }

    /** Every state a reader can meet, on the real accessibility tree. */
    @Test
    fun everyStatePassesTheA11yRules() {
        val dismissed = mutableListOf<String>()
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveBanner("You're offline. Changes sync later.", tone = WeaveTone.Warning)
                WeaveBanner("Saved", tone = WeaveTone.Success, title = "Backup finished", onDismiss = { dismissed += "success" })
                WeaveBanner(
                    message = wrapped,
                    tone = WeaveTone.Danger,
                    title = "Couldn't save",
                    actionText = "Try again",
                    onAction = { dismissed += "action" },
                    onDismiss = { dismissed += "danger" },
                )
            }
        }
        compose.assertWeaveA11y()
        val roles = compose.onNodeWithText("Try again").fetchSemanticsNode().config[SemanticsProperties.Role]
        assertEquals(Role.Button, roles)
        compose.onAllNodesWithContentDescription("Dismiss")[1].performClick()
        assertEquals(listOf("danger"), dismissed)
    }

    /** A long message on a narrow screen wraps and still passes the text rules at 200%. */
    @Test
    fun aLongMessageWrapsAtTwoHundredPercent() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveBanner(wrapped, tone = WeaveTone.Info, title = "No connection", actionText = "Retry", onAction = {}, onDismiss = {})
                }
            }
        }
        compose.assertWeaveA11y()
        compose.onNodeWithText(wrapped, useUnmergedTree = true).assertExists()
    }

    private fun messageWidth(text: String): Int =
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().size.width

    private fun messageTop(text: String): Float =
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top

    private fun ratio(ink: Color, ground: Color, page: Color): Double {
        val g = ground.compositeOver(page)
        val f = ink.compositeOver(g)
        val first = f.luminance().toDouble()
        val second = g.luminance().toDouble()
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    /** The banner's words are to the right of its icon; an exact ink pixel there is a letter's core. */
    private fun containsInk(tag: String, ink: Color): Boolean {
        val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val expected = ink.toArgb()
        val from = compress(bitmap.width)
        for (y in 0 until bitmap.height) for (x in from until bitmap.width) if (bitmap.getPixel(x, y) == expected) return true
        return false
    }

    /** The left edge of the text column: past the icon, its gap and the banner's inset. */
    private fun compress(width: Int): Int = width / 4
}
