package com.muthukumar.weave.templates

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveFullScreenSheet
import com.muthukumar.weave.components.WeaveForm
import com.muthukumar.weave.components.WeaveFormState
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveFormField
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The accessibility-only announcement made once when saving starts. */
private const val SAVING_LABEL = "Saving"

/** The focus and keyboard controllers of the sheet's own window, captured from inside its content. */
private class FormChrome {
    var focus: FocusManager? = null
    var keyboard: SoftwareKeyboardController? = null
}

/**
 * A full-screen form: [WeaveFullScreenSheet] with a title, one save action and a [WeaveForm] scroll body, plus a
 * danger discard dialog when closing with unsaved work.
 *
 * Use it for creating or editing one thing in several fields, with validation and pickers of its own. The template
 * puts finished parts together and adds no look of its own: the sheet owns the close button, title, save action,
 * scrolling and motion, [WeaveForm] owns spacing, the error summary and validation focus, and [WeaveDialog] owns the
 * discard prompt. The sheet is the only scroll container; the form adds no padding and must not be wrapped in
 * another scroll in [content].
 *
 * **Saving.** Save first runs [WeaveFormState.validateAll] and only calls [onSave] when the form is valid; a failed
 * validation opens [WeaveForm]'s summary and focuses the first invalid field without calling [onSave]. While [saving]
 * is true the action shows its loading state, the close button, system Back and the discard prompt are refused, the
 * fields cannot be focused or tapped but stay readable and keep their text, and a screen reader hears "Saving" once.
 * Two quick taps on Save call [onSave] once. The button locks for the system double-tap time after a tap, and the
 * loading button ignores taps while [saving] is true; the template does not wait for [saving] to rise before
 * releasing that lock, so a caller that sets [saving] 200 ms later is still protected, a caller that never sets it
 * gets Save back after the same short lock, and a failed save that sets [saving] true then false can be tried again
 * once it is false and the short tap lock has passed, as long as the screen is still open. [saving] is the only way
 * the template tells these apart: it never infers success or failure from closing, and it never calls [onSave]
 * while [saving] is true.
 *
 * **Closing.** The X button and system Back go through one path: with [dirty] false [onDismiss] is called at once;
 * with [dirty] true the danger dialog titled [discardTitle] opens first, after hiding the keyboard, and only its
 * "Discard" action calls [onDismiss], once. "Cancel", the scrim and Back inside the dialog close only the dialog and
 * return to the form with its focus and text as they were. If [dirty] turns false, [saving] turns true or [visible]
 * turns false while the dialog is open, the dialog leaves with its motion and nothing is called twice. A second tap
 * during an exit, or on two quick taps on the close button, acts once.
 *
 * **Opening, closing and resetting.** Opening and closing are [WeaveFullScreenSheet]'s motion. While it closes, the
 * content stays as it was: the template never resets the form, clears errors or jumps when [visible] turns false.
 * Call [WeaveFormState.reset] yourself, either after the sheet has finished closing or just before the next opening;
 * never inside [onDismiss] while the sheet is still animating away. With [visible] false from the start nothing is
 * composed and nothing takes focus.
 *
 * **Saved state.** The form's text is saved by [rememberWeaveFormState]; the open discard dialog is saved by this
 * template, so both survive rotation and process death. A sheet reopened after a process restore shows the restored
 * dialog over the restored form.
 *
 * @param visible whether the sheet shows; set false in [onDismiss] to drop it away.
 * @param title the sheet's title, heading and pane title; it ellipsizes in one line when space is tight.
 * @param form the form state from [rememberWeaveFormState]; its fields are built in [content] with
 *   `Modifier.weaveFormField(field)`.
 * @param onSave called by the Save action after [form] validated, once; usually starts the work and sets
 *   [saving] true. Never called while [saving] is true.
 * @param onDismiss called when the sheet may close: immediately by X or Back when [dirty] is false, or by "Discard"
 *   in the discard dialog when it is true; never called during saving.
 * @param modifier applied to the sheet panel.
 * @param saveText the Saving action's label, a verb ("Save", "Create"); it stays whole at large text sizes.
 * @param saving true while the caller is saving: the action loads, dismissal is refused and the fields cannot be
 *   edited until the caller sets it false or closes the screen.
 * @param dirty true when the form has unsaved changes: closing asks before discarding.
 * @param discardTitle the discard dialog's question; also its heading and pane title.
 * @param content the fields, in screen order, built with `WeaveForm`'s rules: no extra scroll and no extra padding.
 */
