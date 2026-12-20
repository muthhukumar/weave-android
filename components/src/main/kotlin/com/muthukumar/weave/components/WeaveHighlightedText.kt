package com.muthukumar.weave.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveHidden
import java.text.Normalizer
import kotlin.math.ceil
import kotlin.math.max

/** How [WeaveHighlightedText] marks the words that matched the query. */
public enum class WeaveHighlightLook {
    /** Paints each match on the theme's `highlight` ground with `text` ink. */
    Marker,

    /** Writes each match in `text` ink at the `bodyStrong` weight, leaving the rest in the surrounding colour. */
    WeightAndInk,
}

/**
 * Text with the words that match a search marked on the theme's highlight ground (or with heavier ink, by [look]),
 * so a result shows why it was found. Matches are never underlined. Every word of [query] is matched, ignoring
 * case and accents ("cafe" finds "Café"); regular-expression characters in the query are plain text, so a search
 * for "a.c" never matches "abc".
 *
 * When [maxLines] would cut the first match out of sight, the text starts a few words before it, with a leading "…", so
 * the match is always on screen. A screen reader still reads the whole text, without the "…".
 *
 * @param text the text to show, as written.
 * @param query what the person searched for; words separated by whitespace, each matched on its own. Empty, or only
 *   whitespace, highlights nothing.
 * @param modifier applied to the text layout.
 * @param style a type role from `Weave.type`; by default the style of the surface it sits on.
 * @param color the colour of the words without a highlight; changes cross-fade.
 * @param maxLines lines shown before the text is cut; the first match is kept in view (see above).
 * @param ignoreCase true matches "Today" for "today".
 * @param ignoreAccents true matches "Café" for "cafe", "ﬁ" for "fi" and "İ" for "i".
 * @param look how matches are marked: on the theme's highlight ground ([WeaveHighlightLook.Marker]) or by heavier
 *   primary ink ([WeaveHighlightLook.WeightAndInk]).
 */
@WeaveComponent(WeaveCategory.Text, since = "0.2.0", keywords = ["search", "match", "highlight", "results", "query", "find"])
@WeaveChanged("0.5.0", "Adds a look parameter so matches can be marked by weight and ink as well as the highlight ground.")
@Composable
public fun WeaveHighlightedText(
    text: String,
    query: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.textStyle,
    color: Color = Weave.contentColor,
    maxLines: Int = Int.MAX_VALUE,
    ignoreCase: Boolean = true,
    ignoreAccents: Boolean = true,
    look: WeaveHighlightLook = WeaveHighlightLook.Marker,
) {
    HighlightedText(
        text = text,
        query = query,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        ignoreCase = ignoreCase,
        ignoreAccents = ignoreAccents,
        look = look,
        markedColor = Weave.colors.text,
    )
}

/**
 * The shared drawing behind [WeaveHighlightedText] and the list row's text: the window-keeping cut and the unmarked
 * spoken text stay here, while [markedColor] is the ink of the marked words (the public component uses primary text
 * ink, a list row keeps its own text colour so a disabled or quiet row stays one colour).
 */
@Composable
internal fun HighlightedText(
    text: String,
    query: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.textStyle,
    color: Color = Weave.contentColor,
    maxLines: Int = Int.MAX_VALUE,
    ignoreCase: Boolean = true,
    ignoreAccents: Boolean = true,
    look: WeaveHighlightLook = WeaveHighlightLook.Marker,
    markedColor: Color,
) {
    val ranges = remember(text, query, ignoreCase, ignoreAccents) {
        weaveHighlightRanges(text, query, ignoreCase, ignoreAccents)
    }
    val mark = when (look) {
        WeaveHighlightLook.Marker -> SpanStyle(background = Weave.colors.highlight, color = markedColor)
        WeaveHighlightLook.WeightAndInk -> SpanStyle(color = markedColor, fontWeight = Weave.type.bodyStrong.fontWeight)
    }
    val first = ranges.firstOrNull()
    if (maxLines == Int.MAX_VALUE || first == null) {
        val shown = remember(text, ranges, mark) { highlighted(text, 0, ranges, 0, "", mark) }
        WeaveText(shown, modifier, style = style, color = color, maxLines = maxLines)
        return
    }
    // The cut needs the room the text has, so it is measured here, in composition, once per width: the untrimmed
    // text is never composed, so it can never flash for a frame before the window appears.
    // A reader hears the whole text, never the "…" we put in to cut it: the visible lines are only a view of it.
    val measurer = rememberTextMeasurer()
    val sizes = remember(text, ranges, maxLines, style, measurer, mark) {
        // The mark's weight can change a size; its colours cannot.
        WindowSizes(AnnotatedString(text), style, measurer) { width ->
            measurer.measure(
                windowedText(text, ranges, width, maxLines, style, measurer, mark),
                style,
                overflow = TextOverflow.Ellipsis,
                maxLines = maxLines,
                constraints = Constraints(maxWidth = width),
            ).size.height
        }
    }
    BoxWithConstraints(modifier.semantics { this.text = AnnotatedString(text) }.then(sizes)) {
        val width = constraints.maxWidth
        val shown = remember(text, ranges, width, maxLines, style, mark) {
            windowedText(text, ranges, width, maxLines, style, measurer, mark)
        }
        WeaveText(shown, Modifier.weaveHidden(), style = style, color = color, maxLines = maxLines)
    }
}

