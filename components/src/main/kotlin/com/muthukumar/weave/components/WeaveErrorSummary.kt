package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWhileOpen
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveLiveRegion

/**
 * A danger-toned block that lists a form's errors under a heading ("Fix these to continue"), each error a button
 * that reports its field's key to [onErrorClick] so the form can focus that field. Use it with [WeaveForm]; use it
 * alone when a form is not a [WeaveForm] (a filter panel, a wizard step) and you route clicks yourself.
 *
 * An empty list draws nothing and takes no room. It opens with the theme's expand motion when it first gets errors
 * and closes with it when the list empties, keeping its last words while it leaves; during that exit the block is
 * hidden from accessibility and taps do nothing. While it stays open, removing an error collapses that row with the
 * same motion and the block shrinks; two errors may carry the same message (and even the same key) and both are
 * shown, each click passing its key. The title is a heading. The block is one assertive live region: it is announced
 * once as "title, then the errors" when it appears; the error rows themselves are not live regions, so a message
 * changing as someone types does not re-announce the summary.
 *
 * @param errors pairs of field key to the visible message, in the order they should be shown; empty hides the block.
 * @param onErrorClick called with the key of the tapped error; ignored while the block is closing.
 * @param modifier applied to the animated block.
 * @param title the heading above the errors; it is also the first words a screen reader announces.
 */
@WeaveComponent(
    WeaveCategory.Feedback,
    since = "0.2.0",
    keywords = ["error summary", "validation", "form errors", "fix errors", "submit"],
)
@Composable
public fun WeaveErrorSummary(
    errors: List<Pair<String, String>>,
    onErrorClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Fix these to continue",
) {
    val visible = errors.isNotEmpty()
    val transition = remember { MutableTransitionState(visible) }
    transition.targetState = visible
    val shown = rememberWhileOpen(visible, errors.takeIf { it.isNotEmpty() })
    if (visible || transition.currentState || !transition.isIdle) {
        if (shown != null) {
            val (enter, exit) = Weave.motion.expandCollapse()
            AnimatedVisibility(
                visibleState = transition,
                modifier = modifier,
                enter = enter,
                exit = exit,
                label = "weave-error-summary",
            ) {
                WeaveErrorSummaryCard(
                    errors = shown,
                    onErrorClick = { key -> if (visible) onErrorClick(key) },
                    title = title,
                    active = visible,
                )
            }
        }
    }
}

/**
 * The inside of [WeaveErrorSummary], drawn without its own open/close wrapper so [WeaveForm] can space it inside
 * the form and wait for its motion before scrolling to the first error.
 */
@Composable
internal fun WeaveErrorSummaryCard(
    errors: List<Pair<String, String>>,
    onErrorClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Fix these to continue",
    active: Boolean = true,
) {
    val space = Weave.space
    val tone = WeaveTone.Danger.colors()
    val store = remember { SummaryRowStore() }
    val ordered = store.update(errors)
    WeaveSurface(
        modifier
            .fillMaxWidth()
            .weaveHidden(!active)
            .weaveLiveRegion(assertive = true),
        shape = Weave.shapes.container,
        ground = tone.ground,
        contentColor = tone.content,
    ) {
        Column(Modifier.fillMaxWidth().padding(space.space3)) {
            FirstLineRow(
                icon = {
                    WeaveIcon(
                        Weave.icons.warning,
                        contentDescription = null,
                        modifier = Modifier.padding(end = space.space3),
                        tint = tone.content,
                        size = Weave.size.iconMd,
                    )
                },
            ) {
                WeaveText(title, Modifier.weaveHeading(), style = Weave.type.bodyStrong)
            }
            Column(Modifier.fillMaxWidth().padding(top = space.space1)) {
                for (entry in ordered) {
                    key(entry.key, entry.occurrence) {
                        val (enter, exit) = Weave.motion.expandCollapse()
                        AnimatedVisibility(
                            visibleState = entry.state,
                            enter = enter,
                            exit = exit,
                            label = "weave-error-row",
                        ) {
                            ErrorSummaryRow(
                                key = entry.key,
                                message = entry.message,
                                onErrorClick = onErrorClick,
                                enabled = active && entry.present,
                                contentColor = tone.content,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One error as a full-width text button, underlined like a link and in line with the title, at least a touch target tall, wrapping as many lines as it needs. */
@Composable
private fun ErrorSummaryRow(
    key: String,
    message: String,
    onErrorClick: (String) -> Unit,
    enabled: Boolean,
    contentColor: Color,
) {
    WeaveSurface(
        action = WeaveAction.Click(onClick = { if (enabled) onErrorClick(key) }),
        indication = WeaveIndication.TonalRipple,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.control,
        contentColor = contentColor,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            // The words start under the title's; the whole row, also under the icon, takes the tap.
            Modifier
                .fillMaxWidth()
                .padding(start = Weave.size.iconMd + Weave.space.space3, end = Weave.space.space2)
                .padding(vertical = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeaveText(message, style = Weave.type.callout.copy(textDecoration = TextDecoration.Underline), color = contentColor)
        }
    }
}

private class SummaryRowStore {
    private var entries: List<SummaryRowEntry> = emptyList()
    private var first = true

    /**
     * The rows to draw for [errors]: a row that left closes where it stood, and a new one opens with motion. The rows
     * of the first call are there at once, because the whole block opens then.
     */
    fun update(errors: List<Pair<String, String>>): List<SummaryRowEntry> {
        val before = entries.filterNot { !it.present && it.state.isIdle && !it.state.currentState }
        for (entry in before) entry.present = false
        val occurrences = HashMap<String, Int>()
        val ordered = errors.mapTo(ArrayList()) { (key, message) ->
            val occurrence = occurrences.getOrDefault(key, 0)
            occurrences[key] = occurrence + 1
            val entry = before.firstOrNull { it.key == key && it.occurrence == occurrence } ?: SummaryRowEntry(key, occurrence, message, shown = first)
            entry.message = message
            entry.present = true
            entry.state.targetState = true
            entry
        }
        before.forEachIndexed { index, entry ->
            if (!entry.present) {
                entry.state.targetState = false
                ordered.add(if (index == 0) 0 else ordered.indexOf(before[index - 1]) + 1, entry)
            }
        }
        entries = ordered
        first = false
        return ordered
    }
}

private class SummaryRowEntry(val key: String, val occurrence: Int, var message: String, shown: Boolean) {
    val state = MutableTransitionState(shown)
    var present = true
}

@Preview
@Composable
private fun WeaveErrorSummaryPreview() {
    WeavePreview {
        WeaveErrorSummary(
            errors = listOf(
                "name" to "Enter your full name",
                "phone" to "Enter a 10-digit mobile number",
            ),
            onErrorClick = {},
        )
    }
}

@Preview
@Composable
private fun WeaveErrorSummarySinglePreview() {
    WeavePreview {
        WeaveErrorSummary(
            errors = listOf("email" to "Enter your email address"),
            onErrorClick = {},
        )
    }
}
