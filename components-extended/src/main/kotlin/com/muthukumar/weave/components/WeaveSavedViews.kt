package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.delay

/** One saved filter in a [WeaveSavedViews] row: a stable [key], its visible [name], an optional [icon] and [count]. */
@Immutable
public data class WeaveSavedView(
    val key: Any,
    val name: String,
    val icon: ImageVector? = null,
    val count: Int? = null,
)

/**
 * A single-choice row of saved filters, with a trailing "Save view" button when [onSaveCurrent] is given. The chosen
 * chip is lit; tapping the chosen chip again still calls [onSelect], so the app can clear the choice (pass
 * `selected = null`).
 *
 * Rename and delete are offered in each chip's context menu (a long press or a right click) and to a screen reader as
 * its "More options" action; with neither [onRename] nor [onDelete] there is no menu, no long press and no extra
 * action. Delete is shown in the danger tone. Delete asks for nothing here — the app calls [onDelete] and offers undo
 * itself (for example a snackbar with an Undo action). A view whose name is too long for the screen ends in an
 * ellipsis inside its chip.
 *
 * The "Save view" chip stands last and is a button, not a choice: a screen reader does not read it as part of the
 * single-choice group. With no views and no [onSaveCurrent] the component takes no room.
 *
 * Use it for filters a person saves and names. Don't use it for fixed scopes — use [WeaveSearchScopes] instead.
 *
 * @param views the saved views, in order.
 * @param selected the key of the chosen view, or null for none.
 * @param onSelect called with the tapped view, including when it is already chosen.
 * @param modifier applied to the chip row.
 * @param onSaveCurrent called when "Save view" is tapped; null hides the button.
 * @param onRename called when "Rename" is chosen for a view; null hides that menu item.
 * @param onDelete called when "Delete" is chosen for a view; null hides that menu item.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["saved views", "saved filters", "search", "chips", "context menu", "filters"],
)
@NonRestartableComposable
@Composable
public fun WeaveSavedViews(
    views: List<WeaveSavedView>,
    selected: Any?,
    onSelect: (WeaveSavedView) -> Unit,
    modifier: Modifier = Modifier,
    onSaveCurrent: (() -> Unit)? = null,
    onRename: ((WeaveSavedView) -> Unit)? = null,
    onDelete: ((WeaveSavedView) -> Unit)? = null,
) {
    val maxChipWidth = (Weave.window.widthDp - Weave.space.screenGutter * 2).coerceAtLeast(Weave.size.touchMin)
    val saveGate = rememberTapGate(views.size)
    SavedViewsRow(modifier = modifier) {
        views.forEachIndexed { index, view ->
            key(index, view) {
                val tap = rememberTapGate()
                val hasMenu = onRename != null || onDelete != null
                val numberText = view.count?.let { WeaveFormat.number(it.toDouble()) }
                val visibleText = if (numberText != null) "${view.name} $numberText" else view.name
                val spoken = if (numberText != null) "${view.name}, $numberText" else view.name
                val menu = Modifier
                    .chipTouchTarget()
                    .widthIn(min = Weave.size.touchMin, max = maxChipWidth)
                    .weaveContextMenu(enabled = hasMenu, label = MENU_OPTIONS) { dismiss ->
                        if (onRename != null) {
                            WeaveMenuItem(
                                text = RENAME,
                                onClick = {
                                    dismiss()
                                    onRename(view)
                                },
                                icon = Weave.icons.edit,
                            )
                        }
                        if (onDelete != null) {
                            WeaveMenuItem(
                                text = DELETE,
                                onClick = {
                                    dismiss()
                                    onDelete(view)
                                },
                                icon = Weave.icons.delete,
                                danger = true,
                            )
                        }
                    }
                    .testTag("weave-saved-view-$index")
                if (numberText != null) {
                    // The name and count are drawn together in the leading slot, hidden from accessibility;
                    // the chip says "Name, 12" once as its own description.
                    WeaveChip(
                        text = "",
                        selected = view.key == selected,
                        onClick = { tap { onSelect(view) } },
                        modifier = menu.semantics { contentDescription = spoken },
                        leading = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
                            ) {
                                if (view.icon != null) {
                                    WeaveIcon(view.icon, contentDescription = null, size = Weave.size.iconSm)
                                }
                                WeaveText(
                                    visibleText,
                                    Modifier.clearAndSetSemantics { },
                                    style = Weave.type.label,
                                    maxLines = 1,
                                )
                            }
                        },
                    )
                } else {
                    WeaveChip(
                        text = visibleText,
                        selected = view.key == selected,
                        onClick = { tap { onSelect(view) } },
                        modifier = menu,
                        icon = view.icon,
                    )
                }
            }
        }
        if (onSaveCurrent != null) {
            key("save-view") {
                SaveViewChip(
                    onClick = { saveGate { onSaveCurrent() } },
                    modifier = Modifier.testTag("weave-save-view"),
                )
            }
        }
    }
}

/** The single-choice chip row, answering intrinsic height itself so a parent that asks never measures the scroll row. */
@Composable
private fun SavedViewsRow(modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    val height = with(LocalDensity.current) { Weave.size.touchMin.roundToPx() }
    Layout(
        modifier = modifier,
        content = { WeaveChipRow(singleChoice = true, content = content) },
        measurePolicy = SavedViewsRowMeasure(height),
    )
}

