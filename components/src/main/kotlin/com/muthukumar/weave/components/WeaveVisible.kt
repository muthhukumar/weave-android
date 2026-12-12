package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * Shows [content] for a value that may be missing, with motion: it expands in when [value] becomes
 * non-null and collapses out when it becomes null, still showing the last value while it leaves.
 * Use it instead of `value?.let { … }` for optional UI (an error line, a subtitle, a badge).
 *
 * @param value the value to show; null hides the content.
 * @param modifier applied to the animated container.
 * @param content the UI for the value.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun <T : Any> WeaveVisible(
    value: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    // The last non-null value, so the content keeps its text while it collapses away.
    val last = remember { LastValue<T>() }
    if (value != null) {
        last.value = value
    } else if (last.value == null) {
        // An optional slot nobody has filled yet (most of a list row's) costs nothing.
        last.startedEmpty = true
        return
    }
    val state = remember { MutableTransitionState(!last.startedEmpty) }
    state.targetState = value != null
    val (enter, exit) = Weave.motion.expandCollapse()
    AnimatedVisibility(
        visibleState = state,
        modifier = modifier,
        enter = enter,
        exit = exit,
        label = "weave-visible",
    ) {
        last.value?.let { content(it) }
    }
}

private class LastValue<T : Any> {
    var value: T? = null

    /** True when the slot was first composed without a value: its first value then expands in instead of appearing. */
    var startedEmpty = false
}

@Preview
@Composable
private fun WeaveVisiblePreview() {
    WeavePreview { WeaveVisible("Shown while the value is set") { WeaveText(it) } }
}
