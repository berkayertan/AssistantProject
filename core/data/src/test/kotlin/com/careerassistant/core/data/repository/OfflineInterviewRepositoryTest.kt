package com.careerassistant.core.data.repository

import app.cash.turbine.test
import com.careerassistant.core.data.PassThroughTransactionRunner
import com.careerassistant.core.database.dao.InterviewDao
import com.careerassistant.core.database.entity.InterviewSessionEntity
import com.careerassistant.core.domain.model.InterviewProgress
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class OfflineInterviewRepositoryTest {

    // Thursday 5 November 2026; the week started on Monday 2 November.
    private val now = Instant.parse("2026-11-05T10:00:00Z")
    private val dao = mockk<InterviewDao>()
    private val repository = OfflineInterviewRepository(dao, PassThroughTransactionRunner, Clock.fixed(now, ZoneOffset.UTC))

    private fun session(daysAgo: Long, score: Int?) = InterviewSessionEntity(
        interviewType = "AndroidDeveloper",
        difficulty = "Senior",
        jobDescriptionId = null,
        startedAt = now - Duration.ofDays(daysAgo),
        completedAt = now - Duration.ofDays(daysAgo),
        overallScore = score,
    )

    @Test
    fun `no sessions means no progress`() = runTest {
        every { dao.observeCompletedSessions() } returns flowOf(emptyList())
        repository.observeProgress().test {
            assertEquals(InterviewProgress.None, awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `counts this week's sessions and lists recent scores oldest first`() = runTest {
        // Newest first, as the DAO returns them.
        val sessions = listOf(session(0, 81), session(3, 74), session(5, null)) + (6L..12L).map { session(it, 50 + it.toInt()) }
        every { dao.observeCompletedSessions() } returns flowOf(sessions)

        repository.observeProgress().test {
            val progress = awaitItem()
            assertEquals(10, progress.completedSessions)
            assertEquals(2, progress.sessionsThisWeek)
            assertEquals(InterviewProgress.DEFAULT_WEEKLY_GOAL, progress.weeklyGoal)
            assertEquals(listOf(60, 59, 58, 57, 56, 74, 81), progress.recentScores)
            awaitComplete()
        }
    }
}
