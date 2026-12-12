package com.muthukumar.weave

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Icon roles: the only icons shared components and apps use, read as `Weave.icons.add`.
 * Every theme supplies a vector for every role. Themes use [Default] (Lucide, 1.75 stroke) unless their
 * tokens set `"style": {"icons": "custom"}`, in which case the theme module defines
 * `internal val <App>Icons: WeaveIcons = WeaveIcons.Default.copy(add = …)` with its own vectors.
 *
 * Vectors are drawn in black on a 24 grid; tint them with the icon component, never in the vector.
 */
@Immutable
public data class WeaveIcons(
    /** Create something new (plus). */
    val add: ImageVector,
    /** Decrease or remove one (minus). */
    val minus: ImageVector,
    /** Close a sheet, dialog or search (x). */
    val close: ImageVector,
    /** Navigate back (arrow left). */
    val back: ImageVector,
    /** Selected, done or confirmed (check mark). */
    val check: ImageVector,
    /** Overflow actions (horizontal ellipsis). */
    val more: ImageVector,
    /** Search. */
    val search: ImageVector,
    /** Delete (trash). */
    val delete: ImageVector,
    /** Edit (pencil). */
    val edit: ImageVector,
    /** Drill in / disclosure (chevron right). */
    val chevron: ImageVector,
    /** Expand or open a dropdown (chevron down). */
    val chevronDown: ImageVector,
    /** Sort order (up and down arrows). */
    val sort: ImageVector,
    /** Share. */
    val share: ImageVector,
    /** Copy to the clipboard. */
    val copy: ImageVector,
    /** Settings (cog). */
    val settings: ImageVector,
    /** Information. */
    val info: ImageVector,
    /** Warning (triangle). */
    val warning: ImageVector,
    /** Opens outside the app (external link). */
    val external: ImageVector,
    /** Locked or private. */
    val lock: ImageVector,
    /** Public or web (globe). */
    val globe: ImageVector,
    /** A date. */
    val calendar: ImageVector,
    /** A time. */
    val clock: ImageVector,
    /** Voice input (microphone). */
    val mic: ImageVector,
    /** Send. */
    val send: ImageVector,
    /** Stop a running action (square). */
    val stop: ImageVector,
    /** Attach a file (paperclip). */
    val attach: ImageVector,
    /** Take a photo (camera). */
    val camera: ImageVector,
    /** A picture or the photo library. */
    val photo: ImageVector,
    /** A document. */
    val file: ImageVector,
    /** Pin to the top. */
    val pin: ImageVector,
    /** Archive. */
    val archive: ImageVector,
    /** Refresh or retry. */
    val refresh: ImageVector,
    /** A link. */
    val link: ImageVector,
    /** Open navigation (three lines). */
    val menu: ImageVector,
    /** Positive feedback. */
    val thumbsUp: ImageVector,
    /** Negative feedback. */
    val thumbsDown: ImageVector,
    /** Collapse or move up (chevron up). */
    val chevronUp: ImageVector,
    /** Go on to the next step (arrow right). */
    val forward: ImageVector,
    /** Filter a list. */
    val filter: ImageVector,
    /** A tag or label. */
    val tag: ImageVector,
    /** A folder or collection. */
    val folder: ImageVector,
    /** A favourite. */
    val star: ImageVector,
    /** Notifications and reminders. */
    val bell: ImageVector,
    /** Past activity or earlier versions. */
    val history: ImageVector,
    /** Bring something back (restore, undo a change). */
    val restore: ImageVector,
    /** A person or the account. */
    val user: ImageVector,
    /** Sign out. */
    val signOut: ImageVector,
    /** Email. */
    val mail: ImageVector,
    /** Show what is hidden (a password). */
    val visible: ImageVector,
    /** Hide what is shown (a password). */
    val hidden: ImageVector,
    /** Download or import. */
    val download: ImageVector,
    /** Upload or export. */
    val upload: ImageVector,
    /** No connection, or not synced. */
    val offline: ImageVector,
) {
    public companion object {
        /** Weave's default set (Lucide, ISC licence). */
        public val Default: WeaveIcons by lazy { weaveDefaultIcons() }
    }
}
