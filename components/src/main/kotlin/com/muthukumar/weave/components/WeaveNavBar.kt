package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveInteractive

/** One destination of a [WeaveNavBar]. [badge] marks something waiting there; null for nothing. */
@Immutable
public data class WeaveNavItem(val icon: ImageVector, val label: String, val badge: WeaveNavBadge? = null)

/** What a [WeaveNavItem] shows at the corner of its icon. Screen readers hear it after the label. */
@Immutable
public sealed interface WeaveNavBadge {
    /** A dot: something needs a look. */
    public data object Dot : WeaveNavBadge

    /** How many, up to "99+". Zero or less shows nothing. */
    public data class Count(public val value: Int) : WeaveNavBadge
}

/**
 * The bottom navigation bar: a pill slides behind the selected destination. Destinations show icon and
 * label, or icons only when the theme says so (`style.navLabels`: then the bar sits on the background
 * with no divider, as in Quill). Taps do not ripple: the pill moving, with a haptic tick, is the feedback. It collapses away
 * while the keyboard is open. Labels grow with the system font size up to 1.3×; a screen reader always gets them whole.
 *
 * @param items the destinations, three to five, each with an optional [WeaveNavBadge].
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveNavBar(items: List<WeaveNavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    // Which destination the pill is over, not where that is in pixels: the bar starts with the pill in place
    // however often it is created, and only a change of destination moves it.
    val position = animateFloatAsState(selected.toFloat(), motion.snappy(), label = "weave-navbar-pill")
    val selection = rememberWeaveSelection(selected)
    val labels = Weave.style.navLabels
    // The pill: the whole cell (inset) with labels; a fixed rounded square around the icon without.
    val pillInset = Weave.space.space4
    val iconPillWidth = Weave.space.space14 + Weave.space.space2
    val pillHeight = if (labels) Weave.space.space14 else Weave.space.space10 + Weave.space.space1
    val pillShape = if (labels) Weave.shapes.pill else Weave.shapes.container
    val barHeight = if (labels) Weave.space.space14 + Weave.space.space2 else Weave.space.space14
    // The bar has a fixed height and shares its width: its labels stop growing where the content goes on.
    val density = LocalDensity.current
    val labelDensity = if (density.fontScale > MAX_LABEL_SCALE) Density(density.density, MAX_LABEL_SCALE) else density
    val reveal = motion.expandCollapse()
    AnimatedVisibility(!WindowInsets.isImeVisible, modifier, enter = reveal.enter, exit = reveal.exit, label = "weave-navbar") {
        WeaveSurface(Modifier.fillMaxWidth(), ground = if (labels) c.surface else c.background, propagateMinConstraints = true) {
        Column(Modifier.navigationBarsPadding()) {
            WeaveVisible(Unit.takeIf { labels }) { WeaveDivider() }
            Box(Modifier.fillMaxWidth().height(barHeight), contentAlignment = Alignment.CenterStart) {
                WeaveSurface(
                    Modifier
                        .cellMark(items.size, { position.value }) { cell -> if (labels) cell - pillInset.roundToPx() else iconPillWidth.roundToPx() }
                        .testTag(SELECTION_MARK_TAG)
                        .height(pillHeight),
                    shape = pillShape,
                    ground = c.navSelected,
                ) {}
                WeaveEqualWidthRow(Modifier.fillMaxSize()) {
                    WeaveForEach(items.withIndex().toList(), key = { it.index }) { (i, item) ->
                        val source = remember { MutableInteractionSource() }
                        val badge = item.badge.text()
                        // NoRipple: the pill moving is the feedback; the ink hands over single-owner.
                        Column(
                            Modifier
                                .fillMaxHeight()
                                .weaveInteractive(WeaveAction.Select(i == selected, { if (i != selected) haptics.tick(); onSelect(i) }, Role.Tab), source)
                                .semantics {
                                    contentDescription = item.label
                                    badge?.let { stateDescription = if (it.isEmpty()) "New" else "$it new" }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val ink = ColorProducer { selection.color(i, on = c.onNavSelected, off = c.textSecondary) }
                            Box {
                                WeaveIcon(item.icon, contentDescription = null, tint = ink)
                                CompositionLocalProvider(LocalDensity provides labelDensity) {
                                    WeaveVisible(badge, Modifier.align(Alignment.TopEnd).hangOnCorner(Weave.space.space1)) { NavBadge(it) }
                                }
                            }
                            // Inside the pill's inset with room to spare: a very long label ellipsizes in the pill, never past it.
                            WeaveVisible(item.label.takeIf { labels }) {
                                CompositionLocalProvider(LocalDensity provides labelDensity) {
                                    WeaveText(it, ink, Modifier.padding(horizontal = Weave.space.space3), style = Weave.type.caption, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/** The badge's text: empty for a dot, null for no badge. */
private fun WeaveNavBadge?.text(): String? = when (this) {
    null -> null
    WeaveNavBadge.Dot -> ""
    is WeaveNavBadge.Count -> when {
        value <= 0 -> null
        value > MAX_BADGE -> "$MAX_BADGE+"
        else -> "$value"
    }
}

/** The colours of a solid accent [WeaveBadge]: readable in every mode, where a light accent fill may not be. */
@Composable
private fun NavBadge(text: String) {
    val count = text.isNotEmpty()
    WeaveSurface(
        if (count) Modifier.sizeIn(minWidth = Weave.space.space4, minHeight = Weave.space.space4) else Modifier.size(Weave.space.space2),
        shape = Weave.shapes.pill,
        ground = Weave.colors.accentText,
        contentColor = Weave.colors.background,
        contentAlignment = Alignment.Center,
    ) {
        if (count) WeaveText(text, Modifier.padding(horizontal = Weave.space.space1), style = Weave.type.caption, maxLines = 1)
    }
}

/**
 * Takes no room, so the icon it hangs on never moves: starts [overlap] inside the corner it is aligned to and grows
 * outwards, its middle [overlap] / 2 below the top.
 */
private fun Modifier.hangOnCorner(overlap: Dp): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(0, 0) { placeable.placeRelative(-overlap.roundToPx(), (overlap / 2).roundToPx() - placeable.height / 2) }
}

/** The highest count a badge spells out. */
private const val MAX_BADGE = 99

/** The largest font scale the labels of a [WeaveNavBar] follow. */
private const val MAX_LABEL_SCALE = 1.3f

@Preview
@Composable
private fun WeaveNavBarPreview() {
    WeavePreview {
        WeaveNavBar(listOf(WeaveNavItem(Weave.icons.check, "Today"), WeaveNavItem(Weave.icons.calendar, "Upcoming"), WeaveNavItem(Weave.icons.search, "Search")), 0, {})
    }
}
