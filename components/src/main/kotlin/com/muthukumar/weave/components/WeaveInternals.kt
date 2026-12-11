package com.muthukumar.weave.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.muthukumar.weave.Weave
import com.muthukumar.weave.pressFeedback

/** A colour that follows [target] with the snappy spec (state changes: press, select, enable). */
@Composable
internal fun snappyColor(target: Color, label: String): State<Color> =
    animateColorAsState(target, Weave.motion.snappy(), label = label)

/** Tappable with Weave's press scale and the theme's ripple. */
internal fun Modifier.weaveTap(
    onClick: () -> Unit,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this
        .pressFeedback(source)
        .clickable(source, LocalIndication.current, enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)
}

/** An optional slot that expands in and collapses out when it is given or taken away. */
@Composable
internal fun OptionalSlot(content: (@Composable () -> Unit)?, modifier: Modifier = Modifier) {
    WeaveVisible(content, modifier) { it() }
}

/** Lays its children out side by side, each the same width (an equal share of the width it is given). */
@Composable
internal fun EqualWidthRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, modifier) { measurables, constraints ->
        val n = measurables.size.coerceAtLeast(1)
        val cell = constraints.maxWidth / n
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = cell, maxWidth = cell, minHeight = 0)) }
        val height = (placeables.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(constraints.maxWidth, height) {
            placeables.forEachIndexed { i, p -> p.place(i * cell, (height - p.height) / 2) }
        }
    }
}
