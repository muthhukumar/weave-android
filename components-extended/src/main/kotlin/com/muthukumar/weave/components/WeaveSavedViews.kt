package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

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
    WeaveChipRow(modifier, singleChoice = true) {
        // By its key, so the views after a deleted one stay the same chips and glide; equal keys are told apart by their turn.
        // Counted in here: this block also runs by itself.
        val turns = HashMap<Any, Int>()
        views.forEachIndexed { index, view ->
            val turn = turns.getOrElse(view.key) { 0 }
            turns[view.key] = turn + 1
            key(view.key, turn) {
                val tap = rememberTapGate()
                WeaveChip(
                    text = view.name,
                    selected = view.key == selected,
                    onClick = { tap { onSelect(view) } },
                    modifier = Modifier
                        .widthIn(max = maxChipWidth)
                        .weaveContextMenu(enabled = onRename != null || onDelete != null, label = MENU_OPTIONS) { dismiss ->
                            if (onRename != null) {
                                WeaveMenuItem(RENAME, { dismiss(); onRename(view) }, icon = Weave.icons.edit)
                            }
                            if (onDelete != null) {
                                WeaveMenuItem(DELETE, { dismiss(); onDelete(view) }, icon = Weave.icons.delete, danger = true)
                            }
                        }
                        .testTag("weave-saved-view-$index"),
                    icon = view.icon,
                    count = view.count,
                )
            }
        }
        if (onSaveCurrent != null) {
            key(SAVE_VIEW) {
                SaveViewChip({ saveGate { onSaveCurrent() } }, Modifier.testTag("weave-save-view"))
            }
        }
    }
}

/** The trailing "Save view" chip: the same pill as a chip, but a button and not one of the single-choice chips. */
@Composable
private fun SaveViewChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    WeaveSurface(
        WeaveAction.Click(onClick),
        WeaveIndication.NoRipple,
        modifier.heightIn(min = Weave.space.space8),
        shape = Weave.shapes.pill,
        border = c.border,
        contentColor = c.textSecondary,
        pressScale = SAVE_CHIP_PRESS_SCALE,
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

private const val SAVE_VIEW = "Save view"
private const val SAVE_CHIP_PRESS_SCALE = 0.94f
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
