package com.muthukumar.weave

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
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
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

/**
 * What an overlay window reports about itself while it opens and closes: read it in [WeaveOverlayWindow]'s content to
 * move the panel yourself, and read [progress] in a draw or layout block so a moving overlay never recomposes.
 *
 * The window stays on screen until it is [isIdleClosed], so content that reads the item being shown keeps its last
 * value until the exit has finished; [rememberWhileOpen] does that for you.
 *
 * @property visible the window's target: true while it is asked to show, including while it still animates in.
 * @property progress how far the window has opened: 0 before it opens, 1 when it is open, and on the way back in
 *   between when it closes; under reduce motion each change is at its end at once.
 * @property isIdleClosed true once the exit has finished and no animation is left, so the window can be removed.
 */
@Stable
public class WeaveOverlayTransition internal constructor(internal val state: MutableTransitionState<Boolean>) {
    private val prog = Animatable(0f)
    private val originState = mutableStateOf(TransformOrigin(0f, 0f))

    public val visible: Boolean get() = state.targetState

    public val progress: Float get() = prog.value

    public val isIdleClosed: Boolean get() = state.isIdle && !state.targetState

    /** The corner or edge the content grows out of: set by a popup's placement, a panel reads it for its motion. */
    internal val origin: TransformOrigin get() = originState.value

    internal val isIdle: Boolean get() = state.isIdle

    /** Tells [origin] where the content touches its anchor. Written while measuring, read while composing the panel. */
    internal fun placeOrigin(origin: TransformOrigin) {
        if (originState.value != origin) originState.value = origin
    }

    /** Runs [progress] to the window's end on the theme's layout spring; reduce motion snaps it there. */
    internal suspend fun settle(visible: Boolean, spec: FiniteAnimationSpec<Float>) {
        prog.animateTo(if (visible) 1f else 0f, spec)
    }
}

/**
 * The transition of a panel that has no window of its own: a [WeaveScrimAndPanel] with `scrim = false` in the app's
 * layout. [WeaveOverlayWindow] and [WeavePopup] make theirs and hand it to their content.
 *
 * @param visible whether the panel shows; it animates in and out as this changes.
 */
@Composable
public fun rememberWeaveOverlayTransition(visible: Boolean): WeaveOverlayTransition {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    return rememberWeaveOverlayTransition(state)
}

/** The transition of one window, kept in step with [state]'s target. */
@Composable
internal fun rememberWeaveOverlayTransition(state: MutableTransitionState<Boolean>): WeaveOverlayTransition {
    val transition = remember { WeaveOverlayTransition(state) }
    val spec = Weave.motion.gentle<Float>()
    val visible = state.targetState
    LaunchedEffect(transition, spec, visible) { transition.settle(visible, spec) }
    return transition
}

/**
 * A full-screen overlay window: a sheet, a dialog, a full-screen sheet. It opens with [visible] and stays until the
 * exit transition has drawn its last frame. The system's dim and its window animation are turned off, because Weave
 * draws its own scrim and motion: closing then looks like opening played back, instead of the window being cut away.
 *
 * Use it as the window of a new overlay. Content that only covers part of the screen is a [WeaveScrimAndPanel] inside
 * it. The window has status-bar icons of its own: dark or light, whichever reads better on [behindStatusBar] (the page
 * under the scrim, unless the panel itself covers the bar).
 *
 * @param visible whether the window shows; set it false to play the exit and remove the window at its end.
 * @param onDismissRequest called on system Back, unless [dismissOnBack] is false.
 * @param modifier applied to the window's content.
 * @param dismissOnBack false keeps Back from closing the window: the press is swallowed and [onDismissRequest] is not
 *   called. True for content that must be answered in the window itself.
 * @param leavesFieldBelow true takes the focus from the field being typed in under the window as it opens, so that
 *   field's keyboard goes away for good instead of coming back up when the window closes.
 * @param paneTitle the window's title for a screen reader, e.g. the sheet's own title. Null adds no title.
 * @param behindStatusBar the colour behind the status bar, which decides how light or dark the status-bar icons are:
 *   the page under the scrim by default.
 * @param content the window's content, with its [WeaveOverlayTransition].
 */
@Composable
public fun WeaveOverlayWindow(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBack: Boolean = true,
    leavesFieldBelow: Boolean = false,
    paneTitle: String? = null,
    behindStatusBar: Color = Weave.colors.scrim.compositeOver(Weave.colors.background),
    content: @Composable (WeaveOverlayTransition) -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    val transition = rememberWeaveOverlayTransition(state)
    val own = remember { OpenWindow() }
    val below by rememberUpdatedState(LocalFocusManager.current)
    LaunchedEffect(visible) {
        if (visible && leavesFieldBelow) {
            openWindows.forEach { if (it !== own) it.focus?.clearFocus(force = true) }
            below.clearFocus(force = true)
        }
    }
    val density = LocalDensity.current
    if (!transition.isIdleClosed) {
        Dialog(
            { if (visible && dismissOnBack) onDismissRequest() },
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            val view = LocalView.current
            val window = (view.parent as? DialogWindowProvider)?.window
            SideEffect {
                window?.setDimAmount(0f)
                window?.setWindowAnimations(0)
                if (window != null) WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = behindStatusBar.luminance() > 0.18f
            }
            val focus = LocalFocusManager.current
            DisposableEffect(focus) {
                own.focus = focus
                openWindows += own
                onDispose { openWindows -= own }
            }
            CompositionLocalProvider(LocalDensity provides density) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(modifier)
                        .then(if (paneTitle == null) Modifier else Modifier.semantics { this.paneTitle = paneTitle }),
                ) {
                    content(transition)
                }
            }
        }
    }
}

