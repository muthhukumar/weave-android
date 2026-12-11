package com.muthukumar.weave.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.gestures.detectTapGestures
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * A horizontal progress bar on a track. It fills from empty when it first appears, then follows
 * [progress] smoothly.
 *
 * @param progress 0 to 1.
 * @param modifier applied to the bar; it fills the width it is given.
 * @param color the fill colour.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveProgressBar(
    @WeaveAnimated progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.accent,
) {
    val shown = remember { Animatable(0f) }
    val motion = Weave.motion
    LaunchedEffect(progress) { shown.animateTo(progress.coerceIn(0f, 1f), motion.gentle()) }
    val track = Weave.colors.surfaceRaised
    Box(
        modifier
            .fillMaxWidth()
            .height(Weave.space.space1)
            .clip(Weave.shapes.pill)
            .background(track)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f) }
            .drawBehind { drawRect(color, size = size.copy(width = size.width * shown.value)) },
    )
}

@Preview
@Composable
private fun WeaveProgressBarPreview() {
    WeavePreview { WeaveProgressBar(0.6f) }
}

/**
 * A progress ring with the percentage inside. The ring fills from empty when it first appears; the number
 * rolls when it changes.
 *
 * @param progress 0 to 1.
 * @param modifier applied to the ring.
 * @param size the ring's diameter.
 * @param color the fill colour.
 * @param showNumber false hides the percentage (small rings in rows).
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveProgressRing(
    @WeaveAnimated progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = Weave.space.space14,
    color: Color = Weave.colors.accent,
    showNumber: Boolean = true,
) {
    val p = progress.coerceIn(0f, 1f)
    val shown = remember { Animatable(0f) }
    val motion = Weave.motion
    LaunchedEffect(p) { shown.animateTo(p, motion.gentle()) }
    val track = Weave.colors.surfaceRaised
    val percent = (p * 100).roundToInt()
    Box(
        modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo(p, 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.minDimension / 10f
            val inset = stroke / 2
            val arcSize = this.size.copy(width = this.size.width - stroke, height = this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(color, -90f, 360f * shown.value, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        WeaveVisible(percent.takeIf { showNumber }) { value ->
            RollingNumber("$value%", style = Weave.type.caption, color = Weave.colors.text)
        }
    }
}

@Preview
@Composable
private fun WeaveProgressRingPreview() {
    WeavePreview { WeaveProgressRing(0.42f) }
}

/**
 * An indeterminate spinner for work of unknown length: an arc that turns while its tail chases its
 * head, growing and shrinking each turn. Prefer [WeaveSkeleton] for content that is loading into a
 * known layout. Holds still under reduce motion.
 *
 * @param modifier applied to the spinner.
 * @param color the arc colour.
 * @param size the diameter, an icon size.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveSpinner(
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.accent,
    size: Dp = Weave.size.iconMd,
) {
    val turn by rememberInfiniteTransition(label = "weave-spinner")
        .animateFloat(0f, 1f, Weave.motion.spin(), label = "weave-spinner-turn")
    val track = color.copy(alpha = color.alpha * 0.18f)
    Canvas(modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        val stroke = this.size.minDimension / 9f
        val inset = stroke / 2
        val arc = this.size.copy(width = this.size.width - stroke, height = this.size.height - stroke)
        // The head runs ahead in the first half of the loop and the tail catches up in the second, so the arc
        // stretches then shrinks. The base turns 450° per loop: with the tail's 270°, every loop ends where
        // the next begins, so the wrap never jumps.
        val head = ARC * ease((turn * 2f).coerceAtMost(1f))
        val tail = ARC * ease((turn * 2f - 1f).coerceAtLeast(0f))
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
        drawArc(color, turn * 450f + tail - 90f, head - tail + MIN_ARC, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

/** How far the spinner's head runs ahead of its tail, and the shortest the arc gets (degrees). */
private const val ARC = 270f
private const val MIN_ARC = 14f

/** Smooth in-out over 0..1, for the spinner's head and tail. */
private fun ease(t: Float): Float = t * t * (3f - 2f * t)

@Preview
@Composable
private fun WeaveSpinnerPreview() {
    WeavePreview { WeaveSpinner() }
}

