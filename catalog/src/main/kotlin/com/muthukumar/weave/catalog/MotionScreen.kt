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

/** One entry of tokens/motion.json, copied into the app's assets at build time. */
@Immutable
internal data class MotionEntry(val name: String, val kind: String, val purpose: String, val status: String)

internal fun parseMotionRegistry(json: String): List<MotionEntry> {
    val list = JSONObject(json).getJSONArray("motions")
    return List(list.length()) { i ->
        val m = list.getJSONObject(i)
        MotionEntry(m.getString("name"), m.getString("kind"), m.getString("purpose"), m.getString("status"))
    }
}

/**
 * Every motion in the registry with a live demo. Play them in each theme (settings) with reduce motion
 * on and off; approve one by running the command on its card, which sets `approved` in tokens/motion.json.
 */
@Composable
internal fun MotionScreen(settings: CatalogSettings, onSettings: () -> Unit) {
    val context = LocalContext.current
    val motions = remember { parseMotionRegistry(context.assets.open("motion.json").bufferedReader().use { it.readText() }) }
    val waiting = motions.count { it.status != "approved" }
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Motion",
                largeTitle = true,
                subtitle = "$waiting of ${motions.size} waiting for approval · ${settings.theme.displayName}",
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
                WeaveGroup(Modifier.animateWeaveItem(this, Weave.motion)) {
                    WeaveListRow(
                        "Reduce motion",
                        subtitle = "Loops hold still, transitions cut; drag stays a spring",
                        trailing = { WeaveSwitch(settings.reduceMotion, { settings.reduceMotion = it }) },
                    )
                }
            }
            items(motions, key = { it.name }) { motion ->
                MotionCard(motion, Modifier.animateWeaveItem(this, Weave.motion))
            }
        }
    }
}

@Composable
private fun MotionCard(entry: MotionEntry, modifier: Modifier = Modifier) {
    var played by remember { mutableStateOf(false) }
    val tone = when (entry.status) {
        "approved" -> WeaveTone.Success
        "proposed" -> WeaveTone.Warning
        else -> WeaveTone.Neutral
    }
    WeaveCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveText(entry.name, Modifier.weight(1f), style = Weave.type.mono)
                WeaveBadge(entry.status, tone = tone)
            }
            WeaveText(entry.purpose, style = Weave.type.caption, color = Weave.colors.textSecondary)
            Box(
                Modifier.fillMaxWidth().height(Weave.space.space18 + Weave.space.space8).clip(Weave.shapes.control).background(Weave.colors.background),
                contentAlignment = Alignment.Center,
            ) { MotionDemo(entry.name, played) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Play", { played = !played }, kind = WeaveButtonKind.Tonal, icon = Weave.icons.refresh)
                WeaveVisible("./gradlew approveMotion --name=${entry.name}".takeIf { entry.status != "approved" }) {
                    WeaveCopyButton(it, label = "Copy approve command")
                }
            }
        }
    }
}

/** Demo per motion name. [Boolean] flips on every tap of Play; loops run on their own. */
private val motionDemos: Map<String, @Composable (played: Boolean) -> Unit> = mapOf(
    "enter" to { EnterDemo(it) },
    "snappy" to { SpecDemo("snappy", it) },
    "gentle" to { SpecDemo("gentle", it) },
    "bouncy" to { SpecDemo("bouncy", it) },
    "drag" to { SpecDemo("drag", it) },
    "color" to { ColorDemo(it) },
    "fadeThrough" to { SwapDemo(it, shared = false) },
    "sharedAxis" to { SwapDemo(it, shared = true) },
    "inPlace" to { ScreenDemo(it) },
    "expand" to { ExpandDemo(it) },
    "collapse" to { ExpandDemo(it) },
    "listItemPlacement" to { ListDemo(it) },
    "pressFeedback" to { WeaveButton("Press and hold me", {}) },
    "sheet" to { SheetDemo(it) },
    "numberRoll" to { NumberDemo(it) },
    "ambientLoop" to { WaveDemo() },
    "pulse" to { WeaveThinking(verbs = listOf("Thinking", "Reading", "Writing")) },
    "spin" to { WeaveSpinner(size = Weave.size.iconLg) },
    "shimmer" to { WeaveSkeleton(loading = true, Modifier.fillMaxWidth()) { WeaveText("Placeholder line one\nline two") } },
    "themeReveal" to { RevealDemo(it) },
    "menuOriginScale" to { MenuOriginDemo(it) },
)

/** A motion added to the registry before its demo: says so instead of showing nothing. */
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

/** Play moves the dot one way on `enter` and back the other way on the same spec: leaving uses it too. */
@Composable
private fun EnterDemo(played: Boolean) {
    val motion = Weave.motion
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val far = maxWidth - Weave.space.space8 - Weave.space.space4
        val x by animateDpAsState(if (played) far else Weave.space.space4, motion.enter(), label = "demo-enter")
        Dot(Modifier.align(Alignment.CenterStart).offset { IntOffset(x.roundToPx(), 0) })
    }
}

@Composable
private fun SpecDemo(name: String, played: Boolean) {
    val motion = Weave.motion
    val spec = when (name) {
        "snappy" -> motion.snappy<androidx.compose.ui.unit.Dp>()
        "gentle" -> motion.gentle()
        "bouncy" -> motion.bouncy()
        else -> motion.drag()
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
        AnimatedVisibility(!played, enter = motion.expand(), exit = motion.collapse(), label = "demo-expand") {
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

@Composable
private fun RevealDemo(played: Boolean) {
    val reveal = rememberWeaveThemeRevealState()
    var dark by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(played) {
        if (first) first = false else reveal.reveal(Offset.Zero) { dark = !dark }
    }
    val theme = Weave.theme
    val mode = if (dark) theme.defaultDark else theme.defaultLight
    WeaveThemeReveal(reveal, Modifier.fillMaxSize()) {
        WeaveTheme(theme, mode) {
            Box(Modifier.fillMaxSize().background(Weave.colors.background), contentAlignment = Alignment.Center) {
                WeaveText(mode.key, style = Weave.type.title)
            }
        }
    }
}

/** Preview of the proposed menu motion: scales out of the trigger's top-end corner. */
@Composable
private fun MenuOriginDemo(played: Boolean) {
    val motion = Weave.motion
    val scale by animateFloatAsState(if (played) 1f else 0.6f, motion.enter(), label = "demo-menu-scale")
    val alpha by animateFloatAsState(if (played) 1f else 0f, motion.enter(), label = "demo-menu-alpha")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
        Column(
            Modifier
                .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha; transformOrigin = TransformOrigin(1f, 0f) }
                .clip(Weave.shapes.container)
                .background(Weave.colors.surfaceOverlay),
        ) {
            WeaveListRow("Rename")
            WeaveListRow("Delete")
        }
    }
}
