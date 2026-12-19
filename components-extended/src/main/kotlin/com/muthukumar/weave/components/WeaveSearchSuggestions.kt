package com.muthukumar.weave.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveInteractive
import com.muthukumar.weave.weaveItemShape
import com.muthukumar.weave.weaveStateDescription
import java.text.Normalizer
import kotlinx.coroutines.delay

/** What a row of [WeaveSearchSuggestions] is: a recent search, a suggestion or a search result. */
public enum class WeaveSuggestionKind { Recent, Suggestion, Result }

/**
 * One row of [WeaveSearchSuggestions]: its stable [key], the [text] shown and matched, its [kind], an optional
 * [subtitle] and an optional [icon] that replaces the kind's default icon.
 */
@Immutable
public data class WeaveSuggestion(
    val key: Any,
    val text: String,
    val kind: WeaveSuggestionKind = WeaveSuggestionKind.Suggestion,
    val subtitle: String? = null,
    val icon: ImageVector? = null,
)

/**
 * A plain column of search suggestions: recent searches first under a "Recent" heading with a "Clear" action, then
 * suggestions, then results, each group keeping the order it was given.
 *
 * It is lazy-friendly: a plain [Column] of at most a few dozen rows that the caller puts inside its own vertical
 * scroll (for example a screen below a [WeaveSearchField]). A row shows its text with the matching part of [query] in the
 * primary ink at the strong weight and the rest in secondary ink (nothing is marked while [query] is empty). A recent row has the history icon and, when
 * [onRemoveRecent] is given, a remove ×; other rows have the search icon and, when [onFill] is given, a "↖" button
 * that puts the text in the field without searching. A row shows at most one trailing button, and the row, the × and
 * the fill button are separate 48dp targets that never trigger each other.
 *
 * Removing a recent folds its row away (its words stay while it leaves), and tapping a leaving row does nothing; a
 * removed row hands keyboard focus to the next row. "Clear" folds the whole Recent group with its heading. Changing
 * suggestions or results while the person types swaps them at once, with no leaving rows; only recents fold.
 *
 * @param query the text in the search field, used to mark matches; empty marks nothing.
 * @param suggestions the rows to show, in any order; they are grouped into recent, suggestion and result rows in the
 *   order given. Rows with equal [WeaveSuggestion.key] are allowed.
 * @param onSelect called with the tapped row.
 * @param modifier applied to the column.
 * @param onFill called by the trailing "↖" button to put a row's text in the search field without searching; null
 *   hides the button.
 * @param onRemoveRecent called by the trailing × of a recent row; null means a recent row shows the fill button
 *   instead when [onFill] is given.
 * @param onClearRecents called by the "Clear" action of the Recent heading; null hides the action.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["search suggestions", "recents", "search", "typeahead", "autocomplete", "recent searches"],
)
@Composable
public fun WeaveSearchSuggestions(
    query: String,
    suggestions: List<WeaveSuggestion>,
    onSelect: (WeaveSuggestion) -> Unit,
    modifier: Modifier = Modifier,
    onFill: ((WeaveSuggestion) -> Unit)? = null,
    onRemoveRecent: ((WeaveSuggestion) -> Unit)? = null,
    onClearRecents: (() -> Unit)? = null,
) {
    // Read the whole list on every composition: a caller may hand a SnapshotStateList that it changes in place.
    val counters = HashMap<Pair<WeaveSuggestionKind, Any>, Int>()
    val entries = suggestions.map { suggestion ->
        val counterKey = suggestion.kind to suggestion.key
        val occurrence = counters[counterKey] ?: 0
        counters[counterKey] = occurrence + 1
        SuggestionEntry(suggestion, SuggestionRowId(suggestion.kind, suggestion.key, occurrence))
    }
    val recents = entries.filter { it.suggestion.kind == WeaveSuggestionKind.Recent }
    val plain = entries.filter { it.suggestion.kind == WeaveSuggestionKind.Suggestion }
    val results = entries.filter { it.suggestion.kind == WeaveSuggestionKind.Result }
    val activeIds = recents.map { it.id } + plain.map { it.id } + results.map { it.id }
    val activeSet = activeIds.toSet()
    val hub = remember { SuggestionFocusHub() }
    val focused = remember { mutableStateOf<SuggestionRowId?>(null) }
    val focusedNow = focused.value
    if (hub.started && focusedNow != null && focusedNow !in activeSet && focusedNow in hub.previousIds) {
        hub.pending = nextActiveRow(hub.previousIds, activeSet, focusedNow)
    }
    hub.previousIds = activeIds
    hub.started = true
    LaunchedEffect(activeIds) {
        val target = hub.pending
        hub.pending = null
        if (target != null) hub.requesters[target]?.requestFocus()
    }
    val clearGate = rememberTapGate(recents.size)
    Column(modifier) {
        WeaveVisible(recents.takeIf { it.isNotEmpty() }) { shownRecents ->
            val groupActive = recents.isNotEmpty()
            Column(Modifier.weaveHidden(!groupActive)) {
                WeaveSectionHeader(
                    text = RECENT,
                    modifier = Modifier.padding(bottom = Weave.space.space3),
                    actionText = if (onClearRecents != null) CLEAR else null,
                    onAction = if (onClearRecents != null) {
                        { if (groupActive) clearGate { onClearRecents() } }
                    } else {
                        null
                    },
                )
                WeaveForEach(shownRecents, key = { it.id }) { entry ->
                    val active = entry.id in activeSet
                    val index = activeIds.indexOf(entry.id)
                    SuggestionRow(
                        suggestion = entry.suggestion,
                        query = query,
                        id = entry.id,
                        index = index,
                        active = active,
                        hub = hub,
                        onFocus = { id, gained ->
                            if (gained) {
                                focused.value = id
                            } else if (focused.value == id) {
                                focused.value = null
                            }
                        },
                        onSelect = onSelect,
                        onFill = onFill,
                        onRemoveRecent = onRemoveRecent,
                    )
                }
            }
        }
        val plainOffset = recents.size
        plain.forEachIndexed { i, entry ->
            key(entry.id) {
                SuggestionRow(
                    suggestion = entry.suggestion,
                    query = query,
                    id = entry.id,
                    index = plainOffset + i,
                    active = true,
                    hub = hub,
                    onFocus = { id, gained ->
                        if (gained) {
                            focused.value = id
                        } else if (focused.value == id) {
                            focused.value = null
                        }
                    },
                    onSelect = onSelect,
                    onFill = onFill,
                    onRemoveRecent = onRemoveRecent,
                )
            }
        }
        val resultOffset = plainOffset + plain.size
        results.forEachIndexed { i, entry ->
            key(entry.id) {
                SuggestionRow(
                    suggestion = entry.suggestion,
                    query = query,
                    id = entry.id,
                    index = resultOffset + i,
                    active = true,
                    hub = hub,
                    onFocus = { id, gained ->
                        if (gained) {
                            focused.value = id
                        } else if (focused.value == id) {
                            focused.value = null
                        }
                    },
                    onSelect = onSelect,
                    onFill = onFill,
                    onRemoveRecent = onRemoveRecent,
                )
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    suggestion: WeaveSuggestion,
    query: String,
    id: SuggestionRowId,
    index: Int,
    active: Boolean,
    hub: SuggestionFocusHub,
    onFocus: (SuggestionRowId, Boolean) -> Unit,
    onSelect: (WeaveSuggestion) -> Unit,
    onFill: ((WeaveSuggestion) -> Unit)?,
    onRemoveRecent: ((WeaveSuggestion) -> Unit)?,
) {
    val requester = remember { FocusRequester() }
    hub.requesters[id] = requester
    val focusCount = remember { intArrayOf(0) }
    val onChildFocus: (Boolean) -> Unit = { gained ->
        if (gained) {
            if (focusCount[0] == 0) onFocus(id, true)
            focusCount[0]++
        } else {
            if (focusCount[0] > 0) focusCount[0]--
            if (focusCount[0] == 0) onFocus(id, false)
        }
    }
    val selectGate = rememberTapGate()
    val fillGate = rememberTapGate()
    val removeGate = rememberTapGate()
    val c = Weave.colors
    val isRecent = suggestion.kind == WeaveSuggestionKind.Recent
    val showRemove = isRecent && onRemoveRecent != null
    val showFill = !showRemove && onFill != null
    val hasTrailing = showRemove || showFill
    val icon = suggestion.icon ?: if (isRecent) Weave.icons.history else Weave.icons.search
    val kindText = when (suggestion.kind) {
        WeaveSuggestionKind.Recent -> RECENT_KIND
        WeaveSuggestionKind.Suggestion -> SUGGESTION_KIND
        WeaveSuggestionKind.Result -> RESULT_KIND
    }
    Row(
        Modifier.fillMaxWidth().then(if (active) Modifier else Modifier.weaveHidden()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveSurface(
            WeaveAction.Click({ if (active) selectGate { onSelect(suggestion) } }),
            WeaveIndication.TonalRipple,
            Modifier
                .weight(1f)
                .heightIn(min = Weave.size.rowHeight)
                .focusRequester(requester)
                .onFocusChanged { onChildFocus(it.isFocused) }
                .then(if (index >= 0) Modifier.testTag("weave-suggestion-$index") else Modifier)
                .weaveStateDescription(kindText),
            enabled = active,
            shape = weaveItemShape(),
            contentColor = c.text,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(
                    start = Weave.space.space4,
                    end = if (hasTrailing) Weave.space.space2 else Weave.space.space4,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
            ) {
                WeaveIcon(icon, contentDescription = null, tint = c.textSecondary, size = Weave.size.iconMd)
                Column(Modifier.weight(1f).padding(vertical = Weave.space.space2)) {
                    val matchWeight = Weave.type.bodyStrong.fontWeight ?: FontWeight.Normal
                    val shown = remember(suggestion.text, query, c.text, c.textSecondary, matchWeight) {
                        suggestionText(suggestion.text, query, c.text, c.textSecondary, matchWeight)
                    }
                    WeaveText(
                        text = shown,
                        modifier = Modifier.fillMaxWidth(),
                        style = Weave.textStyle,
                        color = c.textSecondary,
                        maxLines = 2,
                    )
                    WeaveVisible(suggestion.subtitle) {
                        WeaveText(it, style = Weave.type.caption, color = c.textSecondary, maxLines = 2)
                    }
                }
            }
        }
        when {
            showRemove -> WeaveIconButton(
                icon = Weave.icons.close,
                contentDescription = "Remove ${suggestion.text} from recents",
                onClick = { if (active) removeGate { onRemoveRecent(suggestion) } },
                modifier = Modifier.onFocusChanged { onChildFocus(it.isFocused) },
                enabled = active,
                tint = c.textSecondary,
                ground = false,
            )
            showFill -> FillSearchButton(
                description = "Put ${suggestion.text} in the search field",
                onClick = { if (active) fillGate { onFill(suggestion) } },
                enabled = active,
                modifier = Modifier.onFocusChanged { onChildFocus(it.isFocused) },
            )
        }
    }
}

/** The suggestion text with matched terms in the primary ink (heavier) and the rest in secondary ink. */
private fun suggestionText(text: String, query: String, match: androidx.compose.ui.graphics.Color, rest: androidx.compose.ui.graphics.Color, weight: FontWeight): AnnotatedString {
    val ranges = suggestionRanges(text, query)
    return buildAnnotatedString {
        append(text)
        addStyle(SpanStyle(color = rest), 0, text.length)
        for (range in ranges) {
            addStyle(SpanStyle(color = match, fontWeight = weight), range.first, range.last + 1)
        }
    }
}

