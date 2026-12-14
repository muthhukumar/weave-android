package com.muthukumar.weave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The shared models: a status's word, a badge's description and the two small enums beside them. */
class WeaveModelsTest {
    @Test
    fun everyStatusHasAWord() {
        assertEquals(
            listOf("Idle", "Pending", "Running", "Done", "Warning", "Failed", "Cancelled", "Blocked"),
            WeaveStatus.entries.map { it.label },
        )
    }

    @Test
    fun aDotBadgeReadsNew() {
        assertEquals("New", WeaveBadgeValue.Dot.description)
    }

    @Test
    fun aCountBadgeReadsTheNumberThenNew() {
        assertEquals("3 new", WeaveBadgeValue.Count(3).description)
        assertEquals("1 new", WeaveBadgeValue.Count(1).description)
    }

    @Test
    fun aCountAboveTheMaximumReadsPlus() {
        assertEquals("99+ new", WeaveBadgeValue.Count(100).description)
        assertEquals("99+ new", WeaveBadgeValue.Count(128).description)
        assertEquals("99 new", WeaveBadgeValue.Count(99).description)
    }

    @Test
    fun aCountOfZeroOrLessSaysNothing() {
        assertEquals("", WeaveBadgeValue.Count(0).description)
        assertEquals("", WeaveBadgeValue.Count(-2).description)
    }

    @Test
    fun aBadgeIsNotTheSameValueWhenItsCountChanges() {
        assertNotEquals(WeaveBadgeValue.Count(2), WeaveBadgeValue.Count(3))
        assertEquals(WeaveBadgeValue.Count(2), WeaveBadgeValue.Count(2))
    }

    @Test
    fun anIconActionIsEnabledUnlessSaidOtherwise() {
        assertTrue(WeaveIconAction(icon = WeaveIcons.Default.close, contentDescription = "Close", onClick = {}).enabled)
        assertFalse(WeaveIconAction(WeaveIcons.Default.close, "Close", {}, enabled = false).enabled)
    }

    @Test
    fun aDateRangeKeepsBothEndsInclusive() {
        val range = WeaveDateRange(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 18))
        assertEquals(LocalDate.of(2026, 12, 12), range.start)
        assertEquals(LocalDate.of(2026, 12, 18), range.endInclusive)
    }

    @Test
    fun theLoadStatesCarryTheirOwnMessage() {
        assertEquals("No connection", (WeaveLoadState.Error("No connection") as WeaveLoadState.Error).message)
        assertTrue(WeaveLoadState.Idle is WeaveLoadState)
        assertTrue(WeaveLoadState.Loading is WeaveLoadState)
        assertTrue(WeaveLoadState.End is WeaveLoadState)
    }

    @Test
    fun aSortDirectionHasTwoWays() {
        assertEquals(listOf("Ascending", "Descending"), WeaveSortDirection.entries.map { it.name })
    }
}
