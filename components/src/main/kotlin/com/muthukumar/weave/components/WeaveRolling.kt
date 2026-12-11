package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    val motion = Weave.motion
    val previous = remember { Previous() }
    val up = numberOf(text) >= numberOf(previous.text ?: text)
    previous.text = text
    val places = text.reversed().withIndex().map { (place, ch) -> place to ch }.reversed()
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        WeaveForEach(places, key = { it.first }) { (place, ch) ->
            AnimatedContent(ch, transitionSpec = { motion.numberRoll(up, place) }, label = "weave-rolling-digit") { c ->
                WeaveText(c.toString(), style = style, color = color, maxLines = 1)
            }
        }
    }
}

/** Temporary alias for Tier 2 callers; deleted in Phase C part 2 (use [WeaveRollingNumber]). */
@Composable
@WeaveInternalApi
public fun RollingNumber(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    WeaveRollingNumber(text, modifier, style, color)
}

@Preview
@Composable
private fun WeaveRollingNumberPreview() {
    WeavePreview { WeaveRollingNumber("1,204") }
}

private class Previous {
    var text: String? = null
}

/** The number in [text] (digits only, sign and separators ignored) for deciding the roll direction. */
private fun numberOf(text: String): Long = text.filter { it.isDigit() }.take(18).toLongOrNull() ?: 0L
