package com.muthukumar.weave.components

import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import kotlin.math.abs

/**
 * A small pill label: "Pro", "Beta", "Recommended", a count. Tinted by [tone].
 *
 * @param text the label, one or two words.
 * @param modifier applied to the badge.
 * @param tone Neutral (grey), Accent, Warning…; colour changes cross-fade.
 * @param solid true fills with the tone's strong colour (for counts and "New").
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveBadge(
    text: String,
    modifier: Modifier = Modifier,
    @WeaveAnimated tone: WeaveTone = WeaveTone.Neutral,
    solid: Boolean = false,
) {
    val (soft, strong) = toneColors(tone)
    val c = Weave.colors
    val groundTarget = if (solid) (if (tone == WeaveTone.Neutral) c.text else strong) else soft
    val inkTarget = if (solid) c.background else strong
    val ground by snappyColor(groundTarget, "weave-badge-ground")
    val ink by snappyColor(inkTarget, "weave-badge-ink")
    Box(modifier.clip(Weave.shapes.pill).background(ground).padding(horizontal = Weave.space.space2, vertical = Weave.space.space05)) {
        WeaveText(text, style = Weave.type.caption, color = ink, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveBadgePreview() {
    WeavePreview { WeaveBadge("Beta", tone = WeaveTone.Accent) }
}

/**
 * A round avatar: the picture when given, otherwise the person's initials on a solid colour picked from
 * the theme palette by their name (the same name always gets the same colour).
 *
 * @param name the person's or workspace's name; used for the initials and colour.
 * @param modifier applied to the avatar.
 * @param size the diameter.
 * @param picture an optional loaded picture; it fades in over the initials.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = Weave.size.touchMin - Weave.space.space1,
    picture: Painter? = null,
) {
    val c = Weave.colors
    val fill = c.palette.getOrElse(abs(name.hashCode()) % c.palette.size.coerceAtLeast(1)) { c.accent }
    // Whichever of the theme's text and background colours reads better on the fill.
    val ink = if (contrast(c.background, fill) >= contrast(c.text, fill)) c.background else c.text
    val initials = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(modifier.size(size).clip(Weave.shapes.pill).background(fill), contentAlignment = Alignment.Center) {
        WeaveText(initials, style = Weave.type.titleSmall, color = ink)
        WeaveVisible(picture) { WeaveImage(it, contentDescription = name, Modifier.fillMaxSize(), shape = Weave.shapes.pill) }
    }
}

/** WCAG contrast ratio of two opaque colours. */
private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

@Preview
@Composable
private fun WeaveAvatarPreview() {
    WeavePreview { WeaveAvatar("Ada Lovelace") }
}

