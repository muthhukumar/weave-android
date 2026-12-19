package com.muthukumar.weave.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.util.Locale
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveHeroHeader: slots, overlap, stats, actions, widths, motion and reading order. */
@RunWith(RobolectricTestRunner::class)
class WeaveHeroHeaderTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun hero() =
        compose.weaveSnapshot("WeaveHeroHeader", weaveVariants(TestThemes.all)) {
            val cover = remember { CoverPainter() }
            var following by remember { mutableStateOf(false) }
            WeaveHeroHeader(
                title = "Priya Raman",
                subtitle = "Illustrator in Chennai",
                meta = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WeaveStatusDot(Weave.colors.success)
                        WeaveText("Open for work", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    }
                },
                leading = { WeaveAvatar("Priya Raman", size = WeaveAvatarSize.Xl) },
                media = {
                    androidx.compose.foundation.Image(
                        painter = cover,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                },
                stats = listOf(
                    WeaveHeroStat("Followers", WeaveFormat.number(124500.0, locale = Locale.forLanguageTag("en-IN")), onClick = {}),
                    WeaveHeroStat("Following", WeaveFormat.number(312.0, locale = Locale.forLanguageTag("en-IN"))),
                ),
                actions = {
                    WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following")
                    WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                },
            )
        }

    @Test
    fun heroSlots() =
        compose.weaveSnapshot("WeaveHeroHeader_slots", weaveVariants(TestThemes.all)) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space6)) {
                WeaveHeroHeader(
                    title = "November sketches",
                    subtitle = "A weekend set from the studio in Madurai",
                    leading = { WeaveAvatar("முத்து குமார்", size = WeaveAvatarSize.Lg) },
                    stats = listOf(WeaveHeroStat("Works", "24"), WeaveHeroStat("Views", "1,204")),
                    actions = { WeaveButton("Open set", {}) },
                )
                WeaveHeroHeader(title = "Just a title")
                WeaveHeroHeader(
                    title = "Harbour ferry",
                    meta = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WeaveStatusDot(Weave.colors.success)
                            WeaveText("Runs on time", style = Weave.type.caption, color = Weave.colors.textSecondary)
                        }
                    },
                )
            }
        }

    @Test
    fun heroCenter() =
        compose.weaveSnapshot("WeaveHeroHeader_center", weaveVariants(TestThemes.all)) {
            var following by remember { mutableStateOf(true) }
            WeaveHeroHeader(
                title = "अनिल शर्मा",
                subtitle = "Photographer, Kochi",
                leading = { WeaveAvatar("अनिल शर्मा", size = WeaveAvatarSize.Xl) },
                stats = listOf(
                    WeaveHeroStat("Followers", "1,24,500", onClick = {}),
                    WeaveHeroStat("Following", "312"),
                ),
                actions = {
                    WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following")
                    WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                },
                alignment = WeaveHeroAlignment.Center,
            )
        }

    @Test
    fun heroAdaptive() =
        compose.weaveSnapshot(
            "WeaveHeroHeader_adaptive",
            weaveVariants(TestThemes.all, fontScales = listOf(1f), widths = WeaveTestWidth.all),
        ) {
            WeaveHeroHeader(
                title = "Priya Raman",
                subtitle = "Illustrator in Chennai",
                leading = { WeaveAvatar("Priya Raman", size = WeaveAvatarSize.Lg) },
                stats = listOf(
                    WeaveHeroStat("Followers", "1,24,500", onClick = {}),
                    WeaveHeroStat("Following", "312"),
                    WeaveHeroStat("Sets", "48"),
                ),
                actions = { WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary) },
            )
        }

    @Test
    fun heroLong() =
        compose.weaveSnapshot("WeaveHeroHeader_long", weaveVariants(TestThemes.all)) {
            var following by remember { mutableStateOf(false) }
            WeaveHeroHeader(
                title = "Priya Raman draws the harbour, the market streets and every ferry that leaves at dawn",
                subtitle = "Illustrator and printmaker in Chennai",
                leading = { WeaveAvatar("Priya Raman", size = WeaveAvatarSize.Xl) },
                stats = listOf(
                    WeaveHeroStat("Followers", "1,24,500", onClick = {}),
                    WeaveHeroStat("Following", "312"),
                ),
                actions = {
                    WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following")
                    WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                },
            )
        }

    @Test
    fun heroFocus() =
        compose.weaveKeyboardFocusSnapshot("WeaveHeroHeader_focus", "follow", TestThemes.all) {
            WeaveHeroHeader(
                title = "Priya Raman",
                actions = { WeaveToggleButton("Follow", false, {}, Modifier.testTag("follow"), checkedText = "Following") },
            )
        }

    /** The title is a heading; a stat is one node said label first, a button only with onClick. */
    @Test
    fun titleIsAHeadingAndEachStatIsOneNodeLabelFirst() {
        var taps = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveHeroHeader(
                title = "Priya Raman",
                subtitle = "Illustrator in Chennai",
                stats = listOf(
                    WeaveHeroStat("Followers", "1,24,500", onClick = { taps++ }),
                    WeaveHeroStat("Following", "312"),
                ),
            )
        }
        val heading = compose.onNodeWithText("Priya Raman").fetchSemanticsNode()
        assertTrue("the title is a heading", heading.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Heading) != null)
        val followers = compose.onNodeWithContentDescription("Followers, 1,24,500")
        followers.assertHasClickAction()
        assertEquals("a tappable stat is a button", Role.Button, followers.fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Role))
        followers.performClick()
        followers.performClick()
        assertEquals("two quick taps act twice", 2, taps)
        val following = compose.onNodeWithContentDescription("Following, 312")
        assertEquals(
            "a stat without onClick has no click action",
            null,
            following.fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick),
        )
        assertEquals("the value is said once, as part of its stat", 1, compose.onAllNodesWithContentDescription("Followers, 1,24,500").fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    /** A keyboard focus lands on the tappable stat itself, with the Focused flag set. */
    @Test
    fun aTappableStatTakesKeyboardFocus() {
        compose.setWeaveContent(reduceMotion = true) {
            val inputMode = LocalInputModeManager.current
            LaunchedEffect(Unit) { inputMode.requestInputMode(InputMode.Keyboard) }
            WeaveHeroHeader(
                title = "Priya Raman",
                stats = listOf(
                    WeaveHeroStat("Followers", "1,24,500", onClick = {}),
                    WeaveHeroStat("Following", "312"),
                ),
            )
        }
        compose.onNodeWithContentDescription("Followers, 1,24,500").requestFocus()
        compose.waitForIdle()
        val node = compose.onNodeWithContentDescription("Followers, 1,24,500").fetchSemanticsNode()
        assertEquals("the stat holds keyboard focus", true, node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Focused))
    }

    /** Stats with and without a tap keep one top line, so their values share a baseline even with uneven content. */
    @Test
    fun tappableAndPlainStatsShareOneBaseline() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveHeroHeader(
                title = "Priya Raman",
                stats = listOf(
                    WeaveHeroStat("Followers and admirers", "1,24,500", onClick = {}),
                    WeaveHeroStat("Sets", "48"),
                    WeaveHeroStat("Years", "7", onClick = {}),
                ),
            )
        }
        val first = compose.onNodeWithContentDescription("Followers and admirers, 1,24,500").getBoundsInRoot()
        val second = compose.onNodeWithContentDescription("Sets, 48").getBoundsInRoot()
        val third = compose.onNodeWithContentDescription("Years, 7").getBoundsInRoot()
        assertEquals("all three stats start on one line", first.top, second.top)
        assertEquals("all three stats start on one line", first.top, third.top)
        assertTrue("a tappable stat is at least 48dp tall: $first", first.height.value >= 47.5f)
        assertTrue("and at least 48dp wide: $first", first.width.value >= 47.5f)
        compose.assertWeaveA11y()
    }

    /** Reading order top to bottom: title, subtitle, meta, stats, actions. */
    @Test
    fun readingOrderIsTitleSubtitleMetaStatsActions() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveHeroHeader(
                title = "Priya Raman",
                subtitle = "Illustrator in Chennai",
                meta = { WeaveText("Open for work", style = Weave.type.caption) },
                stats = listOf(WeaveHeroStat("Followers", "1,24,500")),
                actions = { WeaveButton("Message", {}) },
            )
        }
        val title = compose.onNodeWithText("Priya Raman").getBoundsInRoot()
        val subtitle = compose.onNodeWithText("Illustrator in Chennai").getBoundsInRoot()
        val meta = compose.onNodeWithText("Open for work").getBoundsInRoot()
        val stat = compose.onNodeWithContentDescription("Followers, 1,24,500").getBoundsInRoot()
        val action = compose.onNodeWithText("Message").getBoundsInRoot()
        assertTrue("title above subtitle", subtitle.top >= title.bottom)
        assertTrue("subtitle above meta", meta.top >= subtitle.bottom)
        assertTrue("meta above stats", stat.top >= meta.bottom)
        assertTrue("stats above actions", action.top >= stat.bottom)
    }

    /** No slot, no gap: a bare title is just the title; empty stats leave no row behind. */
    @Test
    fun missingSlotsLeaveNoGap() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                WeaveHeroHeader("Priya Raman", Modifier.testTag("bare"))
                WeaveHeroHeader(
                    "Anil Sharma",
                    Modifier.testTag("withStats"),
                    stats = listOf(WeaveHeroStat("Followers", "12")),
                )
            }
        }
        val bare = compose.onNodeWithTag("bare").getBoundsInRoot()
        val title = compose.onNodeWithText("Priya Raman").getBoundsInRoot()
        assertEquals("a bare header is exactly its title tall", title.height.value, bare.height.value, 1f)
        val withStats = compose.onNodeWithTag("withStats").getBoundsInRoot()
        assertTrue("stats add their own height and nothing else", withStats.height.value > bare.height.value + 40f)
    }

    /** With media the leading avatar sits half over the cover's bottom edge; without media it stands at the top. */
    @Test
    fun leadingOverlapsTheCoverByHalfAndStandsAtTheTopWithoutOne() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                WeaveHeroHeader(
                    "Priya Raman",
                    Modifier.testTag("covered"),
                    leading = { WeaveAvatar("Priya Raman", Modifier.testTag("leadingCovered"), size = WeaveAvatarSize.Xl) },
                    media = { Box(Modifier.fillMaxSize().testTag("media")) },
                )
                WeaveHeroHeader(
                    "Anil Sharma",
                    Modifier.testTag("plain"),
                    leading = { WeaveAvatar("Anil Sharma", Modifier.testTag("leadingPlain"), size = WeaveAvatarSize.Xl) },
                )
            }
        }
        val media = compose.onNodeWithTag("media").getBoundsInRoot()
        val leading = compose.onNodeWithTag("leadingCovered").getBoundsInRoot()
        val centre = (leading.top + leading.bottom) / 2f
        assertEquals("the avatar's centre is on the cover's bottom edge", media.bottom.value, centre.value, 1f)
        val plain = compose.onNodeWithTag("plain").getBoundsInRoot()
        val standing = compose.onNodeWithTag("leadingPlain").getBoundsInRoot()
        assertEquals("without media the avatar stands at the header's top", plain.top.value, standing.top.value, 1f)
    }

    /** A cover with no leading leaves no hole: the title follows the cover by one gap. */
    @Test
    fun mediaWithoutLeadingLeavesNoHole() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveHeroHeader(
                "Priya Raman",
                Modifier.testTag("hero"),
                media = { Box(Modifier.fillMaxSize().testTag("media")) },
            )
        }
        val media = compose.onNodeWithTag("media").getBoundsInRoot()
        val title = compose.onNodeWithText("Priya Raman").getBoundsInRoot()
        val gap = title.top.value - media.bottom.value
        assertTrue("the title follows the cover closely: gap $gap", gap in 0f..24f)
    }

    /** At 320dp and 200% text nothing is cut: the number stays whole, stats and actions wrap under each other. */
    @Test
    fun longContentWrapsAt320dpAndDoubleText() {
        compose.setWeaveContent(reduceMotion = true) {
            Scaled(2f) {
                Box(Modifier.width(Weave.space.space8 * 10)) {
                    WeaveHeroHeader(
                        "Priya Raman draws the harbour and every ferry that leaves at dawn",
                        Modifier.testTag("hero"),
                        subtitle = "Illustrator and printmaker in Chennai",
                        leading = { WeaveAvatar("Priya Raman", Modifier.testTag("leading"), size = WeaveAvatarSize.Xl) },
                        stats = listOf(
                            WeaveHeroStat("Followers", "1,24,500", onClick = {}),
                            WeaveHeroStat("Following", "312", onClick = {}),
                            WeaveHeroStat("Sets", "48"),
                            WeaveHeroStat("Works", "24"),
                        ),
                        actions = {
                            WeaveButton("Following", {}, Modifier.testTag("firstAction"), kind = WeaveButtonKind.Secondary)
                            WeaveButton("Message", {}, Modifier.testTag("secondAction"), kind = WeaveButtonKind.Secondary)
                        },
                    )
                }
            }
        }
        val hero = compose.onNodeWithTag("hero").getBoundsInRoot()
        val leading = compose.onNodeWithTag("leading").getBoundsInRoot()
        assertTrue("the avatar is not pushed out: $leading inside $hero", leading.left >= hero.left && leading.right <= hero.right && leading.top >= hero.top)
        val title = compose.onNodeWithText("Priya Raman draws the harbour and every ferry that leaves at dawn").getBoundsInRoot()
        assertTrue("the title stays inside the header: $title inside $hero", title.left >= hero.left - 1.dp && title.right <= hero.right + 1.dp)
        val stats = listOf("Followers, 1,24,500", "Following, 312", "Sets, 48", "Works, 24").map {
            compose.onNodeWithContentDescription(it).getBoundsInRoot()
        }
        for (stat in stats) {
            assertTrue("every stat stays inside: $stat inside $hero", stat.left >= hero.left - 1.dp && stat.right <= hero.right + 1.dp)
        }
        assertTrue("the stats wrap instead of squeezing at double text: $stats", stats.any { s -> stats.any { it.top > s.bottom } })
        val firstAction = compose.onNodeWithTag("firstAction").getBoundsInRoot()
        val secondAction = compose.onNodeWithTag("secondAction").getBoundsInRoot()
        assertTrue(
            "actions move under each other: $firstAction then $secondAction",
            secondAction.top >= firstAction.bottom - 1.dp || firstAction.right <= hero.right + 1.dp && secondAction.right <= hero.right + 1.dp,
        )
        assertTrue("no action is clipped at the edge", firstAction.right <= hero.right + 1.dp && secondAction.right <= hero.right + 1.dp)
        compose.assertWeaveA11y()
    }

    /** On a Medium window the stats stand at the end of the title block; centred, they stay under it. */
    @Test
    fun statsStandAtTheEndOnMediumAndUnderWhenCentred() {
        var alignment by mutableStateOf(WeaveHeroAlignment.Start)
        compose.setWeaveContent(WeaveTestWidth.Tablet, reduceMotion = true) {
            Box(Modifier.width(Weave.size.sheetMaxWidth)) {
                WeaveHeroHeader(
                    "Priya Raman",
                    Modifier.testTag("hero"),
                    subtitle = "Illustrator in Chennai",
                    leading = { WeaveAvatar("Priya Raman", size = WeaveAvatarSize.Lg) },
                    stats = listOf(
                        WeaveHeroStat("Followers", "1,24,500"),
                        WeaveHeroStat("Following", "312"),
                    ),
                    alignment = alignment,
                )
            }
        }
        val titleStart = compose.onNodeWithText("Priya Raman").getBoundsInRoot()
        val statStart = compose.onNodeWithContentDescription("Followers, 1,24,500").getBoundsInRoot()
        assertTrue("on Medium the stat stands beside the title: $statStart beside $titleStart", statStart.left > titleStart.right)
        alignment = WeaveHeroAlignment.Center
        compose.waitForIdle()
        val titleCentre = compose.onNodeWithText("Priya Raman").getBoundsInRoot()
        val statCentre = compose.onNodeWithContentDescription("Followers, 1,24,500").getBoundsInRoot()
        assertTrue("centred, the stat drops under the title: $statCentre under $titleCentre", statCentre.top >= titleCentre.bottom - 1.dp)
        val hero = compose.onNodeWithTag("hero").getBoundsInRoot()
        val heroCentre = (hero.left + hero.right) / 2f
        val followingCentre = compose.onNodeWithContentDescription("Following, 312").getBoundsInRoot()
        val statsMiddle = (statCentre.left.value + followingCentre.right.value) / 2f
        assertEquals("and the stats are centred with everything else", heroCentre.value, statsMiddle, 24f)
    }

    /** Centre alignment centres the leading, the words, the stats and the actions. */
    @Test
    fun centreAlignmentCentresEverything() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveHeroHeader(
                "Priya Raman",
                Modifier.testTag("hero"),
                subtitle = "Illustrator in Chennai",
                leading = { WeaveAvatar("Priya Raman", Modifier.testTag("leading"), size = WeaveAvatarSize.Lg) },
                stats = listOf(WeaveHeroStat("Followers", "1,24,500"), WeaveHeroStat("Following", "312")),
                actions = { WeaveButton("Message", {}, Modifier.testTag("action"), kind = WeaveButtonKind.Secondary) },
                alignment = WeaveHeroAlignment.Center,
            )
        }
        val hero = compose.onNodeWithTag("hero").getBoundsInRoot()
        val centre = (hero.left + hero.right) / 2f
        fun middleOf(bounds: DpRect) = (bounds.left.value + bounds.right.value) / 2f
        assertEquals("the leading is centred", centre.value, middleOf(compose.onNodeWithTag("leading").getBoundsInRoot()), 2f)
        assertEquals("the action is centred", centre.value, middleOf(compose.onNodeWithTag("action").getBoundsInRoot()), 2f)
        val stat = compose.onNodeWithContentDescription("Followers, 1,24,500").getBoundsInRoot()
        assertTrue("the stats sit under the centred title", stat.top >= compose.onNodeWithText("Priya Raman").getBoundsInRoot().bottom - 1.dp)
        compose.assertWeaveA11y()
    }

    /** A slot that arrives later opens with motion: the header is taller on more than four frames while it comes. */
    @Test
    fun aSlotArrivingLaterOpensWithMotion() {
        var subtitle by mutableStateOf<String?>(null)
        var stats by mutableStateOf(emptyList<WeaveHeroStat>())
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveHeroHeader(
                "Priya Raman",
                Modifier.testTag("hero"),
                subtitle = subtitle,
                stats = stats,
            )
        }
        compose.mainClock.advanceTimeByFrame()
        val settled = compose.onNodeWithTag("hero").getBoundsInRoot().height.value
        compose.runOnIdle { subtitle = "Illustrator in Chennai" }
        val heights = mutableListOf<Float>()
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            heights += compose.onNodeWithTag("hero").getBoundsInRoot().height.value
        }
        assertTrue("the subtitle opens through several heights: $heights", heights.toSet().size > 4)
        assertTrue("and ends taller", heights.last() > settled + 8f)
        val withSubtitle = heights.last()
        compose.runOnIdle { stats = listOf(WeaveHeroStat("Followers", "1,24,500")) }
        val statHeights = mutableListOf<Float>()
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            statHeights += compose.onNodeWithTag("hero").getBoundsInRoot().height.value
        }
        assertTrue("the stats row opens through several heights: $statHeights", statHeights.toSet().size > 4)
        assertTrue("and ends taller still", statHeights.last() > withSubtitle + 24f)
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        assertEquals("and settles", statHeights.last(), compose.onNodeWithTag("hero").getBoundsInRoot().height.value, 1f)
    }

    /** Under reduce motion a arriving slot is at its end height without a glide to sample. */
    @Test
    fun aSlotArrivingUnderReduceMotionSnapsToItsHeight() {
        var stats by mutableStateOf(emptyList<WeaveHeroStat>())
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveHeroHeader("Priya Raman", Modifier.testTag("hero"), stats = stats)
        }
        compose.mainClock.advanceTimeByFrame()
        val settled = compose.onNodeWithTag("hero").getBoundsInRoot().height.value
        compose.runOnIdle { stats = listOf(WeaveHeroStat("Followers", "1,24,500")) }
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            if (compose.onNodeWithTag("hero").getBoundsInRoot().height.value > settled + 24f) return@repeat
        }
        compose.mainClock.advanceTimeBy(1_000)
        val grown = compose.onNodeWithTag("hero").getBoundsInRoot().height.value
        assertTrue("the stat is composed after arriving", compose.onAllNodesWithContentDescription("Followers, 1,24,500").fetchSemanticsNodes().isNotEmpty())
        compose.runOnIdle { stats = emptyList() }
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            if (compose.onNodeWithTag("hero").getBoundsInRoot().height.value < grown - 24f) return@repeat
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        val shrunk = compose.onNodeWithTag("hero").getBoundsInRoot().height.value
        assertTrue("the slot came to its end height: $settled then $grown", grown > settled + 24f)
        assertTrue("and went back to its end height: $grown then $shrunk", grown > shrunk + 24f)
    }

    /** Right to left the leading stands at the right and the first stat leads from the right. */
    @Test
    fun leadingAndStatsMirrorInRightToLeft() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                WeaveHeroHeader(
                    "Priya Raman",
                    Modifier.testTag("hero"),
                    leading = { WeaveAvatar("Priya Raman", Modifier.testTag("leading"), size = WeaveAvatarSize.Lg) },
                    stats = listOf(WeaveHeroStat("Followers", "1,24,500"), WeaveHeroStat("Following", "312")),
                )
            }
        }
        val hero = compose.onNodeWithTag("hero").getBoundsInRoot()
        val leadingLtr = compose.onNodeWithTag("leading").getBoundsInRoot()
        assertTrue("in LTR the leading is at the start", leadingLtr.left.value - hero.left.value < hero.right.value - leadingLtr.right.value)
        direction = LayoutDirection.Rtl
        compose.waitForIdle()
        val leadingRtl = compose.onNodeWithTag("leading").getBoundsInRoot()
        assertTrue("in RTL the leading mirrors to the right", hero.right.value - leadingRtl.right.value < leadingRtl.left.value - hero.left.value + 1f)
        val first = compose.onNodeWithContentDescription("Followers, 1,24,500").getBoundsInRoot()
        val second = compose.onNodeWithContentDescription("Following, 312").getBoundsInRoot()
        assertTrue("in RTL the first stat stands to the right of the second", first.left > second.left)
    }

    /** Two, three and four stats, mixed taps, uneven lengths: one composition, all rules pass. */
    @Test
    fun everyHeroStatePassesTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space6)) {
                WeaveHeroHeader(
                    "Priya Raman",
                    subtitle = "முத்து குமார் ಅವರ ಸ್ಟುಡಿಯೋ",
                    leading = { WeaveAvatar("Priya Raman", size = WeaveAvatarSize.Xl) },
                    media = { Box(Modifier.size(Weave.space.space18 * 3, Weave.space.space18)) },
                    stats = listOf(
                        WeaveHeroStat("Followers", "1,24,500", onClick = {}),
                        WeaveHeroStat("Following", "312"),
                    ),
                    actions = {
                        WeaveToggleButton("Follow", false, {}, checkedText = "Following")
                        WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                    },
                )
                WeaveHeroHeader(
                    "अनिल शर्मा",
                    leading = { WeaveAvatar("अनिल शर्मा", size = WeaveAvatarSize.Lg) },
                    stats = listOf(
                        WeaveHeroStat("Works", "24"),
                        WeaveHeroStat("Views", "1,204"),
                        WeaveHeroStat("Years", "7"),
                    ),
                    alignment = WeaveHeroAlignment.Center,
                )
                WeaveHeroHeader("₹12,400 budget", stats = listOf(WeaveHeroStat("Spent", "₹12,400"), WeaveHeroStat("Left", "₹5,600"), WeaveHeroStat("Days", "18"), WeaveHeroStat("Team", "6", onClick = {})))
            }
        }
        compose.assertWeaveA11y()
    }

    @Composable
    private fun Scaled(fontScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), content = content)
    }

    /** A 2:1 cover: sky over a sea band, so a cropped band is obvious in a snapshot. */
    private class CoverPainter : Painter() {
        override val intrinsicSize: Size = Size(320f, 160f)

        override fun DrawScope.onDraw() {
            drawRect(Color(0xFF7FB2E5))
            drawRect(Color(0xFF2D6FC4), topLeft = Offset(0f, size.height * 0.55f), size = Size(size.width, size.height * 0.45f))
        }
    }

    /** A slot that leaves takes its gap with it: the header shrinks to its end without a last jump. */
    @Test
    fun aSlotLeavesWithItsGap() {
        var shown by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveHeroHeader(
                "Priya Raman",
                Modifier.testTag("hero"),
                leading = if (shown) ({ Box(Modifier.size(64.dp)) }) else null,
                stats = if (shown) listOf(WeaveHeroStat("Followers", "12")) else emptyList(),
                actions = if (shown) ({ Box(Modifier.size(48.dp)) }) else null,
            )
        }
        compose.mainClock.advanceTimeBy(1_000)
        fun frames(to: Boolean): List<Float> {
            compose.runOnIdle { shown = to }
            return (0 until 90).map {
                compose.mainClock.advanceTimeByFrame()
                compose.onNodeWithTag("hero").getBoundsInRoot().height.value
            }
        }
        val leaving = frames(false)
        val last = leaving.zipWithNext { a, b -> a - b }.last { it > 0.5f }
        assertTrue("the last step is a jump of $last: $leaving", last < 6f)
        val arriving = frames(true)
        val first = arriving.zipWithNext { a, b -> b - a }.first { it > 0.5f }
        assertTrue("the first step is a jump of $first: $arriving", first < 24f)
    }

    /** The gap follows what stands on the cover: round an avatar, square round a tile. No corner touches the cover. */
    @Test
    fun theGapFollowsASquareLeading() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveHeroHeader(
                "Harbour",
                Modifier.testTag("hero"),
                leading = { Box(Modifier.testTag("tile").size(64.dp).background(Color.Red)) },
                media = { Box(Modifier.fillMaxSize().background(Color.Blue)) },
            )
        }
        val pixels = compose.onNodeWithTag("hero").captureToImage().toPixelMap()
        val hero = compose.onNodeWithTag("hero").getBoundsInRoot()
        val tile = compose.onNodeWithTag("tile").getBoundsInRoot()
        val scale = pixels.width / hero.width.value
        fun at(x: Float, y: Float) = pixels[((x - hero.left.value) * scale).toInt(), ((y - hero.top.value) * scale).toInt()]
        assertEquals("the tile is there", Color.Red, at(tile.left.value + 2f, tile.top.value + 2f))
        assertNotEquals("the cover touches the side", Color.Blue, at(tile.left.value - 1f, tile.top.value + 4f))
        assertNotEquals("the cover touches the top", Color.Blue, at(tile.left.value + 4f, tile.top.value - 1f))
        assertEquals("the cover goes on past the gap", Color.Blue, at(tile.left.value - 6f, tile.top.value + 4f))
    }

    /** Display only when the title fits one line; otherwise headline. The choice is made before the first frame. */
    @Test
    fun titleStyleFollowsWhetherOneLineFitsWithoutChangingAfterTheFirstFrame() {
        val longTitle = "A title long enough to wrap onto a second line at display size"
        var displaySize = 0f
        var headlineSize = 0f
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                displaySize = Weave.type.display.fontSize.value
                headlineSize = Weave.type.headline.fontSize.value
                Column {
                    WeaveHeroHeader("Priya Raman", Modifier.testTag("short"))
                    WeaveHeroHeader(longTitle, Modifier.testTag("long"))
                }
            }
        }
        fun textLayout(text: String): TextLayoutResult {
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            return layouts.last()
        }
        val boxes = mutableListOf<androidx.compose.ui.unit.DpRect>()
        val sizes = mutableListOf<Pair<Float, Float>>()
        repeat(4) {
            compose.mainClock.advanceTimeByFrame()
            boxes += compose.onNodeWithText(longTitle, useUnmergedTree = true).getBoundsInRoot()
            sizes += textLayout(longTitle).layoutInput.style.fontSize.value to
                textLayout(longTitle).layoutInput.style.fontWeight!!.weight.toFloat()
        }
        assertEquals("a one-line title uses display", displaySize, textLayout("Priya Raman").layoutInput.style.fontSize.value, 0.01f)
        assertEquals("a wrapping title uses headline", headlineSize, textLayout(longTitle).layoutInput.style.fontSize.value, 0.01f)
        assertTrue("the long title really wraps", textLayout(longTitle).lineCount >= 2)
        assertTrue("its size never changes after the first frame: $boxes", boxes.all { it.width == boxes.first().width && it.height == boxes.first().height })
        assertEquals("its style never changes after the first frame: $sizes", 1, sizes.distinct().size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    /** A centred title draws in the centre of the width, and only the chosen style is in the semantics tree. */
    @Test
    fun centeredTitleInkIsCenteredAndOnlyTheChosenTitleIsInSemantics() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.fillMaxWidth().background(Color.White).testTag("root")) {
                    WeaveHeroHeader(title = "H H", alignment = WeaveHeroAlignment.Center)
                }
            }
        }
        compose.waitForIdle()
        assertEquals("the chosen title appears once", 1, compose.onAllNodesWithText("H H", useUnmergedTree = true).fetchSemanticsNodes().size)
        val map = compose.onNodeWithTag("root").captureToImage().toPixelMap()
        val ink = inkColumns(map)
        assertTrue("the title drew ink", ink != null)
        val center = (ink!!.first + ink.second + 1) / 2f
        assertEquals("centred ink sits in the middle", map.width / 2f, center, 2f)
    }

    /** In right-to-left the title starts at the right edge of its content, not the left. */
    @Test
    fun rtlTitleInkReachesTheRightEdge() {
        var gutterDp = 0f
        var pxPerDp = 1f
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NorthstarTheme(reduceMotion = true) {
                    pxPerDp = LocalDensity.current.density
                    gutterDp = Weave.space.screenGutter.value
                    Box(Modifier.fillMaxWidth().background(Color.White).testTag("root")) {
                        WeaveHeroHeader(title = "H H H")
                    }
                }
            }
        }
        compose.waitForIdle()
        val map = compose.onNodeWithTag("root").captureToImage().toPixelMap()
        val ink = inkColumns(map)
        assertTrue("the title drew ink", ink != null)
        val gutter = gutterDp * pxPerDp
        val message = "RTL ink at " + ink!!.second + " of " + map.width + ", gutter " + gutter
        assertTrue(message, ink.second >= map.width - gutter - 6f)
        assertTrue("RTL ink does not start at the left", ink.first > map.width / 2f)
    }

    /** Changing to another one-line title at the same layout size redraws the new name's pixels. */
    @Test
    fun changingTitleAtTheSameSizeRedrawsTheNewName() {
        var title by mutableStateOf("Priya Raman")
        var generation by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.fillMaxWidth().background(Color.White).testTag("root")) {
                    key(generation) { WeaveHeroHeader(title = title) }
                }
            }
        }
        compose.waitForIdle()
        val before = compose.onNodeWithTag("root").captureToImage().toPixelMap()
        title = "Anita Sharma"
        compose.waitForIdle()
        val changed = compose.onNodeWithTag("root").captureToImage().toPixelMap()
        assertTrue("the title changed on screen", differingPixels(before, changed) > 80)
        compose.onNodeWithText("Anita Sharma").assertExists()
        assertEquals("the old title is gone", 0, compose.onAllNodesWithText("Priya Raman", useUnmergedTree = true).fetchSemanticsNodes().size)
        generation = 1
        compose.waitForIdle()
        val fresh = compose.onNodeWithTag("root").captureToImage().toPixelMap()
        assertEquals("the changed title has the new name's pixels", 0, differingPixels(changed, fresh))
    }

    private fun inkColumns(map: androidx.compose.ui.graphics.PixelMap): Pair<Int, Int>? {
        var first = -1
        var last = -1
        for (y in 0 until map.height) {
            for (x in 0 until map.width) {
                val c = map[x, y]
                if (c.red < 0.6f && c.green < 0.6f && c.blue < 0.6f) {
                    if (first < 0 || x < first) first = x
                    if (x > last) last = x
                }
            }
        }
        return if (first < 0 || last < 0) null else first to last
    }

    private fun differingPixels(a: androidx.compose.ui.graphics.PixelMap, b: androidx.compose.ui.graphics.PixelMap): Int {
        var count = 0
        for (y in 0 until minOf(a.height, b.height)) {
            for (x in 0 until minOf(a.width, b.width)) {
                val p = a[x, y]
                val q = b[x, y]
                if (abs(p.red - q.red) > 0.01f || abs(p.green - q.green) > 0.01f || abs(p.blue - q.blue) > 0.01f) count++
            }
        }
        return count
    }
}
