package com.muthukumar.weave.components

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeavePreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The look of a [WeaveButton], from most to least emphasis. */
public enum class WeaveButtonKind {
    /** The one main action on a screen: solid `primary` fill. */
    Primary,

    /** An alternative action: outlined. */
    Secondary,

    /** A soft accent fill, for actions that matter but are not the main one. */
    Tonal,

    /** Text only, for low-emphasis actions ("Cancel", "Learn more"). */
    Text,

    /** A destructive action: solid `danger` fill. */
    Danger,
}

/**
 * A button with a label and an optional leading icon, in the theme's button shape. Pressing shrinks the
 * button's shape (not its label) and spreads a ripple in the label colour;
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
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: WeaveButtonKind = WeaveButtonKind.Primary,
    @WeaveAnimated enabled: Boolean = true,
    @WeaveAnimated loading: Boolean = false,
    fullWidth: Boolean = false,
    icon: ImageVector? = null,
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
    }
    val solid = fill != Color.Transparent
    val fillColor by snappyColor(if (enabled || !solid) fill else c.surfaceRaised, "weave-button-fill")
    val contentColor by snappyColor(if (enabled) content else c.textDisabled, "weave-button-content")
    val outlineColor by snappyColor(if (enabled || outline == Color.Transparent) outline else c.border, "weave-button-outline")
    Box(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = Weave.size.touchMin)
            .weaveTap(onClick, Weave.shapes.button, ink = contentColor, ground = fillColor, border = outlineColor, enabled = enabled && !loading)
            .padding(horizontal = Weave.space.space5),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(loading, transitionSpec = { motion.fadeThrough() }, label = "weave-button-loading") { busy ->
            if (busy) {
                WeaveSpinner(Modifier.semantics { contentDescription = text }, color = contentColor, size = Weave.size.iconSm)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, tint = contentColor, size = Weave.size.iconSm) }
                    WeaveText(text, style = Weave.type.label, color = contentColor, maxLines = 1)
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

/**
 * A round icon-only button on a control ground, at least the touch target in size. Use for toolbar
 * actions (close, back, more). Give every one a [contentDescription].
 *
 * @param icon a role from `Weave.icons`; changes fade through.
 * @param contentDescription what the button does, for screen readers ("Close").
 * @param onClick called on tap.
 * @param modifier applied to the button.
 * @param enabled false greys it out and ignores taps.
 * @param tint the icon colour; changes cross-fade.
 * @param ground false drops the round control ground (icon only, still the full touch target).
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveIconButton(
    @WeaveAnimated icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @WeaveAnimated enabled: Boolean = true,
    @WeaveAnimated tint: Color = Weave.colors.text,
    ground: Boolean = true,
) {
    val c = Weave.colors
    val groundColor by snappyColor(if (ground) c.controlGround else Color.Transparent, "weave-iconbutton-ground")
    val iconColor by snappyColor(if (enabled) tint else c.textDisabled, "weave-iconbutton-tint")
    val source = remember { MutableInteractionSource() }
    // The whole touch target takes the tap; the press and ripple stay inside the visible circle.
    Box(
        modifier
            .size(Weave.size.touchMin)
            .clickable(source, indication = null, enabled = enabled, onClickLabel = contentDescription, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(Weave.size.touchMin - Weave.space.space1).weavePress(source, Weave.shapes.pill, ink = iconColor, ground = groundColor),
            contentAlignment = Alignment.Center,
        ) {
            WeaveIcon(icon, contentDescription, tint = iconColor)
        }
    }
}

@Preview
@Composable
private fun WeaveIconButtonPreview() {
    WeavePreview { WeaveIconButton(Weave.icons.close, "Close", onClick = {}) }
}

/** One action of a [WeaveIconButtonPair]. */
@Immutable
public data class WeaveIconAction(val icon: ImageVector, val contentDescription: String, val onClick: () -> Unit)

