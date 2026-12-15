package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The search field: its look, motion, keyboard and screen-reader behaviour. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchFieldTest {
    @get:Rule val compose = createComposeRule()

    private var view: View? = null
    private var density = 1f

    private val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }

    private class FakeKeyboard : SoftwareKeyboardController {
        var hides = 0
        var shows = 0
        override fun show() { shows++ }
        override fun hide() { hides++ }
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun textBounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun field() = compose.onNode(editable, useUnmergedTree = true)
    private fun fieldNode() = field().fetchSemanticsNode()
    private fun fieldConfig() = fieldNode().config
    private fun focused(): Boolean = fieldConfig().getOrNull(SemanticsProperties.Focused) == true

    private fun setSearch(
        fake: FakeKeyboard? = null,
        window: WeaveTestWidth = WeaveTestWidth.Phone,
        keyboardMode: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        compose.setWeaveContent(window = window, reduceMotion = true) {
            view = LocalView.current
            density = LocalDensity.current.density
            if (keyboardMode) {
                val inputMode = LocalInputModeManager.current
                LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
            }
            CompositionLocalProvider(LocalSoftwareKeyboardController provides fake) { content() }
        }
    }

    private fun focusField() {
        field().requestFocus()
        compose.waitForIdle()
        assertTrue("the field is focused", focused())
    }

    private fun nodeInfo(): AccessibilityNodeInfo {
        val node = fieldNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the field node is not in the tree" }
    }

    /** The collapsed search is the field's own pill: it widens from the same start edge and the icon never moves. */
    @Test
    fun searchFieldGrowsAroundItsIcon() {
        var query by mutableStateOf("")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.testTag("row").fillMaxWidth()) { WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true) }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val icon = bounds(SEARCH_ICON_TAG)
        val closed = bounds("pill")
        val height = bounds("row").height
        assertEquals("a round button", 44f, closed.width, 0f)
        assertEquals("the icon is centred in it", closed.center.x, icon.center.x, 1f)
        compose.onNodeWithContentDescription("Search").performClick()
        val widths = List(60) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("the icon stays put", icon.center.x, bounds(SEARCH_ICON_TAG).center.x, 0.5f)
            assertEquals("nothing below it moves", height, bounds("row").height, 0f)
            assertEquals("the start edge stays put", closed.left, bounds("pill").left, 0f)
            bounds("pill").width
        }
        assertTrue("grows over several frames: $widths", widths.zipWithNext().all { (a, b) -> b >= a } && widths.distinct().size > 6)
        assertEquals(360f, widths.last(), 0f)
        compose.onNode(hasSetTextAction()).assertExists()
        assertTrue("typing can start at once", compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Focused, true)).fetchSemanticsNode().size.width > 0)
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(44f, bounds("pill").width, 0f)
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    /** The control that only opens a search looks exactly like the search field: same shape, border, ground and text. */
    @Test
    fun theSearchTriggerLooksLikeTheSearchField() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveSearchField("", {}, Modifier.testTag("field"), placeholder = "Search tasks")
                    WeaveSearchField(onClick = {}, Modifier.testTag("trigger"), placeholder = "Search tasks")
                }
            }
        }
        val field = compose.onNodeWithTag("field").captureToImage().toPixelMap()
        val trigger = compose.onNodeWithTag("trigger").captureToImage().toPixelMap()
        assertEquals(field.width to field.height, trigger.width to trigger.height)
        // The pill itself, left of the icon and right of the words: shape, border and ground.
        val pill = (0 until field.width).filter { it < 12 || it > 200 }
        val off = (0 until field.height).sumOf { y -> pill.count { x -> abs(field[x, y].red - trigger[x, y].red) > 0.02f } }
        assertEquals("pixels of the pill that differ", 0, off)
        val (inField, inTrigger) = compose.onAllNodesWithText("Search tasks", useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        assertEquals(inField.left, inTrigger.left, 0f)
        assertEquals(inField.top - bounds("field").top, inTrigger.top - bounds("trigger").top, 1f)
    }

    /** An empty field says its label once; a filled one says its text and its label. */
    @Test
    fun labelIsSaidOnceAndNeverReplacedByThePlaceholder() {
        var query by mutableStateOf("")
        setSearch { WeaveSearchField(query, { query = it }, placeholder = "Search tasks", label = "Find a task") }
        compose.waitForIdle()
        var info = nodeInfo()
        assertEquals("Find a task", info.hintText.toString())
        assertNull("not a description", info.contentDescription)
        assertTrue("no text yet", info.text.isNullOrEmpty())
        val placeholder = compose.onNodeWithText("Search tasks", useUnmergedTree = true).fetchSemanticsNode()
        val placeholderInfo = view?.accessibilityNodeProvider?.createAccessibilityNodeInfo(placeholder.id)
        assertFalse("the drawn placeholder is hidden from TalkBack", placeholderInfo?.isVisibleToUser == true)
        compose.runOnIdle { query = "milk" }
        compose.waitForIdle()
        info = nodeInfo()
        assertEquals("milk", info.text.toString())
        assertEquals("Find a task", info.hintText.toString())
        assertNull("only the label and the text are heard", info.contentDescription)
    }

    /** The collapsed round button is named by label, not by what it would search. */
    @Test
    fun collapsedRoundButtonSaysTheLabel() {
        setSearch { WeaveSearchField("", {}, placeholder = "Type here", label = "Find a task", collapsible = true) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Find a task").assertExists()
        compose.onNodeWithContentDescription("Type here").assertDoesNotExist()
    }

    /** Search fires once on the IME action with the exact text, hides the keyboard and keeps focus. */
    @Test
    fun searchActionFiresOnceWithExactTextAndHidesTheKeyboard() {
        var query by mutableStateOf("")
        var searches = mutableListOf<String>()
        val keyboard = FakeKeyboard()
        setSearch(keyboard) { WeaveSearchField(query, { query = it }, onSearch = { searches += it }) }
        focusField()
        field().performTextInput("  98765 43210  ")
        compose.waitForIdle()
        assertEquals("  98765 43210  ", query)
        field().performImeAction()
        compose.waitForIdle()
        assertEquals(listOf("  98765 43210  "), searches)
        assertEquals("the keyboard asked to hide", 1, keyboard.hides)
        assertTrue("the field keeps focus", focused())
        // An empty field still calls it with the empty string, once.
        compose.runOnIdle { query = "" }
        compose.waitForIdle()
        field().performImeAction()
        compose.waitForIdle()
        compose.runOnIdle { query = "   " }
        compose.waitForIdle()
        field().performImeAction()
        compose.waitForIdle()
        assertEquals(listOf("  98765 43210  ", "", "   "), searches)
        assertEquals(3, keyboard.hides)
        assertTrue("still focused", focused())
    }

    /** Hardware Enter and the number pad's Enter call onSearch once each, never twice, and a held Enter does not repeat. */
    @Test
    fun enterKeysCallSearchOnceAndHoldingDoesNotRepeat() {
        var query by mutableStateOf("98765 43210")
        var searches = 0
        val keyboard = FakeKeyboard()
        setSearch(keyboard) { WeaveSearchField(query, { query = it }, onSearch = { searches++ }) }
        focusField()
        assertEquals(ImeAction.Search, fieldConfig().getOrNull(SemanticsProperties.ImeAction))
        field().performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals("Enter calls search once", 1, searches)
        field().performKeyInput { pressKey(Key.NumPadEnter) }
        compose.waitForIdle()
        assertEquals("number-pad Enter calls search once", 2, searches)
        field().performKeyInput { pressKey(Key.Enter, pressDurationMillis = 1_000) }
        compose.waitForIdle()
        assertEquals("holding Enter does not repeat", 3, searches)
        assertEquals("each search hid the keyboard", 3, keyboard.hides)
        assertTrue("focus stays", focused())
    }

    /** A search without onSearch keeps today's keyboard action and does not hide the keyboard itself. */
    @Test
    fun withoutOnSearchTheKeyboardKeyStaysAsToday() {
        var query by mutableStateOf("milk")
        val keyboard = FakeKeyboard()
        setSearch(keyboard) { WeaveSearchField(query, { query = it }) }
        focusField()
        val ime = fieldConfig().getOrNull(SemanticsProperties.ImeAction)
        assertTrue("default IME action", ime == null || ime == ImeAction.Default)
        compose.waitForIdle()
        assertEquals(0, keyboard.hides)
        assertTrue(focused())
    }

    /** While the keyboard still composes a Tamil or Hindi word, the whole text is sent to onSearch. */
    @Test
    fun composingTamilWordArrivesWholeAtSearch() {
        var query by mutableStateOf("")
        var searches = mutableListOf<String>()
        setSearch { WeaveSearchField(query, { query = it }, onSearch = { searches += it }) }
        focusField()
        val connection = compose.runOnUiThread {
            requireNotNull(view?.onCreateInputConnection(android.view.inputmethod.EditorInfo())) { "no input connection" }
        }
        compose.runOnUiThread { connection.setComposingText("தமிழ்", 1) }
        compose.waitForIdle()
        assertEquals("தமிழ்", query)
        field().performImeAction()
        compose.waitForIdle()
        assertEquals(listOf("தமிழ்"), searches)
        compose.runOnIdle { query = "" }
        compose.waitForIdle()
        compose.runOnUiThread { connection.setComposingText("नमस्ते", 1) }
        compose.waitForIdle()
        assertEquals("नमस्ते", query)
        field().performImeAction()
        compose.waitForIdle()
        assertEquals(listOf("தமிழ்", "नमस्ते"), searches)
    }

    /** A keyboard commits its corrected word and presses Search in one go, before anything is composed again. */
    @Test
    fun aWordCommittedTogetherWithSearchIsSearchedFor() {
        var query by mutableStateOf("")
        val searches = mutableListOf<String>()
        setSearch { WeaveSearchField(query, { query = it }, onSearch = { searches += it }) }
        focusField()
        val connection = compose.runOnUiThread {
            requireNotNull(view?.onCreateInputConnection(android.view.inputmethod.EditorInfo())) { "no input connection" }
        }
        val search = requireNotNull(fieldConfig()[SemanticsActions.OnImeAction].action)
        compose.runOnUiThread {
            connection.commitText("milk", 1)
            search()
        }
        compose.waitForIdle()
        assertEquals("milk", query)
        assertEquals(listOf("milk"), searches)
    }

    /** Closing the empty search with its X, while something else is being written, leaves that field alone. */
    @Test
    fun closingAnEmptySearchDoesNotTakeFocusFromAnotherField() {
        var query by mutableStateOf("")
        setSearch {
            Column {
                WeaveSearchField(query, { query = it }, collapsible = true)
                WeaveInlineTextField("note", {}, Modifier.testTag("note"))
            }
        }
        compose.onNodeWithContentDescription("Search").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("note").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Search").assertExists()
        compose.onNodeWithTag("note").assertIsFocused()
    }

    /** Escape clears the text and keeps focus; Escape on an empty field leaves it, consuming both key edges. */
    @Test
    fun escapeClearsThenLeavesAndConsumesBothEdges() {
        var query by mutableStateOf("milk")
        var outsideDown = 0
        var outsideUp = 0
        setSearch(keyboardMode = true) {
            Column(Modifier.onKeyEvent { event ->
                if (event.key == Key.Escape) {
                    if (event.type == KeyEventType.KeyDown) outsideDown++
                    if (event.type == KeyEventType.KeyUp) outsideUp++
                }
                false
            }) {
                WeaveSearchField(query, { query = it }, Modifier.testTag("search"))
            }
        }
        focusField()
        field().performKeyInput { pressKey(Key.Escape) }
        compose.waitForIdle()
        assertEquals("text cleared", "", query)
        assertTrue("focus stays in the field", focused())
        assertEquals("the outside handler did not see Escape", 0, outsideDown + outsideUp)
        // Empty: leaves the field and the event does not reach the outside either.
        field().performKeyInput { pressKey(Key.Escape) }
        compose.waitForIdle()
        assertFalse("focus left the field", focused())
        assertEquals("the outside handler still saw nothing", 0, outsideDown + outsideUp)
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        assertFalse("focus does not jump back into the field", focused())
        // The field can be focused again by the person afterwards.
        focusField()
        field().performTextInput("tea")
        compose.waitForIdle()
        assertEquals("tea", query)
    }

    /** Escape on a collapsible empty field closes it to the round button, and focus does not jump back in. */
    @Test
    fun escapeOnEmptyCollapsibleClosesToTheRoundButton() {
        var query by mutableStateOf("")
        setSearch(keyboardMode = true) { WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true) }
        compose.onNodeWithContentDescription("Search").performClick()
        compose.waitForIdle()
        focusField()
        field().performKeyInput { pressKey(Key.Escape) }
        compose.waitForIdle()
        assertEquals(44f * density, bounds("pill").width, 1f)
        field().assertDoesNotExist()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        field().assertDoesNotExist()
        compose.onNodeWithContentDescription("Search").assertExists()
    }

    /** Focus on the clear button counts as being in the field for Escape. */
    @Test
    fun escapeOnTheClearButtonCountsAsInTheField() {
        var query by mutableStateOf("milk")
        setSearch(keyboardMode = true) { WeaveSearchField(query, { query = it }) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Clear search").requestFocus()
        compose.waitForIdle()
        assertFalse("focus is on the clear button, not the field", focused())
        compose.onNodeWithContentDescription("Clear search").performKeyInput { pressKey(Key.Escape) }
        compose.waitForIdle()
        assertEquals("", query)
        assertTrue("focus stays in the field", focused())
        compose.onNodeWithContentDescription("Clear search").assertDoesNotExist()
    }

    /** Without focus, Escape goes on to whatever is outside; the field is left alone. */
    @Test
    fun escapeWithoutFocusReachesTheOutside() {
        var query by mutableStateOf("milk")
        var outside = 0
        setSearch(keyboardMode = true) {
            Column(Modifier.onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) outside++
                false
            }) {
                WeaveSearchField(query, { query = it }, Modifier.testTag("search"))
                WeaveButton("Elsewhere", onClick = {}, modifier = Modifier.testTag("outside"))
            }
        }
        compose.onNodeWithTag("outside").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("outside").performKeyInput { pressKey(Key.Escape) }
        compose.waitForIdle()
        assertEquals(1, outside)
        assertEquals("the field was not touched", "milk", query)
        assertFalse(focused())
    }

    /** On Expanded width collapsible is ignored: always the field, an X only with text, no self-focus. */
    @Test
    fun expandedWidthIgnoresCollapsibleAndDoesNotTakeFocus() {
        var query by mutableStateOf("")
        setSearch(window = WeaveTestWidth.Tablet) { WeaveSearchField(query, { query = it }, collapsible = true) }
        compose.waitForIdle()
        field().assertExists()
        assertFalse("expanded field does not take focus", focused())
        compose.onNodeWithContentDescription("Clear search").assertDoesNotExist()
        compose.runOnIdle { query = "milk" }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Clear search").assertExists()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.waitForIdle()
        assertEquals("", query)
        compose.onNodeWithContentDescription("Clear search").assertDoesNotExist()
        field().assertExists()
    }

    /** Folding or rotating while open keeps the same field node, its text, cursor and focus. */
    @Test
    fun resizingWhileOpenKeepsTheSameFieldNodeTextCursorAndFocus() {
        var width by mutableStateOf(WeaveTestWidth.Phone.width)
        var query by mutableStateOf("")
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(DpSize(width, WeaveTestWidth.Phone.height))) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Search").performClick()
        compose.waitForIdle()
        focusField()
        field().performTextInput("Water the plants")
        compose.waitForIdle()
        val node = fieldNode()
        val selection = node.config[SemanticsActions.SetSelection]
        compose.runOnUiThread { selection.action!!(5, 5, false) }
        compose.waitForIdle()
        assertEquals(TextRange(5), fieldConfig()[SemanticsProperties.TextSelectionRange])
        compose.runOnIdle { width = WeaveTestWidth.Tablet.width }
        compose.waitForIdle()
        assertEquals("same field node at expanded width", node.id, fieldNode().id)
        assertEquals("Water the plants", fieldConfig()[SemanticsProperties.EditableText].text)
        assertEquals(TextRange(5), fieldConfig()[SemanticsProperties.TextSelectionRange])
        assertTrue("focus kept", focused())
        compose.runOnIdle { width = WeaveTestWidth.Phone.width }
        compose.waitForIdle()
        assertEquals("same field node back on the phone", node.id, fieldNode().id)
        assertEquals(TextRange(5), fieldConfig()[SemanticsProperties.TextSelectionRange])
        assertTrue("focus kept back on the phone", focused())
    }

    /** An empty field that is focused when the window narrows stays the same field with focus, then collapses once left. */
    @Test
    fun anEmptyFocusedFieldKeepsFocusWhenNarrowedThenCollapsesOnBlur() {
        var width by mutableStateOf(WeaveTestWidth.Tablet.width)
        var query by mutableStateOf("")
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(DpSize(width, WeaveTestWidth.Phone.height))) {
                NorthstarTheme(reduceMotion = true) {
                    density = LocalDensity.current.density
                    val inputMode = LocalInputModeManager.current
                    LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
                    Column {
                        WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true)
                        WeaveButton("Elsewhere", onClick = {}, modifier = Modifier.testTag("outside"))
                    }
                }
            }
        }
        compose.waitForIdle()
        field().assertExists()
        val node = fieldNode()
        focusField()
        compose.runOnIdle { width = WeaveTestWidth.Phone.width }
        compose.waitForIdle()
        field().assertExists()
        assertEquals("same field node after narrowing", node.id, fieldNode().id)
        assertTrue("focus kept after narrowing", focused())
        compose.onNodeWithTag("outside").requestFocus()
        compose.waitForIdle()
        field().assertDoesNotExist()
        assertEquals(44f * density, bounds("pill").width, 1f)
        compose.onNodeWithContentDescription("Search").assertExists()
    }

    /** A field filled on Expanded width stays open after one clear tap on a narrow window, and closes on the next. */
    @Test
    fun aFieldFilledOnExpandedStaysOpenAfterClearingOnANarrowWindow() {
        var width by mutableStateOf(WeaveTestWidth.Tablet.width)
        var query by mutableStateOf("")
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(DpSize(width, WeaveTestWidth.Phone.height))) {
                NorthstarTheme(reduceMotion = true) {
                    density = LocalDensity.current.density
                    val inputMode = LocalInputModeManager.current
                    LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
                    Column {
                        WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true)
                        WeaveButton("Elsewhere", onClick = {}, modifier = Modifier.testTag("outside"))
                    }
                }
            }
        }
        compose.waitForIdle()
        field().assertExists()
        focusField()
        field().performTextInput("milk")
        compose.waitForIdle()
        compose.runOnIdle { width = WeaveTestWidth.Phone.width }
        compose.waitForIdle()
        assertEquals("milk", query)
        field().assertExists()
        compose.onNodeWithTag("outside").requestFocus()
        compose.waitForIdle()
        field().assertExists()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.waitForIdle()
        assertEquals("", query)
        field().assertExists()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.waitForIdle()
        field().assertDoesNotExist()
        assertEquals(44f * density, bounds("pill").width, 1f)
    }

    /** Starting a compact collapsible field with text focuses it as before; an Expanded one never takes focus. */
    @Test
    fun aCollapsibleFieldStartingWithTextFocusesOnlyOnCompact() {
        setSearch(keyboardMode = true) { WeaveSearchField("milk", {}, collapsible = true) }
        compose.waitForIdle()
        field().assertExists()
        assertTrue("compact collapsible field starting with text is focused", focused())
    }

    @Test
    fun anExpandedCollapsibleFieldStartingWithTextDoesNotFocus() {
        setSearch(window = WeaveTestWidth.Tablet, keyboardMode = true) { WeaveSearchField("milk", {}, collapsible = true) }
        compose.waitForIdle()
        field().assertExists()
        assertFalse("expanded field never takes focus by itself", focused())
    }

    /** Going back to a narrow window with an empty, unfocused field gives the round button without opening the keyboard. */
    @Test
    fun expandingAnEmptyFieldAndComingBackGivesTheRoundButtonWithoutFocus() {
        var width by mutableStateOf(WeaveTestWidth.Phone.width)
        var query by mutableStateOf("")
        val keyboard = FakeKeyboard()
        compose.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(DpSize(width, WeaveTestWidth.Phone.height))) {
                    NorthstarTheme(reduceMotion = true) {
                        density = LocalDensity.current.density
                        WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true)
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(44f * density, bounds("pill").width, 1f)
        compose.runOnIdle { width = WeaveTestWidth.Tablet.width }
        compose.waitForIdle()
        field().assertExists()
        assertFalse("not focused on expanding", focused())
        compose.runOnIdle { width = WeaveTestWidth.Phone.width }
        compose.waitForIdle()
        field().assertDoesNotExist()
        assertEquals(44f * density, bounds("pill").width, 1f)
        compose.onNodeWithContentDescription("Search").assertExists()
        assertEquals("nothing asked the keyboard to show", 0, keyboard.shows)
    }

    /** A finger touching the pill halfway through opening or closing cancels nothing: the field still works after. */
    @Test
    fun fingerInterruptingTheGrowthTwiceLeavesTheFieldWorking() {
        var query by mutableStateOf("")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.testTag("row").fillMaxWidth()) { WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true) }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        repeat(2) {
            compose.onNodeWithContentDescription("Search").performClick()
            repeat(8) { compose.mainClock.advanceTimeByFrame() }
            compose.onNodeWithTag("pill").performTouchInput { down(center); up() }
            repeat(60) { compose.mainClock.advanceTimeByFrame() }
            assertEquals(360f, bounds("pill").width, 0f)
            field().assertExists()
            compose.onNodeWithContentDescription("Clear search").performClick()
            repeat(60) { compose.mainClock.advanceTimeByFrame() }
            assertEquals(44f, bounds("pill").width, 0f)
            field().assertDoesNotExist()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Search").performClick()
        compose.waitForIdle()
        assertEquals(360f, bounds("pill").width, 0f)
        field().requestFocus()
        field().performTextInput("milk")
        compose.waitForIdle()
        assertEquals("milk", query)
    }

    /** A Tamil or Hindi text with tall letters is not cut off in the pill at 200% text. */
    @Test
    fun tallScriptsAreNotCutAtTwiceTextSize() {
        var query by mutableStateOf("வணக்கம்")
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.width(320.dp)) { WeaveSearchField(query, { query = it }, Modifier.testTag("pill")) }
                }
            }
        }
        compose.waitForIdle()
        val pill = bounds("pill")
        val text = compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode()
        val textBounds = text.boundsInRoot
        assertEquals("வணக்கம்", text.config[SemanticsProperties.EditableText].text)
        assertTrue("text starts inside the pill: $textBounds in $pill", textBounds.top >= pill.top - 1f && textBounds.bottom <= pill.bottom + 1f)
        assertTrue("the pill is at least the touch target at 200%", pill.height >= 48f)
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        text.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertFalse("no ellipsis on a short Tamil word", layouts.any { layout -> (0 until layout.lineCount).any { layout.isLineEllipsized(it) } })
        compose.runOnIdle { query = "नमस्ते" }
        compose.waitForIdle()
        assertEquals("नमस्ते", fieldConfig()[SemanticsProperties.EditableText].text)
    }

    /** Right to left: the pill grows from the right edge and the icon never moves. */
    @Test
    fun rightToLeftGrowsFromTheStartEdge() {
        var query by mutableStateOf("")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NorthstarTheme(reduceMotion = false) {
                    Box(Modifier.testTag("row").fillMaxWidth()) { WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true) }
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val icon = bounds(SEARCH_ICON_TAG)
        val closed = bounds("pill")
        assertEquals(44f, closed.width, 0f)
        assertEquals("the icon is centred in the round button", closed.center.x, icon.center.x, 1f)
        compose.onNodeWithContentDescription("Search").performClick()
        val frames = List(60) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("the icon stays put", icon.center.x, bounds(SEARCH_ICON_TAG).center.x, 0.5f)
            assertEquals("the right edge stays put", closed.right, bounds("pill").right, 0f)
            bounds("pill")
        }
        assertEquals(360f, frames.last().width, 0f)
        assertEquals("ends at the start edge", bounds("row").right, frames.last().right, 0f)
        val hint = textBounds("Search")
        assertTrue("hint inside the pill: $hint in ${frames.last()}", hint.left >= frames.last().left - 1f && hint.right <= frames.last().right + 1f)
    }

    /** The field in an intrinsic-height row is exactly as tall as anywhere else. */
    @Test
    fun sameHeightInAnIntrinsicRow() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.width(300.dp)) {
                    WeaveSearchField("milk", {}, Modifier.testTag("plain"))
                    Row(Modifier.height(IntrinsicSize.Min).testTag("row")) { WeaveSearchField("milk", {}, Modifier.fillMaxWidth()) }
                }
            }
        }
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().size.height
        assertEquals(plain, row)
        assertEquals(48, plain)
    }

    /** Every state passes the accessibility rules. */
    @Test
    fun everyStatePassesAccessibilityRules() {
        setSearch {
            Column(Modifier.padding(Weave.space.space2)) {
                WeaveSearchField("", {}, Modifier.fillMaxWidth())
                WeaveSearchField("milk", {}, Modifier.fillMaxWidth())
                WeaveSearchField("Water the plants on the balcony", {}, Modifier.fillMaxWidth())
                WeaveSearchField("", {}, Modifier.fillMaxWidth(), collapsible = true)
                WeaveSearchField(onClick = {}, Modifier.fillMaxWidth(), placeholder = "Search tasks and projects")
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun emptyState() = compose.weaveSnapshot("WeaveSearchField", weaveVariants(TestThemes.all)) {
        WeaveSearchField("", {})
    }

    @Test
    fun textState() = compose.weaveSnapshot("WeaveSearchField_text", weaveVariants(TestThemes.all)) {
        WeaveSearchField("Water the plants", {})
    }

    @Test
    fun focusedState() = compose.weaveSnapshot("WeaveSearchField_focused", weaveVariants(TestThemes.all)) {
        val requester = remember { FocusRequester() }
        val inputMode = LocalInputModeManager.current
        LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
        LaunchedEffect(Unit) { requester.requestFocus() }
        WeaveSearchField("Water the plants", {}, Modifier.focusRequester(requester))
    }

    @Test
    fun collapsedState() = compose.weaveSnapshot("WeaveSearchField_collapsed", weaveVariants(TestThemes.all)) {
        WeaveSearchField("", {}, collapsible = true)
    }

    @Test
    fun triggerState() = compose.weaveSnapshot("WeaveSearchField_trigger", weaveVariants(TestThemes.all)) {
        WeaveSearchField(onClick = {}, placeholder = "Search tasks and projects")
    }

    @Test
    fun longTextState() = compose.weaveSnapshot("WeaveSearchField_long", weaveVariants(TestThemes.all)) {
        WeaveSearchField("Water the plants on the balcony before the weekend", {})
    }

    @Test
    fun narrowState() = compose.weaveSnapshot("WeaveSearchField_narrow", weaveVariants(TestThemes.all)) {
        Box(Modifier.width(320.dp)) { WeaveSearchField("Water the plants", {}) }
    }

    @Test
    fun rightToLeftState() = compose.weaveSnapshot("WeaveSearchField_rtl", weaveVariants(TestThemes.all)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            WeaveSearchField("Search tasks", {}, placeholder = "Search tasks")
        }
    }

    @Test
    fun tallScriptState() = compose.weaveSnapshot("WeaveSearchField_tall", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSearchField("வணக்கம்", {})
            WeaveSearchField("ग्राहक सेवा", {})
        }
    }
}
