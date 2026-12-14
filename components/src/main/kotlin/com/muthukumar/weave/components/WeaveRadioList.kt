package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupLayout
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.rememberWeaveSelection

/**
 * A single-choice list: one row per option, with a check on the chosen one and an optional subtitle. Moving the
 * choice gives a haptic tick.
 * Renders as its own grouped card; do not wrap inside `WeaveGroup`.
 *
 * @param options the choices.
 * @param selected the chosen option, or null.
 * @param onSelect called with the tapped option.
 * @param label the text for an option.
 * @param modifier applied to the group.
 * @param subtitle an optional second line for an option.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun <T : Any> WeaveRadioList(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    subtitle: (T) -> String? = { null },
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    // Single owner: the old check clears before the new one lights.
    val selection = rememberWeaveSelection(selected)
    WeaveGroupLayout(modifier) {
        options.forEach { option -> item(option) {
            val isSelected = option == selected
            WeaveListRow(
                title = label(option),
                modifier = Modifier.semantics { this.selected = isSelected },
                subtitle = subtitle(option),
                trailing = {
                    WeaveIcon(Weave.icons.check, contentDescription = null, tint = { selection.color(option, on = c.accentText, off = Color.Transparent) })
                },
                onClick = { if (option != selected) haptics.tick(); onSelect(option) },
            )
        } }
    }
}

@Preview
@Composable
private fun WeaveRadioListPreview() {
    WeavePreview { WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }) }
}
