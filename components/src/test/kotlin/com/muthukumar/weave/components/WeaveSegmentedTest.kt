package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * WeaveSegmented: what it draws and what it says, the pill above its track in every mode, and the one progress that
 * drives the pill's glide and the labels' ink.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveSegmentedTest {
    @get:Rule val compose = createComposeRule()

    private val light = NorthstarTheme.definition.defaultLight

    /** The segmented control: its pill is above its track in every mode. */
    @Test
    fun segmentedPillIsAboveItsTrackInEveryMode() {
        // Raised, never a sunken hole: the pill is lighter than its track, and apart from it by ≥ 1.06:1
        // (under "borders" the pill's hairline may do the separating). Dark tones need more to be told apart.
        fun ratio(a: Color, b: Color): Float {
            val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
            return (hi + 0.05f) / (lo + 0.05f)
        }
        val failures = TestThemes.behaviour.flatMap { theme ->
            theme.modes.mapNotNull { mode ->
                val c = mode.colors
                val (pill, track) = segmentedGrounds(c, mode.isDark)
                val tone = ratio(pill, track)
                val bordered = theme.style.elevation == WeaveElevation.Borders && ratio(c.border, track) >= 1.06f
                when {
                    pill.luminance() <= track.luminance() -> "${theme.name}/${mode.key}: pill is not lighter than its track"
                    mode.isDark && tone < 1.25f -> "${theme.name}/${mode.key}: pill ${"%.3f".format(tone)}:1 on its dark track"
                    tone < 1.06f && !bordered -> "${theme.name}/${mode.key}: pill ${"%.3f".format(tone)}:1 on its track"
                    // On a screen, in a WeaveGroup and in a sheet: the track never melts into what it lies on.
                    else -> listOf("background" to c.background, "surface" to c.surface, "sheetGround" to c.sheetGround)
                        .filter { (_, ground) -> ratio(track, ground) < 1.06f }
                        .joinToString { (role, ground) -> "${theme.name}/${mode.key}: track ${"%.3f".format(ratio(track, ground))}:1 on $role" }
                        .ifEmpty { null }
                }
            }
        }
        assertEquals(4, TestThemes.behaviour.sumOf { it.modes.size })
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    /** Two, three and four options; a set with icons; and the control switched off as a whole. */
    @Test
    fun segmented() = compose.weaveSnapshot("WeaveSegmented", weaveVariants(TestThemes.all)) {
        val icons = Weave.icons
        Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space6)) {
            WeaveSegmented(listOf("Day", "Week"), "Day", {}, label = { it })
            WeaveSegmented(listOf("Day", "Week", "Month"), "Week", {}, label = { it })
            WeaveSegmented(listOf("Today", "This week", "This month", "This year"), "This month", {}, label = { it })
            WeaveSegmented(
                listOf("Cards", "List", "Board"),
                "Cards",
                {},
                label = { it },
                icon = { option ->
                    when (option) {
                        "Cards" -> icons.grid
                        "List" -> icons.list
                        else -> icons.board
                    }
                },
            )
            WeaveSegmented(listOf("Day", "Week", "Month"), "Week", {}, label = { it }, enabled = false)
        }
    }

    /** A long label at a large font gives way before the icon does, and the icon keeps its own room. */
    @Test
    fun aLongOptionKeepsItsIconWhole() = compose.weaveSnapshot("WeaveSegmented_long", weaveVariants(TestThemes.all)) {
        val mail = Weave.icons.mail
        Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space6)) {
            WeaveSegmented(
                listOf("Inbox", "All the messages I have not read yet", "Sent"),
                "Inbox",
                {},
                label = { it },
                icon = { if (it == "Inbox") mail else null },
            )
        }
    }

    @Test
    fun everyStateIsAccessible() {
        compose.setWeaveContent {
            val mail = Weave.icons.mail
            Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveSegmented(listOf("Day", "Week", "Month"), "Day", {}, label = { it })
                WeaveSegmented(listOf("Day", "Week"), "Day", {}, label = { it }, enabled = false)
                // A value-based call whose type is Int: it must not clash with the deprecated index overload.
                WeaveSegmented(listOf(1, 2, 3), 2, {}, label = { "Option $it" })
                // And one whose type is String: the shim takes an index, so neither call is ambiguous.
                WeaveSegmented(listOf("Inbox", "Sent"), "Inbox", {}, label = { it }, icon = { mail })
            }
        }
        compose.assertWeaveA11y()
    }

    /** The value call chooses whatever the option's type is: Int values and String values alike. */
    @Test
    fun theValueCallChoosesForIntAndForStringValues() {
        var numbers by mutableStateOf(2)
        var words by mutableStateOf("Inbox")
        compose.setWeaveContent {
            Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                // The type is Int: the value itself is chosen, and the words come from label.
                WeaveSegmented(listOf(1, 2, 3), numbers, { numbers = it }, label = { "Option $it" })
                // The type is String: the word itself is the value.
                WeaveSegmented(listOf("Inbox", "Sent"), words, { words = it }, label = { it })
            }
        }
        compose.onNodeWithText("Option 3").performClick()
        compose.onNodeWithText("Sent").performClick()
        compose.waitForIdle()
        assertEquals(3, numbers)
        assertEquals("Sent", words)
    }

    /** A value that is not one of the options draws no pill at all — and nothing crashes. */
    @Test
    fun aValueThatIsNotAnOptionDrawsNoPill() {
        val (pill, _) = segmentedGrounds(light.colors, light.isDark)
        fun pillPixels(selected: String): Int {
            val map = compose.onNodeWithTag("segment", useUnmergedTree = true).captureToImage().toPixelMap()
            var count = 0
            for (x in 0 until map.width) for (y in 0 until map.height) if (near(map[x, y], pill)) count++
            return count
        }
        var selected by mutableStateOf("Week")
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSegmented(listOf("Day", "Week"), selected, { selected = it }, label = { it }, modifier = Modifier.testTag("segment"))
        }
        assertTrue("a chosen option draws its pill", pillPixels("Week") > 200)
        compose.runOnIdle { selected = "Quarter" }
        compose.waitForIdle()
        assertEquals("no pill for a value that is not an option", 0, pillPixels("Quarter"))
        compose.onNodeWithText("Day").performClick()
        compose.waitForIdle()
        assertEquals("a tap still chooses, from nothing chosen", "Day", selected)
        assertTrue("the pill is back", pillPixels("Day") > 200)
    }

    /**
     * The one progress: on every frame of the glide, each label is lit by the share of the pill that lies over it —
     * so the label under half the pill is half lit, and the ink can never lag or lead the movement.
     */
    @Test
    fun everyFrameOfTheGlideLightsTheLabelsByThePillsShare() {
        var selected by mutableStateOf("Day")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            // A large font: the inside of a thick glyph is the flat ink colour, so a share of the ink can be read as
            // a colour and not as an antialiased guess.
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveSegmented(listOf("Day", "Week"), selected, { selected = it }, label = { it }, modifier = Modifier.testTag("segment"))
            }
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        val cell = mark.width.value
        val rest = mark.left.value + cell / 2
        // What the ink reads at both ends, so a share is measured against this theme's own two colours.
        val full = litInk("Day")
        val none = litInk("Week")
        assertTrue("at rest Day is the lit one ($full against $none)", full > none + 0.2f)

        compose.runOnIdle { selected = "Week" }
        var worst = 0f
        var worstAt = 0f
        var halves: Pair<Float, Float>? = null
        val trace = mutableListOf<String>()
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val m = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
            val middle = m.left.value + m.width.value / 2
            val share = ((middle - rest) / cell).coerceIn(0f, 1f)
            val day = (litInk("Day") - none) / (full - none)
            val week = (litInk("Week") - none) / (full - none)
            val off = maxOf(kotlin.math.abs(day - (1f - share)), kotlin.math.abs(week - share))
            trace += "${"%.2f".format(share)}:${"%.2f".format(day)}/${"%.2f".format(week)}"
            if (off > worst) {
                worst = off
                worstAt = share
            }
            if (halves == null && share > 0.45f) halves = day to week
        }
        compose.mainClock.advanceTimeBy(2_000)
        assertTrue("the ink never left the pill (worst $worst at share $worstAt): $trace", worst < 0.15f)
        val (day, week) = halves ?: error("the pill never moved")
        assertTrue("half over each, both are half lit ($day and $week)", day in 0.3f..0.7f && week in 0.3f..0.7f)
    }

    /** A control switched off says so, takes no tap and no keyboard focus, and its ink is the disabled one. */
    @Test
    fun aDisabledControlSaysSoAndTakesNobody() {
        var chosen by mutableStateOf("Day")
        var input: InputModeManager? = null
        var enabled by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            input = LocalInputModeManager.current
            WeaveSegmented(listOf("Day", "Week"), chosen, { chosen = it }, label = { it }, enabled = enabled)
        }
        compose.onNodeWithText("Week").assertIsNotEnabled()
        compose.onNodeWithText("Week").performClick()
        compose.waitForIdle()
        assertEquals("a tap on a disabled control changes nothing", "Day", chosen)
        // Keyboard mode: a disabled cell is not focusable, so it offers no focus action at all — while the same
        // control switched on does, which is what makes this a proof and not an empty claim.
        compose.runOnIdle { input?.requestInputMode(InputMode.Keyboard) }
        assertNull(
            "a disabled option offers keyboard focus",
            compose.onNodeWithText("Week").fetchSemanticsNode().config.getOrNull(SemanticsActions.RequestFocus),
        )
        assertTrue("and its ink is the dimmed one", dimmedAgainstEnabled())
        enabled = true
        compose.waitForIdle()
        assertNotNull(
            "the same option offers focus once the control is on",
            compose.onNodeWithText("Week").fetchSemanticsNode().config.getOrNull(SemanticsActions.RequestFocus),
        )
    }

    /** Nothing recomposes while the pill glides: the ink is read where it is drawn. */
    @Test
    fun glidingRecomposesNoLabel() {
        var selected by mutableStateOf("Day")
        var labels = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveSegmented(
                listOf("Day", "Week", "Month"),
                selected,
                { selected = it },
                label = { labels++; it },
                modifier = Modifier.testTag("segment"),
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val rest = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        val cell = rest.width.value
        val start = rest.left.value
        compose.runOnIdle { selected = "Month" }
        // Run until the pill is most of the way there: the change itself composes its cells once, and that is not what
        // this test is about. A label that read the pill in composition would compose on every frame after it.
        var frames = 0
        while (frames < 20) {
            compose.mainClock.advanceTimeByFrame()
            frames++
            if (compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().left.value > start + cell) break
        }
        compose.mainClock.advanceTimeByFrame()
        labels = 0
        val underWay = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().left.value
        var moving = 0
        var last = underWay
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val now = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().left.value
            if (now != last) moving++
            last = now
        }
        assertTrue("the pill is still gliding ($underWay → $last over $moving frames)", last > underWay + 5f && moving >= 8)
        assertEquals("a label composed once per moving frame", 0, labels)
    }

    /** Under reduce motion the pill is over the new option on the next frame: a glide is movement, so it snaps. */
    @Test
    fun reduceMotionPutsThePillThereAtOnce() {
        var selected by mutableStateOf("Day")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSegmented(listOf("Day", "Week", "Month"), selected, { selected = it }, label = { it }, modifier = Modifier.testTag("segment"))
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val first = compose.onNodeWithText("Day", useUnmergedTree = true).getBoundsInRoot()
        compose.runOnIdle { selected = "Month" }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val last = compose.onNodeWithText("Month", useUnmergedTree = true).getBoundsInRoot()
        val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertTrue(
            "the pill is over Month at once (pill ${mark.left}..${mark.right}, Month ${last.left}..${last.right}, Day ${first.left})",
            (mark.left + mark.right) / 2 in last.left..last.right,
        )
    }

    /** Two taps in a row, the second while the pill is still gliding: it lands on the last one, not the first. */
    @Test
    fun twoQuickTapsLandOnTheLastOne() {
        var selected by mutableStateOf("Day")
        val calls = mutableListOf<String>()
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveSegmented(
                listOf("Day", "Week", "Month"),
                selected,
                { calls += it; selected = it },
                label = { it },
                modifier = Modifier.testTag("segment"),
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Week").performClick()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Month").performClick()
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("each tap chose", listOf("Week", "Month"), calls)
        assertEquals("and the control kept the last one", "Month", selected)
        val month = compose.onNodeWithText("Month", useUnmergedTree = true).getBoundsInRoot()
        val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertTrue(
            "with the pill over Month at the end (pill ${mark.left}..${mark.right}, Month ${month.left}..${month.right})",
            (mark.left + mark.right) / 2 in month.left..month.right,
        )
    }

    /** A choice moving ticks once; tapping the option already chosen changes nothing, so it is silent. */
    @Test
    fun aChoiceTicksOnceAndTheChosenOptionIsSilent() {
        val played = mutableListOf<androidx.compose.ui.hapticfeedback.HapticFeedbackType>()
        val recorder = object : androidx.compose.ui.hapticfeedback.HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {
                played += hapticFeedbackType
            }
        }
        var chosen by mutableStateOf("Day")
        compose.setContent {
            CompositionLocalProvider(androidx.compose.ui.platform.LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveSegmented(listOf("Day", "Week"), chosen, { chosen = it }, label = { it })
                }
            }
        }
        played.clear()
        compose.onNodeWithText("Week").performClick()
        compose.waitForIdle()
        assertEquals(
            "moving to another option ticks once",
            listOf(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick),
            played.toList(),
        )
        played.clear()
        compose.onNodeWithText("Week").performClick()
        compose.waitForIdle()
        assertEquals("choosing the option already chosen is silent", emptyList<androidx.compose.ui.hapticfeedback.HapticFeedbackType>(), played.toList())
    }

    /** At a large font a long label is cut on one line while the icon beside it keeps its own room. */
    @Test
    fun aLongLabelIsCutOnOneLineBesideItsIcon() {
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            val mail = Weave.icons.mail
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveSegmented(
                    listOf("Inbox", "All the messages I have not read yet", "Sent"),
                    "Inbox",
                    {},
                    label = { it },
                    icon = { if (it == "Inbox") mail else null },
                    modifier = Modifier.testTag("segment"),
                )
            }
        }
        val cell = compose.onNodeWithTag("segment").getBoundsInRoot().width.value / 3
        val long = compose.onNodeWithText("All the messages I have not read yet", useUnmergedTree = true).getBoundsInRoot()
        val short = compose.onNodeWithText("Sent", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the long label is cut to its cell (${long.width.value} of $cell)", long.width.value <= cell + 0.5f)
        assertEquals("and stays on one line", (short.bottom - short.top).value, (long.bottom - long.top).value, 0.5f)
        // The label gives way inside its own cell, where the icon sits before it; nothing spills into the next one.
        val control = compose.onNodeWithTag("segment").getBoundsInRoot()
        val cellStart = control.left + cell.dp
        val cellEnd = cellStart + cell.dp
        assertTrue(
            "the cut label stays inside its own cell (${long.left}..${long.right} in ${cellStart}..${cellEnd})",
            long.left >= cellStart && long.right <= cellEnd,
        )
    }

    /** Tapping what is chosen already is not a choice. */
    @Test
    fun theChosenOptionIsNotChosenAgain() {
        val calls = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) { WeaveSegmented(listOf("Day", "Week"), "Week", { calls += it }, label = { it }) }
        compose.onNodeWithText("Week").performClick()
        assertEquals(emptyList<String>(), calls)
    }

    /** Where a label has room only without the icons, the icons go, all of them, and every label stays whole. */
    @Test
    fun theIconsGoBeforeALabelIsCut() {
        val words = listOf("Messages", "Sent", "Drafts")
        fun cut(text: String): Boolean {
            val out = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out)
            return out.single().isLineEllipsized(0)
        }
        var icons by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            val mail = Weave.icons.mail
            WeaveSegmented(words, "Sent", {}, label = { it }, icon = { if (icons) mail else null }, modifier = Modifier.width(234.dp))
        }
        words.forEach { assertTrue("$it fits without icons", !cut(it)) }
        icons = true
        compose.waitForIdle()
        words.forEach { assertTrue("$it is cut for an icon", !cut(it)) }
    }

    /** A move from Day to Month leaves the middle cell dark: only the cell left and the cell reached change. */
    @Test
    fun aMiddleCellStaysUnlitWhenTheMoveSkipsIt() {
        var selected by mutableStateOf("Day")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveSegmented(listOf("Day", "Week", "Month"), selected, { selected = it }, label = { it }, modifier = Modifier.testTag("segment"))
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val full = litInk("Day")
        val none = litInk("Week")
        assertTrue("Day is lit and Week is not ($full against $none)", full > none + 0.2f)
        fun share(text: String) = ((litInk(text) - none) / (full - none)).coerceIn(0f, 1f)
        compose.runOnIdle { selected = "Month" }
        var worst = 0f
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            worst = maxOf(worst, share("Week"))
        }
        compose.mainClock.advanceTimeBy(2_000)
        worst = maxOf(worst, share("Week"))
        assertTrue("Week stayed unlit along the whole move: $worst", worst < 0.12f)
        assertTrue("Day ends unlit: " + share("Day"), share("Day") < 0.2f)
        assertTrue("Month ends lit: " + share("Month"), share("Month") > 0.8f)
    }

    /** Changing the choice halfway keeps every label's ink and the pill where they were, then blends to the new one. */
    @Test
    fun anInterruptedMoveContinuesFromWhereItWas() {
        var selected by mutableStateOf("Day")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveSegmented(listOf("Day", "Week", "Month"), selected, { selected = it }, label = { it }, modifier = Modifier.testTag("segment"))
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val full = litInk("Day")
        val none = litInk("Week")
        fun share(text: String) = ((litInk(text) - none) / (full - none)).coerceIn(0f, 1f)
        fun markCenter() = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().let { (it.left + it.right) / 2 }
        compose.runOnIdle { selected = "Month" }
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        val before = listOf("Day", "Week", "Month").associateWith { share(it) }
        val centerBefore = markCenter()
        val cell = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().width
        compose.runOnIdle { selected = "Week" }
        compose.mainClock.advanceTimeByFrame()
        val after = listOf("Day", "Week", "Month").associateWith { share(it) }
        val centerAfter = markCenter()
        for (name in before.keys) {
            assertTrue("$name jumps at the interruption (" + before.getValue(name) + " -> " + after.getValue(name) + ")", kotlin.math.abs(after.getValue(name) - before.getValue(name)) < 0.45f)
        }
        assertTrue("the pill jumps at the interruption ($centerBefore -> $centerAfter)", kotlin.math.abs(centerAfter.value - centerBefore.value) < cell.value)
        compose.mainClock.advanceTimeBy(2_000)
        assertTrue("it settles on Week", share("Week") > 0.8f)
        assertTrue("Day is unlit", share("Day") < 0.2f)
        assertTrue("Month is unlit", share("Month") < 0.2f)
    }

    /** How far [text]'s glyphs are along the off → on line, in this theme's light mode: 0 = unlit, 1 = lit. */
    private fun litInk(text: String): Float {
        val c = light.colors
        val map = compose.onNodeWithText(text, useUnmergedTree = true).captureToImage().toPixelMap()
        val from = c.textSecondary
        val to = c.accentText
        val dr = to.red - from.red
        val dg = to.green - from.green
        val db = to.blue - from.blue
        val length = dr * dr + dg * dg + db * db
        if (length < 1e-5f) return 0f
        var best = 0f
        for (x in 0 until map.width) for (y in 0 until map.height) {
            val p = map[x, y]
            if (p.alpha < 0.5f) continue
            val px = p.red - from.red
            val py = p.green - from.green
            val pz = p.blue - from.blue
            val along = (px * dr + py * dg + pz * db) / length
            val off = px * px + py * py + pz * pz - along * along * length
            // Only a glyph's core sits on the line; an antialiased edge does not.
            if (off > 0.010f) continue
            if (along > best) best = along
        }
        return best.coerceIn(0f, 1f)
    }

    /**
     * True when a label is drawn more faintly than an ordinary one: the ink of a disabled control is the theme's
     * disabled ink, not a fainter copy of the label's own.
     */
    private fun dimmedAgainstEnabled(): Boolean {
        val c = light.colors
        fun stroke(text: String): Float {
            val map = compose.onNodeWithText(text, useUnmergedTree = true).captureToImage().toPixelMap()
            var strongest = 0f
            for (x in 0 until map.width) for (y in 0 until map.height) {
                val p = map[x, y]
                if (p.alpha < 0.5f) continue
                val gone = distance(p, c.background)
                if (gone > strongest) strongest = gone
            }
            return strongest
        }
        // Both labels are disabled here; the whole control's ink must be fainter than a lit one would be.
        val lit = distance(c.textSecondary, c.background)
        return stroke("Week") < lit * 0.95f
    }

    /** How far apart two colours are in red, green and blue. */
    private fun distance(a: Color, b: Color): Float {
        val dr = a.red - b.red
        val dg = a.green - b.green
        val db = a.blue - b.blue
        return kotlin.math.sqrt(dr * dr + dg * dg + db * db)
    }

    private fun near(a: Color, b: Color): Boolean =
        kotlin.math.abs(a.red - b.red) < 3f / 255f && kotlin.math.abs(a.green - b.green) < 3f / 255f && kotlin.math.abs(a.blue - b.blue) < 3f / 255f
}