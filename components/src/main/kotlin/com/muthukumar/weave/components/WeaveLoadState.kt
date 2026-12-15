package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.WeavePreview

/** The test tag of the footer row currently shown by `weaveLoadState`. */
internal const val WEAVE_LOAD_STATE_TAG = "weave-load-state"

private const val LOAD_STATE_CONTENT_TYPE = "weave-load-state"
private const val LOADING = "Loading"
private const val RETRY = "Retry"

/**
 * One lazy-list footer for paging: Loading shows a centred 48dp row with a spinner that says "Loading" once,
 * [WeaveLoadState.Error] shows its message and a 48dp "Retry" text button, [WeaveLoadState.End] shows [endText] in
 * `caption` `textTertiary` (omitted when null), and [WeaveLoadState.Idle] adds nothing. The item always exists so
 * every state changes in place: Loading, Error and End share at least the 48dp minimum height, so the list does not
 * jump under the finger, and changes between them cross-fade while a taller error opens and closes its height. Coming from Idle the footer opens with motion, while
 * Idle itself takes no room (in a list with `spacedBy`, the gap around its empty item stays). End text carries no live region so scrolling past it does not announce it again.
 *
 * Give each footer in one list its own [key] when a list shows two footers, for example a loading footer and an
 * end-of-list footer; the default key is the same in every list, so two separate lists never collide.
 *
 * @param state what the next page is doing: Idle, Loading, Error or End.
 * @param onRetry called when the Retry button is tapped; a second tap inside the double-tap window acts once.
 * @param key a key unique in the lazy list; everything the footer remembers is kept per key.
 * @param endText the line shown at the end of the list; null or blank shows no text (the row keeps its height).
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.2.0", keywords = ["paging", "load more", "footer", "retry", "end of list", "infinite scroll"])
public fun LazyListScope.weaveLoadState(
    state: WeaveLoadState,
    onRetry: () -> Unit,
    key: Any = "weave-load-state",
    endText: String? = "You're all caught up",
) {
    item(key = key, contentType = LOAD_STATE_CONTENT_TYPE) {
        LoadStateFooter(state, onRetry, endText)
    }
}

@Composable
private fun LoadStateFooter(state: WeaveLoadState, onRetry: () -> Unit, endText: String?) {
    val shown = if (state == WeaveLoadState.Idle) null else state
    WeaveVisible(shown) { target ->
        Box(Modifier.fillMaxWidth().testTag(WEAVE_LOAD_STATE_TAG)) {
            val motion = Weave.motion
            AnimatedContent(
                targetState = target,
                // The height travels too: an error of two lines is taller than the spinner's row.
                transitionSpec = { motion.crossDissolve().using(SizeTransform(clip = false) { _, _ -> motion.gentle() }) },
                contentAlignment = Alignment.Center,
                label = "weave-load-state",
            ) { current ->
                Box(
                    // What is fading out is still drawn, but a screen reader finds only the new state.
                    (if (current == target) Modifier else Modifier.clearAndSetSemantics {})
                        .fillMaxWidth()
                        .heightIn(min = Weave.size.touchMin)
                        .padding(horizontal = Weave.space.space4),
                    contentAlignment = Alignment.Center,
                ) {
                    when (current) {
                        WeaveLoadState.Idle -> Unit
                        WeaveLoadState.Loading -> LoadingFooterRow()
                        is WeaveLoadState.Error -> ErrorFooterRow(message = current.message, onRetry = onRetry)
                        WeaveLoadState.End -> EndFooterText(endText)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingFooterRow() {
    Row(
        Modifier.fillMaxWidth().height(Weave.size.touchMin),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveSpinner(
            Modifier.semantics { contentDescription = LOADING },
            color = Weave.colors.accent,
            size = Weave.size.iconMd,
        )
    }
}

@Composable
private fun ErrorFooterRow(message: String, onRetry: () -> Unit) {
    val gate = rememberWeaveTapGate()
    val text = message.takeIf { it.isNotBlank() }
    val retry: @Composable () -> Unit = {
        WeaveButton(RETRY, { gate.take(onRetry) }, kind = WeaveButtonKind.Text)
    }
    if (text == null) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { retry() }
    } else {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeaveText(text, Modifier.weight(1f), style = Weave.type.callout, color = Weave.colors.textSecondary)
            retry()
        }
    }
}

@Composable
private fun EndFooterText(endText: String?) {
    val text = endText?.takeIf { it.isNotBlank() } ?: return
    WeaveText(text, style = Weave.type.caption, color = Weave.colors.textTertiary, textAlign = TextAlign.Center)
}

@Preview
@Composable
private fun LoadStatePreview() {
    WeavePreview {
        LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 2)) {
            item { WeaveText("A loaded row") }
            weaveLoadState(WeaveLoadState.Error("Couldn't load more. Check your connection."), onRetry = {})
        }
    }
}
