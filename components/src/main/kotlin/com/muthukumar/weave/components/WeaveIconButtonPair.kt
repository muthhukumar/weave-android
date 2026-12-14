package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * The one-action model used to live here. It moved to the foundation module (`WeaveIconAction`) so a shared model
 * — a bar's actions, a row's overflow, a selection's bulk actions — can hold it without depending on components.
 *
 * This name stays for source compatibility; it is the same type, so an old call compiles unchanged.
 */
@Deprecated(
    "WeaveIconAction moved to the foundation module so shared models can hold it.",
    ReplaceWith("WeaveIconAction", "com.muthukumar.weave.WeaveIconAction"),
)
public typealias WeaveIconAction = com.muthukumar.weave.WeaveIconAction

/**
 * Two icon actions joined on one pill ground with a thin divider between them (e.g. undo / redo,
 * thumbs up / down). Each half is a full touch target, and a disabled half stays in place, greyed, so the pair
 * never changes width.
 *
 * Each half is its own button: a press, a keyboard focus ring and a pointer's hover layer are drawn inside the half
 * that has them, never across the divider or into the other half. Use it for two actions that belong together and
 * are used together; two unrelated actions are two [WeaveIconButton]s.
 *
 * @param first the leading action.
 * @param second the trailing action.
 * @param modifier applied to the pair.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveIconButtonPair(first: WeaveIconAction, second: WeaveIconAction, modifier: Modifier = Modifier) {
    val hairline = with(LocalDensity.current) { 1f.toDp() }
    WeaveSurface(modifier, shape = Weave.shapes.pill, ground = Weave.colors.controlGround) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeaveIconButton(first.icon, first.contentDescription, first.onClick, enabled = first.enabled, ground = false)
            WeaveSurface(Modifier.size(hairline, Weave.size.iconMd), ground = Weave.colors.border) {}
            WeaveIconButton(second.icon, second.contentDescription, second.onClick, enabled = second.enabled, ground = false)
        }
    }
}

@Preview
@Composable
private fun WeaveIconButtonPairPreview() {
    WeavePreview {
        WeaveIconButtonPair(
            WeaveIconAction(Weave.icons.thumbsUp, "Good response", onClick = {}),
            WeaveIconAction(Weave.icons.thumbsDown, "Bad response", onClick = {}),
        )
    }
}
