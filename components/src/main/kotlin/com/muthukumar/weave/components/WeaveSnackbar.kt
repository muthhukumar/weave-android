package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * The snackbar itself: a short message with an optional action ("Undo"). Usually shown through
 * [WeaveSnackbarHost]; use it directly only in custom hosts.
 *
 * @param message what just happened ("Task deleted").
 * @param modifier applied to the snackbar.
 * @param actionLabel an optional action, shown with [onAction].
 * @param onAction called when the action is tapped.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    WeaveSurface(
        modifier.widthIn(max = Weave.space.space18 * 7).heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.control,
        ground = Weave.colors.text,
        contentColor = Weave.colors.background,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(start = Weave.space.space4, end = Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
            WeaveText(message, Modifier.weight(1f, fill = false).padding(end = Weave.space.space3), style = Weave.type.callout)
            WeaveVisible(actionLabel) { label ->
                WeaveSurface(
                    WeaveAction.Click(onAction),
                    WeaveIndication.TonalRipple,
                    Modifier.heightIn(min = Weave.size.touchMin),
                    shape = Weave.shapes.control,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(label, Modifier.padding(horizontal = Weave.space.space3), style = Weave.type.label)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSnackbarPreview() {
    WeavePreview { WeaveSnackbar("Task deleted", actionLabel = "Undo") }
}
