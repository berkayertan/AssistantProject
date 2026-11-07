package com.careerassistant.core.data.repository

import com.careerassistant.core.data.mapper.toDomain
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.database.dao.JobApplicationDao
import com.careerassistant.core.database.transaction.TransactionRunner
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.JobApplication
import com.careerassistant.core.domain.repository.ApplicationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

internal class OfflineApplicationRepository @Inject constructor(
    private val dao: JobApplicationDao,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : ApplicationRepository {

    override fun observeApplications(): Flow<List<JobApplication>> =
        dao.observeApplications().map { rows -> rows.map { it.toDomain() } }

    override fun observeApplication(id: Long): Flow<JobApplication?> =
        dao.observeApplication(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun saveApplication(id: Long?, details: ApplicationDetails): Long = transaction {
        val now = clock.instant()
        val existing = id?.let { dao.getApplication(it) }
        if (existing == null) {
            dao.upsertApplication(details.toEntity(id = 0, createdAt = now, updatedAt = now))
        } else {
            dao.upsertApplication(
                details.toEntity(
                    id = existing.id,
                    createdAt = existing.createdAt,
                    updatedAt = now,
                    jobDescriptionId = existing.jobDescriptionId,
                ),
            )
            existing.id
        }
    }

    override suspend fun deleteApplication(id: Long) = dao.deleteApplication(id)
}
