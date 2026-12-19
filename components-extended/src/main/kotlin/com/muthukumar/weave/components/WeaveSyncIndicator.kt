package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive
import com.muthukumar.weave.weaveLiveRegion
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Where a sync stands: up to date, running, waiting for changes, offline or failed. */
public enum class WeaveSyncState {
    /** Everything is saved and the cloud has it. */
    Synced,

    /** A sync is running now; the refresh glyph turns. */
    Syncing,

    /** Local changes wait for the next sync. */
    Pending,

    /** The device is offline; nothing can sync until it reconnects. */
    Offline,

    /** The last sync failed. */
    Failed,
}

/** How much of a [WeaveSyncIndicator] to show: a pill chip, a quiet caption line, or just the icon. */
public enum class WeaveSyncStyle {
    /** A pill chip with an icon and the words. */
    Pill,

    /** A caption line with the words and no ground. */
    Inline,

    /** The icon alone, with the whole state in its description. */
    Icon,
}

/**
 * The state of a sync: a pill, a caption line, or an icon alone. The words always carry the state; colour and the
 * icon only back them up. Use it in a bar or a dashboard header; use [WeaveConnectionRow] for an integration that
 * can be connected or disconnected.
 *
 * A [WeaveSyncState.Synced] indicator with [lastSynced] reads "Synced · 5m ago" and updates once a minute while it
 * is on screen; with no [lastSynced] it reads just "Synced". A time ahead of the clock (a phone whose clock is
 * wrong) reads "Just now" rather than a time in the future. [WeaveSyncState.Syncing] reads "Syncing…" with a
 * turning refresh glyph, still under reduce motion. [WeaveSyncState.Pending] reads "3 pending" with the count
 * grouped in the current locale, or "Pending" when [pendingCount] is zero or less. [WeaveSyncState.Offline] reads
 * "Offline" with a cloud-off glyph. [WeaveSyncState.Failed] reads "Sync failed", or "Sync failed · Retry" in
 * `dangerText` when [onRetry] is given: the whole pill is then a real Retry button with a 48dp target, and a tap
 * calls [onRetry] once until [state] changes. Without [onRetry] the pill takes no tap and has no button role.
 *
 * In [WeaveSyncStyle.Inline] the words keep the tone's ink because there is no ground or icon to carry it; Synced
 * and Offline stay quiet in `textSecondary`. The words and icon cross-fade with the theme's motion and the pill's
 * width moves with them; a fast Syncing that starts and ends again never leaves a gap. Offline and Failed are
 * polite live regions, announced once when they begin; the minute tick, Syncing and Synced are silent. In
 * [WeaveSyncStyle.Icon] the description carries the whole state ("Sync failed, tap to retry" only when [onRetry]
 * is given). Right-to-left mirrors the order; the turning glyph always turns clockwise.
 *
 * @param state the sync state to show.
 * @param modifier applied to the outermost element.
 * @param lastSynced when the last sync finished; with [WeaveSyncState.Synced] it adds the relative time, null
 *   shows just "Synced", and other states ignore it.
 * @param pendingCount how many changes wait with [WeaveSyncState.Pending]; zero or less shows "Pending" without
 *   a count.
 * @param onRetry called when Retry is tapped with [WeaveSyncState.Failed]; null shows no Retry and no button role.
 * @param style the pill, the quiet caption line or the icon alone.
 */
