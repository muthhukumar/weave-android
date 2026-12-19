package com.muthukumar.weave.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.setWeaveContent
import androidx.compose.ui.test.captureToImage
import kotlin.math.abs
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveGroupLayout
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

/** Swiping a row: stages, haptics, TalkBack actions, RTL, scroll fights and catches mid-animation. */
@RunWith(RobolectricTestRunner::class)
class WeaveSwipeActionsTest {
    @get:Rule val compose = createComposeRule()

    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }

    /** Drags the tagged row left until the finger is at [endFraction] of its width, then lets go. */
    private fun swipeLeft(tag: String, endFraction: Float) {
        compose.onNodeWithTag(tag).performTouchInput {
            down(Offset(width * 0.95f, height / 2f))
            val steps = 8
            repeat(steps) { i ->
                moveTo(Offset(width * (0.95f - (0.95f - endFraction) * (i + 1) / steps), height / 2f), delayMillis = 8)
            }
            up()
        }
    }

    /** Drags the tagged row right until the finger is at [endFraction] of its width, then lets go. */
    private fun swipeRight(tag: String, endFraction: Float) {
        compose.onNodeWithTag(tag).performTouchInput {
            down(Offset(width * 0.05f, height / 2f))
            val steps = 8
            repeat(steps) { i ->
                moveTo(Offset(width * (0.05f + (endFraction - 0.05f) * (i + 1) / steps), height / 2f), delayMillis = 8)
            }
            up()
        }
    }

    private fun SemanticsNodeInteraction.customLabels(): List<String> =
        fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty().map { it.label }

    private fun invokeCustom(label: String) {
        val action = compose.onNodeWithTag("swipe").fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.CustomActions).orEmpty().first { it.label == label }
        assertTrue(action.action())
    }

    @Test
    fun restsInEveryTheme() = compose.weaveSnapshot("WeaveSwipeActions", weaveVariants(TestThemes.all, fontScales = listOf(1f, 2f))) {
        Column {
            WeaveSwipeActions(endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") {})) { WeaveListRow("Swipe to delete") }
            WeaveSwipeActions(startActions = listOf(WeaveSwipeAction(Weave.icons.archive, "Archive", WeaveTone.Success) {})) { WeaveListRow("Swipe to archive") }
            WeaveSwipeActions(
                startActions = listOf(
                    WeaveSwipeAction(Weave.icons.archive, "Archive", WeaveTone.Success) {},
                    WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) {},
                ),
                endActions = listOf(
                    WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) {},
                    WeaveSwipeAction(Weave.icons.delete, "Delete") {},
                ),
            ) { WeaveListRow("Swipe further for the second action") }
            WeaveGroupLayout {
                item {
                    WeaveSwipeActions(endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") {})) { WeaveListRow("In a group, first") }
                }
                item { WeaveListRow("In a group, last") }
            }
            // Kept from the old gestures snapshot: the architecture check looks for a screenshot
            // rendering of every public component in this module's tests until W1-24 gives
            // WeaveReorderableList its own.
            WeaveReorderableList(listOf("First", "Second"), key = { it }, onMove = { _, _ -> }, modifier = Modifier.height(Weave.space.space18 * 2)) { item, _ -> WeaveListRow(item) }
        }
    }

    /** Every swipe triggers once, and a row its action keeps glides back, ready for the next swipe. */
    @Test
    fun everySwipeTriggersAndAKeptRowComesBack() {
        var triggered = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(Modifier.testTag("swipe"), endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ })) { WeaveListRow("Swipe me") }
            }
        }
        repeat(5) { turn ->
            swipeLeft("swipe", 0.05f)
            compose.waitForIdle()
            assertEquals("swipe " + (turn + 1), turn + 1, triggered)
        }
    }

    /** One action in a list on each side triggers once, and the no-action forms compile and render a plain row. */
    @Test
    fun singleActionListsTriggerAndPlainRowCompiles() {
        var started = 0
        var ended = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Column {
                    WeaveSwipeActions(
                        Modifier.testTag("swipe"),
                        startActions = listOf(WeaveSwipeAction(Weave.icons.archive, "Archive") { started++ }),
                        endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { ended++ }),
                    ) { WeaveListRow("Swipe me") }
                    WeaveSwipeActions(Modifier.testTag("plain")) { WeaveListRow("Plain row") }
                    WeaveSwipeActions { WeaveListRow("Bare row") }
                }
            }
        }
        swipeLeft("swipe", 0.05f)
        compose.waitForIdle()
        assertEquals(0, started)
        assertEquals(1, ended)
        swipeRight("swipe", 0.95f)
        compose.waitForIdle()
        assertEquals(1, started)
        assertEquals(1, ended)
        swipeLeft("plain", 0.05f)
        compose.waitForIdle()
        assertEquals(1, started)
        assertEquals(1, ended)
        assertTrue(compose.onNodeWithText("Plain row").fetchSemanticsNode().boundsInWindow.width > 0)
    }

    /** Two stages on one side: a short swipe triggers the first action, a long one the second. */
    @Test
    fun twoStagesShortTriggersFirstLongTriggersSecond() {
        var scheduled = 0
        var deleted = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(
                    Modifier.testTag("swipe"),
                    endActions = listOf(
                        WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) { scheduled++ },
                        WeaveSwipeAction(Weave.icons.delete, "Delete") { deleted++ },
                    ),
                ) { WeaveListRow("Swipe me") }
            }
        }
        swipeLeft("swipe", 0.45f)
        compose.waitForIdle()
        assertEquals(1, scheduled)
        assertEquals(0, deleted)
        swipeLeft("swipe", 0.05f)
        compose.waitForIdle()
        assertEquals(1, scheduled)
        assertEquals(1, deleted)
    }

    /** One threshold haptic arms the gesture, changing stages stays silent, and letting go confirms. */
    @Test
    fun oneThresholdTickThenConfirm() {
        var scheduled = 0
        var deleted = 0
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = false) {
                    WeaveSwipeActions(
                        Modifier.testTag("swipe"),
                        endActions = listOf(
                            WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) { scheduled++ },
                            WeaveSwipeAction(Weave.icons.delete, "Delete") { deleted++ },
                        ),
                    ) { WeaveListRow("Swipe me") }
                }
            }
        }
        val tick = HapticFeedbackType.GestureThresholdActivate
        compose.onNodeWithTag("swipe").performTouchInput {
            down(Offset(width * 0.95f, height / 2f))
            moveTo(Offset(width * 0.45f, height / 2f), delayMillis = 16)
            moveTo(Offset(width * 0.10f, height / 2f), delayMillis = 16)
            moveTo(Offset(width * 0.45f, height / 2f), delayMillis = 16)
            up()
        }
        compose.waitForIdle()
        assertEquals(listOf(tick, HapticFeedbackType.Confirm), played.toList())
        assertEquals(1, scheduled)
        assertEquals(0, deleted)
    }

    /** A fast fling triggers the action under the finger at release, never the one the fling points at. */
    @Test
    fun flingTriggersActionUnderFingerAtRelease() {
        var scheduled = 0
        var deleted = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(
                    Modifier.testTag("swipe"),
                    endActions = listOf(
                        WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) { scheduled++ },
                        WeaveSwipeAction(Weave.icons.delete, "Delete") { deleted++ },
                    ),
                ) { WeaveListRow("Swipe me") }
            }
        }
        compose.onNodeWithTag("swipe").performTouchInput {
            down(Offset(width * 0.95f, height / 2f))
            moveTo(Offset(width * 0.45f, height / 2f), delayMillis = 1)
            up()
        }
        compose.waitForIdle()
        assertEquals(1, scheduled)
        assertEquals(0, deleted)
    }

    /** In RTL "start" is on the right, so a leftward swipe reveals the start actions and mirrors. */
    @Test
    fun rtlMirrorsStartAndEnd() {
        var started = 0
        var ended = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeaveSwipeActions(
                        Modifier.testTag("swipe"),
                        startActions = listOf(WeaveSwipeAction(Weave.icons.archive, "Archive") { started++ }),
                        endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { ended++ }),
                    ) { WeaveListRow("Swipe me") }
                }
            }
        }
        swipeLeft("swipe", 0.05f)
        compose.waitForIdle()
        assertEquals(1, started)
        assertEquals(0, ended)
        swipeRight("swipe", 0.95f)
        compose.waitForIdle()
        assertEquals(1, started)
        assertEquals(1, ended)
    }

    /** A mostly vertical drag scrolls the list; the row never moves and nothing triggers. */
    @Test
    fun verticalDragScrollsListAndNeverTriggers() {
        var triggered = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                LazyColumn(Modifier.height(Weave.space.space18 * 3)) {
                    items(listOf("Item 1", "Item 2", "Item 3", "Item 4", "Item 5", "Item 6"), key = { it }, contentType = { "row" }) { item ->
                        WeaveSwipeActions(endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ })) { WeaveListRow(item) }
                    }
                }
            }
        }
        val before = compose.onNodeWithText("Item 1").fetchSemanticsNode().boundsInWindow.top
        compose.onNodeWithText("Item 1").performTouchInput {
            down(Offset(width / 2f, height / 2f))
            repeat(10) { moveBy(Offset(width * 0.01f, -height * 0.15f), delayMillis = 8) }
            up()
        }
        compose.waitForIdle()
        assertEquals(0, triggered)
        val after = compose.onNodeWithText("Item 1").fetchSemanticsNode().boundsInWindow.top
        assertTrue("list scrolled up", after < before)
    }

    /** A horizontally scrolling child inside the row scrolls itself before the row swipes. */
    @Test
    fun horizontalChildScrollsBeforeRow() {
        var triggered = 0
        var childState: androidx.compose.foundation.ScrollState? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                val state = rememberScrollState()
                childState = state
                WeaveSwipeActions(Modifier.testTag("swipe"), endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ })) {
                    Row(Modifier.horizontalScroll(state)) {
                        repeat(10) { i -> WeaveText("Chip " + i, Modifier.padding(Weave.space.space4)) }
                    }
                }
            }
        }
        swipeLeft("swipe", 0.2f)
        compose.waitForIdle()
        assertEquals(0, triggered)
        assertTrue("child scrolled", (childState?.value ?: 0) > 0)
    }

    /** A swipe begun straight after a too-short swipe and its spring-back still ends in one clean trigger. */
    @Test
    fun regrabWhileSpringingBack() {
        var triggered = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(Modifier.testTag("swipe"), endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ })) { WeaveListRow("Swipe me") }
            }
        }
        swipeLeft("swipe", 0.8f)
        swipeLeft("swipe", 0.05f)
        compose.waitForIdle()
        assertEquals(1, triggered)
        swipeLeft("swipe", 0.05f)
        compose.waitForIdle()
        assertEquals(2, triggered)
    }

    /** Grabbing the row while it returns after its action kept it: one trigger, then swipes work. */
    @Test
    fun regrabWhileReturningAfterTrigger() {
        var triggered = 0
        // Frozen clock: the settle runs frame by frame under manual stepping, so the catch below
        // really lands while the row is still on its way back (with a live clock the touch
        // dispatch pumps the settle to idle first and the catch would land on a settled row).
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(Modifier.testTag("swipe"), endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ })) { WeaveListRow("Swipe me") }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        val restLeft = compose.onNodeWithText("Swipe me").fetchSemanticsNode().boundsInWindow.left
        swipeLeft("swipe", 0.05f)
        var frames = 0
        while (triggered == 0 && frames < 300) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        assertEquals(1, triggered)
        assertTrue(
            "row still displaced mid-return",
            compose.onNodeWithText("Swipe me").fetchSemanticsNode().boundsInWindow.left != restLeft,
        )
        compose.onNodeWithTag("swipe").performTouchInput {
            down(Offset(width * 0.5f, height / 2f))
            moveTo(Offset(width * 0.75f, height / 2f), delayMillis = 16)
            up()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(1, triggered)
        swipeLeft("swipe", 0.05f)
        compose.waitForIdle()
        assertEquals(2, triggered)
    }
    /** Every action is a TalkBack custom action on the row that calls the same callback once. */
    @Test
    fun a11yActionsCallSameCallbacks() {
        var archived = 0
        var scheduled = 0
        var deleted = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(
                    Modifier.testTag("swipe"),
                    startActions = listOf(WeaveSwipeAction(Weave.icons.archive, "Archive", WeaveTone.Success) { archived++ }),
                    endActions = listOf(
                        WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) { scheduled++ },
                        WeaveSwipeAction(Weave.icons.delete, "Delete") { deleted++ },
                    ),
                ) { WeaveListRow("Swipe me") }
            }
        }
        assertEquals(listOf("Archive", "Schedule", "Delete"), compose.onNodeWithTag("swipe").customLabels())
        invokeCustom("Delete")
        assertEquals(0, archived)
        assertEquals(0, scheduled)
        assertEquals(1, deleted)
        invokeCustom("Archive")
        invokeCustom("Schedule")
        assertEquals(1, archived)
        assertEquals(1, scheduled)
        assertEquals(1, deleted)
        compose.assertWeaveA11y()
    }

    /** An inner clickable row keeps its own click node; the swipe actions stay on the row container. */
    @Test
    fun clickableInnerRowStaysClickable() {
        var clicks = 0
        var deleted = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(
                    Modifier.testTag("swipe"),
                    endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { deleted++ }),
                ) { WeaveListRow("Open me", onClick = { clicks++ }) }
            }
        }
        compose.onNodeWithText("Open me").performClick()
        assertEquals(1, clicks)
        assertEquals(0, deleted)
        assertEquals(listOf("Delete"), compose.onNodeWithTag("swipe").customLabels())
    }

    /** More than two actions on a side: the first two count, the rest never appear. */
    @Test
    fun onlyFirstTwoActionsCount() {
        var first = 0
        var second = 0
        var third = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(
                    Modifier.testTag("swipe"),
                    startActions = listOf(
                        WeaveSwipeAction(Weave.icons.archive, "Archive", WeaveTone.Success) { first++ },
                        WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) { second++ },
                        WeaveSwipeAction(Weave.icons.delete, "Delete") { third++ },
                    ),
                ) { WeaveListRow("Swipe me") }
            }
        }
        assertEquals(listOf("Archive", "Schedule"), compose.onNodeWithTag("swipe").customLabels())
        swipeRight("swipe", 0.95f)
        compose.waitForIdle()
        assertEquals(0, first)
        assertEquals(1, second)
        assertEquals(0, third)
    }

    /** With reduce motion the row still follows the finger and settles at once after release. */
    @Test
    fun reduceMotionFollowsFingerAndSettlesAtOnce() {
        var triggered = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSwipeActions(Modifier.testTag("swipe"), endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ })) { WeaveListRow("Swipe me") }
            }
        }
        val before = compose.onNodeWithText("Swipe me").fetchSemanticsNode().boundsInWindow.left
        swipeLeft("swipe", 0.05f)
        compose.waitForIdle()
        assertEquals(1, triggered)
        val after = compose.onNodeWithText("Swipe me").fetchSemanticsNode().boundsInWindow.left
        assertEquals(before, after)
        swipeLeft("swipe", 0.05f)
        compose.waitForIdle()
        assertEquals(2, triggered)
    }
    @Test
    fun earlyReleaseReturnsWithoutBouncingPastRest() {
        var triggered = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    WeaveSwipeActions(Modifier.testTag("swipe"), endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { triggered++ })) {
                        WeaveListRow("Swipe me")
                    }
                }
            }
        }
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        fun titleLeft() = compose.onNodeWithText("Swipe me", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        val rest = titleLeft()
        compose.onNodeWithTag("swipe").performTouchInput {
            down(Offset(width * 0.9f, height / 2f))
            moveTo(Offset(width * 0.7f, height / 2f), delayMillis = 8)
            moveTo(Offset(width * 0.55f, height / 2f), delayMillis = 8)
        }
        compose.mainClock.advanceTimeByFrame()
        val pulled = titleLeft()
        assertTrue("the row followed the finger (" + rest + " -> " + pulled + ")", pulled < rest - 10f)
        compose.onNodeWithTag("swipe").performTouchInput { up() }
        var furthestRight = pulled
        repeat(90) {
            compose.mainClock.advanceTimeByFrame()
            val x = titleLeft()
            if (x > furthestRight) furthestRight = x
        }
        assertEquals("an early release never bounces past rest", rest, furthestRight, 0.6f)
        assertEquals("and settles back at rest", rest, titleLeft(), 0.6f)
        assertEquals("it triggers nothing", 0, triggered)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun theFirstActionLeavesBeforeTheSecondArrives() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSwipeActions(
                    Modifier.testTag("swipe"),
                    endActions = listOf(
                        WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) {},
                        WeaveSwipeAction(Weave.icons.delete, "Delete", WeaveTone.Danger) {},
                    ),
                ) {
                    Box(Modifier.fillMaxWidth().height(56.dp).background(Weave.colors.surface))
                }
            }
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        val node = compose.onNodeWithTag("swipe")
        val size = node.fetchSemanticsNode().size
        val width = size.width.toFloat()
        val height = size.height.toFloat()
        fun energy(): Float {
            val map = node.captureToImage().toPixelMap()
            val bg = map[(map.width - 8).coerceAtLeast(0), map.height / 2]
            var sum = 0f
            val left = (width * 0.40f).toInt()
            val right = (width - 18f).toInt()
            for (y in 8 until map.height - 8) for (x in left until right) {
                val p = map[x, y]
                sum += kotlin.math.abs(p.red - bg.red) + kotlin.math.abs(p.green - bg.green) + kotlin.math.abs(p.blue - bg.blue)
            }
            return sum
        }
        node.performTouchInput { down(Offset(width * 0.95f, height / 2f)) }
        node.performTouchInput { moveTo(Offset(width * 0.45f, height / 2f), delayMillis = 16) }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val firstEnergy = energy()
        node.performTouchInput { moveTo(Offset(width * 0.20f, height / 2f), delayMillis = 16) }
        val transition = mutableListOf<Float>()
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            transition += energy()
        }
        val secondEnergy = transition.last()
        node.performTouchInput { up() }
        val endpoint = minOf(firstEnergy, secondEnergy)
        assertTrue("both actions draw while open: " + firstEnergy + " / " + secondEnergy, firstEnergy > 2f && secondEnergy > 2f)
        assertTrue(
            "the labels do not cross-fade over each other; the first leaves before the second arrives: min " + transition.minOrNull() + " of endpoints " + firstEnergy + "/" + secondEnergy + " frames " + transition.take(12),
            transition.minOrNull()!! <= endpoint * 0.25f,
        )
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun aLongLabelEllipsizesInsideTheUncoveredAreaAt200PercentTextAnd320dp() {
        var surface = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                surface = Weave.colors.surface
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(d.density, 2f)) {
                    Box(Modifier.width(320.dp)) {
                        WeaveSwipeActions(
                            Modifier.testTag("swipe"),
                            endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "WWWWWWWWWWWWWWWW") {}),
                        ) {
                            Box(Modifier.fillMaxWidth().height(56.dp).background(surface).testTag("content"))
                        }
                    }
                }
            }
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        val node = compose.onNodeWithTag("swipe")
        val rowSize = node.fetchSemanticsNode().size
        val width = rowSize.width.toFloat()
        val height = rowSize.height.toFloat()
        node.performTouchInput { down(Offset(width * 0.95f, height / 2f)) }
        node.performTouchInput { moveTo(Offset(width * 0.45f, height / 2f), delayMillis = 16) }
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val map = node.captureToImage().toPixelMap()
        val rowBounds = node.fetchSemanticsNode().boundsInRoot
        val contentBounds = compose.onNodeWithTag("content").fetchSemanticsNode().boundsInRoot
        val contentRight = (contentBounds.right - rowBounds.left).coerceIn(0f, width)
        val density = node.fetchSemanticsNode().layoutInfo.density.density
        val bg = map[(width - 8f).toInt(), map.height / 2]
        var firstInk = -1
        for (x in (contentRight.toInt() + 1) until map.width) {
            var ink = false
            for (y in 4 until map.height - 4) {
                val p = map[x, y]
                if (abs(p.red - bg.red) + abs(p.green - bg.green) + abs(p.blue - bg.blue) > 0.06f) {
                    ink = true
                    break
                }
            }
            if (ink) { firstInk = x; break }
        }
        assertTrue("the label is drawn in the uncovered area: firstInk=" + firstInk + " contentRight=" + contentRight, firstInk > contentRight)
        assertTrue(
            "the constrained label keeps the space1 margin inside the uncovered area instead of running under the row: firstInk=" + firstInk + " contentRight=" + contentRight + " density=" + density,
            firstInk >= contentRight + 2.5f * density,
        )
        node.performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun theActionGroundIsClippedToTheRowsOwnShapeInGroupsAndAlone() {
        var background = Color.Unspecified
        var surface = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            background = Weave.colors.background
            surface = Weave.colors.surface
            Column {
                WeaveSwipeActions(Modifier.testTag("alone"), endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") {})) {
                    WeaveListRow("Alone")
                }
                WeaveGroupLayout {
                    item {
                        WeaveSwipeActions(Modifier.testTag("first"), endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") {})) {
                            WeaveListRow("First in group")
                        }
                    }
                    item { WeaveListRow("Second in group") }
                }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        fun close(a: Color, b: Color) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue) < 0.12f
        for (tag in listOf("alone", "first")) {
            compose.onNodeWithTag(tag).performTouchInput {
                down(Offset(width * 0.95f, height / 2f))
                moveTo(Offset(width * 0.3f, height / 2f), delayMillis = 8)
            }
            compose.mainClock.advanceTimeBy(100)
            compose.mainClock.advanceTimeByFrame()
            val p = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
            val corner = p[p.width - 1, 0]
            val filled = p[p.width - 3, p.height / 2]
            val page = if (tag == "alone") background else surface
            assertTrue(tag + ": the rounded corner shows the page/surface, not the action ground: " + corner + " vs " + page + " / filled " + filled, close(corner, page))
            assertTrue(tag + ": inside the shape the action ground is uncovered: " + filled, !close(filled, page))
            assertTrue(tag + ": the ground differs from the corner", !close(corner, filled))
            compose.onNodeWithTag(tag).performTouchInput { up() }
            compose.mainClock.advanceTimeBy(400)
            compose.mainClock.advanceTimeByFrame()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun openRowShowsItsIconAndLabelInBothModes() {
        val modes = TestThemes.default.modes
        var mode by mutableStateOf(modes.first())
        var dangerGround = Color.Unspecified
        var dangerInk = Color.Unspecified
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = mode, reduceMotion = true) {
                dangerGround = WeaveTone.Danger.colors().ground
                dangerInk = WeaveTone.Danger.colors().content
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    Box(Modifier.padding(Weave.space.space4).testTag("frame")) {
                        androidx.compose.runtime.key(mode) {
                            WeaveSwipeActions(
                                Modifier.testTag("swipe"),
                                endActions = listOf(
                                    WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) {},
                                    WeaveSwipeAction(Weave.icons.delete, "Delete") {},
                                ),
                            ) { WeaveListRow("Swipe to plan") }
                        }
                    }
                }
            }
        }
        fun close(a: Color, b: Color, tolerance: Float = 0.08f) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue) <= tolerance
        fun count(map: androidx.compose.ui.graphics.PixelMap, target: Color): Int {
            var n = 0
            for (y in 0 until map.height) for (x in 0 until map.width) if (close(map[x, y], target)) n++
            return n
        }
        for (m in modes) {
            mode = m
            compose.waitForIdle()
            val rest = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
            compose.onNodeWithTag("swipe").performTouchInput {
                down(Offset(width * 0.95f, height / 2f))
                moveTo(Offset(width * 0.25f, height / 2f), delayMillis = 8)
            }
            compose.waitForIdle()
            val open = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
            var changed = 0
            var changedRight = 0
            for (y in 0 until minOf(rest.height, open.height)) for (x in 0 until minOf(rest.width, open.width)) {
                if (!close(rest[x, y], open[x, y], 0.05f)) {
                    changed++
                    if (x > rest.width / 2) changedRight++
                }
            }
            assertTrue(m.key + ": opening reveals the action ground, icon and label (" + changed + " px changed, " + changedRight + " on the revealed side)", changed > 300 && changedRight > 150)
            compose.onNodeWithTag("frame").captureRoboImage(
                "src/test/snapshots/WeaveSwipeActions_open/northstar_" + m.key + "_font1.0.png",
                WeaveRoborazziOptions,
            )
            compose.onNodeWithTag("swipe").performTouchInput { up() }
            compose.waitForIdle()
        }
    }
}
