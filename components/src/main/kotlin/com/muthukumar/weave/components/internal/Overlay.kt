package com.muthukumar.weave.components.internal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveOverlayMotion
import com.muthukumar.weave.WeaveSurface
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

/**
 * A full-screen window that opens with [visible] and stays until the exit transition has finished its last
 * frame. The system's dim and window animation are turned off: Weave draws its own scrim and motion, so
 * closing looks like opening played back instead of the window being cut away.
 *
 * The window has status-bar icons of its own: they are dark or light, whichever is easier to read on [behindStatusBar]
 * (the page under the scrim, unless the panel itself covers the bar).
 *
 * With [leavesFieldBelow] the field being typed in underneath loses its focus as the window opens: its keyboard goes
 * away for good, instead of coming back up when the window closes.
 */
@Composable
internal fun OverlayWindow(
    visible: Boolean,
    onSystemBack: () -> Unit,
    behindStatusBar: Color = Weave.colors.scrim.compositeOver(Weave.colors.background),
    leavesFieldBelow: Boolean = false,
    content: @Composable (MutableTransitionState<Boolean>) -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    val own = remember { OpenWindow() }
    val below by rememberUpdatedState(LocalFocusManager.current)
    LaunchedEffect(visible) {
        if (visible && leavesFieldBelow) {
            // The caller may sit beside the window it opens over, not in it: every Weave window underneath lets go.
            openWindows.forEach { if (it !== own) it.focus?.clearFocus(force = true) }
            below.clearFocus(force = true)
        }
    }
    // A window takes its density from the system: hand it the caller's, so an app-level font scale reaches it.
    val density = LocalDensity.current
    if (!state.isIdle || state.targetState) {
        // While it leaves, Back has nothing left to do here.
        Dialog({ if (visible) onSystemBack() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            val view = LocalView.current
            val window = (view.parent as? DialogWindowProvider)?.window
            SideEffect {
                window?.setDimAmount(0f)
                window?.setWindowAnimations(0)
                // Black beats white on anything lighter than this luminance.
                if (window != null) WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = behindStatusBar.luminance() > 0.18f
            }
            val focus = LocalFocusManager.current
            DisposableEffect(focus) {
                own.focus = focus
                openWindows += own
                onDispose { openWindows -= own }
            }
            CompositionLocalProvider(LocalDensity provides density) { content(state) }
        }
    }
}

/** The overlay windows on screen, each with the focus of its own content. Main thread only, like all of composition. */
private val openWindows = mutableListOf<OpenWindow>()

private class OpenWindow {
    var focus: FocusManager? = null
}

/**
 * `imePadding()` for a sheet's panel, for this window's own keyboard only.
 *
 * A new window is told the height of the keyboard that is still up for the field *underneath*. Plain `imePadding()`
 * follows it: the sheet opens lifted by a keyboard that is not its own, then falls as that one slides away. So the
 * keyboard counts only once a field in here has taken focus, or once the old keyboard is gone and the sheet has arrived
 * ([state] is idle). A field in here that takes focus while the old keyboard is still up lifts the sheet smoothly.
 */
@Composable
internal fun Modifier.ownImePadding(state: MutableTransitionState<Boolean>): Modifier {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val lift = Weave.motion.gentle<Float>()
    val share = remember { Animatable(0f) }
    var typing by remember { mutableStateOf(false) }
    LaunchedEffect(ime) {
        snapshotFlow { typing || (state.isIdle && ime.getBottom(density) == 0) }.first { it }
        if (ime.getBottom(density) == 0) share.snapTo(1f) else share.animateTo(1f, lift)
    }
    val own = remember(ime) { SharedIme(ime) { share.value } }
    return onFocusChanged { if (it.hasFocus) typing = true }.windowInsetsPadding(own)
}

/** [share] of the keyboard's height; read while measuring, so a moving keyboard never recomposes the sheet. */
private class SharedIme(private val ime: WindowInsets, private val share: () -> Float) : WindowInsets {
    override fun getBottom(density: Density): Int = (ime.getBottom(density) * share()).roundToInt()
    override fun getTop(density: Density): Int = 0
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = 0
    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = 0
}

/** The scrim and a panel, entering and leaving together with [motion]. */
@Composable
internal fun ScrimAndPanel(
    state: MutableTransitionState<Boolean>,
    onDismiss: () -> Unit,
    alignment: Alignment,
    motion: WeaveOverlayMotion,
    panel: @Composable () -> Unit,
) {
    val scrim = Weave.colors.scrim
    val dismiss by rememberUpdatedState(onDismiss)
    AnimatedVisibility(state, enter = EnterTransition.None, exit = ExitTransition.None, label = "weave-overlay") {
        Box(Modifier.fillMaxSize(), contentAlignment = alignment) {
            WeaveSurface(
                Modifier
                    .fillMaxSize()
                    .animateEnterExit(enter = motion.scrimEnter, exit = motion.scrimExit)
                    .pointerInput(Unit) { detectTapGestures { dismiss() } },
                ground = scrim,
            ) {}
            Box(Modifier.animateEnterExit(enter = motion.enter, exit = motion.exit)) { panel() }
        }
    }
}

/** Keeps taps on a panel's empty areas in the panel: without it they reach the scrim underneath and close it. */
internal fun Modifier.keepTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }
