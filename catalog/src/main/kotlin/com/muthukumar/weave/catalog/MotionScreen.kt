package com.muthukumar.weave.catalog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveBadge
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveProgressRing
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSheet
import com.muthukumar.weave.components.WeaveSkeleton
import com.muthukumar.weave.components.WeaveSpinner
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTabScreens
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveThinking
import com.muthukumar.weave.components.WeaveTopBar
import kotlin.math.PI
import kotlin.math.sin

/** One entry of Weave's closed motion vocabulary (SPEC › Motion). */
@Immutable
internal data class MotionEntry(val name: String, val kind: String, val purpose: String)

/** Every public `Weave.motion` spec and transition, in SPEC order. The vocabulary is closed: this is all of it. */
internal val motionVocabulary: List<MotionEntry> = listOf(
    MotionEntry("snappy", "Spatial spring", "Small controls: switches, press scale, the search pill."),
    MotionEntry("gentle", "Spatial spring", "Larger layout changes: the segmented pill, accordions, drawers, list reorder."),
    MotionEntry("enter", "Effects spring", "Opacity of things arriving and leaving. No overshoot; there is no exit curve."),
    MotionEntry("color", "Effects spring", "Colour, border and theme cross-fades. No overshoot."),
    MotionEntry("pulse", "Loop", "Calm attention loop: a live dot."),
    MotionEntry("spin", "Loop", "Steady rotation for spinners and thinking dots."),
    MotionEntry("shimmer", "Loop", "A broad highlight sweeping across skeleton placeholders."),
    MotionEntry("ambientLoop", "Loop", "Slow loop for an app's custom drawing (Tide's wave, Northstar's star)."),
    MotionEntry("screenPush", "Parent → child", "Opening a screen: it comes in a few dp from the end while it fades in. Back is the exact reverse."),
    MotionEntry("tabSwitch", "Peer tabs", "Bottom-nav tabs: the new tab dissolves in over the old one. No slide, no flash."),
    MotionEntry("modalSheet", "Modal task", "Sheets and full-screen sheets rising from the bottom edge, and dropping back down."),
    MotionEntry("dialog", "Interruption", "A dialog settling up from 0.96 as it fades in; leaving to 0.97 the same way."),
    MotionEntry("popover", "Trigger → menu", "Menus and tooltips growing out of their trigger and back into it."),
    MotionEntry("sharedAxis", "Sequential steps", "Next and previous inside one container: sheet pages, months, onboarding."),
    MotionEntry("crossDissolve", "Root reset", "Signing in, switching account: a pure dissolve, nothing moves."),
    MotionEntry("fadeThrough", "Content swap", "Loading → content and other small swaps in place, without overlap."),
    MotionEntry("expandCollapse", "In-place expand", "Accordions and revealed sections growing open and shut."),
    MotionEntry("numberRoll", "Content swap", "Digits rolling up or down when a number changes."),
    MotionEntry("listItemPlacement", "List change", "Opt-in insert, remove and move for lists that change on screen."),
)

/**
 * Weave's whole motion vocabulary with a live demo of each. Play them in every theme (settings), with
 * reduce motion on and off.
 */
@Composable
internal fun MotionScreen(settings: CatalogSettings, onSettings: () -> Unit) {
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Motion",
                largeTitle = true,
                subtitle = "${motionVocabulary.size} motions · ${settings.theme.displayName}",
                actions = { WeaveIconButton(Weave.icons.settings, "Theme and settings", onSettings) },
            )
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            item(key = "reduce", contentType = "reduce") {
                WeaveGroup {
                    item {
                        WeaveListRow(
                            "Reduce motion",
                            subtitle = "Movement snaps, fades get short, loops hold still",
                            trailing = { WeaveSwitch(settings.reduceMotion, { settings.reduceMotion = it }) },
                        )
                    }
                }
            }
            items(motionVocabulary, key = { it.name }, contentType = { it.kind }) { motion -> MotionCard(motion) }
        }
    }
}

@Composable
private fun MotionCard(entry: MotionEntry, modifier: Modifier = Modifier) {
    var played by remember { mutableStateOf(false) }
    WeaveCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveText(entry.name, Modifier.weight(1f), style = Weave.type.mono)
                WeaveBadge(entry.kind)
            }
            WeaveText(entry.purpose, style = Weave.type.caption, color = Weave.colors.textSecondary)
            Box(
                Modifier.fillMaxWidth().height(Weave.space.space18 + Weave.space.space8).clip(Weave.shapes.control).background(Weave.colors.background),
                contentAlignment = Alignment.Center,
            ) { MotionDemo(entry.name, played) }
            WeaveButton("Play", { played = !played }, kind = WeaveButtonKind.Tonal, icon = Weave.icons.refresh)
        }
    }
}

/** Demo per motion name. [Boolean] flips on every tap of Play; loops run on their own. */
private val motionDemos: Map<String, @Composable (played: Boolean) -> Unit> = mapOf(
    "snappy" to { SpecDemo("snappy", it) },
    "gentle" to { SpecDemo("gentle", it) },
    "enter" to { EnterDemo(it) },
    "color" to { ColorDemo(it) },
    "screenPush" to { ScreenDemo(it) { motion, forward -> motion.screenPush(forward) } },
    "tabSwitch" to { TabDemo(it) },
    "modalSheet" to { SheetDemo(it) },
    "dialog" to { DialogDemo(it) },
    "crossDissolve" to { ScreenDemo(it, "Signed out", "Signed in") { motion, _ -> motion.crossDissolve() } },
    "popover" to { PopoverDemo(it) },
    "fadeThrough" to { SwapDemo(it, shared = false) },
    "expandCollapse" to { ExpandDemo(it) },
    "numberRoll" to { NumberDemo(it) },
    "sharedAxis" to { SwapDemo(it, shared = true) },
    "listItemPlacement" to { ListDemo(it) },
    "ambientLoop" to { WaveDemo() },
    "pulse" to { PulseDemo() },
    "spin" to {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space5)) {
            WeaveSpinner(size = Weave.size.iconLg)
            WeaveThinking(verbs = listOf("Thinking", "Reading", "Writing"))
        }
    },
    "shimmer" to { WeaveSkeleton(loading = true, Modifier.fillMaxWidth()) { WeaveText("Placeholder line one\nline two") } },
)

/** A motion without a demo yet: says so instead of showing nothing. */
private val missingDemo: @Composable (Boolean) -> Unit = { WeaveText("No demo yet", color = Weave.colors.textTertiary) }

@Composable
private fun MotionDemo(name: String, played: Boolean) {
    (motionDemos[name] ?: missingDemo)(played)
}

@Composable
private fun NumberDemo(played: Boolean) {
    val progress = if (played) 0.86f else 0.27f
    WeaveProgressRing(progress)
}

@Composable
private fun Dot(modifier: Modifier = Modifier) {
    Box(modifier.size(Weave.space.space8).clip(Weave.shapes.pill).background(Weave.colors.accent))
}

/** Play fades the card in on `enter`, and out again on the same spring: leaving uses it too. */
@Composable
private fun EnterDemo(played: Boolean) {
    val alpha by animateFloatAsState(if (played) 1f else 0f, Weave.motion.enter(), label = "demo-enter")
    WeaveCard(Modifier.graphicsLayer { this.alpha = alpha }) { WeaveText("Arrived") }
}

@Composable
private fun SpecDemo(name: String, played: Boolean) {
    val motion = Weave.motion
    val spec = when (name) {
        "snappy" -> motion.snappy<androidx.compose.ui.unit.Dp>()
        else -> motion.gentle()
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val far = maxWidth - Weave.space.space8 - Weave.space.space4
        val x by animateDpAsState(if (played) far else Weave.space.space4, spec, label = "demo-$name")
        Dot(Modifier.align(Alignment.CenterStart).offset { IntOffset(x.roundToPx(), 0) })
    }
}

@Composable
private fun ColorDemo(played: Boolean) {
    val c = Weave.colors
    val color by animateColorAsState(if (played) c.success else c.accent, Weave.motion.color(), label = "demo-color")
    Box(Modifier.size(Weave.space.space18).clip(Weave.shapes.control).background(color))
}

@Composable
private fun SwapDemo(played: Boolean, shared: Boolean) {
    val motion = Weave.motion
    AnimatedContent(
        played,
        transitionSpec = { if (shared) motion.sharedAxis(WeaveAxis.X, forward = targetState) else motion.fadeThrough() },
        label = "demo-swap",
    ) { second ->
        val title = if (second) "Second screen" else "First screen"
        WeaveCard { WeaveText(title, style = Weave.type.title) }
    }
}

/**
 * Two mini screens: Play opens the second, Play again goes back to the first. They have different grounds, so
 * what the [transition] does to each can be told apart.
 */
