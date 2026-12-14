package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive

/** How many faces a [WeaveAvatarStack] draws, and what its overflow tile says. */
@Immutable
internal data class AvatarStackCount(val facesShown: Int, val overflow: Int)

/**
 * The counting of a [WeaveAvatarStack]: [max] faces at most, tile included, and the tile counts whoever the
 * faces do not. A total smaller than the names, a max of zero or less, and an empty list are all read
 * as something sensible — never a negative tile and never "+0". When exactly one person would hide
 * behind the tile, that person's face takes the tile's place instead of a lonely "+1".
 */
internal fun avatarStackCount(namesSize: Int, total: Int, max: Int): AvatarStackCount {
    val named = namesSize.coerceAtLeast(0)
    val effectiveTotal = if (total < 0) named else total
    val slots = max.coerceAtLeast(1)
    if (named == 0) {
        return if (effectiveTotal <= 0) AvatarStackCount(0, 0) else AvatarStackCount(0, effectiveTotal)
    }
    if (effectiveTotal > slots) {
        // A tile is needed, and it counts everyone the faces do not show. Reserving its slot leaves at
        // least two for it, so a "+1" tile never stands where a named face could have stood.
        return if (named >= slots) {
            val faces = slots - 1
            AvatarStackCount(faces, effectiveTotal - faces)
        } else {
            AvatarStackCount(named, effectiveTotal - named)
        }
    }
    if (named > slots) {
        // More names than the total admits: show the faces that fit and no tile.
        return AvatarStackCount(slots, 0)
    }
    return AvatarStackCount(named, (effectiveTotal - named).coerceAtLeast(0))
}

/** The overflow tile's words: "+999" fits one tile, and anything larger reads "999+". */
internal fun avatarStackOverflowText(count: Int): String = when {
    count <= 0 -> ""
    count > MAX_TILE_COUNT -> "$MAX_TILE_COUNT+"
    else -> "+$count"
}

/**
 * What TalkBack reads for a whole stack: the first two names that have words, then the rest counted
 * against [total] — "Ana", "Ana and Ben", "Ana, Ben and 5 others". Blank names are never read as
 * silence; they fall into the count of others.
 */
internal fun avatarStackDescription(names: List<String>, total: Int): String {
    val spoken = names.map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_SPOKEN_NAMES)
    val effectiveTotal = if (total < 0) names.size else total
    val others = (effectiveTotal - spoken.size).coerceAtLeast(0)
    if (spoken.isEmpty()) {
        return when (others) {
            0 -> ""
            1 -> "1 other"
            else -> "$others others"
        }
    }
    val othersText = when (others) {
        0 -> null
        1 -> "1 other"
        else -> "$others others"
    }
    return when {
        othersText == null && spoken.size == 1 -> spoken[0]
        othersText == null -> "${spoken[0]} and ${spoken[1]}"
        spoken.size == 1 -> "${spoken[0]} and $othersText"
        else -> "${spoken[0]}, ${spoken[1]} and $othersText"
    }
}

/**
 * A group of people as overlapping faces: the first person first (at the right in right-to-left) and on
 * top, so their face is whole, each next face tucked under the one before it. The gap between faces is
 * not a painted ring — the rim of the face underneath is cut away where the face over it sits, so the
 * gap shows whatever the stack sits on: the page, a card or a picture. Each face takes a palette
 * colour from its name, so people can be told apart inside the overlap; a picture in [pictures]
 * covers the initials.
 *
 * [max] counts every face including the "+N" tile. The tile reads the people the faces do not show
 * against [total], never "+0"; when the tile is needed beyond [max] it holds at least two people, so
 * it never reads "+1" where a named face could have stood in its slot. Adding or removing a person
 * glides the others with the theme's motion; nothing moves when the stack first appears.
 *
 * TalkBack reads one node for the whole stack — two names at most, then the count against [total]
 * ("Ana, Ben and 5 others"); blank names count among the others. With [onClick] the stack is one
 * button with a 48dp target; without it, it is not tappable.
 *
 * Don't use it for one person — that is [WeaveAvatar].
 *
 * @param names the people shown, first person first; their initials and pictures are theirs.
 * @param modifier applied to the stack.
 * @param pictures a picture per name, by position; a missing or null entry draws the initials.
 * @param size the diameter of every face and of the tile, from `Weave.size.avatar`.
 * @param max the most faces drawn, the overflow tile included; zero or less is read as one.
 * @param total how many people there are in all; by default the names given. A total smaller than the
 *   names, or a negative one, never produces a negative tile.
 * @param onClick makes the whole stack one button; null leaves it untappable.
 */
