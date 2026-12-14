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
 * The five `…Filled` roles draw the same shape solid, so a chosen like, favourite, save or vote needs no second
 * icon set; a theme with its own icons may leave them out, and they fall back to the outline drawing.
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
    /** A like or favourite, not chosen yet (outline heart). */
    val heart: ImageVector,
    /** Save something to read later (outline bookmark). */
    val bookmark: ImageVector,
    /** Open or write the comment thread on a post. */
    val comment: ImageVector,
    /** Reply to a comment or a message. */
    val reply: ImageVector,
    /** Repost or forward a post to your own feed. */
    val repost: ImageVector,
    /** Mention someone in what you are writing. */
    val mention: ImageVector,
    /** A topic tag or a channel name. */
    val hash: ImageVector,
    /** Add a reaction to a message. */
    val reaction: ImageVector,
    /** Insert a picture into what you are writing. */
    val image: ImageVector,
    /** Insert or record a video. */
    val video: ImageVector,
    /** Start playback. */
    val play: ImageVector,
    /** Pause playback. */
    val pause: ImageVector,
    /** Sound is on; tap to mute. */
    val volume: ImageVector,
    /** A place or address on a map. */
    val mapPin: ImageVector,
    /** Scan or show a QR code. */
    val qrCode: ImageVector,
    /** Unlock with the fingerprint sensor. */
    val fingerprint: ImageVector,
    /** Sign in with face recognition. */
    val face: ImageVector,
    /** An API key or an access key. */
    val key: ImageVector,
    /** Protected, verified or private. */
    val shield: ImageVector,
    /** A payment method or the wallet balance. */
    val wallet: ImageVector,
    /** A bank card. */
    val card: ImageVector,
    /** An invoice or a receipt. */
    val receipt: ImageVector,
    /** A value that is rising. */
    val trendUp: ImageVector,
    /** A value that is falling. */
    val trendDown: ImageVector,
    /** Money or data coming in. */
    val incoming: ImageVector,
    /** Money or data going out. */
    val outgoing: ImageVector,
    /** Show figures as a bar chart. */
    val chartBar: ImageVector,
    /** Show figures as a pie chart. */
    val chartPie: ImageVector,
    /** Show the items as a list. */
    val list: ImageVector,
    /** Show the items in a grid. */
    val grid: ImageVector,
    /** Show the items on a board of columns. */
    val board: ImageVector,
    /** A countdown or a stopwatch. */
    val timer: ImageVector,
    /** Flag something for review, or report it. */
    val flag: ImageVector,
    /** An operation that finished well. */
    val success: ImageVector,
    /** An operation that failed. */
    val error: ImageVector,
    /** Something needs attention. */
    val alert: ImageVector,
    /** An operation that has not finished yet. */
    val pending: ImageVector,
    /** Synced to the cloud. */
    val cloud: ImageVector,
    /** Not synced, as a sync status (the plain "offline" role is for connectivity). */
    val cloudOff: ImageVector,
    /** Light appearance. */
    val sun: ImageVector,
    /** Dark appearance. */
    val moon: ImageVector,
    /** Follow the device's appearance. */
    val system: ImageVector,
    /** A shell or a command-line session. */
    val terminal: ImageVector,
    /** Code, or inline code in text. */
    val code: ImageVector,
    /** An assistant or a bot. */
    val bot: ImageVector,
    /** Generate something with AI, or mark something new. */
    val sparkles: ImageVector,
    /** A group of people or the members list. */
    val users: ImageVector,
    /** Invite or add a person. */
    val userPlus: ImageVector,
    /** Sign in to an account. */
    val signIn: ImageVector,
    /** A connection or an integration. */
    val plug: ImageVector,
    /** Adjust filters or settings with sliders. */
    val sliders: ImageVector,
    /** Drag to reorder an item. */
    val dragHandle: ImageVector,
    /** Make something full screen. */
    val expand: ImageVector,
    /** Leave full screen. */
    val collapse: ImageVector,
    /** Zoom in on the content. */
    val zoomIn: ImageVector,
    /** Zoom out of the content. */
    val zoomOut: ImageVector,
    /** Undo the last change. */
    val undo: ImageVector,
    /** Redo a change that was undone. */
    val redo: ImageVector,
    /** Bold text in the editor. */
    val bold: ImageVector,
    /** Italic text in the editor. */
    val italic: ImageVector,
    /** Strike text through in the editor. */
    val strikethrough: ImageVector,
    /** A numbered list. */
    val listOrdered: ImageVector,
    /** A checklist of tasks. */
    val listChecks: ImageVector,
    /** Quote someone's words. */
    val quote: ImageVector,
    /** A heading in the text. */
    val heading: ImageVector,
    /** Show the keyboard, or mark a keyboard shortcut. */
    val keyboard: ImageVector,
    /** The Command key in a shortcut. */
    val command: ImageVector,
    /** Help, or how something works. */
    val help: ImageVector,
    /** An award or a milestone reached. */
    val award: ImageVector,
    /** Trending, or a run of days. */
    val flame: ImageVector,
    /** A goal or a target. */
    val target: ImageVector,
    /** Stacked layers or grouping. */
    val layers: ImageVector,
    /** An inbox of incoming items. */
    val inbox: ImageVector,
    /** Call a phone number. */
    val phone: ImageVector,
    /** Move up a level, or rise. */
    val arrowUp: ImageVector,
    /** Move down a level, or fall. */
    val arrowDown: ImageVector,
    /** Show or hide a side panel. */
    val panel: ImageVector,
    /** Compare two versions. */
    val diff: ImageVector,
    /** Crop a picture. */
    val crop: ImageVector,
    /** Rotate a picture clockwise. */
    val rotate: ImageVector,
    /** Colours, or a theme. */
    val palette: ImageVector,
    /** Delete the character before the cursor. */
    val backspace: ImageVector,
    /** A like or favourite that is chosen (filled). Defaults to [heart], for a theme with its own icon set. */
    val heartFilled: ImageVector = heart,
    /** A favourite that is chosen (filled). Defaults to [star], for a theme with its own icon set. */
    val starFilled: ImageVector = star,
    /** Saved to read later (filled). Defaults to [bookmark], for a theme with its own icon set. */
    val bookmarkFilled: ImageVector = bookmark,
    /** Positive feedback that is given (filled). Defaults to [thumbsUp], for a theme with its own icon set. */
    val thumbsUpFilled: ImageVector = thumbsUp,
    /** Negative feedback that is given (filled). Defaults to [thumbsDown], for a theme with its own icon set. */
    val thumbsDownFilled: ImageVector = thumbsDown,
) {
    public companion object {
        /** Weave's default set (Lucide, ISC licence). */
        public val Default: WeaveIcons by lazy { weaveDefaultIcons() }
    }
}
