package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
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

/** WeaveIconToggleButton: its two states, the name Android hears, its pop, and its haptic. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconToggleButtonTest {
    @get:Rule val compose = createComposeRule()

    /**
     * The toggle sheet: off and on for a heart, a star and a bookmark (the filled role on), both sizes, with and
     * without a ground, a checked tint of its own, and disabled in both states — one cell per theme, mode and scale.
     */
    @Test
    fun toggleButton() = compose.weaveSnapshot("WeaveIconToggleButton", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconToggleButton(Weave.icons.heart, "Favourite", false, {}, ground = true)
                WeaveIconToggleButton(Weave.icons.heart, "Favourite", true, {}, ground = true, checkedIcon = Weave.icons.heartFilled)
                WeaveIconToggleButton(Weave.icons.star, "Star", false, {}, ground = true)
                WeaveIconToggleButton(Weave.icons.star, "Star", true, {}, ground = true, checkedIcon = Weave.icons.starFilled)
                WeaveIconToggleButton(Weave.icons.bookmark, "Save", false, {}, ground = true)
                WeaveIconToggleButton(Weave.icons.bookmark, "Save", true, {}, ground = true, checkedIcon = Weave.icons.bookmarkFilled)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconToggleButton(Weave.icons.heart, "Small off", false, {}, ground = true, size = WeaveIconButtonSize.Small)
                WeaveIconToggleButton(
                    Weave.icons.heart,
                    "Small on",
                    true,
                    {},
                    ground = true,
                    size = WeaveIconButtonSize.Small,
                    checkedIcon = Weave.icons.heartFilled,
                )
                WeaveIconToggleButton(Weave.icons.heart, "Bare off", false, {})
                WeaveIconToggleButton(
                    Weave.icons.heart,
                    "Bare on",
                    true,
                    {},
                    checkedIcon = Weave.icons.heartFilled,
                )
                WeaveIconToggleButton(Weave.icons.flag, "Flag on", true, {}, ground = true, checkedTint = Weave.colors.warningText)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconToggleButton(Weave.icons.star, "Off disabled", false, {}, ground = true, enabled = false)
                WeaveIconToggleButton(
                    Weave.icons.star,
                    "On disabled",
                    true,
                    {},
                    ground = true,
                    enabled = false,
                    checkedIcon = Weave.icons.starFilled,
                )
            }
        }
    }

    /** The keyboard's ring, on the whole touch target, in every theme and mode. */
    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveIconToggleButton", "toggle") {
        WeaveIconToggleButton(Weave.icons.heart, "Favourite", checked = true, onCheckedChange = {}, Modifier.testTag("toggle"), ground = true)
    }

    /** The name never changes with the state; Android says the state itself. */
    @Test
    fun theNameStaysPutAndTheStateChanges() {
        var on by mutableStateOf(false)
        var calls = mutableListOf<Boolean>()
        compose.setWeaveContent {
            WeaveIconToggleButton(Weave.icons.heart, "Favourite", on, { calls += it; on = it })
        }
        val toggle = compose.onNodeWithContentDescription("Favourite")
        toggle.assertIsOff().performClick().assertIsOn()
        toggle.assert(
            SemanticsMatcher("the name is still the name, with no state word in it") { node ->
                node.config[SemanticsProperties.ContentDescription] == listOf("Favourite")
            },
        )
        toggle.performClick().assertIsOff()
        assertEquals("the caller heard both changes", listOf(true, false), calls)
        compose.assertWeaveA11y()
    }

    /** Turning it on gives one pop and settles exactly at the size of a button that came up on. */
    @Test
    fun turningItOnPopsOnceAndSettles() {
        var on by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconToggleButton(Weave.icons.heart, "Favourite", on, { on = it }, Modifier.testTag("toggle"))
                // A reference that was on from the start: it never pops, so its icon size is the settled one.
                WeaveIconToggleButton(Weave.icons.heart, "On already", true, {}, Modifier.testTag("reference"))
            }
        }
        settle()
        val resting = image("toggle")
        compose.runOnIdle { on = true }
        // The icon is drawn bigger on the way up: a frame differs from the resting look.
        val frames = (0 until 20).map { compose.mainClock.advanceTimeByFrame(); image("toggle") }
        assertTrue("some frame of the pop differs from the resting look", frames.any { !it.samePixelsAs(resting) })
        assertTrue("the pop really grows the icon: $frames", frames.maxOf { it.darkArea() } > resting.darkArea() * 5 / 4)
        settle()
        assertSettledAtFullSize("toggle", "reference")
    }

    /** Appearing on is not a choice: nothing moves on the first frames. */
    @Test
    fun appearingOnDoesNotPop() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveIconToggleButton(Weave.icons.heart, "Favourite", true, {}, Modifier.testTag("toggle"))
        }
        // Frames from the very beginning: a pop that started on the first frame would show as a change here.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val first = image("toggle")
        val later = (0 until 24).map { compose.mainClock.advanceTimeByFrame(); image("toggle") }
        assertTrue("no frame differs from the first: it never moved", later.all { it.samePixelsAs(first) })
    }

    /** The last of several quick taps wins: two of them leave the button off, at its size, with no pop left over. */
    @Test
    fun theLastOfSeveralQuickTapsWins() {
        var on by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconToggleButton(Weave.icons.heart, "Favourite", on, { on = it }, Modifier.testTag("toggle"))
                WeaveIconToggleButton(Weave.icons.heart, "Off already", false, {}, Modifier.testTag("reference"))
            }
        }
        settle()
        val resting = image("toggle")
        val toggle = compose.onNodeWithContentDescription("Favourite")
        toggle.performClick()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        toggle.performClick()
        settle()
        toggle.assertIsOff()
        assertTrue("it is back exactly as it started: off, at its own size", image("toggle").samePixelsAs(resting))
        assertSettledAtFullSize("toggle", "reference")
    }

    /** Under reduce motion the size snaps: the first frame after the tap is already the settled look. */
    @Test
    fun reduceMotionSkipsThePop() {
        var on by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconToggleButton(Weave.icons.heart, "Favourite", on, { on = it }, Modifier.testTag("toggle"))
                WeaveIconToggleButton(Weave.icons.heart, "On already", true, {}, Modifier.testTag("reference"))
            }
        }
        settle()
        compose.runOnIdle { on = true }
        // Every frame of the first moments is already the settled look: no pop runs at all.
        val frames = (0 until 8).map { compose.mainClock.advanceTimeByFrame(); image("toggle").darkArea() }
        val expected = image("reference").darkArea()
        assertTrue("no pop: every frame is at its size ($frames vs $expected)", frames.all { it > expected * 9 / 10 && it < expected * 11 / 10 })
    }

    /** A disabled toggle ignores taps, and an on one still looks different from an off one. */
    @Test
    fun aDisabledToggleKeepsItsStateVisible() {
        var taps = 0
        compose.setWeaveContent {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconToggleButton(Weave.icons.star, "Off disabled", false, { taps++ }, Modifier.testTag("off"), enabled = false)
                WeaveIconToggleButton(
                    Weave.icons.star,
                    "On disabled",
                    true,
                    { taps++ },
                    Modifier.testTag("on"),
                    enabled = false,
                    checkedIcon = Weave.icons.starFilled,
                )
            }
        }
        compose.onNodeWithContentDescription("Off disabled").assertIsNotEnabled().performClick()
        compose.onNodeWithContentDescription("On disabled").assertIsNotEnabled().performClick()
        assertEquals("a disabled toggle takes no tap", 0, taps)
        // The icon is muted in both, but the filled role still draws a different shape, so the state is visible.
        assertTrue("on and off can still be told apart", !image("off").samePixelsAs(image("on")))
        compose.assertWeaveA11y()
    }

    /** Turning it gives the toggle haptic, and only a tap does: a caller's change is silent. */
    @Test
    fun tappingPlaysTheToggleHaptic() {
        val played = mutableListOf<HapticFeedbackType>()
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                played += hapticFeedbackType
            }
        }
        var on by mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveIconToggleButton(Weave.icons.heart, "Favourite", on, { on = it })
                }
            }
        }
        compose.onNodeWithContentDescription("Favourite").performClick()
        compose.waitForIdle()
        assertEquals(listOf(HapticFeedbackType.ToggleOn), played.toList())
        played.clear()
        compose.runOnIdle { on = false }
        compose.waitForIdle()
        assertEquals("a change made by the caller is silent", emptyList<HapticFeedbackType>(), played.toList())
    }

    /** Every state responds to Android as a toggle should, and passes the accessibility check. */
    @Test
    fun everyStatePassesTheAccessibilityCheck() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveIconToggleButton(Weave.icons.heart, "Favourite", false, {})
                    WeaveIconToggleButton(Weave.icons.heart, "Liked", true, {}, checkedIcon = Weave.icons.heartFilled)
                    WeaveIconToggleButton(Weave.icons.bookmark, "Save", false, {}, enabled = false)
                    WeaveIconToggleButton(Weave.icons.bookmark, "Saved", true, {}, enabled = false)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveIconToggleButton(Weave.icons.star, "Star small", false, {}, size = WeaveIconButtonSize.Small)
                    WeaveIconToggleButton(Weave.icons.star, "Star small on", true, {}, size = WeaveIconButtonSize.Small)
                    WeaveIconToggleButton(Weave.icons.pin, "Pin", false, {}, ground = false)
                    WeaveIconToggleButton(Weave.icons.pin, "Pinned", true, {}, ground = false)
                }
            }
        }
        compose.assertWeaveA11y()
        compose.onNodeWithContentDescription("Liked").assertIsOn()
        compose.onNodeWithContentDescription("Favourite").assertIsOff()
    }

    /** The icon swaps to the filled role when it is on: a different drawing, not only a different colour. */
    @Test
    fun theCheckedIconIsTheOneDrawnWhenOn() {
        compose.setWeaveContent {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconToggleButton(Weave.icons.heart, "Off", false, {}, Modifier.testTag("off"))
                WeaveIconToggleButton(
                    Weave.icons.heart,
                    "On",
                    true,
                    {},
                    Modifier.testTag("on"),
                    checkedIcon = Weave.icons.heartFilled,
                )
            }
        }
        val outline = image("off").darkArea()
        val filled = image("on").darkArea()
        assertTrue("the filled heart covers more ink than the outline one: $filled vs $outline", filled > outline * 5 / 4)
    }

    /** Runs the clock far enough that every animation the button started has finished. */
    private fun settle() {
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
    }

    private fun image(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    /** The icon is at its own size: the drawn ink covers the same area as a button that came up in that state. */
    private fun assertSettledAtFullSize(tag: String, reference: String) {
        val settled = image(tag).darkArea()
        val expected = image(reference).darkArea()
        assertTrue(
            "the icon rests at its full size: $settled ink pixels vs $expected on a button that came up that way",
            settled > expected * 9 / 10 && settled < expected * 11 / 10,
        )
    }

    /** How many pixels the icon's dark ink covers; the pointer and the ground are not dark. */
    private fun PixelMap.darkArea(): Int {
        var count = 0
        for (x in 0 until width) for (y in 0 until height) if (this[x, y].luminance() < 0.35f) count++
        return count
    }

    /** True when the two images are identical, pixel for pixel. */
    private fun PixelMap.samePixelsAs(other: PixelMap): Boolean {
        if (width != other.width || height != other.height) return false
        for (x in 0 until width) for (y in 0 until height) if (this[x, y] != other[x, y]) return false
        return true
    }
}