private fun suggestionRanges(text: String, query: String): List<IntRange> {
    if (text.isEmpty() || query.isBlank()) return emptyList()
    val folded = FoldedText(text)
    if (folded.text.isEmpty()) return emptyList()
    val found = mutableListOf<IntRange>()
    for (term in query.split(WHITESPACE)) {
        if (term.isEmpty()) continue
        val needle = FoldedText(term).text
        if (needle.isEmpty()) continue
        var from = 0
        while (from + needle.length <= folded.text.length) {
            val at = folded.text.indexOf(needle, from)
            if (at < 0) break
            val start = folded.originalStart(at)
            val end = folded.originalEnd(at + needle.length)
            if (end > start) found += clusterRange(text, start, end)
            from = at + needle.length
        }
    }
    if (found.isEmpty()) return emptyList()
    found.sortWith(compareBy({ it.first }, { it.last }))
    val merged = mutableListOf<IntRange>()
    for (range in found) {
        val last = merged.lastOrNull()
        if (last != null && range.first <= last.last) {
            merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
        } else {
            merged += range
        }
    }
    return merged
}

/** Text folded to match without case or Latin/Greek/Cyrillic/Hebrew/Arabic accents, keeping each character's source place. */
private class FoldedText(source: String) {
    val text: String
    private val starts: IntArray
    private val ends: IntArray

