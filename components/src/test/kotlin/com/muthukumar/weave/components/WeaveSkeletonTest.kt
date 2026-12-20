package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The loading placeholder: its ground and its shimmer. */
@RunWith(RobolectricTestRunner::class)
class WeaveSkeletonTest {
    @get:Rule val compose = createComposeRule()

    /** A loading skeleton paints exactly the theme's `skeleton` role: one fill, never a tint drawn twice. */
    @Test
    fun skeletonPaintsTheSkeletonRole() {
        val cases = TestThemes.all.flatMap { t -> t.modes.map { t to it } }
        var case by mutableStateOf<Pair<WeaveThemeDefinition, WeaveMode>>(cases.first())
        compose.setContent {
            WeaveTheme(case.first, mode = case.second, reduceMotion = true) {
                WeaveSkeleton(loading = true, modifier = Modifier.testTag("skeleton")) {
                    Box(Modifier.size(Weave.size.touchMin))
                }
            }
        }
        for (c in cases) {
            case = c
            compose.waitForIdle()
            val expected = c.second.colors.skeleton
            val pixels = compose.onNodeWithTag("skeleton").captureToImage().toPixelMap()
            val centre = pixels[pixels.width / 2, pixels.height / 2]
            val close = abs(centre.red - expected.red) <= TOLERANCE &&
                abs(centre.green - expected.green) <= TOLERANCE &&
                abs(centre.blue - expected.blue) <= TOLERANCE
            assertTrue("${c.first.name}/${c.second.key}: centre $centre, skeleton $expected", close)
        }
    }
    /**
     * The shimmer must be seen: in every mode the sweep changes the middle of the placeholder by a visible contrast,
     * and the highlight is somewhere on the row in every frame (no pause between two sweeps).
     * And it must be clean: inside a group the block fills its row to the corners, so nothing of the group's surface
     * shows beside it in any frame.
     */
    @Test
    fun skeletonShimmerIsVisibleAndFillsItsRow() {
        val cases = TestThemes.all.flatMap { t -> t.modes.map { t to it } }
        var case by mutableStateOf<Pair<WeaveThemeDefinition, WeaveMode>>(cases.first())
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(case.first, mode = case.second, reduceMotion = false, animateColors = false) {
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveGroup(Modifier.width(Weave.space.space18 * 2).testTag("group")) {
                        repeat(3) { i ->
                            item { WeaveSkeleton(loading = true, Modifier.testTag("row$i").fillMaxWidth()) { WeaveListRow("Plan the week", subtitle = "Today") } }
                        }
                    }
                }
            }
        }
        for (c in cases) {
            case = c
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeBy(1_000)
            val colors = c.second.colors
            val name = "${c.first.name}/${c.second.key}"
            var strongest = 1f
            var weakestFrame = Float.MAX_VALUE
            repeat(SHIMMER_SAMPLES) {
                compose.mainClock.advanceTimeBy(SHIMMER_STEP_MS)
                val middle = compose.onNodeWithTag("row1").captureToImage().toPixelMap()
                strongest = maxOf(strongest, contrast(middle[middle.width / 2, middle.height / 2], colors.skeleton))
                weakestFrame = minOf(weakestFrame, (0 until middle.width).maxOf { contrast(middle[it, middle.height / 2], colors.skeleton) })
                // The middle row is square: its very corners are placeholder, not surface.
                for (x in listOf(0, middle.width - 1)) for (y in listOf(1, middle.height - 2)) {
                    assertSkeletonOver(colors, middle[x, y], "$name row corner $x,$y")
                }
                // The group's round corner fades from the placeholder straight to the page, with no light rim.
                val group = compose.onNodeWithTag("group").captureToImage().toPixelMap()
                for (x in 0 until CORNER) for (y in 0 until CORNER) assertSkeletonOver(colors, group[x, y], "$name group corner $x,$y")
            }
            assertTrue("$name: the shimmer's contrast over the skeleton is $strongest", strongest >= SHIMMER_MIN)
            assertTrue("$name: between two sweeps the contrast drops to $weakestFrame", weakestFrame >= SHIMMER_MIN)
        }
    }
    /** The placeholder at rest, and the loaded content it gives way to. */
    @Test
    fun skeleton() = compose.weaveSnapshot("WeaveSkeleton", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveSkeleton(loading = true) { WeaveText("A title that is still loading") }
            WeaveSkeleton(loading = false) { WeaveText("Loaded title") }
            WeaveSkeleton(loading = true) { Box(Modifier.size(Weave.size.touchMin)) }
        }
    }

    /**
     * While covered, the content is out of the accessibility tree a reader or keyboard travels, a tap on it does
     * nothing, and it comes back in the first frame the cover starts to fade.
     */
    @Test
    fun coveredContentIsHiddenUntappableAndReturnsAsTheCoverFades() {
        var loading by mutableStateOf(true)
        var clicks = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSkeleton(loading, Modifier.testTag("skeleton")) {
                WeaveButton("HiddenButton", { clicks++ }, Modifier.testTag("button"))
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue("covered content is hidden from accessibility", isHidden("button"))
        assertEquals("the cover says it is loading", 1, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
        compose.onNodeWithTag("button", useUnmergedTree = true).performTouchInput { click(center) }
        assertEquals("a tap while covered does nothing", 0, clicks)
        compose.assertWeaveA11y()
        loading = false
        Snapshot.sendApplyNotifications()
        // The first frame starts the fade (the target changes); within the next few the cover is
        // below opaque, the content is back and the announcement is gone, while it is still fading.
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("back as the cover starts to fade", !isHidden("button"))
        assertEquals(0, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag("button").performTouchInput { click(center) }
        assertEquals("uncovered, the tap lands", 1, clicks)
    }

    /** Nested skeletons: the outermost loading skeleton alone announces its label. */
    @Test
    fun onlyTheOutermostSkeletonAnnounces() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSkeleton(loading = true, modifier = Modifier.testTag("outer"), loadingLabel = "Loading photos") {
                Column {
                    WeaveText("Behind the cover")
                    WeaveSkeleton(loading = true, modifier = Modifier.testTag("inner")) { WeaveText("Inner content") }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithContentDescription("Loading photos").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
        val inner = compose.onNodeWithTag("inner", useUnmergedTree = true).fetchSemanticsNode().config
        assertNull("the inner skeleton is silent", inner.getOrNull(SemanticsProperties.ContentDescription))
        val outer = compose.onNodeWithTag("outer").fetchSemanticsNode().config
        assertEquals(listOf("Loading photos"), outer[SemanticsProperties.ContentDescription])
    }

    /** Ten sibling skeletons each say "Loading" — the behaviour the KDoc tells callers to group around. */
    @Test
    fun tenSiblingSkeletonsSayLoadingTenTimes() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                repeat(10) {
                    WeaveSkeleton(loading = true) { Box(Modifier.size(Weave.space.space8)) }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(10, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
    }

    /** The grouped form the KDoc recommends: one outer skeleton over the rows says "Loading" once. */
    @Test
    fun oneSkeletonAroundTenRowsSaysLoadingOnce() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSkeleton(loading = true) {
                Column {
                    repeat(10) {
                        WeaveSkeleton(loading = true) { Box(Modifier.size(Weave.space.space8)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
    }

    /** True when the tagged node or a semantics ancestor of it is hidden from accessibility. */
    private fun isHidden(tag: String): Boolean {
        var node: androidx.compose.ui.semantics.SemanticsNode? =
            compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        while (node != null) {
            if (node.config.contains(SemanticsProperties.HideFromAccessibility)) return true
            node = node.parent
        }
        return false
    }

    /** [pixel] is the placeholder (anywhere in its sweep), the page, or an anti-aliased mix of the two. */
    private fun assertSkeletonOver(colors: WeaveColors, pixel: Color, where: String) {
        val closest = (0..10).minOf { sweep ->
            val fill = lerp(colors.skeleton, colors.text, 0.017f * sweep)
            (0..20).minOf { mix -> distance(lerp(colors.background, fill, mix / 20f), pixel) }
        }
        assertTrue("$where shows $pixel", closest <= 0.02f)
    }

    private fun distance(a: Color, b: Color) = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }
    private companion object {
        /** One 8-bit step either way, for colour-space rounding. */
        const val TOLERANCE = 1.5f / 255f

        /** The least contrast between the sweep and the placeholder that reads as movement at a glance. */
        const val SHIMMER_MIN = 1.15f
        const val SHIMMER_SAMPLES = 24
        const val SHIMMER_STEP_MS = 96L
        const val CORNER = 12
    }

    /** Tab and a focus request both pass over what the cover hides, and focus that was inside leaves it. */
    @Test
    fun theKeyboardCannotReachCoveredContent() {
        var loading by mutableStateOf(false)
        val requester = FocusRequester()
        var focused = false
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveSkeleton(loading) {
                        WeaveButton("Open", {}, Modifier.focusRequester(requester).onFocusChanged { focused = it.hasFocus })
                    }
                }
            }
        }
        compose.runOnIdle { requester.requestFocus() }
        compose.waitForIdle()
        assertTrue("reachable while it shows", focused)
        loading = true
        compose.waitForIdle()
        assertTrue("focus leaves as it is covered", !focused)
        compose.runOnIdle { requester.requestFocus() }
        compose.waitForIdle()
        assertTrue("not reachable while covered", !focused)
        loading = false
        compose.waitForIdle()
        compose.runOnIdle { requester.requestFocus() }
        compose.waitForIdle()
        assertTrue("reachable again", focused)
    }

    private object KeyboardMode : InputModeManager {
        override val inputMode: InputMode = InputMode.Keyboard
        override fun requestInputMode(inputMode: InputMode): Boolean = true
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp-mdpi")
    fun skeletonShapesSnapshot() = compose.weaveSnapshot("WeaveSkeleton_shapes", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveSkeletonGroup {
            Column(Modifier.fillMaxWidth()) {
                WeaveSkeletonHeader()
                Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                    WeaveSkeletonSectionHeader()
                    WeaveGroup {
                        item { WeaveSkeletonRow(index = 0) }
                        item { WeaveSkeletonRow(index = 1) }
                    }
                }
                WeaveSkeletonText(
                    Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
                    lines = 3,
                )
            }
        }
    }

    /** Every row's subtitle bar is clearly shorter than its title bar; no fixed pattern makes the second line win. */
    @Test
    fun rowSkeletonSubtitleBarIsAlwaysShorterThanTheTitleBar() {
        var background = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            background = Weave.colors.background
            Box(Modifier.width(320.dp).background(Weave.colors.background)) {
                WeaveSkeletonGroup {
                    Column(Modifier.fillMaxWidth()) {
                        repeat(8) { index ->
                            WeaveSkeletonRow(Modifier.testTag("row$index"), index = index, leading = false)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        fun differs(pixel: Color, reference: Color): Boolean =
            abs(pixel.red - reference.red) > 0.03f || abs(pixel.green - reference.green) > 0.03f || abs(pixel.blue - reference.blue) > 0.03f
        for (index in 0 until 8) {
            val map = compose.onNodeWithTag("row$index", useUnmergedTree = true).captureToImage().toPixelMap()
            val bands = mutableListOf<IntRange>()
            var start = -1
            for (y in 0 until map.height) {
                val hasInk = (0 until map.width).any { x -> differs(map[x, y], background) }
                if (hasInk && start < 0) start = y
                if (!hasInk && start >= 0) {
                    bands += start until y
                    start = -1
                }
            }
            if (start >= 0) bands += start until map.height
            val bars = bands.filter { it.last - it.first >= 4 }
            assertTrue("row $index has a title bar and a subtitle bar: $bands", bars.size >= 2)
            fun barWidth(band: IntRange): Int {
                val y = (band.first + band.last) / 2
                var left = map.width
                var right = -1
                for (x in 0 until map.width) if (differs(map[x, y], background)) { left = minOf(left, x); right = maxOf(right, x) }
                return right - left + 1
            }
            val title = barWidth(bars.first())
            val subtitle = barWidth(bars.last())
            assertTrue("row $index: subtitle bar ${subtitle}dp is clearly shorter than title bar ${title}dp", subtitle <= title * 0.8f)
        }
    }

    /** The skeleton cover has the same cut-out gap around its avatar as the real header. */
    @Test
    fun headerSkeletonCutsTheAvatarGapOutOfTheCover() {
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.background(Color.Blue)) {
                WeaveSkeletonHeader(
                    Modifier.testTag("hero"),
                    cover = true,
                    leading = true,
                    stats = 0,
                    actions = 0,
                    avatarSize = Weave.size.avatarXl,
                )
            }
        }
        compose.waitForIdle()
        val pixels = compose.onNodeWithTag("hero").captureToImage().toPixelMap()
        val hero = compose.onNodeWithTag("hero").getBoundsInRoot()
        val avatar = compose.onNodeWithTag(WEAVE_SKELETON_HEADER_AVATAR_TAG, useUnmergedTree = true).getBoundsInRoot()
        val scale = pixels.width / (hero.right.value - hero.left.value)
        fun at(x: Float, y: Float): Color {
            val px = ((x - hero.left.value) * scale).toInt().coerceIn(0, pixels.width - 1)
            val py = ((y - hero.top.value) * scale).toInt().coerceIn(0, pixels.height - 1)
            return pixels[px, py]
        }
        fun isBlue(color: Color) = color.blue > 0.8f && color.red < 0.25f && color.green < 0.25f
        val midX = (avatar.left.value + avatar.right.value) / 2f
        val radius = (avatar.right.value - avatar.left.value) / 2f
        val sideY = avatar.top.value + 15f
        val circleInset = radius - sqrt(radius * radius - (radius - 15f) * (radius - 15f))
        val circleLeft = avatar.left.value + circleInset
        assertTrue("the gap at the avatar's side shows behind: ${at(circleLeft - 1f, sideY)}", isBlue(at(circleLeft - 1f, sideY)))
        assertTrue("the gap above the avatar shows behind: ${at(midX, avatar.top.value - 1f)}", isBlue(at(midX, avatar.top.value - 1f)))
        assertTrue("the cover continues past the gap: ${at(circleLeft - 6f, sideY)}", !isBlue(at(circleLeft - 6f, sideY)))
    }

    /** The header skeleton has the real hero header's geometry on Compact and wide windows. */
    @Test
    fun headerSkeletonMatchesHeroHeaderOnCompactWithCover() = assertHeaderMatches(WeaveTestWidth.Phone, cover = true)

    @Test
    fun headerSkeletonMatchesHeroHeaderOnWideWithoutCover() = assertHeaderMatches(WeaveTestWidth.Foldable, cover = false)

    private fun assertHeaderMatches(window: WeaveTestWidth, cover: Boolean) {
        var actionWidth = 0.dp
        compose.setWeaveContent(window, reduceMotion = true) {
            actionWidth = Weave.space.space18 + Weave.space.space8
            Box(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().testTag("real-frame")) {
                    WeaveHeroHeader(
                        title = "Meera Nair",
                        subtitle = "Illustrator in Chennai",
                        leading = { WeaveAvatar("Meera Nair", Modifier.testTag("real-avatar"), size = WeaveAvatarSize.Lg) },
                        media = if (cover) {
                            { Box(Modifier.fillMaxSize().background(Weave.colors.accentSubtle)) }
                        } else {
                            null
                        },
                        stats = listOf(
                            WeaveHeroStat("Posts", "128"),
                            WeaveHeroStat("Likes", "124"),
                        ),
                        actions = {
                            WeaveButton("Follow", {}, Modifier.testTag("real-action-0").width(actionWidth), kind = WeaveButtonKind.Secondary)
                            WeaveButton("Share", {}, Modifier.testTag("real-action-1").width(actionWidth), kind = WeaveButtonKind.Secondary)
                        },
                    )
                }
                Box(Modifier.fillMaxWidth().testTag("skeleton-frame")) {
                    WeaveSkeletonHeader(cover = cover, leading = true, stats = 2, actions = 2)
                }
            }
        }
        compose.waitForIdle()
        val realFrame = compose.onNodeWithTag("real-frame").fetchSemanticsNode().boundsInRoot
        val skeletonFrame = compose.onNodeWithTag("skeleton-frame").fetchSemanticsNode().boundsInRoot
        val density = compose.onNodeWithTag("real-frame").fetchSemanticsNode().layoutInfo.density.density
        val tolerance = 4f * density
        fun relative(rect: androidx.compose.ui.geometry.Rect, frame: androidx.compose.ui.geometry.Rect) =
            androidx.compose.ui.geometry.Rect(rect.left - frame.left, rect.top - frame.top, rect.right - frame.left, rect.bottom - frame.top)
        val mismatches = mutableListOf<String>()
        val seen = mutableListOf<String>()
        fun assertRole(name: String, realTag: String? = null, realText: String? = null, realDescription: String? = null, skeletonTag: String) {
            val realBounds = when {
                realTag != null -> compose.onNodeWithTag(realTag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                realText != null -> compose.onNodeWithText(realText, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                else -> compose.onNodeWithContentDescription(requireNotNull(realDescription), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            }
            val skeletonBounds = compose.onNodeWithTag(skeletonTag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val r = relative(realBounds, realFrame)
            val s = relative(skeletonBounds, skeletonFrame)
            val near = abs(r.left - s.left) <= tolerance && abs(r.top - s.top) <= tolerance &&
                abs(r.right - s.right) <= tolerance && abs(r.bottom - s.bottom) <= tolerance
            seen += "$name real=$r skeleton=$s"
            if (!near) mismatches += "$name: skeleton $s is not within 4dp (density $density, tolerance $tolerance) of the real header $r"
        }
        assertRole("avatar", realTag = "real-avatar", skeletonTag = WEAVE_SKELETON_HEADER_AVATAR_TAG)
        assertRole("title", realText = "Meera Nair", skeletonTag = WEAVE_SKELETON_HEADER_TITLE_TAG)
        assertRole("first stat", realDescription = "Posts, 128", skeletonTag = "$WEAVE_SKELETON_HEADER_STAT_TAG-0")
        assertRole("second stat", realDescription = "Likes, 124", skeletonTag = "$WEAVE_SKELETON_HEADER_STAT_TAG-1")
        assertRole("first action", realTag = "real-action-0", skeletonTag = "$WEAVE_SKELETON_HEADER_ACTION_TAG-0")
        assertRole("second action", realTag = "real-action-1", skeletonTag = "$WEAVE_SKELETON_HEADER_ACTION_TAG-1")
        assertEquals(
            "the whole header matches the hero's height: realFrame=$realFrame skeletonFrame=$skeletonFrame roles=$seen",
            realFrame.height,
            skeletonFrame.height,
            tolerance,
        )
        assertTrue(mismatches.joinToString("\n"), mismatches.isEmpty())
    }

    /** Loaded rows with and without a leading slot keep their height under the matching skeleton, at normal and 200% text. */
    @Test
    fun rowSkeletonMatchesLoadedRowsWithAndWithoutLeading() {
        var fontScale by mutableStateOf(1f)
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                Column(Modifier.fillMaxWidth()) {
                    WeaveListRow("Two line leading", Modifier.testTag("loaded-2-lead"), subtitle = "Today", leading = { WeaveAvatar("A", size = WeaveAvatarSize.Md) })
                    WeaveListRow("Two line plain", Modifier.testTag("loaded-2-plain"), subtitle = "Today")
                    WeaveListRow("One line leading", Modifier.testTag("loaded-1-lead"), leading = { WeaveAvatar("A", size = WeaveAvatarSize.Md) })
                    WeaveListRow("One line plain", Modifier.testTag("loaded-1-plain"))
                    WeaveSkeletonGroup {
                        WeaveSkeletonRow(Modifier.testTag("sk-2-lead"), index = 0, leading = true, twoLine = true)
                        WeaveSkeletonRow(Modifier.testTag("sk-2-plain"), index = 1, leading = false, twoLine = true)
                        WeaveSkeletonRow(Modifier.testTag("sk-1-lead"), index = 2, leading = true, twoLine = false)
                        WeaveSkeletonRow(Modifier.testTag("sk-1-plain"), index = 3, leading = false, twoLine = false)
                    }
                }
            }
        }
        compose.waitForIdle()
        for (scale in listOf(1f, 2f)) {
            fontScale = scale
            compose.waitForIdle()
            for ((loaded, skeleton) in listOf(
                "loaded-2-lead" to "sk-2-lead",
                "loaded-2-plain" to "sk-2-plain",
                "loaded-1-lead" to "sk-1-lead",
                "loaded-1-plain" to "sk-1-plain",
            )) {
                val loadedHeight = compose.onNodeWithTag(loaded, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height
                val skeletonHeight = compose.onNodeWithTag(skeleton, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height
                assertEquals("at ${scale * 100}% text $loaded and $skeleton have the same height", loadedHeight, skeletonHeight, 0.5f)
            }
        }
    }

    /** The row skeleton has exactly the height of the loaded row it stands in for. */
    @Test
    fun rowSkeletonHeightMatchesTheLoadedRow() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.fillMaxWidth()) {
                    WeaveListRow("Plan the week", Modifier.testTag("loaded"), subtitle = "Today", onClick = {})
                    WeaveSkeletonGroup {
                        WeaveSkeletonRow(Modifier.testTag("skeleton"), index = 0)
                    }
                }
            }
        }
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("loaded").getBoundsInRoot().height.value
        val skeleton = compose.onNodeWithTag("skeleton").getBoundsInRoot().height.value
        assertEquals("skeleton row is the loaded row's height", loaded, skeleton, 0.5f)
    }

    /** Every shape in one group shows the highlight at the same screen x. */
    @Test
    fun sharedClockPutsTheHighlightAtTheSameXInEveryShape() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveSkeletonGroup {
                        Column(Modifier.fillMaxWidth()) {
                            WeaveSkeletonRow(Modifier.testTag("sk-row"), index = 0, leading = false)
                            WeaveSkeletonRow(Modifier.testTag("sk-text"), index = 3, leading = false)
                        }
                    }
                }
            }
        }
        fun peakX(tag: String): Float {
            val map = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
            var best = 0f
            for (y in 0 until map.height) for (x in 0 until map.width) best = maxOf(best, map[x, y].luminance())
            var sum = 0f; var count = 0
            for (y in 0 until map.height) for (x in 0 until map.width) {
                if (map[x, y].luminance() >= best - 0.004f) { sum += x; count++ }
            }
            return if (count == 0) -1f else sum / count
        }
        var text = -1f
        var row = -1f
        for (frame in 0 until 80) {
            compose.mainClock.advanceTimeByFrame()
            val p = peakX("sk-text")
            if (p in 150f..210f) {
                text = p
                row = peakX("sk-row")
                break
            }
        }
        assertTrue("a highlight passed through the middle: $text", text in 150f..210f)
        assertEquals("the highlight sits at the same screen x in both: $row vs $text", text, row, 4f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    /** Under reduce motion the shapes stay still, with no sweep and no pulse. */
    @Test
    fun skeletonShapesHoldStillUnderReduceMotion() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSkeletonGroup {
                    Column(Modifier.fillMaxWidth()) {
                        WeaveSkeletonRow(Modifier.testTag("sk-still"), index = 0)
                        WeaveSkeletonText(lines = 2)
                    }
                }
            }
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        fun pixels() = compose.onNodeWithTag("sk-still").captureToImage().toPixelMap().let { m ->
            List(m.height) { y -> List(m.width) { x -> m[x, y] } }
        }
        val first = pixels()
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the skeleton does not move under reduce motion", first, pixels())
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    /** A three-line text skeleton is as tall as the three lines of body text it stands in for. */
    @Test
    fun skeletonTextBlockMatchesBodyTextHeight() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSkeletonGroup {
                Column(Modifier.width(320.dp)) {
                    WeaveSkeletonText(Modifier.testTag("skeleton-text"), lines = 3)
                    WeaveText("First line\nSecond line\nThird line", Modifier.testTag("real-text"), style = Weave.type.body)
                }
            }
        }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("skeleton-text").getBoundsInRoot().height.value
        val text = compose.onNodeWithTag("real-text").getBoundsInRoot().height.value
        assertEquals("the text skeleton keeps the paragraph's height", text, skeleton, 0.5f)
    }

    /** The paragraph skeleton grows with double text exactly as the body lines do. */
    @Test
    fun skeletonTextBlockMatchesBodyTextHeightAtDoubleText() {
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveSkeletonGroup {
                    Column(Modifier.width(320.dp)) {
                        WeaveSkeletonText(Modifier.testTag("skeleton-text"), lines = 3)
                        WeaveText("First line\nSecond line\nThird line", Modifier.testTag("real-text"), style = Weave.type.body)
                    }
                }
            }
        }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("skeleton-text").getBoundsInRoot().height.value
        val text = compose.onNodeWithTag("real-text").getBoundsInRoot().height.value
        assertEquals("the text skeleton grows with double text", text, skeleton, 0.5f)
    }
}
