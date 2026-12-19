package com.muthukumar.weave.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSelection
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.description
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveInteractive
import com.muthukumar.weave.weavePressScale

/** Test tags of the rail, its destinations and their selection pills; internal so tests can measure them. */
internal const val NAV_RAIL_TAG = "weave-nav-rail"
internal const val NAV_RAIL_ITEM_TAG_PREFIX = "weave-nav-rail-item:"
internal const val NAV_RAIL_PILL_TAG_PREFIX = "weave-nav-rail-pill:"

/**
 * Primary navigation on a Medium or Expanded window: a [Weave.size.railWidth]-wide column on the background
 * with an optional [header] (a FAB or menu button), destinations, and an optional [footer] (settings, account).
 * Use it beside the content on wide windows; use [WeaveNavBar] along the bottom of a Compact window.
 *
 * Destinations are chosen by value: [selected] is one of [WeaveNavItem.key], and a key that is not in [items]
 * shows no pill and crashes nothing. Keys should be unique; if two items share a key, the first is the one that
 * can be selected and the later one is never marked selected. Each destination is a tab for TalkBack: it says
 * its label, whether it is selected, and its badge ("3 new") once, and its touch target is at least 48 dp.
 *
 * The selected destination has a 56 × 32 dp pill in `navSelected` behind its 24 dp icon; selecting another
 * hands the pill over single-owner (the old one clears before the new one lights). The label below the icon is
 * `caption`, centred and allowed two lines before it ends in dots; it grows with the system font size up to
 * `metrics.navLabelMaxScale`, and a screen reader always gets it whole. When the rail is shorter than its
 * destinations at a large font scale, the destinations scroll while [header] and [footer] stay in place.
 *
 * The rail pads itself for the start, top and bottom safe-drawing insets, so its ground reaches the screen edge
 * under a cutout or the status bar; in right-to-left layouts it stands on the right. Place it at the start of the
 * screen (for example in [WeaveScaffold]'s `navRail` slot).
 *
 * @param items the destinations, each with a value [WeaveNavItem.key], label, icon and optional selected icon
 *   and badge.
 * @param selected the key of the chosen destination; a key that is not in [items] leaves nothing selected.
 * @param onSelect called with the tapped destination's key when it changes.
 * @param modifier applied to the rail surface.
 * @param header an optional slot above the destinations, e.g. a menu button or FAB; null leaves it out.
 * @param footer an optional slot below the destinations, e.g. settings or the account button; null leaves it out.
 */
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.2.0",
    keywords = ["navigation rail", "side navigation", "rail", "navigation", "tabs", "destinations", "tablet"],
)
@Composable
public fun <T : Any> WeaveNavRail(
    items: List<WeaveNavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val c = Weave.colors
    val space = Weave.space
    val selectedIndex = items.indexOfFirst { it.key == selected }
    val selection = rememberWeaveSelection(selectedIndex)
    val selectedKey = items.getOrNull(selectedIndex)?.key
    val slots = railSlots(items)
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom)
    val scroll = rememberScrollState()
    val pillShape = Weave.shapes.pill
    WeaveSurface(modifier.fillMaxHeight().testTag(NAV_RAIL_TAG), ground = c.background) {
        Column(
            Modifier
                .fillMaxHeight()
                .windowInsetsPadding(insets)
                .width(Weave.size.railWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (header != null) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { header() }
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (header != null) space.space3 else space.space0,
                            bottom = if (footer != null) space.space3 else space.space0,
                        ),
                    verticalArrangement = Arrangement.spacedBy(space.space3),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WeaveForEach(slots, key = { it.token }) { slot ->
                        RailCell(slot, selectedIndex, selectedKey, selection, pillShape, onSelect)
                    }
                }
            }
            if (footer != null) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { footer() }
            }
        }
    }
}

private const val RAIL_CELL_PRESS_SCALE = 0.94f

