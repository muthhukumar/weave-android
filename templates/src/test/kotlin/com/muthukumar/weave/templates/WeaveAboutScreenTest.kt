package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The about template: header, version copy target, links, lazy licences, URL failures, motion and accessibility. */
@RunWith(RobolectricTestRunner::class)
class WeaveAboutScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val played = mutableListOf<HapticFeedbackType>()
    private val hapticRecorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }

    @Test
    fun default() = compose.weaveSnapshot("WeaveAboutScreen", weaveVariants(TestThemes.all)) {
        AboutVisual()
    }

    @Test
    fun plain() = compose.weaveSnapshot("WeaveAboutScreen_plain", weaveVariants(TestThemes.all)) {
        WeaveAboutScreen(
            appName = "Seva",
            version = "2.4.0",
            onBack = {},
            links = listOf("Privacy policy" to {}),
            licenses = listOf(WeaveLicense("AndroidX", "Apache 2.0")),
        )
    }

    @Test
    fun adaptive() = compose.weaveSnapshot(
        "WeaveAboutScreen_adaptive",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        AboutVisual()
    }

    @Test
    fun narrow() = compose.weaveSnapshot(
        "WeaveAboutScreen_narrow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
    ) {
        Box(Modifier.width(320.dp).height(608.dp)) {
            WeaveAboutScreen(
                appName = "காவேரி நூலகம் — அனைத்து தமிழ் புத்தகங்களும் ஒரே இடத்தில்",
                version = "2.4.0 (240)",
                onBack = {},
                icon = { WeaveIconTile(Weave.icons.sparkles) },
                links = listOf("வலைத்தளம்" to {}, "दैनिक सहायता" to {}),
                licenses = listOf(WeaveLicense("Kotlin", "Apache 2.0", "https://kotlinlang.org/")),
                onCopyVersion = {},
                footer = "சென்னையில் உருவாக்கப்பட்டது · ₹0",
            )
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveAboutScreen_focus", ABOUT_VERSION_TAG) {
        AboutVisual()
    }

    @Test
    fun versionCopyIsOneTapTargetForTapAndLongPressWithConfirmHaptic() {
        var copies = 0
        var touchMin = 0f
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides hapticRecorder) {
                WeaveTheme(TestThemes.default, reduceMotion = true) {
                    Box(Modifier.fillMaxSize()) {
                        touchMin = Weave.size.touchMin.value
                        WeaveAboutScreen(
                            appName = "Seva",
                            version = "2.4.0 (240)",
                            onBack = {},
                            onCopyVersion = { copies++ },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val target = compose.onNode(hasText("2.4.0 (240)") and hasClickAction())
        target.assertExists()
        val bounds = target.getBoundsInRoot()
        assertTrue("the version target is at least 48 dp tall", bounds.height.value >= touchMin - 0.5f)
        assertTrue("and at least 48 dp wide", bounds.width.value >= touchMin - 0.5f)

        target.performClick()
        compose.waitForIdle()
        assertEquals("a tap copies once", 1, copies)
        assertEquals(1, played.size)
        assertTrue(played.all { it == HapticFeedbackType.Confirm })

        target.performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals("a long press copies once and does not also click", 2, copies)
        assertEquals(2, played.size)
        assertTrue(played.all { it == HapticFeedbackType.Confirm })
        compose.assertWeaveA11y()
    }

    @Test
    fun withoutOnCopyVersionTheVersionIsPlainText() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAboutScreen(appName = "Seva", version = "2.4.0", onBack = {})
        }
        compose.waitForIdle()
        val node = compose.onNodeWithText("2.4.0").fetchSemanticsNode()
        assertNull(node.config.getOrNull(SemanticsActions.OnClick))
        compose.assertWeaveA11y()
    }

    @Test
    fun linksAndDuplicateLicencesRunTheirOwnKeysAndUrlLicencesOpen() {
        val handler = FakeUriHandler()
        var first = 0
        var second = 0
        val links = listOf<Pair<String, () -> Unit>>(
            "Website" to { first++ },
            "Website" to { second++ },
        )
        val licenses = listOf(
            WeaveLicense("Same", "MIT", "https://example.com/mit"),
            WeaveLicense("Same", "Apache 2.0"),
        )
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                WeaveAboutScreen(
                    appName = "Seva",
                    version = "2.4.0",
                    onBack = {},
                    links = links,
                    licenses = licenses,
                )
            }
        }
        compose.waitForIdle()
        assertEquals(2, compose.onAllNodesWithText("Website").fetchSemanticsNodes().size)
        compose.onAllNodesWithText("Website")[0].performClick()
        compose.onAllNodesWithText("Website")[1].performClick()
        compose.waitForIdle()
        assertEquals(1, first)
        assertEquals(1, second)

        val sameNodes = compose.onAllNodesWithText("Same").fetchSemanticsNodes()
        assertEquals(2, sameNodes.size)
        val clickable = sameNodes.filter { it.config.getOrNull(SemanticsActions.OnClick) != null }
        val plain = sameNodes.filter { it.config.getOrNull(SemanticsActions.OnClick) == null }
        assertEquals("one licence with a URL is a button", 1, clickable.size)
        assertEquals("one licence without a URL is not", 1, plain.size)
        compose.onNode(hasText("Same") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(listOf("https://example.com/mit"), handler.opened)
        compose.assertWeaveA11y()
    }

    @Test
    fun aPhoneWithNoBrowserDoesNotCrashAndDoesNothingElse() {
        val handler = FakeUriHandler(throwOnOpen = true)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                WeaveAboutScreen(
                    appName = "Seva",
                    version = "2.4.0",
                    onBack = {},
                    licenses = listOf(WeaveLicense("Kotlin", "Apache 2.0", "https://kotlinlang.org/")),
                )
            }
        }
        compose.waitForIdle()
        compose.onNode(hasText("Kotlin") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(1, handler.attempts)
        compose.onNodeWithText("Kotlin").assertExists()
        compose.onNode(hasText("Kotlin") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(2, handler.attempts)
        compose.assertWeaveA11y()
    }

    @Test
    fun twoHundredLicencesStayLazy() {
        val licenses = (1..200).map { WeaveLicense("Licence $it", "Apache 2.0") }
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAboutScreen(
                appName = "Seva",
                version = "2.4.0",
                onBack = {},
                licenses = licenses,
                footer = "Made in Chennai",
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Licence 1").assertExists()
        compose.onNodeWithText("Licence 200").assertDoesNotExist()
        assertTrue(
            "only the visible licences are composed",
            compose.onAllNodesWithText("Licence ", substring = true).fetchSemanticsNodes().size < 50,
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(201)
        compose.waitForIdle()
        compose.onNodeWithText("Licence 200").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun longAppNameWrapsCentredAndTamilHindiAt200PercentOn320dp() {
        var appNameLayout: TextLayoutResult? = null
        compose.setWeaveContent(reduceMotion = true) {
            val current = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(current.density, 2f)) {
                Box(Modifier.width(320.dp).height(608.dp)) {
                    WeaveAboutScreen(
                        appName = "காவேரி நூலகம் — அனைத்து தமிழ் புத்தகங்களும் ஒரே இடத்தில்",
                        version = "2.4.0 (240)",
                        modifier = Modifier.testTag("screen"),
                        onBack = {},
                        links = listOf("दैनिक सहायता" to {}),
                        licenses = listOf(WeaveLicense("Kotlin", "Apache 2.0")),
                        onCopyVersion = {},
                        footer = "சென்னையில் உருவாக்கப்பட்டது · ₹0",
                    )
                }
            }
        }
        compose.waitForIdle()
        val heading = compose.onNode(
            hasText("காவேரி நூலகம் — அனைத்து தமிழ் புத்தகங்களும் ஒரே இடத்தில்") and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
        ).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        heading.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        appNameLayout = layouts.lastOrNull()
        assertNotNull(appNameLayout)
        assertTrue("the long app name wraps: ${appNameLayout!!.lineCount}", appNameLayout!!.lineCount > 1)
        assertEquals(TextAlign.Center, appNameLayout!!.layoutInput.style.textAlign)
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val bounds = compose.onNode(
            hasText("காவேரி நூலகம் — அனைத்து தமிழ் புத்தகங்களும் ஒரே இடத்தில்") and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
        ).getBoundsInRoot()
        assertEquals("the app name is centred", (screen.left + screen.width / 2).value, (bounds.left + bounds.width / 2).value, 2f)
        compose.onNodeWithText("दैनिक सहायता").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun insetsKeepAboutClearOfBarsCutoutAndKeyboard() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeaveAboutScreen(
                appName = "Seva",
                version = "2.4.0 (240)",
                modifier = Modifier.testTag("screen"),
                onBack = {},
                licenses = (1..30).map { WeaveLicense("Licence $it", "Apache 2.0") },
                onCopyVersion = {},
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
        val firstLicence = compose.onNodeWithText("Licence 1").getBoundsInRoot()
        assertTrue("content clears the cutout: " + firstLicence.left.value, firstLicence.left.value >= 36f - 1f)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(31)
        compose.waitForIdle()
        val last = compose.onNodeWithText("Licence 30").getBoundsInRoot()
        assertTrue(
            "the last licence clears the navigation bar: " + last.bottom.value + " / " + screen.bottom.value,
            last.bottom.value <= screen.bottom.value - 24f + 1.5f,
        )
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(navigationBars, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBars, true)
                .setInsets(ime, Insets.of(0, 0, 0, dpPx(280))).setVisible(ime, true)
                .build(),
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(31)
        compose.waitForIdle()
        val lastAboveIme = compose.onNodeWithText("Licence 30").getBoundsInRoot()
        assertTrue(
            "the last licence scrolls above the keyboard: " + lastAboveIme.bottom.value + " / " + screen.bottom.value,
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
            WeaveAboutScreen(
                appName = "Seva",
                version = "2.4.0 (240)",
                modifier = Modifier.testTag("screen"),
                onBack = {},
                links = listOf("Website" to {}),
                licenses = listOf(WeaveLicense("Kotlin", "Apache 2.0", "https://kotlinlang.org/")),
                onCopyVersion = {},
            )
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot
        val row = compose.onNode(hasText("Kotlin") and hasClickAction()).fetchSemanticsNode().boundsInRoot
        val screenWidthDp = screen.width / density
        val rowWidthDp = row.width / density
        assertTrue("the window is wide: $screenWidthDp dp", screenWidthDp > 1000f)
        assertTrue("the row stays inside the reading width: $rowWidthDp vs $maxContent", rowWidthDp <= maxContent + 1f)
        assertEquals("the row is centred in the window", screen.center.x, row.center.x, 3f)
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftMirrorsTheTopBarAndKeepsContentInPlace() {
        var rtl by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeaveAboutScreen(
                    appName = "Seva",
                    version = "2.4.0 (240)",
                    modifier = Modifier.testTag("screen"),
                    onBack = {},
                    links = listOf("Website" to {}),
                    onCopyVersion = {},
                )
            }
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val backLtr = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("Back starts at the left", backLtr.left < screen.left + screen.width / 2)
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val backRtl = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("Back starts at the right in RTL", backRtl.left > screen.left + screen.width / 2)
        compose.assertWeaveA11y()
    }

    @Test
    fun optionalIconAndFooterArriveAndLeaveWithMotion() {
        var hasIcon by mutableStateOf(false)
        var footer by mutableStateOf<String?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveAboutScreen(
                appName = "Seva",
                version = "2.4.0 (240)",
                onBack = {},
                icon = if (hasIcon) {
                    { Box(Modifier.size(56.dp)) }
                } else {
                    null
                },
                footer = footer,
                onCopyVersion = {},
            )
        }
        compose.weaveFrames(2) { }
        val start = compose.onNodeWithText("Seva").getBoundsInRoot().top.value
        compose.runOnIdle { hasIcon = true }
        val opening = compose.weaveFrames(40) { onNodeWithText("Seva").getBoundsInRoot().top.value }
        assertTrue("the icon pushes the name down over more than four frames: $opening", opening.distinct().size > 4)
        assertTrue("and it settles lower", opening.last() > start)
        compose.runOnIdle { hasIcon = false }
        val closing = compose.weaveFrames(40) { onNodeWithText("Seva").getBoundsInRoot().top.value }
        assertTrue("the icon collapsing moves the name back over more than four frames: $closing", closing.distinct().size > 4)
        assertEquals(start, closing.last(), 1f)

        compose.runOnIdle { footer = "Made in Chennai" }
        compose.weaveFrames(40) { onAllNodesWithText("Made in Chennai").fetchSemanticsNodes().size }
        compose.onNodeWithText("Made in Chennai").assertExists()
        compose.runOnIdle { footer = null }
        compose.weaveFrames(40) { onAllNodesWithText("Made in Chennai").fetchSemanticsNodes().size }
        compose.onNodeWithText("Made in Chennai").assertDoesNotExist()
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun reduceMotionOpensTheOptionalIconAtOnce() {
        var hasIcon by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveAboutScreen(
                appName = "Seva",
                version = "2.4.0 (240)",
                onBack = {},
                icon = if (hasIcon) {
                    { Box(Modifier.size(56.dp)) }
                } else {
                    null
                },
                onCopyVersion = {},
            )
        }
        compose.weaveFrames(2) { }
        val start = compose.onNodeWithText("Seva").getBoundsInRoot().top.value
        compose.runOnIdle { hasIcon = true }
        compose.weaveFrames(2) { }
        val after = compose.onNodeWithText("Seva").getBoundsInRoot().top.value
        assertTrue("the icon is open at once", after > start)
        val tops = compose.weaveFrames(10) { onNodeWithText("Seva").getBoundsInRoot().top.value }
        assertEquals("no sliding frames under reduce motion", 1, tops.distinct().size)
        compose.mainClock.autoAdvance = true
    }

    @Composable
    private fun AboutVisual() {
        WeaveAboutScreen(
            appName = "Seva",
            version = "2.4.0 (240)",
            onBack = {},
            icon = { WeaveIconTile(Weave.icons.sparkles) },
            links = listOf("Website" to {}, "Privacy policy" to {}),
            licenses = listOf(
                WeaveLicense("Kotlin", "Apache 2.0", "https://kotlinlang.org/"),
                WeaveLicense("AndroidX", "Apache 2.0"),
            ),
            onCopyVersion = {},
            footer = "Made in Chennai, India",
        )
    }

    private class FakeUriHandler(private val throwOnOpen: Boolean = false) : UriHandler {
        val opened = mutableListOf<String>()
        var attempts = 0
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
