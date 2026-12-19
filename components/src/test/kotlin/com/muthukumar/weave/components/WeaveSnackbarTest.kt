package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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

/** The snackbar: its tones on the inverted ground, its countdown line, its long action and what a reader hears. */
@RunWith(RobolectricTestRunner::class)
class WeaveSnackbarTest {
    @get:Rule val compose = createComposeRule()

    private val longMessage =
        "The whole project was moved to the archive, and every task inside it went with it. " +
            "You can put it back from the archive at any time."

    @Test
    fun snapshots() = compose.weaveSnapshot("WeaveSnackbar", weaveVariants(TestThemes.all)) {
        WeaveSnackbar("Task deleted", actionLabel = "Undo")
    }

    /** Every tone on the inverted ground, with its icon: neutral keeps the snackbar's ink, the rest their tone. */
    @Test
    fun toneSnapshots() = compose.weaveSnapshot("WeaveSnackbar_tones", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            for (tone in WeaveTone.entries) {
                WeaveSnackbar(
                    message = "Upload finished",
                    actionLabel = "Open",
                    tone = tone,
                    icon = when (tone) {
                        WeaveTone.Success -> Weave.icons.success
                        WeaveTone.Warning -> Weave.icons.warning
                        WeaveTone.Danger -> Weave.icons.error
                        else -> Weave.icons.info
                    },
                )
            }
        }
    }

    /** A message past three lines, and an action too long to squeeze the message: it goes under it. */
    @Test
    fun longContentSnapshots() = compose.weaveSnapshot("WeaveSnackbar_long", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveSnackbar(longMessage, actionLabel = "Undo")
            WeaveSnackbar("Task deleted", actionLabel = "Restore every deleted task in this project")
        }
    }

    /** The countdown line at part of the time, drawn inside the rounded ground. */
    @Test
    fun countdownSnapshot() = compose.weaveSnapshot("WeaveSnackbar_countdown", weaveVariants(TestThemes.all)) {
        WeaveSnackbar(
            "Task deleted",
            actionLabel = "Undo",
            countdownProgress = { 0.4f },
            icon = Weave.icons.success,
            tone = WeaveTone.Success,
        )
    }

    /** Every tone in every theme and mode, measured from the themes' own colours as the snackbar draws them. */
    @Test
    fun everyToneIconReaches4Point5OnTheInvertedGroundInEveryThemeAndMode() {
        val measured = mutableMapOf<String, Pair<Color, Color>>()
        compose.setContent {
            Column {
                for (theme in TestThemes.all) {
                    for (mode in theme.modes) {
                        WeaveTheme(theme, mode) {
                            for (tone in WeaveTone.entries) {
                                measured["${theme.name} ${mode.key} ${tone.name}"] = tone.snackbarIconInk() to Weave.colors.text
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
        val failing = measured.filterValues { (ink, ground) -> contrast(ink, ground) < 4.5 }
        assertEquals(
            "a tone's icon must read at 4.5:1 on the inverted ground (it is a symbol, not a word): " +
                failing.mapValues { (_, pair) -> "${pair.first} on ${pair.second} = ${"%.2f".format(contrast(pair.first, pair.second))}:1" },
            emptyMap<String, String>(),
            failing.mapValues { (_, pair) -> "${"%.2f".format(contrast(pair.first, pair.second))}:1" },
        )
    }

    /** Each tone's icon is drawn in that ink, not a colour of its own. Drawn at 2x so a stroke has solid pixels. */
    @Test
    fun everyToneIconIsDrawnInItsInk() {
        val inks = mutableMapOf<WeaveTone, Color>()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(2f, density.fontScale)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                        for (tone in WeaveTone.entries) {
                            inks[tone] = tone.snackbarIconInk()
                            WeaveSnackbar("Offline", Modifier.testTag("snackbar ${tone.name}"), tone = tone, icon = Weave.icons.info)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(WeaveTone.entries.size, inks.size)
        for ((tone, ink) in inks) {
            assertTrue("$tone: the icon is drawn in the tone's ink", containsInk("snackbar ${tone.name}", ink, from = 0))
        }
    }

    /**
     * The countdown line runs along the bottom edge and stops at the ground's rounded corners: the bottom of the
     * surface shows the line, the very corners show the page behind the shape, never the line.
     */
    @Test
    fun theCountdownLineStaysInsideTheRoundedGround() {
        var ground = Color.Unspecified
        var page = Color.Unspecified
        var line = Color.Unspecified
        compose.setWeaveContent {
            ground = Weave.colors.text
            page = Weave.colors.background
            line = Weave.colors.background.copy(alpha = Weave.opacity.dimmed).compositeOver(ground)
            WeaveSnackbar("Task deleted", Modifier.testTag("snackbar"), countdownProgress = { 1f })
        }
        val bitmap = compose.onNodeWithTag("snackbar").captureToImage().asAndroidBitmap()
        val bottom = bitmap.height - 1
        assertCloseTo("the bottom centre is the countdown line", line.toArgb(), bitmap.getPixel(bitmap.width / 2, bottom))
        assertEquals("the bottom start corner is the page, not the line", page.toArgb(), bitmap.getPixel(0, bottom))
        assertEquals("the bottom end corner is the page, not the line", page.toArgb(), bitmap.getPixel(bitmap.width - 1, bottom))
        assertEquals("the ground above the line is untouched", ground.toArgb(), bitmap.getPixel(bitmap.width / 2, bottom - 2))
    }

    /** The icon stands on the message's line, also when a button makes the row taller than the words. */
    @Test
    fun theIconIsInLineWithTheMessage() {
        compose.setWeaveContent { WeaveSnackbar("Task deleted", Modifier.testTag("snackbar"), actionLabel = "Undo", icon = Weave.icons.check) }
        val top = compose.onNodeWithTag("snackbar").fetchSemanticsNode().boundsInRoot.top
        val message = compose.onNodeWithText("Task deleted", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(message.center.y - top, inkMiddle("snackbar", 14, 38), 1f)
    }

    /** The message keeps its distance from the action, as it always had: the button's own padding is not a gap. */
    @Test
    fun theActionKeepsItsDistanceFromTheMessage() {
        compose.setWeaveContent { WeaveSnackbar("Task deleted", actionLabel = "Undo") }
        val message = compose.onNodeWithText("Task deleted", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithText("Undo", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        // More than the button's own padding (12); the pictures of WeaveMessages hold the exact place.
        assertTrue("only ${action.left - message.right} apart", action.left - message.right > 16f)
    }

    /** Right to left, the time runs out toward the right, where the reading starts. */
    @Test
    fun theCountdownLineIsMirroredRightToLeft() {
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveSnackbar("Task deleted", Modifier.testTag("snackbar"), countdownProgress = { 0.5f })
            }
        }
        val image = compose.onNodeWithTag("snackbar").captureToImage().asAndroidBitmap()
        val y = image.height - 1
        val ground = image.getPixel(image.width / 4, y - 3)
        assertEquals("the left half is empty", ground, image.getPixel(image.width / 4, y))
        assertTrue("the right half has the line", ground != image.getPixel(image.width * 3 / 4, y))
    }

    /** The middle of what is drawn between [from] and [to] (pixels from the start), against the ground around it. */
    private fun inkMiddle(tag: String, from: Int, to: Int): Float {
        val image = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val ground = image.getPixel(from, image.height / 2)
        val rows = (4 until image.height - 4).filter { y -> (from until to).any { x -> image.getPixel(x, y) != ground } }
        return (rows.first() + rows.last() + 1) / 2f
    }

    /** A label too long to leave the message room goes under it, and the message is not squeezed beside it. */
    @Test
    fun aLongActionMovesUnderTheMessage() {
        val label = "Restore every deleted task in this project"
        compose.setWeaveContent {
            WeaveSnackbar("Task deleted", actionLabel = label)
        }
        val message = compose.onNodeWithText("Task deleted", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the action sits under the message: action top ${action.top}, message bottom ${message.bottom}",
            action.top >= message.bottom - 1f,
        )
        assertTrue("it is aligned to the end edge", action.right > message.right)
    }

    /** A short action stays beside the message, as it always has. */
    @Test
    fun aShortActionStaysBesideTheMessage() {
        compose.setWeaveContent { WeaveSnackbar("Task deleted", actionLabel = "Undo") }
        val message = compose.onNodeWithText("Task deleted", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithText("Undo", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the action is after the message", action.left >= message.right - 1f)
        assertEquals("on the same line", message.center.y, action.center.y, 1f)
    }

    /** A message past three lines ends in an ellipsis rather than pushing the snackbar taller and taller. */
    @Test
    fun aMessageStopsAtThreeLinesWithAnEllipsis() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.fillMaxSize()) {
                        WeaveSnackbar(longMessage, actionLabel = "Undo")
                    }
                }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(longMessage, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        val layout = requireNotNull(layouts.lastOrNull()) { "the message has no text layout" }
        assertEquals("three lines at most", 3, layout.lineCount)
        assertTrue("the third line ends in an ellipsis", layout.isLineEllipsized(layout.lineCount - 1))
    }

    /** One node reads the message; the action is its own button; the countdown says nothing. */
    @Test
    fun theMessageIsOnePoliteLiveRegionAndTheActionIsAButton() {
        compose.setWeaveContent {
            WeaveSnackbar("Task deleted", actionLabel = "Undo", countdownProgress = { 0.5f })
        }
        val message = compose.onNodeWithText("Task deleted").fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, message[SemanticsProperties.LiveRegion])
        assertTrue(
            "the countdown is decoration: no progress is exposed",
            message.getOrNull(SemanticsProperties.ProgressBarRangeInfo) == null,
        )
        val action = compose.onNodeWithText("Undo").fetchSemanticsNode().config
        assertEquals(Role.Button, action[SemanticsProperties.Role])
        assertEquals("the snackbar is one node and the action adds no second reading of the message", "Task deleted", message[SemanticsProperties.Text].joinToString(" ") { it.text })
    }

    /** Everything a reader needs, checked on the real accessibility tree, in each state the snackbar has. */
    @Test
    fun everyStatePassesTheA11yRules() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveSnackbar("Task deleted", actionLabel = "Undo")
                WeaveSnackbar("Offline", tone = WeaveTone.Warning, icon = Weave.icons.warning, countdownProgress = { 0.5f })
                WeaveSnackbar(longMessage, actionLabel = "Restore every deleted task in this project", tone = WeaveTone.Danger, icon = Weave.icons.error)
            }
        }
        compose.assertWeaveA11y()
    }

    /** A drawn colour within two steps of the blended one: Compose's src-over rounds differently than [compositeOver]. */
    private fun assertCloseTo(what: String, expected: Int, actual: Int) {
        val far = listOf(16, 8, 0).any { shift -> kotlin.math.abs(((expected shr shift) and 0xFF) - ((actual shr shift) and 0xFF)) > 2 }
        assertTrue("$what: expected ${Integer.toHexString(expected)} but was ${Integer.toHexString(actual)}", !far)
    }

    private fun contrast(a: Color, b: Color): Double {
        val first = a.luminance().toDouble()
        val second = b.luminance().toDouble()
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    private fun containsInk(tag: String, ink: Color, from: Int = 0): Boolean {
        val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val expected = ink.toArgb()
        for (y in 0 until bitmap.height) for (x in from until bitmap.width) if (bitmap.getPixel(x, y) == expected) return true
        return false
    }
}
