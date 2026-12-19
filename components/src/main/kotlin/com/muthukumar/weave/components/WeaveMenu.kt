package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePopup
import com.muthukumar.weave.WeavePopupPanel
import com.muthukumar.weave.WeavePopupPosition
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.LocalMenuSelection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The visible edge of a menu's trigger: what the card lines up with, one `space1` away. */
public enum class WeaveMenuAnchor {
    /** The trigger's full bounds: a row, a field, a full-width control. */
    Bounds,

    /** A Medium [WeaveButton]: its visible ground is `controlMd` high inside the touch target, full width. */
    Button,

    /** A flat or round [WeaveIconButton]: its visible `controlMd` circle sits inside the touch target on every side. */
    FlatIconButton,
}

/**
 * A popover menu anchored to the element it sits next to: put it in the same `Box` as its trigger. It
 * grows out of the corner next to its trigger and shrinks back into it when it closes. Fill it with [WeaveMenuItem]s,
 * [WeaveMenuSection]s, [WeaveMenuDivider]s and [WeaveSubmenuItem]s.
 *
 * The keyboard works it: Down and Up move through the enabled rows (disabled rows, dividers and titles are skipped,
 * and it stops at the ends), Home and End jump, Enter and Space choose, Escape closes and the focus goes back to the
 * trigger. Typing letters jumps to the row that starts with them: several letters quickly search the whole beginning
 * ("no" finds "Notes", not "Open"), the same letter again goes to the next match, and case does not matter. A long
 * menu scrolls inside the card, and it opens with the selected row in view.
 *
 * A choice acts once: the app closes the menu from `onClick` (as it always has), and a second tap, or Enter, while
 * it closes does nothing. Right goes into a submenu and Left comes out, back on the row that opened it.
 *
 * @param expanded whether it shows.
 * @param onDismiss called on outside tap or back from the top level (Back in a submenu goes one level up first).
 * @param modifier applied to the menu card.
 * @param matchAnchorWidth true makes the card exactly as wide as its anchor: for the choices of a field
 *   (`WeaveDropdownField`), which should read as one control. False: as wide as its widest item.
 * @param position where it sits beside its anchor: below or above it, or at a point inside it for a context menu.
 * @param anchor which visible part of the trigger the card lines up with: [WeaveMenuAnchor.Bounds] for a row or
 *   field, [WeaveMenuAnchor.Button] for a Medium [WeaveButton] whose visible ground is `controlMd` high inside the
 *   touch target, or [WeaveMenuAnchor.FlatIconButton] for a flat icon button whose visible control circle sits
 *   inside its touch target. For a Small or Large [WeaveButton], use [WeaveMenuAnchor.Bounds].
 * @param alignment which of the anchor's horizontal edges the card lines up with (Start by default; End for a
 *   trailing edge).
 * @param content the items.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0", keywords = ["menu", "dropdown", "popup", "context menu", "options", "submenu"])
@WeaveChanged("0.2.0", "Adds keyboard navigation with type-ahead, a position, scrolling for long menus, and submenu levels")
@WeaveChanged("0.5.0", "Adds anchor and alignment so the card lines up with the trigger's visible edge.")
@Composable
public fun WeaveMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    matchAnchorWidth: Boolean = false,
    position: WeavePopupPosition = WeavePopupPosition.Auto,
    anchor: WeaveMenuAnchor = WeaveMenuAnchor.Bounds,
    alignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    var levels by remember { mutableStateOf<List<SubmenuLevel>>(emptyList()) }
    val margin = if (matchAnchorWidth) PaddingValues(vertical = Weave.space.space1) else PaddingValues(Weave.space.space1)
    val edge = (Weave.size.touchMin - Weave.size.controlMd) / 2
    val anchorInset = when (anchor) {
        WeaveMenuAnchor.Bounds -> PaddingValues(0.dp)
        WeaveMenuAnchor.Button -> PaddingValues(vertical = edge)
        WeaveMenuAnchor.FlatIconButton -> PaddingValues(edge)
    }
    WeavePopup(
        expanded = expanded,
        // Back (or an outside tap) goes one level up while a submenu is open; the whole menu only from the top.
        onDismissRequest = { if (levels.isNotEmpty()) levels = levels.dropLast(1) else onDismiss() },
        position = position,
        alignment = alignment,
        matchAnchorWidth = matchAnchorWidth,
        anchorInset = anchorInset,
        popupInset = margin,
    ) { transition ->
        // Items register their selection as the menu opens (it appears at once); a change then hands over single-owner.
        val group = rememberSelectionGroup()
        val navigator = remember { WeaveMenuNavigator() }
        var backFocus by remember { mutableStateOf(0) }
        val root = rememberUpdatedState(content)
        val open = rememberUpdatedState(expanded)
        val rootFocus = remember { FocusRequester() }
        val scope = rememberCoroutineScope()
        var typed by remember { mutableStateOf("") }
        var typedJob by remember { mutableStateOf<Job?>(null) }
        var returnTo by remember { mutableStateOf<Int?>(null) }
        fun up() {
            returnTo = levels.last().openedBy
            levels = levels.dropLast(1)
        }
        LaunchedEffect(levels, returnTo) {
            val row = returnTo ?: return@LaunchedEffect
            withFrameNanos { }
            navigator.level = levels.size
            navigator.focusRow(row)
            returnTo = null
        }
        val submenu = remember {
            WeaveSubmenuController(
                push = { owner, label, sub ->
                    navigator.level = levels.size
                    levels = levels + SubmenuLevel(owner, label, sub, navigator.focusedIndex())
                    backFocus++
                },
                pop = { owner -> if (levels.lastOrNull()?.owner === owner) up() },
                contains = { owner -> levels.any { it.owner === owner } },
            )
        }
        val dismiss: () -> Unit = { if (levels.isNotEmpty()) up() else onDismiss() }
        val backKey = if (LocalLayoutDirection.current == LayoutDirection.Ltr) Key.DirectionLeft else Key.DirectionRight
        val maxWidth = (Weave.window.widthDp - Weave.space.screenGutter * 2).coerceAtLeast(Weave.space.space0)
        val maxHeight = (Weave.window.heightDp - Weave.space.screenGutter * 2).coerceAtLeast(Weave.space.space0)
        val scroll = rememberScrollState()
        val motion = Weave.motion

        LaunchedEffect(expanded) {
            if (!expanded) return@LaunchedEffect
            levels = emptyList()
            returnTo = null
            typed = ""
            navigator.focused = null
            navigator.level = 0
            rootFocus.requestFocus()
            withFrameNanos { }
            navigator.selected()?.bring?.bringIntoView()
        }

        WeavePopupPanel(
            transition,
            modifier = modifier,
            // As wide as its anchor, or as its widest item (never the whole window) and at least the minimum menu width.
            minWidth = if (matchAnchorWidth) Dp.Unspecified else Weave.space.space18 * 2 + Weave.space.space14,
            // Exactly as wide as its anchor: the space for the card's shadow stays off its sides.
            margin = margin,
        ) {
            Column(
                Modifier
                    .widthIn(max = maxWidth)
                    .heightIn(max = maxHeight)
                    .verticalScroll(scroll)
                    .focusRequester(rootFocus)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        // Read now, not from a remembered copy: the level changes without this scope recomposing.
                        navigator.level = levels.size
                        when (event.key) {
                            Key.DirectionDown -> navigator.move(forward = true)
                            Key.DirectionUp -> navigator.move(forward = false)
                            Key.MoveHome -> navigator.home()
                            Key.MoveEnd -> navigator.end()
                            Key.Enter, Key.Spacebar -> navigator.activate()
                            Key.Escape -> dismiss()
                            // At the top level the arrow belongs to the row it is pressed on.
                            backKey -> if (levels.isNotEmpty()) up() else return@onPreviewKeyEvent false
                            else -> {
                                if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return@onPreviewKeyEvent false
                                val code = event.utf16CodePoint
                                if (code < 0x20) return@onPreviewKeyEvent false
                                val char = String(Character.toChars(code))
                                val candidate = typed + char
                                val prefix = if (navigator.hasMatch(candidate)) candidate else char.also { typed = it }
                                typed = prefix
                                typedJob?.cancel()
                                typedJob = scope.launch {
                                    delay(TypeAheadTimeoutMs)
                                    typed = ""
                                }
                                navigator.typeAhead(prefix, includeCurrent = prefix.length > 1)
                                return@onPreviewKeyEvent true
                            }
                        }
                        true
                    }
                    .focusable(),
            ) {
                CompositionLocalProvider(
                    LocalMenuSelection provides group,
                    LocalMenuNavigator provides navigator,
                    LocalMenuOpen provides open,
                    LocalMenuSubmenu provides submenu,
                ) {
                    AnimatedContent(
                        targetState = levels,
                        transitionSpec = {
                            val forward = targetState.size > initialState.size
                            motion.sharedAxis(WeaveAxis.X, forward = forward)
                        },
                        label = "weave-submenu",
                    ) { shown ->
                        Column {
                            val column: ColumnScope = this
                            CompositionLocalProvider(LocalMenuLevel provides shown.size) {
                                if (shown.isNotEmpty()) {
                                    SubmenuBackRow(
                                        label = shown.last().label,
                                        onClick = { if (shown.size == levels.size) up() },
                                        focusAfterPush = backFocus,
                                        active = shown.size == levels.size,
                                    )
                                }
                                if (shown.isEmpty()) root.value.invoke(column) else shown.last().content.invoke(column)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The pause that ends one type-ahead word. No timing token is it: searchDebounce (250 ms) is the pause before a search runs, too short for ordinary typing, and the others are reading holds. */
private const val TypeAheadTimeoutMs = 600L

/** One submenu level: who opened it, what the row said, and what it shows. */
private class SubmenuLevel(
    val owner: Any,
    val label: String,
    val content: @Composable ColumnScope.() -> Unit,
    /** The place of the row that opened it among the rows of its own level. */
    val openedBy: Int,
)

/** How a [WeaveSubmenuItem] moves the menu between levels. */
@Stable
internal class WeaveSubmenuController(
    val push: (owner: Any, label: String, content: @Composable ColumnScope.() -> Unit) -> Unit,
    val pop: (owner: Any) -> Unit,
    val contains: (owner: Any) -> Boolean,
)

/** The navigator of the open menu, shared by every row so keys move one focus. */
internal val LocalMenuNavigator = staticCompositionLocalOf<WeaveMenuNavigator?> { null }

/** The submenu level a row is in: rows of a level that is leaving the card do not take keys. */
internal val LocalMenuLevel = staticCompositionLocalOf { 0 }

/** How a [WeaveSubmenuItem] opens its content; null outside a [WeaveMenu]. */
internal val LocalMenuSubmenu = staticCompositionLocalOf<WeaveSubmenuController?> { null }

/** True while the menu is open (its target, not the window still playing the exit): a closing menu ignores choices. */
internal val LocalMenuOpen = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(true) }

