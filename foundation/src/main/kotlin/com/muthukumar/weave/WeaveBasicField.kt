package com.muthukumar.weave

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview

/**
 * The bare text field every Weave field is built from: the text, the cursor and the selection, with no ground, border,
 * label or padding. It has none of a field's look — the caller brings that in [decoration], so a boxed form field and
 * a line edited where it is read share one set of text, cursor, selection and accessibility behaviour.
 *
 * A screen reader gets the typed text as the field's text, [semanticLabel] and [semanticHelper] together as its hint
 * ("Email, Optional"), and [semanticError] as its error. Not as a description, which would replace the typed text; and
 * the helper not as a state description, which Compose throws away on a text field.
 *
 * The selection handles and highlight are the theme's `selection` and `focusRing` colours, for this field only:
 * content the caller draws in [decoration] keeps the app's own `LocalTextSelectionColors`.
 *
 * @param value the text with its selection and composition.
 * @param onValueChange called with the new text and selection.
 * @param modifier applied to the field.
 * @param style the type role the text is read in.
 * @param color the text's colour.
 * @param enabled false greys the text to `textDisabled`, takes no focus and blocks input.
 * @param readOnly true keeps the text and its ink as they are, lets it be focused and selected, but changes nothing.
 * @param singleLine true keeps the text on one line and makes the field one line high.
 * @param minLines the smallest number of lines a multi-line field shows.
 * @param maxLines the largest number of lines a multi-line field grows to.
 * @param keyboardOptions keyboard type and IME action.
 * @param keyboardActions what the IME action does.
 * @param visualTransformation restyles what is typed, e.g. `PasswordVisualTransformation()`.
 * @param semanticLabel the field's name, read with the text ("Email"). Never the placeholder.
 * @param semanticHelper a hint read after the label ("Optional"). An error does not replace it.
 * @param semanticError the field's error, reported to a screen reader as the field's error.
 * @param contentType what autofill may offer here, e.g. `ContentType.EmailAddress`, `Password` or `SmsOtpCode`.
 * @param interactionSource the field's interactions, for a caller that draws its focus, hover and press.
 * @param decoration wraps the text to draw everything around it: the ground, the border, the label, the placeholder,
 *   the leading and trailing controls. The text is the `innerField` it is given.
 */
@Composable
public fun WeaveBasicField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.type.body,
    color: Color = Weave.colors.text,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    semanticLabel: String? = null,
    semanticHelper: String? = null,
    semanticError: String? = null,
    contentType: ContentType? = null,
    interactionSource: MutableInteractionSource? = null,
    decoration: @Composable (innerField: @Composable () -> Unit) -> Unit = { it() },
) {
    val colors = Weave.colors
    val callerSelection = LocalTextSelectionColors.current
    val selection = remember(colors.selection, colors.focusRing) {
        TextSelectionColors(handleColor = colors.focusRing, backgroundColor = colors.selection)
    }
    val hint = listOfNotNull(semanticLabel, semanticHelper).joinToString(", ")
    val problem = semanticError
    val spoken = Modifier.semantics {
        // A hint never replaces the typed text, which a contentDescription would do.
        if (hint.isNotEmpty()) this[SemanticsProperties.HintText] = hint
        if (problem != null) error(problem)
        if (contentType != null) this.contentType = contentType
    }
    CompositionLocalProvider(LocalTextSelectionColors provides selection) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.then(spoken),
            enabled = enabled,
            readOnly = readOnly,
            textStyle = style.copy(color = if (enabled) color else colors.textDisabled),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = if (singleLine) 1 else maxLines,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(colors.focusRing),
            decorationBox = { inner ->
                // Everything the caller draws around the text keeps the app's own selection colours; the text keeps
                // the field's.
                CompositionLocalProvider(LocalTextSelectionColors provides callerSelection) {
                    decoration {
                        CompositionLocalProvider(LocalTextSelectionColors provides selection) { inner() }
                    }
                }
            },
        )
    }
}

/**
 * [WeaveBasicField] for a caller that keeps only the text. It starts with the cursor after the text, so a field focused
 * by code is ready to continue typing; a text set from outside (a draft, a reset) keeps a cursor, at the end, at the
 * end.
 *
 * @param value the text.
 * @param onValueChange called with the new text.
 * @param modifier applied to the field.
 * @param style the type role the text is read in.
 * @param color the text's colour.
 * @param enabled false greys the text to `textDisabled`, takes no focus and blocks input.
 * @param readOnly true keeps the text and its ink as they are, lets it be focused and selected, but changes nothing.
 * @param singleLine true keeps the text on one line and makes the field one line high.
 * @param minLines the smallest number of lines a multi-line field shows.
 * @param maxLines the largest number of lines a multi-line field grows to.
 * @param keyboardOptions keyboard type and IME action.
 * @param keyboardActions what the IME action does.
 * @param visualTransformation restyles what is typed, e.g. `PasswordVisualTransformation()`.
 * @param semanticLabel the field's name, read with the text. Never the placeholder.
 * @param semanticHelper a hint read after the label. An error does not replace it.
 * @param semanticError the field's error, reported to a screen reader as the field's error.
 * @param contentType what autofill may offer here, e.g. `ContentType.EmailAddress`, `Password` or `SmsOtpCode`.
 * @param interactionSource the field's interactions, for a caller that draws its focus, hover and press.
 * @param decoration wraps the text to draw everything around it; the text is the `innerField` it is given.
 */
@Composable
public fun WeaveBasicField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.type.body,
    color: Color = Weave.colors.text,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    semanticLabel: String? = null,
    semanticHelper: String? = null,
    semanticError: String? = null,
    contentType: ContentType? = null,
    interactionSource: MutableInteractionSource? = null,
    decoration: @Composable (innerField: @Composable () -> Unit) -> Unit = { it() },
) {
    val cursor = remember { FieldCursor(value) }
    WeaveBasicField(
        cursor.value(value),
        { cursor.change(it, onValueChange) },
        modifier = modifier,
        style = style,
        color = color,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        semanticLabel = semanticLabel,
        semanticHelper = semanticHelper,
        semanticError = semanticError,
        contentType = contentType,
        interactionSource = interactionSource,
        decoration = decoration,
    )
}

/** The cursor of a field whose caller keeps only the text. It starts after the text. */
@Stable
private class FieldCursor(text: String) {
    private var last by mutableStateOf(TextFieldValue(text, TextRange(text.length)))

    /** What the caller has heard. The keyboard can change the text twice before the caller's answer is composed. */
    private var heard = text

    /**
     * The caller's [text] with the cursor in it. After text set from outside (a draft, a reset) a cursor at the end
     * stays at the end.
     */
    fun value(text: String): TextFieldValue {
        heard = text
        val v = last
        if (v.text == text) return v
        val atEnd = v.selection.collapsed && v.selection.end == v.text.length
        return v.copy(text = text, selection = if (atEnd) TextRange(text.length) else v.selection)
    }

    /** The field changed to [next]; [onTextChange] hears only of new text, not of a moved cursor. */
    fun change(next: TextFieldValue, onTextChange: (String) -> Unit) {
        last = next
        if (next.text == heard) return
        heard = next.text
        onTextChange(next.text)
    }
}

@Preview
@Composable
private fun WeaveBasicFieldPreview() {
    WeavePreview {
        var text by remember { mutableStateOf("Water the plants") }
        WeaveBasicField(text, { text = it }, semanticLabel = "Title")
    }
}