/**
 * Answers a parent that asks for the text's size (`height(IntrinsicSize.Min)`) before `BoxWithConstraints` is asked: that
 * one can't answer, and the app would crash.
 */
private class WindowSizes(
    private val text: AnnotatedString,
    private val style: TextStyle,
    private val measurer: TextMeasurer,
    private val heightAt: (width: Int) -> Int,
) : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int = heightAt(width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int = heightAt(width)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        ceil(measurer.measure(text, style).multiParagraph.minIntrinsicWidth).toInt()

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        ceil(measurer.measure(text, style).multiParagraph.maxIntrinsicWidth).toInt()
}

/**
 * The text with [ranges] on the highlight ground, from [from] on, after a [prefix] that is not part of the text (the
 * "… " of a window). Ranges are in [text]'s indexes and are moved by [prefix].length - [from].
 */
private fun highlighted(
    text: String,
    from: Int,
    ranges: List<IntRange>,
    prefixLength: Int,
    prefix: String,
    mark: SpanStyle,
): AnnotatedString = buildAnnotatedString {
    append(prefix)
    append(text, from, text.length)
    val shift = prefixLength - from
    for (range in ranges) {
        val start = max(prefixLength, range.first + shift)
        val end = minOf(prefixLength + text.length - from, range.last + 1 + shift)
        if (end > start) addStyle(mark, start, end)
    }
}

/**
 * The text cut to show [ranges]'s first match inside [maxLines]: a few words before the match, at a word start, with a
 * leading "…". Measured with the real layout, so the cut holds at every font scale and text width.
 */
private fun windowedText(
    text: String,
    ranges: List<IntRange>,
    width: Int,
    maxLines: Int,
    style: TextStyle,
    measurer: TextMeasurer,
    mark: SpanStyle,
): AnnotatedString {
    val first = ranges.first()
    val bounds = Constraints(maxWidth = width)
    val full = highlighted(text, 0, ranges, 0, "", mark)
    val fullLayout = measurer.measure(full, style, overflow = TextOverflow.Ellipsis, maxLines = maxLines, constraints = bounds)
    if (shows(fullLayout, first.first, first.last + 1, maxLines)) return full
    var words = WORDS_BEFORE_MATCH
    while (true) {
        val start = if (words == 0) wordStart(text, first.first) else wordsBefore(text, first.first, words)
        val shown = highlighted(text, start, ranges, ELLIPSIS.length, ELLIPSIS, mark)
        val layout = measurer.measure(shown, style, overflow = TextOverflow.Ellipsis, maxLines = maxLines, constraints = bounds)
        val shift = ELLIPSIS.length - start
        if (start == wordStart(text, first.first) || shows(layout, first.first + shift, first.last + 1 + shift, maxLines)) return shown
        words--
    }
}

/**
 * True when the whole of the match from [start] to [end] is on screen within [maxLines]. A cut line ends in an
 * ellipsis, and an offset past that end is reported as the last line's, so the line number alone proves nothing: the
 * visible end of the text is what is compared.
 */
private fun shows(layout: TextLayoutResult, start: Int, end: Int, maxLines: Int): Boolean {
    val last = minOf(maxLines, layout.lineCount) - 1
    if (last < 0) return false
    if (!layout.isLineEllipsized(last)) return true
    return end <= layout.getLineEnd(last, visibleEnd = true)
}

/** Where the word that holds [index] starts. */
private fun wordStart(text: String, index: Int): Int {
    var i = index
    while (i > 0 && !text[i - 1].isWhitespace() && i > index - MAX_WORD) i--
    return i
}

/** The start of the window that leaves [words] whole words before [index], or the start of its own word. */
private fun wordsBefore(text: String, index: Int, words: Int): Int {
    var i = index
    var left = words
    while (left > 0 && i > 0) {
        while (i > 0 && text[i - 1].isWhitespace()) i--
        while (i > 0 && !text[i - 1].isWhitespace()) i--
        left--
    }
    while (i < index && text[i].isWhitespace()) i++
    return i
}

/**
 * The ranges of [text] that match one of [query]'s words: in [text]'s own indexes, whole character clusters, sorted
 * and merged. Pure, so every awkward script can be tested without a screen.
 *
 * Matching folds away accents and case first (NFKD, combining marks dropped, one folded character remembering the
 * original character it came from), because removing an accent changes the length of the string — "Café" is "cafe" in
 * one place and five characters in another.
 */
