package com.muthukumar.weave.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.testing.assertWeaveA11y
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Every catalog page composes in every theme: a broken entry, demo or recipe fails here, not on a phone. */
@RunWith(RobolectricTestRunner::class)
class CatalogSmokeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun everyComponentEntryRendersInEveryTheme() {
        var theme by mutableStateOf(catalogThemes.first())
        var entry by mutableStateOf(catalogEntries.first())
        compose.setContent { WeaveTheme(theme, reduceMotion = true) { key(theme.name, entry.name) { entry.content() } } }
        for (t in catalogThemes) for (e in catalogEntries) {
            theme = t
            entry = e
            compose.waitForIdle()
        }
    }

    @Test
    fun everyDemoAndRecipeRendersInEveryTheme() {
        var theme by mutableStateOf(catalogThemes.first())
        var demo by mutableStateOf<Demo?>(demos.first())
        var template by mutableStateOf<TemplateEntry?>(null)
        var flow by mutableStateOf<FlowEntry?>(null)
        compose.setContent {
            WeaveTheme(theme, reduceMotion = true) {
                key(theme.name, demo?.name, template?.name, flow?.title) {
                    // Exactly one page is composed at a time: a demo, a template recipe or a flow.
                    demo?.content?.invoke {}
                    template?.content?.invoke()
                    flow?.content?.invoke()
                }
            }
        }
        for (t in catalogThemes) for (d in demos) {
            theme = t
            demo = d
            template = null
            flow = null
            compose.waitForIdle()
        }
        // Templates and flows are recipe-backed pages too: they render in every theme once they exist.
        for (t in catalogThemes) for (e in templateEntries) {
            theme = t
            demo = null
            template = e
            flow = null
            compose.waitForIdle()
        }
        for (t in catalogThemes) for (f in flowEntries) {
            theme = t
            demo = null
            template = null
            flow = f
            compose.waitForIdle()
        }
    }

    @Test
    fun motionScreenListsTheClosedVocabulary() {
        val settings = CatalogSettings().apply { reduceMotion = true }
        compose.setContent { WeaveTheme(settings.theme, reduceMotion = true) { MotionScreen(settings, onSettings = {}) } }
        compose.onNodeWithText("snappy").assertExists()
        val names = motionVocabulary.map { it.name }
        assertEquals(names, names.distinct())
        // SPEC › Motion: 4 spatial (snappy, gentle, bouncy, drag) + 2 effects + 3 loops + 12 transitions, the
        // opt-in list placement, and countdown. The vocabulary is closed: this is all of it.
        assertEquals(23, names.size)
        for (added in listOf("bouncy", "drag", "flip", "sharedBounds", "countdown")) {
            assertTrue("$added is missing from the vocabulary", added in names)
        }
        // Each new motion is on the screen with a demo of its own: scroll the page to it and find no placeholder.
        val list = compose.onNode(hasScrollToIndexAction())
        for (added in listOf("bouncy", "drag", "flip", "sharedBounds", "countdown")) {
            list.performScrollToIndex(1 + names.indexOf(added))
            compose.onNodeWithText(added).assertExists()
            compose.onNodeWithText("No demo yet").assertDoesNotExist()
        }
    }

    @Test
    fun motionScreenPassesTheAccessibilityCheck() {
        val settings = CatalogSettings().apply { reduceMotion = true }
        compose.setContent { WeaveTheme(settings.theme, reduceMotion = true) { MotionScreen(settings, onSettings = {}) } }
        compose.assertWeaveA11y()
    }

    @Test
    fun theThreeNewMotionDemosRunWhenTheirPlayButtonIsTapped() {
        val settings = CatalogSettings().apply { reduceMotion = true }
        compose.setContent { WeaveTheme(settings.theme, reduceMotion = true) { MotionScreen(settings, onSettings = {}) } }
        val list = compose.onNode(hasScrollToIndexAction())
        for (added in listOf("bouncy", "drag", "flip", "sharedBounds", "countdown")) {
            list.performScrollToIndex(1 + motionVocabulary.indexOfFirst { it.name == added })
            val before = compose.onNodeWithTag(added).captureToImage().toPixelMap()
            // The card's own Play button: the one in the same column as the card's name.
            compose.onNode(hasText("Play") and hasAnySibling(hasText(added))).performClick()
            compose.waitForIdle()
            val after = compose.onNodeWithTag(added).captureToImage().toPixelMap()
            assertTrue("$added draws the same thing after Play", before.changedPixels(after) > 50)
        }
    }

    /** The card's second face, drawn plainly: what the flip must end on, the same way round. */
    @Composable
    private fun PlainAnswer() {
        WeaveSurface(
            Modifier.size(width = Weave.space.space18 * 2, height = Weave.space.space18).testTag("plain-answer"),
            shape = Weave.shapes.container,
            ground = Weave.colors.surfaceRaised,
            lift = WeaveLift.Raised,
            contentAlignment = Alignment.Center,
        ) { WeaveText("Answer", style = Weave.type.title) }
    }

    /** Play flips the card; it must end on the second face exactly as if that face had been drawn plainly. */
    @Test
    fun theFlippedCardShowsItsSecondFaceUprightWithReduceMotionOn() =
        assertFlipEndsOnTheFaceItself(reduced = true)

    /** The same while the card really turns: two 180s (the card's and the face's) must cancel exactly. */
    @Test
    fun theFlippedCardShowsItsSecondFaceUprightWhileItTurns() =
        assertFlipEndsOnTheFaceItself(reduced = false)

    private fun assertFlipEndsOnTheFaceItself(reduced: Boolean) {
        val settings = CatalogSettings().apply { reduceMotion = reduced }
        compose.setContent {
            WeaveTheme(settings.theme, reduceMotion = reduced) {
                Column {
                    PlainAnswer()
                    MotionScreen(settings, onSettings = {})
                }
            }
        }
        val plain = compose.onNodeWithTag("plain-answer").captureToImage().toPixelMap()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(1 + motionVocabulary.indexOfFirst { it.name == "flip" })
        compose.onNode(hasText("Play") and hasAnySibling(hasText("flip"))).performClick()
        compose.waitForIdle()
        val shown = compose.onNodeWithTag("flip-card").captureToImage().toPixelMap()
        val differing = plain.differingPixels(shown)
        assertEquals("the second face is not the plain one: $differing pixels differ by more than half contrast", 0, differing)
    }

    /**
     * Pixels more than half the colour range away from the plain image. Two layers composited over each other differ
     * only in antialiasing (a few shades); a face drawn the wrong way round swaps glyph and ground, which is full
     * contrast.
     */
    private fun PixelMap.differingPixels(other: PixelMap, tolerance: Float = 140f / 255f): Int {
        if (width != other.width || height != other.height) return width * height
        return (0 until width).sumOf { x ->
            (0 until height).count { y ->
                val a = this[x, y]
                val b = other[x, y]
                abs(a.red - b.red) > tolerance || abs(a.green - b.green) > tolerance || abs(a.blue - b.blue) > tolerance
            }
        }
    }

    /** Pixels that are not identical in the two images: a demo that animated at all moves many of them. */
    private fun PixelMap.changedPixels(other: PixelMap): Int {
        if (width != other.width || height != other.height) return width * height
        return (0 until width).sumOf { x -> (0 until height).count { y -> this[x, y] != other[x, y] } }
    }

    @Test
    fun theThreeNewMotionDemosPassTheAccessibilityCheck() {
        val settings = CatalogSettings().apply { reduceMotion = true }
        compose.setContent { WeaveTheme(settings.theme, reduceMotion = true) { MotionScreen(settings, onSettings = {}) } }
        val list = compose.onNode(hasScrollToIndexAction())
        for (added in listOf("flip", "sharedBounds", "countdown")) {
            list.performScrollToIndex(1 + motionVocabulary.indexOfFirst { it.name == added })
            compose.assertWeaveA11y()
        }
    }

    @Test
    fun appStartsOnComponents() {
        compose.setContent { CatalogApp() }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Components").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun theTabsAreComponentsTemplatesFlowsPatternsMotion() {
        assertEquals(
            listOf("Components", "Templates", "Flows", "Patterns", "Motion"),
            CatalogTab.entries.map { it.name },
        )
    }

    @Test
    fun templatesAndFlowsTabsOpen() {
        compose.setContent { CatalogApp() }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Screens").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Find by screen or what it does").assertExists()
        compose.onNodeWithContentDescription("Flows").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("${flowEntries.size} runnable journeys").assertExists()
    }

    @Test
    fun anEmptyTemplateListShowsItsEmptyState() {
        compose.setContent {
            WeaveTheme(catalogThemes.first(), reduceMotion = true) {
                TemplatesScreen(onOpen = {}, onSettings = {}, entries = emptyList())
            }
        }
        compose.onNodeWithText("No templates yet").assertExists()
    }

    @Test
    fun anEmptyFlowListShowsItsEmptyState() {
        compose.setContent {
            WeaveTheme(catalogThemes.first(), reduceMotion = true) {
                FlowsScreen(onOpen = {}, onSettings = {}, entries = emptyList())
            }
        }
        compose.onNodeWithText("No flows yet").assertExists()
    }

    @Test
    fun aTemplateListShowsItsRowsAndNoEmptyState() {
        val entries = listOf(TemplateEntry("WeaveListScreen", WeaveTemplateKind.Collection) {})
        compose.setContent {
            WeaveTheme(catalogThemes.first(), reduceMotion = true) {
                TemplatesScreen(onOpen = {}, onSettings = {}, entries = entries)
            }
        }
        compose.onNodeWithText("WeaveListScreen").assertExists()
        assertTrue(compose.onAllNodesWithText("No templates yet").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun aFlowListShowsItsRowsAndNoEmptyState() {
        val entries = listOf(FlowEntry("F1 Records CRUD") {})
        compose.setContent {
            WeaveTheme(catalogThemes.first(), reduceMotion = true) {
                FlowsScreen(onOpen = {}, onSettings = {}, entries = entries)
            }
        }
        compose.onNodeWithText("F1 Records CRUD").assertExists()
        assertTrue(compose.onAllNodesWithText("No flows yet").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theComponentSearchMatchesNamesAndKeywords() {
        val button = catalogEntries.first { it.name == "WeaveButton" }
        assertTrue(button.matchesSearch("button"))
        assertTrue(button.matchesSearch("  BUTTON  "))
        assertFalse(button.matchesSearch("zzz"))
        assertTrue(button.matchesSearch(""))
        // Keywords come from the generated index; a keyword finds its component and nothing else.
        val keywords = mapOf("WeaveBadge" to listOf("unread", "notification dot"))
        val badge = catalogEntries.first { it.name == "WeaveBadge" }
        assertTrue(badge.matchesSearch("unread", keywords))
        assertTrue(badge.matchesSearch("notification", keywords))
        assertFalse(button.matchesSearch("unread", keywords))
    }

    @Test
    fun theGeneratedIndexOnlyNamesComponentsThatExist() {
        // A stale index (a renamed component) would make the search drop it silently.
        val names = catalogEntries.map { it.name }.toSet() + templateEntries.map { it.name }
        assertTrue(weaveComponentKeywords.keys.all { it in names })
    }

    @Test
    fun aTemplateIsFoundByItsKindAndKeywords() {
        val entry = TemplateEntry("WeaveListScreen", WeaveTemplateKind.Collection) {}
        assertTrue(entry.matchesSearch("list"))
        assertTrue(entry.matchesSearch("collection"))
        assertTrue(entry.matchesSearch("inbox", mapOf("WeaveListScreen" to listOf("inbox", "task list"))))
        assertFalse(entry.matchesSearch("calendar"))
    }

    @Test
    fun aSearchWithNoMatchShowsTheEmptyState() {
        compose.setContent { WeaveTheme(catalogThemes.first(), reduceMotion = true) { ComponentsScreen(onOpen = {}, onSettings = {}) } }
        // The field's placeholder is its screen-reader label (HintText), not its drawn text.
        val finder = hasSetTextAction() and SemanticsMatcher("hint is the search placeholder") { node ->
            node.config.getOrNull(SemanticsProperties.HintText)?.contains("Find by name or what it does") == true
        }
        compose.onNode(finder).performTextInput("zzzz")
        compose.waitForIdle()
        compose.onNodeWithText("No component matches “zzzz”").assertExists()
    }
}
