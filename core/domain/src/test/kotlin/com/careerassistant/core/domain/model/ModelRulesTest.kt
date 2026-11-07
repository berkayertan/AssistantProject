package com.careerassistant.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModelRulesTest {

    @Test
    fun `interview progress average and weekly goal are clamped`() {
        val progress = InterviewProgress(completedSessions = 3, sessionsThisWeek = 7, weeklyGoal = 5, recentScores = listOf(60, 70, 81))
        assertEquals(70, progress.averageScore)
        assertEquals(1f, progress.weeklyGoalProgress)

        val empty = InterviewProgress(0, 0, weeklyGoal = 0, recentScores = emptyList())
        assertNull(empty.averageScore)
        assertEquals(0f, empty.weeklyGoalProgress)
    }

    @Test
    fun `first name ignores surrounding whitespace`() {
        assertEquals("Deniz", UserSummary("  Deniz Kaya ", "", "", 0).firstName)
        assertEquals("Cher", UserSummary("Cher", "", "", 0).firstName)
    }
}
