package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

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
    val headerShape = Weave.shapes.container.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
    WeaveSurface(
        modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = Weave.colors.surface,
        lift = WeaveLift.Raised,
        propagateMinConstraints = true,
    ) {
    Column {
        WeaveSurface(
            WeaveAction.Expand(expanded, onExpandedChange),
            WeaveIndication.TonalRipple,
            Modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight),
            shape = headerShape,
            contentColor = Weave.colors.text,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4, vertical = Weave.space.space3),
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
            Column {
                if (progress == null) WeaveDivider()
                Column(
                    Modifier.padding(start = Weave.space.space4, end = Weave.space.space4, top = Weave.space.space3, bottom = Weave.space.space4),
                    verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    content = content,
                )
            }
        }
    }
    }
}

@Preview
@Composable
private fun WeaveAccordionPreview() {
    WeavePreview { WeaveAccordion("Week 1", expanded = true, onExpandedChange = {}, progress = 0.5f) { WeaveText("Read chapter 1") } }
}
