package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerColors
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A time picker in a [WeaveDialog] (Material 3's clock, themed by Weave).
 *
 * @param visible whether the dialog shows.
 * @param onDismiss called when it is dismissed without choosing.
 * @param onConfirm called with the chosen hour (0–23) and minute.
 * @param modifier applied to the dialog card.
 * @param initialHour the hour shown when it opens.
 * @param initialMinute the minute shown when it opens.
 * @param is24Hour a 24-hour clock instead of AM/PM.
 * @param title the dialog title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveTimePicker(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
    initialHour: Int = 9,
    initialMinute: Int = 0,
    is24Hour: Boolean = false,
    title: String = "Pick a time",
) {
    val state = rememberTimePickerState(initialHour, initialMinute, is24Hour)
    WeaveDialog(visible, onDismiss, title, modifier, confirmText = "Done", onConfirm = { onConfirm(state.hour, state.minute) }) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state, colors = weaveTimePickerColors()) }
    }
}

/**
 * Every colour of the clock, from Weave's roles and not from `MaterialTheme`: an app that changes Material's scheme can't
 * put black on a dark accent here, and the clock face stands out from the dialog, which is `surfaceOverlay` too.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun weaveTimePickerColors(): TimePickerColors {
    val c = Weave.colors
    return TimePickerDefaults.colors(
        clockDialColor = c.controlGround, selectorColor = c.accent, containerColor = c.surfaceOverlay,
        clockDialSelectedContentColor = c.onAccent, clockDialContentColor = c.text,
        periodSelectorBorderColor = c.border,
        periodSelectorSelectedContainerColor = c.accentSubtle, periodSelectorContainerColor = Color.Transparent,
        periodSelectorSelectedContentColor = c.accentText, periodSelectorContentColor = c.textSecondary,
        timeSelectorSelectedContainerColor = c.accentSubtle, timeSelectorContainerColor = c.controlGround,
        timeSelectorSelectedContentColor = c.accentText, timeSelectorContentColor = c.text,
    )
}

@Preview
@Composable
private fun WeaveTimePickerPreview() {
    WeavePreview { WeaveTimePicker(visible = true, onDismiss = {}, onConfirm = { _, _ -> }) }
}
