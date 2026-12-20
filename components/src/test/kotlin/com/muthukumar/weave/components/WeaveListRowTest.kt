package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Rows in groups: their look, their states and what they say to a screen reader. */
@RunWith(RobolectricTestRunner::class)
class WeaveListRowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun groupedRows() = compose.weaveSnapshot("WeaveListRow", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Settings", actionText = "Edit", onAction = {})
            WeaveGroup {
                item { WeaveListRow("Notifications", subtitle = "Daily at 9:00", leading = { WeaveIcon(Weave.icons.clock, null) }, chevron = true, onClick = {}) }
                item { WeaveListRow("Sync", trailing = { WeaveSwitch(true, {}) }) }
                item { WeaveListRow("Plan", value = "Pro", trailing = { WeaveBadge("New", tone = WeaveTone.Accent) }) }
                item { WeaveListRow("Archived", enabled = false) }
            }
            WeaveFootnote("Notifications arrive at most once an hour.")
        }
    }
    @Test
    fun rowStates() = compose.weaveSnapshot("WeaveListRow_states", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveSectionHeader("3 from earlier", color = Weave.colors.danger, actionText = "Review", onAction = {})
            WeaveSectionHeader("Home", leading = { Dot() }, onClick = {})
            WeaveGroup {
                item { WeaveListRow("Add deadline", quiet = true, chevron = true, onClick = {}) }
                item { WeaveListRow("Must", selected = true, onClick = {}) }
                item { WeaveListRow("Should", selected = false, onClick = {}) }
                item { WeaveListRow("Density", control = { WeaveSegmented(listOf("Comfortable", "Compact"), "Comfortable", {}, label = { it }) }) }
                item { WeaveListRow("Sync") }
            }
        }
    }
    @Test
    fun selectionMode() = compose.weaveSnapshot("WeaveListRow_selection", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveSectionHeader("2 selected")
            WeaveGroup {
                item { WeaveListRow("Kickoff notes", subtitle = "Monday", checked = true, leading = { WeaveIcon(Weave.icons.clock, null) }, onClick = {}) }
                item { WeaveListRow("Budget review", subtitle = "Tuesday", checked = false, onClick = {}) }
                item { WeaveListRow("Sync", trailing = { WeaveSwitch(true, {}) }, checked = false, onClick = {}) }
                item { WeaveListRow("Archived", checked = false, enabled = false, onClick = {}) }
            }
            WeaveSectionHeader("Outside selection mode")
            WeaveGroup {
                item { WeaveListRow("Kickoff notes", subtitle = "Monday", leading = { WeaveIcon(Weave.icons.clock, null) }, onClick = {}) }
                item { WeaveListRow("Budget review", subtitle = "Tuesday", onClick = {}) }
            }
        }
    }
    @Test
    fun unreadRows() = compose.weaveSnapshot("WeaveListRow_unread", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveSectionHeader("Inbox")
            WeaveGroup {
                item { WeaveListRow("Daily standup notes", subtitle = "Today, 9:04", emphasis = true, chevron = true, onClick = {}) }
                item { WeaveListRow("Weekly review", subtitle = "Yesterday", chevron = true, onClick = {}) }
                item { WeaveListRow("Ana Ruiz", subtitle = "Re: the new spacing scale", emphasis = true, leading = { WeaveAvatar("Ana Ruiz") }, onClick = {}) }
                item { WeaveListRow("Ben Okafor", subtitle = "Re: the new spacing scale", leading = { WeaveAvatar("Ben Okafor") }, onClick = {}) }
            }
        }
    }
    @Test
    fun metaLine() = compose.weaveSnapshot("WeaveListRow_meta", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Tasks")
            WeaveGroup {
                item {
                    WeaveListRow(
                        "Design review",
                        subtitle = "Notes from Thursday",
                        meta = { WeaveText("12 Oct"); WeaveText("Home"); WeaveText("Ana Ruiz") },
                        onClick = {},
                    )
                }
                item {
                    WeaveListRow(
                        "Reconcile the quarterly supplier invoices for the north region",
                        subtitle = "Waiting on the north region team",
                        meta = { WeaveText("Overdue"); WeaveText("Finance"); WeaveText("2 attachments"); WeaveText("High") },
                        onClick = {},
                    )
                }
            }
        }
    }
    @Test
    fun longText() = compose.weaveSnapshot("WeaveListRow_longText", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Long title and value")
            WeaveGroup {
                item {
                    WeaveListRow(
                        "Reconcile the quarterly supplier invoices for the north region",
                        subtitle = "The amount is never cut before the title is",
                        value = "₹1,24,560.00 due",
                        chevron = true,
                        onClick = {},
                    )
                }
                item { WeaveListRow("Short title", value = "₹1,24,560.00 due", trailing = { WeaveSwitch(true, {}) }, onClick = {}) }
                item { WeaveListRow("One line of subtitle only", subtitleMaxLines = 1, subtitle = "This subtitle is far too long to fit on one line of a phone row, so it ends in an ellipsis", onClick = {}) }
            }
        }
    }
    /** The focus ring on a row of a group, in selection mode: one line on the row's own edge, square as the group is. */
    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveListRow_focus", "row") {
        WeaveGroup {
            item {
                WeaveListRow(
                    "Notifications",
                    Modifier.testTag("row"),
                    subtitle = "Daily at 9:00",
                    checked = true,
                    chevron = true,
                    onClick = {},
                )
            }
            item { WeaveListRow("Sync", trailing = { WeaveSwitch(true, {}) }) }
        }
    }

    /** A row that is one choice of several says so to screen readers; an ordinary row doesn't. */
    @Test
    fun aChoiceRowIsARadioButton() {
        var picked = ""
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveListRow("Must", selected = true, onClick = {})
                    WeaveListRow("Should", selected = false, onClick = { picked = "Should" })
                    WeaveListRow("Plain", onClick = {})
                    WeaveSectionHeader("Home", onClick = { picked = "Home" })
                }
            }
        }
        compose.onNodeWithText("Must").assertIsSelected()
        compose.onNodeWithText("Should").assertIsNotSelected().performClick()
        assertEquals("Should", picked)
        compose.onNodeWithText("Plain").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
        compose.onNodeWithText("Home").performClick()
        assertEquals("Home", picked)
    }
    @Composable
    private fun Dot() = WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
    @Test
    @Config(qualifiers = "w360dp-h1100dp-mdpi")
    fun highlightedRows() = compose.weaveSnapshot("WeaveListRow_highlight", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Results for “chai”")
            WeaveGroup {
                item {
                    WeaveListRow(
                        "Chai Point, MG Road",
                        subtitle = "Chai stall · Open until 11 pm",
                        highlight = "chai",
                        onClick = {},
                    )
                }
                item { WeaveListRow("Café on the corner", subtitle = "Chai and filter coffee", highlight = "chai", onClick = {}) }
                item { WeaveListRow("Chai near Jayanagar", subtitle = "Saved notes", highlight = "chai", onClick = {}) }
                item { WeaveListRow("Book the van", subtitle = "Tomorrow", highlight = "chai", onClick = {}) }
                item { WeaveListRow("Café on the corner", subtitle = "Crème brûlée · Open late", highlight = "cafe creme", onClick = {}) }
                item {
                    WeaveListRow(
                        "The flat is on the third floor of the building at the end of the street with covered parking and a view of the park",
                        subtitle = "Anna Nagar · 2.4 km",
                        highlight = "parking",
                        onClick = {},
                    )
                }
                item { WeaveListRow("Chai delivery", subtitle = "Today", emphasis = true, highlight = "chai", onClick = {}) }
                item { WeaveListRow("Add chai reminder", quiet = true, highlight = "chai", onClick = {}) }
                item { WeaveListRow("Chai archived", enabled = false, highlight = "chai", onClick = {}) }
            }
        }
    }

    /** Matches are marked in the title and subtitle with the highlight ground, as in WeaveHighlightedText. */
    @Test
    fun highlightMarksMatchesInTitleSubtitleBothAndNone() {
        var mark = Color.Unspecified
        show {
            mark = Weave.colors.highlight
            Column {
                WeaveListRow("Chai tea", Modifier.testTag("both"), subtitle = "Chai latte", highlight = "chai", onClick = {})
                WeaveListRow("Herbal tea", subtitle = "Mint chai", highlight = "chai", onClick = {})
                WeaveListRow("Chai Point", subtitle = "Open now", highlight = "chai", onClick = {})
                WeaveListRow("Water only", subtitle = "Open now", highlight = "chai", onClick = {})
            }
        }
        compose.waitForIdle()
        fun marked(text: String) = layoutFor(text).layoutInput.text.spanStyles
            .filter { it.item.background == mark }
            .map { layoutFor(text).layoutInput.text.text.substring(it.start, it.end) }
        assertEquals("both title and subtitle: title", listOf("Chai"), marked("Chai tea"))
        assertEquals("both title and subtitle: subtitle", listOf("Chai"), marked("Chai latte"))
        assertEquals("subtitle only", emptyList<String>(), marked("Herbal tea"))
        assertEquals("subtitle only", listOf("chai"), marked("Mint chai"))
        assertEquals("title only", listOf("Chai"), marked("Chai Point"))
        assertEquals("title only", emptyList<String>(), marked("Open now"))
        assertEquals("none", emptyList<String>(), marked("Water only"))
    }

    /** The long title is cut to two lines around the match, and a reader hears the whole text once, unmarked. */
    @Test
    fun aLongHighlightedTitleKeepsTheMatchVisibleAndReadsTheWholeTextOnce() {
        val long = "The laboratory notebook describes the process that green leaves use to turn sunlight into food through " +
            "photosynthesis every day"
        var mark = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                mark = Weave.colors.highlight
                Box(Modifier.width(280.dp)) {
                    WeaveListRow(long, Modifier.testTag("cut"), subtitle = "Biology · Today", highlight = "photosynthesis", onClick = {})
                }
            }
        }
        compose.waitForIdle()
        val layout = layoutForTextContaining("photosynthesis")
        val shown = layout.layoutInput.text
        assertTrue("the long title is cut with a leading ellipsis: “${shown.text}”", shown.text.startsWith("… "))
        val span = shown.spanStyles.single { it.item.background == mark }
        assertEquals("photosynthesis", shown.text.substring(span.start, span.end))
        val hit = shown.text.indexOf("photosynthesis")
        assertTrue("the match is inside the two lines: line ${layout.getLineForOffset(hit)} of ${layout.lineCount}", layout.lineCount <= 2 && layout.getLineForOffset(hit) < 2)
        val said = compose.onNodeWithTag("cut").fetchSemanticsNode().config[SemanticsProperties.Text]
        assertEquals("a reader hears the title and subtitle once, whole", listOf(long, "Biology · Today"), said.map { it.text })
        assertTrue("the spoken text is unmarked", said.all { it.spanStyles.isEmpty() })
        compose.assertWeaveA11y()
    }

    /** Accents and case are folded away, and the mark covers the characters as written. */
    @Test
    fun highlightFoldsAccentsAndCase() {
        var mark = Color.Unspecified
        show {
            mark = Weave.colors.highlight
            Column {
                WeaveListRow("Café on the corner", Modifier.testTag("accents"), subtitle = "Crème brûlée", highlight = "CAFE creme", onClick = {})
            }
        }
        compose.waitForIdle()
        fun marked(text: String) = layoutFor(text).layoutInput.text.spanStyles
            .filter { it.item.background == mark }
            .map { layoutFor(text).layoutInput.text.text.substring(it.start, it.end) }
        assertEquals("the title's accented word is marked as written", listOf("Café"), marked("Café on the corner"))
        assertEquals("the subtitle's accented word is marked as written", listOf("Crème"), marked("Crème brûlée"))
        val said = compose.onNodeWithTag("accents").fetchSemanticsNode().config[SemanticsProperties.Text]
        assertEquals(listOf("Café on the corner", "Crème brûlée"), said.map { it.text })
        assertTrue("the spoken text is unmarked", said.all { it.spanStyles.isEmpty() })
    }

    /** A disabled row's marked words keep its disabled ink, in both modes, and the highlight ground stays behind. */
    @Test
    fun disabledRowHighlightKeepsDisabledInkInLightMode() = disabledRowHighlight(NorthstarMode.GeistLight)

    @Test
    fun disabledRowHighlightKeepsDisabledInkInDarkMode() = disabledRowHighlight(NorthstarMode.GeistDark)

    private fun disabledRowHighlight(mode: NorthstarMode) {
        var disabled = Color.Unspecified
        var text = Color.Unspecified
        var highlight = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = mode, reduceMotion = true) {
                disabled = Weave.colors.textDisabled
                text = Weave.colors.text
                highlight = Weave.colors.highlight
                WeaveGroup {
                    item {
                        WeaveListRow(
                            "Chai archived",
                            Modifier.testTag("disabled-row"),
                            subtitle = "Chai notes",
                            enabled = false,
                            highlight = "chai",
                            onClick = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val (title, node) = layoutAndNode("Chai archived")
        val subtitle = layoutFor("Chai notes")
        for (layout in listOf(title, subtitle)) {
            val spans = layout.layoutInput.text.spanStyles
            assertTrue("there is a marked span in “${layout.layoutInput.text.text}”", spans.isNotEmpty())
            for (span in spans) {
                assertEquals("every marked span keeps the disabled ink", disabled, span.item.color)
                assertEquals("the highlight ground stays behind the mark", highlight, span.item.background)
                assertTrue("the disabled ink differs from primary text (mode $mode)", disabled != text && span.item.color != text)
            }
        }
        if (mode == NorthstarMode.GeistLight) {
            val image = compose.onNodeWithTag("disabled-row").captureToImage().toPixelMap()
            val row = bounds("disabled-row")
            val titleNode = node.fetchSemanticsNode().boundsInRoot
            val originX = titleNode.left - row.left
            val originY = titleNode.top - row.top
            val shown = title.layoutInput.text.text
            fun darkest(from: Int, to: Int): Float {
                var darkest = 1f
                for (i in from until to) {
                    if (shown[i].isWhitespace()) continue
                    val box = title.getBoundingBox(i)
                    val left = (originX + box.left).toInt().coerceIn(0, image.width - 1)
                    val right = (originX + box.right).toInt().coerceIn(left, image.width - 1)
                    val top = (originY + box.top).toInt().coerceIn(0, image.height - 1)
                    val bottom = (originY + box.bottom).toInt().coerceIn(top, image.height - 1)
                    for (y in top..bottom) for (x in left..right) {
                        val pixel = image[x, y]
                        if (pixel.alpha > 0.9f) darkest = minOf(darkest, pixel.luminance())
                    }
                }
                return darkest
            }
            val marked = title.layoutInput.text.spanStyles.single()
            val markedDarkest = darkest(marked.start, marked.end)
            val unmarkedDarkest = darkest(marked.end, shown.length)
            val disabledLuminance = disabled.luminance()
            assertTrue(
                "no marked glyph pixel in the light disabled title is darker than its unmarked ink: marked=$markedDarkest unmarked=$unmarkedDarkest disabled=$disabledLuminance",
                markedDarkest >= disabledLuminance - 0.03f && markedDarkest >= unmarkedDarkest - 0.03f,
            )
            assertTrue(
                "the marked glyph is drawn on the highlight ground, not left blank: $markedDarkest",
                markedDarkest < highlight.luminance() - 0.02f,
            )
        }
    }

    /** A quiet row and a subtitle keep their own ink on marked words too. */
    @Test
    fun highlightKeepsQuietAndSubtitleInk() {
        var secondary = Color.Unspecified
        var mark = Color.Unspecified
        show {
            secondary = Weave.colors.textSecondary
            mark = Weave.colors.highlight
            Column {
                WeaveListRow("Chai reminder", Modifier.testTag("quiet"), quiet = true, highlight = "chai", onClick = {})
                WeaveListRow("Water plants", Modifier.testTag("subtitle"), subtitle = "Chai latte", highlight = "chai", onClick = {})
            }
        }
        compose.waitForIdle()
        val quiet = layoutFor("Chai reminder").layoutInput.text.spanStyles.single { it.item.background == mark }
        assertEquals("a quiet row's marked word keeps the secondary ink", secondary, quiet.item.color)
        val subtitle = layoutFor("Chai latte").layoutInput.text.spanStyles.single { it.item.background == mark }
        assertEquals("a subtitle's marked word keeps the subtitle ink", secondary, subtitle.item.color)
    }

    /** Null and blank search text draw exactly the same row as no highlight parameter at all. */
    @Test
    fun nullAndBlankHighlightChangeNoPicture() {
        val title = "Chai Point, MG Road with a long subtitle that wraps over two lines"
        show {
            Column {
                WeaveListRow(title, Modifier.testTag("plain-row"), subtitle = "Open until 11 pm", onClick = {})
                WeaveListRow(title, Modifier.testTag("null-row"), subtitle = "Open until 11 pm", highlight = null, onClick = {})
                WeaveListRow(title, Modifier.testTag("empty-row"), subtitle = "Open until 11 pm", highlight = "", onClick = {})
                WeaveListRow(title, Modifier.testTag("blank-row"), subtitle = "Open until 11 pm", highlight = "   ", onClick = {})
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain-row").captureToImage().toPixelMap()
        for (tag in listOf("null-row", "empty-row", "blank-row")) {
            val image = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
            assertEquals("$tag width", plain.width, image.width)
            assertEquals("$tag height", plain.height, image.height)
            for (y in 0 until plain.height) for (x in 0 until plain.width) {
                assertEquals("$tag differs at ($x, $y)", plain[x, y], image[x, y])
            }
        }
        assertEquals("blank search text leaves the whole title in the layout", title, layoutFor(title).layoutInput.text.text)
    }

    /** Looks up the text layout of a node whose visible text is exactly [text]. */
    private fun layoutFor(text: String): TextLayoutResult {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        for (i in 0 until nodes.fetchSemanticsNodes().size) {
            val results = mutableListOf<TextLayoutResult>()
            nodes[i].fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            val last = results.lastOrNull()
            if (last != null && last.layoutInput.text.text == text) return last
        }
        error("no text layout found for " + text)
    }

    /** Looks up a node's text layout and the node itself, for pixel checks. */
    private fun layoutAndNode(text: String): Pair<TextLayoutResult, SemanticsNodeInteraction> {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        for (i in 0 until nodes.fetchSemanticsNodes().size) {
            val results = mutableListOf<TextLayoutResult>()
            nodes[i].fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            val last = results.lastOrNull()
            if (last != null && last.layoutInput.text.text == text) return last to nodes[i]
        }
        error("no text layout found for " + text)
    }

    /** Looks up the text layout of a node whose visible text contains [part]. */
    private fun layoutForTextContaining(part: String): TextLayoutResult {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        for (i in 0 until nodes.fetchSemanticsNodes().size) {
            val results = mutableListOf<TextLayoutResult>()
            nodes[i].fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            val last = results.lastOrNull()
            if (last != null && last.layoutInput.text.text.contains(part)) return last
        }
        error("no text layout found containing " + part)
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun textBounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    /** Leading, text and trailing share one centreline, and a row with a switch is as tall as one without. */
    @Test
    fun listRowsShareOneCentrelineAndOneHeight() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveListRow("Plain", Modifier.testTag("plain"))
                    WeaveListRow(
                        "Switch",
                        Modifier.testTag("switch"),
                        leading = { Box(Modifier.testTag("leading").size(Weave.size.iconLg)) },
                        trailing = { WeaveSwitch(true, {}, Modifier.testTag("trailing")) },
                    )
                    WeaveListRow("Control", Modifier.testTag("control"), control = { Box(Modifier.testTag("slot").fillMaxWidth().size(Weave.size.touchMin)) })
                }
            }
        }
        val row = bounds("switch")
        for (part in listOf(bounds("leading"), textBounds("Switch"), bounds("trailing"))) assertEquals(row.center.y, part.center.y, 1f)
        assertEquals(bounds("plain").height, row.height, 0f)
        // Both ends of every row sit on the same inset, the control's line included.
        val inset = textBounds("Plain").left
        assertEquals(inset, bounds("leading").left, 0f)
        assertEquals(row.right - inset, bounds("trailing").right, 0f)
        assertEquals(inset, bounds("slot").left, 0f)
        // The row leaves room under its control: a segmented control never touches the next row.
        assertEquals(12f, bounds("control").bottom - bounds("slot").bottom, 0f)
        // A control under the title does not push the title out of place.
        assertEquals(textBounds("Plain").center.y - bounds("plain").top, textBounds("Control").center.y - bounds("control").top, 1f)
    }


    /** The long-press haptic and what it opens, recorded so a row cannot play it twice. */
    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }

    private fun show(reduceMotion: Boolean = true, content: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalHapticFeedback provides recorder) {
            NorthstarTheme(reduceMotion = reduceMotion) { Column { content() } }
        }
    }

    @Test
    fun aLongPressFiresTheLongClickAndItsHapticOnceAndNeverTheClick() {
        var clicks = 0
        var longs = 0
        show { WeaveListRow("Invoice 204", Modifier.testTag("row"), onClick = { clicks++ }, onLongClick = { longs++ }) }
        played.clear()
        compose.onNodeWithTag("row").performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals("long presses", 1, longs)
        assertEquals("clicks", 0, clicks)
        assertEquals("one long-press haptic", listOf(HapticFeedbackType.LongPress), played.toList())
    }

    @Test
    fun aSecondaryClickIsTheSameLongPressAndNeverAClick() {
        var clicks = 0
        var longs = 0
        show { WeaveListRow("Invoice 204", Modifier.testTag("row"), onClick = { clicks++ }, onLongClick = { longs++ }) }
        played.clear()
        compose.onNodeWithTag("row").performMouseInput { rightClick() }
        compose.waitForIdle()
        assertEquals("the secondary click is the long press", 1, longs)
        assertEquals("a secondary click is not a click", 0, clicks)
        assertEquals("a pointer needs no haptic of its own", emptyList<HapticFeedbackType>(), played.toList())
        compose.onNodeWithTag("row").performMouseInput { click() }
        compose.waitForIdle()
        assertEquals("a primary click is unchanged", 1, clicks)
        assertEquals("a primary click is not a long press", 1, longs)
    }

    @Test
    fun aRowWithOnlyALongPressStillWorksAndTalkBackOffersIt() {
        var longs = 0
        show { WeaveListRow("Invoice 204", Modifier.testTag("row"), onLongClick = { longs++ }) }
        val row = compose.onNodeWithTag("row")
        row.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))
        row.performTouchInput { click() }
        compose.waitForIdle()
        assertEquals("a tap has nothing to open", 0, longs)
        row.performSemanticsAction(SemanticsActions.OnLongClick) { it() }
        assertEquals(1, longs)
    }

    @Test
    fun aLongPressOnTheRowsOwnSwitchNeverReachesTheRow() {
        var clicks = 0
        var longs = 0
        var on by mutableStateOf(true)
        show {
            WeaveListRow(
                "Sync",
                Modifier.testTag("row"),
                trailing = { WeaveSwitch(on, { on = it }, Modifier.testTag("switch")) },
                onClick = { clicks++ },
                onLongClick = { longs++ },
            )
        }
        // The switch keeps its own tap: it moves, the row is not clicked.
        compose.onNodeWithTag("switch").performClick()
        compose.waitForIdle()
        assertEquals(false, on)
        assertEquals("the switch kept its own tap", 0, clicks)
        // And a long press on it is the switch's, not the row's.
        compose.onNodeWithTag("switch").performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals("the row did not take the switch's long press", 0, longs)
        assertEquals(0, clicks)
    }



    @Test
    fun selectionModeMakesTheWholeRowOneCheckbox() {
        var clicks = 0
        var longs = 0
        show {
            WeaveListRow(
                "Invoice 204",
                Modifier.testTag("row"),
                checked = false,
                selected = true,
                onClick = { clicks++ },
                onLongClick = { longs++ },
            )
        }
        val row = compose.onNodeWithTag("row")
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
        // One node for a screen reader, not two: the box itself is only a picture.
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)).assertCountEquals(1)
        row.performClick()
        assertEquals("a tap anywhere toggles through onClick", 1, clicks)
        row.performSemanticsAction(SemanticsActions.OnClick) { it() }
        assertEquals("TalkBack's toggle goes through onClick too", 2, clicks)
        // A long press in selection mode is the same toggle, not a second meaning: no row long click, one toggle.
        row.performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals("a long press opens nothing more in selection mode", 0, longs)
        assertEquals("and toggles once, like a tap", 3, clicks)
    }

    @Test
    fun theCheckboxOpensOverManyFramesNotInOneStep() {
        var selecting by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        show(reduceMotion = false) { WeaveListRow("Invoice 204", checked = if (selecting) false else null, onClick = {}) }
        compose.mainClock.advanceTimeBy(2_000)
        val closed = textBounds("Invoice 204").left
        selecting = true
        Snapshot.sendApplyNotifications()
        val seen = mutableListOf<Float>()
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            seen += textBounds("Invoice 204").left - closed
        }
        compose.mainClock.advanceTimeBy(2_000)
        val open = textBounds("Invoice 204").left - closed
        // A checkbox and the gap after it: 20dp and 12dp.
        assertEquals(32f, open, 1f)
        assertTrue("the title glided: it moved $open dp", open > 30f)
        assertTrue("the width opened over more than four steps, saw $seen", seen.distinct().size > 4)
        assertEquals("it settled on its end state", open, seen.last(), 1f)
    }

    @Test
    fun aRowComposedInSelectionModeShowsItsCheckboxAtOnce() {
        var second by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        show(reduceMotion = false) {
            WeaveListRow("Settled", checked = false, onClick = {})
            if (second) WeaveListRow("Fresh", checked = false, onClick = {})
        }
        compose.mainClock.advanceTimeBy(2_000)
        second = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("no slide for a row that arrives already selecting", textBounds("Settled").left, textBounds("Fresh").left, 0f)
    }

    @Test
    fun leavingSelectionModeKeepsTheLastTickWhileItCloses() {
        var selecting: Boolean? by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        show(reduceMotion = false) {
            accent = Weave.colors.accent
            WeaveListRow("Invoice 204", Modifier.testTag("row"), checked = selecting, onClick = {})
            // A row that was never selecting: the same title beside the same inset, with no box.
            WeaveListRow("Invoice 205", Modifier.testTag("plain"), onClick = {})
        }
        compose.mainClock.advanceTimeBy(2_000)
        val open = textBounds("Invoice 204").left
        assertTrue("the ticked box is drawn", accentInk(0, 40, "row") > 20)
        selecting = null
        Snapshot.sendApplyNotifications()
        // Every frame of the close: where the title is, and whether the box is still ticked.
        val widths = mutableListOf<Float>()
        val ticks = mutableListOf<Int>()
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            widths += textBounds("Invoice 204").left
            ticks += accentInk(0, 40, "row")
        }
        compose.mainClock.advanceTimeBy(2_000)
        val closed = textBounds("Invoice 204").left
        assertEquals("the box has left", accentInk(0, 40, "plain"), accentInk(0, 40, "row"))
        val partWay = widths.indices.filter { widths[it] > closed + 2f && widths[it] < open - 2f }
        assertTrue("the box closed part way frame by frame: $widths", partWay.isNotEmpty())
        assertTrue("it keeps its tick as it starts to leave: $ticks", ticks.first() > 20)
    }

    @Test
    fun reduceMotionOpensTheCheckboxWithoutFrames() {
        var selecting by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        show(reduceMotion = true) { WeaveListRow("Invoice 204", checked = if (selecting) false else null, onClick = {}) }
        compose.mainClock.advanceTimeBy(2_000)
        val closed = textBounds("Invoice 204").left
        selecting = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val atOnce = textBounds("Invoice 204").left - closed
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("opened at once", atOnce, textBounds("Invoice 204").left - closed, 0f)
        assertTrue("and fully open", atOnce > 30f)
    }



    @Test
    fun anUnreadRowSaysUnreadFirstAndKeepsEveryTitleInPlace() {
        show {
            WeaveListRow("Read row", Modifier.testTag("read"), subtitle = "Yesterday", onClick = {})
            WeaveListRow("Unread row", Modifier.testTag("unread"), subtitle = "Today", emphasis = true, onClick = {})
        }
        val said = compose.onNodeWithTag("unread").fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        assertEquals("Unread", said.first())
        assertEquals(listOf("Unread", "Unread row", "Today"), said)
        assertEquals("the dot takes no room", textBounds("Read row").left, textBounds("Unread row").left, 0f)
        assertEquals(bounds("read").height, bounds("unread").height, 0f)
        assertEquals("a read row says nothing extra", listOf("Read row", "Yesterday"), compose.onNodeWithTag("read").fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text })
    }

    @Test
    fun readingARowFadesTheDotOutAndMovesNothing() {
        var unread by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        show(reduceMotion = false) { WeaveListRow("Standup notes", Modifier.testTag("row"), subtitle = "Today", emphasis = unread, onClick = {}) }
        compose.mainClock.advanceTimeBy(2_000)
        val rowWidth = bounds("row").width.toInt()
        val tail = rowWidth / 2
        val lit = ink(tail, rowWidth, "row")
        val left = textBounds("Standup notes").left
        val height = bounds("row").height
        assertTrue("the dot is drawn at the end of the title line", lit > 20)
        unread = false
        Snapshot.sendApplyNotifications()
        val fading = mutableListOf<Int>()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            fading += ink(tail, rowWidth, "row")
        }
        compose.mainClock.advanceTimeBy(2_000)
        val gone = ink(tail, rowWidth, "row")
        assertTrue("the dot faded rather than cut: $lit → $fading → $gone", fading.any { it in 1 until lit })
        assertEquals("a read row has no dot", 0, gone)
        assertEquals("the title did not move", left, textBounds("Standup notes").left, 0f)
        assertEquals("the row kept its height", height, bounds("row").height, 0f)
    }

    @Test
    fun theMetaLineWrapsAndLeavesAgain() {
        var shown by mutableStateOf(true)
        val five: @Composable () -> Unit = {
            WeaveText("12 Oct"); WeaveText("Home"); WeaveText("Ana Ruiz and Ben Okafor"); WeaveText("2 attachments"); WeaveText("High priority")
        }
        show( ) {
            Column {
                WeaveListRow("Design review", Modifier.testTag("meta"), subtitle = "Notes from Thursday", meta = if (shown) five else null)
                WeaveListRow("Design review", Modifier.testTag("plain"), subtitle = "Notes from Thursday")
            }
        }
        val tall = bounds("meta").height
        assertTrue("the meta line wraps under the subtitle", textBounds("High priority").top > textBounds("12 Oct").top)
        assertEquals("the third line adds height", true, tall > bounds("plain").height)
        compose.mainClock.autoAdvance = false
        shown = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertTrue("still drawn while it leaves", textBounds("12 Oct", ).top > 0f)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("and gone, the row back to two lines", bounds("plain").height, bounds("meta").height, 0f)
    }



    @Test
    fun theSubtitleTakesTwoLinesByDefaultAndOneWhenAsked() {
        val long = "The agenda, the decisions and everyone who took the actions"
        show {
            WeaveListRow("Default", Modifier.testTag("default"), subtitle = long)
            WeaveListRow("Asked", Modifier.testTag("asked"), subtitle = "$long on one line only", subtitleMaxLines = 1)
            WeaveListRow("Clamped", Modifier.testTag("clamped"), subtitle = "$long and more of it", subtitleMaxLines = 5)
        }
        val two = bounds("default").height
        assertTrue("one line is shorter than the default two", bounds("asked").height < two)
        assertEquals("more than two is still two", two, bounds("clamped").height, 0f)
    }

    /** A short title leaves its room to the value: an email beside "Account" is read in full, as it always was. */
    @Test
    fun aShortTitleGivesItsRoomToALongValue() {
        show { WeaveListRow("Account", value = "first.lastname@example.com", chevron = true, onClick = {}) }
        val value = layout("first.lastname@example.com")
        assertFalse("the value is cut beside a short title", value.isLineEllipsized(value.lineCount - 1))
        val title = layout("Account")
        assertEquals("the title keeps one line", 1, title.lineCount)
        assertFalse("the title is whole", title.isLineEllipsized(0))
    }

    /** Holding a row to start selecting ends with that row selected: letting go is not a tap on the new checkbox. */
    @Test
    fun lettingGoAfterTheLongPressThatStartsSelectionKeepsTheRowSelected() {
        var checked by mutableStateOf<Boolean?>(null)
        show {
            WeaveListRow("Invoice", Modifier.testTag("row"), checked = checked, onClick = { checked = checked?.not() }, onLongClick = { checked = true })
        }
        compose.onNodeWithTag("row").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithTag("row").performTouchInput { advanceEventTime(200); up() }
        compose.waitForIdle()
        assertEquals(true, checked)
        compose.onNodeWithTag("row").performClick()
        compose.waitForIdle()
        assertEquals("the next tap toggles", false, checked)
    }

    @Test
    fun theUnreadDotEndsAtTheContentEdgeAndTheTitleKeepsItsWidth() {
        var space2 = 0f
        var space4 = 0f
        var diameter = 0f
        val longTitle = "Reconcile the quarterly supplier invoices for the north and west regions"
        show {
            accent = Weave.colors.accent
            space2 = Weave.space.space2.value
            space4 = Weave.space.space4.value
            diameter = (Weave.space.space1 + Weave.space.space05).value
            WeaveListRow(longTitle, Modifier.testTag("row"), emphasis = true, onClick = {})
        }
        compose.waitForIdle()
        val row = bounds("row")
        val density = compose.onNodeWithTag("row").fetchSemanticsNode().layoutInfo.density.density
        val local = accentBounds("row", (row.width / 2f).toInt(), row.width.toInt()) ?: error("no unread dot drawn")
        val contentEnd = row.width - space4 * density
        assertEquals("the unread dot ends at the content's end edge", contentEnd, local.right, 1f)
        val title = layout(longTitle)
        val contentWidth = row.width - 2 * space4 * density
        val expectedTitleWidth = contentWidth - (space2 + diameter) * density
        assertEquals("the title gets the room left by only space2 and the dot", expectedTitleWidth, title.size.width.toFloat(), 1f)
    }

    /** A row with nothing to tap still says "Unread" as part of itself, not from a node of no size that nothing can reach. */
    @Test
    fun anUnreadRowWithoutATapIsOneNode() {
        show { WeaveListRow("Invoice", Modifier.testTag("row"), emphasis = true) }
        val said = compose.onNodeWithTag("row").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        assertEquals(listOf("Unread", "Invoice"), said)
    }

    /** Right to left, the end of the title line is its left edge, before the value and trailing slot. */
    @Test
    fun theDotSitsAtTheTitleLinesEndInRightToLeft() {
        show {
            accent = Weave.colors.accent
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveListRow("Invoice", Modifier.testTag("row"), value = "3", emphasis = true, onClick = {})
            }
        }
        compose.waitForIdle()
        val title = textBounds("Invoice")
        val value = textBounds("3")
        val row = bounds("row")
        val local = accentBounds("row", 0, (row.width / 2f).toInt()) ?: error("no accent dot drawn")
        val dotLeft = local.left + row.left
        val dotRight = local.right + row.left
        assertTrue("the title is at the right", title.right > row.center.x)
        assertTrue("the dot is left of the title node", dotRight < title.left + 1f)
        assertTrue("the dot is to the right of the value in reading order", dotLeft > value.right - 1f)
    }

    @Test
    fun theUnreadDotSitsAtTheTitleLinesEndBeforeValueAndTrailing() {
        var gapDp = 0f
        show {
            accent = Weave.colors.accent
            gapDp = Weave.space.space2.value
            WeaveListRow(
                "Inbox",
                Modifier.testTag("row"),
                value = "3",
                trailing = { Box(Modifier.testTag("trail").size(Weave.space.space6)) },
                emphasis = true,
                onClick = {},
            )
        }
        compose.waitForIdle()
        val row = bounds("row")
        val title = textBounds("Inbox")
        val value = textBounds("3")
        val trailing = bounds("trail")
        val local = accentBounds("row", (row.width / 2f).toInt(), row.width.toInt()) ?: error("no accent dot drawn")
        val dot = androidx.compose.ui.geometry.Rect(local.left + row.left, local.top + row.top, local.right + row.left, local.bottom + row.top)
        val density = compose.onNodeWithTag("row").fetchSemanticsNode().layoutInfo.density.density
        assertTrue("the dot is after the title line: dot " + dot + " title " + title, dot.left >= title.right + gapDp * density - 1.5f)
        assertTrue("the dot is before the value: dot " + dot + " value " + value, dot.right <= value.left - gapDp * density + 1f)
        assertTrue("the dot is before the trailing slot", dot.right < trailing.left)
        val dotCentreY = (dot.top + dot.bottom) / 2f
        val titleCentreY = (title.top + title.bottom) / 2f
        assertEquals("the dot is centred on the title's only line", titleCentreY, dotCentreY, 1.5f)
    }

    @Test
    fun aLongValueNeverTakesMoreThanHalfTheRow() {
        val tightTitle = "Reconcile the quarterly supplier invoices"
        val roomyTitle = "Reconcile the quarterly supplier credits for the north and west regions"
        val tooLong = "₹1,24,560.00 due on the thirtieth of November"
        val amount = "₹1,24,560.00"
        show {
            Column {
                WeaveListRow(
                    tightTitle,
                    Modifier.testTag("row"),
                    value = tooLong,
                    trailing = { WeaveSwitch(true, {}, Modifier.testTag("trailing")) },
                    onClick = {},
                )
                WeaveListRow(roomyTitle, Modifier.testTag("amount"), value = amount, chevron = true, onClick = {})
            }
        }
        val row = bounds("row")
        val content = row.width - 32f
        assertTrue("the value is ${textBounds(tooLong).width} of $content", textBounds(tooLong).width <= content / 2 + 1f)
        assertTrue("so it ends in an ellipsis", layout(tooLong).isLineEllipsized(0))
        assertTrue("and the title keeps at least a quarter of the row, ${textBounds(tightTitle).width} of $content", textBounds(tightTitle).width > content / 4)
        // An amount that fits is whole; the title is what gives way.
        assertFalse("the amount is not cut", layout(amount).isLineEllipsized(0))
        assertTrue("the title gives way", layout(roomyTitle).let { it.isLineEllipsized(it.lineCount - 1) })
        assertEquals("the trailing control stays flush with the row's end", row.right - 16f, bounds("trailing").right, 1f)
    }

    @Test
    fun extraActionsSitOnTheRowsOwnNode() {
        var marked = 0
        show {
            WeaveListRow(
                "Team standup notes",
                Modifier.testTag("row"),
                onClick = {},
                a11yActions = listOf(WeaveA11yAction("Mark as read") { marked++ }),
            )
        }
        val actions = compose.onNodeWithTag("row").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Mark as read"), actions.map { it.label })
        assertEquals(true, actions.first().action())
        assertEquals(1, marked)
    }

    /** A disabled row is muted as a whole: its subtitle is as faint as its title, not darker. */
    @Test
    fun aDisabledRowGreysItsSubtitleToo() {
        show {
            Column {
                WeaveListRow("On", subtitle = "Synced today", onClick = {})
                WeaveListRow("Off", subtitle = "Never synced", enabled = false, onClick = {})
            }
        }
        fun darkest(text: String): Float {
            val map = compose.onNodeWithText(text, useUnmergedTree = true).captureToImage().toPixelMap()
            return (0 until map.width).minOf { x -> (0 until map.height).minOf { y -> map[x, y].luminance() } }
        }
        val on = darkest("Synced today")
        val off = darkest("Never synced")
        assertTrue("enabled $on, disabled $off", off > on + 0.1f)
    }

    @Test
    fun aDisabledRowIgnoresEveryPress() {
        var clicks = 0
        var longs = 0
        show {
            WeaveListRow(
                "Archived",
                Modifier.testTag("row"),
                subtitle = "Read only",
                checked = true,
                enabled = false,
                onClick = { clicks++ },
                onLongClick = { longs++ },
            )
        }
        played.clear()
        val row = compose.onNodeWithTag("row")
        row.assertIsNotEnabled()
        row.performClick()
        row.performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(0, clicks)
        assertEquals(0, longs)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun everyStatePassesAccessibility() {
        compose.setWeaveContent {
            Column {
                WeaveGroup {
                    item { WeaveListRow("Plain", subtitle = "Today", onClick = {}) }
                    item { WeaveListRow("Choice", selected = true, onClick = {}) }
                    item { WeaveListRow("Selecting", checked = true, onClick = {}) }
                    item { WeaveListRow("Unread", emphasis = true, onClick = {}) }
                    item { WeaveListRow("Meta", subtitle = "Notes", meta = { WeaveText("12 Oct"); WeaveText("Home") }, onClick = {}) }
                    item { WeaveListRow("Long press only", onLongClick = {}) }
                    item { WeaveListRow("Disabled", enabled = false, checked = true, onClick = {}) }
                    item { WeaveListRow("Quiet", quiet = true, chevron = true, onClick = {}) }
                    item { WeaveListRow("Trailing", trailing = { WeaveIconButton(Weave.icons.arrowDown, "Download", onClick = {}) }, onClick = {}) }
                }
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun aThreeLineRowFitsAtTwoHundredPercentText() {
        compose.setWeaveContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                Column {
                    WeaveGroup {
                        item {
                            WeaveListRow(
                                "Design review",
                                subtitle = "Notes from Thursday",
                                meta = { WeaveText("12 Oct"); WeaveText("Home") },
                                checked = true,
                                onClick = {},
                            )
                        }
                        item {
                            WeaveListRow(
                                "Reconcile the quarterly supplier invoices for the north region",
                                subtitle = "Waiting on the north region team",
                                value = "₹1,24,560.00",
                                onClick = {},
                            )
                        }
                    }
                }
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun inRightToLeftTheLeadingSlotStillLeads() {
        show {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveListRow(
                    "Notifications",
                    Modifier.testTag("row"),
                    leading = { Box(Modifier.testTag("leading").size(Weave.size.iconLg)) },
                    onClick = {},
                )
            }
        }
        assertTrue("the leading slot sits at the right", bounds("leading").left > textBounds("Notifications").right)
    }



    @Test
    fun scrollingALongListRecomposesNoVisibleRow() {
        val composed = IntArray(500)
        compose.setWeaveContent {
            LazyColumn(Modifier.testTag("list")) {
                items(500) { i ->
                    composed[i]++
                    WeaveListRow("Row $i", subtitle = "Second line", onClick = {})
                }
            }
        }
        compose.waitForIdle()
        val first = composed.take(6).toList()
        assertEquals("every row composed once", List(6) { 1 }, first)
        compose.onNodeWithTag("list").performTouchInput { swipe(center, center + Offset(0f, -120f), 200) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("scrolling recomposed no visible row", first, composed.take(6).toList())
    }

    @Test
    fun togglingOneRowRecomposesOnlyThatRow() {
        val composed = IntArray(3)
        compose.setWeaveContent {
            LazyColumn(Modifier.testTag("list")) {
                items(3) { i ->
                    composed[i]++
                    var on by remember { mutableStateOf(true) }
                    val checked = on
                    WeaveListRow(
                        "Row $i",
                        trailing = if (i == 1) {
                            { WeaveSwitch(checked, { on = it }, Modifier.testTag("switch")) }
                        } else {
                            null
                        },
                        onClick = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        assertEquals(List(3) { 1 }, composed.toList())
        compose.onNodeWithTag("switch").performClick()
        compose.waitForIdle()
        assertEquals("only the row whose switch moved", listOf(1, 2, 1), composed.toList())
    }


    /** The theme's accent, read once the theme is up: what a ticked box is painted in. */
    private var accent = Color.Unspecified

    /** The bounds of accent-coloured pixels in the row image, in the row's own pixel coordinates. */
    private fun accentBounds(tag: String, fromX: Int = 0, toX: Int = Int.MAX_VALUE): androidx.compose.ui.geometry.Rect? {
        val image = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        var left = Int.MAX_VALUE
        var top = Int.MAX_VALUE
        var right = -1
        var bottom = -1
        for (y in 0 until image.height) for (x in fromX until minOf(toX, image.width)) {
            val pixel = image[x, y]
            val distance = kotlin.math.abs(pixel.red - accent.red) +
                kotlin.math.abs(pixel.green - accent.green) +
                kotlin.math.abs(pixel.blue - accent.blue)
            if (pixel.alpha > 0.9f && distance < 0.08f) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
        if (right < left) return null
        return androidx.compose.ui.geometry.Rect(left.toFloat(), top.toFloat(), (right + 1).toFloat(), (bottom + 1).toFloat())
    }

    /** Pixels in the columns [from] until [to] painted in the accent colour: a ticked box, and nothing else. */
    private fun accentInk(from: Int, to: Int, tag: String): Int {
        val image = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        var count = 0
        for (x in from until to.coerceAtMost(image.width)) {
            for (y in 0 until image.height) {
                val pixel = image[x, y]
                val distance = kotlin.math.abs(pixel.red - accent.red) +
                    kotlin.math.abs(pixel.green - accent.green) +
                    kotlin.math.abs(pixel.blue - accent.blue)
                if (pixel.alpha > 0.9f && distance < 0.03f) count++
            }
        }
        return count
    }

    /** Pixels in the columns [from] until [to] that are not the row's ground: a dot or a tick, without naming a colour. */
    private fun ink(from: Int, to: Int, tag: String): Int {
        val image = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        val ground = image[image.width - 4, 4]
        var count = 0
        for (x in from until to.coerceAtMost(image.width)) {
            for (y in 0 until image.height) {
                val pixel = image[x, y]
                if (pixel.alpha > 0.5f && pixel != ground) count++
            }
        }
        return count
    }

    /** The line layout of a text, as its own node reports it. */
    private fun layout(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val action = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action
        action?.invoke(results)
        return results.last()
    }
}