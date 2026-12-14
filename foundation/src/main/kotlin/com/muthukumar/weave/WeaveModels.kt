package com.muthukumar.weave

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.vector.ImageVector
import java.time.LocalDate

/**
 * A span of whole days, both ends included: a week, a trip, a sprint.
 *
 * [start] never comes after [endInclusive] in data Weave makes; a range given the other way round is
 * formatted as it was passed instead of throwing.
 *
 * @param start the first day of the range.
 * @param endInclusive the last day of the range, included.
 */
@Immutable
public data class WeaveDateRange(val start: LocalDate, val endInclusive: LocalDate)

/**
 * The life of a job, a download, a sync or an upload, from not started to blocked. Its word, icon and tone
 * never disagree, so a status reads the same in a row, a banner and a chip.
 *
 * [label] is the word, [icon] the glyph and [tone] the colour (in `:components`, where [WeaveTone] lives).
 */
public enum class WeaveStatus { Idle, Pending, Running, Success, Warning, Failed, Cancelled, Blocked }

/** The status as one English word, for a row, a chip or a screen reader: "Idle", "Done", "Failed"… */
public val WeaveStatus.label: String
    get() = when (this) {
        WeaveStatus.Idle -> "Idle"
        WeaveStatus.Pending -> "Pending"
        WeaveStatus.Running -> "Running"
        WeaveStatus.Success -> "Done"
        WeaveStatus.Warning -> "Warning"
        WeaveStatus.Failed -> "Failed"
        WeaveStatus.Cancelled -> "Cancelled"
        WeaveStatus.Blocked -> "Blocked"
    }

/**
 * The status's glyph from `Weave.icons`: a clock for not started, a dashed circle for pending, a refresh
 * arrow for running (never a spinner: motion in a list is noise), a tick for done, an alert, an error cross,
 * a cross for cancelled and a lock for blocked.
 *
 * Show it beside [WeaveStatus.label] so the meaning is never colour alone.
 */
public val WeaveStatus.icon: ImageVector
    @Composable @ReadOnlyComposable
    get() = when (this) {
        WeaveStatus.Idle -> Weave.icons.clock
        WeaveStatus.Pending -> Weave.icons.pending
        WeaveStatus.Running -> Weave.icons.refresh
        WeaveStatus.Success -> Weave.icons.success
        WeaveStatus.Warning -> Weave.icons.alert
        WeaveStatus.Failed -> Weave.icons.error
        WeaveStatus.Cancelled -> Weave.icons.close
        WeaveStatus.Blocked -> Weave.icons.lock
    }

/**
 * The load of a first page, a next page or a refresh, when there is nothing to show yet or the next part is
 * on its way. A list's footer and a screen's body switch on it instead of keeping their own flags.
 */
@Immutable
public sealed interface WeaveLoadState {
    /** Nothing asked yet, and nothing on screen. */
    public data object Idle : WeaveLoadState

    /** Asked and on its way. */
    public data object Loading : WeaveLoadState

    /** Failed, with one line saying why and what to do. */
    public data class Error(public val message: String) : WeaveLoadState

    /** Everything has been loaded; further scrolling asks nothing. */
    public data object End : WeaveLoadState
}

/**
 * One icon action: what it shows, what a screen reader hears and what it does. Models that carry actions
 * (an item's overflow, a bar's buttons, a selection's bulk actions) hold these instead of lambdas.
 *
 * @param icon a role from `Weave.icons`; changes fade through.
 * @param contentDescription what the action does, for screen readers ("Edit", "Delete").
 * @param onClick called on tap.
 * @param enabled false greys it out and ignores taps; a disabled action still announces its name.
 */
@Immutable
public data class WeaveIconAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
)

/**
 * What sits at the top-end corner of a [WeaveBadgedBox]: a dot meaning `something is there`, or a count.
 *
 * [description] is what a screen reader hears after the content ("3 new"); a count at or below zero shows
 * nothing and says nothing. Counts above [WeaveMetrics.badgeMaxCount] read "99+".
 */
@Immutable
public sealed interface WeaveBadgeValue {
    /** A dot: something needs a look, with no number to show. */
    public data object Dot : WeaveBadgeValue

    /** How many, up to "99+". Zero or less shows no badge at all. */
    public data class Count(public val count: Int) : WeaveBadgeValue
}

/**
 * What a screen reader hears for the badge, after the content it marks: "New" for a dot, "3 new" for a
 * count, "99+ new" above [WeaveMetrics.badgeMaxCount], and nothing at all for zero or less.
 */
public val WeaveBadgeValue.description: String
    get() = when (this) {
        WeaveBadgeValue.Dot -> "New"
        is WeaveBadgeValue.Count -> when {
            count <= 0 -> ""
            count > Weave.metrics.badgeMaxCount -> "${Weave.metrics.badgeMaxCount}+ new"
            else -> "$count new"
        }
    }

/** Which way a sorted column or list runs: smallest first, or largest first. */
public enum class WeaveSortDirection { Ascending, Descending }