/**
 * A loading placeholder that keeps the final layout: [content] is laid out underneath and covered by a
 * shimmering block while [loading]; when loading ends the block fades away to reveal it.
 *
 * @param loading true covers the content with the shimmer.
 * @param modifier applied to the box.
 * @param shape the placeholder's corners, from `Weave.shapes`.
 * @param content the real content (render it with placeholder data while loading).
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveSkeleton(
    @WeaveAnimated loading: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = Weave.shapes.control,
    content: @Composable () -> Unit,
) {
    val motion = Weave.motion
    // Tints of the text colour: visible on any ground, in every mode.
    val base = Weave.colors.text.copy(alpha = 0.09f)
    val highlight = Weave.colors.text.copy(alpha = 0.17f)
    val sweep by rememberInfiniteTransition(label = "weave-skeleton")
        .animateFloat(0f, 1f, motion.shimmer(), label = "weave-skeleton-sweep")
    Box(modifier) {
        content()
        AnimatedVisibility(
            visible = loading,
            modifier = Modifier.matchParentSize(),
            enter = motion.fadeThrough().targetContentEnter,
            exit = motion.fadeThrough().initialContentExit,
            label = "weave-skeleton-cover",
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(Weave.colors.surface)
                    .drawBehind {
                        drawRect(base)
                        val x = size.width * (sweep * 3f - 1f)
                        drawRect(Brush.linearGradient(listOf(base, highlight, base), Offset(x - size.width, 0f), Offset(x, 0f)))
                    },
            )
        }
    }
}

@Preview
@Composable
private fun WeaveSkeletonPreview() {
    WeavePreview { WeaveSkeleton(loading = true) { WeaveText("Loading title") } }
}

/**
 * The "working on it" indicator for an assistant: three dots in the brand colour hop one after another
 * (each rises, swells and brightens, then settles) and a verb that changes every few seconds
 * ("Thinking", "Reading", …) with a short vertical slide.
 *
 * @param modifier applied to the row.
 * @param verbs the words to cycle through; one word stays put.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveThinking(
    modifier: Modifier = Modifier,
    verbs: List<String> = listOf("Thinking"),
) {
    val motion = Weave.motion
    // One linear clock per cycle; each dot takes its hop at its own moment within it.
    val phase by rememberInfiniteTransition(label = "weave-thinking")
        .animateFloat(0f, 1f, motion.spin(), label = "weave-thinking-phase")
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(verbs) {
        index = 0
        while (verbs.size > 1) {
            delay(VERB_HOLD_MS)
            index = (index + 1) % verbs.size
        }
    }
    val dot = Weave.colors.brand
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        Canvas(Modifier.size(Weave.space.space8, Weave.space.space4)) {
            val r = size.width / 11f
            val gap = (size.width - 6 * r) / 2f
            for (i in 0 until 3) {
                val hop = hop(phase - i * 0.16f)
                val x = r + i * (2 * r + gap)
                val y = size.height - r - hop * (size.height - 2 * r)
                drawCircle(dot.copy(alpha = 0.45f + 0.55f * hop), r * (1f + 0.25f * hop), Offset(x, y))
            }
        }
        AnimatedContent(verbs.getOrElse(index) { "" }, transitionSpec = { motion.sharedAxis(WeaveAxis.Y) }, label = "weave-thinking-verb") { verb ->
            WeaveText(verb, style = Weave.type.callout, color = Weave.colors.brand)
        }
    }
}

/**
 * A dot's hop at clock position [t]: rises and falls in the first half of the cycle (a smooth arc), rests
 * in the second, so the three dots take turns like a wave.
 */
private fun hop(t: Float): Float {
    val local = t.mod(1f)
    if (local >= 0.5f) return 0f
    return kotlin.math.sin(local * 2f * kotlin.math.PI.toFloat()).coerceAtLeast(0f)
}

/** How long each verb of [WeaveThinking] stays: a reading pause, not motion. */
private const val VERB_HOLD_MS = 2_400L

@Preview
@Composable
private fun WeaveThinkingPreview() {
    WeavePreview { WeaveThinking(verbs = listOf("Thinking", "Reading files")) }
}

/**
 * The message shown where a list or screen has nothing yet: an icon, a title, a line of help and an
 * optional action ("No tasks yet · Add a task").
 *
 * @param title what is empty, in a few words.
 * @param modifier applied to the column; it centres its content.
 * @param message one sentence on what to do next.
 * @param icon an icon from `Weave.icons`.
 * @param actionText the action button's label; shown with [onAction].
 * @param onAction called when the action is tapped.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(Weave.space.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
    ) {
        WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, tint = Weave.colors.textTertiary, size = Weave.size.iconLg) }
        WeaveText(title, style = Weave.type.title, textAlign = TextAlign.Center)
        WeaveVisible(message) { WeaveText(it, style = Weave.type.callout, color = Weave.colors.textSecondary, textAlign = TextAlign.Center) }
        val action = if (actionText != null && onAction != null) actionText to onAction else null
        WeaveVisible(action) { (text, click) -> WeaveButton(text, click, Modifier.padding(top = Weave.space.space2), kind = WeaveButtonKind.Tonal) }
    }
}

@Preview
@Composable
private fun WeaveEmptyStatePreview() {
    WeavePreview { WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check, actionText = "Add a task", onAction = {}) }
}

/** The tone of a [WeaveBanner] or [WeaveBadge]. */
public enum class WeaveTone { Neutral, Accent, Info, Success, Warning, Danger }

