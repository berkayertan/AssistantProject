package com.careerassistant.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.careerassistant.core.database.entity.InterviewMessageEntity
import com.careerassistant.core.database.entity.InterviewSessionEntity
import com.careerassistant.core.database.model.InterviewSessionSummaryRow
import com.careerassistant.core.database.model.InterviewSessionWithMessages
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface InterviewDao {

    @Query("SELECT * FROM interview_sessions ORDER BY started_at DESC")
    fun observeSessions(): Flow<List<InterviewSessionEntity>>

    /** Finished sessions, most recently completed first. */
    @Query("SELECT * FROM interview_sessions WHERE completed_at IS NOT NULL ORDER BY completed_at DESC")
    fun observeCompletedSessions(): Flow<List<InterviewSessionEntity>>

    @Transaction
    @Query("SELECT * FROM interview_sessions WHERE id = :id")
    fun observeSessionWithMessages(id: Long): Flow<InterviewSessionWithMessages?>

    /** Sessions with how many answers were evaluated, most recently started first. */
    @Query(
        """
        SELECT s.*,
            (SELECT COUNT(*) FROM interview_messages m WHERE m.session_id = s.id AND m.role = 'Feedback') AS answered_count,
            j.title AS job_title, j.company AS job_company
        FROM interview_sessions s
        LEFT JOIN job_descriptions j ON j.id = s.job_description_id
        ORDER BY s.started_at DESC, s.id DESC
        """,
    )
    fun observeSessionSummaries(): Flow<List<InterviewSessionSummaryRow>>

    @Upsert
    suspend fun upsertSession(session: InterviewSessionEntity): Long

    @Query("UPDATE interview_sessions SET completed_at = :completedAt, overall_score = :overallScore WHERE id = :id")
    suspend fun completeSession(id: Long, completedAt: Instant, overallScore: Int?)

    @Insert
    suspend fun insertMessages(messages: List<InterviewMessageEntity>)

    @Insert
    suspend fun insertMessage(message: InterviewMessageEntity): Long

    /** Deletes the session and all of its messages (cascade). */
    @Query("DELETE FROM interview_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM interview_sessions")
    suspend fun deleteAll()
}
