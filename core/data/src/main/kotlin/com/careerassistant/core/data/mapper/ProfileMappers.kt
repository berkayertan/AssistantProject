package com.careerassistant.core.data.mapper

import com.careerassistant.core.database.entity.EducationEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.database.model.ProfileWithDetails
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.SkillLevel
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import java.time.Instant

internal fun ProfileWithDetails.toDomain() = UserProfile(
    personalInfo = profile.toPersonalInfo(),
    experiences = experiences.map { it.toDomain() }.sortedWith(WorkExperience.MostRecentFirst),
    education = education.map { it.toDomain() }.sortedWith(Education.MostRecentFirst),
    // Insertion order, so a newly added skill appears at the end of the list.
    skills = skills.sortedBy { it.id }.map { it.toDomain() },
)

internal fun UserProfileEntity.toPersonalInfo() = PersonalInfo(
    fullName = fullName,
    headline = headline,
    email = email,
    phone = phone,
    location = location,
    summary = summary,
    preferredPositions = preferredPositions,
    careerGoals = careerGoals,
)

internal fun PersonalInfo.toEntity(updatedAt: Instant) = UserProfileEntity(
    id = UserProfileEntity.SINGLE_PROFILE_ID,
    fullName = fullName,
    headline = headline,
    email = email,
    phone = phone,
    location = location,
    summary = summary,
    preferredPositions = preferredPositions,
    careerGoals = careerGoals,
    updatedAt = updatedAt,
)

internal fun WorkExperienceEntity.toDomain() = WorkExperience(
    id = id,
    title = title,
    company = company,
    location = location,
    startDate = startDate,
    endDate = endDate,
    isCurrent = isCurrent,
    description = description,
)

internal fun WorkExperience.toProfileEntity() = WorkExperienceEntity(
    id = id,
    profileId = UserProfileEntity.SINGLE_PROFILE_ID,
    resumeId = null,
    title = title,
    company = company,
    location = location,
    startDate = startDate,
    endDate = endDate,
    isCurrent = isCurrent,
    description = description,
)

internal fun EducationEntity.toDomain() = Education(
    id = id,
    institution = institution,
    degree = degree,
    fieldOfStudy = fieldOfStudy,
    startDate = startDate,
    endDate = endDate,
    description = description,
)

internal fun Education.toProfileEntity() = EducationEntity(
    id = id,
    profileId = UserProfileEntity.SINGLE_PROFILE_ID,
    resumeId = null,
    institution = institution,
    degree = degree,
    fieldOfStudy = fieldOfStudy,
    startDate = startDate,
    endDate = endDate,
    description = description,
)

internal fun SkillEntity.toDomain() = Skill(id = id, name = name, level = level.toSkillLevel())

internal fun Skill.toProfileEntity() = SkillEntity(
    id = id,
    profileId = UserProfileEntity.SINGLE_PROFILE_ID,
    resumeId = null,
    name = name,
    level = level?.name,
)

/** Unknown names (e.g. from a newer app version) degrade to "unspecified". */
internal fun String?.toSkillLevel(): SkillLevel? = SkillLevel.entries.firstOrNull { it.name == this }
