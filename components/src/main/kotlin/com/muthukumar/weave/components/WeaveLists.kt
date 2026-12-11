package com.muthukumar.weave.components

import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview

/** The ground rows draw on: the surface inside a [WeaveGroup], nothing elsewhere. */
internal val LocalRowGround = staticCompositionLocalOf { Color.Transparent }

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
        WeaveVisible(action) { (label, click) -> WeaveLink(label, click) }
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
 * A card's ground: surface in the container shape, lifted by a shadow or an inset border as the theme's
 * elevation says. Tappable cards press with it (the card shape shrinks, its content does not).
 */
private fun Modifier.cardGround(onClick: (() -> Unit)? = null): Modifier = composed {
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

/**
 * A card with a preview on top and a title and meta line underneath (documents, projects, artifacts).
 *
 * @param title the item's name.
 * @param modifier applied to the card.
 * @param meta a short line under the title ("Edited 2 h ago").
 * @param onClick makes the card tappable.
 * @param preview the picture or rendering shown in a 4:3 frame.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveThumbnailCard(
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    onClick: (() -> Unit)? = null,
    preview: @Composable () -> Unit,
) {
    Column(modifier.cardGround(onClick)) {
        val top = Weave.shapes.container.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(top).background(Weave.colors.surfaceRaised), contentAlignment = Alignment.Center) { preview() }
        Column(Modifier.padding(Weave.space.space3)) {
            WeaveText(title, style = Weave.type.bodyStrong, maxLines = 1)
            WeaveVisible(meta) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1) }
        }
    }
}

@Preview
@Composable
private fun WeaveThumbnailCardPreview() {
    WeavePreview { WeaveThumbnailCard("Quarterly plan", meta = "Edited 2 h ago") { WeaveIcon(Weave.icons.file, null) } }
}

/**
 * An expandable card: the header shows a title, optional subtitle and progress, and a chevron that
 * rotates as the body expands. Height, chevron and progress all animate together.
 *
 * @param title the header text.
 * @param expanded whether the body shows.
 * @param onExpandedChange called with the new state when the header is tapped.
 * @param modifier applied to the card.
 * @param subtitle a second header line.
 * @param progress optional 0–1 progress drawn as a bar under the header.
 * @param content the body.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveAccordion(
    title: String,
    @WeaveAnimated expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progress: Float? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    val turn by animateFloatAsState(if (expanded) 180f else 0f, motion.gentle(), label = "weave-accordion-chevron")
    Column(modifier.fillMaxWidth().cardGround().clip(Weave.shapes.container)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Weave.size.rowHeight)
                .weaveTap({ onExpandedChange(!expanded) }, RectangleShape, ink = Weave.colors.text, press = false)
                .padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                WeaveText(title, style = Weave.type.bodyStrong)
                WeaveVisible(subtitle) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary) }
            }
            WeaveIcon(Weave.icons.chevronDown, contentDescription = null, Modifier.rotate(turn), tint = Weave.colors.textSecondary)
        }
        WeaveVisible(progress) { WeaveProgressBar(it, Modifier.padding(horizontal = Weave.space.space4)) }
        AnimatedVisibility(expanded, enter = motion.expand(), exit = motion.collapse(), label = "weave-accordion-body") {
            Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space2), content = content)
        }
    }
}

@Preview
@Composable
private fun WeaveAccordionPreview() {
    WeavePreview { WeaveAccordion("Week 1", expanded = true, onExpandedChange = {}, progress = 0.5f) { WeaveText("Read chapter 1") } }
}

/**
 * A quiet one-line toggle that reveals detail underneath ("Ran 4 commands ›"), as in an assistant's
 * transcript. The chevron turns as the detail expands.
 *
 * @param text the summary line.
 * @param expanded whether the detail shows.
 * @param onExpandedChange called with the new state on tap.
 * @param modifier applied to the column.
 * @param content the detail.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveDisclosureRow(
    text: String,
    @WeaveAnimated expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    val turn by animateFloatAsState(if (expanded) 90f else 0f, motion.snappy(), label = "weave-disclosure-chevron")
    Column(modifier) {
        Row(
            Modifier
                .heightIn(min = Weave.size.touchMin)
                .weaveTap({ onExpandedChange(!expanded) }, Weave.shapes.control, ink = Weave.colors.textSecondary)
                .padding(horizontal = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveText(text, style = Weave.type.callout, color = Weave.colors.textSecondary)
            WeaveIcon(Weave.icons.chevron, contentDescription = null, Modifier.rotate(turn), tint = Weave.colors.textSecondary, size = Weave.size.iconSm)
        }
        AnimatedVisibility(expanded, enter = motion.expand(), exit = motion.collapse(), label = "weave-disclosure-body") {
            Column(Modifier.padding(start = Weave.space.space4), content = content)
        }
    }
}

@Preview
@Composable
private fun WeaveDisclosureRowPreview() {
    WeavePreview { WeaveDisclosureRow("Ran 4 commands", expanded = false, onExpandedChange = {}) { WeaveText("git status") } }
}

/** One metric of a [WeaveStatRow]. */
@Immutable
public data class WeaveStat(val label: String, val value: String, val caption: String? = null)

/**
 * Two or three metrics side by side (label, big value, optional caption). A changing value rolls digit
 * by digit.
 *
 * @param stats the metrics, two or three.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveStatRow(stats: List<WeaveStat>, modifier: Modifier = Modifier) {
    val motion = Weave.motion
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
        WeaveForEach(stats, key = { it.label }) { stat ->
            Column(Modifier.weight(1f)) {
                WeaveText(stat.label, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
                RollingNumber(stat.value, style = Weave.type.numeral, color = Weave.colors.text)
                WeaveVisible(stat.caption) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textTertiary, maxLines = 1) }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveStatRowPreview() {
    WeavePreview { WeaveStatRow(listOf(WeaveStat("Done", "12"), WeaveStat("Streak", "5 d"), WeaveStat("Focus", "3 h"))) }
}

/**
 * A small meta label with an optional icon (date, author, location) for card and row footers.
 *
 * @param text the label.
 * @param modifier applied to the chip.
 * @param icon an optional icon from `Weave.icons`.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveMetaChip(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier.clip(Weave.shapes.pill).background(Weave.colors.surfaceRaised).padding(horizontal = Weave.space.space2, vertical = Weave.space.space05),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
    ) {
        WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, tint = Weave.colors.textSecondary, size = Weave.size.iconSm) }
        WeaveText(text, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveMetaChipPreview() {
    WeavePreview { WeaveMetaChip("Dec 11", icon = Weave.icons.calendar) }
}

/**
 * The rounded-top content panel that sits inside an app's shell (under a top bar, over the background),
 * as in Quill. Content scrolls inside it.
 *
 * @param modifier applied to the panel.
 * @param content the panel's content.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveCanvas(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    // The sheet's large radius on all four corners (the sheet shape itself rounds only the top).
    val sheet = Weave.shapes.sheet
    val shape = sheet.copy(bottomStart = sheet.topStart, bottomEnd = sheet.topEnd)
    Column(modifier.fillMaxWidth().clip(shape).background(Weave.colors.surface), content = content)
}

@Preview
@Composable
private fun WeaveCanvasPreview() {
    WeavePreview { WeaveCanvas { WeaveText("Panel content", Modifier.padding(Weave.space.space4)) } }
}
