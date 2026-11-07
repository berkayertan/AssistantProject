package com.careerassistant.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import com.careerassistant.core.database.entity.EducationEntity
import com.careerassistant.core.database.entity.InterviewMessageEntity
import com.careerassistant.core.database.entity.InterviewSessionEntity
import com.careerassistant.core.database.entity.JobDescriptionEntity
import com.careerassistant.core.database.entity.JobMatchEntity
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity

data class ProfileWithDetails(
    @Embedded val profile: UserProfileEntity,
    @Relation(parentColumn = "id", entityColumn = "profile_id")
    val experiences: List<WorkExperienceEntity>,
    @Relation(parentColumn = "id", entityColumn = "profile_id")
    val education: List<EducationEntity>,
    @Relation(parentColumn = "id", entityColumn = "profile_id")
    val skills: List<SkillEntity>,
)

data class ResumeWithDetails(
    @Embedded val resume: ResumeEntity,
    @Relation(parentColumn = "id", entityColumn = "resume_id")
    val experiences: List<WorkExperienceEntity>,
    @Relation(parentColumn = "id", entityColumn = "resume_id")
    val education: List<EducationEntity>,
    @Relation(parentColumn = "id", entityColumn = "resume_id")
    val skills: List<SkillEntity>,
)

data class JobMatchWithJobDescription(
    @Embedded val match: JobMatchEntity,
    @Relation(parentColumn = "job_description_id", entityColumn = "id")
    val jobDescription: JobDescriptionEntity,
)

data class InterviewSessionWithMessages(
    @Embedded val session: InterviewSessionEntity,
    @Relation(parentColumn = "id", entityColumn = "session_id")
    val messages: List<InterviewMessageEntity>,
    @Relation(parentColumn = "job_description_id", entityColumn = "id")
    val jobDescription: JobDescriptionEntity?,
)

/** An interview session plus how many of its answers were evaluated. */
data class InterviewSessionSummaryRow(
    @Embedded val session: InterviewSessionEntity,
    @ColumnInfo(name = "answered_count") val answeredCount: Int,
    @ColumnInfo(name = "job_title") val jobTitle: String?,
    @ColumnInfo(name = "job_company") val jobCompany: String?,
)

/** A resume plus the overall score of its most recent analysis. */
data class ResumeOverviewRow(
    @Embedded val resume: ResumeEntity,
    @ColumnInfo(name = "latest_score") val latestScore: Int?,
)

/** Projection for "applications per status" statistics. */
data class StatusCount(
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "count") val count: Int,
)
