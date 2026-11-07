package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.CoverLetter
import com.careerassistant.core.domain.model.CoverLetterField
import com.careerassistant.core.domain.model.CoverLetterInput
import com.careerassistant.core.domain.model.CoverLetterRequest
import com.careerassistant.core.domain.model.CoverLetterValidator
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.GeneratedCoverLetter
import com.careerassistant.core.domain.model.SaveResult
import com.careerassistant.core.domain.repository.AiRepository
import com.careerassistant.core.domain.repository.CoverLetterRepository
import com.careerassistant.core.domain.repository.ProfileRepository
import com.careerassistant.core.domain.repository.ResumeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.Clock
import javax.inject.Inject

class ObserveCoverLettersUseCase @Inject constructor(private val repository: CoverLetterRepository) {
    operator fun invoke(): Flow<List<CoverLetter>> = repository.observeCoverLetters()
}

class ObserveCoverLetterUseCase @Inject constructor(private val repository: CoverLetterRepository) {
    operator fun invoke(id: Long): Flow<CoverLetter?> = repository.observeCoverLetter(id)
}

class DeleteCoverLetterUseCase @Inject constructor(private val repository: CoverLetterRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteCoverLetter(id)
}

sealed interface CoverLetterGeneration {
    data class Generated(val letter: GeneratedCoverLetter) : CoverLetterGeneration
    data class Invalid(val errors: Map<CoverLetterField, FieldError>) : CoverLetterGeneration
    data object ResumeNotFound : CoverLetterGeneration
    data class Failed(val error: AiError) : CoverLetterGeneration
}

/** Drafts a letter from a CV and the job details. Nothing is stored until the user saves. */
class GenerateCoverLetterUseCase @Inject constructor(
    private val resumeRepository: ResumeRepository,
    private val profileRepository: ProfileRepository,
    private val aiRepository: AiRepository,
) {
    suspend operator fun invoke(resumeId: Long, input: CoverLetterInput): CoverLetterGeneration {
        val clean = input.copy(
            companyName = input.companyName.trim(),
            positionTitle = input.positionTitle.trim(),
            jobDescription = input.jobDescription.trim(),
        )
        val errors = CoverLetterValidator.validateInput(clean)
        if (errors.isNotEmpty()) return CoverLetterGeneration.Invalid(errors)
        val resume = resumeRepository.observeResume(resumeId).first() ?: return CoverLetterGeneration.ResumeNotFound
        return try {
            val profile = profileRepository.observeProfile().first()
            CoverLetterGeneration.Generated(aiRepository.writeCoverLetter(CoverLetterRequest(resume, profile, clean)))
        } catch (e: AiException) {
            CoverLetterGeneration.Failed(e.error)
        }
    }
}

/** Saves a new letter ([id] null) or the user's edits to an existing one. */
class SaveCoverLetterUseCase @Inject constructor(
    private val repository: CoverLetterRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(id: Long?, input: CoverLetterInput, content: String): Pair<Long?, SaveResult<CoverLetterField>> {
        val errors = CoverLetterValidator.validateInput(input) + CoverLetterValidator.validateContent(content)
        if (errors.isNotEmpty()) return null to SaveResult.Invalid(errors)
        val now = clock.instant()
        val existing = id?.let { repository.observeCoverLetter(it).first() }
        val letter = CoverLetter(
            id = existing?.id ?: 0,
            companyName = input.companyName.trim(),
            positionTitle = input.positionTitle.trim(),
            tone = input.tone,
            content = content.trim(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        return repository.saveCoverLetter(letter) to SaveResult.Saved
    }
}
