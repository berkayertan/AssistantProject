package com.careerassistant.core.data.mapper

import com.careerassistant.core.database.entity.CvAnalysisEntity
import com.careerassistant.core.database.entity.EducationEntity
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.database.model.ResumeOverviewRow
import com.careerassistant.core.database.model.ResumeWithDetails
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.domain.model.Resume
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.ResumeOverview
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.WorkExperience
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.Instant

internal fun ResumeWithDetails.toDomain() = Resume(
    id = resume.id,
    title = resume.title,
    sourceFileName = resume.sourceFileName,
    rawText = resume.rawText,
    // Entries keep the order they had in the CV, which is insertion (id) order.
    content = ResumeContent(
        fullName = resume.fullName,
        email = resume.email,
        phone = resume.phone,
        summary = resume.summary,
        experiences = experiences.sortedBy { it.id }.map { it.toDomain() },
        education = education.sortedBy { it.id }.map { it.toDomain() },
        skills = skills.sortedBy { it.id }.map { it.toDomain() },
        projects = resume.projects,
        certifications = resume.certifications,
        languages = resume.languages,
    ),
    isPrimary = resume.isPrimary,
    createdAt = resume.createdAt,
    updatedAt = resume.updatedAt,
)

internal fun ResumeOverviewRow.toDomain() = ResumeOverview(
    id = resume.id,
    title = resume.title,
    sourceFileName = resume.sourceFileName,
    isPrimary = resume.isPrimary,
    createdAt = resume.createdAt,
    updatedAt = resume.updatedAt,
    latestScore = latestScore,
)

/** Applies [title] and [content] to a resume row, keeping identity, raw text and creation time. */
internal fun ResumeEntity.withContent(title: String, content: ResumeContent, updatedAt: Instant) = copy(
    title = title,
    fullName = content.fullName,
    email = content.email,
    phone = content.phone,
    summary = content.summary,
    projects = content.projects,
    certifications = content.certifications,
    languages = content.languages,
    updatedAt = updatedAt,
)

internal fun WorkExperience.toResumeEntity(resumeId: Long) = WorkExperienceEntity(
    profileId = null,
    resumeId = resumeId,
    title = title,
    company = company,
    location = location,
    startDate = startDate,
    endDate = endDate,
    isCurrent = isCurrent,
    description = description,
)

internal fun Education.toResumeEntity(resumeId: Long) = EducationEntity(
    profileId = null,
    resumeId = resumeId,
    institution = institution,
    degree = degree,
    fieldOfStudy = fieldOfStudy,
    startDate = startDate,
    endDate = endDate,
    description = description,
)

internal fun Skill.toResumeEntity(resumeId: Long) =
    SkillEntity(profileId = null, resumeId = resumeId, name = name, level = level?.name)

// ---- Analyses -------------------------------------------------------------------

@Serializable
internal data class CategoryScoreDto(val category: String, val score: Int)

@Serializable
internal data class FindingDto(
    val category: String,
    val severity: String,
    val code: String,
    val subject: String? = null,
    val value: Int? = null,
)

private val json = Json { ignoreUnknownKeys = true }

internal fun CvAnalysis.toEntity() = CvAnalysisEntity(
    id = id,
    resumeId = resumeId,
    overallScore = overallScore,
    categoryScoresJson = json.encodeToString(
        ListSerializer(CategoryScoreDto.serializer()),
        categoryScores.map { CategoryScoreDto(it.category.name, it.score) },
    ),
    targetRole = targetRole,
    matchedKeywords = matchedKeywords,
    missingKeywords = missingKeywords,
    findingsJson = json.encodeToString(
        ListSerializer(FindingDto.serializer()),
        findings.map { FindingDto(it.category.name, it.severity.name, it.code.name, it.subject, it.value) },
    ),
    source = source.name,
    createdAt = createdAt,
    summary = summary,
    strengths = strengths,
)

/**
 * Entries written by a newer app version (unknown category or code) are skipped rather
 * than failing the whole analysis.
 */
internal fun CvAnalysisEntity.toDomain() = CvAnalysis(
    id = id,
    resumeId = resumeId,
    overallScore = overallScore,
    categoryScores = json.decodeFromString(ListSerializer(CategoryScoreDto.serializer()), categoryScoresJson)
        .mapNotNull { dto -> enumOrNull<CvScoreCategory>(dto.category)?.let { CvCategoryScore(it, dto.score) } },
    targetRole = targetRole,
    matchedKeywords = matchedKeywords,
    missingKeywords = missingKeywords,
    findings = json.decodeFromString(ListSerializer(FindingDto.serializer()), findingsJson).mapNotNull { dto ->
        val category = enumOrNull<CvScoreCategory>(dto.category) ?: return@mapNotNull null
        val code = enumOrNull<FindingCode>(dto.code) ?: return@mapNotNull null
        CvFinding(
            category = category,
            severity = enumOrNull<FindingSeverity>(dto.severity) ?: FindingSeverity.Low,
            code = code,
            subject = dto.subject,
            value = dto.value,
        )
    },
    source = enumOrNull<AnalysisSource>(source) ?: AnalysisSource.OnDevice,
    createdAt = createdAt,
    summary = summary,
    strengths = strengths,
)

internal inline fun <reified T : Enum<T>> enumOrNull(name: String): T? = enumValues<T>().firstOrNull { it.name == name }
