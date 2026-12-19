package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.rememberWeaveSelectionState
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.WeaveVariantContent
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The selection bar: its count, labelled actions, overflow, keyboard/Back, exit, insets, RTL and snapshots. */
@RunWith(RobolectricTestRunner::class)
class WeaveSelectionBarTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val archive @androidx.compose.runtime.Composable get() = WeaveIconAction(Weave.icons.archive, "Archive", {})
    private val delete @androidx.compose.runtime.Composable get() = WeaveIconAction(Weave.icons.delete, "Delete", {})
    private val share @androidx.compose.runtime.Composable get() = WeaveIconAction(Weave.icons.share, "Share", {})
    private val edit @androidx.compose.runtime.Composable get() = WeaveIconAction(Weave.icons.edit, "Edit", {})
    private val copy @androidx.compose.runtime.Composable get() = WeaveIconAction(Weave.icons.copy, "Copy", {})
    private val link @androidx.compose.runtime.Composable get() = WeaveIconAction(Weave.icons.link, "Link", {})

    @Test
    fun selectionBar() = compose.weaveSnapshot("WeaveSelectionBar", weaveVariants(TestThemes.all)) {
        WeaveSelectionBar(
            count = 3,
            onClear = {},
            actions = listOf(archive, delete, share),
            onSelectAll = {},
        )
    }

    @Test
    fun states() = compose.weaveSnapshot("WeaveSelectionBar_states", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveSelectionBar(count = 1, onClear = {}, actions = emptyList(), onSelectAll = {})
            WeaveSelectionBar(
                count = 128,
                onClear = {},
                actions = listOf(archive, delete, share, edit),
                onSelectAll = {},
                overflow = listOf(copy, link),
            )
            WeaveSelectionBar(
                count = 5,
                onClear = {},
                actions = listOf(
                    WeaveIconAction(Weave.icons.archive, "Archive", {}, enabled = false),
                    WeaveIconAction(Weave.icons.delete, "Delete", {}),
                ),
            )
            WeaveSelectionBar(
                count = 9,
                onClear = {},
                actions = listOf(
                    WeaveIconAction(Weave.icons.bell, "Notifications", {}),
                    WeaveIconAction(Weave.icons.delete, "Delete", {}),
                ),
            )
        }
    }

    @Test
    fun menu() {
        val variants = weaveVariants(TestThemes.all)
        var variant by mutableStateOf(variants.first())
        var reset by mutableIntStateOf(0)
        compose.setContent {
            key(reset) {
                WeaveVariantContent(variant) {
                    WeaveSelectionBar(
                        count = 128,
                        onClear = {},
                        actions = listOf(archive, delete, share, edit),
                        onSelectAll = {},
                        overflow = listOf(copy, link),
                    )
                }
            }
        }
        for (v in variants) {
            variant = v
            reset++
            compose.waitForIdle()
            compose.onNodeWithContentDescription("More actions").performClick()
            compose.waitForIdle()
            compose.onNode(isPopup()).captureRoboImage("src/test/snapshots/WeaveSelectionBar_menu/${v.id}.png", WeaveRoborazziOptions)
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveSelectionBar_focus", SELECTION_BAR_CLOSE_TAG) {
        WeaveSelectionBar(count = 3, onClear = {}, actions = listOf(archive), onSelectAll = {})
    }

    private fun bounds(tag: String): DpRect = compose.onNodeWithTag(tag).getBoundsInRoot()

    private fun textLayout(text: String): TextLayoutResult {
        val node = compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().first()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.last()
    }

    private fun info(view: View?, interaction: SemanticsNodeInteraction): AccessibilityNodeInfo {
        compose.waitForIdle()
        val node = interaction.fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the tree" }
    }

    private fun countDescription(): String? =
        compose.onNodeWithTag(SELECTION_BAR_COUNT_TAG)
            .fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")

    private fun pixelHash(map: PixelMap): Int {
        var hash = 1
        for (y in 0 until map.height step 2) for (x in 0 until map.width step 2) hash = 31 * hash + map[x, y].toArgb()
        return hash
    }


    @Test
    fun theCountIsOnePoliteSentenceSaidOnce() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveSelectionBar(count = 3, onClear = {}, actions = listOf(archive))
        }
        compose.waitForIdle()
        val count = compose.onNodeWithTag(SELECTION_BAR_COUNT_TAG)
        val config = count.fetchSemanticsNode().config
        assertEquals(listOf("3 selected"), config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals(LiveRegionMode.Polite, config.getOrNull(SemanticsProperties.LiveRegion))
        assertTrue(config.getOrNull(SemanticsProperties.Heading) != null)
        // The digits and the word are a picture of the count: one node, said once.
        assertEquals(1, compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onAllNodesWithText("3").assertCountEquals(0)
        compose.onAllNodesWithText(" selected").assertCountEquals(0)
        val platform = info(view, count)
        assertEquals("3 selected", platform.contentDescription?.toString())
        assertTrue("no second text is read: ${platform.text}", platform.text.isNullOrEmpty())
        assertFalse("the count is not a control", platform.isClickable)
        compose.assertWeaveA11y()
    }

    @Test
    fun aChangingCountRollsAndTheSentenceUpdatesWithoutSayingZero() {
        var count by mutableIntStateOf(2)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveSelectionBar(count = count, onClear = {}, actions = listOf(archive, delete), modifier = Modifier.testTag("bar"))
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("2 selected", countDescription())
        val before = bounds("bar")
        val countBefore = bounds(SELECTION_BAR_COUNT_TAG)
        val images = mutableSetOf<Int>()
        val descriptions = mutableSetOf<String?>()
        count = 128
        Snapshot.sendApplyNotifications()
        repeat(45) {
            compose.mainClock.advanceTimeByFrame()
            descriptions += countDescription()
            images += pixelHash(compose.onNodeWithTag(SELECTION_BAR_COUNT_TAG).captureToImage().toPixelMap())
        }
        assertTrue("the digits rolled: ${images.size} frames", images.size > 4)
        assertTrue("no zero ever appeared: $descriptions", descriptions.all { it == "128 selected" || it == "2 selected" })
        assertEquals("the sentence updates once", setOf("128 selected"), descriptions)
        assertEquals("the bar height did not change with the count", before.height.value, bounds("bar").height.value, 0.5f)
        assertEquals("the count keeps its reserved width", countBefore.width.value, bounds(SELECTION_BAR_COUNT_TAG).width.value, 0.5f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("128 selected", countDescription())
        compose.assertWeaveA11y()
    }

    @Test
    fun withReduceMotionTheCountChangeReachesItsEndWithoutMoving() {
        var count by mutableIntStateOf(2)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSelectionBar(count = count, onClear = {}, actions = listOf(archive, delete), modifier = Modifier.testTag("bar"))
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val rest = bounds("bar")
        val countRest = bounds(SELECTION_BAR_COUNT_TAG)
        count = 12
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the sentence is at its end at once", "12 selected", countDescription())
        assertEquals("the bar size is at its end at once", rest.height.value, bounds("bar").height.value, 0.5f)
        assertEquals("the count stays in its place", countRest.left.value, bounds(SELECTION_BAR_COUNT_TAG).left.value, 0.5f)
        assertEquals("the count keeps its reserved width", countRest.width.value, bounds(SELECTION_BAR_COUNT_TAG).width.value, 0.5f)
        val heights = List(20) {
            compose.mainClock.advanceTimeByFrame()
            bounds("bar").height.value
        }
        assertEquals("no movement frames", 1, heights.distinct().size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(rest.height.value, bounds("bar").height.value, 0.5f)
    }

    @Test
    fun theBarEntersFromTheBottomOnGentleAndFadesUnderReduceMotion() {
        var surface = Color.Unspecified
        var background = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            background = Weave.colors.background
            surface = Weave.colors.surfaceOverlay
            Box(Modifier.fillMaxSize().background(background).testTag("screen")) {
                WeaveSelectionBar(
                    count = 3,
                    onClear = {},
                    actions = listOf(archive, delete),
                    onSelectAll = {},
                    modifier = Modifier.align(Alignment.BottomCenter).testTag("bar"),
                )
            }
        }
        fun pillTop(): Int {
            val map = compose.onNodeWithTag("screen").captureToImage().toPixelMap()
            for (y in 0 until map.height) for (x in 0 until map.width) {
                val p = map[x, y]
                if (kotlin.math.abs(p.red - background.red) + kotlin.math.abs(p.green - background.green) + kotlin.math.abs(p.blue - background.blue) > 0.1f) return y
            }
            return Int.MAX_VALUE
        }
        val tops = mutableListOf<Int>()
        repeat(24) {
            compose.mainClock.advanceTimeByFrame()
            tops += pillTop()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val settled = pillTop()
        assertTrue("the pill rises into place from below", tops.filter { it != Int.MAX_VALUE }.any { it > settled + 4 })
        assertTrue("the entrance moves over several frames: $tops", tops.filter { it < Int.MAX_VALUE }.distinct().size > 2)
        assertEquals("it settles on its place", settled, pillTop())
    }

    @Test
    fun underReduceMotionTheBarOnlyFadesIntoPlace() {
        var background = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            background = Weave.colors.text
            Box(Modifier.fillMaxSize().background(background).testTag("screen")) {
                WeaveSelectionBar(
                    count = 3,
                    onClear = {},
                    actions = listOf(archive, delete),
                    modifier = Modifier.align(Alignment.BottomCenter).testTag("bar"),
                )
            }
        }
        fun pillTop(): Int {
            val map = compose.onNodeWithTag("screen").captureToImage().toPixelMap()
            for (y in 0 until map.height) for (x in 0 until map.width) {
                val p = map[x, y]
                if (kotlin.math.abs(p.red - background.red) + kotlin.math.abs(p.green - background.green) + kotlin.math.abs(p.blue - background.blue) > 0.05f) return y
            }
            return Int.MAX_VALUE
        }
        val tops = mutableListOf<Int>()
        val colors = mutableListOf<Int>()
        repeat(8) {
            compose.mainClock.advanceTimeByFrame()
            val top = pillTop()
            if (top != Int.MAX_VALUE) {
                tops += top
                colors += compose.onNodeWithTag("screen").captureToImage().toPixelMap().let { map ->
                    val c = map[map.width / 2, top + 20]
                    (c.red * 255).toInt()
                }
            }
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("no travel under reduce motion: $tops", 1, tops.distinct().size)
        assertTrue("only a fade over frames: $colors", colors.distinct().size <= 8)
    }

    @Test
    fun labelledActionsAreEqualWidthOneNodeEachWithTouchTargets() {
        var view: View? = null
        var archived = 0
        var deleted = 0
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveSelectionBar(
                count = 3,
                onClear = {},
                actions = listOf(
                    WeaveIconAction(Weave.icons.archive, "Archive", { archived++ }),
                    WeaveIconAction(Weave.icons.delete, "Delete", { deleted++ }),
                ),
            )
        }
        compose.waitForIdle()
        val archiveNode = compose.onNodeWithText("Archive")
        val deleteNode = compose.onNodeWithText("Delete")
        val archiveBounds = archiveNode.getBoundsInRoot()
        val deleteBounds = deleteNode.getBoundsInRoot()
        assertEquals("the two labelled actions have the same width", archiveBounds.width.value, deleteBounds.width.value, 1f)
        assertTrue("the action is at least 48dp wide: ${archiveBounds.width}", archiveBounds.width >= 47.5.dp)
        assertTrue("the action is at least 48dp tall: ${archiveBounds.height}", archiveBounds.height >= 47.5.dp)
        assertEquals("they share a row", archiveBounds.top.value, deleteBounds.top.value, 1f)
        archiveNode.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        deleteNode.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        assertEquals(listOf("Archive"), archiveNode.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)?.map { it.text })
        assertTrue(archiveNode.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty())
        assertEquals(1, compose.onAllNodesWithText("Archive", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithText("Delete", useUnmergedTree = true).fetchSemanticsNodes().size)
        val platform = info(view, archiveNode)
        assertEquals("Archive", info(view, compose.onNodeWithText("Archive", useUnmergedTree = true)).text?.toString())
        assertTrue("the label is not repeated: ${platform.contentDescription}", platform.contentDescription.isNullOrEmpty())
        assertTrue("Android sees a button", platform.isClickable)
        assertTrue("and it is enabled", platform.isEnabled)
        // The short label is centred in its equal-width cell.
        val editText = compose.onNodeWithText("Delete", useUnmergedTree = true).getBoundsInRoot()
        assertEquals((deleteBounds.left + deleteBounds.right).value / 2f, (editText.left + editText.right).value / 2f, 1.5f)
        archiveNode.performTouchInput { click(center) }
        deleteNode.performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(1, archived)
        assertEquals(1, deleted)
        compose.assertWeaveA11y()
    }

    @Test
    fun aLongLabelIsWholeOrMovesToMoreAndIsNeverEllipsized() {
        var scale by mutableStateOf(1f)
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                Box(Modifier.width(360.dp)) {
                    WeaveSelectionBar(
                        count = 3,
                        onClear = {},
                        actions = listOf(
                            WeaveIconAction(Weave.icons.bell, "Notifications", {}),
                            WeaveIconAction(Weave.icons.delete, "Delete", {}),
                        ),
                        modifier = Modifier.testTag("bar"),
                    )
                }
            }
        }
        compose.waitForIdle()
        // At normal text "Notifications" fits whole on the bar; "Delete" gives way to More.
        val notifications = compose.onNodeWithText("Notifications")
        val notificationsBounds = notifications.getBoundsInRoot()
        val labelLayout = textLayout("Notifications")
        assertEquals("the label is on one line", 1, labelLayout.lineCount)
        assertFalse("the label is not ellipsized", labelLayout.isLineEllipsized(0))
        assertTrue("the label fits its cell: ${labelLayout.size.width}", notificationsBounds.width.value >= 48f)
        compose.onNodeWithText("Delete").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").assertExists()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertExists()
        val menuLayout = textLayout("Notifications")
        assertFalse("the menu label is not ellipsized either", menuLayout.isLineEllipsized(0))
        compose.onNodeWithText("Delete").performTouchInput { click(center) }
        compose.waitForIdle()
        // At 200 % text the long label does not fit at all: every action moves to More.
        scale = 2f
        compose.waitForIdle()
        compose.onNodeWithText("Notifications").assertDoesNotExist()
        compose.onNodeWithText("Delete").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun selectAllGoesBehindMoreBeforeActionsAndOrderIsKept() {
        var all = 0
        var copied = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.width(360.dp)) {
                WeaveSelectionBar(
                    count = 3,
                    onClear = {},
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", {}),
                        WeaveIconAction(Weave.icons.delete, "Delete", {}),
                        WeaveIconAction(Weave.icons.share, "Share", {}),
                        WeaveIconAction(Weave.icons.edit, "Edit", {}),
                    ),
                    modifier = Modifier.testTag("bar"),
                    onSelectAll = { all++ },
                    overflow = listOf(
                        WeaveIconAction(Weave.icons.copy, "Copy", { copied++ }),
                        WeaveIconAction(Weave.icons.link, "Link", {}),
                    ),
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Archive").assertExists()
        compose.onNodeWithText("Delete").assertExists()
        compose.onNodeWithText("Select all").assertDoesNotExist()
        compose.onNodeWithText("Share").assertDoesNotExist()
        compose.onNodeWithText("Edit").assertDoesNotExist()
        compose.onNodeWithText("Copy").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        val order = listOf("Select all", "Share", "Edit", "Copy", "Link")
        val tops = order.map { compose.onNodeWithText(it).getBoundsInRoot().top.value }
        assertEquals("the menu keeps the order with overflow last: $tops", tops.sorted(), tops)
        compose.onNodeWithText("Select all").performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(1, all)
        compose.onNodeWithText("Copy").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Copy").performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(1, copied)
        assertEquals(1, all)
        compose.onNodeWithText("Copy").assertDoesNotExist()
        compose.assertWeaveA11y()
    }

    @Test
    fun selectAllIsInlineWhenItFitsAndActsOnce() {
        var all = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSelectionBar(
                count = 3,
                onClear = {},
                actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", {})),
                onSelectAll = { all++ },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Select all").assertExists()
        compose.onNodeWithText("Archive").assertExists()
        compose.onNodeWithContentDescription("More actions").assertDoesNotExist()
        compose.onNodeWithText("Select all").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two quick taps act once", 1, all)
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithText("Select all").performClick()
        compose.waitForIdle()
        assertEquals("a later tap is heard again", 2, all)
    }

    @Test
    fun moreThanFourActionsKeepFourInlineAndTheRestInMore() {
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            WeaveSelectionBar(
                count = 3,
                onClear = {},
                actions = listOf(
                    WeaveIconAction(Weave.icons.archive, "Archive", {}),
                    WeaveIconAction(Weave.icons.delete, "Delete", {}),
                    WeaveIconAction(Weave.icons.share, "Share", {}),
                    WeaveIconAction(Weave.icons.edit, "Edit", {}),
                    WeaveIconAction(Weave.icons.copy, "Copy", {}),
                ),
                modifier = Modifier.testTag("bar"),
            )
        }
        compose.waitForIdle()
        val inline = listOf("Archive", "Delete", "Share", "Edit")
        val rects = inline.map { compose.onNodeWithText(it).getBoundsInRoot() }
        assertEquals("the four actions share a row", 1, rects.map { it.top.value.roundToInt() }.distinct().size)
        assertEquals("and the same width", 1, rects.map { it.width.value.roundToInt() }.distinct().size)
        for (i in 1 until rects.size) assertTrue("kept in order", rects[i - 1].left < rects[i].left)
        compose.onNodeWithText("Copy").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Copy").assertExists()
        compose.onAllNodesWithText("Archive").assertCountEquals(1) // inline, never repeated behind More
        compose.assertWeaveA11y()
    }

    @Test
    fun overflowAlwaysLivesInMoreAndIsLast() {
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            WeaveSelectionBar(
                count = 2,
                onClear = {},
                actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", {})),
                overflow = listOf(WeaveIconAction(Weave.icons.copy, "Copy", {})),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Archive").assertExists()
        compose.onNodeWithText("Copy").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Copy").assertExists()
        compose.onAllNodesWithText("Archive").assertCountEquals(1)
    }

    @Test
    fun disabledActionStaysVisibleAndDisabledBehindMore() {
        var acted = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.width(360.dp)) {
                WeaveSelectionBar(
                    count = 3,
                    onClear = {},
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", {}),
                        WeaveIconAction(Weave.icons.delete, "Delete", {}),
                        WeaveIconAction(Weave.icons.share, "Share", { acted++ }, enabled = false),
                    ),
                    modifier = Modifier.testTag("bar"),
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Archive").assertExists()
        compose.onNodeWithText("Delete").assertExists()
        compose.onNodeWithText("Share").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        val share = compose.onNodeWithText("Share")
        share.assertExists()
        share.assertIsNotEnabled()
        share.performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals("a disabled action does nothing", 0, acted)
    }

    @Test
    fun disabledActionInlineIsNamedOnceDisabledAndInert() {
        var view: View? = null
        var acted = 0
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveSelectionBar(
                count = 3,
                onClear = {},
                actions = listOf(
                    WeaveIconAction(Weave.icons.archive, "Archive", { acted++ }, enabled = false),
                    WeaveIconAction(Weave.icons.delete, "Delete", {}),
                ),
            )
        }
        compose.waitForIdle()
        val archive = compose.onNodeWithText("Archive")
        archive.assertExists()
        archive.assertIsNotEnabled()
        archive.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        assertEquals(1, compose.onAllNodesWithText("Archive", useUnmergedTree = true).fetchSemanticsNodes().size)
        val platform = info(view, archive)
        assertEquals("Archive", info(view, compose.onNodeWithText("Archive", useUnmergedTree = true)).text?.toString())
        assertFalse("the disabled action is disabled for Android", platform.isEnabled)
        archive.performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(0, acted)
        compose.assertWeaveA11y()
    }


    @Test
    fun countIsWholeAtTwoHundredPercentOnNarrowWidth() {
        var theme by mutableStateOf<WeaveThemeDefinition>(TestThemes.default)
        compose.setContent {
            WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Box(Modifier.width(360.dp).testTag("box")) {
                        Column {
                            WeaveText("128 selected", Modifier.testTag("natural"), style = Weave.type.titleSmall)
                            WeaveSelectionBar(
                                count = 128,
                                onClear = {},
                                actions = listOf(
                                    WeaveIconAction(Weave.icons.archive, "Archive", {}),
                                    WeaveIconAction(Weave.icons.delete, "Delete", {}),
                                    WeaveIconAction(Weave.icons.share, "Share", {}),
                                    WeaveIconAction(Weave.icons.edit, "Edit", {}),
                                ),
                                onSelectAll = {},
                                overflow = listOf(
                                    WeaveIconAction(Weave.icons.copy, "Copy", {}),
                                    WeaveIconAction(Weave.icons.link, "Link", {}),
                                ),
                                modifier = Modifier.testTag("bar"),
                            )
                        }
                    }
                }
            }
        }
        for (t in TestThemes.all) {
            theme = t
            compose.waitForIdle()
            val box = bounds("box")
            val bar = bounds(SELECTION_BAR_SURFACE_TAG)
            val close = bounds(SELECTION_BAR_CLOSE_TAG)
            val count = bounds(SELECTION_BAR_COUNT_TAG)
            val more = compose.onNodeWithContentDescription("More actions").getBoundsInRoot()
            val natural = bounds("natural")
            assertTrue("${t.name}: the floating bar fits", bar.right <= box.right - 15.5.dp)
            assertTrue("${t.name}: the count has room for the whole sentence: ${count.width} < ${natural.width}", count.width >= natural.width - 0.5.dp)
            assertTrue("${t.name}: the count stays inside the bar", count.left >= bar.left - 0.5.dp && count.right <= bar.right + 0.5.dp)
            assertTrue("${t.name}: the close button does not cover the count", close.right <= count.left + 0.5.dp)
            assertTrue("${t.name}: the More button does not cover the count", more.left >= count.right - 0.5.dp)
            assertTrue("${t.name}: the More button fits", more.right <= bar.right + 0.5.dp)
            assertEquals("${t.name}: the count is read whole", "128 selected", countDescription())
            compose.onNodeWithContentDescription("More actions").performClick()
            compose.waitForIdle()
            val order = listOf("Select all", "Archive", "Delete", "Share", "Edit", "Copy", "Link")
            val tops = order.map { compose.onNodeWithText(it).getBoundsInRoot().top.value }
            assertEquals("${t.name}: the menu keeps the order: $tops", tops.sorted(), tops)
            compose.onNodeWithText("Select all").assertExists()
            compose.assertWeaveA11y()
            // Close the menu so the next theme starts with no popup.
            compose.onNodeWithText("Select all").performTouchInput { click(center) }
            compose.waitForIdle()
        }
    }

    @Test
    fun backAndEscapeClearOnceWhileActive() {
        var cleared = 0
        var screenBack = 0
        var dispatcher: OnBackPressedDispatcher? = null
        var inputMode: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            inputMode = LocalInputModeManager.current
            BackHandler { screenBack++ }
            WeaveSelectionBar(count = 3, onClear = { cleared++ }, actions = listOf(archive))
        }
        compose.waitForIdle()
        compose.runOnIdle { dispatcher!!.onBackPressed() }
        assertEquals("Back leaves the selection", 1, cleared)
        assertEquals("and wins over the screen handler", 0, screenBack)
        compose.runOnIdle { dispatcher!!.onBackPressed() }
        assertEquals("two quick Backs act once", 1, cleared)
        compose.mainClock.advanceTimeBy(600)
        compose.runOnIdle { dispatcher!!.onBackPressed() }
        assertEquals("a later Back is heard again", 2, cleared)

        compose.runOnIdle { inputMode!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).requestFocus()
        compose.waitForIdle()
        assertTrue(
            "the close button has keyboard focus",
            compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true,
        )
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performKeyInput { pressKey(Key.Escape) }
        assertEquals("Escape leaves the selection", 3, cleared)
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performKeyInput { pressKey(Key.Escape) }
        assertEquals("a second quick Escape acts once", 3, cleared)
    }

    @Test
    fun countZeroShowsNothingAndIgnoresBackAndEscape() {
        var cleared = 0
        var screenBack = 0
        var dispatcher: OnBackPressedDispatcher? = null
        compose.setWeaveContent(reduceMotion = true) {
            dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            BackHandler { screenBack++ }
            WeaveSelectionBar(count = 0, onClear = { cleared++ }, actions = listOf(archive), modifier = Modifier.testTag("bar"), onSelectAll = { cleared++ })
        }
        compose.waitForIdle()
        assertEquals("it takes no room", 0f, bounds("bar").height.value, 0.5f)
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).assertDoesNotExist()
        compose.onNodeWithTag(SELECTION_BAR_COUNT_TAG).assertDoesNotExist()
        compose.onAllNodesWithText("0 selected", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithContentDescription("0 selected", useUnmergedTree = true).assertCountEquals(0)
        compose.runOnIdle { dispatcher!!.onBackPressed() }
        assertEquals("Back does not call onClear at zero", 0, cleared)
        assertEquals("the screen handles Back", 1, screenBack)
    }

    /** An action tapped while the bar leaves is disabled, has no click action, and does nothing. */
    @Test
    fun anActionDoesNothingWhileTheBarLeaves() {
        var selecting by mutableStateOf(true)
        var count by mutableIntStateOf(2)
        var acted = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            val motion = Weave.motion
            AnimatedContent(selecting, Modifier.fillMaxSize(), transitionSpec = { motion.fadeThrough() }, label = "bar-exit") { active ->
                if (active) {
                    WeaveSelectionBar(
                        count = count,
                        onClear = {
                            count = 0
                            selecting = false
                        },
                        actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", { acted++ })),
                    )
                } else {
                    Box(Modifier.fillMaxSize())
                }
            }
        }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performTouchInput { click(center) }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val action = compose.onNodeWithText("Archive")
        action.assertIsNotEnabled()
        action.performTouchInput { click(center) }
        action.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.action?.invoke()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("the leaving action never ran", 0, acted)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun whileLeavingTheLastCountStaysAndEveryControlIgnoresTaps() {
        var count by mutableIntStateOf(3)
        var remove by mutableStateOf(false)
        var cleared = 0
        var archived = 0
        var deleted = 0
        var copied = 0
        var all = 0
        compose.setWeaveContent(reduceMotion = false) {
            if (!remove) {
                WeaveSelectionBar(
                    count = count,
                    onClear = {
                        cleared++
                        count = 0
                    },
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", { archived++ }),
                        WeaveIconAction(Weave.icons.delete, "Delete", { deleted++ }),
                    ),
                    modifier = Modifier.testTag("bar"),
                    onSelectAll = { all++ },
                    overflow = listOf(WeaveIconAction(Weave.icons.copy, "Copy", { copied++ })),
                )
            }
        }
        compose.waitForIdle()
        val rest = bounds("bar")
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(1, cleared)
        assertEquals("the last count stays, not 0 selected", "3 selected", countDescription())
        compose.onAllNodesWithText("0 selected", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithContentDescription("0 selected", useUnmergedTree = true).assertCountEquals(0)
        assertEquals("the bar did not jump", rest.height.value, bounds("bar").height.value, 0.5f)
        // Every control is inert while the bar leaves.
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performTouchInput { click(center) }
        compose.onNodeWithText("Archive").performTouchInput { click(center) }
        compose.onNodeWithText("Delete").performTouchInput { click(center) }
        compose.onNodeWithContentDescription("More actions").performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(1, cleared)
        assertEquals(0, archived)
        assertEquals(0, deleted)
        assertEquals(0, all)
        assertEquals(0, copied)
        compose.onNodeWithText("Copy").assertDoesNotExist()
        remove = true
        compose.waitForIdle()
        compose.onNodeWithTag("bar").assertDoesNotExist()
    }

    @Test
    fun backAndEscapeDoNothingWhileLeaving() {
        var count by mutableIntStateOf(3)
        var cleared = 0
        var screenBack = 0
        var dispatcher: OnBackPressedDispatcher? = null
        var inputMode: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            inputMode = LocalInputModeManager.current
            BackHandler { screenBack++ }
            WeaveSelectionBar(count = count, onClear = { cleared++; count = 0 }, actions = listOf(archive))
        }
        compose.waitForIdle()
        compose.runOnIdle { inputMode!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performKeyInput { pressKey(Key.Escape) }
        assertEquals(1, cleared)
        assertEquals("the count left at zero", 0, count)
        compose.waitForIdle()
        compose.runOnIdle { dispatcher!!.onBackPressed() }
        assertEquals("Back while leaving does nothing", 1, cleared)
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performKeyInput { pressKey(Key.Escape) }
        assertEquals("Escape while leaving does nothing", 1, cleared)
        assertEquals("the screen can handle Back again", 1, screenBack)
    }

    @Test
    fun twoQuickTapsOnCloseActOnceAndALaterTapWorksAgain() {
        var cleared = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSelectionBar(count = 3, onClear = { cleared++ }, actions = listOf(archive))
        }
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two quick taps act once", 1, cleared)
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performClick()
        compose.waitForIdle()
        assertEquals("a caller that never cleared is asked again later", 2, cleared)
    }

    @Test
    fun twoQuickTapsOnAnActionActOnceAndALaterTapWorksAgain() {
        var acted = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSelectionBar(count = 3, onClear = {}, actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", { acted++ })))
        }
        compose.waitForIdle()
        compose.onNodeWithText("Archive").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two quick taps act once", 1, acted)
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithText("Archive").performClick()
        compose.waitForIdle()
        assertEquals("a later tap is heard again", 2, acted)
    }

    @Test
    fun aLateCallerKeepsTheBarUntilItAnswers() {
        var count by mutableIntStateOf(3)
        var cleared = 0
        var pending by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            LaunchedEffect(pending) {
                if (!pending) return@LaunchedEffect
                delay(200)
                count = 0
            }
            WeaveSelectionBar(
                count = count,
                onClear = {
                    cleared++
                    pending = true
                },
                actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", {})),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performTouchInput {
            click(center)
            click(center)
        }
        assertEquals(1, cleared)
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        assertEquals("still showing the count until the caller answers", "3 selected", countDescription())
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals("a tap while the caller is answering still acts once", 1, cleared)
        compose.mainClock.advanceTimeBy(150)
        compose.waitForIdle()
        assertEquals("the caller answered", 0, count)
        assertEquals("the count does not flash zero", "3 selected", countDescription())
        compose.onAllNodesWithContentDescription("0 selected", useUnmergedTree = true).assertCountEquals(0)
    }


    @Test
    fun theBarFloatsWithScreenGutterMarginsOnSurfaceOverlay() {
        var ground = Color.Unspecified
        var gutter = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            ground = Weave.colors.surfaceOverlay
            gutter = Weave.space.screenGutter
            Box(Modifier.fillMaxSize().testTag("screen")) {
                WeaveSelectionBar(count = 3, onClear = {}, actions = listOf(archive), modifier = Modifier.align(Alignment.BottomCenter).testTag("bar"))
            }
        }
        compose.waitForIdle()
        val screen = bounds("screen")
        val surface = bounds(SELECTION_BAR_SURFACE_TAG)
        assertEquals("the bar is inset by the screen gutter at the start screen=$screen surface=$surface gutter=$gutter", gutter.value, surface.left.value - screen.left.value, 2.5f)
        assertEquals("and at the end", gutter.value, screen.right.value - surface.right.value, 2.5f)
        assertEquals("and floats above the bottom edge", gutter.value, screen.bottom.value - surface.bottom.value, 2.5f)
        val image = compose.onNodeWithTag(SELECTION_BAR_SURFACE_TAG).captureToImage().toPixelMap()
        assertColor("the ground is surfaceOverlay", ground, image[image.width / 2, image.height / 2])
    }

    @Test
    fun onA360PhoneTheBarIs328WideAndShowsTwoActionsBeforeMore() {
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.width(360.dp)) {
                WeaveSelectionBar(
                    count = 3,
                    onClear = {},
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", {}),
                        WeaveIconAction(Weave.icons.delete, "Delete", {}),
                        WeaveIconAction(Weave.icons.share, "Share", {}),
                        WeaveIconAction(Weave.icons.edit, "Edit", {}),
                    ),
                    modifier = Modifier.testTag("bar"),
                )
            }
        }
        compose.waitForIdle()
        val surface = bounds(SELECTION_BAR_SURFACE_TAG)
        assertEquals("a 360dp phone leaves a 328dp bar surface=$surface outer=${bounds("bar")}", 328f, surface.width.value, 2.5f)
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).assertExists()
        compose.onNodeWithTag(SELECTION_BAR_COUNT_TAG).assertExists()
        compose.onNodeWithText("Archive").assertExists()
        compose.onNodeWithText("Delete").assertExists()
        compose.onNodeWithText("Share").assertDoesNotExist()
        compose.onNodeWithContentDescription("More actions").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftMirrorsEverythingIncludingTheMenu() {
        var rtl by mutableStateOf(false)
        var gutter = 0.dp
        var menuEdge = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            gutter = Weave.space.screenGutter
            menuEdge = Weave.space.space2
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Box(Modifier.width(360.dp)) {
                    WeaveSelectionBar(
                        count = 3,
                        onClear = {},
                        actions = listOf(archive, delete, share),
                        onSelectAll = {},
                        modifier = Modifier.testTag("bar"),
                    )
                }
            }
        }
        compose.waitForIdle()
        val barLtr = bounds(SELECTION_BAR_SURFACE_TAG)
        val screenLtr = bounds("bar")
        val closeLtr = bounds(SELECTION_BAR_CLOSE_TAG)
        val countLtr = bounds(SELECTION_BAR_COUNT_TAG)
        val archiveLtr = compose.onNodeWithText("Archive").getBoundsInRoot()
        val moreLtr = compose.onNodeWithContentDescription("More actions").getBoundsInRoot()
        assertEquals("LTR: the pill floats inside the start gutter", gutter.value, (barLtr.left - screenLtr.left).value, 1f)
        assertTrue("LTR: close at the start", closeLtr.left.value <= barLtr.left.value + 8.5f)
        assertTrue("LTR: More at the end", moreLtr.right.value >= barLtr.right.value - 8.5f)
        assertTrue("LTR: the close comes before the count", closeLtr.right <= countLtr.left + 0.5.dp)
        assertTrue("LTR: the count comes before the actions", countLtr.right <= archiveLtr.left + 0.5.dp)
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        val selectAllLtr = compose.onNodeWithText("Select all").getBoundsInRoot()
        val allTextLtr = compose.onNodeWithText("Select all", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("LTR menu: the label starts at the start", allTextLtr.left.value >= selectAllLtr.left.value + menuEdge.value - 1.5f)
        compose.onNodeWithText("Select all").performTouchInput { click(center) }
        compose.waitForIdle()

        rtl = true
        compose.waitForIdle()
        val barRtl = bounds(SELECTION_BAR_SURFACE_TAG)
        val closeRtl = bounds(SELECTION_BAR_CLOSE_TAG)
        val countRtl = bounds(SELECTION_BAR_COUNT_TAG)
        val archiveRtl = compose.onNodeWithText("Archive").getBoundsInRoot()
        val moreRtl = compose.onNodeWithContentDescription("More actions").getBoundsInRoot()
        assertEquals("RTL: close mirrors to the start", barRtl.right.value - closeRtl.right.value, closeLtr.left.value - barLtr.left.value, 1.5f)
        assertEquals("RTL: More mirrors to the end", moreRtl.left.value - barRtl.left.value, barLtr.right.value - moreLtr.right.value, 1.5f)
        assertEquals("RTL: the count mirrors", barRtl.right.value - countRtl.right.value, countLtr.left.value - barLtr.left.value, 1.5f)
        assertEquals("RTL: the action mirrors", barRtl.right.value - archiveRtl.right.value, archiveLtr.left.value - barLtr.left.value, 1.5f)
        assertTrue("RTL: the close comes before the count", closeRtl.left >= countRtl.right - 0.5.dp)
        assertTrue("RTL: the count comes before the actions", countRtl.left >= archiveRtl.right - 0.5.dp)
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        val selectAllRtl = compose.onNodeWithText("Select all").getBoundsInRoot()
        val allTextRtl = compose.onNodeWithText("Select all", useUnmergedTree = true).getBoundsInRoot()
        assertTrue(
            "RTL menu: the label starts at the start (the right)",
            selectAllRtl.right.value - allTextRtl.right.value >= menuEdge.value - 1.5f &&
                allTextRtl.left.value - selectAllRtl.left.value > menuEdge.value,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun emptyAreasKeepTapsInsideTheBar() {
        var behind = 0
        var cleared = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.fillMaxSize()) {
                WeaveButton("Behind", { behind++ }, Modifier.matchParentSize())
                WeaveSelectionBar(
                    count = 1,
                    onClear = { cleared++ },
                    actions = emptyList(),
                    modifier = Modifier.align(Alignment.BottomCenter).testTag("bar"),
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("bar").performTouchInput { click(Offset(width - 4f, centerY)) }
        compose.waitForIdle()
        assertEquals("a tap on the bar's empty area stays there", 0, behind)
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(1, cleared)
        assertEquals(0, behind)
    }

    @Test
    fun intrinsicHeightMatchesWhenAParentAsksForItsSize() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                    Column(Modifier.width(320.dp)) {
                        WeaveSelectionBar(
                            count = 3,
                            onClear = {},
                            actions = listOf(archive, delete),
                            modifier = Modifier.testTag("plain"),
                        )
                        Row(Modifier.height(IntrinsicSize.Min).testTag("intrinsic")) {
                            WeaveSelectionBar(count = 3, onClear = {}, actions = listOf(archive, delete))
                        }
                    }
                }
            }
        }
        for (fontScale in listOf(1f, 2f)) {
            scale = fontScale
            compose.waitForIdle()
            val plain = bounds("plain").height
            val intrinsic = bounds("intrinsic").height
            assertTrue("scale $fontScale: the bar is drawn", plain > 40.dp)
            assertEquals("scale $fontScale: same height in an intrinsic parent", plain.value, intrinsic.value, 1f)
        }
    }

    @Test
    fun insetsLiftTheFloatingBarAndNotItsGround() {
        var density = 1f
        var ground = Color.Unspecified
        var gutter = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            ground = Weave.colors.surfaceOverlay
            gutter = Weave.space.screenGutter
            Box(Modifier.fillMaxSize().testTag("screen")) {
                WeaveSelectionBar(
                    count = 3,
                    onClear = {},
                    actions = listOf(archive),
                    modifier = Modifier.align(Alignment.BottomCenter).testTag("bar"),
                )
            }
        }
        compose.waitForIdle()
        val screen = bounds("screen")
        val restClose = bounds(SELECTION_BAR_CLOSE_TAG).bottom
        val restSurface = bounds(SELECTION_BAR_SURFACE_TAG).bottom
        fun dpPx(value: Int) = (value * density).toInt()
        dispatchInsets(WindowInsetsCompat.Builder().setInsets(navigationBarsType, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBarsType, true).build())
        val aboveNav = bounds(SELECTION_BAR_CLOSE_TAG).bottom
        val navSurface = bounds(SELECTION_BAR_SURFACE_TAG).bottom
        assertEquals("the content sits above the navigation bar", 24f, (restClose - aboveNav).value, 1.5f)
        assertEquals("the floating pill sits above the navigation inset and gutter", gutter.value, (screen.bottom - navSurface).value - 24f, 2.5f)
        val image = compose.onNodeWithTag(SELECTION_BAR_SURFACE_TAG).captureToImage().toPixelMap()
        assertColor("the pill's ground is surfaceOverlay", ground, image[image.width / 2, image.height / 2])
        dispatchInsets(
            WindowInsetsCompat.Builder()
                .setInsets(navigationBarsType, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBarsType, true)
                .setInsets(imeType, Insets.of(0, 0, 0, dpPx(300))).setVisible(imeType, true)
                .build(),
        )
        val aboveIme = bounds(SELECTION_BAR_CLOSE_TAG).bottom
        val imeSurface = bounds(SELECTION_BAR_SURFACE_TAG).bottom
        assertEquals("the keyboard and navigation bar do not add up", 300f, (restClose - aboveIme).value, 1.5f)
        assertEquals("the bar stays above the keyboard by the gutter", gutter.value, (screen.bottom - imeSurface).value - 300f, 2.5f)
        assertTrue("the pill never covers the screen edge", restSurface < screen.bottom)
    }

    @Test
    fun sideBarAndCutoutInsetTheFloatingBarInsideItsGutter() {
        var density = 1f
        var gutter = 0.dp
        var ground = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            gutter = Weave.space.screenGutter
            ground = Weave.colors.surfaceOverlay
            WeaveSelectionBar(
                count = 3,
                onClear = {},
                actions = listOf(archive, delete),
                modifier = Modifier.testTag("bar"),
            )
        }
        compose.waitForIdle()
        val rest = bounds("bar")
        fun dpPx(value: Int) = (value * density).toInt()
        dispatchInsets(
            WindowInsetsCompat.Builder()
                .setInsets(systemBarsType, Insets.of(dpPx(32), 0, dpPx(24), dpPx(20))).setVisible(systemBarsType, true)
                .setInsets(cutoutType, Insets.of(dpPx(40), 0, 0, 0)).setVisible(cutoutType, true)
                .build(),
        )
        val surface = bounds(SELECTION_BAR_SURFACE_TAG)
        val close = bounds(SELECTION_BAR_CLOSE_TAG)
        val delete = compose.onNodeWithText("Delete").getBoundsInRoot()
        assertTrue("the cutout and gutter inset the floating bar: ${surface.left}", surface.left.value >= 40f + gutter.value - 1.5f)
        assertTrue("the side bar and gutter inset its end: ${surface.right}", surface.right.value <= rest.right.value - 24f - gutter.value + 1.5f)
        assertTrue("the close stays inside the bar", close.left >= surface.left - 0.5.dp)
        assertTrue("the action stays inside the bar", delete.right <= surface.right + 0.5.dp)
        val image = compose.onNodeWithTag(SELECTION_BAR_SURFACE_TAG).captureToImage().toPixelMap()
        assertColor("the floating ground is surfaceOverlay", ground, image[image.width / 2, image.height / 2])
    }

    @Test
    fun insideScaffoldBottomSlotNothingIsDoubled() {
        var density = 1f
        var gap = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            gap = Weave.space.space4
            WeaveScaffold(
                modifier = Modifier.testTag("screen"),
                bottomBar = {
                    WeaveSelectionBar(
                        count = 3,
                        onClear = {},
                        actions = listOf(archive),
                        modifier = Modifier.testTag("bar"),
                    )
                },
                floatingAction = { WeaveFab(Weave.icons.add, "New", {}, Modifier.testTag("fab")) },
            ) { WeaveText("Content") }
        }
        compose.waitForIdle()
        val screen = bounds("screen")
        val restClose = bounds(SELECTION_BAR_CLOSE_TAG).bottom
        val restGap = (bounds("bar").top - bounds("fab").bottom).value
        dispatchInsets(WindowInsetsCompat.Builder().setInsets(navigationBarsType, Insets.of(0, 0, 0, (24 * density).toInt())).setVisible(navigationBarsType, true).build())
        val close = bounds(SELECTION_BAR_CLOSE_TAG).bottom
        val fabGap = (bounds("bar").top - bounds("fab").bottom).value
        assertEquals("the bottom inset is counted once", 24f, (restClose - close).value, 1.5f)
        assertEquals("the scaffold does not add it to what floats over it", restGap, fabGap, 1.5f)
        assertEquals(gap.value, fabGap, 1.5f)
        assertEquals("the bar still reaches the screen edge", screen.bottom.value, bounds("bar").bottom.value, 1f)
    }

    @Test
    fun focusTakesKeyboardInputAndEnterAndSpaceWork() {
        var inputMode: InputModeManager? = null
        var view: View? = null
        var cleared = 0
        compose.setWeaveContent(reduceMotion = true) {
            inputMode = LocalInputModeManager.current
            view = LocalView.current
            WeaveSelectionBar(count = 3, onClear = { cleared++ }, actions = listOf(archive))
        }
        compose.waitForIdle()
        compose.runOnIdle { inputMode!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).requestFocus()
        compose.waitForIdle()
        val config = compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).fetchSemanticsNode().config
        assertTrue("the close button is focused: ${config.getOrNull(SemanticsProperties.Focused)}", config.getOrNull(SemanticsProperties.Focused) == true)
        assertTrue("Android sees the focus too", info(view, compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG)).isFocused)
        compose.onNodeWithText("Archive").requestFocus()
        compose.waitForIdle()
        val actionConfig = compose.onNodeWithText("Archive").fetchSemanticsNode().config
        assertTrue("the action cell takes focus too", actionConfig.getOrNull(SemanticsProperties.Focused) == true)
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals("Enter activates the close button", 1, cleared)
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performKeyInput { pressKey(Key.Spacebar) }
        compose.waitForIdle()
        assertEquals("Space activates it too", 2, cleared)
    }

    @Test
    fun swappingWithTheNavBarAnimatesTheHeightAndAnInterruptedSwapEndsRight() {
        val items = (1..12).map { "Item $it" }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            val density = LocalDensity.current
            val motion = Weave.motion
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    val selection = rememberWeaveSelectionState<Int>()
                    Box(Modifier.fillMaxSize().testTag("screen")) {
                        Column(Modifier.fillMaxSize()) {
                            LazyColumn(Modifier.weight(1f)) {
                                items(items, key = { it }) { title ->
                                    val index = items.indexOf(title)
                                    WeaveListRow(
                                        title,
                                        Modifier.testTag("row-$index"),
                                        checked = selection.isSelected(index).takeIf { selection.active },
                                        onClick = { if (selection.active) selection.toggle(index) else selection.select(index) },
                                        onLongClick = {
                                            selection.enter()
                                            selection.select(index)
                                        },
                                    )
                                }
                            }
                            AnimatedContent(
                                targetState = selection.active,
                                transitionSpec = { motion.fadeThrough() },
                                modifier = Modifier.testTag("slot"),
                                label = "bar-swap",
                            ) { selecting ->
                                if (selecting) {
                                    WeaveSelectionBar(
                                        count = selection.count,
                                        onClear = { selection.clear() },
                                        actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", {})),
                                        modifier = Modifier.testTag("bar"),
                                    )
                                } else {
                                    WeaveNavBar(
                                        listOf(
                                            WeaveNavItem("today", "Today", Weave.icons.check),
                                            WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar),
                                        ),
                                        "today",
                                        {},
                                    )
                                }
                            }
                        }
                    }
            }
        }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        val navHeight = bounds("slot").height.value
        compose.onNodeWithTag("row-1").performTouchInput { click(center) }
        val heights = mutableListOf<Float>()
        val descriptions = mutableListOf<String?>()
        repeat(80) {
            compose.mainClock.advanceTimeByFrame()
            heights += bounds("slot").height.value
            if (compose.onAllNodesWithTag(SELECTION_BAR_COUNT_TAG).fetchSemanticsNodes().isNotEmpty()) {
                descriptions += countDescription()
            }
        }
        assertTrue("the swap animated the height: ${heights.distinct()}", heights.distinct().size > 4)
        val selectionHeight = heights.last()
        assertTrue("the selection bar is taller at 200 % text: $navHeight -> $selectionHeight", selectionHeight > navHeight + 1f)
        assertTrue("the count never flashed zero: $descriptions", descriptions.all { it == "1 selected" })
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).assertExists()
        compose.onNodeWithText("Today").assertDoesNotExist()

        // Interrupted: start leaving, then select again before the swap has finished.
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).performTouchInput { click(center) }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val leavingDescriptions = mutableListOf<String?>()
        if (compose.onAllNodesWithTag(SELECTION_BAR_COUNT_TAG).fetchSemanticsNodes().isNotEmpty()) {
            leavingDescriptions += countDescription()
        }
        assertTrue("leaving does not say zero selected: $leavingDescriptions", leavingDescriptions.all { it == "1 selected" })
        compose.onNodeWithTag("row-2").performTouchInput { click(center) }
        repeat(80) { compose.mainClock.advanceTimeByFrame() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG).assertExists()
        assertEquals("1 selected", countDescription())
        compose.onNodeWithText("Today").assertDoesNotExist()
        val end = bounds("slot").height.value
        assertEquals("the interrupted swap ends at the selection bar height", selectionHeight, end, 1.5f)
        repeat(5) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals(end, bounds("slot").height.value, 0.5f)
        }
    }



    /** Select all is either whole inline or lives whole in More; a fractional density never clips it. */
    @Test
    fun selectAllIsWholeInlineOrMovesBehindMore() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(2.625f)) {
                    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(DpSize(300.dp, 800.dp))) {
                        Column {
                            Box(Modifier.requiredWidth(300.dp)) {
                                WeaveSelectionBar(1, {}, emptyList(), Modifier.testTag("wide"), onSelectAll = {})
                            }
                            Box(Modifier.width(120.dp)) {
                                WeaveSelectionBar(1, {}, emptyList(), Modifier.testTag("narrow"), onSelectAll = {})
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val inline = textLayout("Select all")
        assertTrue("the inline Select all is whole with no ellipsis", !inline.isLineEllipsized(inline.lineCount - 1) && inline.lineCount == 1)
        // The narrow bar put it in More, not in a clipped inline button.
        assertEquals("one Select all in the tree (the inline one)", 1, compose.onAllNodesWithText("Select all", useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("More actions").performTouchInput { click(center) }
        compose.waitForIdle()
        val menuLayouts = mutableListOf<TextLayoutResult>()
        val nodes = compose.onAllNodesWithText("Select all", useUnmergedTree = true).fetchSemanticsNodes()
        for (node in nodes) node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(menuLayouts)
        val menu = menuLayouts.last()
        assertTrue("the More row has Select all whole", !menu.isLineEllipsized(menu.lineCount - 1) && menu.lineCount == 1)
    }

    @Test
    fun tamilAndHindiLabelsStayWhole() {
        var tamil = 0
        var hindi = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSelectionBar(
                count = 3,
                onClear = {},
                actions = listOf(
                    WeaveIconAction(Weave.icons.delete, "நீக்கு", { tamil++ }),
                    WeaveIconAction(Weave.icons.share, "साझा करें", { hindi++ }),
                ),
                modifier = Modifier.testTag("bar"),
            )
        }
        compose.waitForIdle()
        val tamilNode = compose.onNodeWithText("நீக்கு")
        val hindiNode = compose.onNodeWithText("साझा करें")
        tamilNode.assertExists()
        hindiNode.assertExists()
        assertEquals("the two labels share the same width", tamilNode.getBoundsInRoot().width.value, hindiNode.getBoundsInRoot().width.value, 1f)
        assertTrue("the Tamil label is whole", !textLayout("நீக்கு").isLineEllipsized(0) && textLayout("நீக்கு").lineCount == 1)
        assertTrue("the Hindi label is whole", !textLayout("साझा करें").isLineEllipsized(0) && textLayout("साझा करें").lineCount == 1)
        tamilNode.performTouchInput { click(center) }
        hindiNode.performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(1, tamil)
        assertEquals(1, hindi)
        compose.assertWeaveA11y()
    }

    @Test
    fun anInterruptedCountRollEndsRight() {
        var count by mutableIntStateOf(2)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveSelectionBar(count = count, onClear = {}, actions = listOf(archive, delete), modifier = Modifier.testTag("bar"))
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val rest = bounds("bar")
        count = 128
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        count = 5
        Snapshot.sendApplyNotifications()
        val images = mutableListOf<Int>()
        val descriptions = mutableListOf<String?>()
        repeat(50) {
            compose.mainClock.advanceTimeByFrame()
            descriptions += countDescription()
            images += pixelHash(compose.onNodeWithTag(SELECTION_BAR_COUNT_TAG).captureToImage().toPixelMap())
        }
        assertTrue("the count never said zero: $descriptions", descriptions.all { it != "0 selected" })
        assertTrue("the interrupted roll moved through frames: ${images.take(25).distinct().size}", images.take(25).distinct().size > 4)
        assertEquals("the roll ends on the final count", "5 selected", countDescription())
        assertEquals("the bar size never jumped", rest.height.value, bounds("bar").height.value, 0.5f)
        assertEquals("the digits settled", 1, images.takeLast(5).distinct().size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun menuItemTwoQuickTapsActOnceAndALaterTapWorksAgain() {
        var copied = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.width(360.dp)) {
                WeaveSelectionBar(
                    count = 3,
                    onClear = {},
                    actions = listOf(archive, delete, share),
                    overflow = listOf(WeaveIconAction(Weave.icons.copy, "Copy", { copied++ })),
                    modifier = Modifier.testTag("bar"),
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Copy").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two quick taps on a menu action act once", 1, copied)
        compose.onNodeWithText("Copy").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Copy").performClick()
        compose.waitForIdle()
        assertEquals("a later tap is heard again", 2, copied)
    }

    @Test
    fun theCallersModifierIsOnTheOutermostElement() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSelectionBar(
                count = 3,
                onClear = {},
                actions = listOf(archive, delete),
                modifier = Modifier.width(280.dp).testTag("bar"),
            )
        }
        compose.waitForIdle()
        val bar = bounds("bar")
        assertEquals(280f, bar.width.value, 2f)
        assertTrue("the content follows the bar's width", bounds(SELECTION_BAR_COUNT_TAG).right <= bar.right + 0.5.dp)
    }

    @Test
    fun closeAndActionsHave48dpTargetsThatDoNotOverlapAndAreReadOnce() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            Box(Modifier.width(360.dp)) {
                WeaveSelectionBar(
                    count = 3,
                    onClear = {},
                    actions = listOf(archive, delete, share),
                    onSelectAll = {},
                    modifier = Modifier.testTag("bar"),
                )
            }
        }
        compose.waitForIdle()
        val close = compose.onNodeWithTag(SELECTION_BAR_CLOSE_TAG)
        val archive = compose.onNodeWithText("Archive")
        val delete = compose.onNodeWithText("Delete")
        val more = compose.onNodeWithContentDescription("More actions")
        for (node in listOf(close, archive, delete, more)) {
            val rect = node.getBoundsInRoot()
            assertTrue("a target is at least 48dp wide: $rect", rect.width >= 47.5.dp)
            assertTrue("a target is at least 48dp tall: $rect", rect.height >= 47.5.dp)
            val platform = info(view, node)
            assertTrue("a target is clickable", platform.isClickable)
            assertTrue("a target is enabled", platform.isEnabled)
        }
        val clickableRects = listOf(close, archive, delete, more).map { it.getBoundsInRoot() }
        for (i in clickableRects.indices) for (j in i + 1 until clickableRects.size) {
            val a = clickableRects[i]
            val b = clickableRects[j]
            val overlap = a.left < b.right - 0.5.dp && b.left < a.right - 0.5.dp && a.top < b.bottom - 0.5.dp && b.top < a.bottom - 0.5.dp
            assertTrue("targets $i and $j overlap: $a, $b", !overlap)
        }
        val closeLabel = info(view, compose.onNodeWithContentDescription("Clear selection", useUnmergedTree = true))
        assertEquals("Clear selection", closeLabel.contentDescription?.toString())
        compose.onAllNodesWithContentDescription("Clear selection", useUnmergedTree = true).assertCountEquals(1)
        val moreLabel = info(view, compose.onNodeWithContentDescription("More actions", useUnmergedTree = true))
        assertEquals("More actions", moreLabel.contentDescription?.toString())
        compose.onAllNodesWithContentDescription("More actions", useUnmergedTree = true).assertCountEquals(1)
        assertEquals("Archive", info(view, compose.onNodeWithText("Archive", useUnmergedTree = true)).text?.toString())
        assertTrue("nothing repeats the label as a description", info(view, close).contentDescription.isNullOrEmpty())
        assertTrue("nothing repeats the label as a description", info(view, more).contentDescription.isNullOrEmpty())
        compose.assertWeaveA11y()
    }

    @Test
    fun anActionCallerThatAnswersAfter200msKeepsTheBarStable() {
        var count by mutableIntStateOf(3)
        var archived = 0
        var pending by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            LaunchedEffect(pending) {
                if (!pending) return@LaunchedEffect
                delay(200)
                count = count - 1
            }
            WeaveSelectionBar(
                count = count,
                onClear = {},
                actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", { archived++; pending = true })),
                modifier = Modifier.testTag("bar"),
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val rest = bounds("bar").height
        compose.onNodeWithText("Archive").performTouchInput {
            click(center)
            click(center)
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("two quick taps act once", 1, archived)
        assertEquals("3 selected", countDescription())
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("still 3 while the caller is answering", "3 selected", countDescription())
        compose.onNodeWithText("Archive").performTouchInput { click(center) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a tap while it answers still acts once", 1, archived)
        compose.mainClock.advanceTimeBy(150)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the caller answered", 2, count)
        assertEquals("2 selected", countDescription())
        assertEquals("the bar height stayed", rest.value, bounds("bar").height.value, 0.5f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun allStatesPassTheAccessibilityRules() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveSelectionBar(count = 1, onClear = {}, actions = emptyList(), onSelectAll = {})
                WeaveSelectionBar(
                    count = 128,
                    onClear = {},
                    actions = listOf(archive, delete, share, edit),
                    onSelectAll = {},
                    overflow = listOf(copy, link),
                )
                WeaveSelectionBar(
                    count = 5,
                    onClear = {},
                    actions = listOf(
                        WeaveIconAction(Weave.icons.archive, "Archive", {}, enabled = false),
                        delete,
                    ),
                )
            }
        }
        compose.assertWeaveA11y()
    }


    private fun dispatchInsets(insets: WindowInsetsCompat) {
        compose.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets) }
        compose.waitForIdle()
    }

    private fun assertColor(message: String, expected: Color, actual: Color) {
        assertTrue(
            "$message: expected $expected, got $actual",
            kotlin.math.abs(expected.red - actual.red) < 0.03f &&
                kotlin.math.abs(expected.green - actual.green) < 0.03f &&
                kotlin.math.abs(expected.blue - actual.blue) < 0.03f,
        )
    }

    private companion object {
        val navigationBarsType = WindowInsetsCompat.Type.navigationBars()
        val systemBarsType = WindowInsetsCompat.Type.systemBars()
        val imeType = WindowInsetsCompat.Type.ime()
        val cutoutType = WindowInsetsCompat.Type.displayCutout()
    }

    @Test
    fun aLeavingBarKeepsItsLooks() {
        var count by mutableIntStateOf(3)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Box(Modifier.testTag("bar")) {
                WeaveSelectionBar(count, {}, listOf(WeaveIconAction(Weave.icons.delete, "Delete", {})), onSelectAll = {})
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val before = compose.onNodeWithTag("bar").captureToImage().toPixelMap().buffer.copyOf()
        count = 0
        Snapshot.sendApplyNotifications()
        repeat(6) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("nothing turns grey", before.contentEquals(compose.onNodeWithTag("bar").captureToImage().toPixelMap().buffer))
    }
}
