package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveA11yActions
import com.muthukumar.weave.weaveHidden
import java.util.Locale

/** What a run inside a [WeaveLinkifiedText] is: the five things people write in a message that lead somewhere. */
public enum class WeaveLinkKind {
    /** A web address with a scheme, or a bare domain with a known ending ("example.com"). */
    Url,

    /** An email address ("support@example.com"). */
    Email,

    /** A telephone number with at least seven digits ("+91 98765 43210"). */
    Phone,

    /** An @name. */
    Mention,

    /** A #topic. */
    Hashtag,
}

/**
 * What a link in [WeaveLinkifiedText] is, as the app needs it: [value] is the URL with its scheme ("https://" added to
 * a bare domain), the email without "mailto:", the phone as digits with a leading "+", and a mention or hashtag
 * without its sign.
 *
 * @param kind what was found.
 * @param value the text to use: a URL, an address, a number, a name or a topic.
 */
@Immutable
public data class WeaveTextLink(public val kind: WeaveLinkKind, public val value: String)

/**
 * Text with the links inside it tappable: web addresses, emails, phone numbers, @mentions and #hashtags, drawn in the
 * accent colour and underlined as [WeaveLink] and Markdown links are. Use it for anything a person wrote — a message, a
 * post, a note, a comment. It opens nothing by itself: a tap calls [onLink] with what was found, and the app decides (a
 * browser, a mail composer, the dialer, a profile, a topic).
 *
 * A tap beside a link is not taken, so a row underneath still opens. The keyboard lands on each link and Enter opens
 * it; a pointer shows the link it is over. A screen reader reads the text once and offers each link as an action of
 * it, because a link inside a paragraph is a few characters tall and never a control to aim at.
 *
 * @param text the text as written.
 * @param modifier applied to the text layout.
 * @param style a type role from `Weave.type`; by default the style of the surface it sits on.
 * @param onLink called with the link that was tapped, on the keyboard's Enter or from a screen reader.
 * @param detect which kinds to find; all five by default. An app that has no dialer passes the rest.
 * @param maxLines lines shown before the text is cut with an ellipsis.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.2.0", keywords = ["link", "url", "email", "phone", "mention", "hashtag", "post", "message"])
@Composable
public fun WeaveLinkifiedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.textStyle,
    onLink: (WeaveTextLink) -> Unit,
    detect: Set<WeaveLinkKind> = WeaveLinkKind.entries.toSet(),
    maxLines: Int = Int.MAX_VALUE,
) {
    val links = remember(text, detect) { weaveTextLinks(text, detect) }
    // The app's callback changes on every recomposition of its owner; the styled text does not need rebuilding for it.
    val callback = rememberUpdatedState(onLink)
    if (links.isEmpty()) {
        WeaveText(text, modifier, style = style, maxLines = maxLines)
        return
    }
    val accent = Weave.colors.accentText
    val focus = Weave.colors.highlight
    val styled = remember(text, links, accent, focus) {
        buildAnnotatedString {
            append(text)
            for (found in links) {
                // Every kind is underlined, as WeaveLink and WeaveMarkdown draw a link: two of the themes' accent text
                // is the body ink, and a link nobody can see is not a link.
                val styles = TextLinkStyles(
                    style = SpanStyle(
                        color = accent,
                        textDecoration = TextDecoration.Underline,
                    ),
                    focusedStyle = SpanStyle(background = focus),
                    hoveredStyle = SpanStyle(background = focus),
                )
                addLink(
                    LinkAnnotation.Clickable(tag = found.link.value, styles = styles) { callback.value(found.link) },
                    found.range.first,
                    found.range.last + 1,
                )
            }
        }
    }
    val actions = remember(links, text) {
        links.map { found -> WeaveA11yAction(actionLabel(found.link, text.substring(found.range.first, found.range.last + 1))) { callback.value(found.link) } }
    }
    // The links are drawn and tapped where they are, and each is reachable with the keyboard (focus lands on it,
    // Enter opens it). A screen reader gets one node with the whole text and one action per link, because a link
    // inside a paragraph is a few characters tall: as a control of its own it would be a target that no finger and no
    // 48dp rule can serve.
    Box(modifier.semantics { this.text = AnnotatedString(text) }.weaveA11yActions(actions)) {
        WeaveText(styled, Modifier.weaveHidden(), style = style, maxLines = maxLines)
    }
}

/** What a screen reader calls a link, in words that say what will happen. */
private fun actionLabel(link: WeaveTextLink, written: String): String = when (link.kind) {
    WeaveLinkKind.Url -> "Open link $written"
    WeaveLinkKind.Email -> "Send email to $written"
    WeaveLinkKind.Phone -> "Call $written"
    WeaveLinkKind.Mention -> "Open mention $written"
    WeaveLinkKind.Hashtag -> "Open hashtag $written"
}

