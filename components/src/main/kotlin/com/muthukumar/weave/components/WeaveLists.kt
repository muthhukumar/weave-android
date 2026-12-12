package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupLayout
import com.muthukumar.weave.WeaveGroupScope
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveItemShape

/**
 * One row of a list or settings screen: optional leading icon or avatar, a title and subtitle, and a
 * trailing value, chevron or control. A tap ripples across the row (no scale) in its own shape: square inside
 * a [WeaveGroup], whose outer corners clip it; rounded on its own. Inside a group rows sit on the group's
 * surface.
 *
 * @param title the main text.
 * @param modifier applied to the row.
 * @param subtitle a second line in the secondary colour.
 * @param value a trailing value ("On", "3 items") in the secondary colour.
 * @param chevron true shows a trailing chevron: the row opens another screen.
 * @param leading an optional leading slot (a [WeaveIcon], [WeaveIconTile] or [WeaveAvatar]).
 * @param trailing an optional trailing slot (a [WeaveSwitch], [WeaveBadge], [WeaveProgressRing]).
 * @param control an optional control for this setting on a line of its own, as wide as the row's content (a slider).
 *   The row spaces it: do not pad it.
 * @param onClick makes the row tappable.
 * @param enabled false greys the text and ignores taps.
 * @param quiet true writes the title in the secondary colour: a value that isn't set yet ("Add deadline").
 * @param selected makes the row one choice of several: true shows a check at the end, false is a choice not taken,
 *   null (the default) is an ordinary row.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    chevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    control: (@Composable () -> Unit)? = null,
    quiet: Boolean = false,
    selected: Boolean? = null,
) {
    val titleColor = when {
        !enabled -> Weave.colors.textDisabled
        quiet -> Weave.colors.textSecondary
        else -> Weave.colors.text
    }
    val shape = weaveItemShape()
    val rowModifier = modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight)
    val row: @Composable BoxScope.() -> Unit = {
        val inset = Weave.space.space2
        Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4)) {
            Row(
                // With a control below, the title keeps the place it has in every other row; the control's own touch
                // area brings the space between them.
                Modifier.fillMaxWidth().heightIn(min = if (control == null) Dp(0f) else Weave.size.rowHeight - inset),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
            ) {
                val text = Modifier.padding(top = inset, bottom = if (control == null) inset else Dp(0f))
                WeaveVisible(leading, text) { it() }
                Column(text.weight(1f)) {
                    WeaveText(title, color = titleColor, maxLines = 2)
                    WeaveVisible(subtitle) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 2) }
                }
                WeaveVisible(value) { WeaveText(it, style = Weave.type.callout, color = Weave.colors.textSecondary, maxLines = 1) }
                // A switch is already as tall as a finger: the text's inset on top of it would make its row taller than
                // the rows around it.
                WeaveVisible(trailing, Modifier.padding(vertical = Weave.space.space1)) { it() }
                WeaveVisible(Weave.icons.chevron.takeIf { chevron }) { WeaveIcon(it, contentDescription = null, tint = Weave.colors.textTertiary, size = Weave.size.iconSm) }
                WeaveVisible(Weave.icons.check.takeIf { selected == true }) { WeaveIcon(it, contentDescription = null, tint = Weave.colors.accentText) }
            }
            // As much room under the control as the title has above it, so it never touches the next row.
            WeaveVisible(control, Modifier.padding(bottom = Weave.space.space3)) { it() }
        }
    }
    if (onClick != null) {
        WeaveSurface(
            if (selected == null) WeaveAction.Click(onClick) else WeaveAction.Select(selected, onClick, Role.RadioButton),
            WeaveIndication.TonalRipple, rowModifier,
            enabled = enabled, shape = shape, contentColor = Weave.colors.text, contentAlignment = Alignment.CenterStart, content = row,
        )
    } else {
        WeaveSurface(rowModifier, shape = shape, contentColor = Weave.colors.text, contentAlignment = Alignment.CenterStart, content = row)
    }
}

@Preview
@Composable
private fun WeaveListRowPreview() {
    WeavePreview { WeaveListRow("Notifications", subtitle = "Daily summary at 9:00", chevron = true, onClick = {}) }
}

/**
 * A grouped stack of rows on the theme's surface: only the outer corners are rounded, and the rows are
 * separated by a hairline gap (each row its own card, iOS-style settings groups) or by dividers. Declare
 * each row with `item { }`; conditional items are fine. Rows inside know their position and draw square.
 *
 * ```
 * WeaveGroup {
 *     item { WeaveListRow("Account", chevron = true, onClick = openAccount) }
 *     if (signedIn) item { WeaveListRow("Sign out", onClick = signOut) }
 * }
 * ```
 *
 * @param modifier applied to the group.
 * @param separator a gap between rows, or hairline dividers.
 * @param dividerInset start inset of dividers (to line up with text after leading icons); full width by default.
 * @param content the rows, each in `item { }`.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveGroup(
    modifier: Modifier = Modifier,
    separator: WeaveGroupSeparator = WeaveGroupSeparator.Gap,
    dividerInset: Dp = Dp(0f),
    content: WeaveGroupScope.() -> Unit,
) {
    WeaveGroupLayout(modifier, separator, dividerInset, content)
}

@Preview
@Composable
private fun WeaveGroupPreview() {
    WeavePreview {
        WeaveGroup {
            item { WeaveListRow("Account", chevron = true) }
            item { WeaveListRow("Appearance", value = "System", chevron = true) }
        }
    }
}

/**
 * The heading above a group or section, with an optional action on the right: capitals in the overline
 * style, or as written in the label style when the theme says so (`style.headerCase`).
 *
 * @param text the heading.
 * @param modifier applied to the header.
 * @param actionText an optional action label ("See all"), shown with [onAction].
 * @param onAction called when the action is tapped.
 * @param leading a slot before the heading: a project's colour dot, a small icon.
 * @param trailing a slot at the end, before any action: a count ("12"), a short note. Text in it is small and quiet.
 * @param color the heading's colour when it carries a meaning (overdue in `danger`); the secondary text colour by default.
 * @param onClick makes the whole heading tappable: it opens what it names (an area, a project).
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    color: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
) {
    if (onClick != null) {
        WeaveSurface(WeaveAction.Click(onClick), WeaveIndication.TonalRipple, modifier, shape = Weave.shapes.container) {
            SectionHeaderRow(text, Modifier, actionText, onAction, leading, trailing, color)
        }
    } else {
        SectionHeaderRow(text, modifier, actionText, onAction, leading, trailing, color)
    }
}

@Composable
private fun SectionHeaderRow(
    text: String,
    modifier: Modifier,
    actionText: String?,
    onAction: (() -> Unit)?,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    color: Color,
) {
    Row(
        modifier.fillMaxWidth().padding(start = Weave.space.space4, end = Weave.space.space2, top = Weave.space.space4, bottom = Weave.space.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveVisible(leading, Modifier.padding(end = Weave.space.space2)) { it() }
        // A theme that capitalises headers (or not) changes this text; it swaps with motion.
        val motion = Weave.motion
        AnimatedContent(Weave.style.uppercaseHeaders, Modifier.weight(1f), transitionSpec = { motion.fadeThrough() }, label = "weave-section-header") { upper ->
            WeaveText(
                if (upper) text.uppercase() else text,
                style = if (upper) Weave.type.overline else Weave.type.label,
                color = color.takeOrElse { Weave.colors.textSecondary },
            )
        }
        // With the row's own end inset this ends where a row's value below it does.
        WeaveVisible(trailing, Modifier.padding(horizontal = Weave.space.space2)) { slot ->
            WeaveSurface(contentColor = Weave.colors.textTertiary, textStyle = Weave.type.caption) { slot() }
        }
        val action = if (actionText != null && onAction != null) actionText to onAction else null
        WeaveVisible(action) { (label, click) -> SectionAction(label, click) }
    }
}

/**
 * The header's action: a small text button, without the room a [WeaveButton] keeps around itself, so a header with an
 * action is as tall as one without. Its label ends where a row's value below it does.
 */