/**
 * Two icon actions joined on one pill ground with a thin divider between them (e.g. undo / redo,
 * thumbs up / down). Each half is a full touch target.
 *
 * @param first the leading action.
 * @param second the trailing action.
 * @param modifier applied to the pair.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveIconButtonPair(first: WeaveIconAction, second: WeaveIconAction, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(Weave.shapes.pill).background(Weave.colors.controlGround, Weave.shapes.pill),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveIconButton(first.icon, first.contentDescription, first.onClick, ground = false)
        Box(Modifier.width(Dp.Hairline).size(Dp.Hairline, Weave.size.iconMd).background(Weave.colors.border))
        WeaveIconButton(second.icon, second.contentDescription, second.onClick, ground = false)
    }
}

@Preview
@Composable
private fun WeaveIconButtonPairPreview() {
    WeavePreview {
        WeaveIconButtonPair(
            WeaveIconAction(Weave.icons.thumbsUp, "Good response") {},
            WeaveIconAction(Weave.icons.thumbsDown, "Bad response") {},
        )
    }
}

/**
 * The floating main action of a screen ("New task"). With [text] it is extended: icon and label.
 * Lifted with a shadow when the theme uses shadows.
 *
 * @param icon a role from `Weave.icons`, usually `add`.
 * @param contentDescription what it does, for screen readers.
 * @param onClick called on tap.
 * @param modifier applied to the button; place it with the screen's layout.
 * @param text an optional label; showing or hiding it expands or collapses the button.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val shape = Weave.shapes.container
    val lift = if (Weave.style.elevation == WeaveElevation.Shadows) Weave.space.space2 else Weave.space.space0
    Row(
        modifier
            .heightIn(min = Weave.space.space14)
            .shadow(lift, shape)
            .weaveTap(onClick, shape, ink = Weave.colors.onPrimary, ground = Weave.colors.primary, onClickLabel = contentDescription)
            .padding(horizontal = Weave.space.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
    ) {
        // Screen readers hear the label when there is one, so the icon is then decorative (not visual).
        val iconDescription = contentDescription.takeIf { text == null }
        WeaveIcon(icon, iconDescription, tint = Weave.colors.onPrimary)
        WeaveVisible(text) { WeaveText(it, style = Weave.type.label, color = Weave.colors.onPrimary, maxLines = 1) }
    }
}

@Preview
@Composable
private fun WeaveFabPreview() {
    WeavePreview { WeaveFab(Weave.icons.add, "New task", onClick = {}, text = "New task") }
}

/**
 * Copies [text] to the clipboard. The button flips to "Copied" with a check, then back after a moment.
 *
 * @param text what to copy.
 * @param modifier applied to the button.
 * @param label the resting label.
 * @param copiedLabel the label shown after copying.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveCopyButton(
    text: String,
    modifier: Modifier = Modifier,
    label: String = "Copy",
    copiedLabel: String = "Copied",
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    val motion = Weave.motion
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_HOLD_MS)
            copied = false
        }
    }
    Row(
        modifier
            .heightIn(min = Weave.size.touchMin)
            .weaveTap(onClick = {
                scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text))) }
                haptics.confirm()
                copied = true
            }, shape = Weave.shapes.control, ink = Weave.colors.textSecondary)
            .padding(horizontal = Weave.space.space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(copied, transitionSpec = { motion.fadeThrough() }, label = "weave-copy") { done ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveIcon(
                    if (done) Weave.icons.check else Weave.icons.copy,
                    contentDescription = null,
                    tint = Weave.colors.textSecondary,
                    size = Weave.size.iconSm,
                )
                WeaveText(if (done) copiedLabel else label, style = Weave.type.label, color = Weave.colors.textSecondary)
            }
        }
    }
}

/** How long "Copied" stays before the button flips back. Not motion: a reading pause. */
private const val COPIED_HOLD_MS = 1_800L

@Preview
@Composable
private fun WeaveCopyButtonPreview() {
    WeavePreview { WeaveCopyButton("npm install weave") }
}
