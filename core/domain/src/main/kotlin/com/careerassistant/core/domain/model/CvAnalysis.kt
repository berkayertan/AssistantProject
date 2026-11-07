package com.careerassistant.core.domain.model

import java.time.Instant

/**
 * Result of reviewing a CV. Scores (0-100) describe how well the CV is written and
 * presented. They are not a prediction of whether anyone will be hired.
 */
data class CvAnalysis(
    val id: Long = 0,
    val resumeId: Long,
    val overallScore: Int,
    val categoryScores: List<CvCategoryScore>,
    /** The role the keyword and skills checks were measured against. */
    val targetRole: String,
    val matchedKeywords: List<String>,
    val missingKeywords: List<String>,
    val findings: List<CvFinding>,
    val source: AnalysisSource,
    val createdAt: Instant,
    /** The AI's overall verdict in a few sentences; null for on-device checks. */
    val summary: String? = null,
    /** What the CV already does well, according to the AI. */
    val strengths: List<String> = emptyList(),
) {
    fun scoreOf(category: CvScoreCategory): Int? = categoryScores.firstOrNull { it.category == category }?.score

    fun findingsIn(category: CvScoreCategory): List<CvFinding> = findings.filter { it.category == category }

    /** The most important things to fix first. */
    val topRecommendations: List<CvFinding>
        get() = findings.sortedBy { it.severity.ordinal }.take(MAX_TOP_RECOMMENDATIONS)

    fun toScoreSummary() = CvScoreSummary(overallScore, categoryScores, createdAt)

    companion object {
        const val MAX_TOP_RECOMMENDATIONS = 3
    }
}

enum class AnalysisSource {
    /** Rule-based checks that run on the device, without any network call. */
    OnDevice,

    /** Produced by an AI model through the backend proxy. */
    Ai,

    /** Produced by the built-in demo provider: realistic but simulated, no AI model involved. */
    DemoAi,
    ;

    val isAi: Boolean get() = this != OnDevice
}

/**
 * One issue found in a CV. Findings are codes plus data rather than sentences, so the
 * app can word them in the user's language; [FindingCode.Custom] carries free text
 * (e.g. from an AI model) in [subject].
 */
data class CvFinding(
    val category: CvScoreCategory,
    val severity: FindingSeverity,
    val code: FindingCode,
    /** What the finding is about, e.g. a job title; meaning depends on [code]. */
    val subject: String? = null,
    /** A number the wording needs, e.g. a word count; meaning depends on [code]. */
    val value: Int? = null,
)

/** Ordered from most to least important. */
enum class FindingSeverity {
    High,
    Medium,
    Low,
}

enum class FindingCode {
    // ATS compatibility
    MissingName,
    MissingEmail,
    MissingPhone,
    MissingExperience,
    MissingEducation,
    MissingSkills,

    // Formatting
    TooShort,
    TooLong,
    MissingSummary,
    LongSummary,
    MissingDates,
    DenseDescription,

    // Keywords
    LowKeywordCoverage,

    // Experience presentation
    ShortDescription,
    NoMetrics,
    WeakOpening,

    // Skills relevance
    FewSkills,
    SkillsNotForRole,

    /** Free-text finding; the text is in [CvFinding.subject]. */
    Custom,
}
