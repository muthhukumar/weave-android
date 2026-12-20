package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.delay
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSelectRole
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.LocalMenuSelection

/**
 * One row of a [WeaveMenu]: an optional icon, the label and subtitle, an optional shortcut and a check when selected.
 * Selected rows get a soft accent tint; danger rows are red.
 *
 * A long label wraps to two lines at most. The shortcut is never cut and never covers the label: it gives way
 * (disappears) before the label would have less than half the row. A screen reader hears the shortcut not at all: it
 * is a hint for people typing on a keyboard, and "Ctrl+D" read letter by letter is noise. A disabled row is greyed,
 * still reachable by a screen reader (which says "disabled"), and takes no tap or press wash.
 *
 * @param text the label.
 * @param onClick called on tap; the app closes the menu here, or leaves it open for a setting that can be changed again.
 * @param modifier applied to the row.
 * @param icon an optional leading icon.
 * @param subtitle an optional second line.
 * @param selected marks the current choice.
 * @param danger a destructive item ("Delete").
 * @param enabled false greys it out and ignores taps.
 * @param shortcut a keyboard shortcut shown at the end ("Ctrl+D"); it hides when the label needs the room.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0", keywords = ["menu item", "option", "shortcut", "disabled", "selected", "check"])
@WeaveChanged("0.2.0", "Adds a shortcut, a disabled state, a two-line label, and option semantics for the selected row")
@Composable
public fun WeaveMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    selected: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    shortcut: String? = null,
) {
    val c = Weave.colors
    val group = LocalMenuSelection.current ?: rememberSelectionGroup()
    val key = group.member(selected)
    // A double tap is one choice, and nothing is chosen while the menu closes. The flag also holds before the caller's
    // state has recomposed. A row that leaves the menu open, a setting, is ready again after it.
    val open = LocalMenuOpen.current
    var acted by remember { mutableStateOf(false) }
    val doubleTap = LocalViewConfiguration.current.doubleTapTimeoutMillis
    LaunchedEffect(open.value, acted) {
        if (!open.value || !acted) return@LaunchedEffect
        delay(doubleTap)
        acted = false
    }
    val choice: () -> Unit = {
        if (open.value && !acted) {
            acted = true
            onClick()
        }
    }
    val entry = rememberMenuEntry(enabled = enabled, label = text, selected = selected, activate = choice)
    val action = if (selected) WeaveAction.Select(true, choice, WeaveSelectRole.Option) else WeaveAction.Click(choice)
    // Inset, rounded rows: the selected tint and the wash sit inside the menu's padding, never on its edge.
    // The highlight is the card's own surface with a hover-strength wash of its text colour: a clear step in both
    // modes (about 1.25:1 dark, 1.18:1 light) rather than a dark slab or a grey that vanishes.
    val highlight = lerp(c.surfaceOverlay, c.text, Weave.opacity.hover)
    WeaveSurface(
        action,
        WeaveIndication.TonalRipple,
        modifier = modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin).menuRow(entry),
        enabled = enabled,
        shape = Weave.shapes.control,
        ground = { group.color(key, highlight, Color.Transparent) },
        contentColor = when {
            !enabled -> c.textDisabled
            danger -> c.danger
            else -> c.text
        },
        contentAlignment = Alignment.CenterStart,
    ) {
        MenuItemRow(
            text = text,
            subtitle = subtitle,
            shortcut = shortcut,
            icon = icon,
            enabled = enabled,
            checkTint = { if (!enabled) c.textDisabled else group.color(key, c.accent, Color.Transparent) },
        )
    }
}

/**
 * The row inside its surface: the icon, the label (which takes the room that is left), the shortcut when it leaves
 * the label at least half the width, and the check. It is a layout of its own because the shortcut's fate depends on
 * the measured width, which a Row cannot decide before it lays out.
 */
@Composable
private fun MenuItemRow(
    text: String,
    subtitle: String?,
    shortcut: String?,
    icon: ImageVector?,
    enabled: Boolean,
    checkTint: ColorProducer,
) {
    val c = Weave.colors
    Layout(
        content = {
            WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) }
            Column {
                WeaveText(text, maxLines = 2)
                WeaveVisible(subtitle) {
                    WeaveText(
                        it,
                        style = Weave.type.caption,
                        color = if (enabled) c.textSecondary else c.textDisabled,
                        maxLines = 1,
                    )
                }
            }
            if (shortcut != null) {
                WeaveText(
                    shortcut,
                    Modifier.clearAndSetSemantics { },
                    style = Weave.type.caption,
                    color = if (enabled) c.textTertiary else c.textDisabled,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
            WeaveIcon(Weave.icons.check, contentDescription = null, tint = checkTint, size = Weave.size.iconSm)
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3),
        measurePolicy = MenuItemMeasurePolicy(
            hasIcon = icon != null,
            hasShortcut = shortcut != null,
            gap = with(LocalDensity.current) { Weave.space.space3.roundToPx() },
        ),
    )
}

