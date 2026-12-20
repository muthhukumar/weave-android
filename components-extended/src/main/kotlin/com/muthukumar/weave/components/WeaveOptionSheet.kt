package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSelectRole
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.weaveTextStart
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveItemShape
import java.text.Normalizer

private const val SEARCH_FROM_OPTIONS = 12
private const val SPACE_NBSP = 0x00A0.toChar()
private const val SPACE_ZERO_WIDTH = 0x200B.toChar()
private const val SPACE_BOM = 0xFEFF.toChar()

/**
 * A sheet listing many single-choice options (languages, time zones): scrolls, and marks the chosen one.
 * Each option is one selectable row (`Select(Option)`): its role and selected state are read once, while the check
 * keeps its place and moves between options in one hand-over, like every other single choice. There is no radio dot.
 *
 * With more than 12 options a search field appears above the list and stays put while the sheet keeps its full
 * height, so filtering never changes the sheet's height. Filtering ignores case, surrounding spaces and Unicode
 * composition form, matches anywhere in the label, keeps the list's order and keeps the chosen mark. When nothing
 * matches, one quiet line shows [emptyText]. Opening the sheet clears the search text, does not open the keyboard by
 * itself, and scrolls a chosen option that is far down into view. Tapping an option calls [onSelect] and leaves the
 * sheet open; dismiss it there if a pick should close it.
 *
 * @param visible whether the sheet shows.
 * @param onDismiss called when it is dismissed.
 * @param title the header title.
 * @param options the choices.
 * @param selected the chosen option, or null.
 * @param onSelect called with the tapped option (the sheet stays; dismiss it from here if you want).
 * @param label the text for an option.
 * @param modifier applied to the sheet panel.
 * @param emptyText the quiet line shown when the search has no matches; `No matches` by default.
 */
@WeaveComponent(
    WeaveCategory.Overlays,
    since = "0.1.0",
    keywords = ["option sheet", "picker", "single choice", "select", "search", "language", "time zone"],
)
@WeaveChanged(
    "0.2.0",
    "Rows announce role and selection once, search appears over 12 options with Unicode-aware filtering, no-match line, " +
        "chosen option opens in view, and search clears on reopen without raising the keyboard",
)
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
    emptyText: String = "No matches",
) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    val showSearch = options.size > SEARCH_FROM_OPTIONS
    val detents = remember(showSearch) {
        if (showSearch) setOf(WeaveSheetDetent.Full) else setOf(WeaveSheetDetent.Content)
    }
    var query by remember { mutableStateOf("") }
    val initialIndex = remember {
        selected?.let { options.indexOf(it) }?.takeIf { it >= 0 } ?: 0
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)

    LaunchedEffect(visible) {
        if (visible) {
            query = ""
            val index = selected?.let { options.indexOf(it) }?.takeIf { it >= 0 } ?: 0
            listState.scrollToItem(index)
        }
    }
    val needle = if (showSearch) cleanQuery(query) else ""
    val filtered = remember(options, needle) {
        if (needle.isEmpty()) options else options.filter { option -> matches(label(option), needle) }
    }
    LaunchedEffect(needle) {
        if (needle.isNotEmpty()) listState.scrollToItem(0)
    }
    val selection = rememberWeaveSelection(selected)

    WeaveSheet(
        visible = visible,
        onDismiss = onDismiss,
        modifier = modifier,
        title = title,
        detents = detents,
    ) {
        WeaveVisible(Unit.takeIf { showSearch }) {
            WeaveSearchField(query, { query = it })
        }
        Box(Modifier.fillMaxWidth()) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
                items(filtered, key = { it }, contentType = { "option" }) { option ->
                    OptionRow(
                        text = label(option),
                        selected = option == selected,
                        checkColor = { selection.color(option, on = c.accentText, off = Color.Transparent) },
                        onClick = {
                            if (visible) {
                                if (option != selected) haptics.tick()
                                onSelect(option)
                            }
                        },
                        modifier = Modifier.animateWeaveItem(this, motion),
                    )
                }
            }
            WeaveVisible(emptyText.takeIf { filtered.isEmpty() }, Modifier.align(Alignment.TopStart)) { text ->
                WeaveText(
                    text,
                    Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4, vertical = Weave.space.space4),
                    style = Weave.type.body,
                    color = c.textSecondary,
                )
            }
        }
    }
}

/** One option row: one node, role and selected state for a screen reader, and the check in its reserved place. */
@Composable
private fun OptionRow(
    text: String,
    selected: Boolean,
    checkColor: () -> Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WeaveSurface(
        action = WeaveAction.Select(selected, onClick, WeaveSelectRole.Option),
        indication = WeaveIndication.TonalRipple,
        modifier = modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight),
        shape = weaveItemShape(),
        contentColor = Weave.colors.text,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveText(text, Modifier.weight(1f).weaveTextStart(), style = Weave.textStyle, maxLines = 2)
            WeaveIcon(Weave.icons.check, contentDescription = null, tint = { checkColor() })
        }
    }
}

private fun cleanQuery(text: String): String =
    Normalizer.normalize(
        text.trim { it.isWhitespace() || it == SPACE_NBSP || it == SPACE_ZERO_WIDTH || it == SPACE_BOM },
        Normalizer.Form.NFC,
    )

private fun matches(label: String, needle: String): Boolean {
    val clean = Normalizer.normalize(
        label.trim { it.isWhitespace() || it == SPACE_NBSP || it == SPACE_ZERO_WIDTH || it == SPACE_BOM },
        Normalizer.Form.NFC,
    )
    return clean.contains(needle, ignoreCase = true)
}

@Preview
@Composable
private fun WeaveOptionSheetPreview() {
    WeavePreview { WeaveOptionSheet(true, {}, "Language", listOf("English", "Tamil"), "English", {}, { it }) }
}
