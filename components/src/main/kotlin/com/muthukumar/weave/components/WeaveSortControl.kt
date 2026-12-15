package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSortDirection
import com.muthukumar.weave.WeaveSurface

/**
 * A sort control: the current sort option and direction, with a menu to choose another option and a separate arrow
 * target that flips the direction at a tap. Use it above a list that sorts by one option and one direction; the
 * caller owns both and passes the new values back.
 *
 * The words are one 48 dp button that opens a menu of [options]. A screen reader hears the words as "Sort by Due
 * date, ascending" — the option and direction — and announces them as a button. The arrow beside it is a second
 * 48 dp button, separate and never overlapping the words: a tap on it calls [onDirectionChange] with the other
 * direction, without opening the menu. The arrow turns with the theme's motion when the direction changes,
 * including when the caller changes it, and an interrupted turn ends on the right direction. In a right-to-left
 * layout it still points up or down and is never mirrored.
 *
 * The menu lists every option with the chosen one checked, a divider when there are options, then a direction row.
 * Choosing a different option closes the menu and calls [onSelect] once with that option; choosing the option
 * already selected closes the menu without calling [onSelect]. The direction row flips the direction and leaves the
 * menu open so it can be flipped again; a second tap inside the platform double-tap window counts once, as on every
 * [WeaveMenuItem]. [label] is called for every option (never `toString()`), labels need not be equal or unique, and an
 * empty [options] list or a [selected] value that is not in it draws no checked option and never crashes. A long
 * option name shortens the words with an ellipsis and always keeps the arrow whole. The menu works from the keyboard
 * as every [WeaveMenu] does: arrows, letters and Enter.
 *
 * @param options the sort options, in menu order; values are compared with `equals` to find [selected].
 * @param selected the current option; when it is not in [options] no option is checked, and its label is still
 *   shown in the control.
 * @param onSelect called with the chosen option when it differs from [selected]; choosing the selected option only
 *   closes the menu.
 * @param direction which way the list is sorted; ascending points the arrow up, descending down.
 * @param onDirectionChange called with the other direction when the arrow or the menu's direction row is tapped.
 * @param label the words of an option; called for every option, even when two options would read the same.
 * @param modifier applied to the outermost element (the trigger and its menu anchor).
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["sort", "sort control", "sort direction", "ascending", "descending", "order"],
)
@Composable
public fun <T> WeaveSortControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    direction: WeaveSortDirection,
    onDirectionChange: (WeaveSortDirection) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val c = Weave.colors
    val labels = options.map(label)
    val selectedIndex = options.indexOfFirst { it == selected }
    val selectedLabel = if (selectedIndex >= 0) labels[selectedIndex] else label(selected)
    val flipped = direction.other()
    val words = direction.words()
    val otherWords = flipped.words()
    var menuOpen by remember { mutableStateOf(false) }
    // Turn the one up arrow to point down: 0° up (ascending), 180° down (descending). Read while drawing.
    val turn = animateFloatAsState(
        targetValue = if (direction == WeaveSortDirection.Descending) 180f else 0f,
        animationSpec = Weave.motion.snappy(),
        label = "weave-sort-arrow",
    )
    Box(modifier) {
        Layout(
            content = {
                SortWords(
                    text = "Sort: $selectedLabel",
                    description = "Sort by $selectedLabel, $words",
                    onClick = { menuOpen = true },
                )
                SortArrow(
                    description = "Change to $otherWords",
                    turn = turn,
                    onClick = { onDirectionChange(flipped) },
                )
            },
        ) { measurables, constraints ->
            val arrow = measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
            // The arrow keeps its whole target; the words take what is left and ellipsize inside it.
            val wordsMax = if (constraints.hasBoundedWidth) {
                (constraints.maxWidth - arrow.width).coerceAtLeast(0)
            } else {
                Constraints.Infinity
            }
            val words = measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = wordsMax))
            val width = words.width + arrow.width
            val height = maxOf(words.height, arrow.height)
            layout(constraints.constrainWidth(width), constraints.constrainHeight(height)) {
                words.placeRelative(0, (height - words.height) / 2)
                arrow.placeRelative(words.width, (height - arrow.height) / 2)
            }
        }
        WeaveMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
            WeaveSortMenuContent(
                options = options,
                labels = labels,
                selectedIndex = selectedIndex,
                direction = direction,
                onSelect = onSelect,
                onDirectionChange = onDirectionChange,
                onClose = { menuOpen = false },
            )
        }
    }
}

/**
 * The rows inside a [WeaveSortControl]'s menu: every option with the chosen one checked, a divider, then the
 * direction row that flips the direction and leaves the menu open. Shared with the menu snapshot.
 */
