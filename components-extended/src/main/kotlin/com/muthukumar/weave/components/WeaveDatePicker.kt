package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.TextStyle as JavaTextStyle

/**
 * A date picker in a [WeaveDialog]: the month name between previous / next buttons over a
 * [WeaveCalendarMonth]; months slide sideways and the chosen day fills in.
 *
 * @param visible whether the dialog shows.
 * @param onDismiss called when it is dismissed without choosing.
 * @param onConfirm called with the chosen date (UTC millis at midnight), or null.
 * @param modifier applied to the dialog card.
 * @param initialMillis the date selected when it opens.
 * @param title the dialog title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveDatePicker(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    initialMillis: Long? = null,
    title: String = "Pick a date",
) {
    val initial = remember(initialMillis) { initialMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() } }
    val today = weaveToday()
    var picked by remember(initial) { mutableStateOf(initial) }
    var month by remember(initial) { mutableStateOf(YearMonth.from(initial ?: today)) }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val motion = Weave.motion
    WeaveDialog(
        visible, onDismiss, title, modifier, confirmText = "Done",
        onConfirm = { onConfirm(picked?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()) },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // The chevron turned around, so previous and next mirror each other.
                WeaveIconButton(Weave.icons.chevron, "Previous month", onClick = { month = month.minusMonths(1) }, Modifier.graphicsLayer { rotationZ = 180f }, ground = false)
                AnimatedContent(month, Modifier.weight(1f), transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState > initialState) }, label = "weave-date-month") { m ->
                    WeaveText(
                        "${m.month.getDisplayName(JavaTextStyle.FULL, locale)} ${m.year}",
                        Modifier.fillMaxWidth(),
                        style = Weave.type.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                }
                WeaveIconButton(Weave.icons.chevron, "Next month", onClick = { month = month.plusMonths(1) }, ground = false)
            }
            WeaveCalendarMonth(month, Modifier.fillMaxWidth(), selected = picked, onSelect = { picked = it })
        }
    }
}

@Preview
@Composable
private fun WeaveDatePickerPreview() {
    WeavePreview { WeaveDatePicker(visible = true, onDismiss = {}, onConfirm = {}) }
}