@WeaveTemplate(
    WeaveTemplateKind.Form,
    since = "0.2.0",
    keywords = ["form", "create", "edit", "save", "discard changes", "validation", "new task", "entry"],
)
@Composable
public fun WeaveFormScreen(
    visible: Boolean,
    title: String,
    form: WeaveFormState,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    saveText: String = "Save",
    saving: Boolean = false,
    dirty: Boolean = false,
    discardTitle: String = "Discard changes?",
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val chrome = remember { FormChrome() }
    val doubleTapTime = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var discardOpen by rememberSaveable { mutableStateOf(false) }
    var dismissLocked by remember { mutableStateOf(false) }
    val latestVisible by rememberUpdatedState(visible)
    val latestSaving by rememberUpdatedState(saving)
    val latestDirty by rememberUpdatedState(dirty)
    val latestSave by rememberUpdatedState(onSave)
    val latestDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (!visible) {
            discardOpen = false
            dismissLocked = false
        }
    }
    val dialogVisible = discardOpen && visible && dirty && !saving
    LaunchedEffect(dialogVisible) {
        if (!dialogVisible && discardOpen) discardOpen = false
    }

    val finishDismiss: () -> Unit = {
        if (latestVisible && !latestSaving && !dismissLocked) {
            dismissLocked = true
            latestDismiss()
            scope.launch {
                delay(doubleTapTime)
                if (latestVisible) dismissLocked = false
            }
        }
    }
    val requestClose: () -> Unit = {
        if (latestVisible && !latestSaving) {
            if (latestDirty) {
                if (!discardOpen) {
                    chrome.keyboard?.hide()
                    discardOpen = true
                }
            } else {
                finishDismiss()
            }
        }
    }
    val save: () -> Unit = {
        if (latestVisible && !latestSaving && form.validateAll()) {
            latestSave()
        }
    }

    WeaveFullScreenSheet(
        visible = visible,
        onDismiss = requestClose,
        title = title,
        actionText = saveText,
        onAction = save,
        modifier = modifier,
        actionLoading = saving,
    ) {
        val sheetFocus = LocalFocusManager.current
        val sheetKeyboard = LocalSoftwareKeyboardController.current
        chrome.focus = sheetFocus
        chrome.keyboard = sheetKeyboard
        var fieldFocused by remember { mutableStateOf(false) }
        LaunchedEffect(saving) {
            if (saving) sheetFocus.clearFocus(force = true)
        }
        LaunchedEffect(saving, fieldFocused) {
            if (saving && fieldFocused) sheetFocus.clearFocus(force = true)
        }
        // Nothing a caller does through a semantics action may change the text while saving.
        LaunchedEffect(saving) {
            if (!saving) return@LaunchedEffect
            val held = form.fields.map { it to it.value }
            snapshotFlow { held.map { (field, value) -> field.value != value } }.collect { changed ->
                if (changed.any { it }) {
                    for ((field, value) in held) if (field.value != value) field.value = value
                }
            }
        }
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .focusGroup()
                    .focusProperties { onEnter = { if (saving) cancelFocusChange() } }
                    .onFocusChanged { fieldFocused = it.hasFocus },
            ) {
                WeaveForm(form, Modifier.fillMaxWidth()) { content() }
            }
            if (saving) {
                // Taps must not reach the fields; a drag still scrolls the form around it.
                Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
                Box(
                    Modifier
                        .size(0.dp)
                        .clearAndSetSemantics {
                            contentDescription = SAVING_LABEL
                            liveRegion = LiveRegionMode.Polite
                        },
                )
            }
        }
    }

    WeaveDialog(
        visible = dialogVisible,
        onDismiss = { discardOpen = false },
        title = discardTitle,
        confirmText = "Discard",
        onConfirm = {
            if (dialogVisible) {
                discardOpen = false
                finishDismiss()
            }
        },
        dismissText = "Cancel",
        danger = true,
    )
}

@Preview
@Composable
private fun WeaveFormScreenPreview() {
    WeavePreview {
        val form = rememberWeaveFormState()
        val title = form.field("title") { if (it.isBlank()) "Give the task a title" else null }
        WeaveFormScreen(
            visible = true,
            title = "New task",
            form = form,
            onSave = {},
            onDismiss = {},
            dirty = true,
        ) {
            WeaveTextField(
                title.value,
                { title.value = it },
                Modifier.weaveFormField(title),
                label = "Title",
                placeholder = "What needs doing?",
                error = title.error,
            )
            WeaveSwitch(false, {}, label = "Remind me")
        }
    }
}
