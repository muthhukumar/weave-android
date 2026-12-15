package com.muthukumar.weave.templates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveBullet
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeavePageDots
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveHidden
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SKIP_LABEL = "Skip"

/** The Skip action's tag, for keyboard-focus snapshots. */
internal const val ONBOARDING_SKIP_TAG = "weave-onboarding-skip"

/** The bottom action's tag, for keyboard-focus snapshots. */
internal const val ONBOARDING_PRIMARY_TAG = "weave-onboarding-primary"

/**
 * One page of a [WeaveOnboardingFlow]: a title, optional icon bullets, an optional illustration and an optional
 * message.
 *
 * @param title the page's title; it is a heading for screen readers.
 * @param bullets the points shown under the title, each with a decorative icon and a line of text.
 * @param illustration an optional picture above the title; it should be decorative (icons with no description) unless
 *   the app wants screen readers to describe it.
 * @param message an optional sentence under the title; blank messages are left out.
 */
@Immutable
public data class WeaveOnboardingStep(
    val title: String,
    val bullets: List<WeaveBullet> = emptyList(),
    val illustration: (@Composable () -> Unit)? = null,
    val message: String? = null,
)

/** One running page turn; held outside composition state so replacing it never recomposes by itself. */
private class PageTurn {
    var job: Job? = null
}

/**
 * A multi-page onboarding walkthrough: swipeable pages with page dots, Skip at the top end and one fixed action at
 * the bottom. Use it for the first-run welcome, a what's-new tour or any linear set of intro pages.
 *
 * The template puts finished parts together and adds no look of its own: each page is built from [WeaveText],
 * [WeaveIconTile] and optional illustration content with the same spacing and type as `WeaveOnboardingPage`,
 * [WeavePageDots] shows progress and [WeaveButton] is the bottom action. `WeaveOnboardingPage` itself carries its
 * own buttons and does not scroll or take a message, so it isn't used inside the flow. Pages are in a Foundation
 * `HorizontalPager`: each page scrolls by itself when its content is taller than the room (200 % text, a landscape
 * phone or a long Hindi/Tamil page) and is centred vertically when it fits, while Skip, the dots and the bottom
 * button stay visible. On Medium and wider windows the content is capped at `Weave.size.contentMaxWidth` and
 * centred, so the button isn't as wide as the window.
 *
 * **Next, Finish and Skip.** The bottom button goes by the page the pager is heading for: it reads [nextText] until
 * the heading page is the last one and [finishText] on the last page, and because it fills the reading width its
 * width never changes when the word does. Two quick taps on Next advance two pages, never past the last. Two quick
 * taps on Finish or on Skip call their callback once. A tap while the pager is still arriving at the last page does
 * not finish by accident; Finish acts once the last page has settled. Skip isn't shown on the last page but keeps its
 * room, so the page does not jump, and then it is neither read by TalkBack nor reachable with Tab. With [onSkip]
 * null there is no Skip at all. [onSkip] defaults to [onFinish], so Skipping leaves the flow the same way as Finish.
 *
 * **Back and state.** System Back goes to the previous page; on the first page the template doesn't handle Back, so
 * the app or system does. The current page survives rotation and process death. If [steps] shrinks while open, the
 * page is kept in range; if it becomes empty nothing is shown and [onFinish] is never called by the template on its
 * own. One step shows no dots and its single button reads [finishText].
 *
 * **Accessibility and motion.** Each page's title is a heading. A polite live region says "Page 2 of 3" when the page
 * changes without taking focus. Pages beside the current one are hidden from accessibility and cannot take keyboard
 * focus. Bullets and steps are keyed by position, so equal titles or bullet texts never collide. Right-to-left mirrors
 * the swipe direction, the dots and the Skip/action edges. Under reduce motion pages change without sliding. The
 * illustration is never given a description by the template; the app describes it if it carries meaning.
 *
 * @param steps the pages, in order; an empty list shows an empty screen and never calls [onFinish] by itself.
 * @param onFinish called once by the bottom button on the last page or by Skip (unless [onSkip] is given); it does not
 *   advance the flow itself.
 * @param modifier applied to the outer screen.
 * @param onSkip called once by Skip; defaults to [onFinish]. Null removes Skip and its room.
 * @param finishText the bottom button's label on the last page (and the only button's label with one step).
 * @param nextText the bottom button's label before the last page.
 */
