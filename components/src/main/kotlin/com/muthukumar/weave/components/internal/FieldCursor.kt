package com.muthukumar.weave.components.internal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** The cursor of a field whose caller keeps only the text. It starts after the text. */
@Composable
internal fun rememberFieldCursor(text: String): FieldCursor = remember { FieldCursor(text) }

/** Keeps a plain-string field's selection and the keyboard's composition between the caller's text updates. */
@Stable
internal class FieldCursor(text: String) {
    private var last by mutableStateOf(TextFieldValue(text, TextRange(text.length)))

    /** The text right now, also what was typed since the last composition. */
    val text: String get() = heard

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
