package com.muthukumar.weave.templates

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.constrainHeight
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveDurationStyle
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCountdownText
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveErrorState
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSuccessState
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveLiveRegion
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What a full-page status is showing. */
public enum class WeaveStatusKind {
    /** Something failed; the page offers a way forward. */
    Error,

    /** There is no connection; what is saved on the device stays readable. */
    Offline,

    /** The thing finished well. */
    Success,

    /** There is nothing here yet. */
    Empty,

    /** The service is down for maintenance. */
    Maintenance,

    /** The page or item does not exist. */
    NotFound,

    /** The person may not see this. */
    Forbidden,

    /** Too many requests were sent; the person waits until the screen allows a retry. */
    RateLimited,

    /** A limit for the month is used up. */
    QuotaReached,

    /** This version is no longer supported; the app must be updated. */
    UpdateRequired,
}

/** The words and choices one kind was shown with, kept while its page fades out after a kind change. */
private class StatusWords(
    val title: String,
    val message: String,
    val details: String?,
    val primaryText: String,
    val secondaryText: String?,
    val retryAt: Instant?,
    val hasPrimary: Boolean,
    val hasSecondary: Boolean,
    val usage: (@Composable () -> Unit)?,
)

/**
 * A full-page status: an optional top bar whose only job is going back, and one centred state —
 * [WeaveSuccessState] for [WeaveStatusKind.Success], [WeaveEmptyState] for [WeaveStatusKind.Empty] and
 * [WeaveErrorState] with the kind's icon for every other kind.
 *
 * The template puts finished parts together and adds no look of its own. The block is centred in the room
 * below the top bar; when it is taller than the window (landscape, 200 % text, long details) it scrolls from
 * the top and nothing is cut. Safe-drawing insets are taken once: the top bar pads the top when it is there,
 * and the content pads the sides and bottom (and the top when there is no bar).
 *
 * **Defaults.** A null [title], [message] or [primaryText] takes the kind's English default:
 *
 * | Kind | Default title | Default message | Default primary |
 * | --- | --- | --- | --- |
 * | Error | Something went wrong | Check your connection and try again. | Try again |
 * | Offline | You're offline | Showing what's saved on this device. | Try again |
 * | Success | Done | Everything went through successfully. | Continue |
 * | Empty | Nothing here yet | There's nothing to show yet. Check back later. | Try again |
 * | Maintenance | We'll be back soon | This is down for scheduled maintenance. Please try again later. | Try again |
 * | NotFound | Page not found | This page may have moved or been deleted. | Go back |
 * | Forbidden | You don't have access | You don't have permission to view this. Ask the owner for access. | Go back |
 * | RateLimited | Too many requests | Please wait a moment and try again. | Try again |
 * | QuotaReached | You've used this month's limit | You've reached your monthly limit. Upgrade to continue, or wait until next month. | See plans |
 * | UpdateRequired | Update required | This version is no longer supported. Update the app to continue. | Update now |
 *
 * A blank [title] takes the default, so the one heading is never empty. An empty [message] hides the
 * message line; a blank [primaryText] hides the primary button even when [onPrimary] is given.
 *
 * **Buttons.** A button exists only with its callback: the default primary text without [onPrimary] draws
 * nothing, and [secondaryText] without [onSecondary] — or the other way round — draws no secondary button.
 * Two quick taps on a button (or the back button) call it once while the system double-tap window runs;
 * after that window the button is ready again, even if the caller never answered or changed the kind.
 * Changing [kind] cross-fades with fadeThrough: the page that leaves keeps its own words, icon and
 * buttons for the fade, is hidden from a screen reader and cannot be tapped.
 *
 * **Details, usage and waiting.** [details] is the technical text of [WeaveErrorState] — its "Show details"
 * button, its own scrolling box and selectable text. [WeaveStatusKind.Success] and [WeaveStatusKind.Empty]
 * have no details part, so on those kinds [details] is ignored and shown nowhere. [usage] is a plain slot
 * shown below the state, above the buttons (the recipe fills it with a progress bar and a text on
 * [WeaveStatusKind.QuotaReached]); giving it — or giving [retryAt] — moves the buttons below it so the
 * order stays message, usage, countdown, primary, secondary. With [retryAt] the countdown from
 * [WeaveCountdownText] stands in the page and the primary button is disabled until that instant, then
 * usable on the spot without a new screen and without the button appearing or moving. The running
 * seconds are not announced; the end is announced once as "You can try again now". A [retryAt] already in
 * the past is usable at once and announces nothing.
 *
 * **Reading.** The state's title is the one heading. The top bar carries the same title but never shows or
 * says it (titleAlpha 0), so the title is on screen and read once. A kind change is announced politely
 * once — through [WeaveErrorState]'s title live region on the error kinds, and through a polite live
 * region on the success and empty states — and the screen adds no announcement of its own when it opens.
 * [onBack] null draws no top bar at all; system Back is never handled here.
 *
 * @param kind which status is showing; drives the state view, its icon and the defaults.
 * @param modifier applied to the screen.
 * @param title the heading; null or blank takes the kind's default.
 * @param message one sentence on what to do next; null takes the kind's default, empty hides the line.
 * @param details technical text for the error kinds, shown by [WeaveErrorState]'s details section; ignored
 *   on Success and Empty, which have no details part.
 * @param primaryText the primary button's label; null takes the kind's default, blank hides the button.
 * @param onPrimary called by the primary button; null draws no primary button. Disabled until [retryAt]
 *   while a countdown runs.
 * @param secondaryText the secondary button's label; shown only with [onSecondary].
 * @param onSecondary called by the secondary button; shown only with a non-blank [secondaryText].
 * @param onBack called by the top bar's back button; null draws no top bar at all.
 * @param retryAt the instant the primary may be used again; null shows no countdown and no waiting.
 * @param usage extra content below the state and above the buttons, usually a progress bar with a text;
 *   null shows none.
 */
