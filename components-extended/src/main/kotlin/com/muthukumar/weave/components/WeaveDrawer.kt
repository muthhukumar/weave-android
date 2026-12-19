package com.muthukumar.weave.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A push drawer: opening slides the drawer in from the start and pushes the screen aside under a scrim.
 * Tap the scrim or press back to close.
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
    val progress by animateFloatAsState(if (open) 1f else 0f, motion.gentle(), label = "weave-drawer")
    val scrim = Weave.colors.scrim
    BackHandler(enabled = open) { onOpenChange(false) }
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        // A share of the window, never wider than the size token (a tablet drawer stays readable).
        val drawerWidth = (maxWidth * Weave.metrics.drawerWidth).coerceAtMost(Weave.size.drawerMaxWidth)
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = drawerWidth.toPx() * progress }) {
            content()
            if (open || progress > 0f) {
                WeaveSurface(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = progress }
                        .pointerInput(open) { if (open) detectTapGestures { onOpenChange(false) } },
                    ground = scrim,
                ) {}
            }
        }
        if (open || progress > 0f) {
            WeaveSurface(
                Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = -drawerWidth.toPx() * (1f - progress) },
                ground = Weave.colors.surfaceRaised,
                lift = WeaveLift.Overlay,
                propagateMinConstraints = true,
            ) {
                Column(Modifier.statusBarsPadding().navigationBarsPadding().padding(Weave.space.space4), content = drawerContent)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveDrawerPreview() {
    WeavePreview { WeaveDrawer(open = false, onOpenChange = {}, drawerContent = { WeaveText("Projects") }) { WeaveText("Screen") } }
}
