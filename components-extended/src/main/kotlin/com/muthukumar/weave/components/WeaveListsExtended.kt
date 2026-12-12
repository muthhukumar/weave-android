package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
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
    val body: @Composable BoxScope.() -> Unit = {
        Column {
            val top = Weave.shapes.container.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
            WeaveSurface(
                Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                shape = top,
                ground = Weave.colors.surfaceRaised,
                contentAlignment = Alignment.Center,
            ) { preview() }
            Column(Modifier.padding(Weave.space.space3)) {
                WeaveText(title, style = Weave.type.bodyStrong, maxLines = 1)
                WeaveVisible(meta) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1) }
            }
        }
    }
    val shape = Weave.shapes.container
    if (onClick != null) {
        WeaveSurface(
            WeaveAction.Click(onClick), WeaveIndication.TonalRipple, modifier,
            shape = shape, ground = Weave.colors.surface, lift = WeaveLift.Raised, propagateMinConstraints = true, content = body,
        )
    } else {
        WeaveSurface(modifier, shape = shape, ground = Weave.colors.surface, lift = WeaveLift.Raised, propagateMinConstraints = true, content = body)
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
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progress: Float? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    val turn = animateFloatAsState(if (expanded) 180f else 0f, motion.gentle(), label = "weave-accordion-chevron")
    WeaveSurface(
        modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = Weave.colors.surface,
        lift = WeaveLift.Raised,
        propagateMinConstraints = true,
    ) {
    Column {
        WeaveSurface(
            WeaveAction.Click({ onExpandedChange(!expanded) }),
            WeaveIndication.TonalRipple,
            Modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight),
            shape = RectangleShape,
            contentColor = Weave.colors.text,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    WeaveText(title, style = Weave.type.bodyStrong)
                    WeaveVisible(subtitle) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary) }
                }
                WeaveIcon(Weave.icons.chevronDown, contentDescription = null, Modifier.graphicsLayer { rotationZ = turn.value }, tint = Weave.colors.textSecondary)
            }
        }
        WeaveVisible(progress) { WeaveProgressBar(it, Modifier.padding(horizontal = Weave.space.space4)) }
        val reveal = motion.expandCollapse()
        AnimatedVisibility(expanded, enter = reveal.enter, exit = reveal.exit, label = "weave-accordion-body") {
            Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space2), content = content)
        }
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
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    val turn = animateFloatAsState(if (expanded) 90f else 0f, motion.snappy(), label = "weave-disclosure-chevron")
    Column(modifier) {
        WeaveSurface(
            WeaveAction.Click({ onExpandedChange(!expanded) }),
            WeaveIndication.TonalRipple,
            Modifier.heightIn(min = Weave.size.touchMin),
            shape = Weave.shapes.control,
            contentColor = Weave.colors.textSecondary,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.padding(horizontal = Weave.space.space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
            ) {
                WeaveText(text, style = Weave.type.callout)
                WeaveIcon(Weave.icons.chevron, contentDescription = null, Modifier.graphicsLayer { rotationZ = turn.value }, size = Weave.size.iconSm)
            }
        }
        val reveal = motion.expandCollapse()
        AnimatedVisibility(expanded, enter = reveal.enter, exit = reveal.exit, label = "weave-disclosure-body") {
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
                WeaveRollingNumber(stat.value)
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
 * A small meta label with an optional icon (date, author, location) for card and row footers. Not tappable: for a
 * filter or a tag to pick, use `WeaveChip`.
 *
 * @param text the label.
 * @param modifier applied to the chip.
 * @param icon an optional icon from `Weave.icons`.
 * @param color the colour of the label and icon, for a tag or a status ("Overdue" in `danger`); the ground stays neutral.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveMetaChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = Weave.colors.textSecondary,
) {
    WeaveSurface(modifier, shape = Weave.shapes.pill, ground = Weave.colors.surfaceRaised, contentColor = color) {
        Row(
            Modifier.padding(horizontal = Weave.space.space2, vertical = Weave.space.space05),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) }
            WeaveText(text, style = Weave.type.caption, maxLines = 1)
        }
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
    WeaveSurface(modifier.fillMaxWidth(), shape = shape, ground = Weave.colors.surface, propagateMinConstraints = true) {
        Column(content = content)
    }
}

@Preview
@Composable
private fun WeaveCanvasPreview() {
    WeavePreview { WeaveCanvas { WeaveText("Panel content", Modifier.padding(Weave.space.space4)) } }
}
