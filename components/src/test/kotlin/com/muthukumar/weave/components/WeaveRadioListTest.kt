package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.quill.QuillMode
import com.muthukumar.weave.theme.quill.QuillTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs
import kotlin.math.roundToInt

/** The radio list: its look, one radio node per row, disabled options, hand-over, keyboard, RTL and focus. */
@RunWith(RobolectricTestRunner::class)
class WeaveRadioListTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun radioList() = compose.weaveSnapshot("WeaveRadioList", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }, subtitle = { o -> "Follows the device".takeIf { o == "System" } })
    }

    @Test
    fun radioListStates() = compose.weaveSnapshot("WeaveRadioList_states", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
            WeaveRadioList(
                listOf("Delivery", "Express", "Pickup"),
                "Delivery",
                {},
                { it },
                subtitle = { o ->
                    when (o) {
                        "Delivery" -> "Arrives in 2–4 days"
                        "Express" -> "Tomorrow by 6 pm"
                        else -> "Unavailable at this store"
                    }
                },
                enabled = { it != "Pickup" },
            )
            WeaveRadioList(
                listOf("Light", "Dark", "System"),
                "System",
                {},
                { it },
                subtitle = { if (it == "System") "Follows the device" else null },
                enabled = { it != "System" },
            )
        }
    }

    @Test
    fun radioListLong() = compose.weaveSnapshot("WeaveRadioList_long", weaveVariants(TestThemes.all)) {
        WeaveRadioList(
            listOf("Standard", "Collect"),
            "Collect",
            {},
            { if (it == "Standard") "Standard delivery" else "Reconcile the quarterly supplier invoices for the north region" },
            subtitle = { o ->
                if (o == "Standard") "Arrives in two to four working days"
                else "The title and subtitle wrap to two lines and end in an ellipsis when they do not fit on a phone at the largest font scale"
            },
            enabled = { it != "Collect" },
        )
    }

    @Test
    fun radioListFocus() {
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(TestThemes.all.first().defaultLight)
        var seen by mutableStateOf(InputMode.Touch)
        compose.setContent {
            val manager = LocalInputModeManager.current
            val modeSeen = manager.inputMode
            SideEffect { seen = modeSeen }
            LaunchedEffect(manager) { manager.requestInputMode(InputMode.Keyboard) }
            WeaveTheme(theme, mode = mode, reduceMotion = true) {
                Box(Modifier.testTag("snap").background(Weave.colors.background).padding(Weave.space.space4)) {
                    WeaveRadioList(
                        listOf("Light", "Dark", "System"),
                        "Dark",
                        {},
                        { it },
                        subtitle = { if (it == "System") "Follows the device" else null },
                    )
                }
            }
        }
        for (t in TestThemes.all) for (m in t.modes) {
            theme = t
            mode = m
            compose.waitForIdle()
            compose.onNodeWithText("Light").requestFocus()
            compose.waitForIdle()
            val config = compose.onNodeWithText("Light").fetchSemanticsNode().config
            assertEquals("the row is focused", true, config.getOrNull(SemanticsProperties.Focused))
            assertEquals(InputMode.Keyboard, seen)
            compose.onNodeWithTag("snap").captureRoboImage(
                "src/test/snapshots/WeaveRadioList_focus/${t.name}_${m.key}_keyboard.png",
                roborazziOptions = WeaveRoborazziOptions,
            )
        }
    }

    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }

    private fun showQuill(reduceMotion: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                QuillTheme(mode = QuillMode.Light, reduceMotion = reduceMotion) {
                    Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                        content()
                    }
                }
            }
        }
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) { content() }
            }
        }
    }

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun Color.near(other: Color, tolerance: Float = 0.03f): Boolean =
        abs(red - other.red) < tolerance && abs(green - other.green) < tolerance &&
            abs(blue - other.blue) < tolerance && abs(alpha - other.alpha) < tolerance

    /** The dot pixels of [option]'s row in the captured list image. */
    private fun dotPixels(map: PixelMap, option: String, color: Color, rtl: Boolean = false, groupTag: String = "group"): Int {
        val group = compose.onNodeWithTag(groupTag).fetchSemanticsNode().boundsInRoot
        val row = compose.onNodeWithText(option, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val cy = (row.center.y - group.top).roundToInt()
        val cx = if (rtl) 26 else map.width - 26
        var count = 0
        for (y in cy - 5..cy + 5) for (x in cx - 5..cx + 5) {
            if (x in 0 until map.width && y in 0 until map.height && map[x, y].near(color)) count++
        }
        return count
    }

    @Test
    fun eachRowIsOneRadioButtonThatSaysItsTitleAndSubtitleOnce() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveRadioList(
                    listOf("Light", "Dark", "System"),
                    "System",
                    {},
                    { it },
                    Modifier.testTag("group"),
                    subtitle = { if (it == "System") "Follows the device" else null },
                )
            }
        }
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected), useUnmergedTree = true)
            .assertCountEquals(3)
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton), useUnmergedTree = true)
            .assertCountEquals(3)
        for ((option, selected) in listOf("Light" to false, "Dark" to false, "System" to true)) {
            val node = compose.onNodeWithText(option)
            node.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            if (selected) node.assertIsSelected() else node.assertIsNotSelected()
            val config = node.fetchSemanticsNode().config
            val words = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
            val expected = if (option == "System") listOf("System", "Follows the device") else listOf(option)
            assertEquals("the row reads its title and subtitle once", expected, words)
            assertEquals("no second description", null, config.getOrNull(SemanticsProperties.ContentDescription))
        }
        val group = compose.onNodeWithTag("group").fetchSemanticsNode().config
        assertEquals(CollectionInfo(rowCount = 3, columnCount = 1), group.getOrNull(SemanticsProperties.CollectionInfo))
        assertNotNull("the group is a selectable group", group.getOrNull(SemanticsProperties.SelectableGroup))
        val item = requireNotNull(compose.onNodeWithText("System").fetchSemanticsNode().config.getOrNull(SemanticsProperties.CollectionItemInfo))
        assertEquals(2, item.rowIndex)
        assertEquals(1, item.rowSpan)
        assertEquals(0, item.columnIndex)
        assertEquals(1, item.columnSpan)
    }

    @Test
    fun thePlatformSeesRadioButtonsWithTheirStateAndGroup() {
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                WeaveRadioList(
                    listOf("Light", "Dark", "System"),
                    "System",
                    {},
                    { it },
                    Modifier.testTag("group"),
                    subtitle = { if (it == "System") "Follows the device" else null },
                    enabled = { it != "Dark" },
                )
            }
        }
        compose.waitForIdle()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        fun infoOf(text: String, unmerged: Boolean = false): AccessibilityNodeInfo {
            val node = compose.onNodeWithText(text, useUnmergedTree = unmerged).fetchSemanticsNode()
            return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node for $text is not in the tree" }
        }
        val system = infoOf("System")
        assertTrue("selected is reported to Android", system.isCheckable && system.isChecked)
        assertEquals("selected is said once", "Selected", system.stateDescription?.toString())
        assertTrue(system.isEnabled)
        val spoken = listOfNotNull(system.text?.toString(), system.contentDescription?.toString()).joinToString(" ")
        assertFalse("the control does not repeat its words", spoken.contains("System"))
        assertEquals("title said once on the text node", "System", infoOf("System", unmerged = true).text?.toString())
        assertEquals("subtitle said once on the text node", "Follows the device", infoOf("Follows the device", unmerged = true).text?.toString())
        val light = infoOf("Light")
        assertFalse("not selected is reported", light.isChecked)
        assertEquals("Not selected", light.stateDescription?.toString())
        assertTrue(light.isEnabled)
        val dark = infoOf("Dark")
        assertFalse("disabled is reported", dark.isEnabled)
        assertFalse(dark.isChecked)
        val groupNode = compose.onNodeWithTag("group").fetchSemanticsNode()
        val group = requireNotNull(provider.createAccessibilityNodeInfo(groupNode.id)) { "the group is not in the tree" }
        assertNotNull("the group is a collection on Android", group.collectionInfo)
        assertEquals(3, group.collectionInfo.rowCount)
        assertEquals(1, group.collectionInfo.columnCount)
        val itemInfo = system.collectionItemInfo
        assertNotNull("the row says where it is on Android", itemInfo)
        assertEquals(2, itemInfo.rowIndex)
    }

    @Test
    fun tappingMovesTheChoiceAndTicksOnlyWhenItChanges() {
        var selected by mutableStateOf("Light")
        var calls = mutableListOf<String>()
        show {
            WeaveRadioList(
                listOf("Light", "Dark", "System"),
                selected,
                { calls += it; selected = it },
                { it },
                Modifier.testTag("group"),
            )
        }
        compose.onNodeWithText("Dark").performTouchInput { click() }
        assertEquals("Dark", selected)
        assertEquals(listOf("Dark"), calls)
        assertEquals(listOf(HapticFeedbackType.SegmentTick), played.toList())

        played.clear()
        compose.onNodeWithText("Dark").performTouchInput { click() }
        assertEquals("a selected option still calls onSelect", listOf("Dark", "Dark"), calls)
        assertEquals("but nothing changed, so no haptic", emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun aDisabledOptionIsGreyedSilentAndIgnoresTaps() {
        var selected by mutableStateOf("Light")
        var calls = 0
        compose.mainClock.autoAdvance = false
        showQuill(reduceMotion = true) {
            WeaveRadioList(
                listOf("Light", "Pickup"),
                selected,
                { calls++; selected = it },
                { it },
                Modifier.testTag("group"),
                enabled = { it != "Pickup" },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Pickup").assertIsNotEnabled().assertIsNotSelected()
        val page = compose.onNodeWithTag("page")
        val pageBounds = page.fetchSemanticsNode().boundsInRoot
        val rest = page.captureToImage().toPixelMap().buffer.copyOf()
        compose.onNodeWithText("Pickup").performTouchInput { down(center) }
        repeat(8) {
            compose.mainClock.advanceTimeBy(32)
            assertTrue("a disabled option draws no press", rest.contentEquals(page.captureToImage().toPixelMap().buffer.copyOf()))
        }
        compose.onNodeWithText("Pickup").performTouchInput { up() }
        assertEquals(0, calls)
        assertEquals("Light", selected)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())

        // Its text is muted, not just marked disabled in semantics.
        val map = page.captureToImage().toPixelMap()
        fun darkestIn(text: String): Float {
            val b = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            var min = 1f
            for (y in b.top.toInt()..b.bottom.toInt()) for (x in b.left.toInt()..b.right.toInt()) {
                val px = x - pageBounds.left.toInt()
                val py = y - pageBounds.top.toInt()
                if (px in 0 until map.width && py in 0 until map.height) min = minOf(min, map[px, py].luminance())
            }
            return min
        }
        assertTrue("the disabled label is greyed: ${darkestIn("Pickup")} vs ${darkestIn("Light")}", darkestIn("Pickup") > darkestIn("Light") + 0.1f)
    }

    @Test
    fun theSelectedOptionCanBeDisabledAndStillShowsItsSelection() {
        var calls = 0
        showQuill(reduceMotion = true) {
            WeaveRadioList(
                listOf("Light", "System"),
                "System",
                { calls++ },
                { it },
                Modifier.testTag("group"),
                enabled = { it != "System" },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("System").assertIsSelected().assertIsNotEnabled()
        val map = pixels("group")
        val group = compose.onNodeWithTag("group").fetchSemanticsNode().boundsInRoot
        val row = compose.onNodeWithText("System", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val cy = (row.center.y - group.top).roundToInt()
        val cx = map.width - 26
        var disabledDot = 0
        var accentDot = 0
        val disabled = QuillTheme.Light.colors.textDisabled
        val accent = QuillTheme.Light.colors.accent
        for (y in cy - 5..cy + 5) for (x in cx - 5..cx + 5) {
            val c = map[x, y]
            if (c.near(disabled)) disabledDot++
            if (c.near(accent)) accentDot++
        }
        assertTrue("the selected disabled option still draws its dot: $disabledDot", disabledDot > 20)
        assertEquals("muted, not accent", 0, accentDot)
        compose.onNodeWithText("System").performTouchInput { click() }
        assertEquals(0, calls)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun disabledWhilePressedDoesNothingOnRelease() {
        var allow by mutableStateOf(true)
        var selected by mutableStateOf("Light")
        var calls = 0
        show {
            WeaveRadioList(
                listOf("Light", "Dark"),
                selected,
                { calls++; selected = it },
                { it },
                Modifier.testTag("group"),
                enabled = { it != "Dark" || allow },
            )
        }
        compose.mainClock.autoAdvance = false
        val dark = compose.onNodeWithText("Dark")
        dark.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { allow = false }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Dark").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0, calls)
        assertEquals("Light", selected)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun aRefusingOrLateCallerSeesNothingMoveEarly() {
        var selected by mutableStateOf("Light")
        var requests = 0
        compose.mainClock.autoAdvance = false
        showQuill(reduceMotion = false) {
            WeaveRadioList(
                listOf("Light", "Dark"),
                selected,
                { requests++ },
                { it },
                Modifier.testTag("group"),
            )
        }
        compose.mainClock.advanceTimeBy(200)
        val accent = QuillTheme.Light.colors.accent
        val before = pixels("group")
        val lightBefore = dotPixels(before, "Light", accent)
        assertTrue("the selected dot is drawn", lightBefore > 20)
        compose.onNodeWithText("Dark").performTouchInput { click() }
        assertEquals(1, requests)
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Light").assertIsSelected()
        compose.onNodeWithText("Dark").assertIsNotSelected()
        val during = pixels("group")
        assertEquals("the old dot stays while the caller refuses", lightBefore, dotPixels(during, "Light", accent))
        assertEquals("and the new one does not fill", 0, dotPixels(during, "Dark", accent))
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { selected = "Dark" }
        Snapshot.sendApplyNotifications()
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Dark").assertIsSelected()
        assertTrue("the caller's late answer moves the radio", dotPixels(pixels("group"), "Dark", accent) > 20)
    }

    @Test
    fun theSelectionHandOverNeverShowsTwoFullDots() {
        var selected by mutableStateOf("Light")
        compose.mainClock.autoAdvance = false
        showQuill(reduceMotion = false) {
            WeaveRadioList(
                listOf("Light", "Dark"),
                selected,
                { selected = it },
                { it },
                Modifier.testTag("group"),
            )
        }
        compose.mainClock.advanceTimeBy(200)
        val accent = QuillTheme.Light.colors.accent
        val full = dotPixels(pixels("group"), "Light", accent)
        assertTrue(full > 20)
        assertEquals(0, dotPixels(pixels("group"), "Dark", accent))
        compose.runOnIdle { selected = "Dark" }
        Snapshot.sendApplyNotifications()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val map = pixels("group")
            val light = dotPixels(map, "Light", accent)
            val dark = dotPixels(map, "Dark", accent)
            assertFalse("two full dots at once: light=$light dark=$dark of $full", light >= full - 1 && dark >= full - 1)
        }
        compose.mainClock.advanceTimeBy(2_000)
        val settled = pixels("group")
        assertEquals(0, dotPixels(settled, "Light", accent))
        assertEquals(full, dotPixels(settled, "Dark", accent))
    }

    @Test
    fun rightToLeftPutsTheRadioAtTheStartAndTextAtTheEnd() {
        var rtl by mutableStateOf(false)
        compose.setContent {
            QuillTheme(mode = QuillMode.Light, reduceMotion = true) {
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveRadioList(listOf("Light", "Dark"), "Light", {}, { it }, Modifier.testTag("group"))
                    }
                }
            }
        }
        compose.waitForIdle()
        val accent = QuillTheme.Light.colors.accent
        fun radioCenterX(): Float {
            val map = pixels("group")
            val group = compose.onNodeWithTag("group").fetchSemanticsNode().boundsInRoot
            val row = compose.onNodeWithText("Light", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val cy = (row.center.y - group.top).roundToInt()
            var minX = Int.MAX_VALUE
            var maxX = Int.MIN_VALUE
            for (y in cy - 12..cy + 12) for (x in 0 until map.width) {
                if (map[x, y].near(accent)) {
                    minX = minOf(minX, x); maxX = maxOf(maxX, x)
                }
            }
            assertTrue("the selected radio is drawn", maxX >= minX)
            return (minX + maxX) / 2f
        }
        fun textBounds(): Rect =
            compose.onNodeWithText("Light", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

        val ltrCenter = radioCenterX()
        assertTrue("LTR radio is at the end, right of the text: $ltrCenter vs ${textBounds().right}", ltrCenter > textBounds().right)
        compose.runOnIdle { rtl = true }
        Snapshot.sendApplyNotifications()
        compose.waitForIdle()
        val rtlCenter = radioCenterX()
        assertTrue("RTL radio is at the start, left of the text: $rtlCenter vs ${textBounds().left}", rtlCenter < textBounds().left)
    }

    private class Device(start: InputMode) : InputModeManager {
        var mode by mutableStateOf(start)
            private set
        override val inputMode: InputMode get() = mode
        override fun requestInputMode(inputMode: InputMode): Boolean {
            mode = inputMode
            return true
        }
    }

    @Test
    fun keyboardTabAndArrowsReachEveryRowAndSpaceChooses() {
        var selected by mutableStateOf("Light")
        val device = Device(InputMode.Keyboard)
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides device, LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveRadioList(
                        listOf("Light", "Dark", "System"),
                        selected,
                        { selected = it },
                        { it },
                        Modifier.testTag("group"),
                    )
                }
            }
        }
        compose.onNodeWithText("Light").requestFocus()
        compose.waitForIdle()
        assertEquals(true, compose.onNodeWithText("Light").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
        // Arrows reach every row.
        compose.onNodeWithText("Light").performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        assertEquals(true, compose.onNodeWithText("Dark").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
        compose.onNodeWithText("Dark").performKeyInput { pressKey(Key.Spacebar) }
        compose.waitForIdle()
        assertEquals("Space chooses the focused row", "Dark", selected)
        compose.onNodeWithText("Dark").performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        assertEquals(true, compose.onNodeWithText("System").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
        // And Tab reaches a row too.
        compose.onNodeWithText("Light").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithText("Light").performKeyInput { pressKey(Key.Tab) }
        compose.waitForIdle()
        assertEquals(true, compose.onNodeWithText("Dark").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
    }

    @Test
    fun everyStatePassesTheAccessibilityAuditAtNormalAndLargeText() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveRadioList(
                    listOf("Delivery", "Express", "Pickup"),
                    "Delivery",
                    {},
                    { it },
                    subtitle = { if (it == "Pickup") "Unavailable at this store" else null },
                    enabled = { it != "Pickup" },
                )
                WeaveRadioList(
                    listOf("Light", "System"),
                    "System",
                    {},
                    { it },
                    enabled = { it != "System" },
                )
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    WeaveRadioList(
                        listOf("Standard delivery", "Reconcile the quarterly supplier invoices for the north region"),
                        "Standard delivery",
                        {},
                        { it },
                        subtitle = { "Arrives in two to four working days" },
                        enabled = { it == "Standard delivery" },
                    )
                }
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionSnapsTheDot() {
        var selected by mutableStateOf("Light")
        compose.mainClock.autoAdvance = false
        showQuill(reduceMotion = true) {
            WeaveRadioList(listOf("Light", "Dark"), selected, { selected = it }, { it }, Modifier.testTag("group"))
        }
        compose.mainClock.advanceTimeBy(200)
        val accent = QuillTheme.Light.colors.accent
        compose.runOnIdle { selected = "Dark" }
        Snapshot.sendApplyNotifications()
        val frames = List(6) {
            compose.mainClock.advanceTimeByFrame()
            val map = pixels("group")
            dotPixels(map, "Light", accent) to dotPixels(map, "Dark", accent)
        }
        compose.mainClock.advanceTimeBy(2_000)
        val settled = pixels("group")
        val full = dotPixels(settled, "Dark", accent)
        assertTrue("the new dot is drawn", full > 20)
        assertEquals(0, dotPixels(settled, "Light", accent))
        assertTrue("no partial dots: $frames", frames.none { (light, dark) -> light in 1 until full || dark in 1 until full })
        assertTrue("the dot snaps by a couple of frames: $frames", frames.take(4).any { (light, dark) -> light == 0 && dark == full })
    }
}