@WeaveTemplate(
    WeaveTemplateKind.Status,
    since = "0.2.0",
    keywords = ["status screen", "error page", "offline", "empty state", "success page", "maintenance", "not found", "forbidden", "rate limited", "quota", "update required", "retry"],
)
@Composable
public fun WeaveStatusScreen(
    kind: WeaveStatusKind,
    modifier: Modifier = Modifier,
    title: String? = null,
    message: String? = null,
    details: String? = null,
    primaryText: String? = null,
    onPrimary: (() -> Unit)? = null,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    retryAt: Instant? = null,
    usage: (@Composable () -> Unit)? = null,
) {
    val motion = Weave.motion
    val space = Weave.space
    val scope = rememberCoroutineScope()
    val doubleTapTime = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val latestPrimary by rememberUpdatedState(onPrimary)
    val latestSecondary by rememberUpdatedState(onSecondary)
    val latestBack by rememberUpdatedState(onBack)
    var primaryLocked by remember { mutableStateOf(false) }
    var secondaryLocked by remember { mutableStateOf(false) }
    var backLocked by remember { mutableStateOf(false) }

    fun gated(locked: () -> Boolean, lock: (Boolean) -> Unit, call: () -> Unit) {
        if (!locked()) {
            lock(true)
            call()
            scope.launch {
                delay(doubleTapTime)
                lock(false)
            }
        }
    }

    val primaryAction: () -> Unit = { gated({ primaryLocked }, { primaryLocked = it }) { latestPrimary?.invoke() } }
    val secondaryAction: () -> Unit = { gated({ secondaryLocked }, { secondaryLocked = it }) { latestSecondary?.invoke() } }
    val backAction: () -> Unit = { gated({ backLocked }, { backLocked = it }) { latestBack?.invoke() } }

    val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: defaultStatusTitle(kind)
    val resolvedMessage = message ?: defaultStatusMessage(kind)
    val resolvedPrimary = primaryText ?: defaultStatusPrimary(kind)

    // Each kind keeps the words it was shown with, so a page that fades out doesn't take the next page's words.
    val pages = remember { mutableMapOf<WeaveStatusKind, StatusWords>() }
    pages[kind] = StatusWords(
        title = resolvedTitle,
        message = resolvedMessage,
        details = details,
        primaryText = resolvedPrimary,
        secondaryText = secondaryText,
        retryAt = retryAt,
        hasPrimary = onPrimary != null,
        hasSecondary = onSecondary != null,
        usage = usage,
    )

    // Written and read while measuring, so the page stands in the middle from its first frame.
    val room = remember { mutableIntStateOf(0) }
    val contentInsets = if (onBack != null) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    } else {
        WindowInsets.safeDrawing
    }

    WeaveScaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier,
        topBar = {
            if (onBack != null) {
                // The state's own title is the one heading; the bar's title only keeps its room.
                WeaveTopBar(
                    title = resolvedTitle,
                    onBack = backAction,
                    titleAlpha = { 0f },
                )
            }
        },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(contentInsets)
                .layout { measurable, constraints ->
                    room.intValue = if (constraints.hasBoundedHeight) constraints.maxHeight else 0
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = constraints.constrainHeight(room.intValue)))
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    }
                    .padding(vertical = space.sectionGap),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedContent(
                        targetState = kind,
                        modifier = Modifier.fillMaxWidth(),
                        transitionSpec = { motion.fadeThrough() },
                        label = "weave-status-kind",
                    ) { shown ->
                        val words = pages[shown] ?: StatusWords(
                            title = defaultStatusTitle(shown),
                            message = defaultStatusMessage(shown),
                            details = null,
                            primaryText = defaultStatusPrimary(shown),
                            secondaryText = null,
                            retryAt = null,
                            hasPrimary = false,
                            hasSecondary = false,
                            usage = null,
                        )
                        val leaving = shown != kind
                        Box(Modifier.fillMaxWidth().weaveHidden(leaving)) {
                            StatusPage(
                                kind = shown,
                                words = words,
                                onPrimary = primaryAction,
                                onSecondary = secondaryAction,
                            )
                            if (leaving) {
                                Box(
                                    Modifier
                                        .matchParentSize()
                                        .pointerInput(Unit) { detectTapGestures { } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One kind's page: its state view, then — when usage or a countdown is in play — the extra block and both buttons. */
@Composable
private fun StatusPage(
    kind: WeaveStatusKind,
    words: StatusWords,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
) {
    val space = Weave.space
    val retryReady = rememberRetryReady(words.retryAt)
    val external = words.usage != null || words.retryAt != null
    val primaryShown = words.hasPrimary && words.primaryText.isNotBlank()
    val secondaryShown = words.hasSecondary && words.secondaryText?.isNotBlank() == true
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (kind) {
            WeaveStatusKind.Success -> WeaveSuccessState(
                title = words.title,
                modifier = Modifier.fillMaxWidth().weaveLiveRegion(),
                message = words.message,
                actionText = if (!external && primaryShown) words.primaryText else null,
                onAction = if (!external && primaryShown) onPrimary else null,
                secondaryText = if (!external && secondaryShown) words.secondaryText else null,
                onSecondary = if (!external && secondaryShown) onSecondary else null,
                celebrate = true,
            )
            WeaveStatusKind.Empty -> WeaveEmptyState(
                title = words.title,
                modifier = Modifier.fillMaxWidth().weaveLiveRegion(),
                message = words.message,
                icon = Weave.icons.inbox,
                actionText = if (!external && primaryShown) words.primaryText else null,
                onAction = if (!external && primaryShown) onPrimary else null,
                secondaryText = if (!external && secondaryShown) words.secondaryText else null,
                onSecondary = if (!external && secondaryShown) onSecondary else null,
            )
            else -> WeaveErrorState(
                title = words.title,
                modifier = Modifier.fillMaxWidth(),
                message = words.message,
                details = words.details,
                retryText = words.primaryText,
                onRetry = if (!external && primaryShown) onPrimary else null,
                secondaryText = if (!external && secondaryShown) words.secondaryText else null,
                onSecondary = if (!external && secondaryShown) onSecondary else null,
                icon = when (kind) {
                    WeaveStatusKind.Offline -> Weave.icons.offline
                    WeaveStatusKind.Maintenance -> Weave.icons.settings
                    WeaveStatusKind.NotFound -> Weave.icons.search
                    WeaveStatusKind.Forbidden -> Weave.icons.lock
                    WeaveStatusKind.RateLimited -> Weave.icons.clock
                    WeaveStatusKind.QuotaReached -> Weave.icons.wallet
                    WeaveStatusKind.UpdateRequired -> Weave.icons.download
                    else -> Weave.icons.alert
                },
                tone = when (kind) {
                    WeaveStatusKind.Error -> WeaveTone.Danger
                    WeaveStatusKind.Offline -> WeaveTone.Warning
                    else -> WeaveTone.Neutral
                },
            )
        }
        if (external) {
            // The same inset and reading width the state views use, so the extra block lines up with the message.
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = space.space8),
            ) {
                Column(
                    Modifier.weaveContentWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(space.space2),
                ) {
                    WeaveVisible(words.usage) { it() }
                    WeaveVisible(words.retryAt) { until ->
                        WeaveCountdownText(
                            until = until,
                            format = { "Try again in " + WeaveFormat.duration(it, WeaveDurationStyle.Clock) },
                        ) {
                            WeaveText("You can try again now", style = Weave.type.body)
                        }
                    }
                    WeaveVisible(if (primaryShown) words.primaryText to onPrimary else null) { (text, click) ->
                        WeaveButton(
                            text = text,
                            onClick = click,
                            modifier = Modifier.padding(top = space.space2),
                            kind = if (kind == WeaveStatusKind.Empty) WeaveButtonKind.Tonal else WeaveButtonKind.Primary,
                            enabled = retryReady,
                        )
                    }
                    WeaveVisible(if (secondaryShown) words.secondaryText!! to onSecondary else null) { (text, click) ->
                        WeaveButton(
                            text = text,
                            onClick = click,
                            kind = WeaveButtonKind.Text,
                        )
                    }
                }
            }
        }
    }
}

/** True once [retryAt] has come. The wall clock decides: it is read again every second, because a `delay` stands still while the phone sleeps. */
@Composable
private fun rememberRetryReady(retryAt: Instant?): Boolean {
    var ready by remember(retryAt) { mutableStateOf(retryAt == null || !retryAt.isAfter(Instant.now())) }
    LaunchedEffect(retryAt) {
        while (!ready) {
            val left = Duration.between(Instant.now(), retryAt)
            if (left.isPositive) delay(left.toMillis().coerceIn(1L, 1_000L)) else ready = true
        }
    }
    return ready
}

private fun defaultStatusTitle(kind: WeaveStatusKind): String = when (kind) {
    WeaveStatusKind.Error -> "Something went wrong"
    WeaveStatusKind.Offline -> "You're offline"
    WeaveStatusKind.Success -> "Done"
    WeaveStatusKind.Empty -> "Nothing here yet"
    WeaveStatusKind.Maintenance -> "We'll be back soon"
    WeaveStatusKind.NotFound -> "Page not found"
    WeaveStatusKind.Forbidden -> "You don't have access"
    WeaveStatusKind.RateLimited -> "Too many requests"
    WeaveStatusKind.QuotaReached -> "You've used this month's limit"
    WeaveStatusKind.UpdateRequired -> "Update required"
}

private fun defaultStatusMessage(kind: WeaveStatusKind): String = when (kind) {
    WeaveStatusKind.Error -> "Check your connection and try again."
    WeaveStatusKind.Offline -> "Showing what's saved on this device."
    WeaveStatusKind.Success -> "Everything went through successfully."
    WeaveStatusKind.Empty -> "There's nothing to show yet. Check back later."
    WeaveStatusKind.Maintenance -> "This is down for scheduled maintenance. Please try again later."
    WeaveStatusKind.NotFound -> "This page may have moved or been deleted."
    WeaveStatusKind.Forbidden -> "You don't have permission to view this. Ask the owner for access."
    WeaveStatusKind.RateLimited -> "Please wait a moment and try again."
    WeaveStatusKind.QuotaReached -> "You've reached your monthly limit. Upgrade to continue, or wait until next month."
    WeaveStatusKind.UpdateRequired -> "This version is no longer supported. Update the app to continue."
}

private fun defaultStatusPrimary(kind: WeaveStatusKind): String = when (kind) {
    WeaveStatusKind.Error -> "Try again"
    WeaveStatusKind.Offline -> "Try again"
    WeaveStatusKind.Success -> "Continue"
    WeaveStatusKind.Empty -> "Try again"
    WeaveStatusKind.Maintenance -> "Try again"
    WeaveStatusKind.NotFound -> "Go back"
    WeaveStatusKind.Forbidden -> "Go back"
    WeaveStatusKind.RateLimited -> "Try again"
    WeaveStatusKind.QuotaReached -> "See plans"
    WeaveStatusKind.UpdateRequired -> "Update now"
}

@Preview
@Composable
private fun WeaveStatusScreenPreview() {
    WeavePreview {
        WeaveStatusScreen(WeaveStatusKind.Error, onPrimary = {})
    }
}

@Preview
@Composable
private fun WeaveStatusSuccessPreview() {
    WeavePreview {
        WeaveStatusScreen(WeaveStatusKind.Success, onPrimary = {})
    }
}