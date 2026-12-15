package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveOverlayWindow
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrimAndPanel
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.keepTaps
import com.muthukumar.weave.rememberWhileOpen
import com.muthukumar.weave.weaveHeading

/**
 * A centred dialog over a scrim: an optional icon, a title, body text or custom content, an optional "don't ask
 * again" checkbox, and two buttons (dismiss outlined, confirm filled). It settles up from just under full size as
 * it fades in, and leaves the same way.
 *
 * For short confirmations and destructive alerts with one or two actions, never for typing: forms go in a
 * [WeaveFullScreenSheet], light choices in a [WeaveSheet].
 *
 * While [confirmLoading] the dialog cannot be left: the scrim, system Back and the dismiss button do nothing, the
 * checkbox is disabled, and the confirm button shows the spinner [WeaveButton] draws without changing width. When
 * the work finishes without closing the dialog (an error), everything works again. Body text longer than the window
 * scrolls while the title and the buttons stay in place, and two labels that no longer fit side by side stack
 * instead of being cut. The [icon] is decoration: a screen reader skips it and hears the title, as the dialog's
 * heading and its pane title, once when the dialog opens.
 *
 * @param visible whether it shows.
 * @param onDismiss called on scrim tap, back, or the dismiss button.
 * @param title the question or statement; also the window's pane title.
 * @param modifier applied to the dialog card.
 * @param text the body.
 * @param confirmText the confirm button's label; null hides it.
 * @param onConfirm called by the confirm button.
 * @param dismissText the dismiss button's label; null hides it.
 * @param danger true makes the confirm button destructive, and tints [icon] red.
 * @param checkboxLabel shows a checkbox with this label.
 * @param checked the checkbox state.
 * @param onCheckedChange called when the checkbox changes.
 * @param confirmEnabled false greys the confirm button out until the dialog can be answered.
 * @param confirmLoading true shows the confirm button working and holds the dialog open: nothing dismisses it except
 *   the caller setting [visible] to false. The button keeps its width.
 * @param icon a decorative icon from `Weave.icons`, drawn above the title in the accent colour (red when [danger]); the
 *   title and [text] are then centred under it;
 *   null leaves it out, and it animates in and out.
 * @param content optional custom content under the text.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0", keywords = ["dialog", "alert", "confirm", "delete", "prompt", "modal"])
@WeaveChanged("0.2.0", "Adds an icon, a disabled or loading confirm that holds the dialog open, sheet padding, a heading title, and a body that scrolls when it outgrows the window")
@Composable
public fun WeaveDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    confirmText: String? = "OK",
    onConfirm: () -> Unit = {},
    dismissText: String? = "Cancel",
    danger: Boolean = false,
    checkboxLabel: String? = null,
    checked: Boolean = false,
    onCheckedChange: (Boolean) -> Unit = {},
    confirmEnabled: Boolean = true,
    confirmLoading: Boolean = false,
    icon: ImageVector? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val motion = Weave.motion.dialog()
    // A caller usually clears the title, the text, the icon or `danger` in the same frame as `visible = false`: what
    // the dialog was showing stays on screen until its window has gone.
    val live = DialogLook(
        title, text, confirmText, dismissText, danger, confirmLoading, confirmEnabled, checkboxLabel, checked, icon, content,
    )
    val shown = rememberWhileOpen(visible, live) ?: live
    WeaveOverlayWindow(
        visible,
        onDismiss,
        dismissOnBack = !confirmLoading,
        paneTitle = shown.title.takeIf { it.isNotBlank() },
    ) { transition ->
        WeaveScrimAndPanel(transition, if (shown.loading) null else onDismiss, Alignment.Center, motion) {
            WeaveSurface(
                modifier
                    .padding(Weave.space.screenGutter)
                    .widthIn(max = Weave.size.dialogMaxWidth)
                    .keepTaps(),
                shape = Weave.shapes.dialog,
                ground = Weave.colors.surfaceOverlay,
                lift = WeaveLift.Overlay,
                propagateMinConstraints = true,
            ) {
                Column(Modifier.padding(Weave.space.sheetInset)) {
                    // The icon's own gap belongs to it, so it comes and goes with the icon.
                    WeaveVisible(shown.icon) { image ->
                        Box(
                            Modifier.fillMaxWidth().padding(bottom = Weave.space.space3),
                            contentAlignment = Alignment.Center,
                        ) {
                            WeaveIcon(
                                image,
                                contentDescription = null,
                                tint = if (shown.danger) Weave.colors.dangerText else Weave.colors.accentText,
                                size = Weave.size.iconXl,
                            )
                        }
                    }
                    // Under an icon the words are centred like it; without one they start at the edge.
                    val align = if (shown.icon != null) TextAlign.Center else TextAlign.Start
                    WeaveText(shown.title, Modifier.fillMaxWidth().weaveHeading(), style = Weave.type.titleSmall, textAlign = align)
                    // What may outgrow the window scrolls; the title above and the buttons below stay where they are.
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        WeaveVisible(shown.text) { body ->
                            WeaveText(
                                body,
                                Modifier.fillMaxWidth().padding(top = Weave.space.space3),
                                style = Weave.type.callout,
                                color = Weave.colors.textSecondary,
                                textAlign = align,
                            )
                        }
                        WeaveVisible(shown.content) { extra ->
                            Box(Modifier.padding(top = Weave.space.space3)) { extra() }
                        }
                        WeaveVisible(shown.checkboxLabel) { label ->
                            WeaveCheckbox(
                                shown.checked,
                                onCheckedChange,
                                Modifier.padding(top = Weave.space.space3),
                                label = label,
                                enabled = !shown.loading,
                            )
                        }
                    }
                    DialogButtons(
                        dismissText = shown.dismissText,
                        confirmText = shown.confirmText,
                        confirmEnabled = shown.confirmEnabled,
                        loading = shown.loading,
                        danger = shown.danger,
                        // A second quick tap lands on a dialog that is already leaving: it must not delete twice.
                        onDismiss = { if (visible) onDismiss() },
                        onConfirm = { if (visible) onConfirm() },
                        modifier = Modifier.padding(top = Weave.space.space3 + Weave.space.space2),
                    )
                }
            }
        }
    }
}

/** What the dialog is showing, kept as one value so a closing dialog keeps all of it, nulls included. */
private data class DialogLook(
    val title: String,
    val text: String?,
    val confirmText: String?,
    val dismissText: String?,
    val danger: Boolean,
    val loading: Boolean,
    val confirmEnabled: Boolean,
    val checkboxLabel: String?,
    val checked: Boolean,
    val icon: ImageVector?,
    val content: (@Composable () -> Unit)?,
)

