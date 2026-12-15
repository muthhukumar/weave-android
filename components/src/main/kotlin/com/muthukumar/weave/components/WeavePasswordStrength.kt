package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveLiveRegion
import com.muthukumar.weave.weaveTrackColor
import java.util.Locale

/** How strong a password looks to the person typing it. Five levels, from no characters to a long passphrase. */
public enum class WeaveStrength {
    /** Empty or only spaces. */
    None,

    /** Too short, a common password, a repeat or a run. */
    Weak,

    /** Some length, but still easy to guess. */
    Fair,

    /** Long enough with some variety. */
    Good,

    /** Long and varied, or a phrase of four or more ordinary words. */
    Strong,
}

/**
 * The four-bar meter and label for a password (or passphrase): bars, a matching word, and optional hints.
 *
 * It never owns the password or decides the rules: pass the strength from [weaveEstimateStrength] and the hints
 * your app still wants met. The label is always shown in its matching *Text colour, so colour and bars never
 * carry the meaning alone. A screen reader hears one node, "Password strength: Fair", politely when the level
 * changes (not at every typed letter, and not when it first appears); hints stay reachable as ordinary texts.
 *
 * @param strength the level to show; changing it changes the filled bars and the label with motion, without
 *   moving the block.
 * @param modifier applied to the outer column.
 * @param hints the remaining rules, one per line in the caption style; a hint that goes away closes with motion
 *   and keeps its words while leaving.
 */
@WeaveComponent(
    WeaveCategory.Feedback,
    since = "0.2.0",
    keywords = ["password strength", "meter", "password rules", "sign up", "passphrase", "security"],
)
@Composable
public fun WeavePasswordStrength(
    strength: WeaveStrength,
    modifier: Modifier = Modifier,
    hints: List<String> = emptyList(),
) {
    val tone = strength.tone()
    val ink = tone.colors().content
    val fill = tone.fill()
    val track = weaveTrackColor()
    val filled = strength.filledBars
    val label = strength.label
    val spoken = "Password strength: $label"
    Column(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .testTag(WEAVE_STRENGTH_METER_TAG)
                .weaveLiveRegion()
                .clearAndSetSemantics { contentDescription = spoken },
        ) {
            Row(
                Modifier.fillMaxWidth().height(Weave.space.space1),
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
            ) {
                StrengthBar(0, filled, fill, track)
                StrengthBar(1, filled, fill, track)
                StrengthBar(2, filled, fill, track)
                StrengthBar(3, filled, fill, track)
            }
            WeaveText(
                label,
                Modifier.padding(top = Weave.space.space2).testTag(WEAVE_STRENGTH_LABEL_TAG),
                style = Weave.type.bodyStrong,
                color = ink,
            )
        }
        PasswordHints(hints)
    }
}

/** One bar, filled in [fill] when [index] is below [filled] and in [track] otherwise; the colour cross-fades. */
@Composable
private fun RowScope.StrengthBar(index: Int, filled: Int, fill: Color, track: Color) {
    val color = animateWeaveColor(if (index < filled) fill else track)
    Box(
        Modifier
            .weight(1f)
            .height(Weave.space.space1)
            .testTag("$WEAVE_STRENGTH_BAR_TAG$index")
            .drawBehind {
                val radius = size.height / 2f
                drawRoundRect(color = color.value, cornerRadius = CornerRadius(radius, radius))
            },
    )
}

