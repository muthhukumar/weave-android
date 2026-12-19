package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveOverlayTier
import com.muthukumar.weave.WeaveOverlayWindow
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrimAndPanel
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.components.internal.ignoreInputWhen
import com.muthukumar.weave.components.internal.keepTaps
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveMovingTopCorners
import com.muthukumar.weave.weaveOverlayImePadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A modal task over the whole screen: creating or editing something. It rises from the bottom edge over a
 * dimming scrim and drops back down when it closes. The top bar has a close button (an X, never a back arrow: the
 * user leaves the task, they do not go up a level), the title, and the one action that finishes the task.
 *
 * The body scrolls, stays clear of the keyboard and the system bars, and brings the focused field into view. Menus,
 * [WeaveDialog]s, [WeaveSheet]s and pickers open over it: put them in [content], or beside the sheet.
 *
 * On an Expanded window the same task is a centred panel [Weave.size.contentMaxWidth] wide and 92% of the available
 * height with the dialog shape, over the scrim, and arrives and leaves with the dialog motion (scale + fade) rather
 * than the bottom sheet's rise; status-bar icons are chosen for the scrim behind it, not the panel.
 * Unfolding or resizing across the width while it is open keeps the typed text and scroll position, because the
 * content is never rebuilt. The keyboard does not jump the panel: its height follows the keyboard smoothly and the
 * focused field scrolls into view. A tap on the scrim is deliberately inert — it never calls [onDismiss], so typed
 * work cannot be thrown away by a stray tap; close with the X or system Back.
 *
 * Use it for every creation or editing flow, for more than one field, for content that would overflow a
 * [WeaveSheet], and for flows that open pickers of their own. [onDismiss] is also where unsaved work is
 * protected: show a [WeaveDialog] there instead of closing. Like a [WeaveSheet], it takes the focus from a field
 * underneath as it opens. Close and the action act once on two quick taps, and taps during the exit animation do
 * nothing.
 *
 * @param visible whether the sheet shows; set false (in [onDismiss]) to drop it away.
 * @param onDismiss called by the close button and system back; never by a tap on the scrim.
 * @param title what the task is ("New task"); also the sheet's heading and pane title.
 * @param actionText the finishing action, a verb ("Create", "Save"); null for a sheet that only closes.
 * @param onAction called by the action.
 * @param modifier applied to the sheet panel.
 * @param actionEnabled false greys the action out until the form is complete.
 * @param actionLoading true shows a spinner in the action while the work is saved.
 * @param bottomBar what stays in reach under the scrolling body, above the keyboard, below a hairline: a second way to
 * finish ("Save & new"), or a way out of a list ("New project"). Null for none.
 * @param contentInset the left and right inset of the body. Zero for a body of plain [WeaveListRow]s and
 * [WeaveSectionHeader]s, which bring their own and then press edge to edge.
 * @param content the form: fields stacked with the space between form sections.
 */
