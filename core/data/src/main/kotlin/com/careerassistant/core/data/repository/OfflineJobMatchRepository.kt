package com.careerassistant.core.data.repository

import com.careerassistant.core.data.mapper.toDomain
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.data.mapper.toJobDescriptionEntity
import com.careerassistant.core.database.dao.JobDescriptionDao
import com.careerassistant.core.database.dao.JobMatchDao
import com.careerassistant.core.database.transaction.TransactionRunner
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.repository.JobMatchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class OfflineJobMatchRepository @Inject constructor(
    private val jobDescriptionDao: JobDescriptionDao,
    private val jobMatchDao: JobMatchDao,
    private val transaction: TransactionRunner,
) : JobMatchRepository {

    override fun observeMatches(): Flow<List<JobMatch>> =
        jobMatchDao.observeMatches().map { rows -> rows.map { it.toDomain() } }

    override fun observeMatch(id: Long): Flow<JobMatch?> =
        jobMatchDao.observeMatch(id).map { it?.toDomain() }.distinctUntilChanged()

    /** Always stores a new posting: each saved match keeps the exact text it was made from. */
    override suspend fun saveMatch(match: JobMatch): Long = transaction {
        val jobDescriptionId = jobDescriptionDao.upsertJobDescription(match.toJobDescriptionEntity())
        jobMatchDao.upsertMatch(match.copy(id = 0).toEntity(jobDescriptionId))
    }

    override suspend fun findMatchForJob(jobDescriptionId: Long): JobMatch? =
        jobMatchDao.getLatestMatchForJob(jobDescriptionId)?.toDomain()

    /** Deleting the posting removes the match through the cascading foreign key. */
    override suspend fun deleteMatch(id: Long) = transaction {
        val match = jobMatchDao.getMatch(id) ?: return@transaction
        jobDescriptionDao.deleteJobDescription(match.jobDescriptionId)
    }
}
