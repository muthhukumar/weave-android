package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The screen reader name, role and state of the quieter owned components, and their accessibility rules. */
@RunWith(RobolectricTestRunner::class)
class WeaveExtendedSemanticsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun dropdownFieldIsANamedButtonWithItsLabelAndValue() {
        var taps = 0
        compose.setWeaveContent {
            Column(Modifier.width(320.dp)) {
                WeaveDropdownField(null, { taps++ }, label = "Repeat", placeholder = "Never")
            }
        }
        compose.onNodeWithText("Repeat").assertIsDisplayed()
        val button = compose.onNode(hasClickAction() and hasText("Never")).fetchSemanticsNode()
        assertEquals("the field is a button", Role.Button, button.config.getOrNull(SemanticsProperties.Role))
        compose.onNode(hasClickAction() and hasText("Never")).performClick()
        assertEquals(1, taps)
        compose.assertWeaveA11y()
    }

    @Test
    fun copyButtonSaysCopyThenCopiedWithoutChangingPlace() {
        compose.setWeaveContent { WeaveCopyButton("npm install weave") }
        val copy = compose.onNode(hasClickAction() and hasText("Copy"))
        assertEquals(Role.Button, copy.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        val before = copy.fetchSemanticsNode().boundsInRoot
        copy.performClick()
        compose.waitForIdle()
        val copied = compose.onNode(hasClickAction() and hasText("Copied"))
        copied.assertIsDisplayed()
        assertEquals("the button keeps its box while it says Copied", before, copied.fetchSemanticsNode().boundsInRoot)
        compose.assertWeaveA11y()
    }

    @Test
    fun decorativeIconsTilesMetaStatsAndCanvasHaveNamesButNoStrayImages() {
        compose.setWeaveContent {
            Column(Modifier.width(320.dp)) {
                WeaveIconTile(Weave.icons.calendar)
                WeaveMetaChip("Dec 11", icon = Weave.icons.calendar)
                WeaveStatRow(listOf(WeaveStat("Done", "12"), WeaveStat("Streak", "5 d", caption = "best 9")))
                WeaveCanvas { WeaveText("Panel content", Modifier) }
            }
        }
        compose.onNodeWithText("Dec 11").assertIsDisplayed()
        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithText("best 9").assertIsDisplayed()
        compose.onNodeWithText("Panel content").assertIsDisplayed()
        val images = compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("image") { it.config.getOrNull(SemanticsProperties.Role) == Role.Image }, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("the tile and chip icons are decorative, not unnamed images: " + images.size, images.isEmpty())
        compose.assertWeaveA11y()
    }

    @Test
    fun thumbnailCardAndCardAreNamedButtons() {
        var thumbTaps = 0
        compose.setWeaveContent {
            Column(Modifier.width(280.dp)) {
                WeaveThumbnailCard(title = "Plan", modifier = Modifier.testTag("thumb"), meta = "2 h ago", onClick = { thumbTaps++ }) { WeaveIcon(Weave.icons.file, null) }
            }
        }
        val tree = compose.onNode(hasClickAction() and hasText("Plan")).fetchSemanticsNode()
        assertEquals(Role.Button, tree.config.getOrNull(SemanticsProperties.Role))
        assertTrue("meta is read with the title", tree.config[SemanticsProperties.Text].any { it.text == "2 h ago" })
        compose.onNode(hasClickAction() and hasText("Plan")).performClick()
        assertEquals(1, thumbTaps)
        compose.assertWeaveA11y()
    }

    @Test
    fun onboardingPageOffersBothNamedActions() {
        var primary = 0
        var secondary = 0
        compose.setWeaveContent {
            Box(Modifier.width(320.dp).height(720.dp)) {
                WeaveOnboardingPage(
                    "Plan your day",
                    actionText = "Get started",
                    onAction = { primary++ },
                    bullets = listOf(WeaveBullet(Weave.icons.calendar, "See today at a glance"), WeaveBullet(Weave.icons.clock, "Reminders that fit")),
                    secondaryText = "Not now",
                    onSecondary = { secondary++ },
                )
            }
        }
        val start = compose.onNode(hasClickAction() and hasText("Get started"))
        val later = compose.onNode(hasClickAction() and hasText("Not now"))
        assertEquals(Role.Button, start.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        assertEquals(Role.Button, later.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        start.performClick()
        later.performClick()
        assertEquals(1, primary)
        assertEquals(1, secondary)
        compose.assertWeaveA11y()
    }

    @Test
    fun carouselPagesAndDotsPassTheAccessibilityRules() {
        compose.setWeaveContent {
            Column {
                val state = rememberPagerState { 3 }
                WeaveCarousel(state) { index ->
                    WeaveCard(onClick = {}) { WeaveText("Card " + (index + 1)) }
                }
                WeavePageDots(state)
            }
        }
        val first = compose.onNode(hasClickAction() and hasText("Card 1"))
        assertEquals(Role.Button, first.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        first.performClick()
        compose.assertWeaveA11y()
    }

    @Test
    fun sliderAndStepperPassTheAccessibilityRulesAtTheirLimits() {
        compose.setWeaveContent {
            Column(Modifier.width(320.dp)) {
                WeaveSlider(0.5f, {}, Modifier.testTag("slider"))
                WeaveStepper(0, {}, range = 0..3)
            }
        }
        compose.onNodeWithContentDescription("Decrease").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase").assertIsDisplayed()
        compose.assertWeaveA11y()
    }

    @Test
    fun datePickerSpeaksItsTitleSelectedDayAndActions() {
        val picked = java.time.LocalDate.of(2026, 12, 11)
        val millis = picked.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDatePicker(visible = true, onDismiss = {}, onConfirm = {}, initialMillis = millis, title = "Pick a date")
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Pick a date").assertIsDisplayed()
        compose.onNodeWithContentDescription("Previous month").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next month").assertIsDisplayed()
        val day = compose.onNodeWithTag(calendarDayTag(picked), useUnmergedTree = true).assertIsSelected()
        assertTrue("the selected day speaks its full date", day.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString().contains("December 11, 2026"))
        assertEquals(Role.Button, compose.onNode(hasClickAction() and hasText("Cancel")).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        assertEquals(Role.Button, compose.onNode(hasClickAction() and hasText("Done")).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
    }

    @Test
    fun timePickerSpeaksItsTitleAndActions() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveTimePicker(visible = true, onDismiss = {}, onConfirm = { _, _ -> }, title = "Pick a time")
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Pick a time").assertIsDisplayed()
        assertEquals(Role.Button, compose.onNode(hasClickAction() and hasText("Cancel")).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        assertEquals(Role.Button, compose.onNode(hasClickAction() and hasText("Done")).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
    }

}
