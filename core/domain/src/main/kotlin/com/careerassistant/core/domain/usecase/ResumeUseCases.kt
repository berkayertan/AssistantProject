package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.cv.CvChecker
import com.careerassistant.core.domain.cv.CvReviewMerger
import com.careerassistant.core.domain.cv.CvTextParser
import com.careerassistant.core.domain.cv.TargetRole
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvReviewRequest
import com.careerassistant.core.domain.model.CvSection
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.ResumeField
import com.careerassistant.core.domain.model.ResumeOverview
import com.careerassistant.core.domain.model.ResumeValidator
import com.careerassistant.core.domain.model.SaveResult
import com.careerassistant.core.domain.repository.AiRepository
import com.careerassistant.core.domain.repository.CvDocumentReader
import com.careerassistant.core.domain.repository.CvTextRecognizer
import com.careerassistant.core.domain.repository.PdfReadResult
import com.careerassistant.core.domain.repository.ProfileRepository
import com.careerassistant.core.domain.repository.ResumeRepository
import com.careerassistant.core.domain.repository.UserDataRepository
import com.careerassistant.core.common.dispatchers.AppDispatcher
import com.careerassistant.core.common.dispatchers.Dispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject

class ObserveResumesUseCase @Inject constructor(private val repository: ResumeRepository) {
    operator fun invoke(): Flow<List<ResumeOverview>> = repository.observeResumes()
}

class ObserveResumeUseCase @Inject constructor(private val repository: ResumeRepository) {
    operator fun invoke(id: Long): Flow<Resume?> = repository.observeResume(id)
}

class ObserveCvAnalysisUseCase @Inject constructor(private val repository: ResumeRepository) {
    operator fun invoke(resumeId: Long): Flow<CvAnalysis?> = repository.observeLatestAnalysis(resumeId)
}

class SetPrimaryResumeUseCase @Inject constructor(private val repository: ResumeRepository) {
    suspend operator fun invoke(id: Long) = repository.setPrimary(id)
}

class DeleteResumeUseCase @Inject constructor(private val repository: ResumeRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteResume(id)
}

class UpdateResumeUseCase @Inject constructor(private val repository: ResumeRepository) {
    suspend operator fun invoke(id: Long, title: String, content: ResumeContent): SaveResult<ResumeField> {
        val errors: Map<ResumeField, FieldError> = ResumeValidator.validate(title, content)
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        repository.updateResume(id, title.trim(), content.trimmed())
        return SaveResult.Saved
    }

    private fun ResumeContent.trimmed() = copy(
        fullName = fullName.trim(),
        email = email.trim(),
        phone = phone.trim(),
        summary = summary.trim(),
        skills = skills.filter { it.name.isNotBlank() }.map { it.copy(name = it.name.trim()) },
        projects = projects.map(String::trim).filter(String::isNotEmpty),
        certifications = certifications.map(String::trim).filter(String::isNotEmpty),
        languages = languages.map(String::trim).filter(String::isNotEmpty),
    )
}

/** Outcome of importing a CV. Everything except [Imported] leaves storage unchanged. */
sealed interface CvImportResult {
    /** [missingSections] lists sections the parser could not find, to prompt a review. */
    data class Imported(
        val resumeId: Long,
        val missingSections: Set<CvSection>,
        /** The text came from OCR on a scanned PDF, so it is worth checking carefully. */
        val usedOcr: Boolean = false,
    ) : CvImportResult
    data class NeedsOcr(val fileName: String?) : CvImportResult
    data object PasswordProtected : CvImportResult
    data class TooLarge(val maxMegabytes: Int) : CvImportResult
    data object Unreadable : CvImportResult

    /** Pasted text too short to be a CV. */
    data class TooLittleText(val minCharacters: Int) : CvImportResult
}

