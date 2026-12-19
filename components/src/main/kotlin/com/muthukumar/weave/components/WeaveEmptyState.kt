package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveHeading
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * The message shown where a list or screen has nothing yet: an icon or illustration, a title, a line of help and
 * up to two actions ("No tasks yet · Add a task").
 *
 * The blocking uses the shared state anatomy: a 56 dp `surfaceRaised` tile with `container` corners holding a
 * 24 dp icon or your illustration, a `title` heading, a `callout` message at most 280 dp wide and the actions
 * below it, centred at about 40% of the free height in a tall container and capped at `Weave.size.contentMaxWidth`
 * with `space8` padding. It is centred vertically when the container is exactly the block's height. It does not
 * scroll itself: in a short window (a landscape phone, the keyboard up, 200 % text or a 320 dp screen) put it in a
 * scrollable container or a lazy item, which lets all of its actions be reached. Inside a `LazyColumn` item its
 * height is unbounded and it lays out in full.
 *
 * When both [icon] and [illustration] are given, [illustration] wins and [icon] is not drawn; an icon and an
 * illustration replace each other with motion. A blank [message] is ignored, and an action (primary or secondary)
 * is shown only when its text is not blank and its callback is given, so half-given parameters never leave an
 * empty gap or a dead button.
 *
 * @param title what is empty, in a few words; it is the heading of the state.
 * @param modifier applied to the outer layout.
 * @param message one sentence on what to do next; a blank message is ignored.
 * @param icon an icon from `Weave.icons`, drawn in [Weave.colors.textTertiary]; ignored when [illustration] is given.
 * @param actionText the primary action's label, shown with [onAction].
 * @param onAction called when the primary action is tapped.
 * @param illustration a custom drawing shown instead of [icon]; takes precedence when both are given.
 * @param secondaryText the secondary action's label, shown with [onSecondary].
 * @param onSecondary called when the secondary action is tapped.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["empty", "no results", "nothing yet", "blank state", "placeholder"])
@WeaveChanged("0.2.0", "Adds an illustration and a secondary action; the title is a heading")
@Composable
public fun WeaveEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    illustration: (@Composable () -> Unit)? = null,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val action = if (actionText != null && onAction != null && actionText.isNotBlank()) actionText to onAction else null
    val secondary = if (secondaryText != null && onSecondary != null && secondaryText.isNotBlank()) secondaryText to onSecondary else null
    val leading = when {
        illustration != null -> EmptyLeading(icon = null, illustration = illustration)
        icon != null -> EmptyLeading(icon = icon, illustration = null)
        else -> null
    }
    WeaveStateLayout(
        modifier = modifier,
        title = title,
        leading = {
            WeaveVisible(leading) { current ->
                Box(contentAlignment = Alignment.Center) {
                    WeaveVisible(current.icon) { path ->
                        WeaveStateTile {
                            WeaveIcon(path, contentDescription = null, tint = Weave.colors.textSecondary, size = Weave.size.iconMd)
                        }
                    }
                    WeaveVisible(current.illustration) { art -> art() }
                }
            }
        },
        message = message,
        primaryAction = {
            WeaveVisible(action) { (text, click) ->
                WeaveStateButton(text, click, Modifier.padding(top = Weave.space.space2), kind = WeaveButtonKind.Tonal)
            }
        },
        secondaryAction = {
            WeaveVisible(secondary) { (text, click) ->
                WeaveStateButton(text, click, kind = WeaveButtonKind.Text)
            }
        },
    )
}

/**
 * The shared anatomy of the state views: a centred column, at most `Weave.size.contentMaxWidth` wide, with
 * `space8` padding; an optional leading drawing, a heading title, an optional message, optional details and optional
 * primary and secondary actions (primary first, and the buttons stack so long labels stay whole). In a container
 * taller than the block (for example with `Modifier.fillMaxSize()`) it starts at about 40% of the free height, and
 * it does not scroll itself in a short window.
 *
 * Optional slots are lambdas that are always called so their [WeaveVisible] wrappers remember an empty start and
 * open with motion when the caller fills them later; a slot that has nothing to show emits no layout node and takes
 * no gap.
 */