internal fun weaveHighlightRanges(
    text: String,
    query: String,
    ignoreCase: Boolean = true,
    ignoreAccents: Boolean = true,
): List<IntRange> {
    if (text.isEmpty() || query.isBlank()) return emptyList()
    val folded = Folded(text, ignoreCase, ignoreAccents)
    if (folded.text.isEmpty()) return emptyList()
    val found = mutableListOf<IntRange>()
    for (term in query.split(WHITESPACE)) {
        if (term.isEmpty()) continue
        val needle = Folded(term, ignoreCase, ignoreAccents).text
        if (needle.isEmpty()) continue
        var from = 0
        while (from + needle.length <= folded.text.length) {
            val at = folded.text.indexOf(needle, from)
            if (at < 0) break
            val start = folded.originalStart(at)
            val end = folded.originalEnd(at + needle.length)
            if (end > start) found += clusterRange(text, start, end)
            from = at + needle.length
        }
    }
    return merged(found)
}

/** A string with its accents and case folded away, each folded character remembering where it came from. */
private class Folded(source: String, ignoreCase: Boolean, ignoreAccents: Boolean) {
    val text: String
    private val starts: IntArray
    private val ends: IntArray

    init {
        val out = StringBuilder(source.length)
        val from = ArrayList<Int>(source.length)
        val to = ArrayList<Int>(source.length)
        for (i in source.indices) {
            val chunk = if (ignoreAccents) Normalizer.normalize(source.substring(i, i + 1), Normalizer.Form.NFKD) else source.substring(i, i + 1)
            for (c in chunk) {
                if (ignoreAccents && isAccent(c)) continue
                out.append(if (ignoreCase) Character.toLowerCase(c) else c)
                from.add(i)
                to.add(i + 1)
            }
        }
        text = out.toString()
        starts = from.toIntArray()
        ends = to.toIntArray()
    }

    /** The index in the original string of the character at folded offset [at]. */
    fun originalStart(at: Int): Int = starts[at]

    /** The end in the original string of the characters up to folded offset [exclusive]. */
    fun originalEnd(exclusive: Int): Int = ends[exclusive - 1]
}

/**
 * A mark people leave out when they search: the accents of Latin, Greek and Cyrillic, and Hebrew and Arabic points. The
 * vowel signs of Tamil, Hindi and their neighbours are marks to Unicode too, but they are letters: without them "பால்"
 * (milk) and "பல்" (tooth) would be the same word.
 */
private fun isAccent(c: Char): Boolean = Character.getType(c) == Character.NON_SPACING_MARK.toInt() &&
    (c in '\u0300'..'\u036F' || c in '\u0483'..'\u0487' || c in '\u0591'..'\u05C7' || c in '\u0610'..'\u06ED' ||
        c in '\u1AB0'..'\u1AFF' || c in '\u1DC0'..'\u1DFF')

/**
 * A match, grown to whole character clusters so a vowel sign or a combining mark is never left outside it: an index
 * that sits on a mark, a joiner or the second half of an emoji belongs to the character before it.
 */
private fun clusterRange(text: String, start: Int, end: Int): IntRange {
    var first = start
    var last = end
    while (first > 0 && attachesToPrevious(text, first)) first--
    while (last < text.length && attachesToPrevious(text, last)) last++
    return first until last
}

private fun attachesToPrevious(text: String, index: Int): Boolean {
    if (index <= 0 || index >= text.length) return false
    val c = text[index]
    return continuesCluster(c) || Character.isLowSurrogate(c)
}

private fun continuesCluster(c: Char): Boolean = when (Character.getType(c)) {
    Character.NON_SPACING_MARK.toInt(), Character.COMBINING_SPACING_MARK.toInt(), Character.ENCLOSING_MARK.toInt() -> true
    else -> c == '\u200D' || (c in '\uFE00'..'\uFE0F')
}

/** Overlapping matches of different words become one range; a range that only touches another stays two. */
private fun merged(ranges: List<IntRange>): List<IntRange> {
    if (ranges.size <= 1) return ranges
    val out = mutableListOf<IntRange>()
    for (range in ranges.sortedWith(compareBy({ it.first }, { it.last }))) {
        val last = out.lastOrNull()
        if (last != null && range.first <= last.last) out[out.lastIndex] = last.first..max(last.last, range.last) else out += range
    }
    return out
}

/** The "…" that says the text does not start here; a following space keeps it off the first word. */
private const val ELLIPSIS: String = "\u2026 "

/** How many whole words before a match the window tries to keep, at most. */
private const val WORDS_BEFORE_MATCH: Int = 3

/** How far back a window may start inside a single very long word, in characters. */
private const val MAX_WORD: Int = 24

private val WHITESPACE = Regex("\\s+")

@Preview
@Composable
private fun WeaveHighlightedTextPreview() {
    WeavePreview {
        WeaveHighlightedText("Café on the corner, open until late", query = "cafe")
    }
}
