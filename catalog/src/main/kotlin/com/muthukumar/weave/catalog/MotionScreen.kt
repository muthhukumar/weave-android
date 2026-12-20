package com.muthukumar.weave.catalog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveRealTimeMotion
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveBadge
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveMenu
import com.muthukumar.weave.components.WeaveMenuAnchor
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveRollingNumber
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSheet
import com.muthukumar.weave.components.WeaveSkeleton
import com.muthukumar.weave.components.WeaveSkeletonGroup
import com.muthukumar.weave.components.WeaveSpinner
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTabScreens
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.weaveTrackColor
import kotlinx.coroutines.withContext

/** One entry of Weave's closed motion vocabulary (SPEC › Motion). */
@Immutable
internal data class MotionEntry(val name: String, val kind: String, val purpose: String)

/** Every public `Weave.motion` spec and transition, in SPEC order. The vocabulary is closed: this is all of it. */
internal val motionVocabulary: List<MotionEntry> = listOf(
    MotionEntry("snappy", "Spatial spring", "Small, frequent controls: toggles, the search pill, the segmented pill."),
    MotionEntry("gentle", "Spatial spring", "Larger layout changes: sheets, shared axis, accordions, drawers, list reorder."),
    MotionEntry("bouncy", "Spatial spring", "Press feedback and small attention pops: buttons, icon buttons, chips, cards and FABs scaling on press."),
    MotionEntry("drag", "Spatial spring", "A dragged or swiped thing settling off screen, or snapping back home."),
    MotionEntry("enter", "Effects spring", "Opacity of things arriving and leaving. No overshoot."),
    MotionEntry("color", "Effects spring", "Colour, border and theme cross-fades. No overshoot."),
    MotionEntry("pulse", "Loop", "Calm attention loop: a live dot."),
    MotionEntry("spin", "Loop", "Steady rotation for spinners and thinking dots."),
    MotionEntry("shimmer", "Loop", "A broad highlight sweeping across skeleton placeholders."),
    MotionEntry("screenPush", "Parent → child", "Opening a screen: both screens slide the full width together, opaque, on one fixed eased curve. Back is the exact reverse."),
    MotionEntry("sharedBounds", "Parent → child", "A card growing into its detail: one container travelling between the two while its content fades."),
    MotionEntry("tabSwitch", "Peer tabs", "Bottom-nav tabs: the new tab dissolves in over the old one. No slide, no flash."),
    MotionEntry("modalSheet", "Modal task", "Sheets and full-screen sheets rising from the bottom edge, and dropping back down."),
    MotionEntry("dialog", "Interruption", "A dialog settling up from 0.92 as it fades in; leaving to 0.97 the same way."),
    MotionEntry("popover", "Trigger → menu", "Menus and tooltips growing out of their trigger and back into it."),
    MotionEntry("sharedAxis", "Sequential steps", "Next and previous inside one container: sheet pages, months, onboarding."),
    MotionEntry("crossDissolve", "Root reset", "Signing in, switching account: a pure dissolve, nothing moves."),
    MotionEntry("fadeThrough", "Content swap", "Loading → content and other small swaps in place: the old content leaves, then the new arrives, without overlap."),
    MotionEntry("expandCollapse", "In-place expand", "Accordions and revealed sections growing open and shut."),
    MotionEntry("flip", "In-place swap", "A card turning to its other face; with reduce motion the faces cross-fade instead."),
    MotionEntry("numberRoll", "Content swap", "Digits rolling up or down when a number changes."),
    MotionEntry("listItemPlacement", "List change", "Opt-in insert, remove and move for lists that change on screen."),
    MotionEntry("countdown", "Timing", "A ring running down in real time; it keeps its length with reduce motion on."),
)

/**
 * Weave's whole motion vocabulary with a live demo of each. Play them in light and dark modes (settings), with
 * reduce motion on and off.
 */