@Composable
internal fun toneColors(tone: WeaveTone): Pair<Color, Color> {
    val c = Weave.colors
    return when (tone) {
        WeaveTone.Neutral -> c.surfaceRaised to c.textSecondary
        WeaveTone.Accent -> c.accentSubtle to c.accentText
        WeaveTone.Info -> c.infoSubtle to c.info
        WeaveTone.Success -> c.successSubtle to c.success
        WeaveTone.Warning -> c.warningSubtle to c.warning
        WeaveTone.Danger -> c.dangerSubtle to c.danger
    }
}

/**
 * A short message across the top of a screen or section ("You're offline"). Tinted by [tone], with an
 * optional action and close button.
 *
 * @param message the message, one or two sentences.
 * @param modifier applied to the banner.
 * @param tone the colour of the message.
 * @param title an optional bold first line.
 * @param actionText an action label, shown with [onAction].
 * @param onAction called when the action is tapped.
 * @param onDismiss shows a close button when given.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveBanner(
    message: String,
    modifier: Modifier = Modifier,
    @WeaveAnimated tone: WeaveTone = WeaveTone.Info,
    title: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val (groundTarget, inkTarget) = toneColors(tone)
    val ground by snappyColor(groundTarget, "weave-banner-ground")
    val ink by snappyColor(inkTarget, "weave-banner-ink")
    Row(
        modifier.fillMaxWidth().clip(Weave.shapes.container).background(ground).padding(Weave.space.space3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
    ) {
        val icon = when (tone) {
            WeaveTone.Success -> Weave.icons.check
            WeaveTone.Warning, WeaveTone.Danger -> Weave.icons.warning
            else -> Weave.icons.info
        }
        WeaveIcon(icon, contentDescription = null, tint = ink)
        Column(Modifier.weight(1f)) {
            WeaveVisible(title) { WeaveText(it, style = Weave.type.bodyStrong) }
            WeaveText(message, style = Weave.type.callout)
        }
        val action = if (actionText != null && onAction != null) actionText to onAction else null
        WeaveVisible(action) { (text, click) -> WeaveButton(text, click, kind = WeaveButtonKind.Text) }
        WeaveVisible(onDismiss) { WeaveIconButton(Weave.icons.close, "Dismiss", it, ground = false, tint = Weave.colors.textSecondary) }
    }
}

@Preview
@Composable
private fun WeaveBannerPreview() {
    WeavePreview { WeaveBanner("You're offline. Changes sync when you reconnect.", tone = WeaveTone.Warning) }
}

/** What happened to a snackbar shown with [WeaveSnackbarHostState.show]. */
public enum class WeaveSnackbarResult { Dismissed, ActionPerformed }

/**
 * Shows one snackbar at a time in a [WeaveSnackbarHost]. Call [show] from a coroutine:
 * `if (state.show("Task deleted", "Undo") == WeaveSnackbarResult.ActionPerformed) restore()`.
 */
@Stable
public class WeaveSnackbarHostState {
    internal class Shown(val message: String, val actionLabel: String?, val continuation: CancellableContinuation<WeaveSnackbarResult>)

    internal var current: Shown? by mutableStateOf(null)
        private set

    /** Shows [message] (and an action) until it times out, is acted on, or the next one replaces it. */
    public suspend fun show(message: String, actionLabel: String? = null): WeaveSnackbarResult {
        current?.let { if (it.continuation.isActive) it.continuation.resume(WeaveSnackbarResult.Dismissed) }
        return try {
            withTimeoutOrNull(if (actionLabel == null) SNACK_MS else SNACK_ACTION_MS) {
                suspendCancellableCoroutine { cont -> current = Shown(message, actionLabel, cont) }
            } ?: WeaveSnackbarResult.Dismissed
        } finally {
            current = null
        }
    }

    internal fun act() {
        current?.let { if (it.continuation.isActive) it.continuation.resume(WeaveSnackbarResult.ActionPerformed) }
    }
}

/** How long snackbars stay (reading time, not motion). */
private const val SNACK_MS = 4_000L
private const val SNACK_ACTION_MS = 8_000L