/**
 * The dialog's buttons: side by side at equal width when both labels fit, otherwise one above the other with the
 * confirm on top, so a large font scale or a long label is never cut. A single button takes the whole width, and no
 * button leaves nothing at all.
 */
@Composable
private fun DialogButtons(
    dismissText: String?,
    confirmText: String?,
    confirmEnabled: Boolean,
    loading: Boolean,
    danger: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (dismissText == null && confirmText == null) return
    val haptics = Weave.haptics
    val gap = Weave.space.space2
    Layout(
        content = {
            if (dismissText != null) {
                WeaveButton(dismissText, onDismiss, kind = WeaveButtonKind.Secondary, enabled = !loading)
            }
            if (confirmText != null) {
                WeaveButton(
                    confirmText,
                    {
                        if (danger) haptics.reject()
                        onConfirm()
                    },
                    kind = if (danger) WeaveButtonKind.Danger else WeaveButtonKind.Primary,
                    enabled = confirmEnabled,
                    loading = loading,
                )
            }
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val width = constraints.maxWidth
        when (measurables.size) {
            0 -> layout(width, 0) {}
            1 -> {
                val button = measurables[0].measure(Constraints.fixedWidth(width))
                layout(width, button.height) { button.placeRelative(0, 0) }
            }
            else -> {
                val height = if (constraints.maxHeight == Constraints.Infinity) 0 else constraints.maxHeight
                // Each gets half: the longer label decides for both.
                val natural = measurables.maxOf { it.maxIntrinsicWidth(height) } * 2 + gapPx
                if (natural <= width) {
                    val cell = (width - gapPx) / 2
                    val both = measurables.map { it.measure(Constraints.fixedWidth(cell)) }
                    layout(width, both.maxOf { it.height }) {
                        both[0].placeRelative(0, 0)
                        both[1].placeRelative(cell + gapPx, 0)
                    }
                } else {
                    val both = measurables.map { it.measure(Constraints.fixedWidth(width)) }
                    val total = both[0].height + gapPx + both[1].height
                    layout(width, total) {
                        // The confirm action is the one in reach: it goes on top, the dismissal under it.
                        both[1].placeRelative(0, 0)
                        both[0].placeRelative(0, both[1].height + gapPx)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveDialogPreview() {
    WeavePreview { WeaveDialog(true, {}, "Delete project?", text = "Its 12 tasks go too.", confirmText = "Delete", danger = true) }
}

@Preview
@Composable
private fun WeaveDialogIconPreview() {
    WeavePreview { WeaveDialog(true, {}, "Delete project?", text = "Its 12 tasks go too.", confirmText = "Delete", danger = true, icon = Weave.icons.delete) }
}

@Preview
@Composable
private fun WeaveDialogLoadingPreview() {
    WeavePreview { WeaveDialog(true, {}, "Saving changes", text = "This takes a moment.", confirmText = "Save", confirmLoading = true) }
}