@WeaveComponent(
    WeaveCategory.Feedback,
    since = "0.2.0",
    keywords = ["sync", "offline", "pending", "last synced", "retry", "cloud", "status"],
)
@Composable
public fun WeaveSyncIndicator(
    state: WeaveSyncState,
    modifier: Modifier = Modifier,
    lastSynced: Instant? = null,
    pendingCount: Int = 0,
    onRetry: (() -> Unit)? = null,
    style: WeaveSyncStyle = WeaveSyncStyle.Pill,
) {
    val syncedAt = lastSynced.takeIf { state == WeaveSyncState.Synced }
    val relative = if (syncedAt != null) rememberRelativeTime(syncedAt) else null
    val retry = state == WeaveSyncState.Failed && onRetry != null
    val pendingText = if (pendingCount > 0) "${WeaveFormat.number(pendingCount.toDouble())} pending" else "Pending"
    val text = when (state) {
        WeaveSyncState.Synced -> if (relative != null) "Synced · $relative" else "Synced"
        WeaveSyncState.Syncing -> "Syncing…"
        WeaveSyncState.Pending -> pendingText
        WeaveSyncState.Offline -> "Offline"
        WeaveSyncState.Failed -> if (retry) "Sync failed · Retry" else "Sync failed"
    }
    val spoken = when (state) {
        WeaveSyncState.Synced -> if (relative != null) "Synced, $relative" else "Synced"
        WeaveSyncState.Syncing -> "Syncing"
        WeaveSyncState.Pending -> pendingText
        WeaveSyncState.Offline -> "Offline"
        WeaveSyncState.Failed -> if (retry) "Sync failed, tap to retry" else "Sync failed"
    }
    val tone = when (state) {
        WeaveSyncState.Synced, WeaveSyncState.Offline -> WeaveTone.Neutral
        WeaveSyncState.Syncing, WeaveSyncState.Pending -> WeaveTone.Info
        WeaveSyncState.Failed -> WeaveTone.Danger
    }
    val icon = when (state) {
        WeaveSyncState.Synced -> Weave.icons.cloud
        WeaveSyncState.Syncing -> Weave.icons.refresh
        WeaveSyncState.Pending -> Weave.icons.pending
        WeaveSyncState.Offline -> Weave.icons.cloudOff
        WeaveSyncState.Failed -> Weave.icons.error
    }
    val look = SyncLook(state, icon, text, spoken, tone, retry, announce = state == WeaveSyncState.Offline || state == WeaveSyncState.Failed)
    // A new failure can be retried again; the same failure calls back once however often its button is tapped.
    val latch = remember(state) { RetryLatch() }
    val retryNow by rememberUpdatedState(onRetry)
    val onRetryOnce: () -> Unit = {
        if (!latch.spent) {
            latch.spent = true
            retryNow?.invoke()
        }
    }
    val action = if (retry) WeaveAction.Click(onRetryOnce) else null
    val source = remember { MutableInteractionSource() }
    when (style) {
        WeaveSyncStyle.Pill -> SyncPill(look, modifier, action, source)
        WeaveSyncStyle.Inline -> SyncInline(look, modifier, action, source)
        WeaveSyncStyle.Icon -> SyncIcon(look, modifier, action, source)
    }
}

/** The visible content of one state, kept whole while its look crosses over to the next. */
private data class SyncLook(
    val state: WeaveSyncState,
    val icon: ImageVector,
    val text: String,
    val spoken: String,
    val tone: WeaveTone,
    val retry: Boolean,
    val announce: Boolean,
)

/** Set once for one Failed state; a later state is a new latch. */
private class RetryLatch {
    var spent by mutableStateOf(false)
}

