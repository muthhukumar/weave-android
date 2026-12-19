package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveA11yActions
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveHidden
import kotlin.math.ceil
import kotlin.math.max

/**
 * Light Markdown rendered in the theme's prose style: `#`/`##` headings, paragraphs, `-` and `1.` lists
 * (with one nested level), `**bold**`, `*italic*`, ```code```, `[links](url)` and fenced code blocks rendered
 * with [WeaveCodeBlock] and the fence's language. Inline code uses the inline code roles on a rounded ground with a
 * little side space, also where it wraps. Lists use a measured marker column with a hanging indent and end-aligned
 * numbers. Headings are headings for screen readers; links are underlined in the accent colour and show the
 * highlight ground while hovered, focused or pressed. Not a full CommonMark renderer: for chat answers, notes and
 * help text.
 *
 * @param markdown the text.
 * @param modifier applied to the column.
 * @param onLinkClick called with a link's URL when it is tapped, or opened from a screen reader's actions.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@WeaveChanged(
    "0.5.0",
    "Marker column with hanging indent and one nested level; tighter list rhythm and heading spacing; rounded inline " +
        "code on codeInline/codeInlineGround; fenced code uses WeaveCodeBlock with its language; headings marked, " +
        "links have pressed/focused styles; precompiled list regex",
)
@Composable
public fun WeaveMarkdown(markdown: String, modifier: Modifier = Modifier, onLinkClick: (String) -> Unit = {}) {
    val blocks = remember(markdown) { MarkdownBlocks.parse(markdown) }
    val inline = InlineStyles(
        codeInk = Weave.colors.codeInline,
        codeGround = Weave.colors.codeInlineGround,
        link = Weave.colors.accentText,
        highlight = Weave.colors.highlight,
        mono = Weave.type.mono.fontFamily,
        monoWeight = Weave.type.mono.fontWeight,
        whitespaceGap = Weave.space.space05,
        punctGap = Weave.space.space1 + Weave.space.space05 / 2,
    )
    val markerStyle = Weave.type.prose
    val markerColor = Weave.colors.textSecondary
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val zeroWidth = Weave.space.space0
    val listGap = Weave.space.space2
    val markerWidths = remember(blocks, markerStyle, density) {
        val widest = HashMap<Int, Float>()
        for (block in blocks) {
            if (block.kind != MarkdownBlocks.Kind.Item) continue
            val key = block.list * 2 + block.level
            val px = measurer.measure(text = block.marker, style = markerStyle, softWrap = false, maxLines = 1).size.width.toFloat()
            if (px > (widest[key] ?: 0f)) widest[key] = px
        }
        val out = HashMap<Int, Dp>(widest.size)
        for ((key, px) in widest) out[key] = with(density) { ceil(px.toDouble()).toFloat().toDp() }
        out
    }
    val zeroSpace = Weave.space.space0
    Column(modifier) {
        WeaveForEach(blocks.withIndex().toList(), key = { it.index }) { (index, block) ->
            val prev = if (index > 0) blocks[index - 1] else null
            val top = when {
                prev == null -> Weave.space.space0
                block.kind.isHeading() -> Weave.space.space5
                prev.kind.isHeading() -> Weave.space.space2
                block.kind == MarkdownBlocks.Kind.Item && prev.kind == MarkdownBlocks.Kind.Item -> Weave.space.space2
                else -> Weave.space.space3
            }
            val spaced = if (top != zeroSpace) Modifier.padding(top = top) else Modifier
            when (block.kind) {
                MarkdownBlocks.Kind.Code -> Box(spaced.fillMaxWidth()) {
                    WeaveCodeBlock(block.text, Modifier.fillMaxWidth(), language = block.language)
                }
                MarkdownBlocks.Kind.Item -> MarkdownListItem(
                    block = block,
                    markerWidth = markerWidths[block.list * 2 + block.level] ?: zeroWidth,
                    nestedStart = if (block.level > 0) (markerWidths[block.list * 2] ?: zeroWidth) + listGap else zeroWidth,
                    markerStyle = markerStyle,
                    markerColor = markerColor,
                    inline = inline,
                    onLinkClick = onLinkClick,
                    modifier = Modifier.fillMaxWidth().then(spaced),
                )
                else -> Box(spaced.fillMaxWidth()) {
                    MarkdownBlockView(block, inline, onLinkClick, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun MarkdownListItem(
    block: MarkdownBlocks.Block,
    markerWidth: Dp,
    nestedStart: Dp,
    markerStyle: TextStyle,
    markerColor: Color,
    inline: InlineStyles,
    onLinkClick: (String) -> Unit,
    modifier: Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.Top) {
        if (block.level > 0) Spacer(Modifier.width(nestedStart))
        Box(Modifier.width(markerWidth), contentAlignment = Alignment.TopEnd) {
            BasicText(
                block.marker,
                Modifier.weaveHidden(),
                style = markerStyle.copy(color = markerColor, textAlign = TextAlign.End),
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(Weave.space.space2))
        Box(Modifier.weight(1f)) {
            MarkdownBlockView(block, inline, onLinkClick, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MarkdownBlockView(
    block: MarkdownBlocks.Block,
    inline: InlineStyles,
    onLinkClick: (String) -> Unit,
    modifier: Modifier,
) {
    val style = when (block.kind) {
        MarkdownBlocks.Kind.H1 -> Weave.type.headline
        MarkdownBlocks.Kind.H2 -> Weave.type.title
        MarkdownBlocks.Kind.H3 -> Weave.type.titleSmall
        else -> Weave.type.prose
    }
    val heading = block.kind.isHeading()
    val callback = rememberUpdatedState(onLinkClick)
    val styled = remember(block, inline) {
        inline.annotate(block.text) { url -> callback.value(url) }
    }
    // As in WeaveLinkifiedText: a link inside a paragraph is too small to be a control of its own, so a screen reader
    // gets the whole text once and one action per link.
    val links = remember(styled) {
        styled.annotated.getLinkAnnotations(0, styled.annotated.length).mapNotNull { range ->
            (range.item as? LinkAnnotation.Clickable)?.let { link ->
                val written = styled.annotated.text.substring(range.start, range.end)
                WeaveA11yAction("Open link " + written) { callback.value(link.tag) }
            }
        }
    }
    if (links.isEmpty()) {
        CodeTextBlock(styled, style, modifier, heading)
    } else {
        Box(
            modifier
                .semantics { this.text = AnnotatedString(styled.annotated.text) }
                .weaveA11yActions(links)
                .then(if (heading) Modifier.weaveHeading() else Modifier),
        ) {
            CodeTextBlock(styled, style, Modifier.fillMaxWidth().weaveHidden(), heading = false)
        }
    }
}

@Composable
private fun CodeTextBlock(text: StyledText, style: TextStyle, modifier: Modifier, heading: Boolean) {
    val layout = remember { androidx.compose.runtime.mutableStateOf<TextLayoutResult?>(null) }
    val codeGround = Weave.colors.codeInlineGround
    val indicator = Weave.shapes.indicator
    val padX = inlineCodeSide()
    val padY = Weave.space.space05
    val ink = Weave.colors.text
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val inlineContent = remember(text.gaps, style, ink, density) {
        val textStyle = style.copy(color = ink)
        val lineHeight = if (style.lineHeight.isSp) style.lineHeight else {
            val unit = if (style.fontSize.isSp) style.fontSize else return@remember emptyMap()
            with(density) { unit.toDp().toSp() }
        }
        text.gaps.associate { gap ->
            val widthPx = measurer.measure(text = gap.char.toString(), style = textStyle).size.width.toFloat()
            val width = with(density) { (widthPx.toDp() + gap.extra).toSp() }
            gap.id to InlineTextContent(
                Placeholder(width = width, height = lineHeight, placeholderVerticalAlign = PlaceholderVerticalAlign.Center),
            ) { alt ->
                if (!gap.char.isWhitespace()) {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = if (gap.alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
                    ) {
                        WeaveText(alt, Modifier.weaveHidden(), style = textStyle, color = ink, maxLines = 1)
                    }
                }
            }
        }
    }
    val drawModifier = modifier
        .then(if (heading) Modifier.weaveHeading() else Modifier)
        .drawWithCache {
            val result = layout.value
            if (result == null || text.codeRanges.isEmpty()) return@drawWithCache onDrawBehind {}
            val rects = inlineCodeRects(result, text.codeRanges, padX.toPx(), padY.toPx(), size.height)
            if (rects.isEmpty()) return@drawWithCache onDrawBehind {}
            val radius = indicator.topStart.toPx(Size(size.width, size.height), this)
            onDrawBehind {
                var i = 0
                while (i + 3 < rects.size) {
                    val left = rects[i]
                    val top = rects[i + 1]
                    val right = rects[i + 2]
                    val bottom = rects[i + 3]
                    if (right > left && bottom > top) {
                        drawRoundRect(
                            codeGround,
                            Offset(left, top),
                            Size(right - left, bottom - top),
                            CornerRadius(radius, radius),
                        )
                    }
                    i += 4
                }
            }
        }
    BasicText(
        text = text.annotated,
        modifier = drawModifier,
        style = style.copy(color = ink),
        onTextLayout = { next -> if (layout.value !== next) layout.value = next },
        inlineContent = inlineContent,
    )
}

/** The rounded background boxes of inline code spans, four floats per line segment. */
private fun inlineCodeRects(
    layout: TextLayoutResult,
    ranges: List<IntRange>,
    padX: Float,
    padY: Float,
    height: Float,
): FloatArray {
    val out = ArrayList<Float>(ranges.size * 4)
    val textLength = layout.layoutInput.text.length
    if (textLength == 0) return FloatArray(0)
    for (range in ranges) {
        val start = range.first.coerceIn(0, textLength)
        val endExclusive = (range.last + 1).coerceIn(start, textLength)
        if (endExclusive <= start) continue
        val firstLine = layout.getLineForOffset(start)
        val lastLine = layout.getLineForOffset(endExclusive - 1)
        for (line in firstLine..lastLine) {
            val lineStart = layout.getLineStart(line)
            val lineEnd = layout.getLineEnd(line)
            val segStart = max(start, lineStart)
            val segEnd = minOf(endExclusive, lineEnd)
            if (segEnd <= segStart) continue
            val ink = layout.getPathForRange(segStart, segEnd).getBounds()
            val leftInk: Float
            val rightInk: Float
            if (ink.width > 0f) {
                leftInk = ink.left
                rightInk = ink.right
            } else {
                val firstBox = layout.getBoundingBox(segStart)
                val lastBox = layout.getBoundingBox((segEnd - 1).coerceAtLeast(segStart))
                leftInk = minOf(firstBox.left, lastBox.left)
                rightInk = maxOf(firstBox.right, lastBox.right)
            }
            val left = leftInk - padX
            val right = rightInk + padX
            val top = (layout.getLineTop(line) + padY).coerceAtLeast(0f)
            val bottom = (layout.getLineBottom(line) - padY).coerceAtMost(height)
            if (right > left && bottom > top) {
                out += left
                out += top
                out += right
                out += bottom
            }
        }
    }
    return out.toFloatArray()
}