@Composable
private fun ScreenDemo(
    played: Boolean,
    first: String = "List",
    second: String = "Detail",
    transition: (WeaveMotion, forward: Boolean) -> ContentTransform,
) {
    val motion = Weave.motion
    AnimatedContent(
        played,
        Modifier.fillMaxSize(),
        transitionSpec = { transition(motion, targetState) },
        label = "demo-screens",
    ) { opened -> MiniScreen(if (opened) second else first, if (opened) "Play goes back" else "Play opens the next", opened) }
}

@Composable
private fun MiniScreen(title: String, hint: String, raised: Boolean) {
    Column(
        Modifier
            .fillMaxSize()
            .background(if (raised) Weave.colors.surfaceRaised else Weave.colors.background)
            .padding(Weave.space.space4),
        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
    ) {
        WeaveText(title, style = Weave.type.title)
        WeaveText(hint, color = Weave.colors.textSecondary)
        Box(Modifier.fillMaxWidth().height(Weave.space.space3).clip(Weave.shapes.pill).background(Weave.colors.accent.copy(alpha = if (raised) 0.6f else 0.3f)))
    }
}

/** Play switches between two peer tabs, as the bottom nav does. */
@Composable
private fun TabDemo(played: Boolean) {
    WeaveTabScreens(played) { second -> MiniScreen(if (second) "Upcoming" else "Today", "Play switches the tab", second) }
}

@Composable
private fun DialogDemo(played: Boolean) {
    var open by remember(played) { mutableStateOf(played) }
    WeaveText("Play opens a dialog", color = Weave.colors.textSecondary)
    WeaveDialog(open, { open = false }, "Discard changes?", text = "Your edits are lost.", confirmText = "Discard", onConfirm = { open = false }, danger = true)
}

@Composable
private fun PulseDemo() {
    val glow = rememberInfiniteTransition(label = "demo-pulse").animateFloat(1f, 0.35f, Weave.motion.pulse(), label = "demo-pulse-alpha")
    Dot(Modifier.graphicsLayer { alpha = glow.value })
}

@Composable
private fun ExpandDemo(played: Boolean) {
    val motion = Weave.motion
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        WeaveText("Always here")
        val reveal = motion.expandCollapse()
        AnimatedVisibility(!played, enter = reveal.enter, exit = reveal.exit, label = "demo-expand") {
            WeaveText("Revealed section", color = Weave.colors.accentText)
        }
    }
}

@Composable
private fun ListDemo(played: Boolean) {
    val items = if (played) listOf("Milk", "Bread", "Eggs") else listOf("Eggs", "Milk", "Tea", "Bread")
    LazyColumn(Modifier.fillMaxSize()) {
        items(items, key = { it }, contentType = { "line" }) { WeaveText(it, Modifier.animateWeaveItem(this, Weave.motion)) }
    }
}

@Composable
private fun SheetDemo(played: Boolean) {
    var open by remember(played) { mutableStateOf(played) }
    WeaveText("Play opens a sheet", color = Weave.colors.textSecondary)
    WeaveSheet(open, { open = false }, title = "A sheet") { WeaveText("Drag down or tap outside to close.") }
}

@Composable
private fun WaveDemo() {
    val phase = rememberInfiniteTransition(label = "demo-wave").animateFloat(0f, 1f, Weave.motion.ambientLoop(), label = "demo-wave-phase")
    val color = Weave.colors.accent
    val path = remember { Path() }
    Canvas(Modifier.fillMaxSize()) {
        path.rewind()
        val mid = size.height / 2
        val steps = 48
        for (i in 0..steps) {
            val x = size.width * i / steps
            val y = mid + sin((i.toFloat() / steps + phase.value) * 2 * PI).toFloat() * size.height / 5
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(size.height / 30))
    }
}

/** Play opens a menu growing out of the top-end corner of its trigger; Play again closes it into the corner. */
@Composable
private fun PopoverDemo(played: Boolean) {
    val (enter, exit) = Weave.motion.popover(TransformOrigin(1f, 0f))
    Box(Modifier.fillMaxSize().padding(Weave.space.space2), contentAlignment = Alignment.TopEnd) {
        AnimatedVisibility(played, enter = enter, exit = exit, label = "demo-popover") {
            Column(Modifier.clip(Weave.shapes.container).background(Weave.colors.surfaceOverlay)) {
                WeaveListRow("Rename")
                WeaveListRow("Delete")
            }
        }
    }
}
