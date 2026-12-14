package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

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
