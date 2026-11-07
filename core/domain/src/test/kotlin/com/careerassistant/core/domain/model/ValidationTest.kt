package com.careerassistant.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ValidationTest {

    private val jan = LocalDate.of(2020, 1, 1)
    private val dec = LocalDate.of(2020, 12, 1)

    @Test
    fun `personal info needs a name and a plausible email`() {
        assertEquals(mapOf(ProfileField.FullName to FieldError.Required), ProfileValidator.validate(PersonalInfo(fullName = "  ")))
        assertEquals(
            mapOf(ProfileField.Email to FieldError.InvalidEmail),
            ProfileValidator.validate(PersonalInfo(fullName = "Deniz", email = "deniz@nowhere")),
        )
        assertTrue(ProfileValidator.validate(PersonalInfo(fullName = "Deniz", email = " deniz@example.com ")).isEmpty())
        // Email is optional.
        assertTrue(ProfileValidator.validate(PersonalInfo(fullName = "Deniz")).isEmpty())
    }

    @Test
    fun `experience needs title and company and ordered dates`() {
        assertEquals(
            mapOf(ProfileField.Title to FieldError.Required, ProfileField.Company to FieldError.Required),
            ProfileValidator.validate(WorkExperience()),
        )
        val reversed = WorkExperience(title = "Dev", company = "Acme", startDate = dec, endDate = jan)
        assertEquals(mapOf(ProfileField.Dates to FieldError.EndBeforeStart), ProfileValidator.validate(reversed))
        // A current role ignores whatever end date the form still holds.
        assertTrue(ProfileValidator.validate(reversed.copy(isCurrent = true)).isEmpty())
    }

    @Test
    fun `education needs an institution and ordered dates`() {
        assertEquals(mapOf(ProfileField.Institution to FieldError.Required), ProfileValidator.validate(Education()))
        assertEquals(
            mapOf(ProfileField.Dates to FieldError.EndBeforeStart),
            ProfileValidator.validate(Education(institution = "METU", startDate = dec, endDate = jan)),
        )
    }

    @Test
    fun `new skill must be non-blank, short and not already listed`() {
        val existing = listOf(Skill(id = 1, name = "Kotlin"))
        fun errorFor(name: String) = ProfileValidator.validateNewSkill(Skill(name = name), existing)[ProfileField.SkillName]

        assertEquals(FieldError.Required, errorFor(" "))
        assertEquals(FieldError.Duplicate, errorFor(" kotlin "))
        assertEquals(FieldError.TooLong, errorFor("x".repeat(ProfileValidator.MAX_SKILL_LENGTH + 1)))
        assertEquals(null, errorFor("Compose"))

        // Unsaved skills all have id 0; that must not hide a duplicate.
        val unsaved = listOf(Skill(name = "Kotlin"))
        assertEquals(
            FieldError.Duplicate,
            ProfileValidator.validateNewSkill(Skill(name = "kotlin"), unsaved)[ProfileField.SkillName],
        )
    }

    @Test
    fun `new preferred position must be non-blank and unique`() {
        val existing = listOf("Android Engineer")
        assertEquals(FieldError.Duplicate, ProfileValidator.validateNewPosition("android engineer", existing)[ProfileField.Position])
        assertEquals(FieldError.Required, ProfileValidator.validateNewPosition("", existing)[ProfileField.Position])
        assertTrue(ProfileValidator.validateNewPosition("Mobile Lead", existing).isEmpty())
    }

    @Test
    fun `application needs company and position and a valid link if given`() {
        assertEquals(
            mapOf(ApplicationField.Company to FieldError.Required, ApplicationField.Position to FieldError.Required),
            ApplicationValidator.validate(ApplicationDetails()),
        )
        val valid = ApplicationDetails(company = "Acme", position = "Dev")
        assertTrue(ApplicationValidator.validate(valid).isEmpty())
        assertTrue(ApplicationValidator.validate(valid.copy(jobUrl = "https://acme.com/jobs/1")).isEmpty())
        assertTrue(ApplicationValidator.validate(valid.copy(jobUrl = "acme.com/jobs")).isEmpty())
        assertEquals(
            mapOf(ApplicationField.JobUrl to FieldError.InvalidUrl),
            ApplicationValidator.validate(valid.copy(jobUrl = "not a link")),
        )
    }
}
