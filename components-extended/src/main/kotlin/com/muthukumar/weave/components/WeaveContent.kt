package com.muthukumar.weave.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * The message composer of a chat screen: a rounded field that grows with its lines, a leading add
 * button, an optional context chip above the text, and a primary circle that morphs between voice
 * (empty), send (has text) and stop (a reply is running).
 *
 * @param text the draft.
 * @param onTextChange called with the new draft.
 * @param onSend called by the send circle.
 * @param modifier applied to the composer.
 * @param placeholder shown while the draft is empty.
 * @param busy true while a reply runs: the circle becomes stop.
 * @param onStop called by the stop circle.
 * @param onVoice when given, an empty draft shows a voice circle that calls it.
 * @param onAdd when given, shows a leading add button (attach files, photos).
 * @param contextLabel an attached context shown as a chip ("design.pdf").
 * @param onRemoveContext removes the context chip.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveComposer(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Message",
    @WeaveAnimated busy: Boolean = false,
    onStop: () -> Unit = {},
    onVoice: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
    contextLabel: String? = null,
    onRemoveContext: () -> Unit = {},
) {
    val c = Weave.colors
    val motion = Weave.motion
    val voice = onVoice != null && text.isBlank() && !busy
    val primaryIcon = when {
        busy -> Weave.icons.stop
        voice -> Weave.icons.mic
        else -> Weave.icons.send
    }
    val primaryLabel = when {
        busy -> "Stop"
        voice -> "Voice"
        else -> "Send"
    }
    val canAct = busy || voice || text.isNotBlank()
    val circle by snappyColor(if (canAct) c.primary else c.controlGround, "weave-composer-circle")
    val circleInk by snappyColor(if (canAct) c.onPrimary else c.textDisabled, "weave-composer-ink")
    Column(
        modifier
            .fillMaxWidth()
            .clip(Weave.shapes.container)
            .background(c.surface)
            .animateContentSize(motion.gentle())
            .padding(Weave.space.space2),
        verticalArrangement = Arrangement.spacedBy(Weave.space.space1),
    ) {
        WeaveVisible(contextLabel) { label ->
            Row(
                Modifier.clip(Weave.shapes.pill).background(c.controlGround).padding(start = Weave.space.space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeaveIcon(Weave.icons.file, null, tint = c.textSecondary, size = Weave.size.iconSm)
                WeaveText(label, Modifier.padding(start = Weave.space.space1), style = Weave.type.caption, maxLines = 1)
                WeaveIconButton(Weave.icons.close, "Remove $label", onRemoveContext, ground = false, tint = c.textSecondary)
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            WeaveVisible(onAdd) { WeaveIconButton(Weave.icons.add, "Add", it, ground = false, tint = c.textSecondary) }
            Box(Modifier.weight(1f).heightIn(min = Weave.size.touchMin).padding(horizontal = Weave.space.space2, vertical = Weave.space.space3)) {
                WeaveText(placeholder, color = if (text.isEmpty()) c.textTertiary else Color.Transparent, maxLines = 1)
                BasicTextField(
                    text, onTextChange, Modifier.fillMaxWidth(),
                    textStyle = Weave.type.body.copy(color = c.text), maxLines = 6, cursorBrush = SolidColor(c.focusRing),
                )
            }
            // The whole touch target takes the tap; the press and ripple stay inside the circle.
            val source = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(Weave.size.touchMin)
                    .clickable(source, indication = null, enabled = canAct, onClickLabel = primaryLabel, role = Role.Button) {
                        when {
                            busy -> onStop()
                            voice -> onVoice?.invoke()
                            else -> onSend()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(Weave.space.space10).weavePress(source, Weave.shapes.pill, ink = circleInk, ground = circle), contentAlignment = Alignment.Center) {
                    WeaveIcon(primaryIcon, contentDescription = primaryLabel, tint = circleInk, size = Weave.size.iconSm)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveComposerPreview() {
    WeavePreview { WeaveComposer("", {}, {}, onVoice = {}, onAdd = {}) }
}
