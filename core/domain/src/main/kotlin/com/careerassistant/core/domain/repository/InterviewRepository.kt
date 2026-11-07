package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewMessage
import com.careerassistant.core.domain.model.InterviewProgress
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.model.InterviewSessionSummary
import com.careerassistant.core.domain.model.InterviewType
import kotlinx.coroutines.flow.Flow

/** Interview practice sessions. */
interface InterviewRepository {
    /** Practice statistics for the home screen, derived from completed sessions. */
    fun observeProgress(): Flow<InterviewProgress>

    /** Most recently started first. */
    fun observeSessions(): Flow<List<InterviewSessionSummary>>

    fun observeSession(id: Long): Flow<InterviewSession?>

    /** Starts a session with its first question, optionally tailored to a saved posting; returns its id. */
    suspend fun createSession(
        type: InterviewType,
        difficulty: InterviewDifficulty,
        jobDescriptionId: Long?,
        firstQuestion: InterviewMessage,
    ): Long

    /** Appends messages to a session, in order and atomically. */
    suspend fun addMessages(sessionId: Long, messages: List<InterviewMessage>)

    suspend fun completeSession(id: Long, overallScore: Int?)

    suspend fun deleteSession(id: Long)
}
