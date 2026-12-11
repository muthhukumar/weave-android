package com.muthukumar.weave.catalog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveBadge
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveCopyButton
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveProgressRing
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSheet
import com.muthukumar.weave.components.WeaveSkeleton
import com.muthukumar.weave.components.WeaveSpinner
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveThemeReveal
import com.muthukumar.weave.components.WeaveThinking
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.rememberWeaveThemeRevealState
import kotlin.math.PI
import kotlin.math.sin
import org.json.JSONObject

/** One entry of Weave's closed motion vocabulary (SPEC › Motion). */
@Immutable
internal data class MotionEntry(val name: String, val kind: String, val purpose: String)

/** Every public `Weave.motion` spec and transition, in SPEC order. The vocabulary is closed: this is all of it. */
internal val motionVocabulary: List<MotionEntry> = listOf(
    MotionEntry("snappy", "Spatial spring", "Small controls: switches, checkboxes, press scale, the segmented pill."),
    MotionEntry("gentle", "Spatial spring", "Larger layout changes: sheets, accordions, screen settle, list reorder."),
    MotionEntry("enter", "Effects spring", "Opacity of things arriving and leaving. No overshoot; there is no exit curve."),
    MotionEntry("color", "Effects spring", "Colour, border and theme cross-fades. No overshoot."),
    MotionEntry("pulse", "Loop", "Calm attention loop: thinking dots, a live dot."),
    MotionEntry("spin", "Loop", "Steady rotation for spinners."),
    MotionEntry("shimmer", "Loop", "A highlight sweeping across skeleton placeholders."),
    MotionEntry("ambientLoop", "Loop", "Slow loop for an app's custom drawing (Tide's wave, Northstar's star)."),
    MotionEntry("inPlace", "Transition", "Screen push and pop: a calm fade with a slight size settle. Nothing slides."),
    MotionEntry("sheet", "Transition", "Sheets and dialogs rising over a fading scrim."),
    MotionEntry("popover", "Transition", "Menus and tooltips growing out of their trigger and back into it."),
    MotionEntry("fadeThrough", "Transition", "Loading → content and tab content swaps, without overlap."),
    MotionEntry("expandCollapse", "Transition", "Accordions and revealed sections growing open and shut."),
    MotionEntry("numberRoll", "Transition", "Digits rolling up or down when a number changes."),
    MotionEntry("sharedAxis", "Transition", "Paging between siblings inside one container (sheet pages, months)."),
    MotionEntry("listItemPlacement", "Transition", "Opt-in insert, remove and move for lists that change on screen."),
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
            item(key = "reduce") {
                WeaveGroup {
                    WeaveListRow(
                        "Reduce motion",
                        subtitle = "Movement snaps, fades get short, loops hold still",
                        trailing = { WeaveSwitch(settings.reduceMotion, { settings.reduceMotion = it }) },
                    )
                }
            }
            items(motionVocabulary, key = { it.name }) { motion -> MotionCard(motion) }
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
    "inPlace" to { ScreenDemo(it) },
    "sheet" to { SheetDemo(it) },
    "popover" to { PopoverDemo(it) },
    "fadeThrough" to { SwapDemo(it, shared = false) },
    "expandCollapse" to { ExpandDemo(it) },
    "numberRoll" to { NumberDemo(it) },
    "sharedAxis" to { SwapDemo(it, shared = true) },
    "listItemPlacement" to { ListDemo(it) },
    "ambientLoop" to { WaveDemo() },
    "pulse" to { WeaveThinking(verbs = listOf("Thinking", "Reading", "Writing")) },
    "spin" to { WeaveSpinner(size = Weave.size.iconLg) },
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
 * Opening a screen and going back: Play opens the second screen, Play again goes back to the first. The two
 * mini screens have different grounds so the fade and the settle can be told apart.
 */
@Composable
private fun ScreenDemo(played: Boolean) {
    val motion = Weave.motion
    AnimatedContent(
        played,
        Modifier.fillMaxSize(),
        transitionSpec = { motion.inPlace(forward = targetState) },
        label = "demo-screens",
    ) { second ->
        Column(
            Modifier
                .fillMaxSize()
                .background(if (second) Weave.colors.surfaceRaised else Weave.colors.background)
                .padding(Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            WeaveText(if (second) "Detail" else "List", style = Weave.type.title)
            WeaveText(if (second) "Opened in place" else "Tap Play to open", color = Weave.colors.textSecondary)
            Box(Modifier.fillMaxWidth().height(Weave.space.space3).clip(Weave.shapes.pill).background(Weave.colors.accent.copy(alpha = if (second) 0.6f else 0.3f)))
        }
    }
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
        items(items, key = { it }) { WeaveText(it, Modifier.animateWeaveItem(this, Weave.motion)) }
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
    val phase by rememberInfiniteTransition(label = "demo-wave").animateFloat(0f, 1f, Weave.motion.ambientLoop(), label = "demo-wave-phase")
    val color = Weave.colors.accent
    Canvas(Modifier.fillMaxSize()) {
        val path = Path()
        val mid = size.height / 2
        val steps = 48
        for (i in 0..steps) {
            val x = size.width * i / steps
            val y = mid + sin((i.toFloat() / steps + phase) * 2 * PI).toFloat() * size.height / 5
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