/** One link and where it sits in the text: [range] is in the original string's indexes, both ends included. */
internal data class WeaveLinkRange(public val link: WeaveTextLink, public val range: IntRange)

/**
 * Everything [WeaveLinkifiedText] would make tappable in [text], in order, as ranges of the original string. Pure, so
 * every awkward case is a test rather than a screenshot.
 *
 * The rules, in one place:
 * - **One pass, no backtracking.** Every kind is found by reading forward from a candidate's first character, never by
 *   a regular expression that can go quadratic, so a hundred thousand characters of "@@@" takes no longer than a
 *   hundred thousand of anything else.
 * - **Punctuation after a link is not part of it**: "see example.com." ends at "com", and a closing bracket is part
 *   of the address only when its opening one is "(https://x.org/a_(b))".
 * - **An email is not also a mention**: both start at the same "@", and the earlier start wins.
 * - **"#1" and "C#" are not hashtags**: a topic starts with a letter, as any script's letter (#தமிழ்).
 * - **A bare word with a dot is not a URL** ("e.g.", "file.kt", "end.Next"): a domain without a scheme needs a known
 *   ending from [TLD] — the list is here so a new one is one line.
 * - **Versions, dates, prices and IDs are not phones**: seven to fifteen digits, a date's or a version's shape
 *   rejected, and an ID's letters before the number stop it from starting there at all.
 * - When two kinds could match, the earlier start wins, then the longer.
 */
internal fun weaveTextLinks(text: String, detect: Set<WeaveLinkKind> = WeaveLinkKind.entries.toSet()): List<WeaveLinkRange> {
    if (text.isEmpty() || detect.isEmpty()) return emptyList()
    val found = ArrayList<WeaveLinkRange>()
    // Where the last address and the last number ended: nothing inside them is read again, or a long run of near-misses
    // would be read once for each of its characters.
    var nextUrl = 0
    var nextNumber = 0
    for (i in text.indices) {
        val c = text[i]
        when {
            c == '@' -> {
                if (WeaveLinkKind.Email in detect) {
                    emailAt(text, i)?.let {
                        found += WeaveLinkRange(WeaveTextLink(WeaveLinkKind.Email, text.substring(it.first, it.last + 1)), it)
                    }
                }
                if (WeaveLinkKind.Mention in detect) {
                    nameAt(text, i)?.let {
                        found += WeaveLinkRange(WeaveTextLink(WeaveLinkKind.Mention, text.substring(it.first + 1, it.last + 1)), it)
                    }
                }
            }
            c == '#' && WeaveLinkKind.Hashtag in detect -> {
                nameAt(text, i)?.takeIf { text[it.first + 1].isLetter() }?.let {
                    found += WeaveLinkRange(WeaveTextLink(WeaveLinkKind.Hashtag, text.substring(it.first + 1, it.last + 1)), it)
                }
            }
            (c.isDigit() || c == '+') && WeaveLinkKind.Phone in detect -> {
                if (i < nextNumber || !startsNumber(text, i)) continue
                val scan = numberAt(text, i)
                nextNumber = scan.next
                scan.phone?.let {
                    val value = text.substring(it.first, it.last + 1).filter { ch -> ch.isDigit() || ch == '+' }
                    found += WeaveLinkRange(WeaveTextLink(WeaveLinkKind.Phone, value), it)
                }
            }
            c.isLetter() && i >= nextUrl && WeaveLinkKind.Url in detect -> {
                urlAt(text, i)?.let {
                    nextUrl = it.last + 1
                    val written = text.substring(it.first, it.last + 1)
                    val value = if (hasScheme(written)) written else "https://" + written
                    found += WeaveLinkRange(WeaveTextLink(WeaveLinkKind.Url, value), it)
                }
            }
        }
    }
    // The earlier start wins, then the longer match; whatever overlaps something already kept is dropped.
    val sorted = found.sortedWith(compareBy({ it.range.first }, { -it.range.last }))
    val kept = ArrayList<WeaveLinkRange>(sorted.size)
    var end = 0
    for (candidate in sorted) {
        if (candidate.range.first >= end) {
            kept += candidate
            end = candidate.range.last + 1
        }
    }
    return kept
}

/** A web address: with a scheme anywhere, or a bare domain with a known ending that starts a word. */
private fun urlAt(text: String, i: Int): IntRange? {
    val scheme = schemeLength(text, i)
    if (scheme > 0) {
        if (!startsWord(text, i)) return null
        val end = trimTrailing(text, i + scheme, urlEnd(text, i + scheme))
        return if (end > i + scheme) i until end else null
    }
    return bareDomainAt(text, i)
}

