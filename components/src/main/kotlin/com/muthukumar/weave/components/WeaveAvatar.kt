package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.text.CharCategory

/** How big a [WeaveAvatar] is. Each size is a `size.avatar` token, so avatars line up with the rows they sit in. */
public enum class WeaveAvatarSize {
    /** 24dp: a dense comment thread or a stack of faces. */
    Xs,

    /** 32dp: a one-line row. */
    Sm,

    /** 40dp: the default — a two-line row, a card header. */
    Md,

    /** 56dp: a profile header or a card hero. */
    Lg,

    /** 80dp: the hero of a profile screen. */
    Xl,
}

/**
 * Where a person stands: the dot on the rim of a [WeaveAvatar].
 *
 * The dot's colour alone never carries the meaning for a reader who cannot tell red from green, so TalkBack reads the
 * word after the name and, on screen, keep the state in words somewhere near the avatar (a row subtitle is enough).
 */
public enum class WeavePresence {
    /** Nothing shown: presence is unknown or not shared. */
    None,

    /** Online now: a `success` dot. */
    Online,

    /** Away for a while: a `warning` dot. */
    Away,

    /** Busy, do not interrupt: a `danger` dot. */
    Busy,

    /** Offline: a `borderStrong` dot. */
    Offline,
}

/**
 * A round avatar: the person's picture, or their initials on the theme's brand colour. Use it wherever one person or
 * team is named — a row, a card header, a profile, a comment.
 *
 * The initials are the first letters of the first and the last word ("Ada Byron Lovelace" reads A and L), taken by
 * grapheme so an emoji or a joined script is never cut in half. Their size is a fraction of the circle, not of the
 * reader's text size: a 2.0 font scale enlarges the words around the avatar and leaves the monogram inside its
 * circle. A name with no words at all draws a person icon.
 *
 * [presence] rings a small dot on the rim, and the gap between the dot and the picture is cut out of the avatar, so
 * it shows whatever the avatar sits on — the page, a card, a picture — rather than a page-coloured ring. TalkBack
 * reads the name once, then the presence word; it never reads the initials.
 *
 * [onEdit] hangs a small camera button on the rim (the presence dot moves to the other side), with a 48dp touch
 * target of its own. The button is 16dp across, so it reads well from [WeaveAvatarSize.Md] up: on [WeaveAvatarSize.Xs]
 * and [WeaveAvatarSize.Sm] it covers most of the picture, so use a plain avatar there instead.
 *
 * Don't use it for a group of people — that is a stack of avatars, or [WeaveBadgedBox] over one of them when a badge
 * counts.
 *
 * @param name the person's or team's name: the source of the initials and of what TalkBack reads.
 * @param modifier applied to the avatar; its size is the size below.
 * @param size the diameter, from `Weave.size.avatar`; [WeaveAvatarSize.Md] by default.
 * @param picture an optional loaded picture, cropped to its centre; it cross-fades in over the initials when it
 *   arrives late.
 * @param color the ground behind the initials; the initials take the theme's text or background colour, whichever
 *   reads better on it. Pass a `paletteColor` to tell people apart by colour.
 * @param presence where the person stands, shown as a ringed dot on the rim; [WeavePresence.None] by default.
 * @param onEdit a callback for a camera button on the rim that changes the picture; null (the default) draws no
 *   button.
 */
@WeaveComponent(
    WeaveCategory.Display,
    since = "0.1.0",
    keywords = ["avatar", "profile photo", "initials", "monogram", "presence", "online", "user picture"],
)
@WeaveChanged(
    "0.2.0",
    "Always a circle and sized by WeaveAvatarSize; adds a presence dot and a change-photo button; the initials no " +
        "longer grow with the font scale.",
)
@Composable
public fun WeaveAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: WeaveAvatarSize = WeaveAvatarSize.Md,
    picture: Painter? = null,
    color: Color = Weave.colors.brand,
    presence: WeavePresence = WeavePresence.None,
    onEdit: (() -> Unit)? = null,
) {
    Avatar(name, modifier, avatarDiameter(size), avatarInitialsRole(size), picture, color, presence, onEdit)
}