/** Places icon, label, shortcut and check; the shortcut is left out when the label would drop under half. */
private class MenuItemMeasurePolicy(
    private val hasIcon: Boolean,
    private val hasShortcut: Boolean,
    private val gap: Int,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        var index = 0
        val iconMeasurable = if (hasIcon) measurables[index++] else null
        val label = measurables[index++]
        val shortcut = if (hasShortcut) measurables[index++] else null
        val check = measurables[index].measure(Constraints())
        if (!constraints.hasBoundedWidth) {
            // In a row that scrolls sideways there is no width to share: everything keeps its natural size.
            val icon = iconMeasurable?.measure(Constraints())
            val iconWidth = icon?.width ?: 0
            val labelPlaceable = label.measure(Constraints())
            val shortcutPlaceable = shortcut?.measure(Constraints())
            val gaps = (if (iconWidth > 0) 1 else 0) + 1 + (if (shortcutPlaceable != null) 1 else 0)
            val width = iconWidth + labelPlaceable.width + check.width + (shortcutPlaceable?.width ?: 0) + gaps * gap
            val height = maxOf(icon?.height ?: 0, labelPlaceable.height, shortcutPlaceable?.height ?: 0, check.height)
            return layout(width, height) {
                var x = 0
                icon?.let {
                    it.placeRelative(x, (height - it.height) / 2)
                    x += it.width + gap
                }
                labelPlaceable.placeRelative(x, (height - labelPlaceable.height) / 2)
                x += labelPlaceable.width + gap
                shortcutPlaceable?.let {
                    it.placeRelative(x, (height - it.height) / 2)
                    x += it.width + gap
                }
                check.placeRelative(x, (height - check.height) / 2)
            }
        }
        val width = constraints.maxWidth
        val icon = iconMeasurable?.measure(Constraints())
        val iconWidth = icon?.width ?: 0
        val shortcutPlaceable = shortcut?.measure(Constraints(maxWidth = width))
        val shortcutWidth = shortcutPlaceable?.width ?: 0
        val baseGaps = (if (iconWidth > 0) 1 else 0) + 1
        // The shortcut keeps its whole width or goes: never cut, never over the label, and the label keeps half the row.
        val showShortcut = shortcutPlaceable != null &&
            width - iconWidth - shortcutWidth - check.width - (baseGaps + 1) * gap >= width / 2
        val gaps = baseGaps + if (showShortcut) 1 else 0
        val fixed = iconWidth + check.width + (if (showShortcut) shortcutWidth else 0)
        val labelPlaceable = label.measure(Constraints(maxWidth = (width - fixed - gaps * gap).coerceAtLeast(0)))
        val height = maxOf(icon?.height ?: 0, labelPlaceable.height, shortcutPlaceable?.height ?: 0, check.height)
        return layout(width, height) {
            var x = 0
            icon?.let {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width + gap
            }
            labelPlaceable.placeRelative(x, (height - labelPlaceable.height) / 2)
            x += labelPlaceable.width + gap
            val shownShortcut = if (showShortcut) shortcutPlaceable else null
            shownShortcut?.placeRelative(width - check.width - gap - shownShortcut.width, (height - shownShortcut.height) / 2)
            check.placeRelative(width - check.width, (height - check.height) / 2)
        }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val gaps = (if (hasIcon) 1 else 0) + 1 + (if (hasShortcut) 1 else 0)
        return measurables.sumOf { it.maxIntrinsicWidth(height) } + gaps * gap
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val gaps = (if (hasIcon) 1 else 0) + 1 + (if (hasShortcut) 1 else 0)
        return measurables.sumOf { it.minIntrinsicWidth(height) } + gaps * gap
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables.maxOfOrNull { it.maxIntrinsicHeight(width) } ?: 0

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables.maxOfOrNull { it.minIntrinsicHeight(width) } ?: 0
}

@Preview
@Composable
private fun WeaveMenuItemPreview() {
    WeavePreview {
        WeaveMenuItem("Sort by date", onClick = {}, icon = Weave.icons.sort, selected = true, shortcut = "Ctrl+D")
    }
}
