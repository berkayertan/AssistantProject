package com.careerassistant.core.data.repository

import com.careerassistant.core.data.mapper.toDomain
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.database.dao.InterviewDao
import com.careerassistant.core.database.entity.InterviewSessionEntity
import com.careerassistant.core.database.transaction.TransactionRunner
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewMessage
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.model.InterviewSessionSummary
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.domain.repository.InterviewRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/** Interview practice statistics from the sessions the user has completed. */
internal class OfflineInterviewRepository @Inject constructor(
    private val dao: InterviewDao,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : InterviewRepository {

    override fun observeSessions(): Flow<List<InterviewSessionSummary>> =
        dao.observeSessionSummaries().map { rows -> rows.map { it.toDomain() } }

    override fun observeSession(id: Long): Flow<InterviewSession?> =
        dao.observeSessionWithMessages(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun createSession(
        type: InterviewType,
        difficulty: InterviewDifficulty,
        jobDescriptionId: Long?,
        firstQuestion: InterviewMessage,
    ): Long =
        transaction {
            val id = dao.upsertSession(
                InterviewSessionEntity(
                    interviewType = type.name,
                    difficulty = difficulty.name,
                    jobDescriptionId = jobDescriptionId,
                    startedAt = clock.instant(),
                    completedAt = null,
                    overallScore = null,
                ),
            )
            dao.insertMessage(firstQuestion.toEntity(id))
            id
        }

    override suspend fun addMessages(sessionId: Long, messages: List<InterviewMessage>) =
        dao.insertMessages(messages.map { it.toEntity(sessionId) })

    override suspend fun completeSession(id: Long, overallScore: Int?) = dao.completeSession(id, clock.instant(), overallScore)

    override suspend fun deleteSession(id: Long) = dao.deleteSession(id)

    override fun observeProgress(): Flow<InterviewProgress> = dao.observeCompletedSessions()
        .map { sessions ->
            // Weeks start on Monday, in the user's time zone.
            val weekStart = LocalDate.now(clock)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay(clock.zone)
                .toInstant()
            val completedAt = sessions.mapNotNull { it.completedAt }
            InterviewProgress(
                completedSessions = sessions.size,
                sessionsThisWeek = completedAt.count { !it.isBefore(weekStart) },
                weeklyGoal = InterviewProgress.DEFAULT_WEEKLY_GOAL,
                // Sessions arrive newest first; the chart wants oldest first.
                recentScores = sessions.mapNotNull { it.overallScore }
                    .take(InterviewProgress.MAX_RECENT_SCORES)
                    .reversed(),
            )
        }
        .distinctUntilChanged()
}