@WeaveComponent(
    WeaveCategory.Overlays,
    since = "0.1.0",
    keywords = ["full screen sheet", "form", "create", "edit", "task", "modal"],
)
@WeaveChanged(
    "0.2.0",
    "Renders as a centred contentMaxWidth, 92%-height dialog panel on Expanded windows, keeps content state across " +
        "width changes, makes the scrim inert, follows the keyboard smoothly, and guards close and action against double taps",
)
@Composable
public fun WeaveFullScreenSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    actionText: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionEnabled: Boolean = true,
    actionLoading: Boolean = false,
    bottomBar: (@Composable () -> Unit)? = null,
    contentInset: Dp = Weave.space.screenGutter,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    val expanded = Weave.window.width == WeaveWidthClass.Expanded
    val ground = Weave.colors.sheetGround
    val behindStatusBar = if (expanded) Weave.colors.scrim.compositeOver(Weave.colors.background) else ground
    val scope = rememberCoroutineScope()
    val doubleTapTime = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val latestVisible by rememberUpdatedState(visible)
    val latestDismiss by rememberUpdatedState(onDismiss)
    val latestAction by rememberUpdatedState(onAction)
    var closeLocked by remember { mutableStateOf(false) }
    var actionLocked by remember { mutableStateOf(false) }

    val requestClose: () -> Unit = {
        if (latestVisible && !closeLocked) {
            closeLocked = true
            latestDismiss()
            scope.launch {
                withFrameNanos { }
                if (latestVisible) closeLocked = false
            }
        }
    }
    val requestAction: () -> Unit = {
        if (latestVisible && !actionLocked) {
            actionLocked = true
            latestAction()
            scope.launch {
                // As long as a second tap still belongs to the first; after that a save that failed can be tried again.
                delay(doubleTapTime)
                if (latestVisible) actionLocked = false
            }
        }
    }
    LaunchedEffect(visible) {
        closeLocked = false
        actionLocked = false
    }

    WeaveOverlayWindow(
        visible = visible,
        onDismissRequest = requestClose,
        leavesFieldBelow = true,
        paneTitle = title.takeIf { it.isNotBlank() },
        behindStatusBar = behindStatusBar,
    ) { transition ->
        BoxWithConstraints(Modifier.fillMaxSize().weaveOverlayImePadding(transition)) {
            val alignment = if (expanded) Alignment.Center else Alignment.BottomCenter
            val shape = if (expanded) Weave.shapes.dialog else RectangleShape
            val panelModifier = if (expanded) {
                modifier
                    .widthIn(max = Weave.size.contentMaxWidth)
                    .fillMaxWidth()
                    .fillMaxHeight(Weave.metrics.sheetMaxHeight)
            } else {
                modifier.fillMaxSize()
            }
            // Not safeDrawing: that has the keyboard in it, also the one of a field underneath that is going away.
            val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            WeaveScrimAndPanel(
                transition = transition,
                onScrimClick = null,
                alignment = alignment,
                spec = if (expanded) motion.dialog() else motion.modalSheet(),
                // The wide panel floats clear of the bars; the phone's runs under them and keeps its content clear.
                modifier = Modifier,
            ) {
                WeaveOverlayTier {
                    val panel: @Composable () -> Unit = {
                        WeaveSurface(
                            panelModifier.keepTaps().ignoreInputWhen(visible) { !visible },
                            shape = shape,
                            ground = Weave.colors.sheetGround,
                            lift = if (expanded) WeaveLift.Overlay else WeaveLift.None,
                            contentColor = Weave.colors.text,
                            propagateMinConstraints = true,
                        ) {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(bars),
                            ) {
                                BoxWithConstraints(
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Weave.size.touchMin + Weave.space.space2)
                                        .padding(start = Weave.space.space2, end = Weave.space.screenGutter),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    val actionCap = ((maxWidth - Weave.size.touchMin - Weave.space.space4) * 0.5f)
                                        .coerceAtLeast(Weave.size.touchMin)
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                                    ) {
                                        WeaveIconButton(Weave.icons.close, "Close", requestClose, ground = false)
                                        WeaveText(
                                            title,
                                            Modifier.weight(1f).weaveHeading(),
                                            style = Weave.type.titleSmall,
                                            maxLines = 1,
                                        )
                                        WeaveVisible(actionText) { label ->
                                            Box(Modifier.widthIn(max = actionCap)) {
                                                WeaveButton(
                                                    label,
                                                    requestAction,
                                                    enabled = actionEnabled,
                                                    loading = actionLoading,
                                                    size = WeaveButtonSize.Small,
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = contentInset)
                                        .padding(top = Weave.space.space2, bottom = Weave.space.space6),
                                    verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
                                    content = content,
                                )
                                WeaveVisible(bottomBar) { bar ->
                                    Column {
                                        WeaveDivider()
                                        Box(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2)) { bar() }
                                    }
                                }
                            }
                        }
                    }
                    val hairline = if (Weave.style.elevation == WeaveElevation.Borders) Weave.colors.border else null
                    Box(
                        Modifier.then(
                            if (expanded) {
                                Modifier.windowInsetsPadding(bars)
                            } else {
                                Modifier.fillMaxSize().weaveMovingTopCorners(
                                    progress = { if (motion.reduced) 1f else transition.progress },
                                    shape = Weave.shapes.sheet,
                                    hairline = hairline,
                                )
                            },
                        ),
                    ) { panel() }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveFullScreenSheetPreview() {
    WeavePreview {
        WeaveFullScreenSheet(visible = true, onDismiss = {}, title = "New task", actionText = "Create", onAction = {}) {
            WeaveTextField("", {}, label = "Title")
        }
    }
}