/** One destination of the rail: the 56 × 32 pill behind a 24 dp icon, and its two-line label below. */
@Composable
private fun <T : Any> RailCell(
    slot: RailSlot<T>,
    selectedIndex: Int,
    selectedKey: T?,
    selection: WeaveSelection<Int>,
    pillShape: androidx.compose.ui.graphics.Shape,
    onSelect: (T) -> Unit,
) {
    val c = Weave.colors
    val space = Weave.space
    val haptics = Weave.haptics
    val item = slot.item
    val i = slot.index
    val isSelected = i == selectedIndex
    val source = remember { MutableInteractionSource() }
    val labelDensity = navLabelDensity()
    val badge = item.badge?.description?.takeIf { it.isNotEmpty() }
    val ink = ColorProducer { selection.color(i, on = c.onNavSelected, off = c.textSecondary) }
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Weave.size.touchMin)
            .testTag(NAV_RAIL_ITEM_TAG_PREFIX + item.label)
            .weaveInteractive(
                WeaveAction.Select(
                    isSelected,
                    {
                        if (!isSelected && item.key != selectedKey) {
                            haptics.tick()
                            onSelect(item.key)
                        }
                    },
                    Role.Tab,
                ),
                source,
                focusShape = pillShape,
            )
            .semantics {
                contentDescription = item.label
                badge?.let { stateDescription = it }
            }
            .padding(vertical = space.space1),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.weavePressScale(source, RAIL_CELL_PRESS_SCALE),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space.space1),
        ) {
            Box(
                Modifier
                    .size(width = space.space14, height = space.space8)
                    .testTag(NAV_RAIL_PILL_TAG_PREFIX + item.label),
                contentAlignment = Alignment.Center,
            ) {
                WeaveSurface(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = selection.fraction(i).coerceIn(0f, 1f) },
                    shape = Weave.shapes.pill,
                    ground = c.navSelected,
                ) {}
                Box(Modifier.size(Weave.size.iconLg)) {
                    WeaveIcon(
                        if (isSelected) item.selectedIcon else item.icon,
                        contentDescription = null,
                        tint = ink,
                        size = Weave.size.iconLg,
                    )
                    CompositionLocalProvider(LocalDensity provides labelDensity) {
                        WeaveContentBadge(item.badge, ground = c.accentText, contentColor = c.background, announce = false)
                    }
                }
            }
            // The rail is as narrow at every font size: past the bar's own limit even a short word would break in two.
            CompositionLocalProvider(LocalDensity provides labelDensity) {
                WeaveText(
                    item.label,
                    ink,
                    style = Weave.type.caption.copy(textAlign = TextAlign.Center),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Immutable
private data class RailSlot<T : Any>(val item: WeaveNavItem<T>, val index: Int, val token: Any)

@Immutable
private data class RailKey(val key: Any, val occurrence: Int)

private fun <T : Any> railSlots(items: List<WeaveNavItem<T>>): List<RailSlot<T>> {
    val seen = HashMap<T, Int>()
    return items.mapIndexed { index, item ->
        val occurrence = seen[item.key] ?: 0
        seen[item.key] = occurrence + 1
        RailSlot(item, index, RailKey(item.key, occurrence))
    }
}

@Preview
@Composable
private fun NavRailPreview() {
    WeavePreview {
        WeaveNavRail(
            listOf(
                WeaveNavItem("today", "Today", Weave.icons.check),
                WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar),
                WeaveNavItem("inbox", "Inbox", Weave.icons.mail),
            ),
            "today",
            {},
            header = { WeaveFab(Weave.icons.add, "New task", {}) },
            footer = { WeaveIconButton(Weave.icons.settings, "Settings", {}) },
        )
    }
}

@Preview
@Composable
private fun NavRailBadgePreview() {
    WeavePreview {
        WeaveNavRail(
            listOf(
                WeaveNavItem("today", "Today", Weave.icons.check),
                WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar, badge = WeaveBadgeValue.Count(3)),
            ),
            "upcoming",
            {},
        )
    }
}
