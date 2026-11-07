package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.JobApplication
import kotlinx.coroutines.flow.Flow

interface ApplicationRepository {
    /** All applications, most recently updated first. */
    fun observeApplications(): Flow<List<JobApplication>>

    fun observeApplication(id: Long): Flow<JobApplication?>

    /** Creates an application when [id] is null, otherwise updates it. Returns its id. */
    suspend fun saveApplication(id: Long?, details: ApplicationDetails): Long

    suspend fun deleteApplication(id: Long)
}
