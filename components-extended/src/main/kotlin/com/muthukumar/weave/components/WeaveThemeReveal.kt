package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.WeavePreview
import kotlin.math.hypot
import kotlin.math.max

/**
 * Drives a [WeaveThemeReveal]: `scope.launch { state.reveal(tapPosition) { mode = next } }` captures the
 * screen in the old theme, applies the change, and grows the new theme out of [reveal]'s origin.
 */
@Stable
public class WeaveThemeRevealState internal constructor() {
    internal var layer: GraphicsLayer? = null
    internal var motion: WeaveMotion? = null
    internal var snapshot: ImageBitmap? by mutableStateOf(null)
    internal var origin: Offset by mutableStateOf(Offset.Zero)
    internal val radius: Animatable<Float, *> = Animatable(0f)

    /** True for the frames in which the container draws through [layer], to capture it. Off, drawing costs nothing extra. */
    internal var capturing: Boolean by mutableStateOf(false)
    internal var captured = false

    /** Captures the current look, runs [change] (switch the theme or mode), then reveals the new look from [origin]. */
    public suspend fun reveal(origin: Offset, change: () -> Unit) {
        val l = layer
        val m = motion
        if (l == null || m == null) {
            change()
            return
        }
        captured = false
        capturing = true
        try {
            // Frame callbacks run before drawing: by the second one the first frame has been drawn into the layer.
            withFrameNanos { }
            withFrameNanos { }
            if (!captured) {
                change()
                return
            }
            snapshot = l.toImageBitmap()
        } finally {
            capturing = false
        }
        this.origin = origin
        radius.snapTo(0f)
        change()
        try {
            radius.animateTo(1f, m.themeReveal())
        } finally {
            snapshot = null
        }
    }
}

/** Remembers a [WeaveThemeRevealState]. */
@Composable
public fun rememberWeaveThemeRevealState(): WeaveThemeRevealState = remember { WeaveThemeRevealState() }

/**
 * Switching theme or mode as a circle growing from the tapped control: wrap the app's content (inside
 * its theme) and call `state.reveal(origin) { … }` instead of changing the mode directly.
 * Close a sheet or dialog first when the choice is made in one: it is a window above the app and would cover the circle.
 * Give the theme the reveal switches `animateColors = false`, so the circle uncovers the crisp new colours
 * rather than a cross-fade in progress.
 *
 * @param state the reveal state.
 * @param modifier applied to the container.
 * @param content the app's content.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveThemeReveal(state: WeaveThemeRevealState, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val layer = rememberGraphicsLayer()
    state.layer = layer
    state.motion = Weave.motion
    val circle = remember { Path() }
    Box(
        modifier.drawWithContent {
            if (state.capturing) {
                layer.record { this@drawWithContent.drawContent() }
                state.captured = true
                drawLayer(layer)
            } else {
                drawContent()
            }
            val old = state.snapshot ?: return@drawWithContent
            val o = state.origin
            val far = max(hypot(o.x, o.y), max(hypot(size.width - o.x, o.y), max(hypot(o.x, size.height - o.y), hypot(size.width - o.x, size.height - o.y))))
            circle.rewind()
            circle.addOval(Rect(o, far * state.radius.value))
            clipPath(circle, ClipOp.Difference) { drawImage(old) }
        },
    ) { content() }
}

@Preview
@Composable
private fun WeaveThemeRevealPreview() {
    WeavePreview { WeaveThemeReveal(rememberWeaveThemeRevealState()) { WeaveText("App content") } }
}