@Composable
internal fun MotionScreen(settings: CatalogSettings, onSettings: () -> Unit) {
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(atTop = { !listState.canScrollBackward })
    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Motion",
                largeTitle = true,
                subtitle = "${motionVocabulary.size} motions · ${settings.theme.displayName}",
                actions = { WeaveIconButton(Weave.icons.settings, "Display and settings", onSettings) },
                scrollBehavior = scroll,
            )
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(start = Weave.space.screenGutter, end = Weave.space.screenGutter, top = Weave.space.space2, bottom = Weave.space.space6),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            item(key = "reduce", contentType = "reduce") {
                WeaveGroup {
                    item {
                        WeaveListRow(
                            "Reduce motion",
                            subtitle = "Movement snaps, fades get short, loops hold still",
                            trailing = {
                                WeaveSwitch(
                                    settings.reduceMotion,
                                    { settings.reduceMotion = it },
                                    Modifier.semantics(mergeDescendants = true) { contentDescription = "Reduce motion" },
                                )
                            },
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
            WeaveSurface(
                Modifier.fillMaxWidth().height(Weave.space.space18 * 2).testTag(entry.name),
                shape = Weave.shapes.control,
                ground = Weave.colors.background,
                contentAlignment = Alignment.Center,
            ) { MotionDemo(entry.name, played) }
            WeaveButton("Play", { played = !played }, kind = WeaveButtonKind.Tonal, icon = Weave.icons.play)
        }
    }
}

/** Demo per motion name. [Boolean] flips on every tap of Play; loops run on their own. */
private val motionDemos: Map<String, @Composable (played: Boolean) -> Unit> = mapOf(
    "snappy" to { SpecDemo("snappy", it) },
    "gentle" to { SpecDemo("gentle", it) },
    "bouncy" to { SpecDemo("bouncy", it) },
    "drag" to { SpecDemo("drag", it) },
    "enter" to { EnterDemo(it) },
    "color" to { ColorDemo(it) },
    "screenPush" to { ScreenPushDemo(it) },
    "sharedBounds" to { SharedBoundsDemo(it) },
    "tabSwitch" to { TabDemo(it) },
    "modalSheet" to { SheetDemo(it) },
    "dialog" to { DialogDemo(it) },
    "crossDissolve" to { CrossDissolveDemo(it) },
    "popover" to { PopoverDemo(it) },
    "fadeThrough" to { LoadingSuccessDemo(it) },
    "expandCollapse" to { ExpandDemo(it) },
    "flip" to { FlipDemo(it) },
    "numberRoll" to { NumberDemo(it) },
    "sharedAxis" to { SwapDemo(it, shared = true) },
    "listItemPlacement" to { ListDemo(it) },
    "countdown" to { CountdownDemo(it) },
    "pulse" to { PulseDemo() },
    "spin" to {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space5)) {
            WeaveSpinner(size = Weave.size.iconLg)
            WeaveButton("Saving", {}, kind = WeaveButtonKind.Secondary, size = WeaveButtonSize.Small, loading = true)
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
    val value = if (played) "1,392" else "1,248"
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveText("Steps this week", style = Weave.type.caption, color = Weave.colors.textSecondary)
        WeaveRollingNumber(value, style = Weave.type.numeral)
    }
}

