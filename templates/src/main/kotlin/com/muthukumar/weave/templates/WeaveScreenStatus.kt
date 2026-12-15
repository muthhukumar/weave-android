package com.muthukumar.weave.templates

/** What a whole screen is doing. Every template takes one and shows the matching part; the app only sets the value. */
public enum class WeaveScreenStatus {
    /** The first load: skeletons in the shape of the content. */
    Loading,

    /** There is something to show. */
    Content,

    /** Loaded, and there is nothing yet. */
    Empty,

    /** Loading failed; the screen offers to try again. */
    Error,

    /** No connection: what was loaded before stays readable, with a word about it. */
    Offline,
}
