package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.ResumeOverview
import kotlinx.coroutines.flow.Flow

/** Stored CVs and their analyses. */
interface ResumeRepository {
    /** Primary CV first, then most recently updated. */
    fun observeResumes(): Flow<List<ResumeOverview>>

    fun observeResume(id: Long): Flow<Resume?>

    fun observeLatestAnalysis(resumeId: Long): Flow<CvAnalysis?>

    /** Stores a new CV and returns its id. The first CV becomes the primary one. */
    suspend fun createResume(title: String, sourceFileName: String?, rawText: String, content: ResumeContent): Long

    /** Replaces the title and all structured content of an existing CV. */
    suspend fun updateResume(id: Long, title: String, content: ResumeContent)

    suspend fun setPrimary(id: Long)

    /** Deletes the CV and its analyses. If it was primary, the most recent other CV takes over. */
    suspend fun deleteResume(id: Long)

    suspend fun saveAnalysis(analysis: CvAnalysis): Long
}