@Composable
internal fun WeaveStateLayout(
    modifier: Modifier,
    title: String,
    titleModifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    message: String? = null,
    details: (@Composable () -> Unit)? = null,
    primaryAction: (@Composable () -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null,
    textReveal: (() -> Float)? = null,
) {
    val space = Weave.space
    val density = LocalDensity.current
    val contentMaxPx = with(density) { Weave.size.contentMaxWidth.roundToPx() }
    val risePx = with(density) { space.space2.toPx() }
    Layout(
        modifier = modifier.fillMaxWidth().padding(space.space8),
        content = {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(space.space2),
            ) {
                if (leading != null) leading()
                Column(
                    Modifier.fillMaxWidth().then(
                        if (textReveal == null) Modifier else Modifier.graphicsLayer {
                            val r = textReveal().coerceIn(0f, 1f)
                            translationY = (1f - r) * risePx
                        },
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(space.space2),
                ) {
                    WeaveText(
                        text = title,
                        modifier = Modifier.weaveHeading().then(titleModifier),
                        style = Weave.type.title,
                        textAlign = TextAlign.Center,
                    )
                    WeaveVisible(message?.takeIf { it.isNotBlank() }) {
                        WeaveText(
                            it,
                            Modifier.widthIn(max = Weave.size.stateTextMaxWidth),
                            style = Weave.type.callout,
                            color = Weave.colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (primaryAction != null) primaryAction()
                if (secondaryAction != null) secondaryAction()
                if (details != null) details()
            }
        },
        measurePolicy = object : MeasurePolicy {
            override fun MeasureScope.measure(measurables: List<androidx.compose.ui.layout.Measurable>, constraints: Constraints): MeasureResult {
                val childWidth = if (constraints.hasBoundedWidth) minOf(constraints.maxWidth, contentMaxPx) else Constraints.Infinity
                val child = measurables.first().measure(
                    if (childWidth == Constraints.Infinity) Constraints()
                    else Constraints(minWidth = 0, maxWidth = childWidth, minHeight = 0, maxHeight = constraints.maxHeight),
                )
                val width = if (constraints.hasBoundedWidth) constraints.maxWidth else child.width
                val height = child.height
                    .coerceAtLeast(constraints.minHeight)
                    .let { if (constraints.hasBoundedHeight) it.coerceAtMost(constraints.maxHeight) else it }
                val x = ((width - child.width) / 2).coerceAtLeast(0)
                val y = ((height - child.height).coerceAtLeast(0) * STATE_FREE_HEIGHT_SHARE).roundToInt()
                return layout(width, height) { child.placeRelative(x, y) }
            }

            override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>, height: Int): Int =
                measurables.first().minIntrinsicWidth(height)

            override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>, height: Int): Int =
                measurables.first().maxIntrinsicWidth(height)

            override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>, width: Int): Int =
                measurables.first().minIntrinsicHeight(width)

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>, width: Int): Int =
                measurables.first().maxIntrinsicHeight(width)
        },
    )
}

/** The state block sits just above the middle of the free height. */
private const val STATE_FREE_HEIGHT_SHARE = 0.4f

/** What the empty state shows above its title: a custom illustration wins over the icon; either appears and leaves with motion. */
private class EmptyLeading(
    val icon: ImageVector?,
    val illustration: (@Composable () -> Unit)?,
)

/** A state action: the button's surface, look and 48dp target, with a label that wraps whole rather than ellipsing at 200% text. */
@Composable
internal fun WeaveStateButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: WeaveButtonKind,
) {
    WeaveButtonChrome(
        action = WeaveAction.Click(onClick),
        look = kind.look(),
        size = WeaveButtonSize.Medium,
        modifier = modifier,
        label = {
            WeaveText(text, style = Weave.type.label, textAlign = TextAlign.Center)
        },
    )
}

/** The size of a state view's icon tile: 56 dp, built from the spacing tokens. */
@Composable
internal fun weaveStateTileSize(): Dp = Weave.space.space14

/** The raised tile behind a state view's icon: 56 dp across, `container` corners, with the icon centred. */
@Composable
internal fun WeaveStateTile(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    WeaveSurface(
        modifier.size(weaveStateTileSize()),
        shape = Weave.shapes.container,
        ground = Weave.colors.surfaceRaised,
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * A one-action gate for retries: a second tap inside the platform's double-tap window belongs to the first press,
 * and once the window passes the control is ready again. A caller that answers late or never cannot leave it stuck.
 */
@Stable
internal class WeaveTapGate {
    var blocked: Boolean by mutableStateOf(false)
        private set

    fun take(action: () -> Unit) {
        if (!blocked) {
            blocked = true
            action()
        }
    }

    fun release() {
        blocked = false
    }
}

@Composable
internal fun rememberWeaveTapGate(): WeaveTapGate {
    val timeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val gate = remember { WeaveTapGate() }
    LaunchedEffect(gate.blocked) {
        if (!gate.blocked) return@LaunchedEffect
        delay(timeout)
        gate.release()
    }
    return gate
}

@Preview
@Composable
private fun WeaveEmptyStatePreview() {
    WeavePreview { WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check, actionText = "Add a task", onAction = {}) }
}

@Preview
@Composable
private fun WeaveEmptyStateIllustrationPreview() {
    WeavePreview {
        WeaveEmptyState(
            "No photos yet",
            message = "Photos you add show up here.",
            illustration = { WeaveIcon(Weave.icons.image, contentDescription = null, size = Weave.size.iconLg) },
            actionText = "Add photos",
            onAction = {},
            secondaryText = "Try a different account",
            onSecondary = {},
        )
    }
}
