package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.WeaveMode
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Measured behaviour of Markdown: list hanging indents, rhythm, code, headings and links. */
@RunWith(RobolectricTestRunner::class)
class WeaveMarkdownBehaviorTest {
    @get:Rule val compose = createComposeRule()
    private val light: WeaveMode = TestThemes.default.modes.first { !it.isDark }

    private fun setDefault(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) { content() }
            }
        }
    }

    private fun Color.dist(other: Color): Float =
        abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue)

    private fun nodesWithText(predicate: (String) -> Boolean): List<SemanticsNode> =
        compose.onAllNodes(
            SemanticsMatcher("text matches") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { predicate(it.text) } == true
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()

    private fun nodeWithText(exact: String): SemanticsNode =
        nodesWithText { it == exact }.firstOrNull() ?: error("no node with text '$exact'")

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.lastOrNull() ?: error("node has no text layout")
    }

    @Test
    fun wrappedListItemSecondLineStartsUnderItsText() {
        val item = "A wrapped list item with enough words that it has to continue onto a second line under its own text, not under the bullet marker."
        setDefault {
            Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                WeaveMarkdown("- $item")
            }
        }
        val marker = nodeWithText("•")
        val textNode = nodesWithText { it == item }.firstOrNull() ?: error("no item text node")
        val layout = layoutOf(textNode)
        assertTrue("the item wraps onto at least two lines (lines=${layout.lineCount})", layout.lineCount >= 2)
        val density = textNode.layoutInfo.density.density
        val textLeft = textNode.boundsInRoot.left
        val markerRight = marker.boundsInRoot.right
        assertTrue("the text starts to the right of the marker (text $textLeft, marker $markerRight)", textLeft > markerRight + 2f * density)
        val secondLineX = textLeft + layout.getLineLeft(1)
        assertTrue("line 1 starts under the item text, not the marker (x=$secondLineX, text=$textLeft, marker=$markerRight)",
            abs(secondLineX - textLeft) < 1.5f * density && secondLineX > markerRight + 1f * density)
        assertEquals("line 0 text also starts at the column", textLeft, textLeft + layout.getLineLeft(0), 0.5f)
    }

    @Test
    fun orderedNumbersAreEndAligned() {
        setDefault {
            WeaveMarkdown("9. Nine\n10. Ten")
        }
        val nine = nodeWithText("9.")
        val ten = nodeWithText("10.")
        val textNine = nodeWithText("Nine")
        val textTen = nodeWithText("Ten")
        assertTrue("9. and 10. end at the same x (${nine.boundsInRoot.right} vs ${ten.boundsInRoot.right})",
            abs(nine.boundsInRoot.right - ten.boundsInRoot.right) < 0.8f)
        assertTrue("10. is wider than 9.", ten.boundsInRoot.left < nine.boundsInRoot.left)
        assertTrue("item texts start at the same x", abs(textNine.boundsInRoot.left - textTen.boundsInRoot.left) < 0.8f)
    }

    @Test
    fun blockRhythmIsTwelveWithCloserItemsAndMoreAboveHeadings() {
        setDefault {
            WeaveMarkdown("First paragraph.\n\n## Middle heading\n\nSecond paragraph.\n\n- one\n- two")
        }
        val first = nodeWithText("First paragraph.")
        val heading = nodeWithText("Middle heading")
        val second = nodeWithText("Second paragraph.")
        val one = nodeWithText("one")
        val two = nodeWithText("two")
        val density = first.layoutInfo.density.density
        val aboveHeading = heading.boundsInRoot.top - first.boundsInRoot.bottom
        val belowHeading = second.boundsInRoot.top - heading.boundsInRoot.bottom
        val blockGap = second.boundsInRoot.top - heading.boundsInRoot.bottom
        val listGap = two.boundsInRoot.top - one.boundsInRoot.bottom
        val beforeList = one.boundsInRoot.top - second.boundsInRoot.bottom
        assertTrue("heading space above ($aboveHeading) is more than below ($belowHeading)", aboveHeading > belowHeading + 4f * density)
        assertEquals("heading space above is space5", 20f * density, aboveHeading, 1.5f * density)
        assertEquals("heading space below is space2", 8f * density, belowHeading, 1.5f * density)
        assertEquals("list items are space2 apart", 8f * density, listGap, 1.5f * density)
        assertEquals("a paragraph before a list is space3 away", 12f * density, beforeList, 1.5f * density)
        assertTrue("list items are closer than ordinary blocks", listGap < 12f * density)
        assertTrue("block gap is positive", blockGap > 0f)
    }

    @Test
    fun firstHeadingHasNoSpaceAbove() {
        setDefault {
            Box(Modifier.testTag("root")) { WeaveMarkdown("## Top heading\n\nBody.") }
        }
        val heading = nodeWithText("Top heading")
        val density = heading.layoutInfo.density.density
        val rootTop = compose.onNodeWithTag("root").fetchSemanticsNode().boundsInRoot.top
        assertTrue("a heading first has no extra space above (gap ${heading.boundsInRoot.top - rootTop})",
            heading.boundsInRoot.top - rootTop < 1f * density)
    }

    @Test
    fun fencedCodeBlockUsesCodeBlockWithLanguage() {
        setDefault {
            WeaveMarkdown("```kotlin\nfun main() = println(\"hi\")\n```")
        }
        compose.assertWeaveA11y()
        assertTrue("the fence language is shown", compose.onAllNodesWithText("kotlin", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue("a copy button is offered", compose.onAllNodes(
            SemanticsMatcher("copy button") { it.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d == "Copy code" } == true },
            useUnmergedTree = true,
        ).fetchSemanticsNodes().isNotEmpty())
        assertTrue("the code is drawn", nodesWithText { it.contains("fun main()") }.isNotEmpty())
    }

    @Test
    fun headingsAreMarkedForScreenReaders() {
        setDefault {
            WeaveMarkdown("# Title\n\nBody text")
        }
        val title = nodeWithText("Title")
        val body = nodeWithText("Body text")
        assertNotNull("heading semantics is on the title", title.config.getOrNull(SemanticsProperties.Heading))
        assertNull("body text is not a heading", body.config.getOrNull(SemanticsProperties.Heading))
    }

    @Test
    fun inlineCodeUsesThemeRolesWithRoundedWrappingBackground() {
        val text = "Before `alpha beta gamma delta epsilon zeta eta theta iota kappa lambda mu nu xi omicron` after"
        var bg = Color.Unspecified
        var ground = Color.Unspecified
        var ink = Color.Unspecified
        var density = 1f
        setDefault {
            bg = Weave.colors.background
            ground = Weave.colors.codeInlineGround
            ink = Weave.colors.codeInline
            density = LocalDensity.current.density
            Box(Modifier.fillMaxSize().background(bg)) {
                Box(Modifier.width(Weave.space.space18 * 3).testTag("md")) {
                    WeaveMarkdown(text)
                }
            }
        }
        val map = compose.onNodeWithTag("md").captureToImage().toPixelMap()
        val rows = IntArray(map.height) { y ->
            var count = 0
            for (x in 0 until map.width) if (map[x, y].dist(ground) < 0.04f) count++
            count
        }
        val bands = mutableListOf<IntRange>()
        var start = -1
        for (y in rows.indices) {
            if (rows[y] > 0 && start < 0) start = y
            if (rows[y] == 0 && start >= 0) {
                bands += start until y
                start = -1
            }
        }
        if (start >= 0) bands += start until map.height
        assertTrue("inline code background is drawn on the wrapped paragraph (bands=${bands.map { it.count() }})", bands.size >= 2)
        val top = bands.first().first
        val bottom = bands.first().last
        var left = map.width
        var right = -1
        for (y in top..bottom) for (x in 0 until map.width) {
            if (map[x, y].dist(ground) < 0.04f) {
                if (x < left) left = x
                if (x > right) right = x
            }
        }
        val midRow = (top + bottom) / 2
        assertTrue("the ground is painted inside the code span", map[(left + right) / 2, top + 1].dist(ground) < 0.12f || map[left + 3, midRow].dist(ground) < 0.12f)
        assertTrue("the corners are rounded, not a square box", map[left, top].dist(ground) > 0.1f)
        var inkCount = 0
        for (y in top..bottom) for (x in left..right) if (map[x, y].dist(ink) < 0.12f) inkCount++
        assertTrue("the code is drawn in the codeInline ink ($inkCount pixels)", inkCount > 5)
        assertTrue("a little side space: the glyphs start after the ground's edge", left + (2f * density) <= right)
    }

    @Test
    fun inlineCodeUsesTheSameRolesAsWeaveInlineCode() {
        var ground = Color.Unspecified
        setDefault {
            ground = Weave.colors.codeInlineGround
            Column {
                Box(Modifier.testTag("chip")) { WeaveInlineCode("code") }
                Box(Modifier.testTag("md")) { WeaveMarkdown("`code`") }
            }
        }
        val chip = compose.onNodeWithTag("chip").captureToImage().toPixelMap()
        val md = compose.onNodeWithTag("md").captureToImage().toPixelMap()
        fun hasGround(map: androidx.compose.ui.graphics.PixelMap): Boolean {
            for (y in 0 until map.height) for (x in 0 until map.width) if (map[x, y].dist(ground) < 0.03f) return true
            return false
        }
        assertTrue("WeaveInlineCode paints codeInlineGround", hasGround(chip))
        assertTrue("Markdown inline code paints codeInlineGround", hasGround(md))
    }

    @Test
    fun markdownLinksShowAPressedGround() {
        var bg = Color.Unspecified
        var highlight = Color.Unspecified
        var clicked = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = true) {
                bg = Weave.colors.background
                highlight = Weave.colors.highlight
                Box(Modifier.fillMaxSize().background(bg)) {
                    Box(Modifier.padding(Weave.space.space4).testTag("frame")) {
                        WeaveMarkdown("[Read the guide](https://example.com)", Modifier.testTag("md"), onLinkClick = { clicked++ })
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        val before = compose.onNodeWithTag("md").captureToImage().toPixelMap()
        compose.onNodeWithTag("md").performTouchInput { down(Offset(10f, center.y)) }
        compose.mainClock.advanceTimeByFrame()
        var changed = 0
        var highlighted = 0
        var pressed = before
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            pressed = compose.onNodeWithTag("md").captureToImage().toPixelMap()
            for (y in 0 until before.height) for (x in 0 until before.width) {
                if (before[x, y].dist(pressed[x, y]) > 0.004f) changed++
                if (pressed[x, y].dist(highlight) < 0.05f && before[x, y].dist(highlight) > 0.05f) highlighted++
            }
        }
        compose.onNodeWithTag("md").performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        assertTrue("pressing a Markdown link paints a pressed ground (size=${before.width}x${before.height} changed=$changed highlighted=$highlighted clicked=$clicked)", (changed > 0 || highlighted > 0) && clicked > 0)
    }

    @Test
    fun markdownAndCodeFlowRightToLeftInsideBounds() {
        var bg = Color.Unspecified
        var active by mutableStateOf(0)
        val cases = listOf<@androidx.compose.runtime.Composable () -> Unit>(
            {
                WeaveMarkdown(
                    "## عنوان\n\n- فقرة طويلة جدا تحتاج إلى سطر ثانٍ حتى لا تخرج عن العرض\n  - تفصيل\n\n```kotlin\nfun main() = println(\"a long line that must stay inside the block and fade at the edge\")\n```",
                )
            },
            {
                Column {
                    WeaveCodeBlock("fun main() = println(\"a long line that must stay inside the block and fade at the edge\")", Modifier.testTag("code"), language = "kotlin")
                    WeaveCodeBlock("compact code line that stays inside", Modifier.padding(top = Weave.space.space2))
                }
            },
            { WeaveLink("اقرأ الدليل", {}, external = true) },
            { WeaveInlineCode("weaveCheck") },
        )
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        bg = Weave.colors.background
                        Box(Modifier.testTag("outer")) {
                            Box(Modifier.padding(Weave.space.space6)) {
                                Box(Modifier.testTag("frame").width(Weave.space.space18 * 4)) { cases[active]() }
                            }
                        }
                    }
                }
            }
        }
        for (i in cases.indices) {
            active = i
            compose.waitForIdle()
            val outer = compose.onNodeWithTag("outer").captureToImage().toPixelMap()
            val frameBounds = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot
            val outerBounds = compose.onNodeWithTag("outer").fetchSemanticsNode().boundsInRoot
            val left = (frameBounds.left - outerBounds.left).toInt() - 1
            val top = (frameBounds.top - outerBounds.top).toInt() - 1
            val right = (frameBounds.right - outerBounds.left).toInt() + 1
            val bottom = (frameBounds.bottom - outerBounds.top).toInt() + 1
            var outside = 0
            for (y in 0 until outer.height) for (x in 0 until outer.width) {
                if (x in left..right && y in top..bottom) continue
                if (outer[x, y].dist(bg) > 0.06f) outside++
            }
            assertTrue("RTL case $i paints outside its bounds ($outside pixels)", outside == 0)
        }
    }

    @Test
    fun nestedListItemIndentsUnderItsParent() {
        setDefault {
            WeaveMarkdown("- parent item\n  - nested detail")
        }
        val parent = nodeWithText("parent item")
        val child = nodeWithText("nested detail")
        val density = parent.layoutInfo.density.density
        assertTrue("a nested item starts further in than its parent (${child.boundsInRoot.left} vs ${parent.boundsInRoot.left})",
            child.boundsInRoot.left > parent.boundsInRoot.left + 8f * density)
    }

    private fun groundGroups(map: androidx.compose.ui.graphics.PixelMap, ground: Color): List<IntRange> {
        val cols = (0 until map.width).filter { x ->
            var count = 0
            for (y in 0 until map.height) if (map[x, y].dist(ground) < 0.015f) count++
            count >= 4
        }
        val groups = mutableListOf<IntRange>()
        var start = -1
        var prev = -1
        for (x in cols) {
            if (start < 0) start = x else if (x > prev + 1) {
                groups += start..prev
                start = x
            }
            prev = x
        }
        if (start >= 0) groups += start..prev
        return groups
    }

    @Test
    fun inlineCodeKeepsAGapFromNeighbouringWordsAndPunctuation() {
        var bg = Color.Unspecified
        var ground = Color.Unspecified
        setDefault {
            bg = Weave.colors.background
            ground = Weave.colors.codeInlineGround
            Box(Modifier.fillMaxSize().background(bg)) {
                Box(Modifier.padding(Weave.space.space4).testTag("frame")) {
                    WeaveMarkdown("with `weave`, `green` and `next`.")
                }
            }
        }
        assertTrue("the spoken/copied text has no added spaces", nodesWithText { it == "with weave, green and next." }.isNotEmpty())
        val map = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
        val density = compose.onNodeWithTag("frame").fetchSemanticsNode().layoutInfo.density.density
        val groups = groundGroups(map, ground)
        assertEquals("three inline code grounds", 3, groups.size)
        val report = mutableListOf<String>()
        for ((index, rawGroup) in groups.withIndex()) {
            val yValues = (0 until map.height).filter { y -> (rawGroup.first..rawGroup.last).any { x -> map[x, y].dist(ground) < 0.03f } }
            val y0 = yValues.min()
            val y1 = yValues.max()
            val midY = (y0 + y1) / 2
            var left = rawGroup.first
            while (left > 0 && map[left - 1, midY].dist(ground) < 0.04f) left--
            var right = rawGroup.last
            while (right < map.width - 1 && map[right + 1, midY].dist(ground) < 0.04f) right++
            val group = left..right
            fun maxContrast(x: Int, from: Color): Float {
                var max = 0f
                for (y in y0..y1) {
                    val d = map[x, y].dist(from)
                    if (d > max) max = d
                }
                return max
            }
            val inkX = (group).filter { x -> maxContrast(x, ground) > 0.25f }
            val leftPad = inkX.first() - group.first
            val rightPad = group.last - inkX.last()
            var before = group.first - 1
            while (before >= 0 && maxContrast(before, bg) <= 0.25f) before--
            val gapLeft = group.first - before - 1
            var after = group.last + 1
            while (after < map.width && maxContrast(after, bg) <= 0.25f) after++
            val gapRight = after - group.last - 1
            val ok = leftPad.toFloat() in (3f * density)..(5.2f * density) &&
                rightPad.toFloat() in (3f * density)..(5.2f * density) &&
                gapLeft.toFloat() in (3f * density)..(5.2f * density) &&
                gapRight.toFloat() in (3f * density)..(5.2f * density)
            report += "code $index: pad L$leftPad R$rightPad gap L$gapLeft R$gapRight ok=$ok"
        }
        assertTrue(report.joinToString("; "), report.none { it.endsWith("ok=false") })
    }

    @Test
    fun inlineCodeAtLineStartKeepsItsLeftPadding() {
        var bg = Color.Unspecified
        var ground = Color.Unspecified
        setDefault {
            bg = Weave.colors.background
            ground = Weave.colors.codeInlineGround
            Box(Modifier.fillMaxSize().background(bg)) {
                Box(Modifier.testTag("frame")) {
                    Box(Modifier.padding(Weave.space.space4)) {
                        Box(Modifier.width(Weave.space.space18 * 3)) {
                            WeaveMarkdown("`./gradlew weaveCheck` then")
                        }
                    }
                }
            }
        }
        val map = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
        val density = compose.onNodeWithTag("frame").fetchSemanticsNode().layoutInfo.density.density
        val frameLeft = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot.left
        val textNode = nodesWithText { it == "./gradlew weaveCheck then" }.first()
        val groups = groundGroups(map, ground)
        assertEquals("one code ground", 1, groups.size)
        val group = groups.single()
        val yValues = (0 until map.height).filter { y -> (group.first..group.last).any { x -> map[x, y].dist(ground) < 0.05f } }
        val y0 = yValues.min()
        val y1 = yValues.max()
        val inkX = (group.first..group.last).filter { x -> (y0..y1).any { y -> map[x, y].dist(ground) > 0.25f } }
        val leftPad = inkX.first() - group.first
        val rightPad = group.last - inkX.last()
        val textStart = textNode.boundsInRoot.left - frameLeft
        assertTrue("code at line start keeps left padding ($leftPad px at $density)", leftPad.toFloat() in (3f * density)..(5.2f * density))
        assertTrue("code at line start keeps right padding ($rightPad px at $density)", rightPad.toFloat() in (3f * density)..(5.2f * density))
        assertTrue("ground extends left of the text column (${group.first} vs $textStart)", group.first < textStart - 1f * density)
    }

    @Test
    fun listColumnsAreMeasuredPerListAndNestedMarkersStartAtParentText() {
        val doc = "- first bullet\n- second bullet\n\n9. ninth\n10. tenth\n  - nested one\n  - nested two\n\n- fresh bullet\n- last bullet"
        setDefault { WeaveMarkdown(doc) }
        val first = nodeWithText("first bullet")
        val second = nodeWithText("second bullet")
        val ninth = nodeWithText("ninth")
        val tenth = nodeWithText("tenth")
        val nestedOne = nodeWithText("nested one")
        val nestedTwo = nodeWithText("nested two")
        val fresh = nodeWithText("fresh bullet")
        val last = nodeWithText("last bullet")
        val density = first.layoutInfo.density.density
        assertTrue("a bullet list is not shifted by a numbered list elsewhere (${first.boundsInRoot.left} vs ${fresh.boundsInRoot.left})",
            abs(first.boundsInRoot.left - fresh.boundsInRoot.left) < 0.6f * density)
        assertTrue("all bullets in a list share a text column",
            abs(second.boundsInRoot.left - first.boundsInRoot.left) < 0.6f * density &&
                abs(last.boundsInRoot.left - fresh.boundsInRoot.left) < 0.6f * density)
        assertTrue("the numbered list column is wider than the bullet column", tenth.boundsInRoot.left > first.boundsInRoot.left + 2f * density)
        assertTrue("9 and 10 put their text in the same column", abs(ninth.boundsInRoot.left - tenth.boundsInRoot.left) < 0.6f * density)
        val nestedMarkers = nodesWithText { it == "◦" }.sortedBy { it.boundsInRoot.top }
        assertEquals("two nested markers", 2, nestedMarkers.size)
        for (marker in nestedMarkers) {
            assertTrue("a nested marker starts where its parent's text starts (${marker.boundsInRoot.left} vs ${tenth.boundsInRoot.left})",
                abs(marker.boundsInRoot.left - tenth.boundsInRoot.left) <= 1.5f * density)
        }
        assertTrue("nested text starts right of its marker", nestedOne.boundsInRoot.left > nestedMarkers[0].boundsInRoot.right + 2f * density)
        assertTrue("nested items share a text column", abs(nestedOne.boundsInRoot.left - nestedTwo.boundsInRoot.left) < 0.6f * density)
        val nineMarker = nodeWithText("9.")
        val tenMarker = nodeWithText("10.")
        assertTrue("numbered markers are end-aligned", abs(nineMarker.boundsInRoot.right - tenMarker.boundsInRoot.right) < 0.8f * density)
    }

    @Test
    fun aNarrowParagraphOfManyInlineCodeSpansNeverStartsALineWithPunctuationOrAGapAndStaysInBounds() {
        val source = "Run `./gradlew weaveCheck`, then `npm run lint`. Open `docs/setup` (see `config.toml`) and `README.md`; check `git status`, `git diff` and commit."
        val spoken = "Run ./gradlew weaveCheck, then npm run lint. Open docs/setup (see config.toml) and README.md; check git status, git diff and commit."
        var background = Color.Unspecified
        var ground = Color.Unspecified
        setDefault {
            background = Weave.colors.background
            ground = Weave.colors.codeInlineGround
            Box(Modifier.fillMaxSize().background(background)) {
                Box(Modifier.testTag("outer").padding(Weave.space.space4)) {
                    Box(Modifier.width(178.dp).testTag("frame")) {
                        WeaveMarkdown(source)
                    }
                }
            }
        }
        val textNode = nodesWithText { it == spoken }.firstOrNull() ?: error("no paragraph text node; had " + nodesWithText { it.contains("weaveCheck", ignoreCase = true) }.map { it.config.getOrNull(SemanticsProperties.Text)?.map { t -> t.text } })
        val layout = layoutOf(textNode)
        val text = layout.layoutInput.text.text
        val density = textNode.layoutInfo.density.density
        assertTrue("the paragraph wraps onto many lines (lines=" + layout.lineCount + ")", layout.lineCount >= 4)
        val frame = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot
        val bounds = textNode.boundsInRoot
        assertTrue("the text node starts inside the frame (" + bounds.left + " vs " + frame.left + ")", bounds.left >= frame.left - 0.5f)
        assertTrue("the text node ends inside the frame (" + bounds.right + " vs " + frame.right + ")", bounds.right <= frame.right + 0.5f)
        assertTrue("the layout does not ask for more width than the narrow column (" + layout.size.width + "px)", layout.size.width <= 178f * density + 1f)
        val punctuation = ".,;:!?)]}"
        for (line in 0 until layout.lineCount) {
            val start = layout.getLineStart(line)
            val c = text.getOrNull(start) ?: ' '
            assertFalse("line " + line + " starts with punctuation '" + c + "' at " + start + ": " + text.substring(start, layout.getLineEnd(line)), c in punctuation)
            assertFalse("line " + line + " starts with a gap '" + c + "': " + text.substring(start, layout.getLineEnd(line)), c.isWhitespace())
            assertTrue("line " + line + " starts inside the column (left=" + layout.getLineLeft(line) + ")", layout.getLineLeft(line) >= -0.5f)
            assertTrue("line " + line + " ends inside the column (right=" + layout.getLineRight(line) + " of " + layout.size.width + ")", layout.getLineRight(line) <= layout.size.width + 0.5f)
        }
        val map = compose.onNodeWithTag("outer").captureToImage().toPixelMap()
        val margin = 2f * density
        val seen = Array(map.height) { BooleanArray(map.width) }
        var blobs = 0
        var minGroundX = map.width
        var maxGroundX = -1
        val stack = ArrayDeque<Int>()
        for (y in 0 until map.height) for (x in 0 until map.width) {
            if (map[x, y].dist(ground) < 0.015f) {
                if (x < minGroundX) minGroundX = x
                if (x > maxGroundX) maxGroundX = x
                if (!seen[y][x]) {
                    blobs++
                    seen[y][x] = true
                    stack.addLast(y * map.width + x)
                    while (stack.isNotEmpty()) {
                        val at = stack.removeLast()
                        val cx = at % map.width
                        val cy = at / map.width
                        for (dy in -1..1) for (dx in -1..1) {
                            val nx = cx + dx
                            val ny = cy + dy
                            if (nx in 0 until map.width && ny in 0 until map.height && !seen[ny][nx] && map[nx, ny].dist(ground) < 0.015f) {
                                seen[ny][nx] = true
                                stack.addLast(ny * map.width + nx)
                            }
                        }
                    }
                }
            }
        }
        assertTrue("every inline code span draws its ground: " + blobs + " blobs", blobs >= 6)
        assertTrue("an inline ground stays inside the outer bounds (" + minGroundX + ".." + maxGroundX + " of " + map.width + ", margin " + margin + ")", minGroundX >= margin && maxGroundX <= map.width - margin)
        var nonBackgroundLeft = map.width
        var nonBackgroundRight = -1
        for (y in 0 until map.height) for (x in 0 until map.width) {
            val c = map[x, y]
            if (c.dist(background) > 0.02f) {
                if (x < nonBackgroundLeft) nonBackgroundLeft = x
                if (x > nonBackgroundRight) nonBackgroundRight = x
            }
        }
        assertTrue("all drawn pixels stay inside the outer bounds (" + nonBackgroundLeft + ".." + nonBackgroundRight + " in " + map.width + ", margin " + margin + ")", nonBackgroundLeft >= margin && nonBackgroundRight <= map.width - margin)
        compose.assertWeaveA11y()
    }
}

