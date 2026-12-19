package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.advanceEventTime
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.down
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveIcons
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
 * WeaveTabs: what it draws, how it is chosen, how a scrollable row behaves (in view, fading edges, mirrored) and the
 * one progress that draws the underline and lights the labels.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveTabsTest {
    @get:Rule val compose = createComposeRule()

    private val sections = listOf("Inbox", "Sent", "Drafts", "Scheduled", "Archive", "Spam", "Trash", "Templates")
    private val light = NorthstarTheme.definition.defaultLight

    /** The mail sections as tabs; the icons come from the theme, so they are handed in. */
    private fun tabOf(value: String, icons: WeaveIcons) = WeaveTab(
        label = value,
        icon = if (value == "Inbox" || value == "Archive") icons.mail else null,
        badge = when (value) {
            "Inbox" -> WeaveBadgeValue.Count(3)
            "Drafts" -> WeaveBadgeValue.Dot
            else -> null
        },
        enabled = value != "Spam",
    )

    /** Fixed tabs: two, three and four labels, then an icon, a badge and a tab out of reach. */
    @Test
    fun tabs() = compose.weaveSnapshot("WeaveTabs", weaveVariants(TestThemes.all)) {
        val calendar = Weave.icons.calendar
        Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space6)) {
            WeaveTabs(listOf("Open", "Done"), "Open", {}, tab = { WeaveTab(it) })
            WeaveTabs(listOf("All", "To do", "Done"), "To do", {}, tab = { WeaveTab(it) })
            WeaveTabs(listOf("Overview", "Tasks", "Notes", "Files"), "Notes", {}, tab = { WeaveTab(it) })
            WeaveTabs(
                listOf("Today", "Week", "Month"),
                "Today",
                {},
                tab = { WeaveTab(it, icon = calendar, badge = if (it == "Week") WeaveBadgeValue.Count(2) else null) },
            )
            // A closed section: grey, out of the focus order and out of a screen reader's reach.
            WeaveTabs(listOf("Open", "On hold", "Done"), "Open", {}, tab = { WeaveTab(it, enabled = it != "On hold") })
        }
    }

    /** Scrollable tabs: eight sections, badges, a closed one, and the chosen one brought into view. */
    @Test
    fun scrollableTabs() = compose.weaveSnapshot("WeaveTabs_scrollable", weaveVariants(TestThemes.all)) {
        val icons = Weave.icons
        Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space6)) {
            WeaveTabs(sections, "Inbox", {}, tab = { tabOf(it, icons) }, scrollable = true)
            // Chosen far down the row: it is there at once, with the row cut at the start edge.
            WeaveTabs(sections, "Archive", {}, tab = { tabOf(it, icons) }, scrollable = true)
            // A long label in a row that scrolls: nothing is squeezed.
            WeaveTabs(
                listOf("Overview", "A much longer section name", "Files"),
                "A much longer section name",
                {},
                tab = { WeaveTab(it) },
                scrollable = true,
            )
        }
    }

    /** Read from right to left, the first tab is at the right, with the underline under it. */
    @Test
    fun tabsAndTheirMarkAreMirroredRightToLeft() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeaveTabs(listOf("Open", "Done"), "Open", {}, tab = { WeaveTab(it) })
                }
            }
        }
        val first = compose.onNodeWithText("Open").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithText("Done").fetchSemanticsNode().boundsInRoot
        val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("first at ${first.left}, second at ${second.left}", first.left > second.left)
        assertTrue("the mark is under the first tab", mark.center.x in first.left..first.right)
    }

    /** Right to left, a scrollable row is laid out and scrolled from the right, and still shows the chosen tab. */
    @Test
    fun aScrollableRowRunsRightToLeft() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                    // Two tabs, nothing to scroll: the first is at the right.
                    WeaveTabs(listOf("Open", "Done"), "Open", {}, tab = { WeaveTab(it) }, scrollable = true, modifier = Modifier.testTag("short"))
                    // Eight, chosen far down: it is brought whole into view from the right.
                    WeaveTabs(sections, "Archive", {}, tab = { WeaveTab(it) }, scrollable = true, modifier = Modifier.testTag("strip"))
                }
            }
        }
        val open = textBounds("Open")
        val done = textBounds("Done")
        assertTrue("the first tab is at the right (Open ${open.left}, Done ${done.left})", open.left > done.left)
        val strip = tagBounds("strip")
        // The second row's own mark: the first row has one too.
        val mark = compose.onAllNodesWithTag(SELECTION_MARK_TAG, useUnmergedTree = true)[1].getBoundsInRoot()
        assertTrue("the chosen tab is whole in the row ($mark in $strip)", mark.left >= strip.left - 0.5.dp && mark.right <= strip.right + 0.5.dp)
    }

    @Test
    fun everyStateIsAccessible() {
        compose.setWeaveContent {
            val icons = Weave.icons
            Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveTabs(sections, "Inbox", {}, tab = { tabOf(it, icons) }, scrollable = true)
                WeaveTabs(listOf("Open", "On hold", "Done"), "Open", {}, tab = { WeaveTab(it, enabled = it != "On hold") })
            }
        }
        compose.assertWeaveA11y()
    }

    /** A closed tab says "disabled", takes no tap and offers no keyboard focus — while its neighbours do. */
    @Test
    fun aDisabledTabCannotBeSelected() {
        var chosen by mutableStateOf("Open")
        compose.setWeaveContent(reduceMotion = true) {
            WeaveTabs(listOf("Open", "On hold", "Done"), chosen, { chosen = it }, tab = { WeaveTab(it, enabled = it != "On hold") })
        }
        val closed = compose.onNodeWithText("On hold")
        closed.assertIsNotEnabled()
        closed.performClick()
        compose.waitForIdle()
        assertEquals("a tap on a closed tab changes nothing", "Open", chosen)
        assertNull("a closed tab offers keyboard focus", closed.fetchSemanticsNode().config.getOrNull(SemanticsActions.RequestFocus))
        assertNotNull(
            "an open tab does",
            compose.onNodeWithText("Done").fetchSemanticsNode().config.getOrNull(SemanticsActions.RequestFocus),
        )
    }

    /** A row that appears with a tab far down its content has it whole in view at once: nothing slides in. */
    @Test
    fun theChosenTabIsAlreadyInViewWhenAScrollableRowAppears() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveTabs(sections, "Archive", {}, tab = { WeaveTab(it) }, scrollable = true, modifier = Modifier.testTag("strip"))
        }
        // Two frames is far less than anything could animate over.
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val strip = tagBounds("strip")
        val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the chosen tab is whole in the row at once ($mark in $strip)", mark.left >= strip.left - 0.5.dp && mark.right <= strip.right + 0.5.dp)
        // A tab that only a scrolled row can show: it is laid out and seen, so the row was moved rather than left at
        // its start (an off-screen tab has no bounds of its own).
        assertTrue("the row was scrolled to it, not left at its start", (textBounds("Trash").right - textBounds("Trash").left) > 1.dp)
    }

    /** A tap on a tab that is only half in view still opens it, and the row brings it all the way in. */
    @Test
    fun aTapOnAHalfVisibleTabBringsItIn() {
        var chosen by mutableStateOf("Inbox")
        compose.setWeaveContent(reduceMotion = true) {
            WeaveTabs(sections, chosen, { chosen = it }, tab = { WeaveTab(it) }, scrollable = true, modifier = Modifier.testTag("strip"))
        }
        val strip = tagBounds("strip")
        val cut = sections.first { isCut(it) }
        val before = cellBounds(cut)
        assertTrue("a tab is half out of the row ($before)", before.right <= strip.right + 0.5.dp)
        compose.onNodeWithText(cut).performClick()
        compose.waitForIdle()
        assertEquals("the half visible tab opened", cut, chosen)
        val mark = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("and it was brought whole into view ($mark in $strip)", mark.left >= strip.left - 0.5.dp && mark.right <= strip.right + 0.5.dp)
    }

    /** True when [label]'s tab is cut by the row's edge: its drawn part is narrower than the tab itself. */
    private fun isCut(label: String): Boolean {
        val node = compose.onNodeWithText(label).fetchSemanticsNode()
        val drawn = node.boundsInRoot.width
        val whole = node.size.width / node.layoutInfo.density.density
        return whole > drawn + 0.5f
    }

    /** The edge fades only once there is more behind it: the same label is drawn whole, then faint. */
    @Test
    fun theEdgeFadesOnlyOnceThereIsMoreBehindIt() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveTabs(sections, "Inbox", {}, tab = { WeaveTab(it) }, scrollable = true, modifier = Modifier.testTag("strip"))
        }
        // Nothing is behind the first tab yet, so it is drawn as whole as a tab in the middle.
        val whole = strength("Sent")
        assertEquals("the start edge does not fade while nothing is behind it", whole, strength("Inbox"), 0.1f)
        // The far edge has more beyond it, so it is cut away: something is drawn just inside it, nothing at its edge.
        val nearEnd = bandStrength(0.9f, 0.95f)
        val atEnd = bandStrength(0.995f, 1f)
        assertTrue("the row draws content near its end edge ($nearEnd)", nearEnd > 0.2f)
        assertTrue("and the end edge itself is cut away ($atEnd against $nearEnd)", atEnd < nearEnd * 0.3f)
        // Scroll it a little, slowly (no fling), so the first label crosses the start edge: its outer words are now
        // in the fade and are drawn faintly, while the same label a finger's width in is drawn whole.
        compose.onNodeWithTag("strip").performTouchInput {
            down(center)
            repeat(3) {
                advanceEventTime(150)
                moveBy(Offset(-8f, 0f))
            }
            up()
        }
        compose.waitForIdle()
        val strip = tagBounds("strip")
        val inbox = textBounds("Inbox")
        assertTrue("the first label now crosses the start edge ($inbox)", inbox.left <= strip.left + 6.dp)
        val atStart = bandStrength(0f, 8f / strip.width.value)
        val faded = strength("Inbox")
        assertTrue("the start edge fades once there is more behind it ($atStart against $faded)", atStart < faded * 0.6f)
        assertTrue("a fade, not a cut: the label is still drawn ($faded)", faded > 0.05f)
    }

    /** A badge hangs over its tab and stays inside the row: the scroller never cuts it. */
    @Test
    fun aBadgeIsNotClippedByTheRow() {
        compose.setWeaveContent(reduceMotion = true) {
            val icons = Weave.icons
            WeaveTabs(sections, "Inbox", {}, tab = { tabOf(it, icons) }, scrollable = true, modifier = Modifier.testTag("strip"))
        }
        val strip = tagBounds("strip")
        val badge = compose.onNodeWithContentDescription("3 new", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the count is drawn", (badge.right - badge.left) > 4.dp)
        assertTrue("the badge is inside the row ($badge in $strip)", badge.top >= strip.top - 0.5.dp && badge.bottom <= strip.bottom + 0.5.dp)
        assertTrue("and inside it sideways too", badge.left >= strip.left - 0.5.dp && badge.right <= strip.right + 0.5.dp)
    }

    /** A count stands after the word it belongs to: it covers no letter and stays out of the next tab. */
    @Test
    fun aCountCoversNoWord() {
        var font by mutableStateOf(1f)
        var scrolls by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) {
                WeaveTabs(
                    listOf("Today", "Tomorrow", "This week", "Later"), "Today", {},
                    tab = { WeaveTab(it, badge = if (it == "Today") WeaveBadgeValue.Count(12) else null) },
                    scrollable = scrolls,
                )
            }
        }
        for (scrollable in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            scrolls = scrollable
            font = scale
            compose.waitForIdle()
            val badge = compose.onNodeWithContentDescription("12 new", useUnmergedTree = true).getBoundsInRoot()
            val word = textBounds("Today")
            assertTrue("scrollable $scrollable, font $scale: $badge covers $word", badge.left >= word.right - 0.5.dp)
            assertTrue("$badge reaches the next tab", badge.right <= cellBounds("Tomorrow").left + 0.5.dp)
        }
    }

    /** With an icon above it, the word still stands clear of the underline. */
    @Test
    fun aWordUnderAnIconIsClearOfTheUnderline() {
        compose.setWeaveContent(reduceMotion = true) {
            val calendar = Weave.icons.calendar
            WeaveTabs(listOf("Today", "Week"), "Today", {}, tab = { WeaveTab(it, icon = calendar) })
        }
        val gap = tagBounds(SELECTION_MARK_TAG).top - textBounds("Today").bottom
        assertTrue("only $gap between the word and the line", gap >= 4.dp)
    }

    /** The open tab stands clear of the faded edge, with a piece of the tab before it showing. */
    @Test
    fun theOpenTabIsClearOfTheFade() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveTabs(sections, "Drafts", {}, tab = { WeaveTab(it) }, scrollable = true, modifier = Modifier.testTag("strip"))
        }
        val strip = tagBounds("strip")
        val mark = tagBounds(SELECTION_MARK_TAG)
        assertTrue("$mark starts in the fade of $strip", mark.left >= strip.left + 16.dp)
        assertTrue("$mark ends in the fade of $strip", mark.right <= strip.right - 16.dp)
    }

    /** Larger text moves every tab: the open one is still in view afterwards. */
    @Test
    fun theOpenTabStaysInViewWhenTheTextGrows() {
        var font by mutableStateOf(1f)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) {
                WeaveTabs(sections, "Archive", {}, tab = { WeaveTab(it) }, scrollable = true, modifier = Modifier.testTag("strip"))
            }
        }
        font = 2f
        compose.waitForIdle()
        val strip = tagBounds("strip")
        val mark = tagBounds(SELECTION_MARK_TAG)
        assertTrue("$mark in $strip", mark.left >= strip.left - 0.5.dp && mark.right <= strip.right + 0.5.dp)
        assertTrue("the mark is whole", mark.width > 60.dp)
    }

    /** Android counts the tabs from their row: one list of eight, not eight lists of one. */
    @Test
    fun theRowIsOneListOfTabs() {
        compose.setWeaveContent(reduceMotion = true) { WeaveTabs(listOf("One", "Two"), "One", {}, tab = { WeaveTab(it) }) }
        val lists = compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.CollectionInfo)).fetchSemanticsNodes()
        assertEquals(1, lists.size)
        assertEquals(2, lists.single().children.count { androidx.compose.ui.semantics.SemanticsProperties.CollectionItemInfo in it.config })
    }

    /** An icon sits above its label in a fixed row and before it in a scrollable one. */
    @Test
    fun anIconSitsAboveItsLabelOrBeforeIt() {
        compose.setWeaveContent(reduceMotion = true) {
            val calendar = Weave.icons.calendar
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveTabs(
                    listOf("Fixed one", "Fixed two"),
                    "Fixed one",
                    {},
                    tab = { WeaveTab(it, icon = calendar) },
                    modifier = Modifier.testTag("fixed"),
                )
                WeaveTabs(
                    listOf("Scrolling one", "Scrolling two"),
                    "Scrolling one",
                    {},
                    tab = { WeaveTab(it, icon = calendar) },
                    scrollable = true,
                    modifier = Modifier.testTag("scrolling"),
                )
            }
        }
        val fixed = tagBounds("fixed")
        val fixedLabel = textBounds("Fixed one")
        val fixedCellCentre = fixed.left + fixed.width / 4
        assertEquals(
            "above the label, the icon keeps the label centred",
            fixedCellCentre.value,
            ((fixedLabel.left + fixedLabel.right) / 2).value,
            1.5f,
        )
        // Before the label, the icon pushes it off the cell's middle, to the end side.
        val scrolling = tagBounds("scrolling")
        val scrollingLabel = textBounds("Scrolling one")
        val scrollingCell = cellBounds("Scrolling one")
        assertTrue(
            "before the label, the icon takes the start of the cell (${scrollingCell.left}..${scrollingCell.right}, label ${scrollingLabel.left})",
            scrollingLabel.left > scrollingCell.left + 8.dp,
        )
        assertTrue("and the label is no longer centred in its cell", (scrollingLabel.left - scrolling.left) > 8.dp)
    }

    /** Nothing recomposes while the underline glides: the ink is read where it is drawn. */
    @Test
    fun glidingRecomposesNoTab() {
        var chosen by mutableStateOf("Open")
        var composed = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveTabs(
                listOf("Open", "Done", "Filed"),
                chosen,
                { chosen = it },
                tab = { composed++; WeaveTab(it) },
                modifier = Modifier.testTag("strip"),
            )
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val rest = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()
        val cell = rest.width.value
        val start = rest.left.value
        compose.runOnIdle { chosen = "Filed" }
        var frames = 0
        while (frames < 20) {
            compose.mainClock.advanceTimeByFrame()
            frames++
            if (compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().left.value > start + cell) break
        }
        compose.mainClock.advanceTimeByFrame()
        composed = 0
        val underWay = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().left.value
        var moving = 0
        var last = underWay
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val now = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().left.value
            if (now != last) moving++
            last = now
        }
        assertTrue("the underline is still gliding ($underWay → $last over $moving frames)", last > underWay + 5f && moving >= 8)
        assertEquals("a tab composed once per moving frame", 0, composed)
    }

    /** The value call chooses, including a value call whose type is Int. */
    @Test
    fun theValueCallChoosesForIntValues() {
        var numbers by mutableStateOf(1)
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveTabs(listOf(1, 2, 3), numbers, { numbers = it }, tab = { WeaveTab("Option $it") })
            }
        }
        compose.onNodeWithText("Option 3").performClick()
        compose.waitForIdle()
        assertEquals(3, numbers)
    }

    /** How far [text]'s glyphs are along the off → on line: 0 = unlit, 1 = lit. */
    private fun tabLitInk(text: String): Float {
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
            if (off > 0.010f) continue
            if (along > best) best = along
        }
        return best.coerceIn(0f, 1f)
    }

    /** Moving from Day to Month leaves the middle tab unlit. */
    @Test
    fun aMiddleTabStaysUnlitWhenTheMoveSkipsIt() {
        var chosen by mutableStateOf("Day")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveTabs(listOf("Day", "Week", "Month"), chosen, { chosen = it }, tab = { WeaveTab(it) }, modifier = Modifier.testTag("strip"))
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val full = tabLitInk("Day")
        val none = tabLitInk("Week")
        assertTrue("Day is lit and Week is not ($full against $none)", full > none + 0.2f)
        fun share(text: String) = ((tabLitInk(text) - none) / (full - none)).coerceIn(0f, 1f)
        compose.runOnIdle { chosen = "Month" }
        var worst = 0f
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            worst = maxOf(worst, share("Week"))
        }
        compose.mainClock.advanceTimeBy(2_000)
        worst = maxOf(worst, share("Week"))
        assertTrue("Week stayed unlit: $worst", worst < 0.12f)
        assertTrue("Day ends unlit", share("Day") < 0.2f)
        assertTrue("Month ends lit", share("Month") > 0.8f)
    }

    /** Interrupting an underline move keeps labels and underline continuous, then settles on the new tab. */
    @Test
    fun anInterruptedUnderlineMoveContinuesFromWhereItWas() {
        var chosen by mutableStateOf("Day")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveTabs(listOf("Day", "Week", "Month"), chosen, { chosen = it }, tab = { WeaveTab(it) }, modifier = Modifier.testTag("strip"))
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val full = tabLitInk("Day")
        val none = tabLitInk("Week")
        fun share(text: String) = ((tabLitInk(text) - none) / (full - none)).coerceIn(0f, 1f)
        fun markCenter() = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().let { (it.left + it.right) / 2 }
        compose.runOnIdle { chosen = "Month" }
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        val before = listOf("Day", "Week", "Month").associateWith { share(it) }
        val centerBefore = markCenter()
        val cell = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot().width
        compose.runOnIdle { chosen = "Week" }
        compose.mainClock.advanceTimeByFrame()
        val after = listOf("Day", "Week", "Month").associateWith { share(it) }
        val centerAfter = markCenter()
        for (name in before.keys) {
            assertTrue("$name jumps at the interruption (" + before.getValue(name) + " -> " + after.getValue(name) + ")", kotlin.math.abs(after.getValue(name) - before.getValue(name)) < 0.45f)
        }
        assertTrue("the underline jumps ($centerBefore -> $centerAfter)", kotlin.math.abs(centerAfter.value - centerBefore.value) < cell.value)
        compose.mainClock.advanceTimeBy(2_000)
        assertTrue("it settles on Week", share("Week") > 0.8f)
        assertTrue("Day is unlit", share("Day") < 0.2f)
        assertTrue("Month is unlit", share("Month") < 0.2f)
    }

    private fun tagBounds(tag: String): DpRect = compose.onNodeWithTag(tag, useUnmergedTree = true).getBoundsInRoot()

    private fun textBounds(text: String): DpRect = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

    /** The tab itself (its label in the merged tree), which is what a tap aims at. */
    private fun cellBounds(text: String): DpRect = compose.onNodeWithText(text).getBoundsInRoot()

    /** How strongly [text] is drawn against the page: the furthest its pixels reach from the page's ground. */
    private fun strength(text: String): Float {
        val map = compose.onNodeWithText(text, useUnmergedTree = true).captureToImage().toPixelMap()
        val ground = light.colors.background
        val ink = distance(light.colors.textSecondary, ground)
        var best = 0f
        for (x in 0 until map.width) for (y in 0 until map.height) {
            val p = map[x, y]
            if (p.alpha < 0.5f) continue
            val reached = distance(p, ground)
            if (reached > best) best = reached
        }
        return if (ink > 0f) (best / ink).coerceIn(0f, 1f) else 0f
    }

    /**
     * How strongly the row is drawn in the columns [from]..[to] (as shares of its width), against the page behind it.
     * A faded band reaches less far from the page than a whole one.
     */
    private fun bandStrength(from: Float, to: Float): Float {
        val map = compose.onNodeWithTag("strip", useUnmergedTree = true).captureToImage().toPixelMap()
        val ground = light.colors.background
        val x0 = (map.width * from).toInt()
        val x1 = (map.width * to).toInt()
        // The labels' band: above the underline and below a badge.
        val y0 = (map.height * 0.2f).toInt()
        val y1 = (map.height * 0.85f).toInt()
        var best = 0f
        for (x in x0 until x1) for (y in y0 until y1) {
            val p = map[x, y]
            if (p.alpha < 0.5f) continue
            val reached = distance(p, ground)
            if (reached > best) best = reached
        }
        val ink = distance(light.colors.text, ground)
        return if (ink > 0f) (best / ink).coerceIn(0f, 1f) else 0f
    }

    private fun browse(value: Float, share: Float): Float = value * share

    /** How far apart two colours are in red, green and blue. */
    private fun distance(a: Color, b: Color): Float {
        val dr = a.red - b.red
        val dg = a.green - b.green
        val db = a.blue - b.blue
        return kotlin.math.sqrt(dr * dr + dg * dg + db * db)
    }
}