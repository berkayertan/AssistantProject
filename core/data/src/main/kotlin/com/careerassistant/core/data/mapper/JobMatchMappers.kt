package com.careerassistant.core.data.mapper

import com.careerassistant.core.database.entity.JobDescriptionEntity
import com.careerassistant.core.database.entity.JobMatchEntity
import com.careerassistant.core.database.model.JobMatchWithJobDescription
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.JobMatch
import com.careerassistant.core.domain.model.JobPosting

internal fun JobMatchWithJobDescription.toDomain() = JobMatch(
    id = match.id,
    jobDescriptionId = match.jobDescriptionId,
    posting = JobPosting(
        title = jobDescription.title,
        company = jobDescription.company,
        location = jobDescription.location,
        description = jobDescription.description,
        sourceUrl = jobDescription.sourceUrl,
    ),
    resumeId = match.resumeId,
    matchScore = match.matchScore,
    matchingSkills = match.matchingSkills,
    missingSkills = match.missingSkills,
    relevantExperience = match.relevantExperience,
    missingQualifications = match.missingQualifications,
    recommendedImprovements = match.recommendedImprovements,
    interviewTopics = match.interviewTopics,
    explanation = match.explanation,
    source = enumOrNull<AnalysisSource>(match.source) ?: AnalysisSource.Ai,
    createdAt = match.createdAt,
)

internal fun JobMatch.toJobDescriptionEntity() = JobDescriptionEntity(
    title = posting.title,
    company = posting.company,
    location = posting.location,
    description = posting.description,
    sourceUrl = posting.sourceUrl,
    createdAt = createdAt,
)

internal fun JobMatch.toEntity(jobDescriptionId: Long) = JobMatchEntity(
    id = id,
    jobDescriptionId = jobDescriptionId,
    resumeId = resumeId,
    matchScore = matchScore,
    matchingSkills = matchingSkills,
    missingSkills = missingSkills,
    relevantExperience = relevantExperience,
    missingQualifications = missingQualifications,
    recommendedImprovements = recommendedImprovements,
    interviewTopics = interviewTopics,
    explanation = explanation,
    createdAt = createdAt,
    source = source.name,
)