@Composable
private fun SyncPill(
    look: SyncLook,
    modifier: Modifier,
    action: WeaveAction?,
    source: MutableInteractionSource,
) {
    val motion = Weave.motion
    val interaction = remember(source, action) {
        if (action != null) WeaveInteraction(source, WeaveIndication.PressScale) else null
    }
    val c = Weave.colors
    val ground = look.tone.colors().ground
    val root = modifier
        .heightIn(min = Weave.size.touchMin)
        .then(if (action != null) Modifier.weaveInteractive(action, source) else Modifier)
        .semantics(mergeDescendants = true) {}
        .then(if (look.announce) Modifier.weaveLiveRegion() else Modifier)
    Box(root, contentAlignment = Alignment.CenterStart) {
        WeaveSurface(
            Modifier.heightIn(min = Weave.space.space8),
            shape = Weave.shapes.pill,
            ground = ground,
            contentColor = c.text,
            contentAlignment = Alignment.Center,
            interaction = interaction,
        ) {
            AnimatedContent(
                targetState = look,
                transitionSpec = { motion.crossDissolve().using(SizeTransform(clip = false) { _, _ -> motion.gentle() }) },
                contentAlignment = Alignment.Center,
                label = "weave-sync-pill",
            ) { shown ->
                val tint = shown.tone.colors().content
                Row(
                    Modifier.saidOnlyWhen(shown == look).padding(horizontal = Weave.space.space3),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
                ) {
                    SyncGlyph(shown.icon, spinning = shown.state == WeaveSyncState.Syncing && look.state == WeaveSyncState.Syncing, tint = tint)
                    WeaveText(
                        shown.text,
                        style = Weave.type.caption,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncInline(
    look: SyncLook,
    modifier: Modifier,
    action: WeaveAction?,
    source: MutableInteractionSource,
) {
    val motion = Weave.motion
    val interaction = remember(source, action) {
        if (action != null) WeaveInteraction(source, WeaveIndication.TonalRipple) else null
    }
    val c = Weave.colors
    val content = look.tone.colors().content
    val root = modifier
        .then(if (action != null) Modifier.weaveInteractive(action, source) else Modifier)
        .semantics(mergeDescendants = true) {}
        .then(if (look.announce) Modifier.weaveLiveRegion() else Modifier)
        .animateContentSize(motion.gentle())
        .then(if (action != null) Modifier.heightIn(min = Weave.size.touchMin) else Modifier)
    Box(root, contentAlignment = Alignment.CenterStart) {
        WeaveSurface(
            modifier = Modifier.then(if (action != null) Modifier.heightIn(min = Weave.size.touchMin) else Modifier),
            shape = Weave.shapes.pill,
            ground = Color.Transparent,
            contentColor = content,
            contentAlignment = Alignment.CenterStart,
            interaction = interaction,
        ) {
            AnimatedContent(
                targetState = look,
                transitionSpec = { motion.crossDissolve().using(SizeTransform(clip = false) { _, _ -> motion.gentle() }) },
                contentAlignment = Alignment.CenterStart,
                label = "weave-sync-inline",
            ) { shown ->
                WeaveText(
                    shown.text,
                    Modifier.saidOnlyWhen(shown == look),
                    style = Weave.type.caption,
                    // Inline has no pill ground and no icon: the words alone carry the tone (quiet neutral at rest).
                    color = shown.tone.colors().content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SyncIcon(
    look: SyncLook,
    modifier: Modifier,
    action: WeaveAction?,
    source: MutableInteractionSource,
) {
    val motion = Weave.motion
    val interaction = remember(source, action) {
        if (action != null) WeaveInteraction(source, WeaveIndication.NoRipple) else null
    }
    val root = modifier
        .then(if (action != null) Modifier.weaveInteractive(action, source) else Modifier)
        .then(
            if (action != null) {
                Modifier.semantics { contentDescription = look.spoken }
            } else {
                Modifier.semantics {
                    contentDescription = look.spoken
                    role = Role.Image
                }
            },
        )
        .then(if (look.announce) Modifier.weaveLiveRegion() else Modifier)
        .animateContentSize(motion.gentle())
        .then(if (action != null) Modifier.size(Weave.size.touchMin) else Modifier.size(Weave.size.iconMd))
    Box(root, contentAlignment = Alignment.Center) {
        if (action != null) {
            WeaveSurface(
                Modifier.size(Weave.size.touchMin),
                shape = Weave.shapes.round,
                ground = Color.Transparent,
                contentColor = look.tone.colors().content,
                contentAlignment = Alignment.Center,
                interaction = interaction,
            ) {
                IconCrossfade(look, Modifier.size(Weave.size.iconMd))
            }
        } else {
            IconCrossfade(look, Modifier.size(Weave.size.iconMd))
        }
    }
}

@Composable
private fun IconCrossfade(look: SyncLook, modifier: Modifier) {
    val motion = Weave.motion
    AnimatedContent(
        targetState = look,
        modifier = modifier,
        transitionSpec = { motion.crossDissolve().using(SizeTransform(clip = false) { _, _ -> motion.gentle() }) },
        contentAlignment = Alignment.Center,
        label = "weave-sync-icon",
    ) { shown ->
        SyncGlyph(
            shown.icon,
            spinning = shown.state == WeaveSyncState.Syncing && look.state == WeaveSyncState.Syncing,
            tint = shown.tone.colors().content,
            size = Weave.size.iconMd,
        )
    }
}

/** The icon of one look; the refresh glyph turns only while its state is live and reduce motion is off. */
@Composable
private fun SyncGlyph(
    icon: ImageVector,
    spinning: Boolean,
    tint: Color,
    size: Dp = Weave.size.iconSm,
) {
    val turn = if (spinning && !Weave.motion.reduced) {
        rememberInfiniteTransition(label = "weave-sync-turn")
            .animateFloat(0f, 1f, Weave.motion.spin(), label = "weave-sync-turn-value")
    } else {
        null
    }
    WeaveIcon(
        icon,
        contentDescription = null,
        modifier = if (turn == null) Modifier else Modifier.graphicsLayer { rotationZ = turn.value * 360f },
        tint = tint,
        size = size,
    )
}

/** Words that are fading out in a cross-fade are still drawn, but a screen reader hears only the new ones. */
internal fun Modifier.saidOnlyWhen(current: Boolean): Modifier = if (current) this else clearAndSetSemantics {}


/**
 * The shared size progress of an optional slot: 1 while it is present, 0 once it has gone, travelling on the
 * theme's gentle spring (snap under reduce motion). Start present so nothing animates when the component appears.
 */
@Composable
internal fun rememberRevealOpen(present: Boolean, label: String): State<Float> {
    val motion = Weave.motion
    return animateFloatAsState(if (present) 1f else 0f, motion.gentle(), label = label)
}

/**
 * Shows [value] with motion, keeping the last value drawn while its place collapses. [WeaveVisible] opens only
 * vertically; inside a row a leading icon or trailing control must give back its width too, gap included in its
 * content, or the words beside it jump the last frame of the change. The size follows the gentle spring via [open]
 * and the ink fades with the enter spring; both snap/fade down under reduce motion. The intrinsic width is always the
 * full one, so a parent that chooses its layout by it doesn't change its mind halfway.
 */
@Composable
internal fun <T : Any> RevealSlot(
    value: T?,
    open: State<Float>,
    modifier: Modifier = Modifier,
    horizontal: Boolean = true,
    vertical: Boolean = false,
    content: @Composable (T) -> Unit,
) {
    val last = remember { RevealLast<T>() }
    if (value != null) last.value = value
    val motion = Weave.motion
    val fade = animateFloatAsState(if (value != null) 1f else 0f, motion.enter(), label = "weave-reveal-fade")
    val gone by remember { derivedStateOf { open.value <= 0f && fade.value <= 0f } }
    val shown = last.value
    if (shown == null || (value == null && gone)) return
    Box(
        modifier
            .clipToBounds()
            .then(RevealSize(open, fade, horizontal, vertical)),
    ) { content(shown) }
}

private class RevealSize(
    private val open: State<Float>,
    private val fade: State<Float>,
    private val horizontal: Boolean,
    private val vertical: Boolean,
) : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(if (horizontal) part(placeable.width) else placeable.width, if (vertical) part(placeable.height) else placeable.height) {
            placeable.placeRelativeWithLayer(0, 0) { alpha = fade.value.coerceIn(0f, 1f) }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int = measurable.minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int = measurable.maxIntrinsicWidth(height)

    private fun part(whole: Int): Int = (whole * open.value).roundToInt().coerceAtLeast(0)
}

private class RevealLast<T : Any> {
    var value: T? = null
}



/**
 * The clock [rememberRelativeTime] reads; null uses the device clock, the same source as [WeaveFormat] and the
 * date header. Tests pin it so a relative time never depends on the day or minute a picture is recorded.
 */
internal val LocalWeaveNow = staticCompositionLocalOf<(() -> Instant)?> { null }

@Composable
internal fun rememberRelativeTime(instant: Instant): String {
    val localClock = LocalWeaveNow.current
    val clock by rememberUpdatedState(localClock)
    val zone = remember { ZoneId.systemDefault() }
    var now by remember(instant) { mutableStateOf(nowFrom(localClock)) }
    // Off screen nothing ticks, and [delay] stands still while the phone sleeps: coming back reads the clock again.
    var started by remember { mutableStateOf(true) }
    LifecycleStartEffect(Unit) {
        started = true
        onStopOrDispose { started = false }
    }
    LaunchedEffect(instant, started) {
        while (started) {
            now = nowFrom(clock)
            delay(millisUntilRelativeChange(instant, now, zone))
        }
    }
    return relativeTimeText(instant, now, zone)
}

/** The relative time, with a moment ahead of the clock read as "Just now" rather than in the future. */
internal fun relativeTimeText(instant: Instant, now: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
    val clamped = if (instant.isAfter(now)) now else instant
    return WeaveFormat.relativeTime(clamped, now, zone)
}

private fun nowFrom(clock: (() -> Instant)?): Instant = clock?.invoke() ?: Instant.now()

/**
 * How long until [relativeTimeText] can say something different for [instant] at [now]: the next whole minute,
 * hour or day, or the next local midnight once the date is shown. At least one millisecond, so the loop always
 * makes progress.
 */
private fun millisUntilRelativeChange(instant: Instant, now: Instant, zone: ZoneId): Long {
    if (instant.isAfter(now)) {
        return Duration.between(now, instant.plusSeconds(SECONDS_PER_MINUTE)).toMillis().coerceAtLeast(1L)
    }
    val elapsed = Duration.between(instant, now)
    val seconds = elapsed.seconds.coerceAtLeast(0L)
    val subMillis = elapsed.nano / NANOS_PER_MILLI
    return when {
        seconds < SECONDS_PER_MINUTE ->
            (MILLIS_PER_MINUTE - (seconds * MILLIS_PER_SECOND + subMillis)).coerceAtLeast(1L)
        seconds < SECONDS_PER_HOUR -> {
            val inMinute = (seconds % SECONDS_PER_MINUTE) * MILLIS_PER_SECOND + subMillis
            (MILLIS_PER_MINUTE - inMinute).coerceAtLeast(1L)
        }
        seconds < SECONDS_PER_DAY -> {
            val inHour = (seconds % SECONDS_PER_HOUR) * MILLIS_PER_SECOND + subMillis
            (MILLIS_PER_HOUR - inHour).coerceAtLeast(1L)
        }
        else -> millisUntilNextMidnight(now, zone)
    }
}

private fun millisUntilNextMidnight(now: Instant, zone: ZoneId): Long {
    val today = now.atZone(zone).toLocalDate()
    val next = today.plusDays(1).atStartOfDay(zone).toInstant()
    return Duration.between(now, next).toMillis().coerceAtLeast(1L)
}

private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L
private const val SECONDS_PER_DAY = 86_400L
private const val NANOS_PER_MILLI = 1_000_000
private const val MILLIS_PER_SECOND = 1_000L
private const val MILLIS_PER_MINUTE = SECONDS_PER_MINUTE * MILLIS_PER_SECOND
private const val MILLIS_PER_HOUR = SECONDS_PER_HOUR * MILLIS_PER_SECOND


@Preview
@Composable
private fun WeaveSyncIndicatorPreview() {
    WeavePreview { WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = Instant.now().minusSeconds(300)) }
}

@Preview
@Composable
private fun WeaveSyncIndicatorStatesPreview() {
    WeavePreview {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveSyncIndicator(WeaveSyncState.Syncing)
            WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 3)
            WeaveSyncIndicator(WeaveSyncState.Offline)
            WeaveSyncIndicator(WeaveSyncState.Failed, onRetry = {})
        }
    }
}
