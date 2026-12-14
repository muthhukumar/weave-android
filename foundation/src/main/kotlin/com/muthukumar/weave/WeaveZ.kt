package com.muthukumar.weave

/**
 * Local drawing order inside one layout, for `Modifier.zIndex`. Overlays order by their own window, so this
 * is only for content that must rise above its siblings: a sticky header, a lifted row, an inline panel.
 */
public object WeaveZ {
    /** Ordinary content. */
    public const val content: Float = 0f
    /** Content that lifts a step above its neighbours: a raised card over a row. */
    public const val raised: Float = 1f
    /** A sticky header or footer that content scrolls under. */
    public const val sticky: Float = 2f
    /** A panel drawn inside the layout instead of in a window: a dropdown, a context menu. */
    public const val inlineOverlay: Float = 3f
    /** The item the finger holds. */
    public const val dragging: Float = 4f
}
