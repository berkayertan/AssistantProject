package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.AiMode
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.model.JobMatchRequest
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.domain.model.JobPostingField
import com.careerassistant.core.domain.model.JobPostingValidator
import com.careerassistant.core.domain.repository.AiRepository
import com.careerassistant.core.domain.repository.JobMatchRepository
import com.careerassistant.core.domain.repository.ProfileRepository
import com.careerassistant.core.domain.repository.ResumeRepository
import com.careerassistant.core.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.Clock
import javax.inject.Inject

class ObserveJobMatchesUseCase @Inject constructor(private val repository: JobMatchRepository) {
    operator fun invoke(): Flow<List<JobMatch>> = repository.observeMatches()
}

class ObserveJobMatchUseCase @Inject constructor(private val repository: JobMatchRepository) {
    operator fun invoke(id: Long): Flow<JobMatch?> = repository.observeMatch(id)
}

class SaveJobMatchUseCase @Inject constructor(private val repository: JobMatchRepository) {
    suspend operator fun invoke(match: JobMatch): Long = repository.saveMatch(match.copy(id = 0))
}

class DeleteJobMatchUseCase @Inject constructor(private val repository: JobMatchRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteMatch(id)
}

class GetSampleJobPostingUseCase @Inject constructor(private val repository: UserDataRepository) {
    operator fun invoke(): JobPosting = repository.sampleJobPosting()
}

class GetAiModeUseCase @Inject constructor(private val repository: AiRepository) {
    operator fun invoke(): AiMode = repository.mode
}

sealed interface JobMatchOutcome {
    /** The comparison succeeded; the match is not saved yet. */
    data class Matched(val match: JobMatch) : JobMatchOutcome
    data class Invalid(val errors: Map<JobPostingField, FieldError>) : JobMatchOutcome
    data object ResumeNotFound : JobMatchOutcome
    data class Failed(val error: AiError) : JobMatchOutcome
}

/**
 * Compares a CV with a job posting using the AI. Empty title, company or location are
 * filled in from what the AI read in the posting. The result is returned unsaved, so the
 * user decides whether to keep it ([SaveJobMatchUseCase]).
 */
class AnalyzeJobMatchUseCase @Inject constructor(
    private val resumeRepository: ResumeRepository,
    private val profileRepository: ProfileRepository,
    private val aiRepository: AiRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(resumeId: Long, posting: JobPosting): JobMatchOutcome {
        val input = posting.trimmed()
        val errors = JobPostingValidator.validate(input)
        if (errors.isNotEmpty()) return JobMatchOutcome.Invalid(errors)
        val resume = resumeRepository.observeResume(resumeId).first() ?: return JobMatchOutcome.ResumeNotFound
        val profile = profileRepository.observeProfile().first()

        val review = try {
            aiRepository.matchJob(JobMatchRequest(resume, input, profile))
        } catch (e: AiException) {
            return JobMatchOutcome.Failed(e.error)
        }
        val completed = input.copy(
            title = input.title.ifBlank { review.detectedTitle?.trim().orEmpty() },
            company = input.company.ifBlank { review.detectedCompany?.trim().orEmpty() },
            location = input.location.ifBlank { review.detectedLocation?.trim().orEmpty() },
        )
        return JobMatchOutcome.Matched(
            JobMatch(
                posting = completed,
                resumeId = resume.id,
                matchScore = review.matchScore.coerceIn(0, 100),
                matchingSkills = review.matchingSkills,
                missingSkills = review.missingSkills,
                relevantExperience = review.relevantExperience,
                missingQualifications = review.missingQualifications,
                recommendedImprovements = review.recommendedImprovements,
                interviewTopics = review.interviewTopics,
                explanation = review.explanation,
                source = review.source,
                createdAt = clock.instant(),
            ),
        )
    }

    private fun JobPosting.trimmed() = JobPosting(
        title = title.trim(),
        company = company.trim(),
        location = location.trim(),
        description = description.trim(),
        sourceUrl = sourceUrl?.trim()?.takeIf { it.isNotEmpty() },
    )
}