/** One focusable row of the open menu, in the order it is composed. */
@Stable
internal class WeaveMenuEntry(val level: Int) {
    val focus = FocusRequester()
    val bring = BringIntoViewRequester()
    var enabled: Boolean = true
    var selected: Boolean = false
    var label: String = ""
    var activate: () -> Unit = {}
}

/**
 * The rows of one open menu, in composition order, with the one the keyboard is on. Only the rows of the level on
 * top take keys: a submenu's rows are added while the old level still animates out.
 */
@Stable
internal class WeaveMenuNavigator {
    var level: Int = 0
    private val entries = mutableListOf<WeaveMenuEntry>()
    var focused: WeaveMenuEntry? = null

    fun add(entry: WeaveMenuEntry) { entries += entry }

    fun remove(entry: WeaveMenuEntry) {
        entries -= entry
        if (focused === entry) focused = null
    }

    fun selected(): WeaveMenuEntry? = entries.firstOrNull { it.level == level && it.selected }

    private fun active(): List<WeaveMenuEntry> = entries.filter { it.level == level && it.enabled }

    fun focusedIndex(): Int = active().indexOf(focused).coerceAtLeast(0)

    fun focusRow(index: Int) { active().getOrNull(index)?.focus?.requestFocus() }

    fun move(forward: Boolean) {
        val list = active()
        if (list.isEmpty()) return
        val current = focused?.takeIf { it in list }
        val next = when {
            current == null -> if (forward) list.first() else list.last()
            else -> list.getOrNull(list.indexOf(current) + if (forward) 1 else -1)
        }
        next?.focus?.requestFocus()
    }

