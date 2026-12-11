package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeavePreview

/** The ground rows draw on: the surface inside a [WeaveGroup], nothing elsewhere. */
@WeaveInternalApi
public val LocalRowGround: ProvidableCompositionLocal<Color> = staticCompositionLocalOf { Color.Transparent }

/**
 * One row of a list or settings screen: optional leading icon or avatar, a title and subtitle, and a
 * trailing value, chevron or control. A tap ripples across the row in its own shape (square inside a
 * [WeaveGroup], whose outer corners clip it; rounded on its own). Inside a group rows sit on the group's
 * cards.
 *
 * @param title the main text.
 * @param modifier applied to the row.
 * @param subtitle a second line in the secondary colour.
 * @param value a trailing value ("On", "3 items") in the secondary colour.
 * @param chevron true shows a trailing chevron: the row opens another screen.
 * @param leading an optional leading slot (a [WeaveIcon], [WeaveIconTile] or [WeaveAvatar]).
 * @param trailing an optional trailing slot (a [WeaveSwitch], [WeaveBadge], [WeaveProgressRing]).
 * @param onClick makes the row tappable.
 * @param enabled false greys the text and ignores taps.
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
    @WeaveAnimated enabled: Boolean = true,
) {
    val titleColor = if (enabled) Weave.colors.text else Weave.colors.textDisabled
    val ground = LocalRowGround.current
    val shape = rowShape()
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Weave.size.rowHeight)
            .then(
                if (onClick != null) {
                    Modifier.weaveTap(onClick, shape, ink = Weave.colors.text, ground = ground, enabled = enabled, press = false)
                } else {
                    Modifier.weaveGround(shape, ground)
                },
            )
            .padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
    ) {
        OptionalSlot(leading)
        Column(Modifier.weight(1f)) {
            WeaveText(title, color = titleColor, maxLines = 2)
            WeaveVisible(subtitle) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 2) }
        }
        WeaveVisible(value) { WeaveText(it, style = Weave.type.callout, color = Weave.colors.textSecondary, maxLines = 1) }
        OptionalSlot(trailing)
        WeaveVisible(Weave.icons.chevron.takeIf { chevron }) { WeaveIcon(it, contentDescription = null, tint = Weave.colors.textTertiary, size = Weave.size.iconSm) }
    }
}

@Preview
@Composable
private fun WeaveListRowPreview() {
    WeavePreview { WeaveListRow("Notifications", subtitle = "Daily summary at 9:00", chevron = true, onClick = {}) }
}

/**
 * A grouped stack of rows: each row is its own card, separated by a hairline gap, and only the outer
 * corners are rounded (iOS-style settings groups). Put [WeaveListRow]s inside.
 *
 * @param modifier applied to the group.
 * @param content the rows.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalRowGround provides Weave.colors.surface, LocalRowShape provides RectangleShape) {
        Column(
            modifier.fillMaxWidth().clip(Weave.shapes.container),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space05),
            content = content,
        )
    }
}

@Preview
@Composable
private fun WeaveGroupPreview() {
    WeavePreview {
        WeaveGroup {
            WeaveListRow("Account", chevron = true)
            WeaveListRow("Appearance", value = "System", chevron = true)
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
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(start = Weave.space.space4, end = Weave.space.space2, top = Weave.space.space4, bottom = Weave.space.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A theme that capitalises headers (or not) changes this text; it swaps with motion.
        val motion = Weave.motion
        AnimatedContent(Weave.style.uppercaseHeaders, Modifier.weight(1f), transitionSpec = { motion.fadeThrough() }, label = "weave-section-header") { upper ->
            WeaveText(
                if (upper) text.uppercase() else text,
                style = if (upper) Weave.type.overline else Weave.type.label,
                color = Weave.colors.textSecondary,
            )
        }
        val action = if (actionText != null && onAction != null) actionText to onAction else null
        WeaveVisible(action) { (label, click) -> SectionAction(label, click) }
    }
}

/** The header's action: an underlined accent link (the look of `WeaveLink`, which lives in components-data). */
@Composable
private fun SectionAction(text: String, onClick: () -> Unit) {
    WeaveText(
        text,
        Modifier.weaveTap(onClick, Weave.shapes.indicator, ink = Weave.colors.accentText).padding(Weave.space.space1),
        style = Weave.type.label.copy(textDecoration = TextDecoration.Underline),
        color = Weave.colors.accentText,
    )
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
 * A card's ground: surface in the container shape, lifted by a shadow or an inset border as the theme's
 * elevation says. Tappable cards press with it (the card shape shrinks, its content does not).
 */
@WeaveInternalApi
public fun Modifier.cardGround(onClick: (() -> Unit)? = null): Modifier = composed {
    val shape = Weave.shapes.container
    val style = Weave.style.elevation
    val border = if (style == WeaveElevation.Borders) Weave.colors.border else Color.Transparent
    this
        .then(if (style == WeaveElevation.Shadows) Modifier.shadow(Weave.space.space1, shape) else Modifier)
        .then(
            if (onClick != null) {
                Modifier.weaveTap(onClick, shape, ink = Weave.colors.text, ground = Weave.colors.surface, border = border)
            } else {
                Modifier.weaveGround(shape, Weave.colors.surface, border)
            },
        )
}

/**
 * A card: content on the surface colour with the theme's container corners, lifted by a border, a
 * shadow or nothing, as the theme's elevation style says. Tappable cards press-scale.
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
    Column(
        modifier
            .cardGround(onClick)
            .padding(Weave.space.space4),
        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
        content = content,
    )
}

@Preview
@Composable
private fun WeaveCardPreview() {
    WeavePreview { WeaveCard { WeaveText("Weekly review", style = Weave.type.title); WeaveText("Every Sunday") } }
}