/** Reads a CV (PDF or pasted text), extracts its fields and stores it. */
class ImportCvUseCase @Inject constructor(
    private val reader: CvDocumentReader,
    private val recognizer: CvTextRecognizer,
    private val repository: ResumeRepository,
    @param:Dispatcher(AppDispatcher.Default) private val defaultDispatcher: CoroutineDispatcher,
) {
    suspend fun fromPdf(uri: String): CvImportResult = when (val read = reader.readPdf(uri)) {
        is PdfReadResult.Text -> store(read.text, sourceFileName = read.fileName)
        // A scan: recognise the text on the device; only if that fails too is the user asked for text.
        is PdfReadResult.NeedsOcr -> {
            val text = recognizer.recognizePdf(uri)?.trim()
            if (text != null && text.length >= MIN_TEXT_LENGTH) {
                store(text, sourceFileName = read.fileName, usedOcr = true)
            } else {
                CvImportResult.NeedsOcr(read.fileName)
            }
        }
        PdfReadResult.PasswordProtected -> CvImportResult.PasswordProtected
        is PdfReadResult.TooLarge -> CvImportResult.TooLarge(read.maxMegabytes)
        PdfReadResult.Unreadable -> CvImportResult.Unreadable
    }

    suspend fun fromText(text: String): CvImportResult {
        if (text.trim().length < MIN_TEXT_LENGTH) return CvImportResult.TooLittleText(MIN_TEXT_LENGTH)
        return store(text.trim(), sourceFileName = null)
    }

    private suspend fun store(text: String, sourceFileName: String?, usedOcr: Boolean = false): CvImportResult {
        // Parsing runs many regexes over the whole CV: keep it off the main thread.
        val parsed = withContext(defaultDispatcher) { CvTextParser.parse(text) }
        val title = sourceFileName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
            ?: parsed.content.fullName.takeIf { it.isNotBlank() }?.let { "$it CV" }
            ?: DEFAULT_TITLE
        val id = repository.createResume(title, sourceFileName, text, parsed.content)
        return CvImportResult.Imported(id, parsed.missingSections, usedOcr)
    }

    companion object {
        const val MIN_TEXT_LENGTH = 200
        const val DEFAULT_TITLE = "My CV"
    }
}

/** Imports the bundled sample CV through the same path as pasted text. */
class ImportSampleCvUseCase @Inject constructor(
    private val userData: UserDataRepository,
    private val importCv: ImportCvUseCase,
) {
    suspend operator fun invoke(): CvImportResult = importCv.fromText(userData.sampleCvText())
}

/** Result of analysing a CV: always a stored analysis, plus why the AI part was skipped, if it was. */
data class CvAnalysisOutcome(
    val analysis: CvAnalysis,
    /** Set when the AI review failed and [analysis] is the on-device check alone. */
    val aiError: AiError?,
)

/**
 * Reviews a CV and stores the result. The on-device check always runs first; the AI then
 * reviews the CV with that check as context, and the two are merged. If the AI fails,
 * the on-device result is stored on its own, so the user always gets feedback.
 *
 * The target role comes from the profile (see [TargetRole]).
 */
class AnalyzeCvUseCase @Inject constructor(
    private val resumeRepository: ResumeRepository,
    private val profileRepository: ProfileRepository,
    private val aiRepository: AiRepository,
    private val clock: Clock,
    @param:Dispatcher(AppDispatcher.Default) private val defaultDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(resumeId: Long): CvAnalysisOutcome? {
        val resume = resumeRepository.observeResume(resumeId).first() ?: return null
        val profile = profileRepository.observeProfile().first()
        val role = TargetRole.resolve(profile, resume)
        val check = withContext(defaultDispatcher) { CvChecker.analyze(resume, role, clock.instant()) }
        var aiError: AiError? = null
        val analysis = try {
            CvReviewMerger.merge(check, aiRepository.reviewCv(CvReviewRequest(resume, role, profile, check)))
        } catch (e: AiException) {
            aiError = e.error
            check
        }
        val id = resumeRepository.saveAnalysis(analysis)
        return CvAnalysisOutcome(analysis.copy(id = id), aiError)
    }
}