private class SavedViewsRowMeasure(private val rowHeight: Int) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val placeable = measurables.single().measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = rowHeight

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = rowHeight

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = rowHeight

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = rowHeight
}

/** The trailing "Save view" chip: the same pill as a chip, but a button and not one of the single-choice chips. */
@Composable
private fun SaveViewChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    WeaveSurface(
        WeaveAction.Click(onClick),
        WeaveIndication.NoRipple,
        modifier.chipTouchTarget().widthIn(min = Weave.size.touchMin),
        shape = Weave.shapes.pill,
        border = c.border,
        contentColor = c.textSecondary,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.heightIn(min = Weave.space.space8).padding(horizontal = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveIcon(Weave.icons.add, contentDescription = null, size = Weave.size.iconSm)
            WeaveText(SAVE_VIEW, style = Weave.type.label, maxLines = 1)
        }
    }
}

/**
 * Runs the first tap of a quick double tap once and ignores its second tap, resetting after the view configuration's
 * double-tap time. Keying it separates the taps of unrelated controls.
 */
@Composable
private fun rememberTapGate(key: Any? = null): (() -> Unit) -> Unit {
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

/** Gives a chip a 48dp-tall tap target while its pill keeps its own height, centred. */
@Composable
private fun Modifier.chipTouchTarget(): Modifier {
    val reach = with(LocalDensity.current) { Weave.size.touchMin.roundToPx() }
    return then(SavedChipTouchTargetModifier(reach))
}

private class SavedChipTouchTargetModifier(private val minHeight: Int) : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints.copy(minHeight = 0, minWidth = 0))
        val width = maxOf(placeable.width, minHeight).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = maxOf(placeable.height, minHeight).coerceIn(constraints.minHeight, constraints.maxHeight)
        return layout(width, height) {
            placeable.placeRelative((width - placeable.width) / 2, (height - placeable.height) / 2)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        maxOf(measurable.minIntrinsicHeight(width), minHeight)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        maxOf(measurable.maxIntrinsicHeight(width), minHeight)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        maxOf(measurable.minIntrinsicWidth(height), minHeight)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        maxOf(measurable.maxIntrinsicWidth(height), minHeight)

    override fun equals(other: Any?): Boolean = other is SavedChipTouchTargetModifier && other.minHeight == minHeight

    override fun hashCode(): Int = minHeight
}

private const val SAVE_VIEW = "Save view"
private const val RENAME = "Rename"
private const val DELETE = "Delete"
private const val MENU_OPTIONS = "More options"

@Preview
@Composable
private fun WeaveSavedViewsPreview() {
    WeavePreview {
        WeaveSavedViews(
            views = listOf(
                WeaveSavedView("overdue", "Overdue", count = 4),
                WeaveSavedView("week", "This week", count = 9),
            ),
            selected = "overdue",
            onSelect = {},
            onSaveCurrent = {},
            onRename = {},
            onDelete = {},
        )
    }
}
