package com.careerassistant.core.data.mapper

import com.careerassistant.core.database.entity.EducationEntity
import com.careerassistant.core.database.entity.JobApplicationEntity
import com.careerassistant.core.database.entity.SkillEntity
import com.careerassistant.core.database.entity.UserProfileEntity
import com.careerassistant.core.database.entity.WorkExperienceEntity
import com.careerassistant.core.database.model.ProfileWithDetails
import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.SkillLevel
import com.careerassistant.core.domain.model.WorkExperience
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class MappersTest {

    private val now = Instant.parse("2026-11-05T10:00:00Z")

    @Test
    fun `personal info round-trips through the profile row`() {
        val info = PersonalInfo(
            fullName = "Deniz Kaya",
            headline = "Android Developer",
            email = "deniz@example.com",
            phone = "+90 555",
            location = "Istanbul",
            summary = "Summary",
            preferredPositions = listOf("Android Lead", "Mobile Engineer"),
            careerGoals = "Lead a team",
        )
        val entity = info.toEntity(updatedAt = now)
        assertEquals(UserProfileEntity.SINGLE_PROFILE_ID, entity.id)
        assertEquals(info, entity.toPersonalInfo())
    }

    @Test
    fun `profile entries attach to the profile, not a resume`() {
        val entity = WorkExperience(id = 7, title = "Dev", company = "Acme").toProfileEntity()
        assertEquals(UserProfileEntity.SINGLE_PROFILE_ID, entity.profileId)
        assertNull(entity.resumeId)
        assertEquals(7, entity.id)
        assertEquals("Expert", Skill(name = "Kotlin", level = SkillLevel.Expert).toProfileEntity().level)
    }

    @Test
    fun `profile with details sorts experience and keeps skills in insertion order`() {
        fun exp(id: Long, start: LocalDate, current: Boolean = false) = WorkExperienceEntity(
            id = id, profileId = 1, resumeId = null, title = "T$id", company = "C", location = "",
            startDate = start, endDate = if (current) null else start.plusYears(1), isCurrent = current, description = "",
        )
        val details = ProfileWithDetails(
            profile = PersonalInfo(fullName = "Deniz").toEntity(now),
            experiences = listOf(exp(1, LocalDate.of(2016, 1, 1)), exp(2, LocalDate.of(2021, 1, 1), current = true)),
            education = listOf(
                EducationEntity(5, 1, null, "METU", "BSc", "CS", null, LocalDate.of(2018, 6, 1), ""),
            ),
            skills = listOf(SkillEntity(9, 1, null, "Room", null), SkillEntity(3, 1, null, "Kotlin", "Expert")),
        )

        val profile = details.toDomain()
        assertEquals(listOf(2L, 1L), profile.experiences.map { it.id })
        assertEquals(listOf("Kotlin", "Room"), profile.skills.map { it.name })
        assertEquals(SkillLevel.Expert, profile.skills.first().level)
        assertEquals("METU", profile.education.single().institution)
    }

    @Test
    fun `unknown stored enum names degrade gracefully`() {
        assertEquals(ApplicationStatus.Interested, "Ghosted".toApplicationStatus())
        assertNull("Grandmaster".toSkillLevel())
        assertNull(null.toSkillLevel())
    }

    @Test
    fun `application round-trips and keeps its timestamps`() {
        val details = ApplicationDetails(
            company = "Acme",
            position = "Android Lead",
            location = "Remote",
            jobUrl = "https://acme.com/jobs/1",
            status = ApplicationStatus.Interview,
            appliedDate = LocalDate.of(2026, 10, 1),
            interviewDate = LocalDate.of(2026, 11, 10),
            notes = "Notes",
        )
        val entity: JobApplicationEntity = details.toEntity(id = 4, createdAt = now, updatedAt = now, jobDescriptionId = 2)
        assertEquals("Interview", entity.status)

        val application = entity.toDomain()
        assertEquals(4, application.id)
        assertEquals(details.copy(jobDescriptionId = 2), application.details)
        assertEquals(now, application.createdAt)
    }
}
