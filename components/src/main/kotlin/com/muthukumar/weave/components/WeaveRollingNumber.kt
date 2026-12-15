package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview

/**
 * A number (or any short text) whose characters roll one by one when it changes: each digit that changed
 * rolls on its own (up when the number grew, down when it shrank, as `Weave.motion.numberRoll`), higher
 * places a beat after lower ones; characters that did not change stay still. Characters are keyed by their
 * place from the right, so "9" → "10" rolls the units and brings the tens in. Use it for counts, totals,
 * timers and stats that change while on screen.
 *
 * @param text the formatted number ("1,204", "12 d").
 * @param modifier applied to the row of characters.
 * @param style the text style; numerals by default.
 * @param color the text colour.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveRollingNumber(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.type.numeral,
    color: Color = Weave.colors.text,
) {
    RollingDigits(text, numberOf(text), modifier, style, color)
}

/** [WeaveRollingNumber] for a caller that knows the [value] behind [text]: "₹99,999" to "₹1L" is a rise. */
@Composable
internal fun RollingDigits(text: String, value: Double, modifier: Modifier, style: TextStyle, color: Color) {
    val motion = Weave.motion
    val previous = remember { Previous() }
    // The same value again (a recomposition in the middle of a roll) keeps the direction it had.
    if (value != previous.value) previous.up = value > (previous.value ?: value)
    previous.value = value
    val up = previous.up
    val places = text.reversed().withIndex().map { (place, ch) -> place to ch }.reversed()
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        WeaveForEach(places, key = { it.first }) { (place, ch) ->
            AnimatedContent(ch, transitionSpec = { motion.numberRoll(up, place) }, label = "weave-rolling-digit") { c ->
                WeaveText(c.toString(), style = style, color = color, maxLines = 1)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveRollingNumberPreview() {
    WeavePreview { WeaveRollingNumber("1,204") }
}

private class Previous {
    var value: Double? = null
    var up = true
}

/** The number in [text], with its minus and without its separators, for deciding the roll direction. */
internal fun numberOf(text: String): Double {
    val size = text.filter { it.isDigit() }.take(18).toDoubleOrNull() ?: 0.0
    val minus = text.substringBefore(text.firstOrNull { it.isDigit() } ?: ' ').any { it == '-' || it == '\u2212' }
    return if (minus) -size else size
}
