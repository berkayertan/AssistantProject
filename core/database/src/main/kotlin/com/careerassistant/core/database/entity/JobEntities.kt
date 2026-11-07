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
@Entity(tableName = "job_descriptions", indices = [Index("created_at")])
data class JobDescriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val company: String,
    val location: String,
    val description: String,
    @ColumnInfo(name = "source_url") val sourceUrl: String?,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
)

/** Result of comparing a resume with a job description. */
@Serializable
@Entity(
    tableName = "job_matches",
    foreignKeys = [
        ForeignKey(JobDescriptionEntity::class, ["id"], ["job_description_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ResumeEntity::class, ["id"], ["resume_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("job_description_id"), Index("resume_id"), Index("created_at")],
)
data class JobMatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "job_description_id") val jobDescriptionId: Long,
    @ColumnInfo(name = "resume_id") val resumeId: Long?,
    @ColumnInfo(name = "match_score") val matchScore: Int,
    @ColumnInfo(name = "matching_skills") val matchingSkills: List<String>,
    @ColumnInfo(name = "missing_skills") val missingSkills: List<String>,
    @ColumnInfo(name = "relevant_experience") val relevantExperience: List<String>,
    @ColumnInfo(name = "missing_qualifications") val missingQualifications: List<String>,
    @ColumnInfo(name = "recommended_improvements") val recommendedImprovements: List<String>,
    @ColumnInfo(name = "interview_topics") val interviewTopics: List<String>,
    val explanation: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    /** Name of the analysis source, AI or demo AI (added in version 3). */
    @ColumnInfo(defaultValue = "Ai") val source: String = "Ai",
)