private fun hasScheme(text: String): Boolean = schemeLength(text, 0) > 0

private fun schemeLength(text: String, at: Int): Int = when {
    text.regionMatches(at, "https://", 0, 8, ignoreCase = true) -> 8
    text.regionMatches(at, "http://", 0, 7, ignoreCase = true) -> 7
    else -> 0
}

/** A domain without a scheme: "example.com", once its ending is one from [TLD]. */
private fun bareDomainAt(text: String, i: Int): IntRange? {
    if (!startsWord(text, i) || !text[i].isLetterOrDigit()) return null
    val end = domainEnd(text, i) ?: return null
    // "late.It rained" is a forgotten space, and "john.me@…" is the front of an email.
    val ending = text.substring(text.lastIndexOf('.', end - 1) + 1, end)
    if (ending.first().isUpperCase() && ending.last().isLowerCase()) return null
    if (end < text.length && text[end] == '@') return null
    return i until trimTrailing(text, end, urlEnd(text, end))
}

/** An address that takes mail: "name@example.com", and never the full stop that ends the sentence around it. */
private fun emailAt(text: String, i: Int): IntRange? {
    var start = i
    while (start > 0 && isEmailLocal(text[start - 1])) start--
    if (start == i) return null
    val end = domainEnd(text, i + 1) ?: return null
    return start until end
}

/**
 * Where the domain that starts at [from] ends, or null when it is not one: labels of letters, digits and inner dashes,
 * and a known ending from [TLD]. A dot that is not followed by another label ("example.com.") ends the sentence, not
 * the domain.
 */
private fun domainEnd(text: String, from: Int): Int? {
    var j = from
    var lastDot = -1
    while (true) {
        val labelStart = j
        while (j < text.length && (text[j].isLetterOrDigit() || text[j] == '-')) j++
        if (j == labelStart || text[j - 1] == '-') return null
        if (j + 1 < text.length && text[j] == '.' && text[j + 1].isLetterOrDigit()) {
            lastDot = j
            j++
            continue
        }
        break
    }
    if (lastDot < 0) return null
    val ending = text.substring(lastDot + 1, j).lowercase(Locale.ROOT)
    return if (ending.length < 2 || ending !in TLD) null else j
}

/** A name after a sign: "@name" for a mention, "#topic" for a hashtag. The sign is included in the range. */
private fun nameAt(text: String, i: Int): IntRange? {
    if (!startsWord(text, i)) return null
    var j = i + 1
    while (j < text.length && isNameChar(text[j])) j++
    return if (j == i + 1) null else i until j
}

/** What reading a number at one place gave: the phone, if it is one, and where the next number may start. */
private class NumberScan(val phone: IntRange?, val next: Int)

/**
 * Reads the number that starts at [i]: seven to fifteen digits, with a leading "+" and single spaces, dashes, dots or a
 * bracketed area code between them. A number that is not a phone is passed over as a whole, so its tail is never taken
 * for one and no digit is read twice.
 */
private fun numberAt(text: String, i: Int): NumberScan {
    (DATE_FIRST.matchAt(text, i) ?: DATE_LAST.matchAt(text, i))?.let { return NumberScan(null, it.range.last + 1) }
    val plus = text[i] == '+'
    val groups = ArrayList<Int>()
    var digits = 0
    var end = if (plus) i + 1 else i
    while (true) {
        var j = end
        if (groups.isNotEmpty()) {
            while (j < text.length && j - end <= 2 && text[j] in PHONE_SEPARATORS) j++
            val separator = text.substring(end, j)
            // A bracket opens an area code, near the start; after the number it opens a remark.
            if (separator !in PHONE_GAPS || ('(' in separator && digits > 3)) break
        }
        val from = j
        while (j < text.length && text[j].isDigit()) j++
        if (j == from) break
        groups += j - from
        digits += j - from
        end = j
        // An Indian mobile number is complete: "98765 43210 10 am" does not call the hour as well.
        if (digits <= 13 && groups.takeLast(2) == listOf(5, 5)) break
    }
    val candidate = text.substring(i, end)
    val isPhone = digits in 7..15 && !looksLikeVersion(candidate) && !looksLikeId(groups, plus)
    if (!isPhone) return NumberScan(null, maxOf(end, i + 1))
    val bracketed = i > 0 && text[i - 1] == '(' && ')' in candidate
    return NumberScan((if (bracketed) i - 1 else i) until end, end)
}

/** "1.2.3", "10.0.12345": a version. A phone written with dots ("555.123.4567") keeps its shape. */
private fun looksLikeVersion(candidate: String): Boolean =
    '.' in candidate && candidate.none { it == '+' || it == ' ' || it == '-' || it == '(' } &&
        !US_DOTTED.matches(candidate)

