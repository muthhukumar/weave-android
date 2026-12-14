package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive

/** The look of a [WeaveButton], from most to least emphasis. */
public enum class WeaveButtonKind {
    /** The one main action on a screen: solid `primary` fill. */
    Primary,

    /** An alternative action: outlined. */
    Secondary,

    /** A soft accent fill, for actions that matter but are not the main one. */
    Tonal,

    /**
     * A plain text button, no fill and no underline: every low-emphasis action ("Cancel", "Add task", "See all").
     * `WeaveLink` is only for text that opens a web page or a reference, never for an action.
     */
    Text,

    /** The final step of a destructive action, in a confirmation: solid `danger` fill. */
    Danger,

    /** Starts a destructive action from a top bar or a row: `danger` text with no fill. The confirmation uses [Danger]. */
    DangerText,
}
/** How big a [WeaveButton] looks. Every size takes taps on the full touch target. */
public enum class WeaveButtonSize {
    /**
     * For use inside rows, bars, banners and cards: a compact 28dp button in the caption style, centred in its touch
     * target, which the layout keeps free.
     */
    Small,

    /** The standard button, as tall as the touch target. */
    Medium,
}
/**
 * A button with a label and an optional leading icon, in the theme's button shape. Pressing shrinks the
 * button's shape (not its label) and spreads a ripple in the label colour; the two text kinds only ripple;
 * disabled buttons get a muted fill; while [loading] the label swaps for a spinner and taps are ignored.
 *
 * @param text the label, a short verb ("Save", "Delete project").
 * @param onClick called on tap.
 * @param modifier applied to the button.
 * @param kind the emphasis; one [WeaveButtonKind.Primary] per screen.
 * @param enabled false greys the button out and ignores taps; changes cross-fade.
 * @param loading true shows a spinner in place of the label and ignores taps; changes fade through.
 * @param fullWidth true stretches the button to the width of its container (sheet and form CTAs).
 * @param icon an optional leading icon from `Weave.icons`.
 * @param size [WeaveButtonSize.Small] for a compact button in a row, banner or card; its touch target stays full size.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: WeaveButtonKind = WeaveButtonKind.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    fullWidth: Boolean = false,
    icon: ImageVector? = null,
    size: WeaveButtonSize = WeaveButtonSize.Medium,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val fill: Color
    val content: Color
    val outline: Color
    when (kind) {
        WeaveButtonKind.Primary -> { fill = c.primary; content = c.onPrimary; outline = Color.Transparent }
        WeaveButtonKind.Secondary -> { fill = Color.Transparent; content = c.text; outline = c.border }
        WeaveButtonKind.Tonal -> { fill = c.accentSubtle; content = c.accentText; outline = Color.Transparent }
        WeaveButtonKind.Text -> { fill = Color.Transparent; content = c.accentText; outline = Color.Transparent }
        WeaveButtonKind.Danger -> { fill = c.danger; content = c.onDanger; outline = Color.Transparent }
        WeaveButtonKind.DangerText -> { fill = Color.Transparent; content = c.danger; outline = Color.Transparent }
    }
    val textOnly = kind == WeaveButtonKind.Text || kind == WeaveButtonKind.DangerText
    val indication = if (textOnly) WeaveIndication.TonalRipple else WeaveIndication.PressScale
    val solid = fill != Color.Transparent
    val small = size == WeaveButtonSize.Small
    val touch = Weave.size.touchMin
    val compact = Weave.space.space6 + Weave.space.space1
    val source = remember { MutableInteractionSource() }
    WeaveSurface(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .sizeIn(minWidth = touch, minHeight = touch)
            .weaveInteractive(WeaveAction.Click(onClick), source, enabled && !loading)
            // The gap above and below a small button belongs to it: it takes the tap but draws nothing.
            .padding(vertical = if (small) (touch - compact) / 2 else Weave.space.space0),
        interaction = remember(source, indication) { WeaveInteraction(source, indication) },
        shape = Weave.shapes.button,
        ground = if (enabled || !solid) fill else c.surfaceRaised,
        contentColor = if (enabled) content else c.textDisabled,
        border = if (enabled || outline == Color.Transparent) outline else c.border,
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(loading, if (small) Modifier.padding(horizontal = Weave.space.space3, vertical = Weave.space.space1) else Modifier.padding(horizontal = Weave.space.space5), transitionSpec = { motion.fadeThrough() }, label = "weave-button-loading") { busy ->
            if (busy) {
                WeaveSpinner(Modifier.semantics { contentDescription = text }, color = Weave.contentColor, size = Weave.size.iconSm)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (small) Weave.space.space1 else Weave.space.space2)) {
                    WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) }
                    WeaveText(text, style = if (small) Weave.type.caption else Weave.type.label, maxLines = 1)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveButtonPreview() {
    WeavePreview { WeaveButton("Save", onClick = {}) }
}

@Preview
@Composable
private fun WeaveButtonTextPreview() {
    WeavePreview { WeaveButton("Add task", onClick = {}, kind = WeaveButtonKind.Text, icon = Weave.icons.add, size = WeaveButtonSize.Small) }
}

@Preview
@Composable
private fun WeaveButtonDangerTextPreview() {
    WeavePreview { WeaveButton("Empty", onClick = {}, kind = WeaveButtonKind.DangerText) }
}
