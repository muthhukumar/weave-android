package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveA11yActions
import com.muthukumar.weave.weaveHidden

/**
 * Light Markdown rendered in the theme's prose style: `#`/`##` headings, paragraphs, `-` and `1.` lists,
 * `**bold**`, `*italic*`, `` `code` ``, `[links](url)` and fenced code blocks. Not a full CommonMark
 * renderer: for chat answers, notes and help text.
 *
 * @param markdown the text.
 * @param modifier applied to the column.
 * @param onLinkClick called with a link's URL when it is tapped, or opened from a screen reader's actions.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveMarkdown(markdown: String, modifier: Modifier = Modifier, onLinkClick: (String) -> Unit = {}) {
    val blocks = remember(markdown) { MarkdownBlocks.parse(markdown) }
    val inline = InlineStyles(Weave.colors.surfaceRaised, Weave.colors.accentText, Weave.type.mono.fontFamily)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
        WeaveForEach(blocks.withIndex().toList(), key = { it.index }) { (_, block) ->
            MarkdownBlockView(block, inline, onLinkClick)
        }
    }
}

@Composable
private fun MarkdownBlockView(block: MarkdownBlocks.Block, inline: InlineStyles, onLinkClick: (String) -> Unit) {
    val style = when (block.kind) {
        MarkdownBlocks.Kind.H1 -> Weave.type.headline
        MarkdownBlocks.Kind.H2 -> Weave.type.title
        MarkdownBlocks.Kind.H3 -> Weave.type.titleSmall
        else -> Weave.type.prose
    }
    // The app's callback changes on every recomposition of its owner; the text does not need rebuilding for it.
    val callback = rememberUpdatedState(onLinkClick)
    val text = remember(block, inline) { inline.annotate(block.prefix + block.text) { callback.value(it) } }
    // As in WeaveLinkifiedText: a link inside a paragraph is too small to be a control of its own, so a screen reader
    // gets the whole text once and one action per link.
    val links = remember(text) {
        text.getLinkAnnotations(0, text.length).mapNotNull { range ->
            (range.item as? LinkAnnotation.Clickable)?.let { link ->
                WeaveA11yAction("Open link ${text.text.substring(range.start, range.end)}") { callback.value(link.tag) }
            }
        }
    }
    // Code blocks and text blocks share one view: a code block is mono text on a raised ground.
    val code = block.kind == MarkdownBlocks.Kind.Code
    val indent = if (block.kind == MarkdownBlocks.Kind.Item) Weave.space.space2 else Weave.space.space0
    val body: @Composable () -> Unit = {
        BasicText(
            text,
            Modifier
                .weaveHidden(links.isNotEmpty())
                .fillMaxWidth()
                .then(if (code) Modifier.padding(Weave.space.space3) else Modifier)
                .padding(start = indent),
            style = (if (code) Weave.type.mono else style).copy(color = Weave.colors.text),
        )
    }
    val spoken: @Composable () -> Unit = {
        if (links.isEmpty()) body() else Box(Modifier.semantics { this.text = AnnotatedString(text.text) }.weaveA11yActions(links)) { body() }
    }
    if (code) {
        WeaveSurface(Modifier.fillMaxWidth(), shape = Weave.shapes.container, ground = Weave.colors.surfaceRaised, lift = WeaveLift.Raised, propagateMinConstraints = true) { spoken() }
    } else {
        spoken()
    }
}

@Immutable
private class InlineStyles(val codeGround: Color, val link: Color, val mono: androidx.compose.ui.text.font.FontFamily?) {
    private val token = Regex("""\*\*(.+?)\*\*|\*(.+?)\*|`(.+?)`|\[(.+?)]\((.+?)\)""")

    fun annotate(source: String, onLinkClick: (String) -> Unit): AnnotatedString = buildAnnotatedString {
        var at = 0
        for (m in token.findAll(source)) {
            append(source.substring(at, m.range.first))
            val (bold, italic, code, linkText, url) = m.destructured
            when {
                bold.isNotEmpty() -> withStyle(SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) { append(bold) }
                italic.isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(italic) }
                code.isNotEmpty() -> withStyle(SpanStyle(fontFamily = mono, background = codeGround)) { append(code) }
                else -> withLink(
                    LinkAnnotation.Clickable(url, TextLinkStyles(SpanStyle(color = link, textDecoration = TextDecoration.Underline))) { onLinkClick(url) },
                ) { append(linkText) }
            }
            at = m.range.last + 1
        }
        append(source.substring(at))
    }

    override fun equals(other: Any?): Boolean = other is InlineStyles && other.codeGround == codeGround && other.link == link && other.mono == mono
    override fun hashCode(): Int = codeGround.hashCode() * 31 + link.hashCode()
}

/** Splits Markdown into blocks. Internal so the parser can be unit-tested. */
internal object MarkdownBlocks {
    enum class Kind { H1, H2, H3, Paragraph, Item, Code }

    data class Block(val kind: Kind, val text: String, val prefix: String = "")

    fun parse(md: String): List<Block> {
        val out = mutableListOf<Block>()
        val para = StringBuilder()
        fun flush() {
            if (para.isNotBlank()) out += Block(Kind.Paragraph, para.toString().trim())
            para.clear()
        }
        val lines = md.lines()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val t = line.trim()
            when {
                t.startsWith("```") -> {
                    flush()
                    val code = StringBuilder()
                    i++
                    while (i < lines.size && !lines[i].trim().startsWith("```")) code.appendLine(lines[i++])
                    out += Block(Kind.Code, code.toString().trimEnd())
                }
                t.startsWith("### ") -> { flush(); out += Block(Kind.H3, t.removePrefix("### ")) }
                t.startsWith("## ") -> { flush(); out += Block(Kind.H2, t.removePrefix("## ")) }
                t.startsWith("# ") -> { flush(); out += Block(Kind.H1, t.removePrefix("# ")) }
                t.startsWith("- ") || t.startsWith("* ") -> { flush(); out += Block(Kind.Item, t.drop(2), "•  ") }
                Regex("""^\d+\.\s""").containsMatchIn(t) -> {
                    flush()
                    val n = t.substringBefore('.')
                    out += Block(Kind.Item, t.substringAfter(". "), "$n.  ")
                }
                t.isEmpty() -> flush()
                else -> para.append(t).append(' ')
            }
            i++
        }
        flush()
        return out
    }
}

@Preview
@Composable
private fun WeaveMarkdownPreview() {
    WeavePreview { WeaveMarkdown("## Plan\nShip **wave 1** with `weaveCheck` green.\n- icons\n- buttons") }
}
