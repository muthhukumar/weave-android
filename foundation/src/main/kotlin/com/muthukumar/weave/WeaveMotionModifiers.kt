package com.muthukumar.weave

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Press feedback for anything tappable: scales slightly while pressed, using the theme's press scale and
 * the snappy spec. Pass the same interaction source as the item's `clickable`.
 */
public fun Modifier.pressFeedback(interactionSource: InteractionSource): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = Weave.motion
    val scale by animateFloatAsState(if (pressed) motion.pressScale else 1f, motion.snappy(), label = "press")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Opt-in: animates a lazy list item's insert, remove and move with Weave motion, for lists whose items
 * change while on screen (adding, deleting, reordering). Plain scrolling lists don't need it: nothing
 * animates while scrolling. Call inside `items(…, key = { … }) { }`: `Modifier.animateWeaveItem(this, Weave.motion)`.
 * Use this instead of `Modifier.animateItem()`.
 */
public fun Modifier.animateWeaveItem(scope: LazyItemScope, motion: WeaveMotion): Modifier {
    val m = motion.listItemPlacement()
    return with(scope) { this@animateWeaveItem.animateItem(fadeInSpec = m.fadeIn, placementSpec = m.placement, fadeOutSpec = m.fadeOut) }
}

/**
 * Opt-in: animates a lazy grid item's insert, remove and move with Weave motion (see the list overload).
 * Call inside a `LazyVerticalGrid`'s `items(…, key = { … }) { }`: `Modifier.animateWeaveItem(this, Weave.motion)`.
 */
public fun Modifier.animateWeaveItem(scope: LazyGridItemScope, motion: WeaveMotion): Modifier {
    val m = motion.listItemPlacement()
    return with(scope) { this@animateWeaveItem.animateItem(fadeInSpec = m.fadeIn, placementSpec = m.placement, fadeOutSpec = m.fadeOut) }
}