/** The overlay windows on screen, each with the focus of its own content. Main thread only, like all of composition. */
private val openWindows = mutableListOf<OpenWindow>()

private class OpenWindow {
    var focus: FocusManager? = null
}

/**
 * `imePadding()` for an overlay's panel, for its own window's keyboard only.
 *
 * A new window is told the height of the keyboard that is still up for the field *underneath*. Plain `imePadding()`
 * follows it: the sheet opens lifted by a keyboard that is not its own, then falls as that one slides away. So the
 * keyboard counts only once a field in here has taken focus, or once the old keyboard is gone and the overlay has
 * arrived ([WeaveOverlayTransition.isIdle] is true). A field in here that takes focus while the old keyboard is still
 * up lifts the sheet smoothly.
 *
 * @param transition the window's own transition, to know when it has arrived.
 */
@Composable
public fun Modifier.weaveOverlayImePadding(transition: WeaveOverlayTransition): Modifier {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val lift = Weave.motion.gentle<Float>()
    val share = remember { Animatable(0f) }
    var typing by remember { mutableStateOf(false) }
    LaunchedEffect(ime) {
        snapshotFlow { typing || (transition.isIdle && ime.getBottom(density) == 0) }.first { it }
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

/**
 * The scrim and a panel of an overlay, entering and leaving together with [spec].
 *
 * Use it inside [WeaveOverlayWindow] for anything modal: the scrim dims the page and takes the taps that miss the
 * panel, so nothing behind an open overlay can be touched. A panel that is **not** modal (a small surface that sits
 * beside the page's own content, with [scrim] false) goes in the app's own layout — a `Box` the size of the page, with
 * [rememberWeaveOverlayTransition] — and never inside a window: a window takes every touch it covers, whatever it draws, so a scrim-less panel in a window would still hide
 * the page behind it from taps.
 *
 * @param transition the window's transition, which keeps the panel mounted until its exit has finished.
 * @param onScrimClick what a tap on the scrim does, usually the overlay's dismiss; null makes the scrim inert: it still
 *   swallows the tap, so nothing behind it is clicked and nothing closes.
 * @param alignment where the panel sits: `Alignment.BottomCenter` for a sheet, `Alignment.Center` for a dialog.
 * @param spec the window's motion pair, e.g. [Weave.motion]'s `modalSheet()` or `dialog()`.
 * @param modifier applied to the panel's wrapper.
 * @param scrim true draws the dimming scrim behind the panel and makes the overlay modal; false draws nothing behind
 *   the panel and leaves the page interactive (for a panel placed in the app's own layout).
 * @param scrimAlpha optional scrim opacity, read while drawing (a sheet drag dims it with the panel); null is 1.
 * @param panel the overlay's surface.
 */
@WeaveChanged("0.5.0", "Adds scrimAlpha so a dragged sheet can dim the scrim with its panel.")
@Composable
public fun WeaveScrimAndPanel(
    transition: WeaveOverlayTransition,
    onScrimClick: (() -> Unit)?,
    alignment: Alignment,
    spec: WeaveOverlayMotion,
    modifier: Modifier = Modifier,
    scrim: Boolean = true,
    scrimAlpha: (() -> Float)? = null,
    panel: @Composable () -> Unit,
) {
    val scrimColor = Weave.colors.scrim
    val dismiss by rememberUpdatedState(onScrimClick)
    AnimatedVisibility(transition.state, enter = EnterTransition.None, exit = ExitTransition.None, label = "weave-overlay") {
        // It fills its parent either way, so [alignment] works; without the scrim nothing here takes the touches.
        Box(Modifier.fillMaxSize(), contentAlignment = alignment) {
            if (scrim) {
                WeaveSurface(
                    Modifier
                        .fillMaxSize()
                        .animateEnterExit(enter = spec.scrimEnter, exit = spec.scrimExit)
                        .graphicsLayer { alpha = (scrimAlpha?.invoke() ?: 1f).coerceIn(0f, 1f) }
                        .pointerInput(Unit) { detectTapGestures { dismiss?.invoke() } },
                    ground = scrimColor,
                ) {}
            }
            // Without a scrim underneath, a tap on the panel's empty areas would reach the page behind it.
            val own = if (scrim) Modifier else Modifier.pointerInput(Unit) { detectTapGestures { } }
            Box(modifier.animateEnterExit(enter = spec.enter, exit = spec.exit).then(own)) { panel() }
        }
    }
}

/**
 * The last value an overlay was showing, kept until the overlay has finished closing: `rememberWhileOpen(visible,
 * item)` hands back the item while the sheet or popup slides away, so its title does not blank before it is gone.
 *
 * While [visible], it returns [value] exactly, null included. Once not visible it returns the last non-null value it
 * had while open, also when the two change in the same frame (`item != null` is the normal caller). Opening again
 * never shows the old value, not for one frame. It writes nothing while composing.
 *
 * @param visible whether the overlay is asked to show.
 * @param value the value to show; null while there is nothing to show yet.
 */
@Composable
public fun <T : Any> rememberWhileOpen(visible: Boolean, value: T?): T? {
    val held = remember { LastWhileOpen<T>() }
    SideEffect { if (visible && value != null) held.value = value }
    return if (visible) value else held.value
}

/** What an overlay last showed while it was open. */
@Stable
private class LastWhileOpen<T : Any> {
    var value: T? by mutableStateOf(null)
}