@Composable
private fun Dot(modifier: Modifier = Modifier) {
    WeaveSurface(modifier.size(Weave.space.space8), shape = Weave.shapes.pill, ground = Weave.colors.accent) {}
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
    val tokens = Weave.theme.motion
    val (spec, spring) = when (name) {
        "snappy" -> motion.snappy<Dp>() to tokens.snappy
        "bouncy" -> motion.bouncy<Dp>() to tokens.bouncy
        "drag" -> motion.drag<Dp>() to tokens.drag
        else -> motion.gentle<Dp>() to tokens.gentle
    }
    val track = Weave.colors.border
    val accent = Weave.colors.accent
    val tick = Weave.colors.textTertiary
    Box(Modifier.fillMaxSize().padding(horizontal = Weave.space.space4)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val dotSize = Weave.space.space8
            val far = maxWidth - dotSize
            val x by animateDpAsState(if (played) far else Weave.space.space0, spec, label = "demo-$name")
            Canvas(Modifier.fillMaxSize()) {
                val r = dotSize.toPx() / 2f
                val startX = r
                val endX = size.width - r
                val midY = size.height / 2f
                val midX = (startX + endX) / 2f
                drawLine(track, Offset(startX, midY), Offset(endX, midY), strokeWidth = 2f, cap = StrokeCap.Round)
                drawLine(tick, Offset(midX, midY - r * 0.35f), Offset(midX, midY + r * 0.35f), strokeWidth = 1.5f)
                drawCircle(tick, r * 0.32f, Offset(startX, midY), style = Stroke(width = 1.5f))
                drawCircle(tick, r * 0.32f, Offset(endX, midY), style = Stroke(width = 1.5f))
                drawLine(accent.copy(alpha = Weave.opacity.track), Offset(startX, midY), Offset(startX + x.toPx(), midY), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            WeaveSurface(
                Modifier.align(Alignment.CenterStart).offset { IntOffset(x.roundToPx(), 0) }.size(dotSize),
                shape = Weave.shapes.pill,
                ground = Weave.colors.accent,
            ) {}
        }
        WeaveText(
            "ζ ${"%.2f".format(spring.damping)} · k ${spring.stiffness.toInt()}",
            Modifier.align(Alignment.BottomEnd).padding(bottom = Weave.space.space2),
            style = Weave.type.caption,
            color = Weave.colors.textTertiary,
        )
    }
}

@Composable
private fun ColorDemo(played: Boolean) {
    val c = Weave.colors
    val color by animateColorAsState(if (played) c.success else c.accent, Weave.motion.color(), label = "demo-color")
    WeaveSurface(Modifier.size(Weave.space.space18), shape = Weave.shapes.control, ground = color) {}
}

/** Sequential steps inside one container: delivery, then payment. */
@Composable
private fun SwapDemo(played: Boolean, shared: Boolean) {
    val motion = Weave.motion
    AnimatedContent(
        played,
        Modifier.fillMaxSize(),
        transitionSpec = { if (shared) motion.sharedAxis(WeaveAxis.X, forward = targetState) else motion.fadeThrough() },
        label = "demo-swap",
    ) { second ->
        WeaveCard(Modifier.fillMaxSize()) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveText(if (second) "Payment" else "Delivery", style = Weave.type.title)
                WeaveListRow(if (second) "Pay on delivery" else "Home · Chennai 600041", chevron = true, onClick = {})
                WeaveText(if (second) "Step 2 of 2" else "Step 1 of 2", style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
        }
    }
}

/** A real list going to a detail screen, both sliding the full width together. */
@Composable
private fun ScreenPushDemo(played: Boolean) {
    val motion = Weave.motion
    AnimatedContent(
        played,
        Modifier.fillMaxSize(),
        transitionSpec = { motion.screenPush(targetState) },
        label = "demo-screen-push",
    ) { detail ->
        if (detail) {
            WeaveSurface(Modifier.fillMaxSize(), shape = Weave.shapes.control, ground = Weave.colors.surfaceRaised) {
                Column(Modifier.padding(Weave.space.space3), verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveText("Pay electricity bill", style = Weave.type.title, maxLines = 1)
                    WeaveText("Today · ₹1,240", style = Weave.type.callout, color = Weave.colors.textSecondary)
                    WeaveButton("Mark paid", {}, size = WeaveButtonSize.Small)
                }
            }
        } else {
            WeaveSurface(Modifier.fillMaxSize(), shape = Weave.shapes.control, ground = Weave.colors.background) {
                Column(Modifier.padding(vertical = Weave.space.space2)) {
                    WeaveListRow("Pay electricity bill", subtitle = "Today · ₹1,240", chevron = true, onClick = {})
                    WeaveListRow("Book dentist", subtitle = "Today · 4:30 PM", chevron = true, onClick = {})
                }
            }
        }
    }
}

/** Loading to success: a skeleton row settles into the real row with fadeThrough. */
@Composable
private fun LoadingSuccessDemo(played: Boolean) {
    val motion = Weave.motion
    AnimatedContent(
        played,
        Modifier.fillMaxSize(),
        transitionSpec = { motion.fadeThrough() },
        label = "demo-loading-success",
    ) { loaded ->
        WeaveSurface(Modifier.fillMaxSize(), shape = Weave.shapes.control, ground = Weave.colors.background, contentAlignment = Alignment.Center) {
            if (loaded) {
                WeaveListRow(
                    "Payment sent",
                    subtitle = "Receipt emailed to you",
                    leading = { WeaveIconTile(Weave.icons.check) },
                    onClick = {},
                )
            } else {
                WeaveSkeletonGroup {
                    WeaveSkeleton(loading = true) {
                        WeaveListRow(
                            "Payment sent",
                            subtitle = "Receipt emailed to you",
                            leading = { WeaveIconTile(Weave.icons.check) },
                        )
                    }
                }
            }
        }
    }
}

/** Signing in: root reset, a pure dissolve, nothing moves. */
@Composable
private fun CrossDissolveDemo(played: Boolean) {
    val motion = Weave.motion
    AnimatedContent(
        played,
        Modifier.fillMaxSize(),
        transitionSpec = { motion.crossDissolve() },
        label = "demo-cross-dissolve",
    ) { signedIn ->
        WeaveSurface(Modifier.fillMaxSize(), shape = Weave.shapes.control, ground = if (signedIn) Weave.colors.surfaceRaised else Weave.colors.background, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveText(if (signedIn) "Signed in" else "Signed out", style = Weave.type.title)
                WeaveText(if (signedIn) "Welcome back, Ananya" else "Your session ended", style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
        }
    }
}

/** Play switches between two peer tabs, as the bottom nav does. */
@Composable
private fun TabDemo(played: Boolean) {
    WeaveTabScreens(played) { second ->
        WeaveSurface(Modifier.fillMaxSize(), shape = Weave.shapes.control, ground = if (second) Weave.colors.surfaceRaised else Weave.colors.background) {
            Column(Modifier.padding(vertical = Weave.space.space2)) {
                if (second) {
                    WeaveListRow("Plan weekend trip", subtitle = "Sat", chevron = true, onClick = {})
                    WeaveListRow("Call grandma", subtitle = "Sun", chevron = true, onClick = {})
                } else {
                    WeaveListRow("Pay electricity bill", subtitle = "Today · ₹1,240", chevron = true, onClick = {})
                    WeaveListRow("Book dentist", subtitle = "Today · 4:30 PM", chevron = true, onClick = {})
                }
            }
        }
    }
}

@Composable
private fun DialogDemo(played: Boolean) {
    var open by remember(played) { mutableStateOf(played) }
    WeaveText("Play opens a discard confirmation", color = Weave.colors.textSecondary)
    WeaveDialog(open, { open = false }, "Discard changes?", text = "Your edits are lost.", confirmText = "Discard", onConfirm = { open = false }, danger = true)
}

@Composable
private fun PulseDemo() {
    val glow = rememberInfiniteTransition(label = "demo-pulse").animateFloat(1f, 0.35f, Weave.motion.pulse(), label = "demo-pulse-alpha")
    Dot(Modifier.graphicsLayer { alpha = glow.value })
}

/** Form validation: the error line under a field expands and closes on expandCollapse, as does the extra field. */
@Composable
private fun ExpandDemo(played: Boolean) {
    var email by remember { mutableStateOf("ananya@") }
    val reveal = Weave.motion.expandCollapse()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth(),
            label = "Email",
            placeholder = "you@example.com",
            error = if (played) null else "Enter a valid email address",
            singleLine = true,
        )
        AnimatedVisibility(played, enter = reveal.enter, exit = reveal.exit, label = "demo-expand") {
            WeaveListRow("Billing address", subtitle = "Optional", chevron = true, onClick = {})
        }
    }
}

