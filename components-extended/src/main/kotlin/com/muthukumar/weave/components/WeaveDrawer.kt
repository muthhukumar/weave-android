package com.muthukumar.weave.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveOverlayTier
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlin.math.abs
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * A push drawer: opening slides the drawer in from the start and pushes the screen aside under a scrim, and a
 * horizontal drag moves both the panel and the scrim with the finger. Tap the scrim or press back to close.
 *
 * The panel's ground is sheetGround and its content reads the overlay tier one step above the page in dark mode.
 *
 * @param open whether the drawer is open.
 * @param onOpenChange called with the new state (scrim tap, back).
 * @param drawerContent the drawer's content.
 * @param modifier applied to the whole layout.
 * @param content the screen.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveDrawer(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    drawerContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motion = Weave.motion
    val progress = remember { Animatable(if (open) 1f else 0f) }
    // Reduce motion keeps the drawer in place and fades it in and out instead; motion.enter is that short fade there.
    val fade = remember { Animatable(if (open && motion.reduced) 0f else 1f) }
    var shown by remember { mutableStateOf(open) }
    val scope = rememberCoroutineScope()
    val latestOpen by rememberUpdatedState(onOpenChange)
    LaunchedEffect(open, motion) {
        if (open) {
            val wasShown = shown
            shown = true
            if (motion.reduced) {
                progress.snapTo(1f)
                if (!wasShown) fade.snapTo(0f)
                fade.animateTo(1f, motion.enter<Float>())
            } else {
                fade.snapTo(1f)
                progress.animateTo(1f, motion.gentle())
            }
        } else if (shown) {
            if (motion.reduced) {
                fade.animateTo(0f, motion.color<Float>())
                progress.snapTo(0f)
            } else {
                progress.animateTo(0f, motion.gentle())
            }
            shown = false
            fade.snapTo(0f)
        }
    }
    val scrim = Weave.colors.scrim
    BackHandler(enabled = open) { onOpenChange(false) }
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        // A share of the window, never wider than the size token (a tablet drawer stays readable).
        val drawerWidth = (maxWidth * Weave.metrics.drawerWidth).coerceAtMost(Weave.size.drawerMaxWidth)
        val drawerWidthPx = with(LocalDensity.current) { drawerWidth.toPx() }
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = drawerWidthPx * progress.value }) {
            content()
            if (shown) {
                WeaveSurface(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = (progress.value * fade.value).coerceIn(0f, 1f) }
                        .pointerInput(open) { if (open) detectTapGestures { onOpenChange(false) } },
                    ground = scrim,
                ) {}
            }
        }
        if (shown) {
            val drag = rememberDraggableState { delta ->
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    progress.snapTo((progress.value + delta / drawerWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            }
            WeaveOverlayTier {
                WeaveSurface(
                    Modifier
                        .width(drawerWidth)
                        .fillMaxHeight()
                        .testTag(DRAWER_PANEL_TAG)
                        .graphicsLayer {
                            translationX = -drawerWidthPx * (1f - progress.value)
                            alpha = fade.value.coerceIn(0f, 1f)
                        }
                        .draggable(
                            state = drag,
                            orientation = Orientation.Horizontal,
                            onDragStopped = { velocity ->
                                val settleOpen = if (abs(velocity) > drawerWidthPx * 4f) velocity > 0f else progress.value > 0.5f
                                latestOpen(settleOpen)
                                // Reduce motion settles without travel: reopening snaps open; closing fades out in effect.
                                if (!motion.reduced) scope.launch { progress.animateTo(if (settleOpen) 1f else 0f, motion.gentle()) }
                            },
                        ),
                    ground = Weave.colors.sheetGround,
                    lift = WeaveLift.Overlay,
                    propagateMinConstraints = true,
                ) {
                    Column(Modifier.statusBarsPadding().navigationBarsPadding().padding(Weave.space.space4), content = drawerContent)
                }
            }
        }
    }
}

/** The drawer panel's tag for drag and tier tests. */
internal const val DRAWER_PANEL_TAG = "weave-drawer-panel"

@Preview
@Composable
private fun WeaveDrawerPreview() {
    WeavePreview { WeaveDrawer(open = false, onOpenChange = {}, drawerContent = { WeaveText("Projects") }) { WeaveText("Screen") } }
}
