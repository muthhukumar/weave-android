package com.muthukumar.weave.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import kotlin.math.roundToInt

/**
 * Places a selection mark (a pill, an underline) over one of [count] equal cells of the width it is given.
 * [position] is the animated cell index, 0 = the first; [width] turns a cell's width into the mark's, centred
 * in the cell.
 *
 * Both are resolved while measuring and placing. Nothing is remembered about the width, so a bar that is
 * created again (back from a pushed screen, after rotation) draws its mark in the right place on its first
 * frame instead of sliding in from the start, and a gliding mark never recomposes the bar.
 */
internal fun Modifier.cellMark(count: Int, position: () -> Float, width: Density.(cell: Int) -> Int = { it }): Modifier =
    layout { measurable, constraints ->
        val cell = constraints.maxWidth / count.coerceAtLeast(1)
        val mark = width(cell).coerceAtLeast(0)
        val placeable = measurable.measure(constraints.copy(minWidth = mark, maxWidth = mark))
        layout(constraints.maxWidth, placeable.height) {
            placeable.placeRelative((cell * position() + (cell - mark) / 2f).roundToInt(), 0)
        }
    }

/** Test tag of the mark behind the selected destination, tab or segment. */
internal const val SELECTION_MARK_TAG = "weave-selection-mark"
