package com.careerassistant.core.domain.model

import java.time.Instant

/** A job the user wants to compare their CV with. Only [description] is required. */
data class JobPosting(
    val title: String = "",
    val company: String = "",
    val location: String = "",
    val description: String = "",
    val sourceUrl: String? = null,
)

/** A saved comparison between a CV and a job posting. */
data class JobMatch(
    val id: Long = 0,
    /** The stored posting's id; 0 until saved. Interviews and applications link to it. */
    val jobDescriptionId: Long = 0,
    val posting: JobPosting,
    /** Null when the CV it was measured against has since been deleted. */
    val resumeId: Long?,
    /** 0-100 alignment between the CV and the posting; not a hiring probability. */
    val matchScore: Int,
    val matchingSkills: List<String>,
    val missingSkills: List<String>,
    val relevantExperience: List<String>,
    val missingQualifications: List<String>,
    val recommendedImprovements: List<String>,
    val interviewTopics: List<String>,
    val explanation: String,
    val source: AnalysisSource,
    val createdAt: Instant,
) {
    fun toPreview() = JobMatchPreview(
        id = id,
        jobTitle = posting.title,
        company = posting.company,
        location = posting.location,
        matchScore = matchScore,
        analyzedAt = createdAt,
    )
}

/** Job posting fields that can carry a validation error. */
enum class JobPostingField {
    Description,
    SourceUrl,
}

object JobPostingValidator {
    /** Shorter text rarely describes a role well enough to compare against. */
    const val MIN_DESCRIPTION_LENGTH = 80
    const val MAX_DESCRIPTION_LENGTH = 15_000

    private val URL = Regex("^https?://\\S+\\.\\S+$", RegexOption.IGNORE_CASE)

    fun validate(posting: JobPosting): Map<JobPostingField, FieldError> = buildMap {
        val length = posting.description.trim().length
        when {
            length == 0 -> put(JobPostingField.Description, FieldError.Required)
            length < MIN_DESCRIPTION_LENGTH -> put(JobPostingField.Description, FieldError.TooShort)
            length > MAX_DESCRIPTION_LENGTH -> put(JobPostingField.Description, FieldError.TooLong)
        }
        val url = posting.sourceUrl?.trim().orEmpty()
        if (url.isNotEmpty() && !URL.matches(url)) put(JobPostingField.SourceUrl, FieldError.InvalidUrl)
    }
}