@Composable
private fun ListDemo(played: Boolean) {
    val items = if (played) listOf("Milk", "Bread", "Eggs") else listOf("Eggs", "Milk", "Tea", "Bread")
    Column(
        Modifier.fillMaxSize().padding(horizontal = Weave.space.space4, vertical = Weave.space.space2).animateContentSize(Weave.motion.gentle()),
        verticalArrangement = Arrangement.spacedBy(Weave.space.space1),
    ) {
        WeaveForEach(items, key = { it }) { item ->
            WeaveText(item, style = Weave.type.callout)
        }
    }
}

@Composable
private fun SheetDemo(played: Boolean) {
    var open by remember(played) { mutableStateOf(played) }
    WeaveText("Play opens a sort sheet", color = Weave.colors.textSecondary)
    WeaveSheet(open, { open = false }, title = "Sort tasks") {
        WeaveGroup {
            item { WeaveListRow("Due date", selected = true, onClick = { open = false }) }
            item { WeaveListRow("Priority", onClick = { open = false }) }
            item { WeaveListRow("Title", onClick = { open = false }) }
        }
    }
}

/** Play opens a real menu growing out of its trigger's corner. */
@Composable
private fun PopoverDemo(played: Boolean) {
    var open by remember(played) { mutableStateOf(played) }
    Box(Modifier.fillMaxSize().padding(Weave.space.space2), contentAlignment = Alignment.TopEnd) {
        WeaveIconButton(Weave.icons.more, "More", { open = true })
        WeaveMenu(
            open,
            { open = false },
            anchor = WeaveMenuAnchor.FlatIconButton,
            alignment = Alignment.End,
        ) {
            WeaveMenuItem("Rename", { open = false }, icon = Weave.icons.edit)
            WeaveMenuItem("Duplicate", { open = false }, icon = Weave.icons.copy)
            WeaveMenuItem("Delete", { open = false }, icon = Weave.icons.delete, danger = true)
        }
    }
}

/**
 * Play flips the card to its other face ([WeaveMotion.flip]); with reduce motion on the two faces cross-fade in
 * place instead of turning, because the spec drives a 0→1 progress rather than an angle. The second face is only
 * pre-rotated while the card turns: with the card still, that 180 would draw its words backwards.
 */
