package com.muthukumar.weave.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.animateWeaveColor

/**
 * Text in one of the theme's type roles. Use it for every piece of text; pick the role with [style]
 * (`Weave.type.title`, `Weave.type.caption`, …) and the colour with [color] (`Weave.colors.textSecondary`).
 * A changing colour cross-fades. Changing the words does not animate here: wrap a changing value in
 * `AnimatedContent(transitionSpec = { Weave.motion.fadeThrough() })`.
 *
 * @param text the text to show.
 * @param modifier applied to the text layout.
 * @param style a type role from `Weave.type`; by default the style of the surface it sits on (`type.body` at the root).
 * @param color a text colour from `Weave.colors`; changes cross-fade. By default the ink of the surface it sits on.
 * @param maxLines lines before the text is cut with [overflow].
 * @param overflow how text past [maxLines] ends.
 * @param textAlign horizontal alignment; null keeps the style's.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.textStyle,
    color: Color = Weave.contentColor,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign? = null,
) {
    val animated = animateWeaveColor(color)
    BasicText(
        text = text,
        modifier = modifier,
        style = if (textAlign == null) style else style.copy(textAlign = textAlign),
        overflow = overflow,
        maxLines = maxLines,
        color = { animated.value },
    )
}

/**
 * [WeaveText] in a colour that is already animated frame by frame (a [com.muthukumar.weave.WeaveSelection]'s
 * share): [color] is read while drawing, so the text repaints without recomposing.
 *
 * @param text the text to show.
 * @param color the colour, read on every draw: `{ selection.color(tab, on = c.text, off = c.textSecondary) }`.
 * @param modifier applied to the text layout.
 * @param style a type role from `Weave.type`.
 * @param maxLines lines before the text is cut with [overflow].
 * @param overflow how text past [maxLines] ends.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveText(
    text: String,
    color: ColorProducer,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.textStyle,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(text = text, modifier = modifier, style = style, overflow = overflow, maxLines = maxLines, color = color)
}

/**
 * [WeaveText] with styled words or links inside: search hits, a user's notes with their links. The text keeps the
 * type role, so it wraps and lines up like a [WeaveInlineTextField] in the same [style], and one can stand in for the
 * other. Style words with weight, italics, decoration and theme colours, never with a size of their own. A link is a
 * `LinkAnnotation`; tapping it doesn't reach the surface around the text. A whole Markdown document is `WeaveMarkdown`.
 *
 * @param text the text with its spans.
 * @param modifier applied to the text layout.
 * @param style a type role from `Weave.type`; by default the style of the surface it sits on.
 * @param color the colour of the words without one of their own; changes cross-fade.
 * @param maxLines lines before the text is cut with [overflow].
 * @param overflow how text past [maxLines] ends.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.textStyle,
    color: Color = Weave.contentColor,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    val animated = animateWeaveColor(color)
    BasicText(text = text, modifier = modifier, style = style, overflow = overflow, maxLines = maxLines, color = { animated.value })
}

@Preview
@Composable
private fun WeaveTextPreview() {
    WeavePreview { WeaveText("The quick brown fox", style = Weave.type.title) }
}