@WeaveTemplate(
    WeaveTemplateKind.Entry,
    since = "0.2.0",
    keywords = ["onboarding", "walkthrough", "tutorial", "welcome", "intro", "get started", "skip"],
)
@Composable
public fun WeaveOnboardingFlow(
    steps: List<WeaveOnboardingStep>,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    onSkip: (() -> Unit)? = onFinish,
    finishText: String = "Get started",
    nextText: String = "Next",
) {
    if (steps.isEmpty()) {
        // No pages: show the ground only. In particular, never call onFinish by itself and never divide by a page count.
        WeaveScaffold(modifier = modifier, contentWindowInsets = WindowInsets(0, 0, 0, 0)) {
            Box(Modifier.fillMaxSize())
        }
        return
    }
    val pager = rememberPagerState(pageCount = { steps.size })
    val scope = rememberCoroutineScope()
    val turn = remember { PageTurn() }
    val doubleTapTime = LocalViewConfiguration.current.doubleTapTimeoutMillis
    var actionTarget by remember { mutableStateOf<Int?>(null) }
    var finishLocked by remember { mutableStateOf(false) }
    var skipLocked by remember { mutableStateOf(false) }
    val latestFinish by rememberUpdatedState(onFinish)
    val latestSkip by rememberUpdatedState(onSkip)
    val lastIndex = steps.lastIndex
    val currentPage = pager.settledPage.coerceIn(0, lastIndex)
    val targetPage = (actionTarget ?: pager.targetPage).coerceIn(0, lastIndex)
    val onLastTarget = targetPage == lastIndex
    val motion = Weave.motion

    LaunchedEffect(steps.size) {
        if (steps.isEmpty()) return@LaunchedEffect
        val clamped = pager.currentPage.coerceIn(0, steps.lastIndex)
        if (clamped != pager.currentPage) {
            turn.job?.cancel()
            actionTarget = null
            pager.scrollToPage(clamped)
        }
    }

    val finishOnce: () -> Unit = {
        if (!finishLocked) {
            finishLocked = true
            latestFinish()
            scope.launch {
                delay(doubleTapTime)
                finishLocked = false
            }
        }
    }
    val skipOnce: () -> Unit = {
        val skip = latestSkip
        if (skip != null && !skipLocked) {
            skipLocked = true
            skip()
            scope.launch {
                delay(doubleTapTime)
                skipLocked = false
            }
        }
    }
    val previous: () -> Unit = {
        turn.job?.cancel()
        actionTarget = null
        scope.launch {
            val destination = (pager.currentPage - 1).coerceAtLeast(0)
            pager.animateScrollToPage(destination, animationSpec = motion.gentle())
        }
    }
    val primary: () -> Unit = {
        // Read the state when the tap happens, not the value captured when this button last composed: two quick taps
        // must both see the page the first one asked for.
        val last = steps.lastIndex
        if (last >= 0) {
            val heading = (actionTarget ?: pager.targetPage).coerceIn(0, last)
            if (heading < last) {
                val destination = heading + 1
                turn.job?.cancel()
                actionTarget = destination
                turn.job = scope.launch {
                    try {
                        pager.animateScrollToPage(destination, animationSpec = motion.gentle())
                    } finally {
                        if (actionTarget == destination) actionTarget = null
                    }
                }
            } else if (actionTarget == null && pager.settledPage == last && !pager.isScrollInProgress) {
                finishOnce()
            }
        }
    }
    BackHandler(enabled = currentPage > 0) { previous() }

    WeaveScaffold(modifier = modifier, contentWindowInsets = WindowInsets(0, 0, 0, 0)) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .weaveContentWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                if (onSkip != null) {
                    SkipRow(
                        hidden = currentPage == lastIndex,
                        onSkipClick = skipOnce,
                    )
                }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag(ONBOARDING_PAGER_TAG),
                    beyondViewportPageCount = 1,
                    userScrollEnabled = steps.size > 1,
                    key = { it },
                ) { page ->
                    val step = steps.getOrNull(page)
                    if (step != null) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .weaveHidden(page != currentPage)
                                .focusProperties { canFocus = page == currentPage },
                        ) {
                            OnboardingPageContent(
                                step = step,
                                modifier = Modifier.testTag("weave-onboarding-page-$page"),
                            )
                        }
                    }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = Weave.space.screenGutter,
                            end = Weave.space.screenGutter,
                            top = Weave.space.space4,
                            bottom = Weave.space.space4,
                        ),
                ) {
                    if (steps.size > 1) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .testTag(ONBOARDING_DOTS_TAG),
                            contentAlignment = Alignment.Center,
                        ) {
                            WeavePageDots(count = steps.size, current = currentPage)
                        }
                        Spacer(Modifier.height(Weave.space.space4))
                    }
                    WeaveButton(
                        text = if (onLastTarget) finishText else nextText,
                        onClick = primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(ONBOARDING_PRIMARY_TAG),
                        fullWidth = true,
                    )
                }
            }
            Box(
                Modifier
                    .size(0.dp)
                    .clearAndSetSemantics {
                        contentDescription = "Page ${currentPage + 1} of ${steps.size}"
                        liveRegion = LiveRegionMode.Polite
                    },
            )
        }
    }
}

