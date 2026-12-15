package com.muthukumar.weave.components

import android.graphics.Bitmap
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.weaveTrackColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.roundToInt

/** WeavePasswordStrength: four bars and a word, hints that open and close, semantics and the estimate rules. */
@RunWith(RobolectricTestRunner::class)
class WeavePasswordStrengthTest {
    @get:Rule val compose = createComposeRule()

    private val sampleHints = listOf("Use 8 or more characters", "Add a number")

    // region snapshots

    @Test
    fun none() = compose.weaveSnapshot("WeavePasswordStrength", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.None)
    }

    @Test
    fun weak() = compose.weaveSnapshot("WeavePasswordStrength_weak", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.Weak)
    }

    @Test
    fun fair() = compose.weaveSnapshot("WeavePasswordStrength_fair", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.Fair)
    }

    @Test
    fun good() = compose.weaveSnapshot("WeavePasswordStrength_good", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.Good)
    }

    @Test
    fun strong() = compose.weaveSnapshot("WeavePasswordStrength_strong", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.Strong)
    }

    @Test
    fun noneWithHints() = compose.weaveSnapshot("WeavePasswordStrength_none_hints", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.None, hints = sampleHints)
    }

    @Test
    fun weakWithHints() = compose.weaveSnapshot("WeavePasswordStrength_weak_hints", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.Weak, hints = sampleHints)
    }

    @Test
    fun fairWithHints() = compose.weaveSnapshot("WeavePasswordStrength_fair_hints", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.Fair, hints = sampleHints)
    }

    @Test
    fun goodWithHints() = compose.weaveSnapshot("WeavePasswordStrength_good_hints", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.Good, hints = sampleHints)
    }

    @Test
    fun strongWithHints() = compose.weaveSnapshot("WeavePasswordStrength_strong_hints", weaveVariants(TestThemes.all)) {
        WeavePasswordStrength(WeaveStrength.Strong, hints = sampleHints)
    }
    // endregion

    // region meter layout and colour

    @Test
    fun oneNodeSaysTheStrengthPolitelyAndHintsStayReachableAsTexts() {
        var hints by mutableStateOf(sampleHints)
        var strength by mutableStateOf(WeaveStrength.Fair)
        compose.setWeaveContent(reduceMotion = true) {
            WeavePasswordStrength(strength, hints = hints)
        }
        val meter = compose.onNodeWithContentDescription("Password strength: Fair")
        meter.assertIsDisplayed()
        assertEquals(LiveRegionMode.Polite, meter.fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion))
        // The label is part of the one node, not a second text node beside it.
        assertTrue(
            "the word Fair is not repeated as its own node",
            compose.onAllNodesWithText("Fair", useUnmergedTree = false).fetchSemanticsNodes().isEmpty(),
        )
        // Hints are plain text nodes.
        compose.onNodeWithText("Use 8 or more characters", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Add a number", useUnmergedTree = true).assertExists()
        // A hint change at the same level leaves the announced description unchanged.
        hints = listOf("Add a number", "Add a symbol")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Password strength: Fair").fetchSemanticsNode()
        assertEquals(
            "still one polite live region",
            1,
            compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).fetchSemanticsNodes().size,
        )
        // Only a level change changes what the node says.
        strength = WeaveStrength.Good
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Password strength: Good").fetchSemanticsNode()
        assertTrue(compose.onAllNodesWithText("Fair", useUnmergedTree = false).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theBulletIsNotRead() {
        compose.setWeaveContent(reduceMotion = true) {
            WeavePasswordStrength(WeaveStrength.Fair, hints = listOf("Add a number"))
        }
        val probe = compose.weaveProbe()
        val bullet = probe.lines().first { "\"•\"" in it }
        assertTrue("the bullet is hidden from accessibility:\n$probe", "NOT OFFERED" in bullet)
        val hint = probe.lines().first { "\"Add a number\"" in it }
        assertFalse("the hint text itself is offered:\n$probe", "NOT OFFERED" in hint)
    }

    @Test
    fun changingTheLevelMovesNothingAndTheLabelLineKeepsItsHeightAtNone() {
        var strength by mutableStateOf(WeaveStrength.None)
        compose.setWeaveContent(reduceMotion = true) {
            WeavePasswordStrength(strength)
        }
        fun label(): SemanticsNode = compose.onNodeWithTag(WEAVE_STRENGTH_LABEL_TAG, useUnmergedTree = true).fetchSemanticsNode()
        fun bars(): List<SemanticsNode> = (0 until 4).map {
            compose.onNodeWithTag(WEAVE_STRENGTH_BAR_TAG + it, useUnmergedTree = true).fetchSemanticsNode()
        }
        val noneLabel = label().boundsInRoot
        val noneBars = bars().map { it.boundsInRoot }
        assertTrue("the label line is tall at None: $noneLabel", noneLabel.height > 0f)
        for (level in listOf(WeaveStrength.Weak, WeaveStrength.Fair, WeaveStrength.Good, WeaveStrength.Strong, WeaveStrength.None)) {
            strength = level
            compose.waitForIdle()
            val label = label().boundsInRoot
            assertEquals("label top at $level", noneLabel.top, label.top, 0.5f)
            assertEquals("label height at $level", noneLabel.height, label.height, 0.5f)
            assertEquals("label bottom at $level", noneLabel.bottom, label.bottom, 0.5f)
            bars().map { it.boundsInRoot }.forEachIndexed { index, rect ->
                assertEquals("bar $index left at $level", noneBars[index].left, rect.left, 0.5f)
                assertEquals("bar $index right at $level", noneBars[index].right, rect.right, 0.5f)
                assertEquals("bar $index top at $level", noneBars[index].top, rect.top, 0.5f)
                assertEquals("bar $index bottom at $level", noneBars[index].bottom, rect.bottom, 0.5f)
            }
        }
    }

    @Test
    fun eachLevelFillsItsBarsInTheMatchingToneColour() {
        var track = Color.Unspecified
        var danger = Color.Unspecified
        var warning = Color.Unspecified
        var success = Color.Unspecified
        var strength by mutableStateOf(WeaveStrength.None)
        compose.setWeaveContent(reduceMotion = true) {
            track = weaveTrackColor()
            danger = Weave.colors.danger
            warning = Weave.colors.warning
            success = Weave.colors.success
            WeavePasswordStrength(strength)
        }
        fun barColors(): List<Int> {
            compose.waitForIdle()
            val meterNode = compose.onNodeWithTag(WEAVE_STRENGTH_METER_TAG, useUnmergedTree = true).fetchSemanticsNode()
            val bitmap = compose.onNodeWithTag(WEAVE_STRENGTH_METER_TAG, useUnmergedTree = true).captureToImage().asAndroidBitmap()
            return (0 until 4).map { index ->
                val bar = compose.onNodeWithTag(WEAVE_STRENGTH_BAR_TAG + index, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                pixelAt(bitmap, bar.center.x - meterNode.boundsInRoot.left, bar.center.y - meterNode.boundsInRoot.top)
            }
        }
        assertEquals(List(4) { track.toArgb() }, barColors())
        strength = WeaveStrength.Weak
        assertEquals(listOf(danger, track, track, track).map { it.toArgb() }, barColors())
        strength = WeaveStrength.Fair
        assertEquals(listOf(warning, warning, track, track).map { it.toArgb() }, barColors())
        strength = WeaveStrength.Good
        assertEquals(listOf(success, success, success, track).map { it.toArgb() }, barColors())
        strength = WeaveStrength.Strong
        assertEquals(List(4) { success.toArgb() }, barColors())
    }

    @Test
    fun aBarChangesColourWithMotion() {
        var strength by mutableStateOf(WeaveStrength.Weak)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeavePasswordStrength(strength)
        }
        compose.mainClock.advanceTimeByFrame()
        fun firstBarPixel(): Int {
            val meterNode = compose.onNodeWithTag(WEAVE_STRENGTH_METER_TAG, useUnmergedTree = true).fetchSemanticsNode()
            val bitmap = compose.onNodeWithTag(WEAVE_STRENGTH_METER_TAG, useUnmergedTree = true).captureToImage().asAndroidBitmap()
            val bar = compose.onNodeWithTag(WEAVE_STRENGTH_BAR_TAG + 0, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            return pixelAt(bitmap, bar.center.x - meterNode.boundsInRoot.left, bar.center.y - meterNode.boundsInRoot.top)
        }
        compose.runOnIdle { strength = WeaveStrength.Strong }
        val seen = compose.weaveFrames(60) { firstBarPixel() }.distinct()
        assertTrue("the bar colour passes through more than four values: " + seen.size, seen.size > 4)
    }
    // endregion

    // region hints

    @Test
    fun aHintThatAppearsLaterOpensWithMotionAndOneThatLeavesKeepsItsWordsWhileClosing() {
        var hints by mutableStateOf(emptyList<String>())
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Box(Modifier.testTag("host")) {
                WeavePasswordStrength(WeaveStrength.Weak, hints = hints)
            }
        }
        compose.mainClock.advanceTimeByFrame()
        fun height(): Float = compose.onNodeWithTag("host").fetchSemanticsNode().boundsInRoot.height
        assertTrue(height() > 0f)
        compose.runOnIdle { hints = listOf("Add a number") }
        val opening = compose.weaveFrames(60) { height() }
        assertTrue("the hint opens through more than four heights: $opening", opening.distinct().size > 4)
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Add a number", useUnmergedTree = true).assertExists()
        val full = height()

        compose.runOnIdle { hints = emptyList() }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        // Still there with its words while closing, but no longer offered to TalkBack.
        compose.onNodeWithText("Add a number", useUnmergedTree = true).assertExists()
        val closingProbe = compose.weaveProbe()
        val leavingLine = closingProbe.lines().first { "\"Add a number\"" in it }
        assertTrue("the leaving hint is hidden from TalkBack:\n$closingProbe", "NOT OFFERED" in leavingLine)
        val closing = compose.weaveFrames(60) { height() }
        assertTrue("the hint closes through more than four heights: $closing", closing.distinct().size > 4)
        assertTrue("it shrinks towards zero: $closing", closing.last() < full)
        compose.mainClock.advanceTimeBy(2_000)
        compose.onAllNodesWithText("Add a number", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun hintsAreKeyedByTheirTextSoRemovingOneKeepsTheOthers() {
        var hints by mutableStateOf(listOf("Add a number", "Add a symbol"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeavePasswordStrength(WeaveStrength.Weak, hints = hints)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { hints = listOf("Add a symbol") }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        // The hint that is going keeps its words; the one that stays is still there.
        compose.onNodeWithText("Add a number", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Add a symbol", useUnmergedTree = true).assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onAllNodesWithText("Add a number", useUnmergedTree = true).assertCountEquals(0)
        compose.onNodeWithText("Add a symbol", useUnmergedTree = true).assertExists()
    }

    @Test
    fun hintsReachTheirFullSizeAtOnceUnderReduceMotion() {
        var hints by mutableStateOf(emptyList<String>())
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.testTag("host")) {
                WeavePasswordStrength(WeaveStrength.Weak, hints = hints)
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { hints = listOf("Add a number") }
        val heights = compose.weaveFrames(20) {
            compose.onNodeWithTag("host").fetchSemanticsNode().boundsInRoot.height
        }
        val full = heights.max()
        assertTrue("it reaches its full height at once: $heights", heights.indexOf(full) <= 2)
    }

    @Test
    fun hintsWrapUnderTheirOwnWordsRightToLeftAtDoubleTextInTamilAndHindi() {
        val tamil = "எட்டு எழுத்துகள் அல்லது அதற்கு மேல் பயன்படுத்தவும்"
        val hindi = "कम से कम आठ अक्षर इस्तेमाल करें और एक अंक जोड़ें"
        compose.setContent {
            val density = LocalDensity.current
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, 2f),
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    Box(Modifier.width(Weave.space.space18 * 4)) {
                        WeavePasswordStrength(WeaveStrength.Fair, hints = listOf(tamil, hindi))
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        for (hint in listOf(tamil, hindi)) {
            val node = compose.onNodeWithText(hint, useUnmergedTree = true).fetchSemanticsNode()
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            val layout = layouts.first()
            assertTrue("$hint wraps to more than one line: $layout", layout.lineCount > 1)
            assertFalse("$hint is not cut: $layout", layout.didOverflowHeight || layout.isLineEllipsized(layout.lineCount - 1))
            assertEquals("the wrapped lines start under the hint's own first word", 0f, layout.getLineLeft(1), 0.5f)
        }
        val bullet = compose.onAllNodesWithText("•", useUnmergedTree = true)[0].fetchSemanticsNode().boundsInRoot
        val hint = compose.onNodeWithText(tamil, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("right to left the bullet sits after the hint text: bullet=$bullet hint=$hint", bullet.left >= hint.right - 1f)
    }

    @Test
    fun theAccessibilityServiceHearsTheStrengthOnceAndTheHintsAsTexts() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeavePasswordStrength(WeaveStrength.Fair, hints = listOf("Add a number"))
        }
        fun infoFor(node: SemanticsNode): AccessibilityNodeInfo? {
            var info: AccessibilityNodeInfo? = null
            compose.runOnIdle {
                val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
                info = provider.createAccessibilityNodeInfo(node.id)
            }
            return info
        }
        val meterNode = compose.onNodeWithContentDescription("Password strength: Fair").fetchSemanticsNode()
        val meter = requireNotNull(infoFor(meterNode)) { "meter not in the platform tree" }
        assertEquals("Password strength: Fair", meter.contentDescription?.toString())
        assertNull("the label is not repeated as a text", meter.text)
        val hintNode = compose.onNodeWithText("Add a number", useUnmergedTree = true).fetchSemanticsNode()
        val hint = requireNotNull(infoFor(hintNode)) { "hint not in the platform tree" }
        assertEquals("Add a number", hint.text?.toString())
        assertTrue("the hint is visible to TalkBack", hint.isVisibleToUser)
        val bulletNode = compose.onAllNodesWithText("•", useUnmergedTree = true)[0].fetchSemanticsNode()
        val bullet = infoFor(bulletNode)
        assertTrue("the bullet is not offered", bullet == null || !bullet.isVisibleToUser)
    }

    @Test
    fun answersForItsIntrinsicHeightInARow() {
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                Column(Modifier.width(Weave.space.space18 * 5)) {
                    WeavePasswordStrength(
                        WeaveStrength.Fair,
                        Modifier.testTag("plain"),
                        hints = sampleHints,
                    )
                    Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                        WeavePasswordStrength(WeaveStrength.Fair, hints = sampleHints)
                    }
                }
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        assertTrue("plain height $plain", plain > 0)
        assertEquals(plain, compose.onNodeWithTag("row").fetchSemanticsNode().size.height)
    }

    @Test
    fun allStatesPassTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            WeavePasswordStrength(WeaveStrength.Strong, hints = sampleHints)
        }
        compose.assertWeaveA11y()
    }
    // endregion

    // region estimate

    @Test
    fun emptyOrOnlySpacesIsNone() {
        for (blank in listOf("", " ", "        ", "\t\t", "\n  \n")) {
            assertEquals("blank text", WeaveStrength.None, weaveEstimateStrength(blank))
        }
    }

    @Test
    fun commonPasswordsStayWeakWithCaseAndTrailingOneOneTwoThreeOrBang() {
        val cases = listOf(
            "password", "Password", "PASSWORD", "Password1", "Password123", "Password1!",
            "qwerty", "Qwerty123", "QWERTY!", "Qwerty123!",
            "india123", "India123!", "krishna", "KRISHNA1!", "jaihind", "JaiHind123!",
            "letmein", "Welcome1!", "password1!", "admin123", "passwor", "qwe",
        )
        for (case in cases) {
            assertEquals(case, WeaveStrength.Weak, weaveEstimateStrength(case))
        }
    }

    @Test
    fun repeatsAndRunsAreWeak() {
        for (value in listOf(
            "aaaaaaaaaaaa", "abababab", "abcabcabc", "111111", "------", "12345678", "87654321",
            "abcdefgh", "hgfedcba", "0123456789", "qwertyuiop",
        )) {
            assertEquals(value, WeaveStrength.Weak, weaveEstimateStrength(value))
        }
        assertEquals(WeaveStrength.Weak, weaveEstimateStrength("987654321"))
    }

    @Test
    fun fourOrdinaryWordsAreStrongWithoutDigitsOrSigns() {
        for (phrase in listOf(
            "correct horse battery staple",
            "river stone bright morning",
            "this is a simple test",
            "நான் விரும்பும் சிறந்த கடவுச்சொல்",
            "मेरा पासवर्ड बहुत मजबूत है",
        )) {
            assertEquals(phrase, WeaveStrength.Strong, weaveEstimateStrength(phrase))
        }
        assertEquals("three words are not the phrase rule", WeaveStrength.Fair, weaveEstimateStrength("cat dog pig"))
    }

    @Test
    fun lettersOutsideLatinCountAsLettersNotSignsAndLengthCountsCodePoints() {
        val tamil = "கடவுச்சொல்"
        val latin = "xzqkvbwfmp"
        assertEquals(WeaveStrength.Fair, weaveEstimateStrength(tamil))
        assertEquals("Tamil letters score like ten Latin letters, not as mixed classes", weaveEstimateStrength(latin), weaveEstimateStrength(tamil))
        // Ten supplementary-plane letters are ten code points, twenty UTF-16 chars: still Fair, not Strong.
        val deseret = buildString {
            for (i in 0 until 10) appendCodePoint(0x10400 + i * 3)
        }
        assertEquals(10, deseret.codePointCount(0, deseret.length))
        assertEquals(20, deseret.length)
        assertEquals(WeaveStrength.Fair, weaveEstimateStrength(deseret))
    }

    @Test
    fun appendingALetterNeverMakesAPasswordWeaker() {
        val bases = listOf(
            "Mango",
            "Saffron7",
            "PurpleElephantTrombone",
            "கடவுச்சொல்",
            "मेरा पासवर्ड",
            "passwor",
            "abc",
            "qwerty123",
            "river stone bright morning",
            "Tr0ub4dor&3",
        )
        val tails = listOf("a", "Z", "7", "x", "க", "ह", "b", "Q")
        for (base in bases) {
            for (end in 0..base.length) {
                val prefix = base.substring(0, end)
                val before = weaveEstimateStrength(prefix)
                for (tail in tails) {
                    val after = weaveEstimateStrength(prefix + tail)
                    assertTrue(
                        "'" + prefix + "' + '" + tail + "' is not weaker: " + before + " -> " + after,
                        after.ordinal >= before.ordinal,
                    )
                }
            }
        }
    }

    @Test
    fun oddUnicodeInputsNeverThrowAndAlwaysGetALevel() {
        val inputs = listOf(
            "\uD800",
            "abc\uD800def",
            "😀😀😀",
            "\u0000\u0000\u0000",
            "\u0301\u0301\u0301\u0301",
            "\t\r\n",
            "\u200B\u200B",
            "a".repeat(10_001),
            "!".repeat(10_001),
            "1".repeat(10_001),
            "password" + "!".repeat(10_000),
        )
        for (input in inputs) {
            val result = weaveEstimateStrength(input)
            assertTrue("a level for input of length " + input.length, result in WeaveStrength.entries)
        }
        assertEquals(WeaveStrength.Weak, weaveEstimateStrength("password" + "!".repeat(10_000)))
    }

    @Test
    fun commonListIsShortOrdinaryAndIncludesIndianPasswords() {
        assertTrue("at most 200 entries: " + WEAVE_COMMON_PASSWORDS.size, WEAVE_COMMON_PASSWORDS.size <= 200)
        assertTrue(WEAVE_COMMON_PASSWORDS.containsAll(listOf("india123", "krishna", "jaihind")))
        for (entry in WEAVE_COMMON_PASSWORDS) {
            assertTrue("lowercase and non-blank: '" + entry + "'", entry.isNotBlank() && entry == entry.lowercase())
        }
        assertEquals("no duplicates", WEAVE_COMMON_PASSWORDS.size, WEAVE_COMMON_PASSWORDS.toSet().size)
    }

    @Test
    fun estimatingLongInputsIsLinearAndFastForEveryStartingCharacter() {
        val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        fun randomLetters(length: Int, seed: Int): String {
            var state = seed
            return buildString(length) {
                repeat(length) {
                    state = state * 1_664_525 + 1_013_904_223
                    append(alphabet[((state ushr 16) and 0x7fff) % alphabet.length])
                }
            }
        }
        // Warm up the common-list set and JIT.
        weaveEstimateStrength("warmup")
        val tenThousand = randomLetters(10_000, 11)
        var started = System.nanoTime()
        val short = weaveEstimateStrength(tenThousand)
        val shortMs = (System.nanoTime() - started) / 1_000_000
        assertTrue("10,000 letters gives a level: $short", short.ordinal >= WeaveStrength.Weak.ordinal)
        assertTrue("10,000 letters takes under 1 s: " + shortMs + " ms", shortMs < 1_000)

        val hundredThousand = randomLetters(100_000, 23)
        started = System.nanoTime()
        val long = weaveEstimateStrength(hundredThousand)
        val longMs = (System.nanoTime() - started) / 1_000_000
        assertTrue(long.ordinal >= WeaveStrength.Weak.ordinal)
        assertTrue("100,000 letters takes under 2 s: " + longMs + " ms", longMs < 2_000)

        // Every character that can start a match, repeated 100,000 times: a repeat is Weak and quick.
        val tail = randomLetters(99_999, 37)
        started = System.nanoTime()
        for (ch in alphabet) {
            assertEquals("repeated " + ch, WeaveStrength.Weak, weaveEstimateStrength(ch.toString().repeat(100_000)))
            val level = weaveEstimateStrength(ch + tail)
            assertTrue(level.ordinal >= WeaveStrength.Weak.ordinal)
        }
        val sweepMs = (System.nanoTime() - started) / 1_000_000
        assertTrue("every starting character over 100,000 letters takes under 5 s: " + sweepMs + " ms", sweepMs < 5_000)
    }
    // endregion

    private fun pixelAt(bitmap: Bitmap, x: Float, y: Float): Int {
        val px = x.roundToInt().coerceIn(0, bitmap.width - 1)
        val py = y.roundToInt().coerceIn(0, bitmap.height - 1)
        return bitmap.getPixel(px, py)
    }
}
