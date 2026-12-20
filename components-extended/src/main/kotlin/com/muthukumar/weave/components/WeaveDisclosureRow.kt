package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.weaveTextStart
import com.muthukumar.weave.weaveItemShape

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
    val turn = animateFloatAsState(if (expanded) 90f else 0f, motion.gentle(), label = "weave-disclosure-chevron")
    val headerShape = weaveItemShape()
    Column(modifier) {
        WeaveSurface(
            WeaveAction.Expand(expanded, onExpandedChange),
            WeaveIndication.TonalRipple,
            Modifier.heightIn(min = Weave.size.touchMin),
            shape = headerShape,
            contentColor = Weave.colors.textSecondary,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.padding(horizontal = Weave.space.space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
            ) {
                WeaveText(text, Modifier.weaveTextStart(), style = Weave.type.callout)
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
