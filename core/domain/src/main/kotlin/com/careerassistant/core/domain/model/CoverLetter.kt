package com.careerassistant.core.domain.model

import java.time.Instant

enum class CoverLetterTone {
    Professional,
    Confident,
    Concise,
    Enthusiastic,
}

/** A saved cover letter. The text is the user's to edit after it is generated. */
data class CoverLetter(
    val id: Long = 0,
    val companyName: String,
    val positionTitle: String,
    val tone: CoverLetterTone,
    val content: String,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** What the user tells the generator about the job. */
data class CoverLetterInput(
    val companyName: String = "",
    val positionTitle: String = "",
    /** Optional; with it the letter can speak to the role's actual requirements. */
    val jobDescription: String = "",
    val tone: CoverLetterTone = CoverLetterTone.Professional,
)

enum class CoverLetterField {
    CompanyName,
    PositionTitle,
    JobDescription,
    Content,
}

object CoverLetterValidator {
    const val MAX_DESCRIPTION_LENGTH = 15_000
    const val MAX_CONTENT_LENGTH = 10_000

    fun validateInput(input: CoverLetterInput): Map<CoverLetterField, FieldError> = buildMap {
        if (input.companyName.isBlank()) put(CoverLetterField.CompanyName, FieldError.Required)
        if (input.positionTitle.isBlank()) put(CoverLetterField.PositionTitle, FieldError.Required)
        if (input.jobDescription.length > MAX_DESCRIPTION_LENGTH) put(CoverLetterField.JobDescription, FieldError.TooLong)
    }

    fun validateContent(content: String): Map<CoverLetterField, FieldError> = buildMap {
        when {
            content.isBlank() -> put(CoverLetterField.Content, FieldError.Required)
            content.length > MAX_CONTENT_LENGTH -> put(CoverLetterField.Content, FieldError.TooLong)
        }
    }
}
