package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * Text that is edited where it is read: a task's title, its notes, a line of a checklist. No box, no border, no
 * padding: it looks like a [WeaveText] in [style], takes exactly the same room, and nothing moves when it is tapped;
 * only the cursor appears. The boxed field of a form is [WeaveTextField].
 *
 * It starts with the cursor after the text, so a field that is focused by code is ready to continue typing; a tap puts
 * the cursor where the finger is. For a cursor of your own, use the overload with a [TextFieldValue].
 *
 * Leave the field in place all the time instead of swapping a text for it. Give a short line a bigger target with
 * `Modifier.heightIn(min = Weave.size.touchMin)`: the text stays centred in it and the whole height takes the tap.
 * A title that wraps but takes no line breaks: `singleLine = false`, drop `"\n"` in [onValueChange], `ImeAction.Done`.
 *
 * @param value the text.
 * @param onValueChange called with the new text.
 * @param modifier applied to the field.
 * @param placeholder shown in the same place while the field is empty.
 * @param style the type role the text is read in (`Weave.type.headline` for a title).
 * @param color the text's colour.
 * @param singleLine false lets the text wrap; the field grows with its lines.
 * @param minLines minimum visible lines when not single-line.
 * @param enabled false greys the text and blocks input.
 * @param keyboardOptions keyboard type and IME action.
 * @param keyboardActions what the IME action does.
 * @param visualTransformation restyles what is typed, e.g. to highlight words.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveInlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    style: TextStyle = Weave.type.body,
    color: Color = Weave.colors.text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val cursor = rememberFieldCursor(value)
    WeaveInlineTextField(
        cursor.value(value), { cursor.change(it, onValueChange) }, modifier, placeholder, style, color, singleLine,
        minLines, enabled, keyboardOptions, keyboardActions, visualTransformation,
    )
}

/**
 * [WeaveInlineTextField] with the cursor in the caller's hands: select a word, jump to the end, restore a selection.
 *
 * @param value the text with its selection.
 * @param onValueChange called with the new text and selection.
 * @param modifier applied to the field.
 * @param placeholder shown in the same place while the field is empty.
 * @param style the type role the text is read in.
 * @param color the text's colour.
 * @param singleLine false lets the text wrap; the field grows with its lines.
 * @param minLines minimum visible lines when not single-line.
 * @param enabled false greys the text and blocks input.
 * @param keyboardOptions keyboard type and IME action.
 * @param keyboardActions what the IME action does.
 * @param visualTransformation restyles what is typed, e.g. to highlight words.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveInlineTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    style: TextStyle = Weave.type.body,
    color: Color = Weave.colors.text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val c = Weave.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        textStyle = style.copy(color = if (enabled) color else c.textDisabled),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        visualTransformation = visualTransformation,
        cursorBrush = SolidColor(c.focusRing),
        decorationBox = { inner ->
            // The outer box takes a minimum height from the caller; the text keeps its own height, centred in it.
            Box(contentAlignment = Alignment.CenterStart) {
                Box(Modifier.fillMaxWidth()) {
                    // The placeholder leaves in the frame the first character lands: it never fades over typed text.
                    if (value.text.isEmpty() && placeholder != null) {
                        WeaveText(placeholder, style = style, color = c.textTertiary, maxLines = if (singleLine) 1 else Int.MAX_VALUE)
                    }
                    inner()
                }
            }
        },
    )
}

@Preview
@Composable
private fun WeaveInlineTextFieldPreview() {
    WeavePreview { WeaveInlineTextField("Water the plants", {}, style = Weave.type.headline, singleLine = false) }
}

/** The cursor of a field whose caller keeps only the text. It starts after the text. */
@Composable
internal fun rememberFieldCursor(text: String): FieldCursor = remember { FieldCursor(text) }

/** Keeps a plain-string field's selection and the keyboard's composition between the caller's text updates. */
@Stable
internal class FieldCursor(text: String) {
    private var last by mutableStateOf(TextFieldValue(text, TextRange(text.length)))

    /** What the caller has heard. The keyboard can change the text twice before the caller's answer is composed. */
    private var heard = text

    /** The caller's [text] with the cursor in it. After text set from outside (a draft, a reset) a cursor at the end stays at the end. */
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
