package com.muthukumar.weave.templates

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.style.TextAlign
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.WeaveVariant
import com.muthukumar.weave.testing.WeaveVariantContent
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.weaveHeading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** WeaveLaunchScreen: brand hand-off, latching, saved state, touches, accessibility and motion. */
@RunWith(RobolectricTestRunner::class)
class WeaveLaunchScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    // region snapshots

    @Test
    fun default() = compose.weaveSnapshot("WeaveLaunchScreen", weaveVariants(TestThemes.all)) {
        LaunchVisual(ready = false)
    }

    @Test
    fun contentSnapshot() = compose.captureLaunch("content_", weaveVariants(TestThemes.all)) {
        LaunchVisual(ready = true)
    }

    @Config(qualifiers = "w891dp-h411dp-mdpi")
    @Test
    fun adaptiveLandscape() = compose.captureLaunch(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.PhoneLandscape)),
    ) {
        LaunchVisual(ready = false)
    }

    @Config(qualifiers = "w673dp-h841dp-mdpi")
    @Test
    fun adaptiveFoldable() = compose.captureLaunch(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Foldable)),
    ) {
        LaunchVisual(ready = false)
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun adaptiveTablet() = compose.captureLaunch(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)),
    ) {
        LaunchVisual(ready = false)
    }

    @Config(qualifiers = "w320dp-h608dp-mdpi")
    @Test
    fun narrow() = compose.captureLaunch(
        "narrow_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
    ) {
        LaunchVisual(ready = true)
    }

    // endregion

    // region brand, content and latching

    @Test
    fun readyFalseShowsTheBrandCentredAndDoesNotComposeContent() {
        var brandComposed = 0
        var contentComposed = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveLaunchScreen(
                ready = false,
                modifier = Modifier.testTag("launch-screen"),
                brand = {
                    brandComposed++
                    WeaveText("Seva", style = Weave.type.display)
                },
                content = {
                    contentComposed++
                    WeaveText("Home")
                },
            )
        }
        compose.waitForIdle()
        assertTrue("the brand is composed", brandComposed >= 1)
        assertEquals("content is never composed before ready", 0, contentComposed)
        compose.onNodeWithText("Seva").assertExists()
        compose.onNodeWithText("Home").assertDoesNotExist()
        val screen = compose.onNodeWithTag("launch-screen").fetchSemanticsNode().boundsInRoot
        val brand = compose.onNodeWithText("Seva").fetchSemanticsNode().boundsInRoot
        assertEquals("the brand is centred horizontally", screen.center.x, brand.center.x, 2f)
        assertEquals("the brand is centred vertically", screen.center.y, brand.center.y, 2f)
        compose.assertWeaveA11y()
    }

    @Test
    fun readyTrueOnTheFirstFrameShowsContentAtOnceWithoutBrandOrAnimation() {
        compose.mainClock.autoAdvance = false
        var brandComposed = 0
        var contentComposed = 0
        compose.setWeaveContent(reduceMotion = false) {
            WeaveLaunchScreen(
                ready = true,
                brand = {
                    brandComposed++
                    WeaveText("Seva")
                },
                content = {
                    contentComposed++
                    WeaveText("Good morning, Ananya", Modifier.testTag("home-text"))
                },
            )
        }
        val visible = compose.weaveFrames(10) { compose.visibleTextCount("Good morning, Ananya") }
        val brandSeen = compose.weaveFrames(10) { compose.visibleTextCount("Seva") }
        val tops = compose.weaveFrames(10) { compose.onNodeWithTag("home-text").fetchSemanticsNode().boundsInRoot.top }
        assertEquals("content is shown on the first frame", listOf(1), visible.take(1))
        assertEquals("content stays shown", listOf(1), visible.distinct())
        assertEquals("the brand is never shown", listOf(0), brandSeen.distinct())
        assertEquals("the brand is never composed", 0, brandComposed)
        assertTrue("content is composed", contentComposed >= 1)
        assertEquals("nothing moves on the first frame", 1, tops.distinct().size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Good morning, Ananya").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun readyTransitionCrossDissolvesWithoutCuttingTheBrand() {
        compose.mainClock.autoAdvance = false
        var ready by mutableStateOf(false)
        var contentComposed = 0
        compose.setWeaveContent(reduceMotion = false) {
            WeaveLaunchScreen(
                ready = ready,
                brand = { WeaveText("Seva") },
                content = {
                    contentComposed++
                    WeaveText("Good morning, Ananya")
                },
            )
        }
        compose.weaveFrames(5) { }
        assertEquals("nothing in content is composed before ready", 0, contentComposed)
        compose.runOnIdle { ready = true }
        val brandFrames = compose.weaveFrames(40) { compose.visibleTextCount("Seva") + compose.hiddenTextCount("Seva") }
        val contentFrames = compose.weaveFrames(40) { compose.visibleTextCount("Good morning, Ananya") }
        assertTrue("the brand is not cut on a single frame: $brandFrames", brandFrames.take(5).any { it > 0 })
        assertEquals("the brand leaves by the end", 0, brandFrames.last())
        assertTrue("the content arrives quickly: $contentFrames", contentFrames.last() == 1)
        assertTrue("content is composed once ready", contentComposed >= 1)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Good morning, Ananya").assertExists()
        compose.onNodeWithText("Seva").assertDoesNotExist()
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionStillFadesTheHandOffWithoutMovingContent() {
        compose.mainClock.autoAdvance = false
        var ready by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveLaunchScreen(
                ready = ready,
                brand = { WeaveText("Seva") },
                content = { WeaveText("Good morning, Ananya", Modifier.testTag("home-text")) },
            )
        }
        compose.weaveFrames(5) { }
        compose.runOnIdle { ready = true }
        val brandFrames = compose.weaveFrames(30) { compose.visibleTextCount("Seva") + compose.hiddenTextCount("Seva") }
        assertTrue("reduce motion still uses a short fade, not a cut: $brandFrames", brandFrames.first() > 0)
        assertEquals("the brand leaves", 0, brandFrames.last())
        val tops = compose.weaveFrames(10) { compose.onNodeWithTag("home-text").fetchSemanticsNode().boundsInRoot.top }
        assertEquals("content does not move", 1, tops.distinct().size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Good morning, Ananya").assertExists()
        compose.onNodeWithText("Seva").assertDoesNotExist()
        compose.assertWeaveA11y()
    }

    // endregion

    // region touches, accessibility and state

    @Test
    fun leavingBrandIsHiddenFromTalkBackAndTakesNoTouches() {
        compose.mainClock.autoAdvance = false
        var ready by mutableStateOf(false)
        var brandClicks = 0
        var contentClicks = 0
        compose.setWeaveContent(reduceMotion = false) {
            WeaveLaunchScreen(
                ready = ready,
                brand = {
                    WeaveButton("Brand action", { brandClicks++ }, Modifier.testTag("brand-action"))
                },
                content = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            WeaveText("Home")
                            Spacer(Modifier.height(Weave.space.space4))
                            WeaveButton("Home action", { contentClicks++ }, Modifier.testTag("home-action"))
                        }
                    }
                },
            )
        }
        compose.weaveFrames(5) { }
        val brandCentre = compose.onNodeWithTag("brand-action").fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { click(Offset(brandCentre.x, brandCentre.y)) }
        compose.weaveFrames(2) { }
        assertEquals("the brand button works while waiting", 1, brandClicks)

        compose.runOnIdle { ready = true }
        compose.weaveFrames(2) { }
        assertEquals("content is shown", 1, compose.visibleTextCount("Home"))
        val brandNode = compose.onAllNodesWithTag("brand-action")
        assertTrue(
            "the leaving brand is hidden from TalkBack",
            brandNode.hiddenInCompose() || brandNode.fetchSemanticsNodes().all { it.hiddenFromA11y() },
        )
        val offered = compose.weaveProbe().lines().filter { "Brand action" in it && "NOT OFFERED" !in it && "Android:" in it }
        assertTrue("Android is not offered the leaving brand: $offered", offered.isEmpty())
        compose.onRoot().performTouchInput { click(Offset(brandCentre.x, brandCentre.y)) }
        compose.weaveFrames(2) { }
        assertEquals("the leaving brand takes no touches", 1, brandClicks)

        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithTag("brand-action").assertDoesNotExist()
        compose.onNodeWithTag("home-action").performClick()
        compose.waitForIdle()
        assertEquals("the content action works once ready", 1, contentClicks)
        compose.assertWeaveA11y()
    }

    @Test
    fun contentStaysWhenReadyTurnsFalseAndSurvivesTwoSavedStateRestores() {
        val restoration = StateRestorationTester(compose)
        var ready by mutableStateOf(false)
        var brandComposed = 0
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveLaunchScreen(
                    ready = ready,
                    brand = {
                        brandComposed++
                        WeaveText("Seva")
                    },
                    content = { LaunchSavedContent() },
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Seva").assertExists()
        compose.runOnIdle { ready = true }
        compose.waitForIdle()
        compose.onNodeWithText("Seva").assertDoesNotExist()
        compose.onNodeWithTag("add-tap").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("add-tap").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Home taps 2").assertExists()
        val brandBefore = brandComposed

        // ready turning false again must not bring the brand back or lose the content's state.
        compose.runOnIdle { ready = false }
        compose.waitForIdle()
        compose.onNodeWithText("Home taps 2").assertExists()
        compose.onNodeWithText("Seva").assertDoesNotExist()
        assertEquals("brand is not composed again", brandBefore, brandComposed)

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Home taps 2").assertExists()
        compose.onNodeWithText("Seva").assertDoesNotExist()

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Home taps 2").assertExists()
        compose.onNodeWithText("Seva").assertDoesNotExist()
        compose.onNodeWithTag("add-tap").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Home taps 3").assertExists()
        compose.assertWeaveA11y()
    }

    // endregion

    @Composable
    private fun LaunchVisual(ready: Boolean) {
        WeaveLaunchScreen(
            ready = ready,
            brand = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
                ) {
                    WeaveSurface(
                        Modifier.width(Weave.size.avatarXl).height(Weave.size.avatarXl),
                        shape = Weave.shapes.control,
                        ground = Weave.colors.accentSubtle,
                        contentAlignment = Alignment.Center,
                    ) {
                        WeaveIcon(
                            Weave.icons.wallet,
                            contentDescription = null,
                            tint = Weave.colors.accent,
                            size = Weave.size.iconXl,
                        )
                    }
                    WeaveText("Seva", style = Weave.type.display)
                }
            },
            content = {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = Weave.space.screenGutter),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WeaveText(
                        "Good morning, Ananya",
                        Modifier.weaveHeading(),
                        style = Weave.type.headline,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Weave.space.space2))
                    WeaveText(
                        "₹18,500 left to spend this month.",
                        style = Weave.type.body,
                        color = Weave.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            },
        )
    }

    @Composable
    private fun LaunchSavedContent() {
        var taps by rememberSaveable { mutableIntStateOf(0) }
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WeaveText("Home taps $taps")
            WeaveButton("Add tap", { taps++ }, Modifier.testTag("add-tap"))
        }
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.hiddenInCompose(): Boolean =
    fetchSemanticsNodes().all { it.hiddenFromA11y() }

