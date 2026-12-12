package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.animateWeaveColor

/**
 * An icon from the theme's icon roles (`Weave.icons.search`), tinted and sized from tokens. Swapping the
 * icon fades through and a changing tint cross-fades, so `WeaveIcon(if (done) Weave.icons.check else …)`
 * needs no extra animation.
 *
 * @param icon a role from `Weave.icons`; changes fade through.
 * @param contentDescription what the icon means for screen readers; null when it is decorative
 *   (the text next to it already says it).
 * @param modifier applied to the icon box.
 * @param tint a colour from `Weave.colors`; changes cross-fade. By default the ink of the surface it sits on.
 * @param size `Weave.size.iconSm`, `iconMd` or `iconLg`.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Weave.contentColor,
    size: Dp = Weave.size.iconMd,
) {
    val animatedTint = animateWeaveColor(tint)
    IconContent(icon, contentDescription, { animatedTint.value }, size, modifier)
}

/**
 * [WeaveIcon] in a colour that is already animated frame by frame (a [com.muthukumar.weave.WeaveSelection]'s
 * share): [tint] is read while drawing, so the icon repaints without recomposing.
 *
 * @param icon a role from `Weave.icons`; changes fade through.
 * @param contentDescription what the icon means for screen readers; null when it is decorative.
 * @param tint the colour, read on every draw.
 * @param modifier applied to the icon box.
 * @param size `Weave.size.iconSm`, `iconMd` or `iconLg`.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveIcon(
    icon: ImageVector,
    contentDescription: String?,
    tint: ColorProducer,
    modifier: Modifier = Modifier,
    size: Dp = Weave.size.iconMd,
) {
    IconContent(icon, contentDescription, tint, size, modifier)
}

@Composable
private fun IconContent(icon: ImageVector, contentDescription: String?, tint: ColorProducer, size: Dp, modifier: Modifier) {
    // Most icons never change: the swap transition is only set up once one does, starting from the icon shown first.
    val swap = remember { IconSwap(icon) }
    if (icon != swap.first) swap.swapped = true
    if (!swap.swapped) {
        IconImage(icon, contentDescription, tint, modifier.size(size))
        return
    }
    val motion = Weave.motion
    val state = remember { MutableTransitionState(swap.first) }
    state.targetState = icon
    rememberTransition(state, label = "weave-icon").AnimatedContent(
        modifier = modifier.size(size),
        transitionSpec = { motion.fadeThrough() },
        contentAlignment = Alignment.Center,
    ) { shown -> IconImage(shown, contentDescription, tint, Modifier.size(size)) }
}

private class IconSwap(val first: ImageVector) {
    var swapped = false
}

/** Draws [icon] itself, so its [tint] is read in the draw phase (Compose's `Image` takes its colour filter in composition). */
@Composable
private fun IconImage(icon: ImageVector, contentDescription: String?, tint: ColorProducer, modifier: Modifier) {
    val painter = rememberVectorPainter(icon)
    val filter = remember { TintFilter() }
    val described = if (contentDescription == null) {
        Modifier
    } else {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    }
    Spacer(
        modifier.then(described).drawBehind {
            // Fitted and centred, as icons that are not square must keep their proportions.
            val natural = painter.intrinsicSize
            val scale = minOf(size.width / natural.width, size.height / natural.height)
            val fitted = Size(natural.width * scale, natural.height * scale)
            translate((size.width - fitted.width) / 2, (size.height - fitted.height) / 2) {
                with(painter) { draw(fitted, colorFilter = filter.of(tint())) }
            }
        },
    )
}

/** Keeps the last colour filter, so a resting icon allocates nothing when it is drawn again. */
private class TintFilter {
    private var color = Color.Unspecified
    private var filter: ColorFilter? = null

    fun of(next: Color): ColorFilter? {
        if (filter == null || next != color) {
            color = next
            filter = ColorFilter.tint(next)
        }
        return filter
    }
}

@Preview
@Composable
private fun WeaveIconPreview() {
    WeavePreview { WeaveIcon(Weave.icons.search, contentDescription = "Search") }
}
