package com.careerassistant.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.careerassistant.core.database.converter.Converters
import com.careerassistant.core.database.dao.BackupDao
import com.careerassistant.core.database.dao.CoverLetterDao
import com.careerassistant.core.database.dao.InterviewDao
import com.careerassistant.core.database.dao.JobApplicationDao
import com.careerassistant.core.database.dao.JobDescriptionDao
import com.careerassistant.core.database.dao.JobMatchDao
import com.careerassistant.core.database.dao.ResumeDao
import com.careerassistant.core.database.dao.UserProfileDao
import com.careerassistant.core.database.entity.CoverLetterEntity
import com.careerassistant.core.database.entity.CvAnalysisEntity
import com.careerassistant.core.database.entity.EducationEntity
import com.careerassistant.core.database.entity.InterviewMessageEntity
import com.careerassistant.core.database.entity.InterviewSessionEntity
import com.careerassistant.core.database.entity.JobApplicationEntity
import com.careerassistant.core.database.entity.JobDescriptionEntity
import com.careerassistant.core.database.entity.JobMatchEntity
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity

/**
 * The app's single on-device database. When changing the schema, bump [VERSION] and add
 * an `AutoMigration` here for additive changes, or a hand-written migration to
 * [DatabaseMigrations] for anything Room can't infer (renames, data moves). The exported
 * schema JSON in `core/database/schemas` is what the migration tests check against.
 */
@Database(
    entities = [
        UserProfileEntity::class,
        ResumeEntity::class,
        WorkExperienceEntity::class,
        EducationEntity::class,
        SkillEntity::class,
        JobDescriptionEntity::class,
        JobMatchEntity::class,
        InterviewSessionEntity::class,
        InterviewMessageEntity::class,
        CoverLetterEntity::class,
        JobApplicationEntity::class,
        CvAnalysisEntity::class,
    ],
    version = CareerDatabase.VERSION,
    exportSchema = true,
    autoMigrations = [
        // 2: adds cv_analyses. A new table needs no hand-written SQL.
        AutoMigration(from = 1, to = 2),
        // 3: adds AI summary/strengths to cv_analyses and the analysis source to job_matches.
        AutoMigration(from = 2, to = 3),
    ],
)
@TypeConverters(Converters::class)
abstract class CareerDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun resumeDao(): ResumeDao
    abstract fun jobDescriptionDao(): JobDescriptionDao
    abstract fun jobMatchDao(): JobMatchDao
    abstract fun interviewDao(): InterviewDao
    abstract fun coverLetterDao(): CoverLetterDao
    abstract fun jobApplicationDao(): JobApplicationDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val VERSION = 3
        const val NAME = "career_assistant.db"
    }
}