@Composable
private fun SectionAction(text: String, onClick: () -> Unit) {
    WeaveSurface(WeaveAction.Click(onClick), WeaveIndication.TonalRipple, shape = Weave.shapes.button, contentColor = Weave.colors.accentText) {
        WeaveText(text, Modifier.padding(horizontal = Weave.space.space2, vertical = Weave.space.space1), style = Weave.type.caption, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveSectionHeaderPreview() {
    WeavePreview { WeaveSectionHeader("Recent", actionText = "See all", onAction = {}) }
}

/**
 * Small explanatory text under a group ("Notifications are delivered at most once an hour.").
 *
 * @param text the note.
 * @param modifier applied to the text.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveFootnote(text: String, modifier: Modifier = Modifier) {
    WeaveText(
        text,
        modifier.fillMaxWidth().padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
        style = Weave.type.caption,
        color = Weave.colors.textTertiary,
    )
}

@Preview
@Composable
private fun WeaveFootnotePreview() {
    WeavePreview { WeaveFootnote("Notifications are delivered at most once an hour.") }
}

/**
 * A card: content on the surface colour with the theme's container corners, lifted by a border, a
 * shadow or nothing, as the theme's elevation style says. Tappable cards ripple in the card's shape (no scale).
 *
 * @param modifier applied to the card.
 * @param onClick makes the card tappable.
 * @param content the card's content; it is padded.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable BoxScope.() -> Unit = {
        Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space2), content = content)
    }
    val shape = Weave.shapes.container
    val ground = Weave.colors.surface
    if (onClick != null) {
        WeaveSurface(WeaveAction.Click(onClick), WeaveIndication.TonalRipple, modifier, shape = shape, ground = ground, lift = WeaveLift.Raised, propagateMinConstraints = true, content = body)
    } else {
        WeaveSurface(modifier, shape = shape, ground = ground, lift = WeaveLift.Raised, propagateMinConstraints = true, content = body)
    }
}

@Preview
@Composable
private fun WeaveCardPreview() {
    WeavePreview { WeaveCard { WeaveText("Weekly review", style = Weave.type.title); WeaveText("Every Sunday") } }
}
