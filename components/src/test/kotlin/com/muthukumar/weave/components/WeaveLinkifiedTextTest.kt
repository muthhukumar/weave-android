package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Links inside text: what is found, what it says, and what a tap, a keyboard and a screen reader can do with it. */
@RunWith(RobolectricTestRunner::class)
class WeaveLinkifiedTextTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun linkifiedText() = compose.weaveSnapshot("WeaveLinkifiedText", weaveVariants(TestThemes.all)) {
        Column {
            WeaveLinkifiedText(POST, onLink = {})
            WeaveLinkifiedText("No links in this one, just words.", onLink = {})
        }
    }

    /** Web addresses: a scheme anywhere, a bare domain only with a known ending, and never the punctuation after it. */
    @Test
    fun webAddresses() {
        assertLinks("Visit https://example.com today", "Url:https://example.com")
        assertLinks("Ask on http://example.com/a?b=1#c", "Url:http://example.com/a?b=1#c")
        assertLinks("Notes in example.com/flat", "Url:https://example.com/flat")
        assertLinks("see example.com.", "Url:https://example.com")
        assertLinks("go to example.com, then rest", "Url:https://example.com")
        assertLinks("(https://x.org/a_(b))", "Url:https://x.org/a_(b)")
        assertLinks("https://x.org/a)", "Url:https://x.org/a")
        assertLinks("www.example.com is up", "Url:https://www.example.com")
        assertLinks("HTTPS://EXAMPLE.COM", "Url:HTTPS://EXAMPLE.COM")
        // A bare domain needs an ending from the list, and the list is ASCII: an international ending is not one yet.
        assertNoLinks("Find 例子.中国/x here")
        assertNoLinks("no link in e.g. this")
        assertNoLinks("file.kt is not a link")
        assertNoLinks("end.Next is not a link")
        assertNoLinks("a sentence that ends. Next one starts")
    }

    /** Mail: the whole address, with a real ending, and never a mention of its own. */
    @Test
    fun emailAddresses() {
        assertLinks("mail priya@example.com today", "Email:priya@example.com")
        assertLinks("mail priya@example.com.", "Email:priya@example.com")
        assertLinks("first.last+tag@example.co.uk", "Email:first.last+tag@example.co.uk")
        assertNoLinks("a@a@a@a")
        assertNoLinks("test@localhost")
        assertLinks("me@example.com and a plain @ sign", "Email:me@example.com")
    }

    /** Mentions and hashtags: any script's letters, never a number, and never a language's name with a hash after it. */
    @Test
    fun mentionsAndHashtags() {
        assertLinks("@priya said so", "Mention:priya")
        assertLinks("hey @priya_2!", "Mention:priya_2")
        assertLinks("#tamil is a good tag", "Hashtag:tamil")
        assertLinks("#தமிழ் is a good tag", "Hashtag:தமிழ்")
        assertLinks("#v2 ships today", "Hashtag:v2")
        assertNoLinks("#1 winner")
        assertNoLinks("C# is a language")
        assertNoLinks("##double")
        assertLinks("#one and #two", "Hashtag:one", "Hashtag:two")
        assertLinks("order #42 for @me", "Mention:me")
    }

    /** Numbers: a phone is seven to fifteen digits; a date, a version, a price and an ID are not. */
    @Test
    fun phoneNumbers() {
        assertLinks("call +91 98765 43210 now", "Phone:+919876543210")
        assertLinks("call 555-1234 today", "Phone:5551234")
        assertLinks("5551234567", "Phone:5551234567")
        assertLinks("the number +919876543210.", "Phone:+919876543210")
        assertNoLinks("2026-12-14")
        assertNoLinks("14.12.2026")
        assertNoLinks("14 12 2026")
        assertNoLinks("1.2.3")
        assertNoLinks("10.0.12345")
        assertNoLinks("₹1,200")
        assertNoLinks("INV-2026-0042")
        assertNoLinks("2026 0042")
        assertNoLinks("4111 1111 1111 1111")
        assertNoLinks("123456")
    }

    /** When two kinds could match, the earlier start wins, then the longer, and nothing overlaps. */
    @Test
    fun overlapsAreSettledByStartThenLength() {
        assertEquals(listOf(WeaveLinkKind.Email), weaveTextLinks("mail priya@example.com").map { it.link.kind })
        assertEquals(listOf(WeaveLinkKind.Url), weaveTextLinks("https://example.com/@priya").map { it.link.kind })
        val both = weaveTextLinks("see https://x.org and @bob")
        assertEquals(listOf(WeaveLinkKind.Url, WeaveLinkKind.Mention), both.map { it.link.kind })
        assertTrue("in the order they are written", both[0].range.first < both[1].range.first)
        for ((a, b) in both.zipWithNext()) assertTrue("no overlap", a.range.last < b.range.first)
    }

    /** Only the kinds asked for are found. */
    @Test
    fun detectionCanBeLimited() {
        val text = "x@y.com #tag https://a.io"
        assertEquals(listOf("Hashtag:tag"), kindsIn(text, setOf(WeaveLinkKind.Hashtag)))
        assertEquals(emptyList<String>(), kindsIn(text, emptySet()))
    }

    /** Long, hostile input: a hundred thousand characters of near-misses are read in one pass, in well under a second. */
    @Test
    fun longInputIsReadInOnePass() {
        val at = "a@".repeat(50_000)
        val dots = "www.".repeat(25_000)
        val started = System.nanoTime()
        weaveTextLinks(at)
        weaveTextLinks(dots)
        val millis = (System.nanoTime() - started) / 1_000_000
        assertTrue("a hundred thousand characters twice took ${millis}ms", millis < 1_000)
    }

    /** Numbers as people write them here, and the number-like things around them that cannot be called. */
    @Test
    fun indianNumbersAreFoundAndTimestampsAreNot() {
        assertLinks("98765 43210", "Phone:9876543210")
        assertLinks("98765-43210", "Phone:9876543210")
        assertLinks("044 2345 6789", "Phone:04423456789")
        assertLinks("(044) 2345 6789", "Phone:04423456789")
        assertLinks("98765 43210 10 am", "Phone:9876543210")
        assertLinks("98765 43210 (2 pm)", "Phone:9876543210")
        assertLinks("98765 43210. 5 days", "Phone:9876543210")
        assertLinks("2026-12-14 98765 43210", "Phone:9876543210")
        assertLinks("+33 6 12 34 56 78", "Phone:+33612345678")
        assertNoLinks("₹1500000")
        assertNoLinks("logged 2026-12-14 10:30")
        assertNoLinks("14-12-2026 10.30")
        assertNoLinks("card 4111 1111 1111 1111")
        assertNoLinks("account 123456789012 3456789")
        assertNoLinks("sets of 5 10 15 20 25")
    }

    /** A number's opening bracket belongs to its link as much as the closing one. */
    @Test
    fun aBracketedNumberKeepsBothBrackets() {
        val text = "call (044) 2345 6789 now, or (98765 43210)"
        assertEquals(listOf("(044) 2345 6789", "98765 43210"), weaveTextLinks(text).map { text.substring(it.range) })
    }

    /** A forgotten space after a full stop is not an address. */
    @Test
    fun aMissingSpaceAfterAFullStopIsNotALink() {
        assertNoLinks("It was late.It rained")
        assertNoLinks("We won.In the end")
        assertEquals(emptyList<String>(), kindsIn("john.me@example.com", setOf(WeaveLinkKind.Url)))
    }

    /** Every start that could scan to the end of the text: none of them may do it more than once. */
    @Test
    fun awkwardLongInputStaysFast() {
        for (piece in listOf("1 ", "+1", "(1) ", "(http://", "https://a,", "a@b.com,", "a.com(", "#a", "www.")) {
            val text = piece.repeat(100_000 / piece.length)
            val started = System.nanoTime()
            weaveTextLinks(text)
            val took = (System.nanoTime() - started) / 1_000_000
            assertTrue("\"$piece\" repeated took $took ms", took < 1_000)
        }
    }

    /** A tap on a link calls onLink with what it is; a tap beside it is not a link. */
    @Test
    fun aTapOnALinkCallsOnLinkOnly() {
        val tapped = mutableListOf<WeaveTextLink>()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveLinkifiedText("See example.com for the plan", Modifier.testTag("post"), onLink = { tapped += it })
            }
        }
        tapOn("post", "example.com")
        assertEquals(listOf(WeaveTextLink(WeaveLinkKind.Url, "https://example.com")), tapped)
        tapOn("post", "See")
        assertEquals("a tap outside a link is not a link", 1, tapped.size)
    }

    /** A tap beside a link reaches the row underneath, as if the text were not there. */
    @Test
    fun aTapBesideALinkReachesTheRowUnderneath() {
        var rows = 0
        val tapped = mutableListOf<WeaveTextLink>()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSurface(WeaveAction.Click(onClick = { rows++ }), WeaveIndication.TonalRipple) {
                    WeaveLinkifiedText("See example.com for the plan", Modifier.testTag("post"), onLink = { tapped += it })
                }
            }
        }
        tapOn("post", "plan")
        assertEquals(1, rows)
        assertEquals(emptyList<WeaveTextLink>(), tapped)
    }

    /** A screen reader hears the text once, and reaches every link from the text's own actions. */
    @Test
    fun aScreenReaderReachesEveryLink() {
        val tapped = mutableListOf<WeaveTextLink>()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveLinkifiedText(POST, Modifier.testTag("post"), onLink = { tapped += it }) }
        }
        compose.assertWeaveA11y()
        val node = compose.onNodeWithTag("post", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals("the whole text, once", POST, node.config[SemanticsProperties.Text].joinToString("") { it.text })
        val actions = node.config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertEquals("one action per link", 5, actions.size)
        val labels = actions.map { it.label }
        assertTrue(labels.toString(), "Open link example.com" in labels)
        assertTrue(labels.toString(), "Send email to priya@example.com" in labels)
        assertTrue(labels.toString(), "Call +91 98765 43210" in labels)
        assertTrue(labels.toString(), "Open mention @priya" in labels)
        assertTrue(labels.toString(), "Open hashtag #balcony" in labels)
        actions.first { it.label == "Open hashtag #balcony" }.action?.invoke()
        assertEquals(listOf(WeaveTextLink(WeaveLinkKind.Hashtag, "balcony")), tapped)
    }

    /** The keyboard can land on a link and open it: it is a focus target, not just words. */
    @Test
    fun theKeyboardCanReachALink() {
        val tapped = mutableListOf<WeaveTextLink>()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val input = LocalInputModeManager.current
                LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
                WeaveLinkifiedText("See example.com for the plan", Modifier.testTag("post"), onLink = { tapped += it })
            }
        }
        val link = linkNodes().single()
        val requestFocus = requireNotNull(link.config.getOrNull(SemanticsActions.RequestFocus)) { "a link cannot take focus" }
        compose.runOnUiThread { requestFocus.action?.invoke() }
        compose.waitForIdle()
        val focused = linkNodes().single()
        assertEquals("the link takes keyboard focus", true, focused.config.getOrNull(SemanticsProperties.Focused))
        val click = requireNotNull(focused.config.getOrNull(SemanticsActions.OnClick)).action
        compose.runOnUiThread { click?.invoke() }
        compose.waitForIdle()
        assertEquals(listOf(WeaveTextLink(WeaveLinkKind.Url, "https://example.com")), tapped)
    }

    /** The keyboard's link can be seen: the ground behind it changes while it has the focus. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theFocusedLinkIsPainted() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val input = LocalInputModeManager.current
                LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
                WeaveLinkifiedText("See example.com for the plan", Modifier.testTag("post"), onLink = {})
            }
        }
        val before = compose.onNodeWithTag("post").captureToImage().asAndroidBitmap()
        compose.runOnUiThread { linkNodes().single().config.getOrNull(SemanticsActions.RequestFocus)?.action?.invoke() }
        compose.waitForIdle()
        assertEquals("the link has the focus", true, linkNodes().single().config.getOrNull(SemanticsProperties.Focused))
        val after = compose.onNodeWithTag("post").captureToImage().asAndroidBitmap()
        assertFalse("nothing shows where the focus is", before.sameAs(after))
    }

    /** Twice the text: nothing is clipped, and the links still read and are still where they are. */
    @Test
    fun nothingIsClippedAtTwiceTheText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(Modifier.width(280.dp)) {
                        WeaveLinkifiedText(POST, Modifier.testTag("post"), onLink = {})
                        WeaveLinkifiedText("A post cut after two lines with a link on example.com in it", maxLines = 2, onLink = {})
                    }
                }
            }
        }
        compose.assertWeaveA11y()
    }

    /** Taps the word [word] inside the text node tagged [tag], using the text's own layout to find it. */
    private fun tapOn(tag: String, word: String) {
        val layout = layoutOf(tag)
        val at = layout.layoutInput.text.text.indexOf(word)
        require(at >= 0) { "no \"$word\" in the text" }
        val box = layout.getBoundingBox(at)
        compose.onNodeWithTag(tag, useUnmergedTree = true)
            .performTouchInput { click(Offset((box.left + box.right) / 2f, (box.top + box.bottom) / 2f)) }
        compose.waitForIdle()
    }

    /** Every link node inside the text: each one is a focus target with a tap of its own. */
    private fun linkNodes(): List<SemanticsNode> {
        val found = mutableListOf<SemanticsNode>()
        fun walk(node: SemanticsNode) {
            for (child in node.children) {
                if (child.config.contains(SemanticsActions.OnClick)) found += child
                walk(child)
            }
        }
        walk(compose.onNodeWithTag("post", useUnmergedTree = true).fetchSemanticsNode())
        return found
    }

    private fun layoutOf(tag: String): TextLayoutResult {
        fun find(node: SemanticsNode): TextLayoutResult? {
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.let { action ->
                val layouts = mutableListOf<TextLayoutResult>()
                action.action?.invoke(layouts)
                return layouts.lastOrNull()
            }
            for (child in node.children) find(child)?.let { return it }
            return null
        }
        return requireNotNull(find(compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode())) { "no text layout in $tag" }
    }

    private fun kindsIn(text: String, detect: Set<WeaveLinkKind>): List<String> =
        weaveTextLinks(text, detect).map { "${it.link.kind}:${it.link.value}" }

    private fun assertLinks(text: String, vararg expected: String) = assertEquals("in \"$text\"", expected.toList(), kindsIn(text, WeaveLinkKind.entries.toSet()))

    private fun assertNoLinks(text: String) = assertEquals("in \"$text\"", emptyList<String>(), kindsIn(text, WeaveLinkKind.entries.toSet()))

    private companion object {
        const val POST = "See example.com or mail priya@example.com, call +91 98765 43210, hi @priya about #balcony"
    }
}
