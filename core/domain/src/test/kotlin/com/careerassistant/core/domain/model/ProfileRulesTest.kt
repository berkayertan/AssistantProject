package com.careerassistant.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ProfileRulesTest {

    private val complete = UserProfile(
        personalInfo = PersonalInfo(
            fullName = "Deniz Kaya",
            headline = "Android Developer",
            email = "deniz@example.com",
            location = "Istanbul",
            summary = "Summary",
            preferredPositions = listOf("Senior Android Engineer"),
            careerGoals = "Lead a team",
        ),
        experiences = listOf(WorkExperience(id = 1, title = "Dev", company = "Acme")),
        education = listOf(Education(id = 1, institution = "METU")),
        skills = (1..MIN_SKILLS).map { Skill(id = it.toLong(), name = "Skill $it") },
    )

    @Test
    fun `completion counts each section equally`() {
        assertEquals(100, complete.completion)
        assertEquals(0, UserProfile.Empty.completion)
        // 10 checks, so each missing section costs 10 points.
        val noGoals = complete.copy(personalInfo = complete.personalInfo.copy(careerGoals = " "))
        assertEquals(90, noGoals.completion)
        assertEquals(listOf(CompletionCheck.CareerGoals), noGoals.missingSections)
    }

    @Test
    fun `contact is met by either email or phone`() {
        val phoneOnly = complete.copy(personalInfo = complete.personalInfo.copy(email = "", phone = "+90 555"))
        assertEquals(100, phoneOnly.completion)
        val neither = complete.copy(personalInfo = complete.personalInfo.copy(email = "", phone = ""))
        assertEquals(listOf(CompletionCheck.Contact), neither.missingSections)
    }

    @Test
    fun `skills section needs the minimum number of skills`() {
        val tooFew = complete.copy(skills = complete.skills.take(MIN_SKILLS - 1))
        assertEquals(listOf(CompletionCheck.Skills), tooFew.missingSections)
    }

    @Test
    fun `missing sections follow the order the user is asked to fill them in`() {
        assertEquals(CompletionCheck.entries.toList(), UserProfile.Empty.missingSections)
    }

    @Test
    fun `summary carries name, headline, location and completion`() {
        val summary = complete.toSummary()
        assertEquals(UserSummary("Deniz Kaya", "Android Developer", "Istanbul", 100), summary)
    }

    @Test
    fun `experiences sort current first, then most recent`() {
        val current = WorkExperience(id = 1, startDate = LocalDate.of(2015, 1, 1), isCurrent = true)
        val recent = WorkExperience(id = 2, startDate = LocalDate.of(2020, 1, 1), endDate = LocalDate.of(2023, 1, 1))
        val old = WorkExperience(id = 3, startDate = LocalDate.of(2012, 1, 1), endDate = LocalDate.of(2014, 1, 1))
        assertEquals(listOf(1L, 2L, 3L), listOf(old, recent, current).sortedWith(WorkExperience.MostRecentFirst).map { it.id })
    }
}