@Immutable
private data class InlineGap(val id: String, val index: Int, val char: Char, val alignEnd: Boolean, val extra: Dp)

@Immutable
private data class StyledText(val annotated: AnnotatedString, val codeRanges: List<IntRange>, val gaps: List<InlineGap>)

@Immutable
private class InlineStyles(
    val codeInk: Color,
    val codeGround: Color,
    val link: Color,
    val highlight: Color,
    val mono: FontFamily?,
    val monoWeight: FontWeight?,
    val whitespaceGap: Dp,
    val punctGap: Dp,
) {
    fun annotate(source: String, onLinkClick: (String) -> Unit): StyledText {
        val ranges = mutableListOf<IntRange>()
        val base = buildAnnotatedString {
            var at = 0
            for (m in INLINE_TOKEN.findAll(source)) {
                append(source.substring(at, m.range.first))
                val (bold, italic, code, linkText, url) = m.destructured
                when {
                    bold.isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(bold) }
                    italic.isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(italic) }
                    code.isNotEmpty() -> {
                        val start = length
                        withStyle(
                            SpanStyle(
                                color = codeInk,
                                fontFamily = mono,
                                fontWeight = monoWeight,
                            ),
                        ) { append(code) }
                        ranges += start until length
                    }
                    else -> withLink(
                        LinkAnnotation.Clickable(
                            url,
                            TextLinkStyles(
                                style = SpanStyle(color = link, textDecoration = TextDecoration.Underline),
                                focusedStyle = SpanStyle(background = highlight),
                                hoveredStyle = SpanStyle(background = highlight),
                                pressedStyle = SpanStyle(background = highlight),
                            ),
                        ) { onLinkClick(url) },
                    ) { append(linkText) }
                }
                at = m.range.last + 1
            }
            append(source.substring(at))
        }
        val text = base.text
        val gaps = mutableListOf<InlineGap>()
        val gapAt = HashMap<Int, Int>()
        fun addGap(index: Int, char: Char, alignEnd: Boolean) {
            if (gapAt.containsKey(index)) return
            val id = "inline-gap-" + index
            gapAt[index] = gaps.size
            gaps += InlineGap(id, index, char, alignEnd, if (char.isWhitespace()) whitespaceGap else punctGap)
        }
        fun isGapNeighbor(c: Char): Boolean = c.isWhitespace() || !c.isLetterOrDigit()
        for (range in ranges) {
            val start = range.first
            val end = range.last
            if (start > 0 && isGapNeighbor(text[start - 1])) addGap(start - 1, text[start - 1], alignEnd = false)
            if (end + 1 < text.length && isGapNeighbor(text[end + 1])) addGap(end + 1, text[end + 1], alignEnd = true)
        }
        val annotated = buildAnnotatedString {
            append(base)
            for (gap in gaps) addStringAnnotation("androidx.compose.foundation.text.inlineContent", gap.id, gap.index, gap.index + 1)
        }
        return StyledText(annotated, ranges, gaps)
    }

    override fun equals(other: Any?): Boolean = other is InlineStyles &&
        other.codeInk == codeInk && other.codeGround == codeGround && other.link == link &&
        other.highlight == highlight && other.mono == mono && other.monoWeight == monoWeight &&
        other.whitespaceGap == whitespaceGap && other.punctGap == punctGap

    override fun hashCode(): Int {
        var result = codeInk.hashCode()
        result = 31 * result + codeGround.hashCode()
        result = 31 * result + link.hashCode()
        result = 31 * result + highlight.hashCode()
        result = 31 * result + (mono?.hashCode() ?: 0)
        result = 31 * result + (monoWeight?.hashCode() ?: 0)
        result = 31 * result + whitespaceGap.hashCode()
        result = 31 * result + punctGap.hashCode()
        return result
    }
}

