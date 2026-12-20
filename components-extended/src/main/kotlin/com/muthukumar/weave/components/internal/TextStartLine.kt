package com.muthukumar.weave.components.internal

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.WeaveTextStartLine

/**
 * Provides [WeaveTextStartLine] at the start edge of this layout: its left edge in a left-to-right layout, its right
 * edge in a right-to-left one. A group reads the line to align its divider with the row's text.
 */
internal fun Modifier.weaveTextStart(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val line = if (layoutDirection == LayoutDirection.Rtl) placeable.width else 0
    layout(placeable.width, placeable.height, mapOf(WeaveTextStartLine to line)) {
        placeable.place(0, 0)
    }
}
