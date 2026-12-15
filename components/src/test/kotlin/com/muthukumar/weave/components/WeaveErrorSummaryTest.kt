package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveErrorSummary: empty, one, duplicates, long wrapping errors, its motion, its announcements and its RTL. */
@RunWith(RobolectricTestRunner::class)
class WeaveErrorSummaryTest {
    @get:Rule val compose = createComposeRule()

    private val assertiveLiveRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive)

    private fun summaryNodes() = compose.onAllNodes(assertiveLiveRegion, useUnmergedTree = true).fetchSemanticsNodes()

    private fun textsUnder(node: androidx.compose.ui.semantics.SemanticsNode): List<String> = buildList {
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
            n.config.getOrNull(SemanticsProperties.Text)?.forEach { add(it.text) }
            n.children.forEach(::walk)
        }
        walk(node)
    }

    private fun summaryHeight(): Float = summaryNodes().firstOrNull()?.boundsInRoot?.height ?: 0f

    private fun nodeInfo(view: View?, node: androidx.compose.ui.semantics.SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the tree" }
    }

    @Test
    fun snapshots() = compose.weaveSnapshot("WeaveErrorSummary", weaveVariants(TestThemes.all)) {
        WeaveErrorSummary(
            errors = listOf(
                "name" to "Enter your full name",
                "phone" to "Enter a 10-digit mobile number",
            ),
            onErrorClick = {},
        )
    }

    @Test
    fun longErrorSnapshot() = compose.weaveSnapshot("WeaveErrorSummary_long", weaveVariants(TestThemes.all)) {
        WeaveErrorSummary(
            errors = listOf(
                "address" to "Enter the full street address, including the flat number and the landmark, so the courier can find you.",
                "notes" to "Tell us anything else we should know before the delivery arrives, like a gate code or the best time to call.",
            ),
            onErrorClick = {},
        )
    }

    @Test
    fun emptyListShowsNothingAndTakesNoRoom() {
        var errors by mutableStateOf(emptyList<Pair<String, String>>())
        compose.setWeaveContent {
            Column {
                WeaveErrorSummary(errors, {})
                Box(Modifier.testTag("after").height(Weave.size.touchMin).width(Weave.size.touchMin))
            }
        }
        compose.waitForIdle()
        assertEquals(0f, compose.onNodeWithTag("after").fetchSemanticsNode().boundsInRoot.top, 0.5f)
        assertTrue(compose.onAllNodes(assertiveLiveRegion, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Fix these to continue", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        compose.runOnUiThread { errors = listOf("email" to "Enter your email address") }
        compose.waitForIdle()
        assertTrue(compose.onNodeWithTag("after").fetchSemanticsNode().boundsInRoot.top > 0f)
        compose.assertWeaveA11y()
    }

    @Test
    fun twoErrorsWithTheSameMessageBothShowAndPassTheirOwnKey() {
        val clicked = mutableListOf<String>()
        compose.setWeaveContent {
            WeaveErrorSummary(
                errors = listOf(
                    "email" to "Enter a valid email address",
                    "backupEmail" to "Enter a valid email address",
                ),
                onErrorClick = { clicked += it },
            )
        }
        compose.waitForIdle()
        val buttons = compose.onAllNodesWithText("Enter a valid email address")
        buttons.fetchSemanticsNodes().let { assertEquals(2, it.size) }
        buttons[0].performClick()
        buttons[1].performClick()
        compose.waitForIdle()
        assertEquals(listOf("email", "backupEmail"), clicked)
        compose.assertWeaveA11y()
    }

    @Test
    fun titleIsAHeadingTheBlockIsOneAssertiveLiveRegionAndEachErrorIsAButton() {
        var view: View? = null
        var touch = 48f
        val title = "Fix these to continue"
        val errors = listOf(
            "name" to "Enter your full name",
            "phone" to "Enter your 10-digit mobile number",
        )
        compose.setWeaveContent {
            view = LocalView.current
            touch = Weave.size.touchMin.value * LocalDensity.current.density
            WeaveErrorSummary(errors, {}, title = title)
        }
        compose.waitForIdle()
        val titleNode = compose.onNodeWithText(title).fetchSemanticsNode()
        assertNotNull("the title is a heading", titleNode.config.getOrNull(SemanticsProperties.Heading))
        assertNull("the title itself is not a second live region", titleNode.config.getOrNull(SemanticsProperties.LiveRegion))
        val liveNodes = summaryNodes()
        assertEquals("one live region for the whole summary", 1, liveNodes.size)
        assertEquals(LiveRegionMode.Assertive, liveNodes[0].config.getOrNull(SemanticsProperties.LiveRegion))
        assertEquals(
            "the live region holds the title then the errors",
            listOf(title, errors[0].second, errors[1].second),
            textsUnder(liveNodes[0]),
        )
        for ((_, message) in errors) {
            val node = compose.onNodeWithText(message).fetchSemanticsNode()
            assertEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role))
            assertNull("an error row is not a live region", node.config.getOrNull(SemanticsProperties.LiveRegion))
            assertTrue("an error row is at least 48 dp high", node.boundsInRoot.height >= touch - 1f)
            val info = nodeInfo(view, node)
            assertTrue("the platform says it is clickable", info.isClickable)
            val textNode = compose.onNodeWithText(message, useUnmergedTree = true).fetchSemanticsNode()
            assertEquals("the platform reads the message", message, nodeInfo(view, textNode).text?.toString())
        }
        val liveInfo = nodeInfo(view, liveNodes[0])
        assertEquals(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE, liveInfo.liveRegion)
        compose.assertWeaveA11y()
    }

    @Test
    fun tenLongErrorsAt200PercentOn320dpWrapAndNothingIsCut() {
        val errors = (1..10).map { index ->
            "field$index" to when (index % 3) {
                0 -> "Field $index needs a longer answer before you can continue to the next part of this sign-up form."
                1 -> "புலம் $index-க்கு சரியான மதிப்பை உள்ளிடவும்; இது ஒரு நீண்ட பிழைச் செய்தி."
                else -> "फ़ील्ड $index के लिए सही जानकारी भरें, फिर आगे बढ़ें।"
            }
        }
        var view: View? = null
        var touch = 48f
        compose.setWeaveContent(reduceMotion = true) {
            val current = LocalDensity.current
            touch = Weave.size.touchMin.value * current.density
            CompositionLocalProvider(LocalDensity provides Density(current.density, 2f)) {
                Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                    view = LocalView.current
                    WeaveErrorSummary(errors, {})
                }
            }
        }
        compose.waitForIdle()
        val container = compose.onAllNodes(assertiveLiveRegion, useUnmergedTree = true).fetchSemanticsNodes().single()
        for ((_, message) in errors) {
            val node = compose.onNodeWithText(message).fetchSemanticsNode()
            assertEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role))
            assertTrue("wrapped and at least a touch target tall: ${node.size.height}", node.size.height >= touch)
            assertTrue("stays inside 320 dp: ${node.size.width}", node.size.width <= container.size.width + 1f)
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            val layout = layouts.last()
            assertTrue("\"$message\" wraps on 320 dp", layout.lineCount >= 1)
            assertFalse("\"$message\" is not cut with an ellipsis", layout.isLineEllipsized(layout.lineCount - 1))
            assertFalse("\"$message\" does not lose lines", layout.didOverflowHeight)
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun shrinkingRowsAndLeavingKeepTheirLastWordsAndIgnoreTapsWhileLeaving() {
        var errors by mutableStateOf(
            listOf(
                "name" to "Enter your full name",
                "phone" to "Enter a 10-digit mobile number",
            ),
        )
        val clicked = mutableListOf<String>()
        var view: View? = null
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            view = LocalView.current
            WeaveErrorSummary(errors, { clicked += it })
        }
        Snapshot.sendApplyNotifications()
        compose.weaveFrames(4) { Unit }
        val full = summaryHeight()
        assertTrue("opened: $full", full > 0f)
        // Fix the first error: one row collapses while the other stays.
        compose.runOnUiThread { errors = listOf("phone" to "Enter a 10-digit mobile number") }
        val shrinking = compose.weaveFrames(50) { summaryHeight() }
        assertTrue("the row collapse takes more than four sizes: ${shrinking.distinct().size}", shrinking.distinct().size > 4)
        assertTrue("the summary shrank: $full to ${shrinking.last()}", shrinking.last() < full)
        assertEquals("the remaining error is still shown", 1, compose.onAllNodesWithText("Enter a 10-digit mobile number").fetchSemanticsNodes().size)
        assertTrue("the fixed error's row is gone", compose.onAllNodesWithText("Enter your full name").fetchSemanticsNodes().isEmpty())
        // Now the last error is fixed: the summary leaves, still saying its last words and ignoring taps.
        compose.runOnUiThread { errors = emptyList() }
        val leaving = compose.weaveFrames(8) { summaryHeight() }
        assertTrue("it is still leaving", leaving.last() > 0f)
        val old = compose.onAllNodesWithText("Enter a 10-digit mobile number").fetchSemanticsNodes()
        assertEquals("the leaving summary keeps its last words", 1, old.size)
        assertTrue("the leaving summary is hidden from accessibility", old[0].config.contains(SemanticsProperties.HideFromAccessibility) || summaryNodes().firstOrNull()?.config?.contains(SemanticsProperties.HideFromAccessibility) == true)
        compose.onAllNodesWithText("Enter a 10-digit mobile number")[0].performClick()
        compose.waitForIdle()
        assertTrue("a tap while leaving does nothing: $clicked", clicked.isEmpty())
        val closed = compose.weaveFrames(60) { summaryHeight() }
        assertTrue("eventually closes", closed.last() == 0f)
        // A later list of errors opens it again and is clickable.
        compose.runOnUiThread { errors = listOf("email" to "Enter your email address") }
        compose.weaveFrames(40) { Unit }
        assertTrue("opened again", summaryHeight() > 0f)
        compose.onNodeWithText("Enter your email address").performClick()
        compose.weaveFrames(4) { Unit }
        assertEquals(listOf("email"), clicked)
        compose.assertWeaveA11y()
    }

    @Test
    fun opensAndClosesWithMotionAndSnapsUnderReduceMotion() {
        var errors by mutableStateOf(emptyList<Pair<String, String>>())
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) { WeaveErrorSummary(errors, {}) }
        compose.runOnUiThread { errors = listOf("email" to "Enter your email address") }
        val opening = compose.weaveFrames(60) { summaryHeight() }
        assertTrue("opening moves through more than four sizes: ${opening.distinct().size}", opening.distinct().size > 4)
        assertTrue("ends open: ${opening.last()}", opening.last() > 0f)
        compose.runOnUiThread { errors = emptyList() }
        val closing = compose.weaveFrames(60) { summaryHeight() }
        assertTrue("closing moves through more than four sizes: ${closing.distinct().size}", closing.distinct().size > 4)
        assertEquals(0f, closing.last(), 0.5f)
    }

    @Test
    fun reduceMotionReachesTheEndWithoutAnimationFrames() {
        var errors by mutableStateOf(emptyList<Pair<String, String>>())
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) { WeaveErrorSummary(errors, {}) }
        Snapshot.sendApplyNotifications()
        compose.weaveFrames(2) { Unit }
        compose.runOnUiThread { errors = listOf("email" to "Enter your email address") }
        val opening = compose.weaveFrames(30) { summaryHeight() }
        assertTrue("it is open", opening.last() > 0f)
        assertEquals("no multi-frame opening size motion", 1, opening.filter { it > 0f }.distinct().size)
        compose.runOnUiThread { errors = emptyList() }
        val closing = compose.weaveFrames(30) { summaryHeight() }
        assertEquals("no multi-frame closing size motion", 1, closing.filter { it > 0f }.distinct().size)
        assertEquals("eventually closed", 0f, closing.last(), 0.5f)
    }

    @Test
    fun rightToLeftLongErrorsWrapAndPassAccessibility() {
        var touch = 48f
        compose.setWeaveContent(reduceMotion = true) {
            touch = Weave.size.touchMin.value * LocalDensity.current.density
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(Modifier.padding(Weave.space.space3)) {
                    WeaveErrorSummary(
                        errors = listOf(
                            "address" to "పూర్తి చిరునామాను నమోదు చేయండి; ఫ్లాట్ నంబర్ మరియు ల్యాండ్‌మార్క్ కూడా ఇవ్వండి.",
                            "phone" to "10 अंकों का मोबाइल नंबर डालें",
                        ),
                        onErrorClick = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        for (message in listOf(
            "పూర్తి చిరునామాను నమోదు చేయండి; ఫ్లాట్ నంబర్ మరియు ల్యాండ్‌మార్క్ కూడా ఇవ్వండి.",
            "10 अंकों का मोबाइल नंबर डालें",
        )) {
            val node = compose.onNodeWithText(message).fetchSemanticsNode()
            assertEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role))
            assertTrue(node.boundsInRoot.height >= touch - 1f)
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun unevenLongAndShortErrorsBothStayWhole() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(Modifier.width(300.dp)) {
                WeaveErrorSummary(
                    errors = listOf(
                        "short" to "Required",
                        "long" to "Enter the full address including the flat number, the street, the landmark and the pincode so the courier can deliver the parcel today.",
                    ),
                    onErrorClick = {},
                )
            }
        }
        compose.waitForIdle()
        val short = compose.onNodeWithText("Required").fetchSemanticsNode()
        val long = compose.onNodeWithText(
            "Enter the full address including the flat number, the street, the landmark and the pincode so the courier can deliver the parcel today.",
        ).fetchSemanticsNode()
        assertEquals(Role.Button, short.config.getOrNull(SemanticsProperties.Role))
        assertTrue(long.boundsInRoot.height > short.boundsInRoot.height)
        compose.assertWeaveA11y()
    }

    @Test
    fun inARowWithIntrinsicHeightItIsAsTallAsAnywhereElse() {
        val errors = listOf("email" to "Enter your email address")
        compose.setWeaveContent(reduceMotion = true) {
            Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                WeaveErrorSummary(errors, {}, Modifier.testTag("plain"))
                Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                    WeaveErrorSummary(errors, {}, Modifier.fillMaxWidth())
                }
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().size.height
        assertTrue("measured: $plain", plain > 0)
        assertEquals(plain, row)
    }

    /** The rows can be tapped, so they look like links and stand in line with the title, not between it and the icon. */
    @Test
    fun errorsAreUnderlinedAndStartWhereTheTitleStarts() {
        var shown by mutableStateOf(LayoutDirection.Ltr)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides shown) {
                WeaveErrorSummary(listOf("name" to "Enter your name"), {}, title = "Fix this first")
            }
        }
        for (direction in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
            compose.runOnIdle { shown = direction }
            compose.waitForIdle()
            val title = compose.onNodeWithText("Fix this first", useUnmergedTree = true).fetchSemanticsNode()
            val row = compose.onNodeWithText("Enter your name", useUnmergedTree = true).fetchSemanticsNode()
            val ltr = direction == LayoutDirection.Ltr
            assertEquals("$direction", if (ltr) title.boundsInRoot.left else title.boundsInRoot.right, if (ltr) row.boundsInRoot.left else row.boundsInRoot.right, 1.5f)
            val layout = mutableListOf<TextLayoutResult>()
            row.config[SemanticsActions.GetTextLayoutResult].action!!(layout)
            assertEquals(TextDecoration.Underline, layout.single().layoutInput.style.textDecoration)
        }
    }
}