@WeaveComponent(
    WeaveCategory.Display,
    since = "0.2.0",
    keywords = ["avatar", "stack", "group", "members", "people", "overflow", "followers"],
)
@Composable
public fun WeaveAvatarStack(
    names: List<String>,
    modifier: Modifier = Modifier,
    pictures: List<Painter?> = emptyList(),
    size: WeaveAvatarSize = WeaveAvatarSize.Sm,
    max: Int = 4,
    total: Int = names.size,
    onClick: (() -> Unit)? = null,
) {
    val diameter = stackDiameter(size)
    val step = diameter * (1f - OVERLAP_FRACTION)
    val count = avatarStackCount(names.size, total, max)
    val current = stackEntries(names, pictures, count)
    val description = avatarStackDescription(names, total)
    val interactive = onClick != null && current.isNotEmpty()
    val source = remember { MutableInteractionSource() }

    // Faces that just left stay composed while they fade, at the place they left from.
    val holder = remember { ExitingHolder(current) }
    var pruneTick by remember { mutableStateOf(0) }
    val tick = pruneTick
    val currentKeys = current.map { it.key }.toSet()
    for ((index, entry) in holder.previous.withIndex()) {
        if (entry.key !in currentKeys && holder.exiting.none { it.entry.key == entry.key }) {
            holder.exiting += ExitingFace(entry, index)
        }
    }
    holder.exiting.removeAll { it.entry.key in currentKeys || it.finished }
    holder.previous = current
    val merged = current.toMutableList()
    for (leaving in holder.exiting.sortedBy { it.lastIndex }) {
        merged.add(leaving.lastIndex.coerceIn(0, merged.size), leaving.entry)
    }
    val display = merged
    val targetX = mutableMapOf<Any, Float>()
    current.forEachIndexed { index, entry -> targetX[entry.key] = index * step.value }
    for (leaving in holder.exiting) targetX[leaving.entry.key] = leaving.lastIndex * step.value

    val anims = remember { mutableMapOf<Any, StackAnim>() }
    val started = remember { mutableStateOf(false) }
    SideEffect { started.value = true }
    // Every face's glide exists before the faces compose, in reading order, so a face can follow its neighbour.
    for (entry in display) {
        if (entry.key !in anims) {
            val target = targetX[entry.key] ?: 0f
            val arrives = started.value
            anims[entry.key] = StackAnim(
                initialX = if (arrives) (target - step.value).coerceAtLeast(0f) else target,
                initialAlpha = if (arrives) 0f else 1f,
            )
        }
    }
    val touchMin = Weave.size.touchMin

    val targetWidth = if (current.isEmpty()) 0f else diameter.value + (current.size - 1) * step.value
    val widthState = animateFloatAsState(targetWidth, Weave.motion.snappy(), label = "weave-avatar-stack-width")
    val gap = Weave.stroke.emphasis
    val mask = Weave.colors.background
    @Suppress("UNUSED_EXPRESSION") tick

    var root = modifier.semantics(mergeDescendants = true) {
        if (description.isNotEmpty()) this[SemanticsProperties.ContentDescription] = listOf(description)
    }
    if (interactive) {
        root = root.weaveInteractive(WeaveAction.Click(onClick), source, focusShape = Weave.shapes.pill)
    }

    val policy = MeasurePolicy { measurables, constraints ->
        val diameterPx = diameter.roundToPx()
        val visualWidthPx = widthState.value.dp.roundToPx()
        val touchPx = if (interactive) touchMin.roundToPx() else 0
        val hasFaces = display.isNotEmpty()
        val layoutWidth = if (!hasFaces) {
            0
        } else {
            maxOf(visualWidthPx, touchPx)
        }
        val layoutHeight = if (!hasFaces) {
            0
        } else {
            maxOf(diameterPx, touchPx)
        }
        val width = layoutWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = layoutHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
        val startPad = ((width - visualWidthPx).coerceAtLeast(0)) / 2
        val topPad = (height - diameterPx).coerceAtLeast(0) / 2
        val placeables = measurables.map { it.measure(Constraints.fixed(diameterPx, diameterPx)) }
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                // Faces compose in reverse reading order, so the first person is placed last and lies on top.
                val entry = display[display.size - 1 - index]
                val anim = anims[entry.key] ?: StackAnim(0f, 1f)
                val at = anim.alpha.value.coerceIn(0f, 1f)
                val scale = ENTER_START_SCALE + at * (1f - ENTER_START_SCALE)
                placeable.placeRelativeWithLayer(startPad + anim.x.value.dp.roundToPx(), topPad) {
                    this.alpha = at
                    scaleX = scale
                    scaleY = scale
                }
            }
        }
    }

    Layout(
        modifier = root,
        measurePolicy = policy,
        content = {
            // Reverse reading order: the first person composes last and is drawn on top.
            display.asReversed().forEachIndexed { reverseIndex, entry ->
                val index = display.size - 1 - reverseIndex
                androidx.compose.runtime.key(entry.key) {
                    val target = targetX[entry.key] ?: 0f
                    val anim = anims[entry.key] ?: StackAnim(target, 1f)
                    val neighbour = if (index > 0) anims[display[index - 1].key] else null
                    StackFace(
                        entry = entry,
                        anim = anim,
                        neighbour = neighbour,
                        targetX = target,
                        leaving = entry.key !in currentKeys,
                        diameter = diameter,
                        size = size,
                        gap = gap,
                        mask = mask,
                        onLeft = { leftKey ->
                            anims.remove(leftKey)
                            holder.exiting.removeAll { it.entry.key == leftKey }
                            pruneTick++
                        },
                    )
                }
            }
        },
    )
}

