package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.tide.TideTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The empty state: its existing look, new illustration and secondary action, motion, a11y and small windows. */
@RunWith(RobolectricTestRunner::class)
class WeaveEmptyStateTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun emptyState() = compose.weaveSnapshot("WeaveEmptyState", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check, actionText = "Add a task", onAction = {})
    }

    @Test
    fun emptyStateStates() = compose.weaveSnapshot("WeaveEmptyState_states", weaveVariants(TestThemes.all)) {
        WeaveEmptyState(
            "No photos yet",
            message = "Photos you add to this album show up here.",
            illustration = {
                WeaveSurface(
                    Modifier.height(Weave.space.space14).width(Weave.space.space14),
                    shape = Weave.shapes.round,
                    ground = Weave.colors.accentSubtle,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveIcon(Weave.icons.image, contentDescription = null, tint = Weave.colors.accentText, size = Weave.size.iconXl)
                }
            },
            actionText = "Add photos",
            onAction = {},
            secondaryText = "Try a different account",
            onSecondary = {},
        )
    }

    @Test
    fun emptyStateLongCopy() = compose.weaveSnapshot("WeaveEmptyState_long", weaveVariants(TestThemes.all)) {
        WeaveEmptyState(
            "No results for \"முருகன்\"",
            message = "Try a shorter search or check the spelling.",
            icon = Weave.icons.search,
            actionText = "Try a different account",
            onAction = {},
            secondaryText = "Clear the search",
            onSecondary = {},
        )
    }

    /** When both are given, the illustration wins: changing the unused icon leaves every pixel the same. */
    @Test
    fun iconAndIllustrationTogetherDrawOnlyTheIllustration() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(Modifier.width(300.dp)) {
                WeaveEmptyState(
                    "No photos yet",
                    Modifier.testTag("art-with-icon"),
                    message = "Photos you add show up here.",
                    icon = Weave.icons.check,
                    illustration = { WeaveSurface(Modifier.height(Weave.space.space14).width(Weave.space.space14), ground = Weave.colors.accentSubtle) {} },
                )
                WeaveEmptyState(
                    "No photos yet",
                    Modifier.testTag("art-only"),
                    message = "Photos you add show up here.",
                    illustration = { WeaveSurface(Modifier.height(Weave.space.space14).width(Weave.space.space14), ground = Weave.colors.accentSubtle) {} },
                )
            }
        }
        compose.waitForIdle()
        val withIcon = compose.onNodeWithTag("art-with-icon").captureToImage().toPixelMap().buffer.copyOf()
        val without = compose.onNodeWithTag("art-only").captureToImage().toPixelMap().buffer.copyOf()
        assertTrue("the icon is not drawn under an illustration", withIcon.contentEquals(without))
    }

    /** Half-given parameters leave no empty gap and no dead button; an action with both parts fires. */
    @Test
    fun halfGivenParametersLeaveNoGapOrDeadButton() {
        var clicks = 0
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveEmptyState("Nothing here", Modifier.testTag("bare"))
                WeaveEmptyState(
                    "Nothing here",
                    Modifier.testTag("blank"),
                    message = "   ",
                    actionText = "Dead action",
                    secondaryText = "Import",
                )
            }
            WeaveEmptyState("Nothing here", actionText = "Add a task", onAction = { clicks++ })
        }
        compose.waitForIdle()
        val bare = compose.onNodeWithTag("bare").fetchSemanticsNode().boundsInRoot.height
        val blank = compose.onNodeWithTag("blank").fetchSemanticsNode().boundsInRoot.height
        assertEquals("blank message and callbacks-less actions add no gap", bare, blank)
        compose.onNodeWithText("Dead action").assertDoesNotExist()
        assertEquals("only the complete action is a button", 1, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        compose.onNodeWithText("Add a task").performClick()
        assertEquals("the complete action fires", 1, clicks)
    }

    /** An action that arrives later opens its place over several frames, and collapses the same way. */
    @Test
    fun anActionOpensAndClosesWithMotion() {
        var visible by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveEmptyState(
                "No tasks yet",
                Modifier.testTag("state"),
                message = "Tasks you add show up here.",
                icon = Weave.icons.check,
                actionText = if (visible) "Add a task" else null,
                onAction = if (visible) ({}) else null,
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val closed = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        visible = true
        Snapshot.sendApplyNotifications()
        val opening = (0 until 40).map {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        }
        assertTrue("opening takes more than four heights: ${opening.distinct()}", opening.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        val open = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        assertTrue(open > closed)
        visible = false
        Snapshot.sendApplyNotifications()
        val closing = (0 until 40).map {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        }
        assertTrue("closing takes more than four heights: ${closing.distinct()}", closing.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(closed, compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height)
    }

    /** Two long button labels stack one above the other, each inside the window and whole at normal text. */
    @Test
    fun bothLongButtonsStackWholeAt360Dp() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveEmptyState(
                "No access",
                Modifier.testTag("state"),
                message = "Ask an admin to invite you.",
                icon = Weave.icons.lock,
                actionText = "Try a different account",
                onAction = {},
                secondaryText = "Request access",
                onSecondary = {},
            )
        }
        compose.waitForIdle()
        val root = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
        val primaryNode = compose.onNodeWithText("Try a different account").fetchSemanticsNode()
        val secondaryNode = compose.onNodeWithText("Request access").fetchSemanticsNode()
        val primary = primaryNode.boundsInRoot
        val secondary = secondaryNode.boundsInRoot
        assertTrue("the primary sits above the secondary", primary.bottom <= secondary.top + 1f)
        assertTrue("the primary stays inside the window", primary.left >= root.left - 1f && primary.right <= root.right + 1f)
        assertTrue("the secondary stays inside the window", secondary.left >= root.left - 1f && secondary.right <= root.right + 1f)
        val primaryDp = primary.height / primaryNode.layoutInfo.density.density
        val secondaryDp = secondary.height / secondaryNode.layoutInfo.density.density
        assertTrue("the buttons are at least 48dp tall: ${primaryDp}dp and ${secondaryDp}dp", primaryDp >= 47.5f && secondaryDp >= 47.5f)
    }

    /** Under reduce motion an action is at its full height at once (the short fade is the only motion). */
    @Test
    fun reduceMotionOpensAnActionAtFullHeightAtOnce() {
        var visible by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveEmptyState(
                "No tasks yet",
                Modifier.testTag("state"),
                actionText = if (visible) "Add a task" else null,
                onAction = if (visible) ({}) else null,
            )
        }
        compose.mainClock.advanceTimeByFrame()
        val closed = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        visible = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val first = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        compose.mainClock.advanceTimeBy(1_000)
        val settled = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot.height
        assertTrue(first > closed)
        assertEquals("reduce motion snaps the height", settled, first)
    }

    /** The heading is spoken as a heading, the icon says nothing, and TalkBack reads title then message then actions. */
    @Test
    fun headingIconAndTalkBackOrder() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveEmptyState(
                "No tasks yet",
                message = "Tasks you add show up here.",
                icon = Weave.icons.check,
                actionText = "Add a task",
                onAction = {},
                secondaryText = "Import",
                onSecondary = {},
            )
        }
        compose.onNodeWithText("No tasks yet").assert(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit))
        val title = compose.onNodeWithText("No tasks yet").fetchSemanticsNode().boundsInRoot
        val message = compose.onNodeWithText("Tasks you add show up here.").fetchSemanticsNode().boundsInRoot
        val primary = compose.onNodeWithText("Add a task").fetchSemanticsNode().boundsInRoot
        val secondary = compose.onNodeWithText("Import").fetchSemanticsNode().boundsInRoot
        assertTrue("title, message, primary, secondary", title.bottom <= message.top + 1f && message.bottom <= primary.top + 1f && primary.bottom <= secondary.top + 1f)
        assertTrue("the icon is decorative", compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size == 2)
        compose.assertWeaveA11y()
    }

    /** As the whole screen it relies on the caller's scroll: in a short window the action can be scrolled to and tapped. */
    @Test
    fun aShortScreenScrollsToItsAction() {
        var clicks = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.height(320.dp).width(360.dp)) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            WeaveEmptyState(
                                "No tasks yet",
                                message = "Tasks you add show up here, and when you add one it appears in your Today list.",
                                icon = Weave.icons.check,
                                actionText = "Add a task",
                                onAction = { clicks++ },
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Add a task").performScrollTo().performClick()
        assertEquals("the action is reachable in a short window", 1, clicks)
        compose.assertWeaveA11y()
    }

    /** In a LazyColumn item, whose height is unbounded, it lays out in full without crashing. */
    @Test
    fun insideALazyColumnItemWithUnboundedHeightItLaysOutInFull() {
        var clicks = 0
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "empty") {
                    WeaveEmptyState(
                        "No tasks yet",
                        message = "Tasks you add show up here.",
                        icon = Weave.icons.check,
                        actionText = "Add a task",
                        onAction = { clicks++ },
                        secondaryText = "Import",
                        onSecondary = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("No tasks yet").assertExists()
        compose.onNodeWithText("Add a task").performScrollTo().performClick()
        assertEquals(1, clicks)
        compose.assertWeaveA11y()
    }

    /** A parent as tall as its tallest child gets the same height as anywhere else, at normal and double text. */
    @Test
    fun answersAParentThatAsksForItsIntrinsicHeight() {
        var fontScale by mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                        WeaveEmptyState("No tasks yet", Modifier.testTag("plain"), message = "Tasks you add show up here.", icon = Weave.icons.check, actionText = "Add a task", onAction = {})
                        Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                            WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check, actionText = "Add a task", onAction = {})
                        }
                    }
                }
            }
        }
        for (font in listOf(1f, 2f)) {
            fontScale = font
            compose.waitForIdle()
            val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
            val row = compose.onNodeWithTag("row").fetchSemanticsNode().size.height
            assertTrue(plain > 0)
            assertEquals("font $font", plain, row)
        }
    }

    /** A long action label wraps whole at 200% text instead of ending in an ellipsis. */
    @Test
    fun longActionLabelsWrapWholeAt200PercentText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                TideTheme(reduceMotion = true) {
                    Box(Modifier.width(360.dp)) {
                        WeaveEmptyState(
                            "No results",
                            message = "Try a shorter search.",
                            actionText = "Try a different account",
                            onAction = {},
                            secondaryText = "Clear the search",
                            onSecondary = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val primary = textLayout("Try a different account")
        assertTrue("the long primary wraps over more than one line: ${primary.lineCount}", primary.lineCount > 1)
        assertFalse("the primary label is whole", primary.didOverflowWidth || primary.isLineEllipsized(primary.lineCount - 1))
        val secondary = textLayout("Clear the search")
        assertFalse("the secondary label is whole", secondary.didOverflowWidth || secondary.isLineEllipsized(secondary.lineCount - 1))
        compose.assertWeaveA11y()
    }

    private fun textLayout(text: String): TextLayoutResult {
        val node = compose.onNodeWithText(text).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        val action = requireNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action) { "no text layout for $text" }
        assertTrue("the text layout was read", action(layouts))
        return layouts.last()
    }

    /** Right to left the column still centres every line and the actions. */
    @Test
    fun centresInRightToLeft() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveEmptyState(
                    "لا توجد مهام",
                    Modifier.testTag("state"),
                    message = "ستظهر المهام التي تضيفها هنا.",
                    icon = Weave.icons.check,
                    actionText = "أضف مهمة",
                    onAction = {},
                )
            }
        }
        compose.waitForIdle()
        val root = compose.onNodeWithTag("state").fetchSemanticsNode().boundsInRoot
        val title = compose.onNodeWithText("لا توجد مهام").fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithText("أضف مهمة").fetchSemanticsNode().boundsInRoot
        assertEquals("the title is centred", root.center.x, title.center.x, 1f)
        assertEquals("the action is centred", root.center.x, action.center.x, 1f)
    }
}
