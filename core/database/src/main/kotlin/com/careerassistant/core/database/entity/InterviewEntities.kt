@file:UseSerializers(InstantSerializer::class, LocalDateSerializer::class)

package com.careerassistant.core.database.entity

import com.careerassistant.core.database.converter.InstantSerializer
import com.careerassistant.core.database.converter.LocalDateSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Serializable
@Entity(
    tableName = "interview_sessions",
    foreignKeys = [
        ForeignKey(JobDescriptionEntity::class, ["id"], ["job_description_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("job_description_id"), Index("completed_at")],
)
data class InterviewSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "interview_type") val interviewType: String,
    val difficulty: String,
    @ColumnInfo(name = "job_description_id") val jobDescriptionId: Long?,
    @ColumnInfo(name = "started_at") val startedAt: Instant,
    @ColumnInfo(name = "completed_at") val completedAt: Instant?,
    @ColumnInfo(name = "overall_score") val overallScore: Int?,
)

/** One turn of an interview: a question, the user's answer or the AI's evaluation. */
@Serializable
@Entity(
    tableName = "interview_messages",
    foreignKeys = [
        ForeignKey(InterviewSessionEntity::class, ["id"], ["session_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("session_id")],
)
data class InterviewMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    val role: String,
    val content: String,
    val score: Int?,
    val strengths: List<String>,
    val weaknesses: List<String>,
    @ColumnInfo(name = "improved_answer") val improvedAnswer: String?,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
)
