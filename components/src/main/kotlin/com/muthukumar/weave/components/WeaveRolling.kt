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
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach

/**
 * Text whose characters roll one by one when it changes: each digit that changed rolls on its own
 * (up when the number grew, down when it shrank, as [Weave.motion]'s `numberRoll`), higher places a beat
 * after lower ones; characters that did not change stay still. Characters are keyed by their place from
 * the right, so "9" → "10" rolls the units and brings the tens in.
 */
@Composable
@WeaveInternalApi
public fun RollingNumber(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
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

private class Previous {
    var text: String? = null
}

/** The number in [text] (digits only, sign and separators ignored) for deciding the roll direction. */
private fun numberOf(text: String): Long = text.filter { it.isDigit() }.take(18).toLongOrNull() ?: 0L
