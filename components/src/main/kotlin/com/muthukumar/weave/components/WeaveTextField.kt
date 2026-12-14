package com.muthukumar.weave.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.rememberFieldCursor

/**
 * A text field: optional label above, the field on a control ground, and a helper or error line below.
 * One border: at rest a hairline in the border colour; on focus it grows and turns the focus colour (the
 * cursor matches it); an error turns it and the line below to danger. Helper and
 * error lines expand in and out. Focus given by code puts the cursor after the text.
 *
 * This is the boxed field of a form. Text edited where it is read (a title, notes, a checklist line) is a
 * [WeaveInlineTextField].
 *
 * @param value the text.
 * @param onValueChange called with the new text.
 * @param modifier applied to the column.
 * @param label a label above the field.
 * @param placeholder shown while the field is empty.
 * @param helper a hint under the field.
 * @param error an error under the field; replaces [helper] and turns the field red.
 * @param singleLine false for multi-line notes; the field grows with its lines.
 * @param minLines minimum visible lines when not single-line.
 * @param mono true for code, keys and numbers (mono type).
 * @param enabled false greys the field and blocks input.
 * @param leadingIcon an optional icon at the start of the field.
 * @param keyboardOptions keyboard type and IME action.
 * @param keyboardActions what the IME action does.
 * @param visualTransformation e.g. `PasswordVisualTransformation()`.
 * @param trailing an optional slot at the end of the field: a `WeaveIconButton(ground = false)` (show password, clear)
 *   or a short unit ("kg"). It gets a square touch target and does not make the field taller.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    mono: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = Weave.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val borderTarget = when {
        error != null -> c.danger
        focused -> c.focusRing
        else -> c.border
    }
    val textColor = if (enabled) c.text else c.textDisabled
    val style = (if (mono) Weave.type.mono else Weave.type.body).copy(color = textColor)
    val shape = Weave.shapes.control
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveVisible(label) { WeaveText(it, style = Weave.type.label, color = c.textSecondary) }
        val cursor = rememberFieldCursor(value)
        BasicTextField(
            value = cursor.value(value),
            onValueChange = { cursor.change(it, onValueChange) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            textStyle = style,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            visualTransformation = visualTransformation,
            interactionSource = source,
            cursorBrush = SolidColor(c.focusRing),
            decorationBox = { inner ->
                // One border: the resting hairline grows and turns the focus (or danger) colour in place.
                WeaveSurface(
                    Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
                    shape = shape,
                    ground = c.surface,
                    border = borderTarget,
                    borderWidth = if (focused || error != null) Weave.space.space05 else Dp.Hairline,
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    // The insets belong to the parts, not the row: a trailing button reaches the field's edges with its
                    // whole touch target and leaves the field's height alone.
                    Row(
                        Modifier.fillMaxWidth().padding(start = Weave.space.space3),
                        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    ) {
                        WeaveVisible(leadingIcon) {
                            WeaveIcon(it, contentDescription = null, Modifier.padding(top = Weave.space.space3, end = Weave.space.space2, bottom = Weave.space.space3), tint = c.textSecondary, size = Weave.size.iconSm)
                        }
                        Box(Modifier.weight(1f).padding(top = Weave.space.space3, end = Weave.space.space3, bottom = Weave.space.space3)) {
                            // The placeholder leaves in the frame the first character lands: it never fades over typed text.
                            if (value.isEmpty() && placeholder != null) {
                                WeaveText(placeholder, style = style, color = c.textTertiary, maxLines = 1)
                            }
                            inner()
                        }
                        WeaveVisible(trailing) { slot ->
                            WeaveSurface(
                                Modifier.sizeIn(minWidth = Weave.size.touchMin, minHeight = Weave.size.touchMin),
                                contentColor = if (enabled) c.textSecondary else c.textDisabled,
                                contentAlignment = Alignment.Center,
                            ) { slot() }
                        }
                    }
                }
            },
        )
        WeaveVisible(error ?: helper) {
            WeaveText(it, style = Weave.type.caption, color = if (error != null) c.danger else c.textSecondary)
        }
    }
}

@Preview
@Composable
private fun WeaveTextFieldPreview() {
    WeavePreview { WeaveTextField("", {}, label = "Title", placeholder = "What needs doing?", helper = "Keep it short") }
}
