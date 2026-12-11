package com.muthukumar.weave

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.ui.Modifier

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
