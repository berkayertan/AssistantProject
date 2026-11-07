package com.careerassistant.feature.applications

import com.careerassistant.core.testing.TEST_TODAY
import com.careerassistant.feature.applications.list.InterviewTiming
import org.junit.Assert.assertEquals
import org.junit.Test

class InterviewTimingTest {
    @Test
    fun `classifies dates relative to today`() {
        assertEquals(InterviewTiming.Today, InterviewTiming.of(TEST_TODAY, TEST_TODAY))
        assertEquals(InterviewTiming.Tomorrow, InterviewTiming.of(TEST_TODAY.plusDays(1), TEST_TODAY))
        assertEquals(InterviewTiming.InDays(9), InterviewTiming.of(TEST_TODAY.plusDays(9), TEST_TODAY))
        assertEquals(InterviewTiming.Past(TEST_TODAY.minusDays(1)), InterviewTiming.of(TEST_TODAY.minusDays(1), TEST_TODAY))
    }
}
