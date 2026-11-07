package com.careerassistant.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.careerassistant.core.database.entity.JobApplicationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JobApplicationDao {

    /** Most recently changed first, so the application the user just edited is on top. */
    @Query("SELECT * FROM job_applications ORDER BY updated_at DESC, id DESC")
    fun observeApplications(): Flow<List<JobApplicationEntity>>

    @Query("SELECT * FROM job_applications WHERE id = :id")
    fun observeApplication(id: Long): Flow<JobApplicationEntity?>

    @Query("SELECT * FROM job_applications WHERE id = :id")
    suspend fun getApplication(id: Long): JobApplicationEntity?

    @Upsert
    suspend fun upsertApplication(application: JobApplicationEntity): Long

    @Upsert
    suspend fun upsertApplications(applications: List<JobApplicationEntity>)

    @Query("DELETE FROM job_applications WHERE id = :id")
    suspend fun deleteApplication(id: Long)

    @Query("DELETE FROM job_applications")
    suspend fun deleteAll()
}