@Composable
internal fun <T> WeaveSortMenuContent(
    options: List<T>,
    labels: List<String>,
    selectedIndex: Int,
    direction: WeaveSortDirection,
    onSelect: (T) -> Unit,
    onDirectionChange: (WeaveSortDirection) -> Unit,
    onClose: () -> Unit,
) {
    options.forEachIndexed { index, option ->
        WeaveMenuItem(
            text = labels[index],
            onClick = {
                onClose()
                if (index != selectedIndex) onSelect(option)
            },
            selected = index == selectedIndex,
        )
    }
    if (options.isNotEmpty()) WeaveMenuDivider()
    WeaveMenuItem(
        text = if (direction == WeaveSortDirection.Ascending) "Ascending" else "Descending",
        onClick = { onDirectionChange(direction.other()) },
        icon = if (direction == WeaveSortDirection.Ascending) Weave.icons.arrowUp else Weave.icons.arrowDown,
    )
}

/** The words target of [WeaveSortControl]: a text-button look, a button node saying what it sorts and how. */
@Composable
private fun SortWords(text: String, description: String, onClick: () -> Unit) {
    WeaveSurface(
        action = WeaveAction.Click(onClick),
        indication = WeaveIndication.TonalRipple,
        modifier = Modifier
            .sizeIn(minWidth = Weave.size.touchMin, minHeight = Weave.size.touchMin)
            .testTag(SORT_WORDS_TAG)
            .semantics { contentDescription = description },
        shape = Weave.shapes.button,
        ground = Color.Transparent,
        contentColor = Weave.colors.accentText,
        contentAlignment = Alignment.CenterStart,
    ) {
        WeaveText(
            text,
            Modifier
                .clearAndSetSemantics { }
                .padding(horizontal = Weave.space.space2),
            style = Weave.type.label,
            color = Weave.colors.accentText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The arrow target of [WeaveSortControl]: always the full touch target, the arrow turning with [turn] degrees. */
@Composable
private fun SortArrow(description: String, turn: State<Float>, onClick: () -> Unit) {
    WeaveSurface(
        action = WeaveAction.Click(onClick),
        indication = WeaveIndication.TonalRipple,
        modifier = Modifier
            .size(Weave.size.touchMin)
            .testTag(SORT_ARROW_TAG)
            .semantics { contentDescription = description },
        shape = Weave.shapes.button,
        ground = Color.Transparent,
        contentColor = Weave.colors.accentText,
        contentAlignment = Alignment.CenterStart,
    ) {
        WeaveIcon(
            Weave.icons.arrowUp,
            contentDescription = null,
            modifier = Modifier
                .padding(start = Weave.space.space1)
                .graphicsLayer { rotationZ = turn.value },
            size = Weave.size.iconSm,
        )
    }
}

/** The direction in lowercase, as it is spoken after the option. */
private fun WeaveSortDirection.words(): String = when (this) {
    WeaveSortDirection.Ascending -> "ascending"
    WeaveSortDirection.Descending -> "descending"
}

/** The other direction: what a tap on the arrow or the direction row will do. */
private fun WeaveSortDirection.other(): WeaveSortDirection = when (this) {
    WeaveSortDirection.Ascending -> WeaveSortDirection.Descending
    WeaveSortDirection.Descending -> WeaveSortDirection.Ascending
}

/** The test tag of the words target. */
internal const val SORT_WORDS_TAG = "weave-sort-words"

/** The test tag of the arrow target. */
internal const val SORT_ARROW_TAG = "weave-sort-arrow"

@Preview
@Composable
private fun WeaveSortControlPreview() {
    WeavePreview {
        WeaveSortControl(
            options = listOf("Due date", "Priority", "Title"),
            selected = "Due date",
            onSelect = {},
            direction = WeaveSortDirection.Ascending,
            onDirectionChange = {},
            label = { it },
        )
    }
}

@Preview
@Composable
private fun WeaveSortControlDescendingPreview() {
    WeavePreview {
        WeaveSortControl(
            options = listOf("Due date", "Priority"),
            selected = "Priority",
            onSelect = {},
            direction = WeaveSortDirection.Descending,
            onDirectionChange = {},
            label = { it },
        )
    }
}
