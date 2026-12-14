package com.muthukumar.weave.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupLayout
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSelectRole
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveItemShape

/**
 * A single-choice list: one row per option, with a radio at the end of each row and an optional subtitle.
 * Each row is one radio-button node; moving the choice gives a haptic tick.
 * Renders as its own grouped card; do not wrap inside `WeaveGroup`.
 *
 * Use it for a short list of mutually exclusive options. Don't use it for an on/off setting — use
 * [WeaveSwitch] in a [WeaveListRow] instead.
 *
 * @param options the choices.
 * @param selected the chosen option, or null.
 * @param onSelect called with the tapped option, also when it is already selected.
 * @param label the text for an option.
 * @param modifier applied to the group.
 * @param subtitle an optional second line for an option.
 * @param enabled whether an option can be chosen; a disabled option is muted, ignores taps and still shows when selected.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["radio list", "single choice", "options", "choose one", "settings"],
)
@WeaveChanged("0.2.0", "Shows a radio at the end of each row, adds a per-option enabled predicate and announces the rows as a radio group")
@Composable
public fun <T : Any> WeaveRadioList(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    subtitle: (T) -> String? = { null },
    enabled: (T) -> Boolean = { true },
) {
    val colors = Weave.colors
    val haptics = Weave.haptics
    // Single owner: the old radio empties before the new one fills. Under reduce motion the dot snaps instead.
    val selection = rememberWeaveSelection(selected)
    val reduced = Weave.motion.reduced
    val groupModifier = modifier.semantics {
        selectableGroup()
        collectionInfo = CollectionInfo(rowCount = options.size, columnCount = 1)
    }
    WeaveGroupLayout(groupModifier) {
        options.forEachIndexed { index, option ->
            item(option) {
                val isSelected = option == selected
                val optionEnabled = enabled(option)
                WeaveSurface(
                    WeaveAction.Select(
                        isSelected,
                        {
                            if (option != selected) haptics.tick()
                            onSelect(option)
                        },
                        WeaveSelectRole.Radio,
                    ),
                    WeaveIndication.TonalRipple,
                    Modifier
                        .fillMaxWidth()
                        .semantics { collectionItemInfo = CollectionItemInfo(index, 1, 0, 1) },
                    enabled = optionEnabled,
                    shape = weaveItemShape(),
                    contentColor = colors.text,
                    contentAlignment = Alignment.CenterStart,
                ) {
                    WeaveListRow(
                        title = label(option),
                        subtitle = subtitle(option),
                        enabled = optionEnabled,
                        trailing = {
                            WeaveRadioMark(
                                selected = isSelected,
                                enabled = optionEnabled,
                                modifier = Modifier.size(Weave.size.iconMd),
                                fraction = { if (reduced) if (isSelected) 1f else 0f else selection.fraction(option) },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveRadioListPreview() {
    WeavePreview { WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }) }
}
