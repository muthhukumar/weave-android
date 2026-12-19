package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveLiveRegion

/** The test tag of the error state's "Show details" / "Hide details" button. */
internal const val WEAVE_ERROR_DETAILS_BUTTON_TAG = "weave-error-details-button"

/** The test tag of the scrollable box around the error state's details text. */
internal const val WEAVE_ERROR_DETAILS_SCROLL_TAG = "weave-error-details-scroll"

/**
 * A full-page failure with a way forward: a 24dp alert icon in a 56dp raised `container` tile, a heading, a
 * `callout` message (at most 280dp wide), a retry action, an optional secondary action and expandable details
 * ("Couldn't load your tasks" · "Try again"). The block sits at 40% of the free height in a tall container.
 *
 * The layout is the shared state-view anatomy: a centred column capped at `Weave.size.contentMaxWidth` with
 * `space8` padding, one 56dp `surfaceRaised` tile with `container` corners and a 24dp icon tinted by [tone], a
 * `title` heading, a `callout` message and the actions below it in order: primary, secondary, then details. Given
 * a tall container (for example `Modifier.fillMaxSize()`) it sits at about 40% of the free height. It does not
 * scroll itself: in a short window put it in a scrollable container or a lazy item so every action can be reached.
 *
 * The title is a polite live region, so a screen reader hears it when the error appears or its title changes, not
 * on every recomposition or when details open. Details sit behind a "Show details" / "Hide details" text button
 * that is an expandable node for TalkBack; the details text is selectable monospace in a box of limited height
 * that scrolls on its own and hands the scroll on to the page at its ends. The open state survives rotation and
 * new details do not close it.
 *
 * A second tap on Retry inside the system double-tap window is treated as part of the first press, so [onRetry]
 * is called once while the caller swaps the state; after that window the button is ready again even if a caller
 * never answered. A blank message or details text is ignored, and [retryText], [secondaryText] are shown only
 * when their text is not blank and their callback is given, so no blank gaps or dead buttons appear.
 *
 * @param title what failed, in a few words; it is the heading and the polite live region.
 * @param modifier applied to the outer layout.
 * @param message one sentence on what happened; a blank message is ignored.
 * @param details an optional technical detail (a stack trace, an error code); blank means no details button.
 * @param retryText the retry button's label; shown only with [onRetry].
 * @param onRetry called when Retry is tapped, once per double-tap window.
 * @param secondaryText the secondary action's label, shown with [onSecondary].
 * @param onSecondary called when the secondary action is tapped.
 * @param icon the icon in the raised tile; defaults to `Weave.icons.alert`.
 * @param tone the tone of the icon: [WeaveTone.Danger] by default for a real failure, [WeaveTone.Neutral] for
 *   not-found, rate-limited or maintenance, and [WeaveTone.Warning] for offline.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.2.0", keywords = ["error", "failed", "retry", "details", "problem", "error page"])
@Composable
public fun WeaveErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    details: String? = null,
    retryText: String = "Try again",
    onRetry: (() -> Unit)? = null,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
    icon: ImageVector = Weave.icons.alert,
    tone: WeaveTone = WeaveTone.Danger,
) {
    val space = Weave.space
    var expanded by rememberSaveable { mutableStateOf(false) }
    val gate = rememberWeaveTapGate()
    val retry = if (onRetry != null && retryText.isNotBlank()) retryText to onRetry else null
    val secondary = if (secondaryText != null && onSecondary != null && secondaryText.isNotBlank()) secondaryText to onSecondary else null
    WeaveStateLayout(
        modifier = modifier,
        title = title,
        titleModifier = Modifier.weaveLiveRegion(),
        leading = {
            WeaveStateTile {
                WeaveIcon(icon, contentDescription = null, tint = tone.colors().content, size = Weave.size.iconMd)
            }
        },
        message = message,
        details = {
            ErrorDetailsSection(details = details, expanded = expanded, onExpandedChange = { expanded = it })
        },
        primaryAction = {
            WeaveVisible(retry) { (text, click) ->
                WeaveStateButton(text, { gate.take(click) }, Modifier.padding(top = space.space2), kind = WeaveButtonKind.Primary)
            }
        },
        secondaryAction = {
            WeaveVisible(secondary) { (text, click) ->
                WeaveStateButton(text, click, kind = WeaveButtonKind.Text)
            }
        },
    )
}

/** The "Show details" / "Hide details" button and the expandable block under it; absent when details is blank. */
@Composable
private fun ErrorDetailsSection(details: String?, expanded: Boolean, onExpandedChange: (Boolean) -> Unit) {
    val motion = Weave.motion
    val text = details?.takeIf { it.isNotBlank() }
    WeaveVisible(text) { shown ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            WeaveButtonChrome(
                action = WeaveAction.Expand(expanded = expanded, onExpandedChange = onExpandedChange),
                look = WeaveButtonKind.Text.look(),
                size = WeaveButtonSize.Medium,
                modifier = Modifier.testTag(WEAVE_ERROR_DETAILS_BUTTON_TAG),
                label = {
                    AnimatedContent(
                        targetState = expanded,
                        transitionSpec = { motion.fadeThrough() },
                        label = "weave-error-details-label",
                    ) { open ->
                        WeaveText(if (open) HIDE_DETAILS else SHOW_DETAILS, style = Weave.type.label, maxLines = 1)
                    }
                },
            )
            WeaveVisible(if (expanded) shown else null) { body ->
                DetailsBlock(body)
            }
        }
    }
}

/** Selectable monospace details in a raised box that scrolls inside a limited height. */
@Composable
private fun DetailsBlock(text: String) {
    val space = Weave.space
    val maxHeight = space.space18 * 3
    val scroll = rememberScrollState()
    WeaveSurface(
        Modifier.fillMaxWidth(),
        shape = Weave.shapes.control,
        ground = Weave.colors.surfaceRaised,
        contentColor = Weave.colors.text,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .verticalScroll(scroll)
                .padding(space.space3)
                .testTag(WEAVE_ERROR_DETAILS_SCROLL_TAG),
        ) {
            SelectionContainer {
                WeaveText(text, style = Weave.type.mono, color = Weave.colors.text)
            }
        }
    }
}

private const val SHOW_DETAILS = "Show details"
private const val HIDE_DETAILS = "Hide details"

@Preview
@Composable
private fun WeaveErrorStatePreview() {
    WeavePreview {
        WeaveErrorState(
            "Couldn't load your tasks",
            message = "Check your connection and try again.",
            details = "java.net.UnknownHostException: api.example.com",
            onRetry = {},
            secondaryText = "Work offline",
            onSecondary = {},
        )
    }
}

@Preview
@Composable
private fun WeaveErrorStateWithoutDetailsPreview() {
    WeavePreview {
        WeaveErrorState("Page not found", message = "The link may be old or broken.", secondaryText = "Go back", onSecondary = {})
    }
}
