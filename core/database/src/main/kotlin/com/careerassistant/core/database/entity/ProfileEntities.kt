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
import java.time.LocalDate

/** The single local user's profile. The app is single-user, so the row id is fixed. */
@Serializable
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Long = SINGLE_PROFILE_ID,
    @ColumnInfo(name = "full_name") val fullName: String,
    val headline: String,
    val email: String,
    val phone: String,
    val location: String,
    val summary: String,
    @ColumnInfo(name = "preferred_positions") val preferredPositions: List<String>,
    @ColumnInfo(name = "career_goals") val careerGoals: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant,
) {
    companion object {
        const val SINGLE_PROFILE_ID = 1L
    }
}

/*
 * Experience, education and skills belong either to the profile or to an imported
 * resume (exactly one of profile_id / resume_id is set). Both owners cascade deletes,
 * so removing a resume also removes the entries extracted from it.
 */

@Serializable
@Entity(
    tableName = "work_experiences",
    foreignKeys = [
        ForeignKey(UserProfileEntity::class, ["id"], ["profile_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ResumeEntity::class, ["id"], ["resume_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("profile_id"), Index("resume_id")],
)
data class WorkExperienceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "profile_id") val profileId: Long?,
    @ColumnInfo(name = "resume_id") val resumeId: Long?,
    val title: String,
    val company: String,
    val location: String,
    @ColumnInfo(name = "start_date") val startDate: LocalDate?,
    @ColumnInfo(name = "end_date") val endDate: LocalDate?,
    @ColumnInfo(name = "is_current") val isCurrent: Boolean,
    val description: String,
)

@Serializable
@Entity(
    tableName = "education",
    foreignKeys = [
        ForeignKey(UserProfileEntity::class, ["id"], ["profile_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ResumeEntity::class, ["id"], ["resume_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("profile_id"), Index("resume_id")],
)
data class EducationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "profile_id") val profileId: Long?,
    @ColumnInfo(name = "resume_id") val resumeId: Long?,
    val institution: String,
    val degree: String,
    @ColumnInfo(name = "field_of_study") val fieldOfStudy: String,
    @ColumnInfo(name = "start_date") val startDate: LocalDate?,
    @ColumnInfo(name = "end_date") val endDate: LocalDate?,
    val description: String,
)

@Serializable
@Entity(
    tableName = "skills",
    foreignKeys = [
        ForeignKey(UserProfileEntity::class, ["id"], ["profile_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ResumeEntity::class, ["id"], ["resume_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("profile_id"), Index("resume_id")],
)
data class SkillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "profile_id") val profileId: Long?,
    @ColumnInfo(name = "resume_id") val resumeId: Long?,
    val name: String,
    /** Name of a proficiency level, or null when unspecified. */
    val level: String?,
)