/**
 * Where snackbars appear, usually at the bottom of a [WeaveScaffold]. Each slides up and out.
 *
 * @param state the host state; show snackbars with `state.show(…)`.
 * @param modifier applied to the host.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveSnackbarHost(state: WeaveSnackbarHostState, modifier: Modifier = Modifier) {
    val motion = Weave.motion
    AnimatedContent(state.current, modifier, transitionSpec = { motion.sharedAxis(WeaveAxis.Y) }, label = "weave-snackbar") { shown ->
        shown?.let {
            WeaveSnackbar(it.message, Modifier.padding(Weave.space.space4), actionLabel = it.actionLabel, onAction = { state.act() })
        }
    }
}

@Preview
@Composable
private fun WeaveSnackbarHostPreview() {
    WeavePreview { WeaveSnackbarHost(remember { WeaveSnackbarHostState() }) }
}

/**
 * The snackbar itself: a short message with an optional action ("Undo"). Usually shown through
 * [WeaveSnackbarHost]; use it directly only in custom hosts.
 *
 * @param message what just happened ("Task deleted").
 * @param modifier applied to the snackbar.
 * @param actionLabel an optional action, shown with [onAction].
 * @param onAction called when the action is tapped.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Row(
        modifier
            .widthIn(max = Weave.space.space18 * 7)
            .heightIn(min = Weave.size.touchMin)
            .clip(Weave.shapes.control)
            .background(Weave.colors.text)
            .padding(start = Weave.space.space4, end = Weave.space.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveText(message, Modifier.weight(1f, fill = false).padding(end = Weave.space.space3), style = Weave.type.callout, color = Weave.colors.background)
        WeaveVisible(actionLabel) { label ->
            Box(
                Modifier.heightIn(min = Weave.size.touchMin).weaveTap(onAction, Weave.shapes.control, ink = Weave.colors.background).padding(horizontal = Weave.space.space3),
                contentAlignment = Alignment.Center,
            ) {
                WeaveText(label, style = Weave.type.label, color = Weave.colors.background)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSnackbarPreview() {
    WeavePreview { WeaveSnackbar("Task deleted", actionLabel = "Undo") }
}

/**
 * A small label that appears above [content] on long-press and hides again after a moment. Use for
 * icon-only controls whose meaning is not obvious.
 *
 * @param text the label.
 * @param modifier applied to the anchor box.
 * @param content the control the tooltip explains.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveTooltip(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false) }
    val motion = Weave.motion
    val haptics = Weave.haptics
    LaunchedEffect(state.targetState) {
        if (state.targetState) {
            delay(TOOLTIP_MS)
            state.targetState = false
        }
    }
    // Watches the long-press before the content's own taps see it (an icon button's click would otherwise
    // take the gesture), and swallows the release once the tooltip shows so the button does not fire.
    Box(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val c = e.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                    }
                }
                if (released == null) {
                    haptics.pickUp()
                    state.targetState = true
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        e.changes.forEach { it.consume() }
                        if (e.changes.none { it.pressed }) break
                    }
                }
            }
        },
    ) {
        content()
        if (state.currentState || state.targetState) {
            Popup(popupPositionProvider = AboveAnchor, properties = PopupProperties(focusable = false)) {
                AnimatedVisibility(
                    state,
                    enter = scaleIn(motion.enter(), 0.8f, TransformOrigin(0.5f, 1f)) + fadeIn(motion.enter()),
                    exit = scaleOut(motion.enter(), 0.8f, TransformOrigin(0.5f, 1f)) + fadeOut(motion.enter()),
                    label = "weave-tooltip",
                ) {
                    Box(
                        Modifier
                            .padding(bottom = Weave.space.space1)
                            .clip(Weave.shapes.indicator)
                            .background(Weave.colors.text)
                            .padding(horizontal = Weave.space.space2, vertical = Weave.space.space1),
                    ) {
                        WeaveText(text, style = Weave.type.caption, color = Weave.colors.background)
                    }
                }
            }
        }
    }
}

/** How long a tooltip stays: reading time, not motion. */
private const val TOOLTIP_MS = 1_500L

/** Centred above the anchor, or below it when there is no room above. */
internal object AboveAnchor : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val above = anchorBounds.top - popupContentSize.height
        return IntOffset(x, if (above >= 0) above else anchorBounds.bottom)
    }
}

@Preview
@Composable
private fun WeaveTooltipPreview() {
    WeavePreview { WeaveTooltip("Pin to top") { WeaveIcon(Weave.icons.pin, "Pin") } }
}
