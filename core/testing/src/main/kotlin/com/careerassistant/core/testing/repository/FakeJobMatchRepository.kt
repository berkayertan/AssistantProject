package com.careerassistant.core.testing.repository

import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewMessage
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.model.InterviewSessionSummary
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.repository.InterviewRepository
import com.careerassistant.core.domain.repository.JobMatchRepository
import com.careerassistant.core.testing.TEST_NOW
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [JobMatchRepository]; saved matches get increasing ids. */
class FakeJobMatchRepository : JobMatchRepository {
    companion object {
        const val JOB_ID_OFFSET = 1_000L
    }

    val matches = MutableStateFlow<List<JobMatch>>(emptyList())
    private var nextId = 1L

    /** When set, saving throws it, to exercise error handling. */
    var failWrites: Exception? = null

    override fun observeMatches(): Flow<List<JobMatch>> =
        matches.map { list -> list.sortedWith(compareByDescending<JobMatch> { it.createdAt }.thenByDescending { it.id }) }

    override fun observeMatch(id: Long): Flow<JobMatch?> = matches.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun saveMatch(match: JobMatch): Long {
        failWrites?.let { throw it }
        val id = nextId++
        // Postings get their own ids, offset so tests can't mix them up with match ids.
        matches.update { it + match.copy(id = id, jobDescriptionId = id + JOB_ID_OFFSET) }
        return id
    }

    override suspend fun findMatchForJob(jobDescriptionId: Long): JobMatch? =
        matches.value.filter { it.jobDescriptionId == jobDescriptionId }.maxByOrNull { it.createdAt }

    override suspend fun deleteMatch(id: Long) {
        matches.update { list -> list.filterNot { it.id == id } }
    }
}

/** In-memory interview sessions; progress is set directly through [progress]. */
class FakeInterviewRepository(initial: InterviewProgress = InterviewProgress.None) : InterviewRepository {
    val progress = MutableStateFlow(initial)
    val sessions = MutableStateFlow<List<InterviewSession>>(emptyList())
    private var nextId = 1L

    override fun observeProgress(): Flow<InterviewProgress> = progress

    override fun observeSessions(): Flow<List<InterviewSessionSummary>> = sessions.map { list ->
        list.sortedByDescending { it.startedAt }.map {
            InterviewSessionSummary(it.id, it.type, it.difficulty, it.startedAt, it.completedAt, it.overallScore, it.answeredCount)
        }
    }

    override fun observeSession(id: Long): Flow<InterviewSession?> = sessions.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun createSession(
        type: InterviewType,
        difficulty: InterviewDifficulty,
        jobDescriptionId: Long?,
        firstQuestion: InterviewMessage,
    ): Long {
        val id = nextId++
        val messages = listOf(firstQuestion.copy(id = nextId++))
        sessions.update { it + InterviewSession(id, type, difficulty, firstQuestion.createdAt, null, null, messages, jobDescriptionId) }
        return id
    }

    override suspend fun addMessages(sessionId: Long, messages: List<InterviewMessage>) {
        sessions.update { list ->
            list.map { s -> if (s.id == sessionId) s.copy(messages = s.messages + messages.map { it.copy(id = nextId++) }) else s }
        }
    }

    override suspend fun completeSession(id: Long, overallScore: Int?) {
        sessions.update { list -> list.map { if (it.id == id) it.copy(completedAt = TEST_NOW, overallScore = overallScore) else it } }
    }

    override suspend fun deleteSession(id: Long) {
        sessions.update { list -> list.filterNot { it.id == id } }
    }
}