/** The Skip row keeps the touch target's height on every page, even when Skip has left on the last page. */
@Composable
private fun SkipRow(
    hidden: Boolean,
    onSkipClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Weave.size.touchMin)
            .padding(horizontal = Weave.space.screenGutter)
            .weaveHidden(hidden)
            .focusProperties { canFocus = !hidden },
        contentAlignment = Alignment.CenterEnd,
    ) {
        WeaveVisible(if (!hidden) Unit else null) {
            WeaveButton(
                text = SKIP_LABEL,
                onClick = onSkipClick,
                modifier = Modifier.testTag(ONBOARDING_SKIP_TAG),
                kind = WeaveButtonKind.Text,
            )
        }
    }
}

/** One page's scrolling body: centred when it fits, scrollable from top to bottom when it is too tall. */
@Composable
private fun OnboardingPageContent(
    step: WeaveOnboardingStep,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Weave.space.screenGutter,
            end = Weave.space.screenGutter,
            top = Weave.space.space4,
            bottom = Weave.space.space4,
        ),
        verticalArrangement = Arrangement.Center,
    ) {
        item(key = "content") {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space5),
            ) {
                WeaveVisible(step.illustration, Modifier.fillMaxWidth()) { illustration -> illustration() }
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    WeaveText(
                        text = step.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weaveHeading(),
                        style = Weave.type.display,
                    )
                    WeaveVisible(step.message?.takeIf { it.isNotBlank() }) { message ->
                        WeaveText(
                            text = message,
                            modifier = Modifier.fillMaxWidth(),
                            style = Weave.type.body,
                            color = Weave.colors.textSecondary,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space5)) {
                    val indexed = step.bullets.withIndex().toList()
                    WeaveForEach(indexed, key = { it.index }) { (_, bullet) ->
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
                        ) {
                            WeaveIconTile(bullet.icon)
                            WeaveText(
                                text = bullet.text,
                                modifier = Modifier.weight(1f),
                                color = Weave.colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The pager's tag, for tests that drag or probe it. */
internal const val ONBOARDING_PAGER_TAG = "weave-onboarding-pager"

/** The page dots' tag, for tests that check when they are shown. */
internal const val ONBOARDING_DOTS_TAG = "weave-onboarding-dots"

@Preview
@Composable
private fun WeaveOnboardingFlowPreview() {
    WeavePreview {
        WeaveOnboardingFlow(
            steps = listOf(
                WeaveOnboardingStep(
                    title = "Track every rupee",
                    bullets = listOf(
                        WeaveBullet(Weave.icons.receipt, "Add a bill in seconds"),
                        WeaveBullet(Weave.icons.wallet, "See ₹1,240 saved this week"),
                    ),
                    message = "See where your household money goes each month.",
                ),
                WeaveOnboardingStep(
                    title = "Plan your month",
                    bullets = listOf(WeaveBullet(Weave.icons.chartPie, "Set a budget for groceries")),
                ),
            ),
            onFinish = {},
        )
    }
}
