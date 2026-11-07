package com.careerassistant.core.testing.repository

import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.ResumeOverview
import com.careerassistant.core.domain.repository.CvDocumentReader
import com.careerassistant.core.domain.repository.CvTextRecognizer
import com.careerassistant.core.domain.repository.PdfReadResult
import com.careerassistant.core.domain.repository.ResumeRepository
import com.careerassistant.core.testing.TEST_NOW
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant

/** In-memory [ResumeRepository] with the same primary-CV rules as the real one. */
class FakeResumeRepository(
    private val now: () -> Instant = { TEST_NOW },
) : ResumeRepository {

    val resumes = MutableStateFlow<List<Resume>>(emptyList())
    val analyses = MutableStateFlow<List<CvAnalysis>>(emptyList())
    private var nextId = 1L

    /** When set, every write throws it, to exercise error handling. */
    var failWrites: Exception? = null

    override fun observeResumes(): Flow<List<ResumeOverview>> = resumes.map { list ->
        list.sortedWith(compareByDescending<Resume> { it.isPrimary }.thenByDescending { it.updatedAt })
            .map { r ->
                ResumeOverview(r.id, r.title, r.sourceFileName, r.isPrimary, r.createdAt, r.updatedAt, latest(r.id)?.overallScore)
            }
    }

    override fun observeResume(id: Long): Flow<Resume?> = resumes.map { list -> list.firstOrNull { it.id == id } }

    override fun observeLatestAnalysis(resumeId: Long): Flow<CvAnalysis?> = analyses.map { latest(resumeId) }

    override suspend fun createResume(title: String, sourceFileName: String?, rawText: String, content: ResumeContent): Long {
        failWrites?.let { throw it }
        val id = nextId++
        val time = now()
        val isPrimary = resumes.value.none { it.isPrimary }
        resumes.update { it + Resume(id, title, sourceFileName, rawText, content, isPrimary, time, time) }
        return id
    }

    override suspend fun updateResume(id: Long, title: String, content: ResumeContent) {
        failWrites?.let { throw it }
        resumes.update { list ->
            list.map { if (it.id == id) it.copy(title = title, content = content, updatedAt = now().plusSeconds(1)) else it }
        }
    }

    override suspend fun setPrimary(id: Long) {
        resumes.update { list -> list.map { it.copy(isPrimary = it.id == id) } }
    }

    override suspend fun deleteResume(id: Long) {
        val wasPrimary = resumes.value.firstOrNull { it.id == id }?.isPrimary == true
        resumes.update { list -> list.filterNot { it.id == id } }
        analyses.update { list -> list.filterNot { it.resumeId == id } }
        if (wasPrimary) resumes.value.maxByOrNull { it.updatedAt }?.let { setPrimary(it.id) }
    }

    override suspend fun saveAnalysis(analysis: CvAnalysis): Long {
        failWrites?.let { throw it }
        val id = nextId++
        analyses.update { it + analysis.copy(id = id) }
        return id
    }

    private fun latest(resumeId: Long): CvAnalysis? =
        analyses.value.filter { it.resumeId == resumeId }.maxWithOrNull(compareBy<CvAnalysis> { it.createdAt }.thenBy { it.id })
}

/** Returns a fixed result for every PDF and records the URIs it was asked to read. */
class FakeCvDocumentReader(var result: PdfReadResult = PdfReadResult.Unreadable) : CvDocumentReader {
    val requestedUris = mutableListOf<String>()

    override suspend fun readPdf(uri: String): PdfReadResult {
        requestedUris += uri
        return result
    }
}

/** Returns [text] as the OCR result for every PDF. */
class FakeCvTextRecognizer(var text: String? = null) : CvTextRecognizer {
    override suspend fun recognizePdf(uri: String): String? = text
}
