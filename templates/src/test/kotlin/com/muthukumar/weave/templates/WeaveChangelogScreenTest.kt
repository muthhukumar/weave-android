package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The changelog template: releases, badges, bullets, Markdown, update banner, motion, insets and accessibility. */
@RunWith(RobolectricTestRunner::class)
class WeaveChangelogScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val date1 = LocalDate.of(2025, 12, 10)
    private val date2 = LocalDate.of(2025, 11, 18)
    private val date3 = LocalDate.of(2025, 10, 2)

    private val sampleReleases = listOf(
        WeaveRelease(
            "2.4.0",
            date1,
            listOf(
                "Offline UPI receipts now sync when you're back online.",
                "Tamil and Hindi voice entry for daily expenses.",
                "Faster search across your Mylapore shop bills.",
            ),
            "Receipts snapped at **Saravana Stores** now sync in the background.",
        ),
        WeaveRelease(
            "2.3.0",
            date2,
            listOf(
                "Monthly budget alerts in ₹, with a quiet day once a week.",
                "Export your ledger to CSV for your accountant.",
            ),
        ),
        WeaveRelease(
            "2.2.0",
            date3,
            listOf("Saved addresses for home and office in Chennai."),
            "Small fixes to **UPI autopay** reminders.",
        ),
    )

    @Test
    fun default() = compose.weaveSnapshot("WeaveChangelogScreen", weaveVariants(TestThemes.all)) {
        WeaveChangelogScreen(
            releases = sampleReleases,
            onBack = {},
            current = "2.3.0",
            onUpdate = {},
        )
    }

    @Test
    fun empty() = compose.weaveSnapshot("WeaveChangelogScreen_empty", weaveVariants(TestThemes.all)) {
        WeaveChangelogScreen(releases = emptyList(), onBack = {})
    }

    @Test
    fun adaptive() = compose.weaveSnapshot(
        "WeaveChangelogScreen_adaptive",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        WeaveChangelogScreen(releases = sampleReleases, onBack = {}, current = "2.3.0", onUpdate = {})
    }

    @Test
    fun narrow() = compose.weaveSnapshot(
        "WeaveChangelogScreen_narrow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
    ) {
        Box(Modifier.width(320.dp).height(608.dp)) {
            WeaveChangelogScreen(
                releases = listOf(
                    WeaveRelease(
                        version = "2.4.0 · புதிய பதிப்பு",
                        date = date1,
                        highlights = listOf(
                            "ஆஃப்லைனில் எடுக்கப்பட்ட UPI ரசீதுகள் இப்போது மீண்டும் இணையத்தில் ஒத்திசைக்கப்படும்.",
                            "दैनिक खर्चों के लिए तमिल और हिंदी वॉइस एंट्री।",
                            "Mylapore shop bills — ₹18,500 வரை வேகமான தேடல்.",
                        ),
                        markdown = "**Saravana Stores** receipts sync in the background.",
                    ),
                ),
                onBack = {},
                current = "2.4.0",
                onUpdate = {},
            )
        }
    }

    @Test
    fun releasesRenderInGivenOrderWithFormatDateAndInstalledInTheHeading() {
        val given = listOf(
            WeaveRelease("2.3.0", date2, listOf("Second note")),
            WeaveRelease("2.4.0", date1, listOf("First note")),
        )
        compose.setWeaveContent(reduceMotion = true) {
            WeaveChangelogScreen(releases = given, onBack = {}, current = "2.3.0")
        }
        compose.waitForIdle()
        val oldTop = heading("2.3.0").getBoundsInRoot().top.value
        val newTop = heading("2.4.0").getBoundsInRoot().top.value
        assertTrue("the template keeps the given order without sorting: $oldTop / $newTop", oldTop < newTop)
        val currentText = headingText("2.3.0")
        assertTrue("the current release says Installed in its heading: $currentText", currentText.contains("Installed"))
        assertTrue("the title is a heading", headingNode("2.3.0").config.getOrNull(SemanticsProperties.Heading) != null)
        assertTrue("the date uses WeaveFormat: $currentText", currentText.contains(WeaveFormat.relativeDate(date2)))
        val otherText = headingText("2.4.0")
        assertFalse("only the current release has the badge: $otherText", otherText.contains("Installed"))
        assertTrue(otherText.contains(WeaveFormat.relativeDate(date1)))
        compose.assertWeaveA11y()
    }

    @Test
    fun highlightsWrapUnderTheirOwnTextNotUnderTheBullet() {
        val long = "Offline UPI receipts now sync automatically when you are back online, and every shop bill from Mylapore is saved for later."
        compose.setWeaveContent(reduceMotion = true) {
            WeaveChangelogScreen(
                releases = listOf(WeaveRelease("2.4.0", date1, listOf(long))),
                onBack = {},
                current = "2.4.0",
            )
        }
        compose.waitForIdle()
        val bullet = compose.onNodeWithText("•", useUnmergedTree = true).getBoundsInRoot()
        val highlight = compose.onNodeWithText(long, useUnmergedTree = true)
        val highlightBounds = highlight.getBoundsInRoot()
        val layout = textLayout(highlight.fetchSemanticsNode())
        assertTrue("the highlight wraps: ${layout.lineCount}", layout.lineCount > 1)
        assertTrue("the wrapped text starts after the bullet: ${highlightBounds.left} vs ${bullet.right}", highlightBounds.left >= bullet.right)
        for (line in 0 until layout.lineCount) {
            assertTrue("every wrapped line stays inside its own text box", layout.getLineLeft(line) >= 0f)
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun markdownSitsUnderTheHighlightsAndLinksUseUriHandler() {
        val handler = FakeUriHandler()
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                WeaveChangelogScreen(
                    releases = listOf(
                        WeaveRelease(
                            "2.4.0",
                            date1,
                            listOf("A highlight above the notes."),
                            "Read the [full notes](https://example.com/notes) for details.",
                        ),
                    ),
                    onBack = {},
                    current = "2.4.0",
                )
            }
        }
        compose.waitForIdle()
        val highlight = compose.onNodeWithText("A highlight above the notes.").getBoundsInRoot()
        val markdown = compose.onNode(hasText("full notes", substring = true), useUnmergedTree = true)
        val markdownBounds = markdown.getBoundsInRoot()
        assertTrue("Markdown renders under the highlights", markdownBounds.top >= highlight.bottom)

        tapLink(markdown, "full notes")
        assertEquals(listOf("https://example.com/notes"), handler.opened)

        handler.throwOnOpen = true
        tapLink(markdown, "full notes")
        assertEquals("the tap reached the handler again and the failure was swallowed", 2, handler.attempts)
        markdown.assertExists()
    }

    @Test
    fun emptyReleasesShowAnEmptyState() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveChangelogScreen(releases = emptyList(), onBack = {})
        }
        compose.waitForIdle()
        compose.onNodeWithText("Nothing new yet").assertExists()
        compose.onNodeWithText("You're on the latest version. Release notes will appear here when a new version ships.").assertExists()
        compose.onNodeWithText("Update available").assertDoesNotExist()
        compose.assertWeaveA11y()
    }

    @Test
    fun duplicateVersionsAndDuplicateHighlightsDoNotCrash() {
        val duplicate = WeaveRelease("2.0.0", date1, listOf("Same highlight", "Same highlight"))
        compose.setWeaveContent(reduceMotion = true) {
            WeaveChangelogScreen(releases = listOf(duplicate, duplicate), onBack = {}, current = "2.0.0")
        }
        compose.waitForIdle()
        val headings = compose.onAllNodes(
            hasText("2.0.0") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
        ).fetchSemanticsNodes()
        assertEquals(2, headings.size)
        assertTrue(headings.all { node -> node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }?.contains("Installed") == true })
        assertEquals(4, compose.onAllNodesWithText("Same highlight", useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun updateBannerAppearsAndLeavesWithMotionAndIgnoresTapsWhileLeaving() {
        var update by mutableStateOf<(() -> Unit)?>(null)
        var calls = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveChangelogScreen(
                releases = listOf(WeaveRelease("2.4.0", date1, listOf("A highlight."))),
                onBack = {},
                current = "2.4.0",
                onUpdate = update,
            )
        }
        compose.weaveFrames(2) { }
        compose.onNodeWithText("Update available").assertDoesNotExist()
        val start = heading("2.4.0").getBoundsInRoot().top.value

        compose.runOnIdle { update = { calls++ } }
        val opening = compose.weaveFrames(40) { heading("2.4.0").getBoundsInRoot().top.value }
        assertTrue("the banner opens over more than four frames: $opening", opening.distinct().size > 4)
        assertTrue("and pushes the release down", opening.last() > start)
        compose.onNodeWithText("Update available").assertExists()

        compose.runOnIdle { update = null }
        compose.weaveFrames(2) { }
        val stillThere = compose.onAllNodesWithText("Update").fetchSemanticsNodes()
        assertTrue("the action is still on screen while the banner leaves", stillThere.isNotEmpty())
        compose.onNode(hasText("Update") and hasClickAction()).performTouchInput { click() }
        compose.weaveFrames(40) { }
        assertEquals("a tap during the exit does nothing", 0, calls)
        compose.onNodeWithText("Update available").assertDoesNotExist()
        assertEquals(start, heading("2.4.0").getBoundsInRoot().top.value, 1.5f)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun updateBannerSnapsUnderReduceMotion() {
        var update by mutableStateOf<(() -> Unit)?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveChangelogScreen(
                releases = listOf(WeaveRelease("2.4.0", date1, listOf("A highlight."))),
                onBack = {},
                current = "2.4.0",
                onUpdate = update,
            )
        }
        compose.weaveFrames(2) { }
        val start = heading("2.4.0").getBoundsInRoot().top.value
        compose.runOnIdle { update = {} }
        compose.weaveFrames(2) { }
        val open = heading("2.4.0").getBoundsInRoot().top.value
        assertTrue("the banner is open at once", open > start)
        val tops = compose.weaveFrames(10) { heading("2.4.0").getBoundsInRoot().top.value }
        assertEquals("no sliding frames under reduce motion", 1, tops.distinct().size)
        compose.runOnIdle { update = null }
        compose.weaveFrames(12) { }
        compose.onNodeWithText("Update available").assertDoesNotExist()
        assertEquals(start, heading("2.4.0").getBoundsInRoot().top.value, 1.5f)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun updateBannerScrolledDownKeepsTheListPlace() {
        var update by mutableStateOf<(() -> Unit)?>(null)
        val many = (1..12).map { i -> WeaveRelease("Release $i", date1, listOf("Note $i")) }
        compose.setWeaveContent(reduceMotion = true) {
            WeaveChangelogScreen(releases = many, onBack = {}, current = "Release 1", onUpdate = update)
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(5)
        compose.waitForIdle()
        val before = heading("Release 5").getBoundsInRoot().top.value
        compose.runOnIdle { update = {} }
        compose.waitForIdle()
        compose.onNodeWithText("Update available").assertDoesNotExist()
        val after = heading("Release 5").getBoundsInRoot().top.value
        assertEquals("the release the person is reading stays where it was", before, after, 1f)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        compose.waitForIdle()
        compose.onNodeWithText("Update available").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun currentBadgeFollowsCurrentVersionChangesAndSaysInstalled() {
        var current by mutableStateOf<String?>(null)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveChangelogScreen(
                releases = listOf(
                    WeaveRelease("2.4.0", date1, listOf("New")),
                    WeaveRelease("2.3.0", date2, listOf("Old")),
                ),
                onBack = {},
                current = current,
            )
        }
        compose.waitForIdle()
        assertFalse(headingText("2.4.0").contains("Installed"))
        assertFalse(headingText("2.3.0").contains("Installed"))
        compose.runOnIdle { current = "2.4.0" }
        compose.waitForIdle()
        assertTrue(headingText("2.4.0").contains("Installed"))
        assertFalse(headingText("2.3.0").contains("Installed"))
        compose.runOnIdle { current = "2.3.0" }
        compose.waitForIdle()
        assertFalse(headingText("2.4.0").contains("Installed"))
        assertTrue(headingText("2.3.0").contains("Installed"))
        compose.assertWeaveA11y()
    }

    @Test
    fun updateActionTakesKeyboardFocusInKeyboardMode() {
        var inputModeManager: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            inputModeManager = LocalInputModeManager.current
            WeaveChangelogScreen(
                releases = listOf(WeaveRelease("2.4.0", date1, listOf("New"))),
                onBack = {},
                current = "2.3.0",
                onUpdate = {},
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { inputModeManager?.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        val button = compose.onNode(hasText("Update") and hasClickAction())
        button.requestFocus()
        compose.waitForIdle()
        button.assertIsFocused()
        compose.assertWeaveA11y()
    }

    @Test
    fun twentyThousandLetterMarkdownScrollsAndScrollSurvivesRotation() {
        val huge = buildString {
            repeat(200) { repeat(95) { append('a') }; append(' ') }
        }
        assertEquals(19_200, huge.length)
        val releases = listOf(
            WeaveRelease("3.0.0", date1, listOf("Huge notes"), huge),
            WeaveRelease("2.9.0", date2, listOf("After the huge notes")),
            WeaveRelease("2.8.0", date3, listOf("Last release")),
        )
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveChangelogScreen(releases = releases, onBack = {}, current = "3.0.0")
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(2)
        compose.waitForIdle()
        compose.onNodeWithText("After the huge notes").assertExists()
        val before = heading("2.9.0").getBoundsInRoot().top.value
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        val after = heading("2.9.0").getBoundsInRoot().top.value
        assertEquals("the scroll position survives rotation", before, after, 1f)
    }

    @Test
    fun insetsKeepContentClearOfBarsCutoutAndKeyboardOnce() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeaveChangelogScreen(
                releases = sampleReleases,
                modifier = Modifier.testTag("screen"),
                onBack = {},
                current = "2.3.0",
                onUpdate = {},
            )
        }
        compose.waitForIdle()
        fun dpPx(value: Int) = (value * density).toInt()
        val navigationBars = WindowInsets.Type.navigationBars()
        val systemBars = WindowInsets.Type.systemBars()
        val ime = WindowInsets.Type.ime()
        val cutout = WindowInsets.Type.displayCutout()
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(systemBars, Insets.of(0, dpPx(24), 0, dpPx(24))).setVisible(systemBars, true)
                .setInsets(cutout, Insets.of(dpPx(36), 0, 0, 0)).setVisible(cutout, true)
                .build(),
        )
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val back = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("the bar clears the status bar", back.top.value >= 24f)
        val banner = compose.onNodeWithText("Update available").getBoundsInRoot()
        assertTrue("content clears the cutout: " + banner.left.value, banner.left.value >= 36f - 1f)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        compose.waitForIdle()
        val last = heading("2.2.0").getBoundsInRoot()
        assertTrue(
            "the last release scrolls clear of the navigation bar: " + last.bottom.value + " / " + screen.bottom.value,
            last.bottom.value <= screen.bottom.value - 24f + 1.5f,
        )
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(navigationBars, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBars, true)
                .setInsets(ime, Insets.of(0, 0, 0, dpPx(280))).setVisible(ime, true)
                .build(),
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        compose.waitForIdle()
        val lastAboveIme = heading("2.2.0").getBoundsInRoot()
        assertTrue(
            "the last release scrolls above the keyboard: " + lastAboveIme.bottom.value + " / " + screen.bottom.value,
            lastAboveIme.bottom.value <= screen.bottom.value - 280f + 1.5f,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun wideWindowsCapTheReadingWidthAndCentreContent() {
        var maxContent = 0f
        var density = 1f
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            density = LocalDensity.current.density
            maxContent = Weave.size.contentMaxWidth.value
            WeaveChangelogScreen(
                releases = sampleReleases,
                modifier = Modifier.testTag("screen"),
                onBack = {},
                current = "2.3.0",
                onUpdate = {},
            )
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot
        val heading = heading("2.4.0").fetchSemanticsNode().boundsInRoot
        val screenWidthDp = screen.width / density
        val headingWidthDp = heading.width / density
        assertTrue("the window is wide: $screenWidthDp dp", screenWidthDp > 1000f)
        assertTrue("the release stays inside the reading width: $headingWidthDp vs $maxContent", headingWidthDp <= maxContent + 1f)
        assertEquals("the release is centred in the window", screen.center.x, heading.center.x, 3f)
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftMirrorsTheTopBarAndBullets() {
        var rtl by mutableStateOf(false)
        val long = "Offline UPI receipts now sync automatically when you are back online, and every shop bill from Mylapore is saved for later."
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeaveChangelogScreen(
                    releases = listOf(WeaveRelease("2.4.0", date1, listOf(long))),
                    modifier = Modifier.testTag("screen"),
                    onBack = {},
                    current = "2.4.0",
                )
            }
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val backLtr = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("Back starts at the left", backLtr.left < screen.left + screen.width / 2)
        val bulletLtr = compose.onNodeWithText("•", useUnmergedTree = true).getBoundsInRoot()
        val highlightLtr = compose.onNodeWithText(long, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("LTR bullet is before the text", bulletLtr.left < highlightLtr.left)
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val backRtl = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("Back starts at the right in RTL", backRtl.left > screen.left + screen.width / 2)
        val bulletRtl = compose.onNodeWithText("•", useUnmergedTree = true).getBoundsInRoot()
        val highlightRtl = compose.onNodeWithText(long, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("in RTL the bullet is on the right of the text", bulletRtl.left > highlightRtl.left)
        compose.assertWeaveA11y()
    }

    @Test
    fun longTamilHindiAndRupeeTextAtDoubleFontOnNarrowPhone() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            val current = LocalDensity.current
            density = current.density
            CompositionLocalProvider(LocalDensity provides Density(current.density, 2f)) {
                Box(Modifier.width(320.dp).height(608.dp)) {
                    WeaveChangelogScreen(
                        releases = listOf(
                            WeaveRelease(
                                "2.4.0 · புதிய பதிப்பு",
                                date1,
                                listOf(
                                    "ஆஃப்லைனில் எடுக்கப்பட்ட UPI ரசீதுகள் இப்போது மீண்டும் இணையத்தில் ஒத்திசைக்கப்படும்.",
                                    "दैनिक खर्चों के लिए तमिल और हिंदी वॉइस एंट्री।",
                                    "Mylapore shop bills — ₹18,500 வரை வேகமான தேடல்.",
                                ),
                                "**Saravana Stores** receipts sync in the background.",
                            ),
                        ),
                        onBack = {},
                        current = "2.4.0",
                    )
                }
            }
        }
        compose.waitForIdle()
        assertTrue(density > 0f)
        assertEquals(1, compose.onAllNodesWithText("दैनिक खर्चों के लिए तमिल और हिंदी वॉइस एंट्री।").fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    private fun headingNode(version: String) = compose.onNode(
        hasText(version) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
    ).fetchSemanticsNode()

    private fun heading(version: String) = compose.onNode(
        hasText(version) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
    )

    private fun headingText(version: String): String =
        headingNode(version).config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()

    private fun textLayout(node: androidx.compose.ui.semantics.SemanticsNode): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        requireNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action) { "no text layout" }.invoke(layouts)
        return layouts.last()
    }

    private fun tapLink(node: androidx.compose.ui.test.SemanticsNodeInteraction, word: String) {
        val layout = textLayout(node.fetchSemanticsNode())
        val at = layout.layoutInput.text.text.indexOf(word)
        require(at >= 0) { "no \"$word\" in the text" }
        val box = layout.getBoundingBox(at)
        node.performTouchInput { click(Offset((box.left + box.right) / 2f, (box.top + box.bottom) / 2f)) }
        compose.waitForIdle()
    }

    private class FakeUriHandler : UriHandler {
        val opened = mutableListOf<String>()
        var attempts = 0
        var throwOnOpen = false
        override fun openUri(uri: String) {
            attempts++
            if (throwOnOpen) throw IllegalArgumentException("Can't open $uri.")
            opened += uri
        }
    }

    private fun dispatchInsets(insets: WindowInsets) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchApplyWindowInsets(insets) }
        compose.waitForIdle()
    }
}
