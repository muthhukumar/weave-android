package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveIconButton: its two sizes, its loading state, its badge, and the one node a screen reader hears. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconButtonTest {
    @get:Rule val compose = createComposeRule()

    /**
     * The icon button sheet: both sizes with and without a ground, disabled, loading, and every badge — one cell per
     * theme, mode and font scale. The gaps are generous because a badge hangs past its icon and takes no room.
     */
    @Test
    fun iconButton() = compose.weaveSnapshot("WeaveIconButton", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space6), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.close, "Close", {}, ground = true)
                WeaveIconButton(Weave.icons.more, "More", {})
                WeaveIconButton(Weave.icons.delete, "Delete", {}, enabled = false, ground = true)
                WeaveIconButton(Weave.icons.refresh, "Refresh", {}, loading = true, ground = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space6), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.close, "Close", {}, ground = true, size = WeaveIconButtonSize.Small)
                WeaveIconButton(Weave.icons.more, "More", {}, size = WeaveIconButtonSize.Small)
                WeaveIconButton(Weave.icons.delete, "Delete", {}, enabled = false, ground = true, size = WeaveIconButtonSize.Small)
                WeaveIconButton(Weave.icons.refresh, "Refresh", {}, loading = true, ground = true, size = WeaveIconButtonSize.Small)
            }
            // Two per row at a generous gap: at font scale 2 the pill grows and hangs past its button, and it must
            // not touch the next one.
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space10), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.inbox, "Inbox", {}, ground = true, badge = WeaveBadgeValue.Dot)
                WeaveIconButton(Weave.icons.inbox, "Inbox", {}, ground = true, badge = WeaveBadgeValue.Count(3))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space10), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.inbox, "Inbox", {}, ground = true, size = WeaveIconButtonSize.Small, badge = WeaveBadgeValue.Count(128))
                WeaveIconButton(Weave.icons.inbox, "Inbox", {}, ground = true, badge = WeaveBadgeValue.Count(4), loading = true)
            }
        }
    }

    /** The keyboard's ring, on the whole touch target's circle, in every theme and mode. */
    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveIconButton", "icon-button") {
        WeaveIconButton(Weave.icons.close, "Close", {}, Modifier.testTag("icon-button"), ground = true)
    }

    /**
     * Both sizes take their tap on a full 48dp target, and a small one draws a small icon: the circle shrinks, the
     * target does not.
     */
    @Test
    fun bothSizesTakeATapOnAFullTouchTarget() {
        var touch = 0.dp
        var small = 0.dp
        var medium = 0.dp
        compose.setWeaveContent {
            touch = Weave.size.touchMin
            small = Weave.size.iconSm
            medium = Weave.size.iconMd
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconButton(Weave.icons.close, "Small", {}, Modifier.testTag("small"), size = WeaveIconButtonSize.Small)
                WeaveIconButton(Weave.icons.close, "Medium", {}, Modifier.testTag("medium"))
            }
        }
        for (tag in listOf("small", "medium")) {
            val bounds = compose.onNodeWithTag(tag).getBoundsInRoot()
            assertEquals("$tag is a full touch target wide", touch.value, bounds.width.value, 1f)
            assertEquals("$tag is a full touch target tall", touch.value, bounds.height.value, 1f)
        }
        val smallIcon = compose.onNodeWithContentDescription("Small", useUnmergedTree = true).getBoundsInRoot()
        val mediumIcon = compose.onNodeWithContentDescription("Medium", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("the small circle's icon", small.value, smallIcon.width.value, 1.5f)
        assertEquals("the standard icon", medium.value, mediumIcon.width.value, 1.5f)
        compose.assertWeaveA11y()
    }

    /** The badge and the button are one node: the name, then the count, then the role. */
    @Test
    fun theBadgeJoinsTheButtonIntoOneNode() {
        compose.setWeaveContent { WeaveIconButton(Weave.icons.inbox, "Inbox", {}, badge = WeaveBadgeValue.Count(3)) }
        compose.onNodeWithContentDescription("Inbox").assert(
            SemanticsMatcher("the button says its name and then the count") { node ->
                node.config[SemanticsProperties.ContentDescription] == listOf("Inbox", "3 new")
            },
        )
        assertEquals("one clickable node, not two", 1, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    /**
     * "99+" is wider than a small button's circle. It is drawn whole — as wide as the same badge on a bare icon,
     * which nothing can clip — and it takes no room, so the button keeps its 48dp width.
     */
    @Test
    fun aCountWiderThanASmallButtonIsDrawnWhole() {
        var touch = 0.dp
        compose.setWeaveContent {
            touch = Weave.size.touchMin
            Row(
                Modifier.padding(Weave.space.space8),
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeaveIconButton(
                    Weave.icons.inbox,
                    "Inbox",
                    {},
                    Modifier.testTag("small"),
                    ground = true,
                    size = WeaveIconButtonSize.Small,
                    badge = WeaveBadgeValue.Count(128),
                )
                WeaveBadgedBox(WeaveBadgeValue.Count(128)) { WeaveIcon(Weave.icons.inbox, "Bare", size = Weave.size.iconSm) }
            }
        }
        assertEquals(
            "the badge did not widen the button",
            touch.value,
            compose.onNodeWithTag("small").getBoundsInRoot().width.value,
            1f,
        )
        val runs = redRuns(compose.onRoot().captureToImage().toPixelMap())
        assertEquals("two badges are drawn: $runs", 2, runs.size)
        assertEquals("the pill on the button is the whole pill, not a clipped one: $runs", runs[1].last - runs[1].first, runs[0].last - runs[0].first)
    }

    /** Loading keeps the ground and the size, says it is loading on the button's own node, and takes no tap. */
    @Test
    fun loadingKeepsItsSizeAndSaysSo() {
        var loading by mutableStateOf(false)
        var taps = 0
        compose.setWeaveContent {
            WeaveIconButton(
                Weave.icons.refresh,
                "Sync",
                { taps++ },
                Modifier.testTag("button"),
                ground = true,
                loading = loading,
                badge = WeaveBadgeValue.Count(3),
            )
        }
        val before = compose.onNodeWithTag("button").getBoundsInRoot()
        compose.onNodeWithTag("button").assertIsEnabled()
        loading = true
        compose.waitForIdle()
        assertEquals("the button never changes size", before, compose.onNodeWithTag("button").getBoundsInRoot())
        compose.onNodeWithTag("button").assertIsNotEnabled()
        compose.onNodeWithTag("button").assert(
            SemanticsMatcher("the node says it is loading") { node ->
                node.config[SemanticsProperties.ContentDescription] == listOf("Sync, loading")
            },
        )
        assertEquals(
            "the badge is hidden while loading",
            0,
            compose.onAllNodesWithContentDescription("3 new").fetchSemanticsNodes().size,
        )
        compose.onNodeWithTag("button").performClick()
        assertEquals("a loading button ignores taps", 0, taps)
        compose.assertWeaveA11y()
    }

    /** Leaving loading brings the icon and its badge back, on the same one node. */
    @Test
    fun leavingLoadingRestoresTheIconAndItsBadge() {
        var loading by mutableStateOf(true)
        compose.setWeaveContent {
            WeaveIconButton(Weave.icons.inbox, "Inbox", {}, loading = loading, badge = WeaveBadgeValue.Count(3))
        }
        compose.onNodeWithContentDescription("Inbox, loading").assertExists()
        loading = false
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Inbox").assert(
            SemanticsMatcher("the name and the count are back") { node ->
                node.config[SemanticsProperties.ContentDescription] == listOf("Inbox", "3 new")
            },
        )
    }

    /** A disabled button is disabled to Android and takes no tap, while still saying what it would do. */
    @Test
    fun aDisabledButtonIsDisabledAndTakesNoTap() {
        var taps = 0
        compose.setWeaveContent {
            WeaveIconButton(Weave.icons.delete, "Delete", { taps++ }, enabled = false)
        }
        compose.onNodeWithContentDescription("Delete").assertIsNotEnabled().performClick()
        assertEquals(0, taps)
        compose.assertWeaveA11y()
    }

    /** Every state of the button passes the accessibility check: both sizes, loading, disabled, and a badge. */
    @Test
    fun everyStatePassesTheAccessibilityCheck() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveIconButton(Weave.icons.close, "Close", {}, ground = true)
                    WeaveIconButton(Weave.icons.more, "More", {})
                    WeaveIconButton(Weave.icons.delete, "Delete", {}, enabled = false, ground = true)
                    WeaveIconButton(Weave.icons.refresh, "Refresh", {}, loading = true, ground = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveIconButton(Weave.icons.close, "Close small", {}, ground = true, size = WeaveIconButtonSize.Small)
                    WeaveIconButton(Weave.icons.delete, "Delete small", {}, enabled = false, ground = true, size = WeaveIconButtonSize.Small)
                    WeaveIconButton(Weave.icons.inbox, "Inbox", {}, ground = true, badge = WeaveBadgeValue.Count(3))
                    WeaveIconButton(Weave.icons.inbox, "Inbox dot", {}, ground = true, size = WeaveIconButtonSize.Small, badge = WeaveBadgeValue.Dot)
                }
            }
        }
        compose.assertWeaveA11y()
    }

    /** The columns a badge's ground is drawn in, as runs of touching columns: one run per badge pill. */
    private fun redRuns(image: PixelMap): List<IntRange> {
        val columns = (0 until image.width).filter { x ->
            (0 until image.height).any { y ->
                val pixel = image[x, y]
                pixel.alpha > 0.05f && pixel.red > 0.45f && pixel.green < 0.45f && pixel.blue < 0.45f
            }
        }
        val runs = mutableListOf<IntRange>()
        for (x in columns) {
            val last = runs.lastOrNull()
            if (last != null && x == last.last + 1) runs[runs.lastIndex] = last.first..x else runs += x..x
        }
        return runs
    }
}