/**
 * "2026-0042", "2026 0042 0001": a code in even groups; "5 10 15 20 25": a row of small numbers. "98765 43210" is how
 * an Indian mobile number is written, so two groups of five are a phone.
 */
private fun looksLikeId(groups: List<Int>, plus: Boolean): Boolean = when {
    plus || groups.size < 2 || groups.takeLast(2) == listOf(5, 5) -> false
    groups.all { it in 4..5 } -> true
    else -> groups.none { it >= 3 }
}

private fun urlEnd(text: String, from: Int): Int {
    var end = from
    while (end < text.length && (text[end].isLetterOrDigit() || text[end] in URL_PUNCTUATION)) end++
    return end
}

/**
 * Where the address really ends: a sentence's full stop, comma or closing bracket is not part of it. A closing bracket
 * is kept when its own opening one is inside the address, so a Wikipedia link keeps its "(b)".
 */
private fun trimTrailing(text: String, from: Int, end: Int): Int {
    var round = 0
    var square = 0
    for (k in from until end) {
        when (text[k]) {
            '(' -> round++
            ')' -> round--
            '[' -> square++
            ']' -> square--
        }
    }
    var e = end
    while (e > from) {
        when (text[e - 1]) {
            ')' -> if (round < 0) {
                round++
                e--
            } else {
                return e
            }
            ']' -> if (square < 0) {
                square++
                e--
            } else {
                return e
            }
            '.', ',', ';', ':', '!', '?', '\'', '"', '\u2026' -> e--
            else -> return e
        }
    }
    return e
}

/** True when [i] starts a word: nothing that a word or an address is made of is right before it. */
private fun startsWord(text: String, i: Int): Boolean {
    if (i <= 0) return true
    val before = text[i - 1]
    return !(before.isLetterOrDigit() || before == '_' || before == '.' || before == '-' || before == '+' ||
        before == '@' || before == '#' || before == '/')
}

/** True when a number may start at [i]: a word starts there, it is not an amount of money, and a "+" has a digit. */
private fun startsNumber(text: String, i: Int): Boolean = startsWord(text, i) &&
    (i == 0 || Character.getType(text[i - 1]) != Character.CURRENCY_SYMBOL.toInt()) &&
    (text[i] != '+' || (i + 1 < text.length && text[i + 1].isDigit()))

private fun isEmailLocal(c: Char): Boolean = c.isLetterOrDigit() || c == '.' || c == '_' || c == '%' || c == '+' || c == '-'

/** A letter, a digit, a mark of any script (a Tamil vowel sign) or a joiner: one name, never half a cluster. */
private fun isNameChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_' || c == '\u200D' || when (Character.getType(c)) {
    Character.NON_SPACING_MARK.toInt(), Character.COMBINING_SPACING_MARK.toInt(), Character.ENCLOSING_MARK.toInt() -> true
    else -> false
}

private const val PHONE_SEPARATORS: String = " -.()"

/** What may stand between two groups of one number. Anything longer ends it. */
private val PHONE_GAPS: Set<String> = setOf(" ", "-", ".", "(", ")", ") ", ")-", " (")

private const val URL_PUNCTUATION: String = "-._~:/?#[]@!$&'()*+,;=%"

/** The endings a bare domain may have. A new one is one line here, and never a word that ends a sentence. */
private val TLD: Set<String> = setOf(
    "com", "org", "net", "edu", "gov", "mil", "io", "dev", "app", "ai", "co", "me", "info", "biz", "xyz",
    "tech", "store", "online", "site", "blog", "news", "design", "cloud", "page", "link", "tv", "fm",
    "in", "uk", "us", "ca", "de", "fr", "es", "it", "nl", "se", "no", "dk", "fi", "pl", "ch", "at", "be",
    "ie", "pt", "gr", "tr", "il", "id", "my", "ph", "th", "vn", "hk", "tw", "jp", "cn", "kr", "sg",
    "au", "nz", "br", "mx", "za", "ae", "sa", "ng", "ke", "eg",
)

private val DATE_FIRST = Regex("""\d{4}[-/. ]\d{1,2}[-/. ]\d{1,2}(?!\d)""")

private val DATE_LAST = Regex("""\d{1,2}[-/. ]\d{1,2}[-/. ](\d{4}|\d{2})(?!\d)""")

private val US_DOTTED = Regex("""\d{3}\.\d{3}\.\d{4}""")

@Preview
@Composable
private fun WeaveLinkifiedTextPreview() {
    WeavePreview {
        WeaveLinkifiedText(
            "Ask Priya at priya@example.com about #balcony, or call +91 98765 43210. Full notes on example.com/flat.",
            onLink = {},
        )
    }
}
