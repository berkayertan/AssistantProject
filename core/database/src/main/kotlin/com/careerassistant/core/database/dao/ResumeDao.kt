package com.careerassistant.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.careerassistant.core.database.entity.CvAnalysisEntity
import com.careerassistant.core.database.entity.EducationEntity
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.database.model.ResumeOverviewRow
import com.careerassistant.core.database.model.ResumeWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface ResumeDao {

    @Query("SELECT * FROM resumes ORDER BY updated_at DESC")
    fun observeResumes(): Flow<List<ResumeEntity>>

    /** Primary first, then most recently updated, each with its latest analysis score. */
    @Query(
        """
        SELECT r.*, (
            SELECT a.overall_score FROM cv_analyses a
            WHERE a.resume_id = r.id ORDER BY a.created_at DESC, a.id DESC LIMIT 1
        ) AS latest_score
        FROM resumes r
        ORDER BY r.is_primary DESC, r.updated_at DESC, r.id DESC
        """,
    )
    fun observeResumeOverviews(): Flow<List<ResumeOverviewRow>>

    @Transaction
    @Query("SELECT * FROM resumes WHERE id = :id")
    fun observeResume(id: Long): Flow<ResumeWithDetails?>

    @Transaction
    @Query("SELECT * FROM resumes WHERE is_primary = 1 LIMIT 1")
    fun observePrimaryResume(): Flow<ResumeWithDetails?>

    @Query("SELECT * FROM resumes WHERE id = :id")
    suspend fun getResume(id: Long): ResumeEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM resumes WHERE is_primary = 1)")
    suspend fun hasPrimary(): Boolean

    @Query("SELECT id FROM resumes ORDER BY updated_at DESC, id DESC LIMIT 1")
    suspend fun mostRecentId(): Long?

    @Upsert
    suspend fun upsertResume(resume: ResumeEntity): Long

    @Query("UPDATE resumes SET is_primary = (id = :id)")
    suspend fun setPrimary(id: Long)

    /** Deletes the resume and, through cascading foreign keys, its entries and analyses. */
    @Query("DELETE FROM resumes WHERE id = :id")
    suspend fun deleteResume(id: Long)

    @Query("DELETE FROM resumes")
    suspend fun deleteAll()

    // Entries extracted from a resume. They are replaced as a whole when the resume is saved.

    @Insert
    suspend fun insertExperiences(experiences: List<WorkExperienceEntity>)

    @Insert
    suspend fun insertEducation(education: List<EducationEntity>)

    @Insert
    suspend fun insertSkills(skills: List<SkillEntity>)

    @Query("DELETE FROM work_experiences WHERE resume_id = :resumeId")
    suspend fun deleteExperiences(resumeId: Long)

    @Query("DELETE FROM education WHERE resume_id = :resumeId")
    suspend fun deleteEducation(resumeId: Long)

    @Query("DELETE FROM skills WHERE resume_id = :resumeId")
    suspend fun deleteSkills(resumeId: Long)

    // Analyses

    @Insert
    suspend fun insertAnalysis(analysis: CvAnalysisEntity): Long

    @Query("SELECT * FROM cv_analyses WHERE resume_id = :resumeId ORDER BY created_at DESC, id DESC LIMIT 1")
    fun observeLatestAnalysis(resumeId: Long): Flow<CvAnalysisEntity?>
}