/** One face of the stack — a person's avatar, or the overflow tile — gliding to its place. */
@Composable
private fun StackFace(
    entry: StackEntry,
    anim: StackAnim,
    neighbour: StackAnim?,
    targetX: Float,
    leaving: Boolean,
    diameter: Dp,
    size: WeaveAvatarSize,
    gap: Dp,
    mask: Color,
    onLeft: (Any) -> Unit,
) {
    val motion = Weave.motion
    LaunchedEffect(targetX) { anim.x.animateTo(targetX, motion.snappy()) }
    LaunchedEffect(leaving) {
        if (leaving) {
            anim.alpha.animateTo(0f, motion.enter())
            anim.finished = true
            onLeft(entry.key)
        } else if (anim.alpha.value < 1f) {
            anim.alpha.animateTo(1f, motion.enter())
        }
    }
    val cut = Modifier.clearAndSetSemantics { }.stackCut(anim, neighbour, diameter, gap, mask)
    if (entry.overflowText != null) {
        OverflowTile(entry.overflowText, diameter, size, cut)
    } else {
        WeaveAvatar(
            entry.name,
            cut,
            size = size,
            picture = entry.picture,
            color = Weave.colors.paletteColor(entry.name.hashCode()),
        )
    }
}

/** The "+N" tile: the same circle as a face, in a quiet ground, its words fitted inside like initials. */
@Composable
private fun OverflowTile(text: String, diameter: Dp, size: WeaveAvatarSize, modifier: Modifier) {
    val role = stackInitialsRole(size)
    WeaveSurface(
        modifier.size(diameter),
        shape = Weave.shapes.round,
        ground = Weave.colors.accentSubtle,
        contentColor = Weave.colors.accentText,
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        val density = LocalDensity.current
        val scale = if (role.fontSize.value > 0f) diameter.value * INITIALS_SCALE / role.fontSize.value else 1f
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, fontScale = 1f)) {
            WeaveText(
                text,
                Modifier.clearAndSetSemantics { }.fitTileText(diameter),
                style = role,
                maxLines = 1,
            )
        }
    }
}

/**
 * Cuts the rim of the face under [neighbour] out of this face, so the gap between faces shows whatever
 * the stack sits on rather than a painted ring — the way an avatar cuts the gap round its presence dot.
 * The cut follows both faces while they glide, and mirrors in right-to-left.
 */
private fun Modifier.stackCut(
    ownX: StackAnim,
    neighbourX: StackAnim?,
    diameter: Dp,
    gap: Dp,
    mask: Color,
): Modifier {
    if (neighbourX == null) return this
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val deltaPx = (ownX.x.value - neighbourX.x.value).dp.toPx()
            val logicalCentre = diameter.toPx() * 0.5f - deltaPx
            val centreX = if (layoutDirection == LayoutDirection.Rtl) size.width - logicalCentre else logicalCentre
            drawCircle(
                color = mask,
                radius = (diameter * 0.5f + gap).toPx(),
                center = Offset(centreX, size.height * 0.5f),
                blendMode = BlendMode.Clear,
            )
        }
}