/**
 * An icon on a soft rounded tile, for leading slots of rows and feature lists.
 *
 * @param icon a role from `Weave.icons`.
 * @param modifier applied to the tile.
 * @param tint the icon colour; the tile is a soft version of it.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveIconTile(
    @WeaveAnimated icon: ImageVector,
    modifier: Modifier = Modifier,
    @WeaveAnimated tint: Color = Weave.colors.accent,
) {
    val ground by snappyColor(tint.copy(alpha = 0.14f), "weave-icontile-ground")
    Box(modifier.size(Weave.space.space10).clip(Weave.shapes.control).background(ground), contentAlignment = Alignment.Center) {
        WeaveIcon(icon, contentDescription = null, tint = tint, size = Weave.size.iconMd)
    }
}

@Preview
@Composable
private fun WeaveIconTilePreview() {
    WeavePreview { WeaveIconTile(Weave.icons.calendar) }
}

/**
 * A short piece of code inside running text: mono type on a quiet ground.
 *
 * @param text the code.
 * @param modifier applied to the chip.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveInlineCode(text: String, modifier: Modifier = Modifier) {
    Box(modifier.clip(Weave.shapes.indicator).background(Weave.colors.surfaceRaised).padding(horizontal = Weave.space.space1)) {
        WeaveText(text, style = Weave.type.mono, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveInlineCodePreview() {
    WeavePreview { WeaveInlineCode("./gradlew weaveCheck") }
}

/**
 * Tappable text in the accent text colour, underlined: "Learn more", "See all", an external link.
 *
 * @param text the link text.
 * @param onClick called on tap (open the URL or screen).
 * @param modifier applied to the link; it keeps the touch target height.
 * @param external true adds a trailing external-link icon.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, external: Boolean = false) {
    Row(
        modifier.weaveTap(onClick, Weave.shapes.indicator, ink = Weave.colors.accentText).padding(horizontal = Weave.space.space1, vertical = Weave.space.space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
    ) {
        WeaveText(text, style = Weave.type.label.copy(textDecoration = TextDecoration.Underline), color = Weave.colors.accentText)
        WeaveVisible(Weave.icons.external.takeIf { external }) { WeaveIcon(it, null, tint = Weave.colors.accentText, size = Weave.size.iconSm) }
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
    Column(modifier.fillMaxWidth().clip(Weave.shapes.container).background(Weave.colors.surfaceRaised)) {
        Row(Modifier.fillMaxWidth().padding(start = Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
            WeaveText(language.orEmpty(), Modifier.weight(1f), style = Weave.type.caption, color = Weave.colors.textSecondary)
            WeaveCopyButton(code)
        }
        WeaveText(
            code,
            Modifier.horizontalScroll(rememberScrollState()).padding(start = Weave.space.space3, end = Weave.space.space3, bottom = Weave.space.space3),
            style = Weave.type.mono,
        )
    }
}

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
    BasicText(
        text,
        Modifier
            .fillMaxWidth()
            .then(if (code) Modifier.clip(Weave.shapes.container).background(Weave.colors.surfaceRaised).padding(Weave.space.space3) else Modifier)
            .padding(start = indent),
        style = (if (code) Weave.type.mono else style).copy(color = Weave.colors.text),
    )
}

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

/**
 * Swipeable cards that snap one at a time; the cards beside the current one shrink and dim. Pair with
 * [WeavePageDots].
 *
 * @param state the pager state (`rememberPagerState { count }`), shared with the dots.
 * @param modifier applied to the carousel.
 * @param page the content of one page.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveCarousel(state: PagerState, modifier: Modifier = Modifier, page: @Composable (Int) -> Unit) {
    val gutter = Weave.space.screenGutter
    HorizontalPager(
        state = state,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = gutter * 2),
        pageSpacing = Weave.space.space3,
        flingBehavior = PagerDefaults.flingBehavior(state, snapAnimationSpec = Weave.motion.gentle()),
    ) { index ->
        Box(
            Modifier.graphicsLayer {
                val offset = abs(state.currentPage - index + state.currentPageOffsetFraction).coerceIn(0f, 1f)
                val scale = 1f - 0.08f * offset
                scaleX = scale
                scaleY = scale
                alpha = 1f - 0.4f * offset
            },
        ) { page(index) }
    }
}

@Preview
@Composable
private fun WeaveCarouselPreview() {
    WeavePreview { WeaveCarousel(rememberPagerState { 3 }) { WeaveCard { WeaveText("Card ${it + 1}") } } }
}

/**
 * Page indicator dots; the current page's dot widens into a pill.
 *
 * @param count the number of pages.
 * @param current the current page.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeavePageDots(count: Int, @WeaveAnimated current: Int, modifier: Modifier = Modifier) {
    val motion = Weave.motion
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
        WeaveForEach((0 until count).toList(), key = { it }) { i ->
            val selected = i == current
            val width by animateDpAsState(if (selected) Weave.space.space5 else Weave.space.space2, motion.gentle(), label = "weave-dot-width")
            val color by snappyColor(if (selected) Weave.colors.text else Weave.colors.border, "weave-dot-color")
            Box(Modifier.height(Weave.space.space2).width(width).clip(Weave.shapes.pill).background(color))
        }
    }
}

@Preview
@Composable
private fun WeavePageDotsPreview() {
    WeavePreview { WeavePageDots(count = 4, current = 1) }
}
