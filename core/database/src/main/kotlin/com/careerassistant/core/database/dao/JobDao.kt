package com.careerassistant.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.careerassistant.core.database.entity.JobDescriptionEntity
import com.careerassistant.core.database.entity.JobMatchEntity
import com.careerassistant.core.database.model.JobMatchWithJobDescription
import kotlinx.coroutines.flow.Flow

@Dao
interface JobDescriptionDao {

    @Query("SELECT * FROM job_descriptions ORDER BY created_at DESC")
    fun observeJobDescriptions(): Flow<List<JobDescriptionEntity>>

    @Query("SELECT * FROM job_descriptions WHERE id = :id")
    suspend fun getJobDescription(id: Long): JobDescriptionEntity?

    @Upsert
    suspend fun upsertJobDescription(jobDescription: JobDescriptionEntity): Long

    /** Deleting a job description also deletes its match results (cascade). */
    @Query("DELETE FROM job_descriptions WHERE id = :id")
    suspend fun deleteJobDescription(id: Long)

    @Query("DELETE FROM job_descriptions")
    suspend fun deleteAll()
}

@Dao
interface JobMatchDao {

    @Transaction
    @Query("SELECT * FROM job_matches ORDER BY created_at DESC, id DESC")
    fun observeMatches(): Flow<List<JobMatchWithJobDescription>>

    @Transaction
    @Query("SELECT * FROM job_matches ORDER BY created_at DESC LIMIT :limit")
    fun observeRecentMatches(limit: Int): Flow<List<JobMatchWithJobDescription>>

    @Query("SELECT * FROM job_matches WHERE id = :id")
    suspend fun getMatch(id: Long): JobMatchEntity?

    @Transaction
    @Query("SELECT * FROM job_matches WHERE job_description_id = :jobDescriptionId ORDER BY created_at DESC LIMIT 1")
    suspend fun getLatestMatchForJob(jobDescriptionId: Long): JobMatchWithJobDescription?

    @Transaction
    @Query("SELECT * FROM job_matches WHERE id = :id")
    fun observeMatch(id: Long): Flow<JobMatchWithJobDescription?>

    @Upsert
    suspend fun upsertMatch(match: JobMatchEntity): Long

    @Query("DELETE FROM job_matches WHERE id = :id")
    suspend fun deleteMatch(id: Long)
}
