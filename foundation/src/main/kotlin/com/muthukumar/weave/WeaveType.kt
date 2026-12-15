package com.muthukumar.weave

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle

/** Text styles by role. Never build a TextStyle or set fontSize in app code; pick a role. */
@Immutable
public data class WeaveType(
    /** The largest text on a screen: hero titles. */
    val display: TextStyle,
    /** Screen titles. */
    val headline: TextStyle,
    /** Section, sheet and dialog titles. */
    val title: TextStyle,
    /** Card and group titles. */
    val titleSmall: TextStyle,
    /** Default reading text. */
    val body: TextStyle,
    /** Emphasised body: row titles, button labels. */
    val bodyStrong: TextStyle,
    /** Supporting text slightly smaller than body. */
    val callout: TextStyle,
    /** Field labels, chips, tabs. */
    val label: TextStyle,
    /** Timestamps and fine print. */
    val caption: TextStyle,
    /** Small uppercase section eyebrows. */
    val overline: TextStyle,
    /** Code, IDs and figures in monospace. */
    val mono: TextStyle,
    /** A big standalone number (a total, a count). */
    val numeral: TextStyle,
    /** A figure in a table or a row: a KPI value, an amount header, timer digits. Tabular, one step below [numeral]. */
    val figure: TextStyle,
    /** Long-form reading text (documents, summaries). Same as [body] unless a theme sets it, e.g. a serif. */
    val prose: TextStyle,
    /** A large monospace value: an account, card or ID number that is the record's hero. */
    val code: TextStyle,
)
