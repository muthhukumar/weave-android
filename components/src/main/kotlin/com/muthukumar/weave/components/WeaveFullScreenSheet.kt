package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A modal task over the whole screen: creating or editing something. It rises from the bottom edge over a
 * dimming scrim and drops back down when it closes. The top bar has a close button (an X, never a back arrow: the
 * user leaves the task, they do not go up a level), the title, and the one action that finishes the task.
 *
 * The body scrolls, stays clear of the keyboard and the system bars, and brings the focused field into view. Menus,
 * [WeaveDialog]s, [WeaveSheet]s and pickers open over it: put them in [content], or beside the sheet.
 *
 * Use it for every creation or editing flow, for more than one field, for content that would overflow a
 * [WeaveSheet], and for flows that open pickers of their own. [onDismiss] is also where unsaved work is
 * protected: show a [WeaveDialog] there instead of closing.
 *
 * @param visible whether the sheet shows; set false (in [onDismiss]) to drop it away.
 * @param onDismiss called by the close button and system back.
 * @param title what the task is ("New task").
 * @param actionText the finishing action, a verb ("Create", "Save"); null for a sheet that only closes.
 * @param onAction called by the action.
 * @param modifier applied to the sheet.
 * @param actionEnabled false greys the action out until the form is complete.
 * @param actionLoading true shows a spinner in the action while the work is saved.
 * @param content the form: fields stacked with the space between form sections.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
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
    content: @Composable ColumnScope.() -> Unit,
) {
    OverlayWindow(visible, onDismiss) { state ->
        val ground = Weave.colors.sheetGround
        StatusBarIconsFor(dark = ground.luminance() > 0.5f)
        ScrimAndPanel(state, onDismiss, Alignment.BottomCenter, Weave.motion.modalSheet()) {
            WeaveSurface(modifier.fillMaxSize().keepTaps(), ground = ground, contentColor = Weave.colors.text, propagateMinConstraints = true) {
                Column(Modifier.statusBarsPadding().navigationBarsPadding().imePadding()) {
                    Row(
                        // The end inset is the body's gutter, so the action lines up with the fields' edge.
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = Weave.size.touchMin + Weave.space.space2)
                            .padding(start = Weave.space.space2, end = Weave.space.screenGutter),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        WeaveIconButton(Weave.icons.close, "Close", onDismiss, ground = false)
                        WeaveText(title, Modifier.weight(1f).semantics { heading() }, style = Weave.type.titleSmall, maxLines = 1)
                        WeaveVisible(actionText) { WeaveButton(it, onAction, enabled = actionEnabled, loading = actionLoading) }
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Weave.space.screenGutter)
                            .padding(top = Weave.space.space2, bottom = Weave.space.space6),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
                        content = content,
                    )
                }
            }
        }
    }
}

/** The sheet covers the status bar in a window of its own, whose icons must suit the sheet's ground. */
@Composable
private fun StatusBarIconsFor(dark: Boolean) {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    SideEffect { WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = dark }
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