@Composable
@ReadOnlyComposable
private fun inlineCodeSide(): Dp = Weave.space.space05 + Weave.space.space05 / 2

private val INLINE_TOKEN = Regex("""\*\*(.+?)\*\*|\*(.+?)\*|`(.+?)`|\[(.+?)]\((.+?)\)""")

/** Splits Markdown into blocks. Internal so the parser can be unit-tested. */
internal object MarkdownBlocks {
    enum class Kind { H1, H2, H3, Paragraph, Item, Code }

    /**
     * One block. List items carry their [marker] ("•", "1."), whether it is [ordered] and their [level] (0 or 1);
     * a fenced code block carries the fence's [language].
     */
    data class Block(
        val kind: Kind,
        val text: String,
        val marker: String = "",
        val ordered: Boolean = false,
        val level: Int = 0,
        val language: String? = null,
        val list: Int = 0,
    )

    private val ORDERED_ITEM = Regex("""^(\d+)\.\s+(.*)$""")
    private const val NESTED_INDENT = 2

    private fun indentOf(line: String): Int {
        var indent = 0
        for (c in line) {
            when (c) {
                ' ' -> indent++
                '\t' -> indent += NESTED_INDENT
                else -> return indent
            }
        }
        return indent
    }

    fun parse(md: String): List<Block> {
        val out = mutableListOf<Block>()
        val para = StringBuilder()
        fun flush() {
            if (para.isNotBlank()) out += Block(Kind.Paragraph, para.toString().trim())
            para.clear()
        }
        val lines = md.lines()
        var i = 0
        var listRun = 0
        var inList = false
        while (i < lines.size) {
            val raw = lines[i]
            val trimmed = raw.trim()
            val content = raw.trimStart()
            val indent = indentOf(raw)
            val ordered = ORDERED_ITEM.matchEntire(content)
            when {
                trimmed.startsWith("```") -> {
                    flush()
                    inList = false
                    val language = trimmed.removePrefix("```").trim().substringBefore(' ').takeIf { it.isNotEmpty() }
                    val code = StringBuilder()
                    i++
                    while (i < lines.size && !lines[i].trim().startsWith("```")) {
                        code.appendLine(lines[i])
                        i++
                    }
                    out += Block(Kind.Code, code.toString().trimEnd(), language = language)
                }
                content.startsWith("### ") -> {
                    flush()
                    inList = false
                    out += Block(Kind.H3, content.removePrefix("### ").trim())
                }
                content.startsWith("## ") -> {
                    flush()
                    inList = false
                    out += Block(Kind.H2, content.removePrefix("## ").trim())
                }
                content.startsWith("# ") -> {
                    flush()
                    inList = false
                    out += Block(Kind.H1, content.removePrefix("# ").trim())
                }
                content.startsWith("- ") || content.startsWith("* ") -> {
                    flush()
                    if (!inList) {
                        listRun++
                        inList = true
                    }
                    val level = if (indent >= NESTED_INDENT) 1 else 0
                    out += Block(
                        Kind.Item,
                        content.drop(2).trim(),
                        marker = if (level == 0) "•" else "◦",
                        level = level,
                        list = listRun,
                    )
                }
                ordered != null -> {
                    flush()
                    if (!inList) {
                        listRun++
                        inList = true
                    }
                    val level = if (indent >= NESTED_INDENT) 1 else 0
                    out += Block(
                        Kind.Item,
                        ordered.groupValues[2].trim(),
                        marker = ordered.groupValues[1] + ".",
                        ordered = true,
                        level = level,
                        list = listRun,
                    )
                }
                trimmed.isEmpty() -> {
                    flush()
                    inList = false
                }
                else -> {
                    inList = false
                    para.append(content.trim()).append(' ')
                }
            }
            i++
        }
        flush()
        return out
    }
}

private fun MarkdownBlocks.Kind.isHeading(): Boolean =
    this == MarkdownBlocks.Kind.H1 || this == MarkdownBlocks.Kind.H2 || this == MarkdownBlocks.Kind.H3

@Preview
@Composable
private fun WeaveMarkdownPreview() {
    WeavePreview { WeaveMarkdown("## Plan\nShip **wave 1** with `weaveCheck` green.\n- icons\n- buttons") }
}
