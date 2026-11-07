package com.careerassistant.core.domain.model

import java.time.Instant

/** A CV stored in the app, usually imported from a PDF. */
data class Resume(
    val id: Long,
    val title: String,
    /** File the CV was imported from; null when pasted as text. */
    val sourceFileName: String?,
    /** The text as extracted, kept so it can be re-parsed or re-analysed later. */
    val rawText: String,
    val content: ResumeContent,
    /** The CV used by default for analysis, job matching and cover letters. */
    val isPrimary: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    /** Imported but never saved from the editor: the extracted fields may need checking. */
    val isUnreviewed: Boolean get() = updatedAt == createdAt
}

/** The structured information in a CV; every field can be corrected by the user. */
data class ResumeContent(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val summary: String = "",
    val experiences: List<WorkExperience> = emptyList(),
    val education: List<Education> = emptyList(),
    val skills: List<Skill> = emptyList(),
    val projects: List<String> = emptyList(),
    val certifications: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
)

/** A row in the CV list. */
data class ResumeOverview(
    val id: Long,
    val title: String,
    val sourceFileName: String?,
    val isPrimary: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    /** Overall score of the most recent analysis, if any. */
    val latestScore: Int?,
)

/** The parts of a CV the parser looks for. */
enum class CvSection {
    Contact,
    Summary,
    Experience,
    Education,
    Skills,
    Projects,
    Certifications,
    Languages,
}

/** Editable fields of a CV that can carry a validation error. */
enum class ResumeField {
    Title,
    Email,
}

object ResumeValidator {
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun validate(title: String, content: ResumeContent): Map<ResumeField, FieldError> = buildMap {
        if (title.isBlank()) put(ResumeField.Title, FieldError.Required)
        if (content.email.isNotBlank() && !EMAIL.matches(content.email.trim())) put(ResumeField.Email, FieldError.InvalidEmail)
    }
}
