package com.careerassistant.core.data.mapper

import com.careerassistant.core.database.entity.CoverLetterEntity
import com.careerassistant.core.database.entity.InterviewMessageEntity
import com.careerassistant.core.database.entity.InterviewSessionEntity
import com.careerassistant.core.database.model.InterviewSessionSummaryRow
import com.careerassistant.core.database.model.InterviewSessionWithMessages
import com.careerassistant.core.domain.model.CoverLetter
import com.careerassistant.core.domain.model.CoverLetterTone
import com.careerassistant.core.domain.model.InterviewDifficulty
import com.careerassistant.core.domain.model.InterviewMessage
import com.careerassistant.core.domain.model.InterviewRole
import com.careerassistant.core.domain.model.InterviewSession
import com.careerassistant.core.domain.model.InterviewSessionSummary
import com.careerassistant.core.domain.model.InterviewType
import com.careerassistant.core.domain.model.JobPosting

private fun InterviewSessionEntity.type() = enumOrNull<InterviewType>(interviewType) ?: InterviewType.GeneralSoftwareEngineer
private fun InterviewSessionEntity.level() = enumOrNull<InterviewDifficulty>(difficulty) ?: InterviewDifficulty.MidLevel

internal fun InterviewSessionWithMessages.toDomain() = InterviewSession(
    id = session.id,
    type = session.type(),
    difficulty = session.level(),
    startedAt = session.startedAt,
    completedAt = session.completedAt,
    overallScore = session.overallScore,
    // Messages are inserted in conversation order.
    messages = messages.sortedBy { it.id }.mapNotNull { it.toDomain() },
    jobDescriptionId = session.jobDescriptionId,
    job = jobDescription?.let { JobPosting(title = it.title, company = it.company, location = it.location) },
)

internal fun InterviewSessionSummaryRow.toDomain() = InterviewSessionSummary(
    id = session.id,
    type = session.type(),
    difficulty = session.level(),
    startedAt = session.startedAt,
    completedAt = session.completedAt,
    overallScore = session.overallScore,
    answeredCount = answeredCount,
    jobTitle = jobTitle,
    jobCompany = jobCompany,
)

internal fun InterviewMessageEntity.toDomain(): InterviewMessage? = enumOrNull<InterviewRole>(role)?.let {
    InterviewMessage(id, it, content, score, strengths, weaknesses, improvedAnswer, createdAt)
}

internal fun InterviewMessage.toEntity(sessionId: Long) = InterviewMessageEntity(
    sessionId = sessionId,
    role = role.name,
    content = content,
    score = score,
    strengths = strengths,
    weaknesses = weaknesses,
    improvedAnswer = improvedAnswer,
    createdAt = createdAt,
)

internal fun CoverLetterEntity.toDomain() = CoverLetter(
    id = id,
    companyName = companyName,
    positionTitle = positionTitle,
    tone = enumOrNull<CoverLetterTone>(tone) ?: CoverLetterTone.Professional,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun CoverLetter.toEntity() = CoverLetterEntity(
    id = id,
    jobDescriptionId = null,
    companyName = companyName,
    positionTitle = positionTitle,
    tone = tone.name,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
