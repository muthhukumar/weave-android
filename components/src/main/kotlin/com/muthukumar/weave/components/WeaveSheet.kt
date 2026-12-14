package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.OverlayWindow
import com.muthukumar.weave.components.internal.ScrimAndPanel
import com.muthukumar.weave.components.internal.keepTaps
import com.muthukumar.weave.components.internal.ownImePadding
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * A bottom sheet over a scrim: a handle, a header with title, close or back and an optional action, then
 * the content. It slides up, follows a downward drag, and dismisses past a threshold or springs back.
 * For drill-in steps inside one sheet, put a [WeaveSheetPages] in the content.
 *
 * For quick, light choices: a few options, toggles, filters. Anything with a keyboard form, more than one field,
 * long scrolling content or pickers opening over it is a [WeaveFullScreenSheet]; a short confirmation is a
 * [WeaveDialog].
 *
 * Opening it takes the focus from a field underneath, wherever the sheet is called from: the keyboard drops away
 * behind it and the sheet rises to its place without moving for it. Do not hide the keyboard by hand first.
 *
 * @param visible whether the sheet shows; set false (in [onDismiss]) to slide it away.
 * @param onDismiss called on scrim tap, drag down, close, or system Back when there is no [onBack].
 * @param modifier applied to the sheet panel.
 * @param title the header title.
 * @param onBack shows a back button instead of close (inside drill-in pages), and system Back does the same: one page
 * back, not the whole sheet away. Null on the first page, where both close it.
 * @param action an optional header action (a small [WeaveButton] of kind Text).
 * @param content the sheet's content.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun WeaveSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    LaunchedEffect(visible) { if (visible) drag.snapTo(0f) }
    OverlayWindow(visible, onBack ?: onDismiss, leavesFieldBelow = true) { state ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val maxSheet = maxHeight * Weave.metrics.sheetMaxHeight
            val dismissPx = constraints.maxHeight * Weave.metrics.sheetDismissDistance
            ScrimAndPanel(state, onDismiss, Alignment.BottomCenter, motion.modalSheet()) {
                WeaveSurface(
                    modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheet)
                        .offset { IntOffset(0, drag.value.roundToInt()) }
                        .keepTaps()
                        .draggable(
                            rememberDraggableState { delta ->
                                // At once, not queued: a step running after the finger lifts would cancel the glide back and leave the sheet hanging.
                                scope.launch(start = CoroutineStart.UNDISPATCHED) { drag.snapTo((drag.value + delta).coerceAtLeast(0f)) }
                            },
                            Orientation.Vertical,
                            onDragStopped = { velocity ->
                                if (drag.value > dismissPx || velocity > dismissPx * 4) {
                                    haptics.gestureEnd()
                                    onDismiss()
                                } else {
                                    drag.animateTo(0f, motion.snappy())
                                }
                            },
                        ),
                    shape = Weave.shapes.sheet,
                    ground = Weave.colors.sheetGround,
                    lift = WeaveLift.Overlay,
                    propagateMinConstraints = true,
                ) {
                Column(Modifier.navigationBarsPadding().ownImePadding(state)) {
                    Box(Modifier.fillMaxWidth().padding(top = Weave.space.space2), contentAlignment = Alignment.Center) {
                        WeaveSurface(Modifier.size(Weave.space.space8, Weave.space.space1), shape = Weave.shapes.pill, ground = Weave.colors.border) {}
                    }
                    WeaveVisible(title) { text ->
                        // Close or back at the start, the title centred, the action at the end.
                        Box(Modifier.fillMaxWidth().padding(horizontal = Weave.space.space2), contentAlignment = Alignment.Center) {
                            AnimatedContent(onBack, Modifier.align(Alignment.CenterStart), transitionSpec = { motion.fadeThrough() }, label = "weave-sheet-lead") { back ->
                                WeaveIconButton(
                                    if (back != null) Weave.icons.back else Weave.icons.close,
                                    if (back != null) "Back" else "Close",
                                    onClick = back ?: onDismiss,
                                    ground = false,
                                )
                            }
                            // Out and in on the same beat as the button beside it and the pages below ([WeaveSheetPages]).
                            AnimatedContent(
                                text,
                                Modifier.padding(horizontal = Weave.size.touchMin + Weave.space.space1),
                                transitionSpec = { motion.fadeThrough() },
                                contentAlignment = Alignment.Center,
                                label = "weave-sheet-title",
                            ) { WeaveText(it, Modifier.fillMaxWidth(), style = Weave.type.titleSmall, maxLines = 1, textAlign = TextAlign.Center) }
                            WeaveVisible(action, Modifier.align(Alignment.CenterEnd)) { it() }
                        }
                    }
                    Column(Modifier.padding(Weave.space.sheetInset), verticalArrangement = Arrangement.spacedBy(Weave.space.space2), content = content)
                }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSheetPreview() {
    WeavePreview { WeaveSheet(visible = true, onDismiss = {}, title = "Sort by") { WeaveText("Sheet content") } }
}
