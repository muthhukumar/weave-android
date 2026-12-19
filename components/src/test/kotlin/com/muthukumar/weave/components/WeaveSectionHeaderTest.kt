package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Section headers: their slots, their counts, and a header that closes its section. */
@RunWith(RobolectricTestRunner::class)
class WeaveSectionHeaderTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun headerSlots() = compose.weaveSnapshot("WeaveSectionHeader", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Plain")
            WeaveSectionHeader("Home", leading = { Dot() }, trailing = { WeaveText("12") })
            WeaveGroup { item { WeaveListRow("Water the plants", value = "Today") } }
            WeaveSectionHeader("Filters", trailing = { WeaveText("3") }, actionText = "New", onAction = {})
        }
    }

    @Test
    fun collapsibleHeader() = compose.weaveSnapshot("WeaveSectionHeader_collapsible", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Today", collapsed = false, onCollapsedChange = {}, count = 12)
            WeaveSectionHeader("Last week", collapsed = true, onCollapsedChange = {}, count = 1_234, trailing = { WeaveText("₹12,400") })
            // A long title gives way to the count and the trailing slot; neither is cut.
            WeaveSectionHeader(
                "Everything that happened in the second week of December",
                collapsed = false,
                onCollapsedChange = {},
                count = 1_234,
                trailing = { WeaveText("₹1,20,400") },
            )
        }
    }

    @Test
    fun collapsibleHeaderRightToLeft() = compose.weaveSnapshot("WeaveSectionHeader_rtl", weaveVariants(TestThemes.all, fontScales = listOf(1f, 2f))) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column {
                WeaveSectionHeader("Today", collapsed = false, onCollapsedChange = {}, count = 12)
                WeaveSectionHeader("Last week", collapsed = true, onCollapsedChange = {}, count = 1_234, trailing = { WeaveText("₹12,400") })
            }
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveSectionHeader_focus", "header") {
        Column {
            WeaveSectionHeader("Today", Modifier.testTag("header"), collapsed = false, onCollapsedChange = {}, count = 12)
            WeaveSectionHeader("Last week", collapsed = true, onCollapsedChange = {}, count = 3)
        }
    }

    @Test
    fun aKeyboardFocusesTheHeaderItself() {
        val device = Device()
        compose.setWeaveContent {
            CompositionLocalProvider(LocalInputModeManager provides device) {
                WeaveSectionHeader("Today", Modifier.testTag("header"), collapsed = false, onCollapsedChange = {})
            }
        }
        compose.runOnIdle { device.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithTag("header").requestFocus()
        compose.waitForIdle()
        val node = compose.onNodeWithTag("header").fetchSemanticsNode()
        assertEquals("a keyboard is in charge", InputMode.Keyboard, device.inputMode)
        assertEquals("the header has the focus, not a child", true, node.config.getOrNull(SemanticsProperties.Focused))
    }

    /** The input mode, so a test can put a keyboard in charge as a person with one would. */
    private class Device : InputModeManager {
        var mode by mutableStateOf(InputMode.Keyboard)
        override val inputMode: InputMode get() = mode
        override fun requestInputMode(inputMode: InputMode): Boolean {
            mode = inputMode
            return true
        }
    }

    @Test
    fun aHeaderThatClosesIsOneButtonThatSaysItsState() {
        var closed by mutableStateOf(false)
        compose.setWeaveContent {
            Column { WeaveSectionHeader("Today", Modifier.testTag("header"), collapsed = closed, onCollapsedChange = { closed = it }, count = 1_234) }
        }
        val header = compose.onNodeWithTag("header")
        header.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        header.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        header.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
        // Its words are said in the order they are read, and the count comes after the title.
        header.assert(SemanticsMatcher("title and count") { node ->
            val said = node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }
            said == listOf("Today", "1,234")
        })
        header.assertHeightIsAtLeast(48.dp)
        // A closed header says so, in the same node.
        closed = true
        compose.waitForIdle()
        header.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
    }

    @Test
    fun theTrailingControlsStayTheirOwnNodes() {
        var closed by mutableStateOf(false)
        compose.setWeaveContent {
            WeaveSectionHeader(
                "Today",
                Modifier.testTag("header"),
                collapsed = closed,
                onCollapsedChange = { closed = it },
                trailing = { WeaveIconButton(Weave.icons.settings, "Section settings", onClick = {}) },
            )
        }
        // It says its own words and answers its own tap; a tap on it never closes the section.
        compose.onNodeWithContentDescription("Section settings").assertExists().performClick()
        assertTrue("the section is still open", !closed)
        compose.onNodeWithTag("header").performClick()
        assertTrue("the header itself closes it", closed)
    }

    @Test
    fun aTapAsksForTheOtherState() {
        val asked = mutableListOf<Boolean>()
        var closed by mutableStateOf(false)
        compose.setWeaveContent {
            WeaveSectionHeader("Today", Modifier.testTag("header"), collapsed = closed, onCollapsedChange = { closed = it; asked += it })
        }
        compose.onNodeWithTag("header").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("header").performClick()
        compose.waitForIdle()
        assertEquals("a tap asks for the opposite of what is on screen, each time", listOf(true, false), asked)
    }

    @Test
    fun aLongTitleGivesWayToTheCountAndTheTrailingSlot() {
        compose.setWeaveContent {
            WeaveSectionHeader(
                "Everything that happened in the second week of December, all of it",
                Modifier.testTag("header"),
                count = 1_234,
                trailing = { WeaveText("₹1,20,400") },
            )
        }
        val header = compose.onNodeWithTag("header").getBoundsInRoot()
        val count = compose.onNodeWithText("1,234", useUnmergedTree = true).getBoundsInRoot()
        val trailing = compose.onNodeWithText("₹1,20,400", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the count is whole and inside the header", count.right <= header.right && count.right > count.left)
        assertTrue("the trailing slot is whole and inside the header", trailing.right <= header.right && trailing.right > trailing.left)
        assertTrue("the title is what gives way", trailing.left > count.right)
    }

    @Test
    fun theCountIsFormattedForTheReaderAndDrawnSoItCanRoll() {
        var count by mutableStateOf(999)
        compose.setWeaveContent { WeaveSectionHeader("Today", Modifier.testTag("header"), count = count) }
        compose.onNodeWithText("999", useUnmergedTree = true).assertExists()
        count = 1_234
        compose.waitForIdle()
        // Formatted as WeaveFormat does (1,234) and said as one number.
        compose.onNodeWithText("1,234", useUnmergedTree = true).assertExists()
        // One node per digit, which is what lets the number roll; a plain text would be one node.
        compose.onNodeWithText("2", useUnmergedTree = true).assertExists()

    }

    @Test
    fun aCountThatArrivesOpensItsRoomRatherThanSqueezingTheTitleInOneFrame() {
        var count by mutableStateOf<Int?>(null)
        compose.setWeaveContent {
            Column {
                WeaveSectionHeader("Today", Modifier.testTag("header"), count = count)
            }
        }
        // Where the count is when it is open, in the header's own picture.
        count = 1_234
        compose.waitForIdle()
        val band = compose.onNodeWithText("1,234", useUnmergedTree = true).getBoundsInRoot()
        count = null
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        count = 1_234
        Snapshot.sendApplyNotifications()
        val ink = mutableListOf<Int>()
        repeat(8) {
            compose.mainClock.advanceTimeByFrame()
            ink += inkIn("header", band)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the count opened over frames: $ink", ink.any { it > 0 && it < ink.last() })
    }

    /** The first count a header ever gets, as when the rows have just been loaded: it must not pop in either. */
    @Test
    fun theFirstCountOpensItsRoomToo() {
        var count by mutableStateOf<Int?>(null)
        compose.setWeaveContent { WeaveSectionHeader("Today", Modifier.testTag("header"), count = count) }
        compose.waitForIdle()
        val band = compose.onNodeWithTag("header").getBoundsInRoot().let { it.copy(left = it.right / 2) }
        val full = DpRect(60.dp, band.top, band.right, band.bottom)
        compose.mainClock.autoAdvance = false
        count = 1_234
        Snapshot.sendApplyNotifications()
        val ink = List(20) { compose.mainClock.advanceTimeByFrame(); inkIn("header", full) }
        compose.mainClock.autoAdvance = true
        assertTrue("the count opened over frames: $ink", ink.distinct().size > 4)
    }

    @Test
    fun aSectionThatCannotBeOpenedStillSaysItIsClosed() {
        compose.setWeaveContent { WeaveSectionHeader("Today", collapsed = true) }
        compose.onNodeWithText("Today").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
    }

    @Test
    fun reduceMotionShowsTheCountAtOnce() {
        var count by mutableStateOf<Int?>(null)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSectionHeader("Today", Modifier.testTag("header"), count = count)
        }
        compose.mainClock.autoAdvance = false
        count = 1_234
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val first = compose.onNodeWithText("1,234", useUnmergedTree = true).getBoundsInRoot()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val settled = compose.onNodeWithText("1,234", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("no motion: the count is there in one frame", settled.right - settled.left, first.right - first.left)
    }

    /** Pixels of ink inside [band] (in the node's own coordinates) of the picture of [tag]. */
    private fun inkIn(tag: String, band: androidx.compose.ui.unit.DpRect): Int {
        val image = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        val density = compose.onNodeWithTag(tag).fetchSemanticsNode().layoutInfo.density.density
        val node = compose.onNodeWithTag(tag).getBoundsInRoot()
        val left = ((band.left - node.left).value * density).toInt().coerceIn(0, image.width - 1)
        val right = ((band.right - node.left).value * density).toInt().coerceIn(left, image.width - 1)
        val top = ((band.top - node.top).value * density).toInt().coerceIn(0, image.height - 1)
        val bottom = ((band.bottom - node.top).value * density).toInt().coerceIn(top, image.height - 1)
        val ground = image[0, 0]
        var ink = 0
        for (x in left..right) for (y in top..bottom) if (image[x, y] != ground) ink++
        return ink
    }

    /** A sentence-case theme leaves the section title as written. */
    @Test
    fun sentenceCaseThemeLeavesTheSectionTitleAsWritten() {
        compose.setContent { FixtureTheme(reduceMotion = true) { WeaveSectionHeader("Recent") } }
        compose.waitForIdle()
        compose.onNodeWithText("Recent").assertExists()
    }

    /** A header that comes first can drop the space above it; the default keeps today's space. */
    @Test
    fun aHeaderCanDropTheSpaceAboveIt() {
        var space5 = 0f
        compose.setContent {
            FixtureTheme(reduceMotion = true) {
                space5 = Weave.space.space5.value
                Column {
                    WeaveSectionHeader("First", Modifier.testTag("first"), topSpace = Weave.space.space0)
                    WeaveSectionHeader("Second", Modifier.testTag("second"))
                }
            }
        }
        compose.waitForIdle()
        val first = compose.onNodeWithTag("first").getBoundsInRoot()
        val second = compose.onNodeWithTag("second").getBoundsInRoot()
        assertEquals("the first header starts at the top", 0f, first.top.value, 0.5f)
        assertEquals("the second follows it with no gap outside", first.bottom.value, second.top.value, 0.5f)
        assertEquals("the default header is one space5 taller", space5, ((second.bottom - second.top) - (first.bottom - first.top)).value, 0.5f)
    }

    @Composable
    private fun Dot() = WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.round, ground = Weave.colors.paletteColor(0)) {}
}