/**
 * [WeaveAvatar] at an exact diameter in dp, kept so a caller that measures its own size (a bar, a slot that hands
 * down a dp) still compiles.
 *
 * @param name the person's or team's name.
 * @param modifier applied to the avatar.
 * @param size the diameter in dp; the nearest [WeaveAvatarSize] is the one to move to.
 * @param picture an optional loaded picture.
 * @param color the ground behind the initials.
 * @param presence where the person stands.
 * @param onEdit a callback for the change-photo button; null draws no button.
 */
@WeaveComponent(
    WeaveCategory.Display,
    since = "0.1.0",
    keywords = ["avatar", "profile photo", "initials", "monogram", "presence", "online", "user picture"],
)
@Deprecated(
    message = "The avatar is sized by WeaveAvatarSize now: Xs 24, Sm 32, Md 40, Lg 56, Xl 80 dp. Pass the nearest one.",
    replaceWith = ReplaceWith(
        "WeaveAvatar(name, modifier, WeaveAvatarSize.Md, picture, color, presence, onEdit)",
        "com.muthukumar.weave.components.WeaveAvatarSize",
    ),
)
@Composable
public fun WeaveAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp,
    picture: Painter? = null,
    color: Color = Weave.colors.brand,
    presence: WeavePresence = WeavePresence.None,
    onEdit: (() -> Unit)? = null,
) {
    Avatar(name, modifier, size, avatarInitialsRole(size), picture, color, presence, onEdit)
}

/** The one avatar behind both overloads: sized by its diameter, so a dp and an enum land on the same drawing. */
@Composable
private fun Avatar(
    name: String,
    modifier: Modifier,
    diameter: Dp,
    initialsRole: TextStyle,
    picture: Painter?,
    color: Color,
    presence: WeavePresence,
    onEdit: (() -> Unit)?,
) {
    val c = Weave.colors
    // Whichever of the theme's text and background colours reads better on the fill.
    val ink = if (contrast(c.background, color) >= contrast(c.text, color)) c.background else c.text
    val dot = diameter * PRESENCE_FILL
    val ring = Weave.stroke.emphasis
    // The 45° point of the rim, where a dot or a button straddles the edge of the circle.
    val inset = diameter * RIM_POINT
    val shown = presence != WeavePresence.None
    // The dot sits at the bottom-end, or at the top-end while the camera button takes the bottom-end.
    val dotAtTop = onEdit != null
    // The last dot drawn stays on screen while it fades out, so its colour never changes to nothing mid-fade.
    val lastPresence = remember { LastPresence() }
    if (shown) lastPresence.value = presence
    val description = avatarDescription(name, presence)
    Layout(
        modifier = modifier.size(diameter),
        content = {
            AvatarFace(
                initials = weaveAvatarInitials(name),
                role = initialsRole,
                diameter = diameter,
                picture = picture,
                ground = color,
                ink = ink,
                description = description,
                hole = if (shown) {
                    Offset(diameter.value - inset.value, if (dotAtTop) inset.value else diameter.value - inset.value)
                } else {
                    null
                },
                holeRadius = dot / 2 + ring,
            )
            // A box of its own, so the layout below always has this child to measure, dot or no dot.
            Box {
                // The dot arrives from 80% with a fade; the surface below it fades the colour when the presence changes.
                AnimatedVisibility(
                    visible = shown,
                    enter = fadeIn(Weave.motion.enter()) + scaleIn(Weave.motion.snappy(), initialScale = PRESENCE_START_SCALE),
                    exit = fadeOut(Weave.motion.enter()) + scaleOut(Weave.motion.snappy(), targetScale = PRESENCE_START_SCALE),
                ) {
                    PresenceDot(lastPresence.value, dot)
                }
            }
            if (onEdit != null) EditButton(onEdit)
        },
    ) { measurables, constraints ->
        // A caller that stretches one side still gets a circle.
        val diameterPx = minOf(constraints.maxWidth, constraints.maxHeight)
        val face = measurables[0].measure(Constraints.fixed(diameterPx, diameterPx))
        // The dot is always composed; the camera button only when there is one to show.
        val presencePx = measurables[1].measure(Constraints())
        val edit = measurables.getOrNull(2)?.measure(Constraints())
        layout(diameterPx, diameterPx) {
            face.place(0, 0)
            placeOnRim(presencePx, diameterPx, top = dotAtTop)
            if (edit != null) placeOnRim(edit, diameterPx, top = false)
        }
    }
}

