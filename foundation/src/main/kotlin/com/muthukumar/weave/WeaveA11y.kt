package com.muthukumar.weave

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

/** One action a screen reader offers from its actions menu, e.g. "Move up" for a drag nobody can see. */
@Immutable
public data class WeaveA11yAction(
    /** What the action is called; the words TalkBack reads ("Mark as read"). */
    public val label: String,
    /** What it does when chosen. */
    public val onAction: () -> Unit,
)

/**
 * Marks the node as the heading of what it labels: a screen title, a sheet or dialog title, a section header, an
 * empty or error state. A reader can then jump from heading to heading instead of reading the screen in order.
 */
public fun Modifier.weaveHeading(): Modifier = semantics { heading() }

/**
 * Marks the node as a live region: what it says changes without the person's focus arriving there, so the change is
 * announced (a snackbar, a banner, an async status, a validation summary, a timer crossing a minute).
 *
 * @param assertive true for an error that blocks the task, which interrupts what is being read; false waits its turn.
 */
public fun Modifier.weaveLiveRegion(assertive: Boolean = false): Modifier =
    semantics { liveRegion = if (assertive) LiveRegionMode.Assertive else LiveRegionMode.Polite }

/**
 * Replaces what a reader says after the label ("3 of 7 selected", "Due tomorrow"). Use it for a state that a word
 * cannot carry on its own, never to repeat a label.
 *
 * @param text what is read after the label; empty removes nothing, it is spoken as nothing.
 */
public fun Modifier.weaveStateDescription(text: String): Modifier = semantics { stateDescription = text }

/**
 * Takes the subtree out of accessibility while [hidden] and puts it back when false, for content a screen reader must
 * not reach: the pages beside the one on screen, content behind a panel that is not a window, a skeleton's covered
 * copy.
 *
 * With false the node is untouched — no semantics are added and the layout is the same — and the content underneath
 * keeps everything it remembers, because the same node is only marked, never rebuilt.
 *
 * @param hidden true hides this node and everything under it from a screen reader; false shows it again.
 */
public fun Modifier.weaveHidden(hidden: Boolean = true): Modifier =
    // Merging is what makes Compose hide the children too; without it only this one node is hidden.
    if (hidden) semantics(mergeDescendants = true) { hideFromAccessibility() } else this

/**
 * Adds actions to the screen reader's actions menu for something only a gesture can do (a swipe, a drag, a long press
 * for a menu, a double tap, a pinch). TalkBack then offers them by name to anyone who cannot perform the gesture.
 *
 * Already on the node? It adds: actions the node got from an earlier `weaveA11yActions` (or from its own semantics)
 * are kept and the new ones are appended, so two calls put two sets in the menu. Labels are not deduplicated; give
 * each action its own words.
 *
 * @param actions the actions to offer, in the order they are read; an empty list adds nothing at all.
 */
public fun Modifier.weaveA11yActions(actions: List<WeaveA11yAction>): Modifier =
    if (actions.isEmpty()) {
        this
    } else {
        semantics {
            // The block is handed the node's own configuration, which is where an earlier call's actions are: reading it
            // is how they are kept. Anything else (a plain receiver) simply has none yet.
            val existing = (this as? SemanticsConfiguration)?.getOrNull(SemanticsActions.CustomActions).orEmpty()
            customActions = existing + actions.map { action -> CustomAccessibilityAction(action.label) { action.onAction(); true } }
        }
    }
