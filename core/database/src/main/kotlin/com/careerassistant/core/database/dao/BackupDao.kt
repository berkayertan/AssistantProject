package com.careerassistant.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

/** Reads and replaces whole tables, for backup and restore. Run inside one transaction. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM user_profile") suspend fun profiles(): List<UserProfileEntity>
    @Query("SELECT * FROM resumes") suspend fun resumes(): List<ResumeEntity>
    @Query("SELECT * FROM work_experiences") suspend fun experiences(): List<WorkExperienceEntity>
    @Query("SELECT * FROM education") suspend fun education(): List<EducationEntity>
    @Query("SELECT * FROM skills") suspend fun skills(): List<SkillEntity>
    @Query("SELECT * FROM cv_analyses") suspend fun cvAnalyses(): List<CvAnalysisEntity>
    @Query("SELECT * FROM job_descriptions") suspend fun jobDescriptions(): List<JobDescriptionEntity>
    @Query("SELECT * FROM job_matches") suspend fun jobMatches(): List<JobMatchEntity>
    @Query("SELECT * FROM interview_sessions") suspend fun interviewSessions(): List<InterviewSessionEntity>
    @Query("SELECT * FROM interview_messages") suspend fun interviewMessages(): List<InterviewMessageEntity>
    @Query("SELECT * FROM cover_letters") suspend fun coverLetters(): List<CoverLetterEntity>
    @Query("SELECT * FROM job_applications") suspend fun applications(): List<JobApplicationEntity>

    // Children first, so foreign keys never point at a deleted row.
    @Query("DELETE FROM interview_messages") suspend fun clearInterviewMessages()
    @Query("DELETE FROM interview_sessions") suspend fun clearInterviewSessions()
    @Query("DELETE FROM cover_letters") suspend fun clearCoverLetters()
    @Query("DELETE FROM job_applications") suspend fun clearApplications()
    @Query("DELETE FROM job_matches") suspend fun clearJobMatches()
    @Query("DELETE FROM job_descriptions") suspend fun clearJobDescriptions()
    @Query("DELETE FROM cv_analyses") suspend fun clearCvAnalyses()
    @Query("DELETE FROM skills") suspend fun clearSkills()
    @Query("DELETE FROM education") suspend fun clearEducation()
    @Query("DELETE FROM work_experiences") suspend fun clearExperiences()
    @Query("DELETE FROM resumes") suspend fun clearResumes()
    @Query("DELETE FROM user_profile") suspend fun clearProfiles()

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertProfiles(rows: List<UserProfileEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertResumes(rows: List<ResumeEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertExperiences(rows: List<WorkExperienceEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertEducation(rows: List<EducationEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSkills(rows: List<SkillEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCvAnalyses(rows: List<CvAnalysisEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertJobDescriptions(rows: List<JobDescriptionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertJobMatches(rows: List<JobMatchEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertInterviewSessions(rows: List<InterviewSessionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertInterviewMessages(rows: List<InterviewMessageEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCoverLetters(rows: List<CoverLetterEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertApplications(rows: List<JobApplicationEntity>)
}