    fun home() { active().firstOrNull()?.focus?.requestFocus() }

    fun end() { active().lastOrNull()?.focus?.requestFocus() }

    fun activate() { focused?.takeIf { it in active() }?.activate?.invoke() }

    fun hasMatch(prefix: String): Boolean = active().any { it.label.startsWith(prefix, ignoreCase = true) }

    /** Focuses the next row whose label starts with [prefix], from the current one; wraps round. */
    fun typeAhead(prefix: String, includeCurrent: Boolean) {
        val list = active()
        if (prefix.isEmpty() || list.isEmpty()) return
        val current = focused?.takeIf { it in list }
        val start = if (current == null) 0 else list.indexOf(current)
        val match = nextTypeAheadMatch(list.map { it.label }, prefix, start, includeCurrent) ?: return
        list[match].focus.requestFocus()
    }
}

/**
 * The index of the next label that starts with [prefix] (case does not matter, so Tamil and Hindi match too), from
 * [start] and wrapping round; [includeCurrent] lets a longer prefix stay on the row it already reached.
 */
internal fun nextTypeAheadMatch(labels: List<String>, prefix: String, start: Int, includeCurrent: Boolean): Int? {
    if (labels.isEmpty() || prefix.isEmpty()) return null
    val from = start + if (includeCurrent) 0 else 1
    return labels.indices
        .map { (from + it) % labels.size }
        .firstOrNull { labels[it].startsWith(prefix, ignoreCase = true) }
}

/** Registers a row with the open menu and keeps what the navigator needs up to date; returns it for its modifiers. */
@Composable
internal fun rememberMenuEntry(
    enabled: Boolean,
    label: String,
    selected: Boolean,
    activate: () -> Unit,
): WeaveMenuEntry {
    val navigator = LocalMenuNavigator.current
    val level = LocalMenuLevel.current
    val entry = remember { WeaveMenuEntry(level) }
    SideEffect {
        entry.enabled = enabled
        entry.label = label
        entry.selected = selected
        entry.activate = activate
    }
    DisposableEffect(entry, navigator) {
        navigator?.add(entry)
        onDispose { navigator?.remove(entry) }
    }
    return entry
}

/** The row's focus modifiers: its requester, the navigator's idea of where focus is, and bringing it into view. */
@Composable
internal fun Modifier.menuRow(entry: WeaveMenuEntry): Modifier {
    val navigator = LocalMenuNavigator.current
    return this
        .focusRequester(entry.focus)
        .onFocusChanged { if (it.isFocused) navigator?.focused = entry }
        .bringIntoViewRequester(entry.bring)
}

/** The first row of a submenu: it goes back and says where to. */
@Composable
private fun SubmenuBackRow(label: String, onClick: () -> Unit, focusAfterPush: Int, active: Boolean) {
    val entry = rememberMenuEntry(enabled = true, label = "Back", selected = false, activate = onClick)
    LaunchedEffect(focusAfterPush, active) { if (active && focusAfterPush > 0) entry.focus.requestFocus() }
    WeaveSurface(
        WeaveAction.Click(onClick),
        WeaveIndication.TonalRipple,
        modifier = Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin).menuRow(entry),
        shape = Weave.shapes.control,
        contentColor = Weave.colors.text,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveIcon(Weave.icons.back, contentDescription = null, size = Weave.size.iconSm)
            Column(Modifier.weight(1f)) {
                WeaveText("Back", maxLines = 1)
                WeaveText(label, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveMenuPreview() {
    WeavePreview {
        WeaveMenu(expanded = true, onDismiss = {}) {
            WeaveMenuItem("Rename", onClick = {}, icon = Weave.icons.edit)
            WeaveMenuDivider()
            WeaveMenuItem("Delete", onClick = {}, icon = Weave.icons.delete, danger = true)
        }
    }
}
