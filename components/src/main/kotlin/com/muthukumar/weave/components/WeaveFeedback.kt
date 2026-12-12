package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveItemShape
import com.muthukumar.weave.weaveTrackColor
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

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
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.accent,
) {
    val shown = remember { Animatable(0f) }
    val motion = Weave.motion
    LaunchedEffect(progress) { shown.animateTo(progress.coerceIn(0f, 1f), motion.gentle()) }
    val track = weaveTrackColor()
    WeaveSurface(
        modifier
            .fillMaxWidth()
            .height(Weave.space.space1)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f) },
        shape = Weave.shapes.pill,
        ground = track,
    ) {
        Spacer(Modifier.fillMaxSize().drawBehind { drawRect(color, size = size.copy(width = size.width * shown.value)) })
    }
}

@Preview
@Composable
private fun WeaveProgressBarPreview() {
    WeavePreview { WeaveProgressBar(0.6f) }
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
    val clock = rememberInfiniteTransition(label = "weave-spinner")
        .animateFloat(0f, 1f, Weave.motion.spin(), label = "weave-spinner-turn")
    val track = color.copy(alpha = color.alpha * 0.18f)
    Canvas(modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        val turn = clock.value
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

/** How far the shimmer's highlight moves from the skeleton fill toward the text colour; a dark fill needs more to show it. */
private const val SKELETON_HIGHLIGHT = 0.09f
private const val SKELETON_HIGHLIGHT_DARK = 0.16f

/** The sweep's width in placeholders, and the part of it at full highlight (the rest is soft edges). */
private const val SWEEP_WIDTH = 1.2f
private const val SWEEP_EDGE = 0.35f

/** From one highlight to the next, in placeholders: the next one enters as the last one leaves, with no empty pause. */
private const val SWEEP_PERIOD = 1.6f

/**
 * A loading placeholder that keeps the final layout: [content] is laid out underneath and covered by a
 * shimmering block while [loading]; when loading ends the block fades away to reveal it. Inside a [WeaveGroup] the
 * block is square and the group rounds its corners, so it fills the row to its edges.
 *
 * @param loading true covers the content with the shimmer.
 * @param modifier applied to the box.
 * @param shape the placeholder's corners, from `Weave.shapes`.
 * @param content the real content (render it with placeholder data while loading).
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveSkeleton(
    loading: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = weaveItemShape(),
    content: @Composable () -> Unit,
) {
    val cover = animateFloatAsState(if (loading) 1f else 0f, Weave.motion.enter(), label = "weave-skeleton-cover")
    val covered by remember { derivedStateOf { cover.value > 0f } }
    Box(modifier) {
        // Not drawn at all under a full cover: nothing of it can show at the cover's smoothed corners.
        Box(Modifier.drawWithContent { if (cover.value < 1f) drawContent() }, propagateMinConstraints = true) { content() }
        // The shimmer only exists, and only costs frames, while there is something to cover.
        if (covered) SkeletonCover(shape, Modifier.matchParentSize().graphicsLayer { alpha = cover.value })
    }
}

/**
 * The theme's skeleton fill (validated against background and surface) with broad highlights sweeping across, one after
 * the other; a plain fill under reduced motion.
 */
@Composable
private fun SkeletonCover(shape: Shape, modifier: Modifier) {
    val base = Weave.colors.skeleton
    if (Weave.motion.reduced) {
        WeaveSurface(modifier, shape = shape, ground = base) {}
        return
    }
    val highlight = lerp(base, Weave.colors.text, if (Weave.mode.isDark) SKELETON_HIGHLIGHT_DARK else SKELETON_HIGHLIGHT)
    val sweep = rememberInfiniteTransition(label = "weave-skeleton")
        .animateFloat(0f, 1f, Weave.motion.shimmer(), label = "weave-skeleton-sweep")
    WeaveSurface(modifier, shape = shape, ground = base, propagateMinConstraints = true) {
        Spacer(
            Modifier.drawWithCache {
                val period = size.width * SWEEP_PERIOD
                val band = SWEEP_WIDTH / SWEEP_PERIOD // the highlight's part of one period
                val brush = Brush.horizontalGradient(
                    0f to base, SWEEP_EDGE * band to highlight, (1f - SWEEP_EDGE) * band to highlight, band to base, 1f to base,
                    startX = 0f, endX = period, tileMode = TileMode.Repeated,
                )
                val area = size.copy(width = size.width + period)
                // One period to the right per turn, so the end of a turn looks exactly like its start.
                onDrawBehind { translate(left = -period * (1f - sweep.value)) { drawRect(brush, size = area) } }
            },
        )
    }
}

@Preview
@Composable
private fun WeaveSkeletonPreview() {
    WeavePreview { WeaveSkeleton(loading = true) { WeaveText("Loading title") } }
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

/** A tone's two colours: the tinted [ground] and the [content] (text, icon) drawn on it. */
@Immutable
public data class WeaveToneColors(val ground: Color, val content: Color)

/** This tone's ground and content colours in the current theme (banners, badges, status rows). */
@Composable
@ReadOnlyComposable
public fun WeaveTone.colors(): WeaveToneColors {
    val c = Weave.colors
    return when (this) {
        WeaveTone.Neutral -> WeaveToneColors(c.surfaceRaised, c.textSecondary)
        WeaveTone.Accent -> WeaveToneColors(c.accentSubtle, c.accentText)
        WeaveTone.Info -> WeaveToneColors(c.infoSubtle, c.info)
        WeaveTone.Success -> WeaveToneColors(c.successSubtle, c.success)
        WeaveTone.Warning -> WeaveToneColors(c.warningSubtle, c.warning)
        WeaveTone.Danger -> WeaveToneColors(c.dangerSubtle, c.danger)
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
    tone: WeaveTone = WeaveTone.Info,
    title: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val (ground, ink) = tone.colors()
    WeaveSurface(modifier.fillMaxWidth(), shape = Weave.shapes.container, ground = ground) {
        Row(
            Modifier.fillMaxWidth().padding(Weave.space.space3),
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
        var mine: Shown? = null
        return try {
            withTimeoutOrNull(if (actionLabel == null) SNACK_MS else SNACK_ACTION_MS) {
                suspendCancellableCoroutine { cont -> current = Shown(message, actionLabel, cont).also { mine = it } }
            } ?: WeaveSnackbarResult.Dismissed
        } finally {
            // A replaced message ends after its successor is already showing: clear only our own.
            if (current === mine) current = null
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
    WeaveSurface(
        modifier.widthIn(max = Weave.space.space18 * 7).heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.control,
        ground = Weave.colors.text,
        contentColor = Weave.colors.background,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(start = Weave.space.space4, end = Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
            WeaveText(message, Modifier.weight(1f, fill = false).padding(end = Weave.space.space3), style = Weave.type.callout)
            WeaveVisible(actionLabel) { label ->
                WeaveSurface(
                    WeaveAction.Click(onAction),
                    WeaveIndication.TonalRipple,
                    Modifier.heightIn(min = Weave.size.touchMin),
                    shape = Weave.shapes.control,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(label, Modifier.padding(horizontal = Weave.space.space3), style = Weave.type.label)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSnackbarPreview() {
    WeavePreview { WeaveSnackbar("Task deleted", actionLabel = "Undo") }
}