    init {
        val out = StringBuilder(source.length)
        val from = ArrayList<Int>(source.length)
        val to = ArrayList<Int>(source.length)
        for (i in source.indices) {
            val chunk = Normalizer.normalize(source.substring(i, i + 1), Normalizer.Form.NFKD)
            for (c in chunk) {
                if (suggestionAccent(c)) continue
                out.append(Character.toLowerCase(c))
                from.add(i)
                to.add(i + 1)
            }
        }
        text = out.toString()
        starts = from.toIntArray()
        ends = to.toIntArray()
    }

    fun originalStart(at: Int): Int = starts[at]

    fun originalEnd(exclusive: Int): Int = ends[exclusive - 1]
}

private fun suggestionAccent(c: Char): Boolean = Character.getType(c) == Character.NON_SPACING_MARK.toInt() &&
    (c in '\u0300'..'\u036F' || c in '\u0483'..'\u0487' || c in '\u0591'..'\u05C7' || c in '\u0610'..'\u06ED' ||
        c in '\u1AB0'..'\u1AFF' || c in '\u1DC0'..'\u1DFF')

/** A match grown to whole character clusters so a vowel sign or combining mark is never left outside it. */
private fun clusterRange(text: String, start: Int, end: Int): IntRange {
    var first = start
    var last = end
    while (first > 0 && suggestionAttachesToPrevious(text, first)) first--
    while (last < text.length && suggestionAttachesToPrevious(text, last)) last++
    return first until last
}

