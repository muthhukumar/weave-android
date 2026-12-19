package com.muthukumar.weave.components

import android.graphics.Bitmap
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** The success state: snapshots, drawing check, one-shot burst, haptics, saved celebration, contrast and RTL. */
@RunWith(RobolectricTestRunner::class)
class WeaveSuccessStateTest {
    @get:Rule val compose = createComposeRule()

    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }

    @Test
    fun successState() = compose.weaveSnapshot("WeaveSuccessState", weaveVariants(TestThemes.all)) {
        WeaveSuccessState(
            "Task created",
            message = "It's now in your Today list.",
            actionText = "View task",
            onAction = {},
            secondaryText = "Add another",
            onSecondary = {},
        )
    }

    @Test
    fun successStateStates() = compose.weaveSnapshot("WeaveSuccessState_states", weaveVariants(TestThemes.all)) {
        WeaveSuccessState(
            "Invite sent to முருகன்",
            message = "We'll let you know when they accept. You can invite more people from this screen.",
            celebrate = false,
        )
    }

    @Test
    fun successStateLong() = compose.weaveSnapshot("WeaveSuccessState_long", weaveVariants(TestThemes.all)) {
        WeaveSuccessState(
            "Your backup finished without any errors",
            message = "Everything is saved on this device and synced to your account.",
            actionText = "View backup",
            onAction = {},
            secondaryText = "Done",
            onSecondary = {},
        )
    }

    /** The check draws in over several frames and settles. */
    @Test
    fun theCheckDrawsInOverSeveralFramesAndSettles() {
        var ground = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            ground = Weave.colors.surfaceRaised
            WeaveSuccessState("Task created", Modifier.testTag("state"), message = "It's now in your Today list.")
        }
        compose.mainClock.advanceTimeByFrame()
        val first = inkCount(ground)
        val counts = mutableListOf(first)
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            counts += inkCount(ground)
        }
        assertTrue("the first frame has little or no check: $counts", counts.first() < counts.max())
        assertTrue("the check grows over several frames: $counts", counts.distinct().size > 3)
        compose.mainClock.advanceTimeBy(1_000)
        val settled = inkCount(ground)
        assertTrue("the check is fully drawn", settled > first)
        val settledBytes = tileBytes()
        repeat(10) {
            compose.mainClock.advanceTimeByFrame()
        }
        assertTrue("nothing animates at rest", settledBytes.contentEquals(tileBytes()))
    }

    /** Reduce motion shows the whole check at once, with no burst, and still gives the confirm haptic. */
    @Test
    fun reduceMotionShowsTheWholeCheckAtOnceWithNoBurst() {
        var ground = Color.Unspecified
        var background = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        ground = Weave.colors.surfaceRaised
                        background = Weave.colors.background
                        WeaveSuccessState("Task created", Modifier.testTag("state"), message = "It's now in your Today list.")
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val first = inkCount(ground)
        val firstBytes = tileBytes()
        assertEquals("the confirm haptic plays under reduce motion", listOf(HapticFeedbackType.Confirm), played.toList())
        assertEquals("no burst under reduce motion", 0, outsideTilePixels(background))
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("reduce motion shows the whole check at once", first, inkCount(ground))
        assertTrue("the first frame already equals the settled check", firstBytes.contentEquals(tileBytes()))
        assertEquals("no burst after settling", 0, outsideTilePixels(background))
    }

    /** celebrate = false draws the check but never paints outside the tile. */
    @Test
    fun celebrateFalseDrawsTheCheckWithoutABurst() {
        var background = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            background = Weave.colors.background
            WeaveSuccessState("Backup finished", Modifier.testTag("state"), celebrate = false)
        }
        compose.mainClock.advanceTimeByFrame()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("no burst outside the tile", 0, outsideTilePixels(background))
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("no burst outside the tile after settling", 0, outsideTilePixels(background))
    }

    /** The burst is visible outside the tile, is gone at rest, and never changes the component's height. */
    @Test
    fun theBurstIsNotClippedByTheTileAndTakesNoRoom() {
        var background = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            background = Weave.colors.background
            WeaveSuccessState("Task created", Modifier.testTag("state"), message = "It's now in your Today list.")
        }
        compose.mainClock.advanceTimeByFrame()
        val restBounds = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
        var sawBurst = false
        var maxOutside = 0
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            val outside = outsideTilePixels(background)
            maxOutside = maxOf(maxOutside, outside)
            if (outside > 0) sawBurst = true
            val now = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
            assertEquals("height never changes during the burst", restBounds.height, now.height, 0.5f)
            assertEquals("width never changes during the burst", restBounds.width, now.width, 0.5f)
        }
        assertTrue("the burst paints outside the tile (max $maxOutside pixels)", sawBurst)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("the burst is gone at rest", 0, outsideTilePixels(background))
        val settled = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
        assertEquals(restBounds.height, settled.height)
    }

    /** The haptic is confirm() once on first composition; reduce motion still plays it and shows everything at once. */
    @Test
    fun hapticPlaysOnceAndReduceMotionStillPlaysIt() {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveSuccessState("Task created", message = "It's now in your Today list.")
                }
            }
        }
        compose.waitForIdle()
        assertEquals(listOf(HapticFeedbackType.Confirm), played.toList())
    }

    /** Rotation: the saved "seen" state stops the second draw, burst and haptic. */
    @Test
    fun rotationDoesNotCelebrateOrBuzzAgain() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = false) {
                    WeaveSuccessState("Task created", Modifier.testTag("state"), message = "It's now in your Today list.")
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(1, played.count { it == HapticFeedbackType.Confirm })
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("rotation does not buzz again", 1, played.count { it == HapticFeedbackType.Confirm })
        assertEquals("the title is still there", 1, compose.onAllNodesWithText("Task created").fetchSemanticsNodes().size)
    }

    /** Returning to a success screen whose state was saved shows the settled check at once, with no second draw, burst or buzz. */
    @Test
    fun savedSuccessShowsTheSettledCheckWithoutDrawingOrBurstingAgain() {
        var show by mutableStateOf(true)
        var background = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = false) {
                    background = Weave.colors.background
                    val holder = rememberSaveableStateHolder()
                    if (show) {
                        holder.SaveableStateProvider("success") {
                            WeaveSuccessState("Task created", Modifier.testTag("state"), message = "It's now in your Today list.")
                        }
                    } else {
                        WeaveText("Detail screen", Modifier.testTag("other"))
                    }
                }
            }
        }
        repeat(55) { compose.mainClock.advanceTimeByFrame() }
        val settled = tileBytes()
        assertEquals(1, played.count { it == HapticFeedbackType.Confirm })
        assertEquals("no burst at rest", 0, outsideTilePixels(background))
        show = false
        Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("other").assertExists()
        show = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val firstFrameBack = tileBytes()
        assertTrue("the check is already settled on the first frame back", firstFrameBack.contentEquals(settled))
        val burstPixels = (0 until 20).map {
            compose.mainClock.advanceTimeByFrame()
            outsideTilePixels(background)
        }
        assertTrue("returning does not paint a second burst: $burstPixels", burstPixels.all { it == 0 })
        assertEquals(1, played.count { it == HapticFeedbackType.Confirm })
    }

    /** Scrolling out of a lazy list and back in does not celebrate or buzz again. */
    @Test
    fun lazyListScrollOutAndBackDoesNotCelebrateOrBuzzAgain() {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    LazyColumn(Modifier.fillMaxSize().testTag("list")) {
                        item(key = "success") {
                            WeaveSuccessState("Task created", message = "It's now in your Today list.")
                        }
                        items(60) { index ->
                            WeaveText("Row $index", Modifier.height(Weave.size.rowHeight))
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(1, played.count { it == HapticFeedbackType.Confirm })
        compose.onNodeWithTag("list").performScrollToIndex(50)
        compose.waitForIdle()
        compose.onNodeWithText("Task created").assertDoesNotExist()
        compose.onNodeWithTag("list").performScrollToIndex(0)
        compose.waitForIdle()
        compose.onNodeWithText("Task created").assertExists()
        assertEquals("coming back does not buzz again", 1, played.count { it == HapticFeedbackType.Confirm })
    }

    /** Back from a pushed screen: the covered success screen does not celebrate or buzz again. */
    @Test
    fun backNavigationDoesNotCelebrateOrBuzzAgain() {
        var stack by mutableStateOf(listOf("success"))
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveScreens(stack, onBack = { stack = stack.dropLast(1) }) { screen ->
                        if (screen == "success") {
                            WeaveSuccessState("Task created", message = "It's now in your Today list.")
                        } else {
                            WeaveText("Detail screen")
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(1, played.count { it == HapticFeedbackType.Confirm })
        stack = listOf("success", "detail")
        compose.waitForIdle()
        compose.onNodeWithText("Detail screen").assertExists()
        stack = listOf("success")
        compose.waitForIdle()
        compose.onNodeWithText("Task created").assertExists()
        assertEquals("returning does not buzz again", 1, played.count { it == HapticFeedbackType.Confirm })
    }

    /** The icon's token reaches 4.5:1 on the raised tile in every theme and both modes. */
    @Test
    fun iconContrastOnTheTileHoldsInEveryThemeAndMode() {
        val failures = mutableListOf<String>()
        for (theme in TestThemes.all) for (mode in theme.modes) {
            val c = mode.colors
            val ratio = contrast(c.successText, c.surfaceRaised)
            if (ratio < 4.5) failures += "${theme.name} ${mode.key}: $ratio"
        }
        assertEquals("successText on surfaceRaised must reach 4.5:1: $failures", emptyList<String>(), failures)
    }

    /** Half-given parameters leave no gap and no dead button; complete actions fire. */
    @Test
    fun halfGivenParametersLeaveNoGapOrDeadButton() {
        var clicks = 0
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveSuccessState("Saved", Modifier.testTag("bare"))
                WeaveSuccessState("Saved", Modifier.testTag("blank"), message = " ", actionText = "Done", secondaryText = "Share")
            }
            WeaveSuccessState("Saved", actionText = "Done", onAction = { clicks++ })
        }
        compose.waitForIdle()
        val bare = compose.onNodeWithTag("bare").fetchSemanticsNode().boundsInRoot.height
        val blank = compose.onNodeWithTag("blank").fetchSemanticsNode().boundsInRoot.height
        assertEquals(bare, blank)
        compose.onNodeWithText("Done").performClick()
        assertEquals(1, clicks)
    }

    /** An action that arrives later opens with motion; reduce motion snaps its height. */
    @Test
    fun anActionOpensWithMotion() {
        var visible by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveSuccessState(
                "Saved",
                Modifier.testTag("state"),
                actionText = if (visible) "Done" else null,
                onAction = if (visible) ({}) else null,
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val closed = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        visible = true
        Snapshot.sendApplyNotifications()
        val heights = (0 until 40).map {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        }
        assertTrue("more than four heights: ${heights.distinct()}", heights.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue(compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height > closed)
    }

    /** Heading, TalkBack order, decorative check, RTL centring and the a11y rules in every state. */
    @Test
    fun headingOrderRtlAndA11y() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveSuccessState(
                    "تم إنشاء المهمة",
                    Modifier.testTag("state"),
                    message = "أضيفت إلى قائمة اليوم.",
                    actionText = "عرض المهمة",
                    onAction = {},
                    secondaryText = "إضافة أخرى",
                    onSecondary = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("تم إنشاء المهمة").assert(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit))
        val root = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
        val title = compose.onNodeWithText("تم إنشاء المهمة").fetchSemanticsNode().boundsInRoot
        val message = compose.onNodeWithText("أضيفت إلى قائمة اليوم.").fetchSemanticsNode().boundsInRoot
        val primary = compose.onNodeWithText("عرض المهمة").fetchSemanticsNode().boundsInRoot
        val secondary = compose.onNodeWithText("إضافة أخرى").fetchSemanticsNode().boundsInRoot
        assertTrue("title, message, primary, secondary", title.bottom <= message.top + 1f && message.bottom <= primary.top + 1f && primary.bottom <= secondary.top + 1f)
        assertEquals("title centred", root.center.x, title.center.x, 1f)
        assertEquals("actions centred", root.center.x, primary.center.x, 1f)
        compose.assertWeaveA11y()
    }

    /** Short window scrolls to actions; a LazyColumn item with unbounded height lays out in full. */
    @Test
    fun shortScreenAndLazyItemReachTheAction() {
        var clicks = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.height(320.dp).width(360.dp)) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            WeaveSuccessState(
                                "Task created",
                                message = "It's now in your Today list and will remind you tomorrow morning.",
                                actionText = "View task",
                                onAction = { clicks++ },
                                secondaryText = "Add another",
                                onSecondary = {},
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("View task").performScrollTo().performClick()
        assertEquals(1, clicks)
        compose.assertWeaveA11y()
    }

    @Test
    fun insideALazyColumnItemWithUnboundedHeightItLaysOutInFull() {
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "success") {
                    WeaveSuccessState(
                        "Task created",
                        message = "It's now in your Today list.",
                        actionText = "View task",
                        onAction = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Task created").assertExists()
        compose.onNodeWithText("View task").performScrollTo().performClick()
        compose.assertWeaveA11y()
    }

    /** Both actions are enabled platform buttons that say their label once. */
    @Test
    fun actionsAreButtonsWithOneLabelOnThePlatform() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveSuccessState(
                "Task created",
                message = "It's now in your Today list.",
                actionText = "View task",
                onAction = {},
                secondaryText = "Add another",
                onSecondary = {},
            )
        }
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        for (label in listOf("View task", "Add another")) {
            val node = compose.onNodeWithText(label).fetchSemanticsNode()
            val info = requireNotNull(provider.createAccessibilityNodeInfo(node.id))
            assertTrue("$label is clickable on the platform", info.isClickable)
            assertTrue("$label is enabled on the platform", info.isEnabled)
            assertEquals("$label has no extra description", null, info.contentDescription?.toString())
            assertTrue("$label accepts a click", info.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK })
            val textNode = compose.onAllNodesWithText(label, useUnmergedTree = true).fetchSemanticsNodes().single()
            val textInfo = requireNotNull(provider.createAccessibilityNodeInfo(textNode.id))
            assertEquals("$label is its own platform text node", label, textInfo.text?.toString())
            assertEquals("$label is said once", null, textInfo.contentDescription?.toString())
        }
        compose.assertWeaveA11y()
    }

    /** Same height in a row that asks for its intrinsic height. */
    @Test
    fun answersAParentThatAsksForItsIntrinsicHeight() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                    WeaveSuccessState("Task created", Modifier.testTag("plain"), message = "It's now in your Today list.", actionText = "View task", onAction = {})
                    Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                        WeaveSuccessState("Task created", message = "It's now in your Today list.", actionText = "View task", onAction = {})
                    }
                }
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().size.height
        assertTrue(plain > 0)
        assertEquals(plain, row)
    }

    /**
     * The title and message fade in from nothing while they rise, starting with the check rather than after it,
     * so the entrance is one movement; a screen reader can read the title from the first frame.
     */
    @Test
    fun titleAndMessageFadeInWhileRisingAsTheCheckDraws() {
        var background = Color.Unspecified
        var text = Color.Unspecified
        var secondary = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            background = Weave.colors.background
            text = Weave.colors.text
            secondary = Weave.colors.textSecondary
            WeaveSuccessState("Task created", Modifier.testTag("state"), message = "Saved.")
        }
        // The words are in the semantics tree at once, even before their fade has made them visible.
        compose.onNodeWithText("Task created").assertExists()
        compose.onNodeWithText("Saved.").assertExists()

        fun peakBlend(map: androidx.compose.ui.graphics.PixelMap, state: androidx.compose.ui.geometry.Rect, node: androidx.compose.ui.geometry.Rect, ink: Color): Float {
            val left = (node.left - state.left).toInt().coerceIn(0, map.width - 1)
            val right = (node.right - state.left).toInt().coerceIn(left + 1, map.width)
            val top = (node.top - state.top).toInt().coerceIn(0, map.height - 1)
            val bottom = (node.bottom - state.top).toInt().coerceIn(top + 1, map.height)
            val dr = ink.red - background.red
            val dg = ink.green - background.green
            val db = ink.blue - background.blue
            val channel = listOf(dr, dg, db).maxByOrNull { abs(it) }!!
            var peak = 0f
            for (y in top until bottom) for (x in left until right) {
                val p = map[x, y]
                val diff = when (channel) {
                    dr -> p.red - background.red
                    dg -> p.green - background.green
                    else -> p.blue - background.blue
                }
                peak = maxOf(peak, diff / channel)
            }
            return peak
        }

        val tops = mutableListOf<Float>()
        val titleAlphas = mutableListOf<Float>()
        val messageAlphas = mutableListOf<Float>()
        val checks = mutableListOf<Int>()
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            val stateNode = compose.onNodeWithTag("state").fetchSemanticsNode()
            val state = stateNode.boundsInRoot
            val titleNode = compose.onNodeWithText("Task created", useUnmergedTree = true).fetchSemanticsNode()
            val messageNode = compose.onNodeWithText("Saved.", useUnmergedTree = true).fetchSemanticsNode()
            val map = compose.onNodeWithTag("state").captureToImage().toPixelMap()
            tops += titleNode.boundsInRoot.top
            titleAlphas += peakBlend(map, state, titleNode.boundsInRoot, text)
            messageAlphas += peakBlend(map, state, messageNode.boundsInRoot, secondary)
            val tile = compose.onNodeWithTag(WEAVE_SUCCESS_TILE_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
            var green = 0
            for (y in (tile.height * 0.2f).toInt() until (tile.height * 0.8f).toInt()) {
                for (x in (tile.width * 0.2f).toInt() until (tile.width * 0.8f).toInt()) {
                    val p = tile[x, y]
                    if (p.green > p.red + 0.05f && p.green > p.blue + 0.03f) green++
                }
            }
            checks += green
        }
        val settledCheck = checks.last()
        assertTrue("the check is fully drawn by the end: $settledCheck", settledCheck > 10)
        val checkDone = checks.indexOfFirst { i -> checks.drop(i).all { it >= settledCheck * 0.95f } }
        val startTop = tops.first()
        val firstMove = tops.indexOfFirst { it < startTop - 0.2f }
        val firstTitleInk = titleAlphas.indexOfFirst { it > 0.04f }
        val titleVisible = firstTitleInk >= 0 && titleAlphas.drop(firstTitleInk).max() > 0.85f
        assertTrue("the title and message fade in from 0: title $titleAlphas", titleAlphas.any { it in 0.05f..0.78f })
        assertTrue("the message fades in with the title: $messageAlphas", messageAlphas.any { it in 0.05f..0.78f })
        assertTrue("the title is opaque at rest", titleVisible)
        assertTrue("the words start moving early: firstMove=$firstMove, checkDone=$checkDone", firstMove in 0..3)
        assertTrue("the words rise while the check is still being drawn: firstMove=$firstMove, checkDone=$checkDone checks=$checks tops=$tops alphas=$titleAlphas", firstMove < checkDone)
        assertTrue("the check is not yet done when the words start: ${checks.getOrNull(firstMove)} vs $settledCheck", (checks.getOrNull(firstMove) ?: settledCheck) < settledCheck * 0.9f)
        compose.mainClock.autoAdvance = true
    }

    private fun tileBytes(): IntArray =
        compose.onNodeWithTag(WEAVE_SUCCESS_TILE_TAG, useUnmergedTree = true).captureToImage().toPixelMap().buffer.copyOf()

    private fun inkCount(ground: Color): Int {
        val image = compose.onNodeWithTag(WEAVE_SUCCESS_TILE_TAG, useUnmergedTree = true).captureToImage().asAndroidBitmap()
        var count = 0
        for (y in 0 until image.height) for (x in 0 until image.width) {
            if (distance(image.getPixel(x, y), ground) > 0.08f) count++
        }
        return count
    }

    private fun outsideTilePixels(background: Color): Int {
        val state = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
        val tileNode = compose.onNodeWithTag(WEAVE_SUCCESS_TILE_TAG, useUnmergedTree = true).fetchSemanticsNode()
        val tile = tileNode.boundsInRoot
        val band = with(tileNode.layoutInfo.density) { 20.dp.toPx() }
        val bitmap: Bitmap = compose.onNodeWithTag("state").captureToImage().asAndroidBitmap()
        val tileLeft = tile.left - state.left
        val tileTop = tile.top - state.top
        val tileRight = tile.right - state.left
        val tileBottom = tile.bottom - state.top
        val left = maxOf(0f, tileLeft - band).toInt()
        val top = maxOf(0f, tileTop - band).toInt()
        val right = minOf(bitmap.width - 1f, tileRight + band).toInt()
        // Stop at the tile's bottom edge: below it sits the title, whose ink is not part of the burst.
        val bottom = minOf(bitmap.height - 1f, tileBottom).toInt()
        var count = 0
        for (y in top..bottom) for (x in left..right) {
            if (x >= tileLeft - 1f && x <= tileRight + 1f && y >= tileTop - 1f && y <= tileBottom + 1f) continue
            if (distance(bitmap.getPixel(x, y), background) > 0.04f) count++
        }
        return count
    }

    private fun distance(pixel: Int, color: Color): Float {
        val r = android.graphics.Color.red(pixel) / 255f
        val g = android.graphics.Color.green(pixel) / 255f
        val b = android.graphics.Color.blue(pixel) / 255f
        return maxOf(abs(r - color.red), abs(g - color.green), abs(b - color.blue))
    }

    private fun contrast(ink: Color, ground: Color): Float {
        val first = ink.luminance()
        val second = ground.luminance()
        return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
    }

    /** The whole entrance plays once in about half a second, with the words rising 8dp into place. */
    @Test
    fun playsOnceInAboutHalfASecondAndTheWordsRiseIntoPlace() {
        var risePx = 0f
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                risePx = with(LocalDensity.current) { Weave.space.space2.toPx() }
                WeaveSuccessState("Task created", Modifier.testTag("state"), message = "Saved.")
            }
        }
        fun hash(): Int {
            val map = compose.onNodeWithTag("state").captureToImage().toPixelMap()
            var h = 1
            for (y in 0 until map.height step 6) for (x in 0 until map.width step 6) h = 31 * h + map[x, y].hashCode()
            return h
        }
        fun titleTop(): Float = compose.onNodeWithText("Task created", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        val hashes = mutableListOf<Int>()
        val tops = mutableListOf<Float>()
        repeat(45) {
            compose.mainClock.advanceTimeByFrame()
            hashes += hash()
            tops += titleTop()
        }
        val settled = hashes.last()
        val lastChange = hashes.indexOfLast { it != settled }
        val frames = lastChange + 2
        assertTrue("the whole motion settles in about half a second: $frames frames", frames in 12..36)
        assertEquals("then it stays still", settled, hash())
        val finalTop = tops.last()
        val startTop = tops.first()
        assertEquals("the words rise 8dp into place", risePx, startTop - finalTop, 1.5f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
