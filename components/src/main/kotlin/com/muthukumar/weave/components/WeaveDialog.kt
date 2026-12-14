package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.OverlayWindow
import com.muthukumar.weave.components.internal.ScrimAndPanel
import com.muthukumar.weave.components.internal.keepTaps

/**
 * A centred dialog over a scrim: title, body text or custom content, an optional "don't ask again"
 * checkbox, and two equal buttons (dismiss outlined, confirm filled). It settles up from just under full size
 * as it fades in, and leaves the same way.
 *
 * For short confirmations and destructive alerts with one or two actions, never for typing: forms go in a
 * [WeaveFullScreenSheet], light choices in a [WeaveSheet].
 *
 * @param visible whether it shows.
 * @param onDismiss called on scrim tap, back, or the dismiss button.
 * @param title the question or statement.
 * @param modifier applied to the dialog card.
 * @param text the body.
 * @param confirmText the confirm button's label; null hides it.
 * @param onConfirm called by the confirm button.
 * @param dismissText the dismiss button's label; null hides it.
 * @param danger true makes the confirm button destructive.
 * @param checkboxLabel shows a checkbox with this label.
 * @param checked the checkbox state.
 * @param onCheckedChange called when the checkbox changes.
 * @param content optional custom content under the text.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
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
    content: (@Composable () -> Unit)? = null,
) {
    val motion = Weave.motion.dialog()
    val haptics = Weave.haptics
    OverlayWindow(visible, onDismiss) { state ->
        ScrimAndPanel(state, onDismiss, Alignment.Center, motion) {
            WeaveSurface(
                modifier
                    .padding(Weave.space.screenGutter)
                    .widthIn(max = Weave.space.space18 * 6)
                    .keepTaps(),
                shape = Weave.shapes.dialog,
                ground = Weave.colors.surfaceOverlay,
                lift = WeaveLift.Overlay,
                propagateMinConstraints = true,
            ) {
            Column(Modifier.padding(Weave.space.space5), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveText(title, style = Weave.type.titleSmall)
                WeaveVisible(text) { WeaveText(it, style = Weave.type.callout, color = Weave.colors.textSecondary) }
                WeaveVisible(content) { it() }
                WeaveVisible(checkboxLabel) { WeaveCheckbox(checked, onCheckedChange, label = it) }
                // Two equal buttons side by side: dismiss outlined, confirm filled.
                Row(Modifier.fillMaxWidth().padding(top = Weave.space.space2), horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveVisible(dismissText, Modifier.weight(1f)) { WeaveButton(it, onDismiss, kind = WeaveButtonKind.Secondary, fullWidth = true) }
                    WeaveVisible(confirmText, Modifier.weight(1f)) {
                        WeaveButton(it, { if (danger) haptics.reject(); onConfirm() }, kind = if (danger) WeaveButtonKind.Danger else WeaveButtonKind.Primary, fullWidth = true)
                    }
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