private fun suggestionAttachesToPrevious(text: String, index: Int): Boolean {
    if (index <= 0 || index >= text.length) return false
    val c = text[index]
    return when (Character.getType(c)) {
        Character.NON_SPACING_MARK.toInt(), Character.COMBINING_SPACING_MARK.toInt(), Character.ENCLOSING_MARK.toInt() -> true
        else -> Character.isLowSurrogate(c) || c == '\u200D' || (c in '\uFE00'..'\uFE0F')
    }
}

private val WHITESPACE = Regex("\\s+")

/** The trailing "put in the search field" button: a rotated arrowUp, mirrored right to left. */
@Composable
private fun FillSearchButton(
    description: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val c = Weave.colors
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    val rotation = if (mirrored) FILL_ROTATION else -FILL_ROTATION
    Box(
        modifier.size(Weave.size.touchMin).weaveInteractive(WeaveAction.Click(onClick, label = description), source, enabled),
        contentAlignment = Alignment.Center,
    ) {
        WeaveSurface(
            Modifier.size(Weave.size.controlMd),
            shape = Weave.shapes.round,
            contentColor = if (enabled) c.textSecondary else c.textDisabled,
            contentAlignment = Alignment.Center,
            interaction = remember(source) { WeaveInteraction(source, WeaveIndication.PressScale) },
        ) {
            WeaveIcon(
                icon = Weave.icons.arrowUp,
                contentDescription = description,
                modifier = Modifier.graphicsLayer { rotationZ = rotation },
                size = Weave.size.iconMd,
            )
        }
    }
}

@Immutable
private data class SuggestionRowId(val kind: WeaveSuggestionKind, val key: Any, val occurrence: Int)

private data class SuggestionEntry(val suggestion: WeaveSuggestion, val id: SuggestionRowId)

@Stable
private class SuggestionFocusHub {
    val requesters = HashMap<SuggestionRowId, FocusRequester>()
    var previousIds: List<SuggestionRowId> = emptyList()
    var pending: SuggestionRowId? = null
    var started = false
}

/** The row after [removed] that is still there, or the one before it when it was the last row. */
private fun nextActiveRow(
    previous: List<SuggestionRowId>,
    active: Set<SuggestionRowId>,
    removed: SuggestionRowId,
): SuggestionRowId? {
    val at = previous.indexOf(removed)
    if (at < 0) return active.firstOrNull()
    for (i in at + 1 until previous.size) if (previous[i] in active) return previous[i]
    for (i in at - 1 downTo 0) if (previous[i] in active) return previous[i]
    return null
}

/** Runs an action once for a quick double tap: the second one within the double-tap time is ignored. */
@Composable
internal fun rememberTapGate(key: Any? = null): (() -> Unit) -> Unit {
    var acted by remember(key) { mutableStateOf(false) }
    val timeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    LaunchedEffect(acted, timeout) {
        if (acted) {
            delay(timeout)
            acted = false
        }
    }
    return { action ->
        if (!acted) {
            acted = true
            action()
        }
    }
}

private const val RECENT = "Recent"
private const val CLEAR = "Clear"
private const val RECENT_KIND = "recent search"
private const val SUGGESTION_KIND = "suggestion"
private const val RESULT_KIND = "result"
private const val FILL_ROTATION = 45f

@Preview
@Composable
private fun WeaveSearchSuggestionsPreview() {
    WeavePreview {
        WeaveSearchSuggestions(
            query = "chai",
            suggestions = listOf(
                WeaveSuggestion(1, "chai near Jayanagar", WeaveSuggestionKind.Recent),
                WeaveSuggestion(2, "chai tapri Indiranagar", WeaveSuggestionKind.Suggestion, subtitle = "Tea stall"),
                WeaveSuggestion(3, "Chai Point, MG Road", WeaveSuggestionKind.Result, subtitle = "Open until 11 pm"),
            ),
            onSelect = {},
            onFill = {},
            onRemoveRecent = {},
            onClearRecents = {},
        )
    }
}
