package com.careerassistant.core.database

import com.careerassistant.core.database.entity.JobApplicationEntity
import com.careerassistant.core.database.entity.JobDescriptionEntity
import com.careerassistant.core.database.entity.JobMatchEntity
import com.careerassistant.core.database.entity.ResumeEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import java.time.Instant
import java.time.LocalDate

internal val T0: Instant = Instant.parse("2026-11-05T10:00:00Z")

internal fun profile(name: String = "Deniz Kaya") = UserProfileEntity(
    fullName = name, headline = "", email = "", phone = "", location = "", summary = "",
    preferredPositions = listOf("Android Lead", "Mobile Engineer"), careerGoals = "", updatedAt = T0,
)

internal fun profileExperience(title: String, start: LocalDate? = null) = WorkExperienceEntity(
    profileId = UserProfileEntity.SINGLE_PROFILE_ID, resumeId = null, title = title, company = "Acme",
    location = "", startDate = start, endDate = null, isCurrent = false, description = "",
)

internal fun profileSkill(name: String) =
    SkillEntity(profileId = UserProfileEntity.SINGLE_PROFILE_ID, resumeId = null, name = name, level = "Expert")

internal fun resume() = ResumeEntity(
    title = "CV", sourceFileName = "cv.pdf", rawText = "", fullName = "", email = "", phone = "", summary = "",
    projects = emptyList(), certifications = emptyList(), languages = listOf("English"),
    isPrimary = false, createdAt = T0, updatedAt = T0,
)

internal fun jobDescription() = JobDescriptionEntity(
    title = "Android Engineer", company = "Acme", location = "", description = "Kotlin", sourceUrl = null, createdAt = T0,
)

internal fun match(jobId: Long, resumeId: Long?) = JobMatchEntity(
    jobDescriptionId = jobId, resumeId = resumeId, matchScore = 80, matchingSkills = listOf("Kotlin"),
    missingSkills = emptyList(), relevantExperience = emptyList(), missingQualifications = emptyList(),
    recommendedImprovements = emptyList(), interviewTopics = emptyList(), explanation = "", createdAt = T0,
)

internal fun application(
    company: String,
    status: String = "Applied",
    updatedAt: Instant = T0,
    jobDescriptionId: Long? = null,
) = JobApplicationEntity(
    company = company, position = "Android Engineer", location = "", jobUrl = "", status = status,
    appliedDate = LocalDate.of(2026, 11, 1), interviewDate = null, notes = "",
    jobDescriptionId = jobDescriptionId, createdAt = T0, updatedAt = updatedAt,
)
