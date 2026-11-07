package com.careerassistant.core.data.repository

import com.careerassistant.core.data.mapper.toDomain
import com.careerassistant.core.data.mapper.toEntity
import com.careerassistant.core.data.mapper.toResumeEntity
import com.careerassistant.core.data.mapper.withContent
import com.careerassistant.core.database.dao.ResumeDao
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.transaction.TransactionRunner
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.ResumeOverview
import com.careerassistant.core.domain.repository.ResumeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

internal class OfflineResumeRepository @Inject constructor(
    private val dao: ResumeDao,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : ResumeRepository {

    override fun observeResumes(): Flow<List<ResumeOverview>> =
        dao.observeResumeOverviews().map { rows -> rows.map { it.toDomain() } }

    override fun observeResume(id: Long): Flow<Resume?> =
        dao.observeResume(id).map { it?.toDomain() }.distinctUntilChanged()

    override fun observeLatestAnalysis(resumeId: Long): Flow<CvAnalysis?> =
        dao.observeLatestAnalysis(resumeId).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun createResume(
        title: String,
        sourceFileName: String?,
        rawText: String,
        content: ResumeContent,
    ): Long = transaction {
        val now = clock.instant()
        val blank = ResumeEntity(
            title = title,
            sourceFileName = sourceFileName,
            rawText = rawText,
            fullName = "",
            email = "",
            phone = "",
            summary = "",
            projects = emptyList(),
            certifications = emptyList(),
            languages = emptyList(),
            isPrimary = !dao.hasPrimary(),
            createdAt = now,
            updatedAt = now,
        )
        val id = dao.upsertResume(blank.withContent(title, content, updatedAt = now))
        insertEntries(id, content)
        id
    }

    override suspend fun updateResume(id: Long, title: String, content: ResumeContent) = transaction {
        val existing = dao.getResume(id) ?: return@transaction
        dao.upsertResume(existing.withContent(title, content, updatedAt = clock.instant()))
        dao.deleteExperiences(id)
        dao.deleteEducation(id)
        dao.deleteSkills(id)
        insertEntries(id, content)
    }

    override suspend fun setPrimary(id: Long) = dao.setPrimary(id)

    override suspend fun deleteResume(id: Long) = transaction {
        val wasPrimary = dao.getResume(id)?.isPrimary == true
        dao.deleteResume(id)
        if (wasPrimary) dao.mostRecentId()?.let { dao.setPrimary(it) }
    }

    override suspend fun saveAnalysis(analysis: CvAnalysis): Long = dao.insertAnalysis(analysis.copy(id = 0).toEntity())

    private suspend fun insertEntries(resumeId: Long, content: ResumeContent) {
        dao.insertExperiences(content.experiences.map { it.toResumeEntity(resumeId) })
        dao.insertEducation(content.education.map { it.toResumeEntity(resumeId) })
        dao.insertSkills(content.skills.map { it.toResumeEntity(resumeId) })
    }
}