private fun SemanticsNode.hiddenFromA11y(): Boolean {
    var node: SemanticsNode? = this
    while (node != null) {
        if (!node.layoutInfo.isPlaced) return true
        if (node.boundsInRoot.isEmpty) return true
        val config = node.config
        if (config.getOrNull(SemanticsProperties.HideFromAccessibility) != null ||
            config.getOrNull(SemanticsProperties.InvisibleToUser) != null
        ) return true
        node = node.parent
    }
    return false
}

private fun ComposeContentTestRule.visibleTextCount(text: String): Int =
    onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().count { !it.hiddenFromA11y() }

private fun ComposeContentTestRule.hiddenTextCount(text: String): Int =
    onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().count { it.hiddenFromA11y() }

private fun ComposeContentTestRule.captureLaunch(
    prefix: String,
    variants: List<WeaveVariant>,
    content: @Composable () -> Unit,
) {
    var current by mutableStateOf(variants.first())
    setContent {
        WeaveVariantContent(current) {
            key(current) { content() }
        }
    }
    for (variant in variants) {
        current = variant
        waitForIdle()
        onNodeWithTag("weave-snapshot").captureRoboImage(
            "src/test/snapshots/WeaveLaunchScreen/$prefix${variant.id}.png",
            roborazziOptions = WeaveRoborazziOptions,
        )
    }
}