/** The picture, the initials or the person icon, in one circle — with the presence dot's gap cut out of it. */
@Composable
private fun AvatarFace(
    initials: String,
    role: TextStyle,
    diameter: Dp,
    picture: Painter?,
    ground: Color,
    ink: Color,
    description: String,
    hole: Offset?,
    holeRadius: Dp,
) {
    // One node says the name: the initials and the picture are silent, so a screen reader reads the person once.
    val spoken = Modifier.clearAndSetSemantics {
        if (description.isNotEmpty()) contentDescription = description
    }
    val cut = if (hole == null) Modifier else Modifier.avatarCut(hole, holeRadius, Weave.colors.background)
    WeaveSurface(
        spoken.then(cut),
        shape = Weave.shapes.round,
        ground = ground,
        contentColor = ink,
        contentAlignment = Alignment.Center,
    ) {
        if (initials.isEmpty()) {
            WeaveIcon(Weave.icons.user, contentDescription = null, size = diameter * FALLBACK_ICON_FILL)
        } else {
            Initials(initials, role, diameter)
        }
        // A picture that arrives late cross-fades in over the initials instead of covering them in one frame.
        Crossfade(
            targetState = picture,
            modifier = Modifier.fillMaxSize(),
            animationSpec = Weave.motion.enter(),
            label = "weave-avatar-picture",
        ) { shown ->
            if (shown != null) {
                Image(
                    painter = shown,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

/**
 * The monogram: the theme's letters at a fraction of the circle.
 *
 * The density of these two letters is scaled so the role's own size lands at [INITIALS_SCALE] of the diameter, and
 * the font scale is set to 1, so a reader who enlarges text enlarges the words around the avatar and never pushes the
 * monogram out of its circle. Letters that are still too wide (a Tamil conjunct, two emoji) are scaled down to fit.
 */
@Composable
private fun Initials(text: String, role: TextStyle, diameter: Dp) {
    val density = LocalDensity.current
    // A role's size in sp is its height in dp at font scale 1, so this is pure token arithmetic.
    val scale = if (role.fontSize.value > 0f) diameter.value * INITIALS_SCALE / role.fontSize.value else 1f
    CompositionLocalProvider(LocalDensity provides Density(density.density * scale, fontScale = 1f)) {
        WeaveText(text, Modifier.fitInitials(diameter), style = role, maxLines = 1)
    }
}

/** Measures the monogram at its full width, never cut, and draws it smaller when that is too wide for [diameter]. */
private fun Modifier.fitInitials(diameter: Dp): Modifier = this.layout { measurable, constraints ->
    val letters = measurable.measure(Constraints())
    // Measured against the circle it is in: the density in here is the letters' own.
    val room = minOf(constraints.maxWidth.toFloat(), diameter.toPx()) * INITIALS_MAX_WIDTH
    val fit = if (letters.width > room) room / letters.width else 1f
    layout(minOf(letters.width, constraints.maxWidth), minOf(letters.height, constraints.maxHeight)) {
        letters.placeWithLayer((minOf(letters.width, constraints.maxWidth) - letters.width) / 2, (minOf(letters.height, constraints.maxHeight) - letters.height) / 2) {
            scaleX = fit
            scaleY = fit
        }
    }
}

/** Where a person stands: a dot in the gap cut out of the avatar. Its colour fades when the presence changes. */
@Composable
private fun PresenceDot(presence: WeavePresence, size: Dp) {
    val c = Weave.colors
    val ground = when (presence) {
        WeavePresence.Online -> c.success
        WeavePresence.Away -> c.warning
        WeavePresence.Busy -> c.danger
        WeavePresence.None, WeavePresence.Offline -> c.borderStrong
    }
    WeaveSurface(Modifier.size(size), shape = Weave.shapes.round, ground = ground) {}
}

/** The camera button: a small circle in a 48dp target, so its tap area is never cut by the avatar it hangs on. */
@Composable
private fun EditButton(onEdit: () -> Unit) {
    val c = Weave.colors
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(Weave.size.touchMin)
            .semantics { contentDescription = CHANGE_PHOTO }
            .weaveInteractive(WeaveAction.Click(onEdit), source),
        contentAlignment = Alignment.Center,
    ) {
        WeaveSurface(
            Modifier.size(Weave.size.iconXs + Weave.space.space05 + Weave.space.space05),
            shape = Weave.shapes.round,
            ground = c.surfaceRaised,
            contentColor = c.text,
            contentAlignment = Alignment.Center,
            interaction = remember(source) { WeaveInteraction(source, WeaveIndication.PressScale) },
        ) {
            WeaveIcon(Weave.icons.camera, contentDescription = null, size = Weave.size.iconXs)
        }
    }
}

/**
 * Cuts a transparent circle out of everything drawn under this modifier, so the gap round the presence dot shows the
 * ground the avatar sits on (a page, a card, a picture) rather than a page-coloured ring.
 */
private fun Modifier.avatarCut(hole: Offset, radius: Dp, mask: Color): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val x = Dp(hole.x).toPx()
        val y = Dp(hole.y).toPx()
        drawCircle(
            // The colour is dropped by Clear: it only says which pixels of the layer go away.
            color = mask,
            radius = radius.toPx(),
            center = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, y),
            blendMode = BlendMode.Clear,
        )
    }

/** Centres a small overlay on the rim's 45° point, at the bottom-end or the top-end, mirrored in right-to-left. */
private fun Placeable.PlacementScope.placeOnRim(overlay: Placeable, diameter: Int, top: Boolean) {
    val inset = (diameter * RIM_POINT).roundToInt()
    overlay.placeRelative(
        x = diameter - inset - overlay.width / 2,
        y = if (top) inset - overlay.height / 2 else diameter - inset - overlay.height / 2,
    )
}

/** The last presence drawn, so the dot keeps its colour while it fades out. */
private class LastPresence {
    var value: WeavePresence = WeavePresence.None
}

/** What TalkBack reads: the name once, then the presence word when there is one. */
private fun avatarDescription(name: String, presence: WeavePresence): String {
    val person = name.trim()
    val state = presence.label
    return when {
        person.isEmpty() -> state
        state.isEmpty() -> person
        else -> "$person, $state"
    }
}

/** The presence word, as TalkBack reads it after the name. */
internal val WeavePresence.label: String
    get() = when (this) {
        WeavePresence.None -> ""
        WeavePresence.Online -> "Online"
        WeavePresence.Away -> "Away"
        WeavePresence.Busy -> "Busy"
        WeavePresence.Offline -> "Offline"
    }

/**
 * The initials of [name]: the first grapheme of its first and its last word, uppercased ("Ada Byron Lovelace" -> AL).
 * Brackets and other punctuation before a word are skipped. Empty when the name has no letters at all (nothing, "...",
 * a phone number), which draws a person icon instead.
 */
internal fun weaveAvatarInitials(name: String): String {
    val words = name.split(WHITESPACE).map { word -> word.trimStart { it.category in PUNCTUATION } }.filter { it.isNotEmpty() }
    // An emoji is a pair of surrogates or a symbol; digits and a "+" alone are a number, not a name.
    if (words.none { word -> word.any { it.isLetter() || it.isSurrogate() || it.category == CharCategory.OTHER_SYMBOL } }) return ""
    val first = words.first().firstGrapheme()
    if (words.size == 1) return first.uppercase()
    return (first + words.last().firstGrapheme()).uppercase()
}

/**
 * The first grapheme cluster of this word: a joined emoji is one letter, never half of one, and an Indic conjunct keeps
 * its letters together — the platform's iterator stops after the virama, so the letter a joining mark points at is
 * taken with it and "க்ஷ" is one letter rather than "க்" and a leftover "ஷ".
 */
private fun String.firstGrapheme(): String {
    val boundary = BreakIterator.getCharacterInstance(Locale.ROOT)
    boundary.setText(this)
    var end = boundary.next()
    if (end == BreakIterator.DONE) return ""
    while (end < length && joinsForward(this[end - 1]) && this[end].isLetter()) {
        boundary.setText(substring(end))
        val next = boundary.next()
        end += if (next == BreakIterator.DONE) length - end else next
    }
    return substring(0, end)
}

/**
 * A mark that joins the letter after it: the virama of each Indic script ("்", "्"). A vowel sign or an accent belongs to
 * the letter before it, so "மீனா" starts with "மீ" and a decomposed "é" stays one letter.
 */
private fun joinsForward(c: Char): Boolean = c in VIRAMAS

private const val VIRAMAS: String = "\u094D\u09CD\u0A4D\u0ACD\u0B4D\u0BCD\u0C4D\u0CCD\u0D4D\u0DCA"

private val PUNCTUATION = setOf(
    CharCategory.START_PUNCTUATION, CharCategory.END_PUNCTUATION, CharCategory.INITIAL_QUOTE_PUNCTUATION,
    CharCategory.FINAL_QUOTE_PUNCTUATION, CharCategory.DASH_PUNCTUATION, CharCategory.CONNECTOR_PUNCTUATION,
    CharCategory.OTHER_PUNCTUATION,
)

private val WHITESPACE = Regex("\\s+")

/** WCAG contrast ratio of two opaque colours. */
private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/** The token diameter of a size. */
@Composable
@ReadOnlyComposable
private fun avatarDiameter(size: WeaveAvatarSize): Dp = when (size) {
    WeaveAvatarSize.Xs -> Weave.size.avatarXs
    WeaveAvatarSize.Sm -> Weave.size.avatarSm
    WeaveAvatarSize.Md -> Weave.size.avatarMd
    WeaveAvatarSize.Lg -> Weave.size.avatarLg
    WeaveAvatarSize.Xl -> Weave.size.avatarXl
}

/** The type role of the monogram: the largest face sets it in title, the others in titleSmall. */
@Composable
@ReadOnlyComposable
private fun avatarInitialsRole(size: WeaveAvatarSize): TextStyle = avatarInitialsRole(avatarDiameter(size))

/** The type role of the monogram at [diameter] (never `label`: Tide spaces it out, "A L"), so the dp overload draws what its nearest enum size draws. */
@Composable
@ReadOnlyComposable
private fun avatarInitialsRole(diameter: Dp): TextStyle = when {
    diameter < Weave.size.avatarXl -> Weave.type.titleSmall
    else -> Weave.type.title
}

/** The monogram's text size as a fraction of the diameter: two letters stay clear of the presence dot. */
private const val INITIALS_SCALE: Float = 0.4f

/** The widest the monogram may be, as a fraction of the diameter: wider letters are drawn smaller. */
private const val INITIALS_MAX_WIDTH: Float = 0.72f

/** The person icon that stands in for a name with no words, as a fraction of the diameter. */
private const val FALLBACK_ICON_FILL: Float = 0.5f

/** The presence dot's diameter as a fraction of the avatar's. */
private const val PRESENCE_FILL: Float = 0.25f

/** The 45° point of a circle sits this much of the diameter in from its box's corner: where a rim overlay hangs. */
private const val RIM_POINT: Float = 0.1464f

/** The presence dot starts this much smaller than full size when it arrives: a small pop, not a zoom. */
private const val PRESENCE_START_SCALE: Float = 0.8f

/** The camera button's description; it is the only thing the button says. */
private const val CHANGE_PHOTO: String = "Change photo"

@Preview
@Composable
private fun WeaveAvatarPreview() {
    WeavePreview { WeaveAvatar("Ada Lovelace") }
}

@Preview
@Composable
private fun WeaveAvatarSizesPreview() {
    WeavePreview {
        Row {
            for (size in WeaveAvatarSize.entries) WeaveAvatar("Ada Lovelace", size = size)
        }
    }
}

@Preview
@Composable
private fun WeaveAvatarPresencePreview() {
    WeavePreview {
        Row {
            WeaveAvatar("Ada Lovelace", presence = WeavePresence.Online)
            WeaveAvatar("Grace Hopper", presence = WeavePresence.Busy)
        }
    }
}

@Preview
@Composable
private fun WeaveAvatarEditPreview() {
    WeavePreview { WeaveAvatar("Ada Lovelace", size = WeaveAvatarSize.Lg, onEdit = {}) }
}