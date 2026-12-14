package com.muthukumar.weave.components

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A password field: a [WeaveTextField] whose text is masked, with an eye button that shows or hides it.
 *
 * The dots and the plain text are the same field, so switching keeps the text, cursor, selection and focus; the
 * keyboard stays the password type either way and never learns the word. While the password is hidden it is never
 * exposed to accessibility (the field is a password node with masked text), and cannot be copied. The plain text
 * lasts only while the eye is open: it masks again when the field leaves the screen, when the app goes to the
 * background, and after a configuration change such as rotation. With [newPassword] it is an autofill
 * "new password" field; nothing else is drawn (password strength is a separate component).
 *
 * Use the caller's validation (a form's touched state) to pass [error]; the field shows it but does not decide when.
 *
 * @param value the password text.
 * @param onValueChange called with the new password text.
 * @param modifier applied to the column.
 * @param label a label above the field; also the field's screen-reader name. Null for no visible label.
 * @param placeholder shown while the field is empty.
 * @param helper a hint under the field.
 * @param error an error under the field; replaces [helper] visually and turns the field danger.
 * @param enabled false greys the field and its eye button out and blocks input.
 * @param newPassword true marks the field as a new password for autofill (ContentType.NewPassword).
 * @param keyboardActions what the IME action does.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["password", "show password", "hide password", "sign in", "new password", "passcode"],
)
@Composable
public fun WeavePasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = "Password",
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    newPassword: Boolean = false,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val c = Weave.colors
    // Plain only while the eye is open; remember (not rememberSaveable) hides it again after rotation.
    var shown by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val requester = remember { FocusRequester() }
    val owner = LocalContext.current.findLifecycleOwner()
    if (owner != null) {
        DisposableEffect(owner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) shown = false
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
    }
    val transformation: VisualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation()
    val description = if (shown) "Hide password" else "Show password"
    WeaveTextFieldCore(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        helper = helper,
        error = error,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        keyboardActions = keyboardActions,
        visualTransformation = transformation,
        trailing = {
            WeaveIconButton(
                icon = if (shown) Weave.icons.hidden else Weave.icons.visible,
                contentDescription = description,
                onClick = {
                    val wasFocused = focused
                    shown = !shown
                    if (wasFocused) requester.requestFocus()
                },
                modifier = Modifier.focusProperties { canFocus = false }.testTag(PASSWORD_EYE_TAG),
                enabled = enabled,
                tint = if (enabled) c.textSecondary else c.textDisabled,
                ground = false,
            )
        },
        contentType = if (newPassword) ContentType.NewPassword else ContentType.Password,
        interactionSource = source,
        focusRequester = requester,
    )
}

/** The eye button's tag for hit-target and state tests. */
internal const val PASSWORD_EYE_TAG = "weave-password-eye"

private fun Context.findLifecycleOwner(): LifecycleOwner? {
    var context: Context? = this
    while (context != null) {
        if (context is LifecycleOwner) return context
        context = (context as? ContextWrapper)?.baseContext
    }
    return null
}

@Preview
@Composable
private fun WeavePasswordFieldPreview() {
    WeavePreview { WeavePasswordField("hunter2", {}, helper = "At least 8 characters") }
}

@Preview
@Composable
private fun WeavePasswordFieldErrorPreview() {
    WeavePreview { WeavePasswordField("abc", {}, error = "That password is too short") }
}
