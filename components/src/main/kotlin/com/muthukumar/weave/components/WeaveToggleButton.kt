package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A two-state button whose label says which state it is in: "Follow" becomes "Following", "Subscribe" becomes
 * "Subscribed", "Save" becomes "Saved". Off it is outlined, on it has the soft accent fill of a quiet action; the
 * label cross-fades and the button widens or narrows to the words it now shows, never clipping them.
 *
 * Use it for a relationship the person can undo at any time. Don't use it for a setting — that is [WeaveSwitch] — or
 * for a filter — that is [WeaveChip].
 *
 * @param text the label while it is off.
 * @param checked true for the "on" state.
 * @param onCheckedChange called with the state it is turning to: true for on, false for off.
 * @param modifier applied to the button.
 * @param checkedText the label while it is on; the default keeps [text] for both states.
 * @param icon an optional leading icon while it is off.
 * @param checkedIcon an optional leading icon while it is on; the default keeps [icon] for both states. Swaps with
 * `WeaveIcon`'s fade-through.
 * @param size how big it is, as on [WeaveButton].
 * @param enabled false greys it out and ignores taps.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.2.0", keywords = ["toggle", "follow", "subscribe", "save", "two states", "button"])
@Composable
public fun WeaveToggleButton(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedText: String = text,
    icon: ImageVector? = null,
    checkedIcon: ImageVector? = icon,
    size: WeaveButtonSize = WeaveButtonSize.Medium,
    enabled: Boolean = true,
) {
    val haptics = Weave.haptics
    val motion = Weave.motion
    val style = size.labelStyle()
    WeaveButtonChrome(
        action = WeaveAction.Toggle(
            checked,
            { on ->
                haptics.toggle(on)
                onCheckedChange(on)
            },
            Role.Button,
        ),
        look = if (checked) WeaveButtonKind.Tonal.look() else WeaveButtonKind.Secondary.look(),
        size = size,
        modifier = modifier,
        enabled = enabled,
        icon = if (checked) checkedIcon else icon,
    ) {
        AnimatedContent(checked, transitionSpec = { motion.fadeThrough() }, label = "weave-toggle-label") { on ->
            WeaveText(if (on) checkedText else text, style = style, maxLines = 1)
        }
    }
}

@Preview
@Composable
private fun WeaveToggleButtonPreview() {
    WeavePreview { WeaveToggleButton("Follow", checked = false, onCheckedChange = {}) }
}

@Preview
@Composable
private fun WeaveToggleButtonOnPreview() {
    WeavePreview { WeaveToggleButton("Follow", checked = true, onCheckedChange = {}, checkedText = "Following") }
}