/** The hints, each keyed by its words: new hints open with motion and removed hints keep their words while closing. */
@Composable
private fun PasswordHints(hints: List<String>) {
    val initial = remember { hints.toSet() }
    var known by remember { mutableStateOf(emptyList<String>()) }
    val keys = (known + hints).distinct()
    SideEffect {
        if (known != keys) known = keys
    }
    Column(Modifier.fillMaxWidth()) {
        for (text in keys) {
            key(text) {
                val present = text in hints
                var armed by remember(text) { mutableStateOf(text in initial) }
                LaunchedEffect(text) {
                    if (!armed) armed = true
                }
                WeaveVisible(value = if (armed && present) text else null) { shown ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = Weave.space.space1)
                            .weaveHidden(!present),
                        verticalAlignment = Alignment.Top,
                    ) {
                        WeaveText(
                            "•",
                            Modifier.weaveHidden().padding(end = Weave.space.space1),
                            style = Weave.type.caption,
                            color = Weave.colors.textSecondary,
                        )
                        WeaveText(
                            shown,
                            Modifier.weight(1f),
                            style = Weave.type.caption,
                            color = Weave.colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

internal const val WEAVE_STRENGTH_METER_TAG = "weave-strength-meter"
internal const val WEAVE_STRENGTH_LABEL_TAG = "weave-strength-label"
internal const val WEAVE_STRENGTH_BAR_TAG = "weave-strength-bar"

/** The number of bars filled for each level: None 0 … Strong 4. */
internal val WeaveStrength.filledBars: Int
    get() = when (this) {
        WeaveStrength.None -> 0
        WeaveStrength.Weak -> 1
        WeaveStrength.Fair -> 2
        WeaveStrength.Good -> 3
        WeaveStrength.Strong -> 4
    }

/** The word shown beside the bars. */
internal val WeaveStrength.label: String
    get() = when (this) {
        WeaveStrength.None -> "None"
        WeaveStrength.Weak -> "Weak"
        WeaveStrength.Fair -> "Fair"
        WeaveStrength.Good -> "Good"
        WeaveStrength.Strong -> "Strong"
    }

internal fun WeaveStrength.tone(): WeaveTone = when (this) {
    WeaveStrength.None -> WeaveTone.Neutral
    WeaveStrength.Weak -> WeaveTone.Danger
    WeaveStrength.Fair -> WeaveTone.Warning
    WeaveStrength.Good, WeaveStrength.Strong -> WeaveTone.Success
}

/**
 * Estimates how strong a password looks from its length, character classes and common patterns. It is a fast
 * local hint for the person typing, not a check for the server: the server must enforce its own rules and never
 * trust this result.
 *
 * The rules, in order:
 *
 * | Input | Result |
 * |---|---|
 * | Empty or only spaces | [WeaveStrength.None] |
 * | A common password, in any letter case, with trailing 1, 123 or ! (and a prefix of one) | [WeaveStrength.Weak] |
 * | A single repeated character or a repeated pattern, or a run like 12345678 / abcdefgh | [WeaveStrength.Weak] |
 * | Four or more ordinary words of ordinary letters (10+ letters, no digits or signs) | [WeaveStrength.Strong] |
 * | Otherwise | Length (in code points) plus the variety of lowercase, uppercase, letters without case, digits and signs |
 *
 * Letters outside Latin count as letters, marks that belong to them count with them, and length counts Unicode
 * code points rather than UTF-16 Char values. Adding one letter at the end of a password that was not already
 * Weak never lowers its level. The check is linear in the password's length and never throws.
 *
 * @param password the password text to estimate; an empty or blank string is [WeaveStrength.None].
 */
public fun weaveEstimateStrength(password: String): WeaveStrength {
    if (password.isBlank()) return WeaveStrength.None
    val text = password.trim()
    if (text.isEmpty()) return WeaveStrength.None
    if (isCommonPassword(text)) return WeaveStrength.Weak
    val info = analysePassword(text)
    if (info.isRun || isRepeated(info.codePoints)) return WeaveStrength.Weak
    if (isOrdinaryPhrase(info.codePoints)) return WeaveStrength.Strong
    val points = info.count + 4 * info.classes
    return when {
        points < NONE_POINTS -> WeaveStrength.Weak
        points < FAIR_POINTS -> WeaveStrength.Fair
        points < GOOD_POINTS -> WeaveStrength.Good
        else -> WeaveStrength.Strong
    }
}

private const val NONE_POINTS = 12
private const val FAIR_POINTS = 18
private const val GOOD_POINTS = 24
private const val PHRASE_MIN_WORDS = 4
private const val PHRASE_MIN_LETTERS = 10
private const val MAX_COMMON_LENGTH = 32

/**
 * Ordinary common passwords, at most 200, lowercase, including Indian ones. No swear words and no names of
 * living people. Kept deliberately short: the list catches the passwords people try first, not a dictionary.
 */
internal val WEAVE_COMMON_PASSWORDS: List<String> = listOf(
    "password", "password1", "password123", "passw0rd", "p@ssw0rd", "pass", "changeme", "123456",
    "1234567", "12345678", "123456789", "1234567890", "12345", "1234", "111111", "000000",
    "654321", "666666", "121212", "112233", "123123", "123321", "1q2w3e4r", "qwerty",
    "qwerty123", "qwertyuiop", "asdfgh", "asdfghjkl", "zxcvbn", "zxcvbnm", "qazwsx", "1qaz2wsx",
    "abc123", "abcdef", "abcdefg", "abcdefgh", "abc12345", "a1b2c3", "letmein", "welcome",
    "admin", "administrator", "root", "login", "guest", "user", "test", "secret",
    "default", "master", "monkey", "dragon", "football", "baseball", "basketball", "cricket",
    "soccer", "hockey", "tennis", "iloveyou", "iloveu", "sunshine", "princess", "shadow",
    "superman", "batman", "trustno1", "whatever", "freedom", "hello", "hello123", "flower",
    "summer", "winter", "spring", "autumn", "monday", "friday", "saturday", "january",
    "december", "computer", "internet", "samsung", "google", "facebook", "whatsapp", "instagram",
    "youtube", "gmail", "iphone", "android", "windows", "linux", "india", "india123",
    "indian", "jaihind", "jaihind123", "vande mataram", "vandemataram", "bharat", "hindustan", "namaste",
    "krishna", "radhe", "radhekrishna", "ganesh", "ganpati", "shiva", "mahadev", "hanuman",
    "ram", "sita", "sitaram", "jaisriram", "jai", "mumbai", "mumbai123", "delhi",
    "delhi123", "chennai", "chennai123", "kolkata", "kolkata123", "bengaluru", "bangalore", "bangalore123",
    "hyderabad", "hyderabad123", "pune", "ahmedabad", "jaipur", "lucknow", "kerala", "tamil",
    "tamilan", "thalaiva", "hindi", "desi", "chai", "masala", "peacock", "tiger",
    "elephant", "lotus", "mango", "mausam", "monsoon", "diwali", "holi", "omnamahshivay",
    "om", "shakti", "chand", "suraj", "school", "college", "office", "ticket",
    "battery", "mobile", "charger", "camera", "mirror", "window", "door", "kitchen",
    "garden", "flower123", "garden123", "river", "mountain", "ocean", "planet", "galaxy",
    "rocket", "pencil", "bottle", "umbrella", "bicycle", "railway", "station",
)
private val COMMON_PREFIXES: Set<String> = buildSet {
    for (entry in WEAVE_COMMON_PASSWORDS) {
        val lower = entry.lowercase(Locale.ROOT)
        val base = stripCommonSuffix(lower)
        add(lower)
        add(base)
        for (end in 1..lower.length) add(lower.substring(0, end))
        for (end in 1..base.length) add(base.substring(0, end))
    }
}

private fun isCommonPassword(text: String): Boolean {
    val lower = text.lowercase(Locale.ROOT)
    val base = stripCommonSuffix(lower)
    if (base.length > MAX_COMMON_LENGTH) return false
    return base in COMMON_PREFIXES
}

/** Removes trailing !, 123 and 1 in any order, so "Password1!" and "Qwerty123" find their base word. */
private fun stripCommonSuffix(text: String): String {
    var end = text.length
    while (end > 0) {
        when {
            text[end - 1] == '!' -> end--
            end >= 3 && text[end - 1] == '3' && text[end - 2] == '2' && text[end - 3] == '1' -> end -= 3
            text[end - 1] == '1' -> end--
            else -> break
        }
    }
    return if (end == text.length) text else text.substring(0, end)
}

private class PasswordInfo(
    val codePoints: IntArray,
    val count: Int,
    val classes: Int,
    val isRun: Boolean,
)

private fun analysePassword(text: String): PasswordInfo {
    val points = IntArray(text.codePointCount(0, text.length))
    var count = 0
    var hasLower = false
    var hasUpper = false
    var hasCaselessLetter = false
    var hasDigit = false
    var hasSign = false
    var prev = -1
    var ascending = true
    var descending = true
    var index = 0
    while (index < text.length) {
        val cp = text.codePointAt(index)
        index += Character.charCount(cp)
        points[count++] = cp
        when {
            isLetterCodePoint(cp) -> {
                if (Character.isLowerCase(cp)) {
                    hasLower = true
                } else if (Character.isUpperCase(cp)) {
                    hasUpper = true
                } else if (!isMarkCodePoint(cp)) {
                    hasCaselessLetter = true
                }
            }
            Character.isDigit(cp) -> hasDigit = true
            !Character.isWhitespace(cp) && !Character.isSpaceChar(cp) -> hasSign = true
        }
        if (prev >= 0) {
            if (cp != prev + 1) ascending = false
            if (cp != prev - 1) descending = false
        }
        prev = cp
    }
    val classes = (if (hasLower) 1 else 0) +
        (if (hasUpper) 1 else 0) +
        (if (hasCaselessLetter) 1 else 0) +
        (if (hasDigit) 1 else 0) +
        (if (hasSign) 1 else 0)
    return PasswordInfo(points, count, classes, count >= 2 && (ascending || descending))
}

private fun isLetterCodePoint(cp: Int): Boolean = Character.isLetter(cp) || isMarkCodePoint(cp)

private fun isMarkCodePoint(cp: Int): Boolean {
    val type = Character.getType(cp)
    return type == Character.NON_SPACING_MARK.toInt() ||
        type == Character.COMBINING_SPACING_MARK.toInt() ||
        type == Character.ENCLOSING_MARK.toInt()
}

/**
 * True when the whole password repeats a shorter block (or is a prefix of such a repeat), found by the linear
 * prefix-function (KMP) minimal period. A single character repeated has period 1; "ababab" has period 2.
 */
private fun isRepeated(points: IntArray): Boolean {
    val n = points.size
    if (n < 2) return false
    var allSame = true
    for (i in 1 until n) {
        if (points[i] != points[0]) {
            allSame = false
            break
        }
    }
    if (allSame) return true
    val prefix = IntArray(n)
    var j = 0
    for (i in 1 until n) {
        while (j > 0 && points[i] != points[j]) j = prefix[j - 1]
        if (points[i] == points[j]) j++
        prefix[i] = j
    }
    val period = n - prefix[n - 1]
    return period < n && period <= (n + 1) / 2
}

/** Four or more ordinary words (letters or their marks only) with at least ten letters in all. */
private fun isOrdinaryPhrase(points: IntArray): Boolean {
    var words = 0
    var letters = 0
    var inWord = false
    for (cp in points) {
        when {
            Character.isWhitespace(cp) || Character.isSpaceChar(cp) -> {
                if (inWord) {
                    words++
                    inWord = false
                }
            }
            isLetterCodePoint(cp) -> {
                inWord = true
                letters++
            }
            else -> return false
        }
    }
    if (inWord) words++
    return words >= PHRASE_MIN_WORDS && letters >= PHRASE_MIN_LETTERS
}

@Preview
@Composable
private fun WeavePasswordStrengthPreview() {
    WeavePreview {
        WeavePasswordStrength(
            WeaveStrength.Fair,
            hints = listOf("Add a number", "Add a symbol"),
        )
    }
}

@Preview
@Composable
private fun WeavePasswordStrengthNonePreview() {
    WeavePreview {
        WeavePasswordStrength(WeaveStrength.None)
    }
}