@Composable
private fun FlipDemo(played: Boolean) {
    val turn = remember { Animatable(0f) }
    val reduced = Weave.motion.reduced
    val spec = Weave.motion.flip()
    LaunchedEffect(played) { turn.animateTo(if (played) 1f else 0f, spec) }
    Box(
        Modifier
            .size(width = Weave.space.space18 * 2, height = Weave.space.space18)
            .testTag("flip-card")
            .graphicsLayer {
                rotationY = if (reduced) 0f else turn.value * 180f
                cameraDistance = FLIP_CAMERA_DISTANCE * density
            },
    ) {
        FlipFace(
            "Question",
            Modifier.graphicsLayer {
                alpha = if (reduced) 1f - turn.value else if (turn.value < 0.5f) 1f else 0f
            },
        )
        FlipFace(
            "Answer",
            Modifier.graphicsLayer {
                if (!reduced) rotationY = 180f
                alpha = if (reduced) turn.value else if (turn.value < 0.5f) 0f else 1f
            },
        )
    }
}

/**
 * How far the camera sits from the flipping card, as a multiple of the screen density (Compose's default is 8):
 * further away, so the near edge is not stretched as it turns on a phone.
 */
private const val FLIP_CAMERA_DISTANCE = 12f

/** One face of the flip card: opaque, so the other face is hidden behind it while the card turns. */
@Composable
private fun FlipFace(text: String, modifier: Modifier = Modifier) {
    WeaveSurface(
        modifier.fillMaxSize(),
        shape = Weave.shapes.container,
        ground = Weave.colors.surfaceRaised,
        lift = WeaveLift.Raised,
        contentAlignment = Alignment.Center,
    ) { WeaveText(text, style = Weave.type.title) }
}

/**
 * Play grows the small card into its detail and back: one container travelling between the two layouts
 * ([WeaveMotion.sharedBounds]) while the content it holds fades. Reduce motion snaps the bounds, so the change is
 * the cross-dissolve the two screens already share.
 */
@Composable
private fun SharedBoundsDemo(played: Boolean) {
    val motion = Weave.motion
    SharedTransitionLayout {
        val card = rememberSharedContentState("motion-demo-card")
        AnimatedContent(played, Modifier.fillMaxSize(), transitionSpec = { motion.crossDissolve() }, label = "demo-shared-bounds") { detail ->
            // AnimatedContent hands its content the stage's full minimum size; this Box takes that constraint and
            // lets the small rest card stay small inside it, centred.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WeaveSurface(
                    Modifier
                        .testTag("shared-bounds-card")
                        .sharedBounds(card, this@AnimatedContent, boundsTransform = motion.sharedBounds())
                        .then(if (detail) Modifier.fillMaxSize() else Modifier.size(width = Weave.space.space18 * 2, height = Weave.space.space18)),
                    shape = Weave.shapes.container,
                    ground = Weave.colors.surface,
                    lift = WeaveLift.Raised,
                ) {
                    Column(Modifier.padding(Weave.space.space3), verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                        WeaveText("Weekly review", style = Weave.type.title, maxLines = 1)
                        if (detail) {
                            WeaveText("Every Sunday, 6 pm", style = Weave.type.caption, color = Weave.colors.textSecondary)
                            WeaveText("14 tasks done · 2 carried over", style = Weave.type.caption, color = Weave.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Play drains the ring over the theme's undo window ([WeaveMotion.countdown]). A countdown says how long is left, so
 * it keeps its real length with reduce motion on and with the system's animations off: [WeaveRealTimeMotion] is the
 * override every countdown screen needs, because Compose otherwise plays the whole thing in one frame.
 */
@Composable
private fun CountdownDemo(played: Boolean) {
    val remaining = remember { Animatable(1f) }
    val spec = Weave.motion.countdown(Weave.timing.undoWindow)
    LaunchedEffect(played) {
        remaining.snapTo(1f)
        if (played) withContext(WeaveRealTimeMotion) { remaining.animateTo(0f, spec) }
    }
    val ring = Weave.colors.accent
    val track = weaveTrackColor()
    val line = Weave.stroke.chartLine
    Canvas(Modifier.size(Weave.space.space18)) {
        val stroke = line.toPx()
        val inset = stroke / 2
        val arc = size.copy(width = size.width - stroke, height = size.height - stroke)
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
        drawArc(ring, -90f, 360f * remaining.value, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}
