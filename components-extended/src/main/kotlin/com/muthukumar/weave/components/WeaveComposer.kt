package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveBasicField
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveInteractive

/**
 * The message composer of a chat screen: a rounded field that grows with its lines, a leading add
 * button, an optional context chip above the text, and a primary circle whose icon cross-fades between voice
 * (empty), send (has text) and stop (a reply is running). The circle and its ground stay where they are.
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
    busy: Boolean = false,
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
    val circleInk = if (canAct) c.onPrimary else c.textDisabled
    var focused by remember { mutableStateOf(false) }
    var cursor by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val fieldValue = if (cursor.text == text) cursor else cursor.copy(text = text, selection = TextRange(text.length.coerceAtMost(cursor.selection.end)))
    WeaveSurface(
        modifier.fillMaxWidth().animateContentSize(motion.gentle()),
        shape = Weave.shapes.container,
        ground = c.surface,
        border = if (focused) c.focusRing else c.border,
        borderWidth = if (focused) Weave.stroke.focus else Dp.Hairline,
        propagateMinConstraints = true,
    ) {
    Column(Modifier.padding(Weave.space.space2), verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveVisible(contextLabel) { label ->
            WeaveChip(
                text = label,
                selected = false,
                onClick = onRemoveContext,
                icon = Weave.icons.file,
                onRemove = onRemoveContext,
            )
        }
        Row(verticalAlignment = Alignment.Bottom) {
            WeaveVisible(onAdd) { WeaveIconButton(Weave.icons.add, "Add", it, ground = false, tint = c.textSecondary) }
            Box(Modifier.weight(1f).heightIn(min = Weave.size.touchMin).padding(horizontal = Weave.space.space2, vertical = Weave.space.space3)) {
                if (text.isEmpty()) WeaveText(placeholder, Modifier.weaveHidden(), color = c.textTertiary, maxLines = 1)
                WeaveBasicField(
                    value = fieldValue,
                    onValueChange = { next ->
                        cursor = next
                        if (next.text != text) onTextChange(next.text)
                    },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                    style = Weave.type.body,
                    color = c.text,
                    singleLine = false,
                    maxLines = 6,
                    semanticLabel = placeholder,
                )
            }
            val source = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(Weave.size.touchMin)
                    .testTag(COMPOSER_ACTION_TAG)
                    .weaveInteractive(
                        WeaveAction.Click({
                            when {
                                busy -> onStop()
                                voice -> onVoice()
                                else -> onSend()
                            }
                        }, label = primaryLabel),
                        source,
                        enabled = canAct,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                WeaveSurface(
                    Modifier.size(Weave.space.space10),
                    shape = Weave.shapes.pill,
                    ground = if (canAct) c.primary else c.controlGround,
                    contentColor = circleInk,
                    contentAlignment = Alignment.Center,
                    interaction = remember(source) { WeaveInteraction(source, WeaveIndication.PressScale, pressScale = 0.90f) },
                ) {
                    AnimatedContent(
                        targetState = primaryIcon to primaryLabel,
                        modifier = Modifier.size(Weave.size.iconSm),
                        transitionSpec = { motion.fadeThrough() },
                        contentAlignment = Alignment.Center,
                        label = "weave-composer-action",
                    ) { (icon, label) ->
                        WeaveIcon(icon, contentDescription = label, size = Weave.size.iconSm)
                    }
                }
            }
        }
    }
    }
}

/** The tag of the trailing primary action (voice, send or stop). */
internal const val COMPOSER_ACTION_TAG = "weave-composer-action"

@Preview
@Composable
private fun WeaveComposerPreview() {
    WeavePreview { WeaveComposer("", {}, {}, onVoice = {}, onAdd = {}) }
}
