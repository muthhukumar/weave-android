package com.muthukumar.weave.templates

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import com.muthukumar.weave.Weave

/**
 * A page whose hero says the title: the bar says it only once the hero's own heading has scrolled under the bar, so it
 * is on screen once. Put [bar] on the top bar, [hero] on the hero, and give [alpha] to `WeaveTopBar(titleAlpha = …)`.
 */
@Stable
internal class HeroTitle(under: MutableState<Boolean>) {
    /** Whether the heading has passed under the bar. Saved, so a rotation doesn't fade the title out and in again. */
    var under: Boolean by under
        private set
    var heroHeight: Int by mutableIntStateOf(0)
        private set
    val fade = Animatable(0f)
    val alpha: () -> Float = { fade.value }

    private var barBottom = 0f
    private var heroTop = 0f
    private var titleBottom = Float.NaN // until it has been looked for

    val bar: Modifier = Modifier.onGloballyPositioned {
        barBottom = it.boundsInRoot().bottom
        update()
    }

    val hero: Modifier = Modifier.semantics { this[HeroKey] = Unit }.onGloballyPositioned {
        heroTop = it.positionInRoot().y
        heroHeight = it.size.height
        update()
    }

    /** Finds the hero's heading. A hero without one doesn't say the title, so the bar always does. */
    fun measure(root: SemanticsNode?) {
        titleBottom = root?.findHero()?.topHeading()?.let { it.positionInRoot.y + it.size.height - heroTop } ?: Float.NEGATIVE_INFINITY
        update()
    }

    private fun update() {
        if (barBottom > 0f && !titleBottom.isNaN()) under = heroTop + titleBottom <= barBottom
    }
}

/** [inHero] is whether a hero is on the page now; [gone] whether it has been scrolled so far away that it isn't composed. */
@Composable
internal fun rememberHeroTitle(inHero: Boolean, gone: Boolean = false): HeroTitle {
    val under = rememberSaveable { mutableStateOf(false) }
    val title = remember { HeroTitle(under) }
    val shown = !inHero || gone || title.under
    val motion = Weave.motion
    val first = remember { FirstFade() }
    LaunchedEffect(shown) {
        val target = if (shown) 1f else 0f
        if (first.pending) title.fade.snapTo(target) else title.fade.animateTo(target, motion.enter())
        first.pending = false
    }
    val view = LocalView.current
    LaunchedEffect(title.heroHeight, inHero) {
        if (inHero && title.heroHeight > 0) title.measure((view as? RootForTest)?.semanticsOwner?.rootSemanticsNode)
    }
    return title
}

private class FirstFade {
    var pending = true
}

/** Marks the hero in the semantics tree, so that its own title is found and never the bar's. */
private val HeroKey = SemanticsPropertyKey<Unit>("WeaveHero")

private fun SemanticsNode.findHero(): SemanticsNode? =
    if (config.getOrNull(HeroKey) != null) this else children.firstNotNullOfOrNull { it.findHero() }

/**
 * The topmost heading in this node: the hero's own title when it sets one. Positions are whole ones, not what is left
 * after clipping, because the hero may be half under the bar.
 */
private fun SemanticsNode.topHeading(): SemanticsNode? {
    val below = children.mapNotNull { it.topHeading() }
    val own = takeIf { config.getOrNull(SemanticsProperties.Heading) != null && size.height > 0 }
    return (below + listOfNotNull(own)).minByOrNull { it.positionInRoot.y }
}
