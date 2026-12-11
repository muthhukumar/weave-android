package com.muthukumar.weave.components

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.LocalWeaveColorDriven
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.rememberWeaveSelection
/**
 * A sheet listing many single-choice options (languages, time zones): scrolls, and marks the chosen one.
 *
 * @param visible whether the sheet shows.
 * @param onDismiss called when it is dismissed.
 * @param title the header title.
 * @param options the choices.
 * @param selected the chosen option, or null.
 * @param onSelect called with the tapped option (the sheet stays; dismiss it from here if you want).
 * @param label the text for an option.
 * @param modifier applied to the sheet panel.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun <T : Any> WeaveOptionSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val c = Weave.colors
    val motion = Weave.motion
    // Single owner: the old check clears before the new one lights.
    val selection = rememberWeaveSelection(selected)
    WeaveSheet(visible, onDismiss, modifier, title = title) {
        LazyColumn {
            items(options, key = { it }) { option ->
                WeaveListRow(
                    label(option),
                    Modifier.animateWeaveItem(this, motion),
                    trailing = {
                        CompositionLocalProvider(LocalWeaveColorDriven provides true) {
                            WeaveIcon(Weave.icons.check, null, tint = selection.color(option, on = c.accentText, off = Color.Transparent))
                        }
                    },
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun WeaveOptionSheetPreview() {
    WeavePreview { WeaveOptionSheet(true, {}, "Language", listOf("English", "Tamil"), "English", {}, { it }) }
}
