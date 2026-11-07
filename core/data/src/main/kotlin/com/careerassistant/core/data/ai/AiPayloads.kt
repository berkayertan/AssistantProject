package com.careerassistant.core.data.ai

import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/*
 * The data sent with each AI request. It is embedded in the prompt as JSON and also
 * handed to the provider in structured form (the demo provider reads it directly).
 * Only what the analysis needs is included: no ids, file names or timestamps.
 */

@Serializable
internal data class ResumePayload(
    @SerialName("full_name") val fullName: String,
    val summary: String,
    val experience: List<ExperiencePayload>,
    val education: List<EducationPayload>,
    val skills: List<String>,
    val projects: List<String>,
    val certifications: List<String>,
    val languages: List<String>,
    /** The CV text as extracted, in case the structured fields missed something. */
    @SerialName("full_text") val fullText: String,
)

@Serializable
internal data class ExperiencePayload(
    val title: String,
    val company: String,
    /** yyyy-MM, or null when unknown. */
    val start: String?,
    /** yyyy-MM, "present", or null when unknown. */
    val end: String?,
    val description: String,
)

@Serializable
internal data class EducationPayload(
    val institution: String,
    val degree: String,
    @SerialName("field_of_study") val fieldOfStudy: String,
    val end: String?,
)

@Serializable
internal data class ProfilePayload(
    val headline: String,
    val summary: String,
    @SerialName("preferred_positions") val preferredPositions: List<String>,
    @SerialName("career_goals") val careerGoals: String,
    val skills: List<String>,
)

@Serializable
internal data class OnDeviceCheckPayload(
    @SerialName("overall_score") val overallScore: Int,
    @SerialName("category_scores") val categoryScores: Map<String, Int>,
    /** Issue codes with their subject, e.g. "NoMetrics: Android Developer". */
    val findings: List<String>,
    @SerialName("matched_keywords") val matchedKeywords: List<String>,
    @SerialName("missing_keywords") val missingKeywords: List<String>,
)

@Serializable
internal data class CvReviewPayload(
    @SerialName("target_role") val targetRole: String,
    val resume: ResumePayload,
    val profile: ProfilePayload,
    @SerialName("rule_based_check") val ruleBasedCheck: OnDeviceCheckPayload,
    /** Language code the answer must be written in ("en", "tr"). */
    val language: String = "en",
)

@Serializable
internal data class JobPayload(
    val title: String,
    val company: String,
    val location: String,
    val description: String,
)

@Serializable
internal data class JobMatchPayload(
    val resume: ResumePayload,
    val job: JobPayload,
    val profile: ProfilePayload,
    /** Language code the answer must be written in ("en", "tr"). */
    val language: String = "en",
)

/** Keeps prompts within a sensible size; a CV longer than this is unusual. */
internal const val MAX_FULL_TEXT_CHARS = 12_000

private val YEAR_MONTH = DateTimeFormatter.ofPattern("yyyy-MM")

private fun LocalDate?.yearMonth(): String? = this?.format(YEAR_MONTH)

internal fun Resume.toPayload() = ResumePayload(
    fullName = content.fullName,
    summary = content.summary,
    experience = content.experiences.map { it.toPayload() },
    education = content.education.map { it.toPayload() },
    skills = content.skills.map { it.name }.filter { it.isNotBlank() },
    projects = content.projects,
    certifications = content.certifications,
    languages = content.languages,
    fullText = rawText.take(MAX_FULL_TEXT_CHARS),
)

internal fun WorkExperience.toPayload() = ExperiencePayload(
    title = title,
    company = company,
    start = startDate.yearMonth(),
    end = if (isCurrent) PRESENT else endDate.yearMonth(),
    description = description,
)

internal fun Education.toPayload() = EducationPayload(
    institution = institution,
    degree = degree,
    fieldOfStudy = fieldOfStudy,
    end = endDate.yearMonth(),
)

internal fun UserProfile.toPayload() = ProfilePayload(
    headline = personalInfo.headline,
    summary = personalInfo.summary,
    preferredPositions = personalInfo.preferredPositions,
    careerGoals = personalInfo.careerGoals,
    skills = skills.map { it.name }.filter { it.isNotBlank() },
)

internal fun CvAnalysis.toCheckPayload() = OnDeviceCheckPayload(
    overallScore = overallScore,
    categoryScores = categoryScores.associate { it.category.wireName to it.score },
    findings = findings.map { it.describe() },
    matchedKeywords = matchedKeywords,
    missingKeywords = missingKeywords,
)

internal fun JobPosting.toPayload() = JobPayload(title, company, location, description)

private fun CvFinding.describe(): String = buildString {
    append(code.name)
    subject?.let { append(": ").append(it) }
    value?.let { append(" (").append(it).append(')') }
}

internal const val PRESENT = "present"

@Serializable
internal data class InterviewTurnPayload(val question: String, val answer: String, val score: Int?)

@Serializable
internal data class CandidatePayload(
    val headline: String,
    val skills: List<String>,
    /** "Title at Company" for the most recent roles. */
    @SerialName("recent_roles") val recentRoles: List<String>,
)

@Serializable
internal data class InterviewQuestionPayload(
    val track: String,
    val level: String,
    @SerialName("question_number") val questionNumber: Int,
    @SerialName("total_questions") val totalQuestions: Int,
    @SerialName("previous_turns") val previousTurns: List<InterviewTurnPayload>,
    val candidate: CandidatePayload,
    /** The job the interview prepares for, if any. */
    val job: InterviewJobPayload? = null,
    /** Language code the answer must be written in ("en", "tr"). */
    val language: String = "en",
)

@Serializable
internal data class InterviewJobPayload(
    val title: String,
    val company: String,
    @SerialName("interview_topics") val interviewTopics: List<String>,
    @SerialName("missing_skills") val missingSkills: List<String>,
    @SerialName("matching_skills") val matchingSkills: List<String>,
)

@Serializable
internal data class AnswerEvaluationPayload(
    val track: String,
    val level: String,
    val question: String,
    val answer: String,
    /** Language code the answer must be written in ("en", "tr"). */
    val language: String = "en",
)

@Serializable
internal data class CoverLetterPayload(
    val tone: String,
    val company: String,
    val position: String,
    @SerialName("job_description") val jobDescription: String,
    val resume: ResumePayload,
    val profile: ProfilePayload,
    /** Language code the answer must be written in ("en", "tr"). */
    val language: String = "en",
)

internal val InterviewType.wireName: String
    get() = when (this) {
        InterviewType.AndroidDeveloper -> "android_developer"
        InterviewType.KotlinDeveloper -> "kotlin_developer"
        InterviewType.JavaDeveloper -> "java_developer"
        InterviewType.GeneralSoftwareEngineer -> "general_software_engineer"
        InterviewType.Behavioral -> "behavioral"
    }

internal val InterviewDifficulty.wireName: String
    get() = when (this) {
        InterviewDifficulty.Junior -> "junior"
        InterviewDifficulty.MidLevel -> "mid_level"
        InterviewDifficulty.Senior -> "senior"
    }

internal fun candidatePayload(profile: UserProfile, resume: Resume?): CandidatePayload {
    val roles = (resume?.content?.experiences ?: profile.experiences).take(3)
        .map { listOf(it.title, it.company).filter(String::isNotBlank).joinToString(" at ") }
        .filter { it.isNotBlank() }
    val skills = ((resume?.content?.skills ?: emptyList()) + profile.skills).map { it.name }.filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }.take(15)
    return CandidatePayload(profile.personalInfo.headline, skills, roles)
}
