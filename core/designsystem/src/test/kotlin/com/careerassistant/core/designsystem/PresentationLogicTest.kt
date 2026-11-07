package com.careerassistant.core.designsystem

import com.careerassistant.core.designsystem.component.chartRange
import com.careerassistant.core.designsystem.component.initialsOf
import com.careerassistant.core.designsystem.theme.ScoreTone
import com.careerassistant.core.designsystem.theme.scoreFraction
import org.junit.Assert.assertEquals
import org.junit.Test

class PresentationLogicTest {

    @Test
    fun `score tone bands are contiguous at the thresholds`() {
        assertEquals(ScoreTone.NeedsWork, ScoreTone.fromScore(49))
        assertEquals(ScoreTone.Fair, ScoreTone.fromScore(50))
        assertEquals(ScoreTone.Fair, ScoreTone.fromScore(69))
        assertEquals(ScoreTone.Good, ScoreTone.fromScore(70))
        assertEquals(ScoreTone.Good, ScoreTone.fromScore(84))
        assertEquals(ScoreTone.Excellent, ScoreTone.fromScore(85))
    }

    @Test
    fun `out of range scores are clamped`() {
        assertEquals(ScoreTone.NeedsWork, ScoreTone.fromScore(-20))
        assertEquals(ScoreTone.Excellent, ScoreTone.fromScore(140))
        assertEquals(0f, scoreFraction(-5))
        assertEquals(1f, scoreFraction(105))
        assertEquals(0.78f, scoreFraction(78))
    }

    @Test
    fun `initials use first and last name`() {
        assertEquals("DK", initialsOf("Deniz Kaya"))
        assertEquals("AL", initialsOf("ada  maria   lovelace"))
        assertEquals("C", initialsOf("Cher"))
        assertEquals("?", initialsOf("   "))
    }

    @Test
    fun `chart range pads data and keeps a minimum span`() {
        assertEquals(48 to 91, chartRange(listOf(58, 63, 81)))
        // A flat series still gets a 30 point window instead of a zoomed-in wobble.
        val (low, high) = chartRange(listOf(70, 71))
        assertEquals(30, high - low)
        // Never leaves the 0..100 score scale.
        assertEquals(0 to 30, chartRange(listOf(2, 3)))
        assertEquals(70 to 100, chartRange(listOf(99, 100)))
        assertEquals(0 to 100, chartRange(emptyList()))
    }
}
