package com.muthukumar.weave.components

import android.content.ClipData
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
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
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
/**
 * A short piece of code inside running text: mono type on a quiet ground.
 *
 * @param text the code.
 * @param modifier applied to the chip.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveInlineCode(text: String, modifier: Modifier = Modifier) {
    WeaveSurface(modifier, shape = Weave.shapes.indicator, ground = Weave.colors.surfaceRaised) {
        WeaveText(text, Modifier.padding(horizontal = Weave.space.space1), style = Weave.type.mono, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveInlineCodePreview() {
    WeavePreview { WeaveInlineCode("./gradlew weaveCheck") }
}

/**
 * Tappable text in the accent text colour, underlined: "Learn more", a web address, an external link. Only for text
 * that opens something to read. An action ("Add", "Save", "See all") is a `WeaveButton(kind = WeaveButtonKind.Text)`.
 *
 * @param text the link text.
 * @param onClick called on tap (open the URL or screen).
 * @param modifier applied to the link; it keeps the touch target height.
 * @param external true adds a trailing external-link icon.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, external: Boolean = false) {
    WeaveSurface(WeaveAction.Click(onClick), WeaveIndication.TonalRipple, modifier, shape = Weave.shapes.indicator, contentColor = Weave.colors.accentText) {
        Row(
            Modifier.padding(horizontal = Weave.space.space1, vertical = Weave.space.space1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveText(text, style = Weave.type.label.copy(textDecoration = TextDecoration.Underline))
            WeaveVisible(Weave.icons.external.takeIf { external }) { WeaveIcon(it, null, size = Weave.size.iconSm) }
        }
    }
}

@Preview
@Composable
private fun WeaveLinkPreview() {
    WeavePreview { WeaveLink("Learn more", onClick = {}, external = true) }
}

/**
 * A block of code: mono type on a raised ground, scrolling sideways for long lines, with the language
 * and a copy button in a header.
 *
 * @param code the code.
 * @param modifier applied to the block.
 * @param language an optional language label ("kotlin").
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveCodeBlock(code: String, modifier: Modifier = Modifier, language: String? = null) {
    WeaveSurface(modifier.fillMaxWidth(), shape = Weave.shapes.container, ground = Weave.colors.surfaceRaised, propagateMinConstraints = true) {
    Column {
        Row(Modifier.fillMaxWidth().padding(start = Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
            WeaveText(language.orEmpty(), Modifier.weight(1f), style = Weave.type.caption, color = Weave.colors.textSecondary)
            CopyAction(code)
        }
        WeaveText(
            code,
            Modifier.horizontalScroll(rememberScrollState()).padding(start = Weave.space.space3, end = Weave.space.space3, bottom = Weave.space.space3),
            style = Weave.type.mono,
        )
    }
    }
}

/** The code block's copy button: copies [code] and shows a check for a moment. */
@Composable
private fun CopyAction(code: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_HOLD_MS)
            copied = false
        }
    }
    WeaveIconButton(
        if (copied) Weave.icons.check else Weave.icons.copy,
        if (copied) "Copied" else "Copy code",
        onClick = {
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Code", code))) }
            haptics.confirm()
            copied = true
        },
        tint = Weave.colors.textSecondary,
        ground = false,
    )
}

/** How long the check stays before the copy icon returns. Not motion: a reading pause. */
private const val COPIED_HOLD_MS = 1_800L

@Preview
@Composable
private fun WeaveCodeBlockPreview() {
    WeavePreview { WeaveCodeBlock("fun main() = println(\"hi\")", language = "kotlin") }
}

/**
 * Light Markdown rendered in the theme's prose style: `#`/`##` headings, paragraphs, `-` and `1.` lists,
 * `**bold**`, `*italic*`, `` `code` ``, `[links](url)` and fenced code blocks. Not a full CommonMark
 * renderer: for chat answers, notes and help text.
 *
 * @param markdown the text.
 * @param modifier applied to the column.
 * @param onLinkClick called with a link's URL when it is tapped.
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
    val text = remember(block, inline) { inline.annotate(block.prefix + block.text, onLinkClick) }
    // Code blocks and text blocks share one view: a code block is mono text on a raised ground.
    val code = block.kind == MarkdownBlocks.Kind.Code
    val indent = if (block.kind == MarkdownBlocks.Kind.Item) Weave.space.space2 else Weave.space.space0
    val body: @Composable () -> Unit = {
        BasicText(
            text,
            Modifier
                .fillMaxWidth()
                .then(if (code) Modifier.padding(Weave.space.space3) else Modifier)
                .padding(start = indent),
            style = (if (code) Weave.type.mono else style).copy(color = Weave.colors.text),
        )
    }
    if (code) {
        WeaveSurface(Modifier.fillMaxWidth(), shape = Weave.shapes.container, ground = Weave.colors.surfaceRaised, propagateMinConstraints = true) { body() }
    } else {
        body()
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