/** Shrinks wide tile words ("+999") to fit the circle, as the monogram does; they never grow with the font scale. */
private fun Modifier.fitTileText(diameter: Dp): Modifier = this.layout { measurable, constraints ->
    val text = measurable.measure(Constraints())
    val room = minOf(constraints.maxWidth.toFloat(), diameter.toPx()) * TILE_MAX_WIDTH
    val fit = if (text.width > room && text.width > 0) room / text.width else 1f
    layout(minOf(text.width, constraints.maxWidth), minOf(text.height, constraints.maxHeight)) {
        text.placeWithLayer((minOf(text.width, constraints.maxWidth) - text.width) / 2, (minOf(text.height, constraints.maxHeight) - text.height) / 2) {
            scaleX = fit
            scaleY = fit
        }
    }
}

private fun Modifier.size(diameter: Dp): Modifier = this.layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixed(diameter.roundToPx(), diameter.roundToPx()))
    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
}

/** The faces to draw for the current names: the first [AvatarStackCount.facesShown] people, then the tile. */
private fun stackEntries(names: List<String>, pictures: List<Painter?>, count: AvatarStackCount): List<StackEntry> {
    val entries = mutableListOf<StackEntry>()
    val occurrences = mutableMapOf<String, Int>()
    names.forEachIndexed { index, name ->
        val occurrence = occurrences.getOrDefault(name, 0)
        occurrences[name] = occurrence + 1
        if (index < count.facesShown) {
            entries += StackEntry(
                key = name to occurrence,
                name = name,
                picture = pictures.getOrNull(index),
                overflowText = null,
            )
        }
    }
    if (count.overflow > 0) {
        entries += StackEntry(
            key = OverflowTileKey,
            name = "",
            picture = null,
            overflowText = avatarStackOverflowText(count.overflow),
        )
    }
    return entries
}

/** One face as drawn now: a person (by name and which of that name this is) or the tile. */
@Immutable
private data class StackEntry(
    val key: Any,
    val name: String,
    val picture: Painter?,
    val overflowText: String?,
)

/** A face that has left the current list, with the place it left from, kept while it fades out. */
private class ExitingFace(val entry: StackEntry, val lastIndex: Int) {
    var finished: Boolean = false
}

/** What the stack remembers between compositions: the last current faces and the ones leaving. */
private class ExitingHolder(current: List<StackEntry>) {
    var previous: List<StackEntry> = current
    val exiting = mutableListOf<ExitingFace>()
}

/** One face's glide: where it stands and how present it is, read in layout and drawing only. */
@androidx.compose.runtime.Stable
private class StackAnim(initialX: Float, initialAlpha: Float) {
    val x = Animatable(initialX)
    val alpha = Animatable(initialAlpha)
    var finished: Boolean = false
}

private object OverflowTileKey

/** The token diameter of a size. */
@Composable
@ReadOnlyComposable
private fun stackDiameter(size: WeaveAvatarSize): Dp = when (size) {
    WeaveAvatarSize.Xs -> Weave.size.avatarXs
    WeaveAvatarSize.Sm -> Weave.size.avatarSm
    WeaveAvatarSize.Md -> Weave.size.avatarMd
    WeaveAvatarSize.Lg -> Weave.size.avatarLg
    WeaveAvatarSize.Xl -> Weave.size.avatarXl
}

/** The type role of a face's monogram, and of the tile: title for the hero size, titleSmall otherwise. */
@Composable
@ReadOnlyComposable
private fun stackInitialsRole(size: WeaveAvatarSize): TextStyle = when (size) {
    WeaveAvatarSize.Xl -> Weave.type.title
    else -> Weave.type.titleSmall
}

private const val MAX_TILE_COUNT: Int = 999
private const val MAX_SPOKEN_NAMES: Int = 2

/** Faces overlap by this share of a diameter. */
private const val OVERLAP_FRACTION: Float = 0.3f

/** The tile's words are set at this share of the diameter, like a monogram. */
private const val INITIALS_SCALE: Float = 0.4f

/** The widest the tile's words may be, as a share of the diameter. */
private const val TILE_MAX_WIDTH: Float = 0.72f

/** A face starts this much smaller when it arrives: a small pop, not a zoom. */
private const val ENTER_START_SCALE: Float = 0.8f

@Preview
@Composable
private fun WeaveAvatarStackPreview() {
    WeavePreview {
        WeaveAvatarStack(listOf("Priya Raman", "Anil Sharma", "Meera Nair", "Kiran Rao"), total = 9)
    }
}

@Preview
@Composable
private fun WeaveAvatarStackSizesPreview() {
    WeavePreview {
        Row {
            WeaveAvatarStack(listOf("Priya Raman", "Anil Sharma"), size = WeaveAvatarSize.Sm)
            WeaveAvatarStack(listOf("Priya Raman", "Anil Sharma"), size = WeaveAvatarSize.Lg)
        }
    }
}
