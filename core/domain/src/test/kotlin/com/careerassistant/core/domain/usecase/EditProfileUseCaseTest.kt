package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.domain.model.SaveResult
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.testing.repository.FakeProfileRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class EditProfileUseCaseTest {

    private val repository = FakeProfileRepository()
    private val useCase = EditProfileUseCase(repository)
    private val stored get() = repository.profile.value

    @Test
    fun `invalid personal info is rejected and not stored`() = runTest {
        val result = useCase.savePersonalInfo(PersonalInfo(fullName = "", email = "nope"))

        assertEquals(
            SaveResult.Invalid(mapOf(ProfileField.FullName to FieldError.Required, ProfileField.Email to FieldError.InvalidEmail)),
            result,
        )
        assertEquals(UserProfile.Empty, stored)
    }

    @Test
    fun `valid personal info is stored trimmed`() = runTest {
        val result = useCase.savePersonalInfo(PersonalInfo(fullName = "  Deniz Kaya ", email = " deniz@example.com "))

        assertEquals(SaveResult.Saved, result)
        assertEquals("Deniz Kaya", stored.personalInfo.fullName)
        assertEquals("deniz@example.com", stored.personalInfo.email)
    }

    @Test
    fun `saving a current role drops its end date`() = runTest {
        useCase.saveExperience(
            WorkExperience(title = " Dev ", company = "Acme", isCurrent = true, endDate = LocalDate.of(2020, 1, 1)),
        )

        val saved = stored.experiences.single()
        assertEquals("Dev", saved.title)
        assertNull(saved.endDate)
    }

    @Test
    fun `duplicate skills are rejected against the stored profile`() = runTest {
        assertEquals(SaveResult.Saved, useCase.addSkill(Skill(name = "Kotlin")))
        assertEquals(
            SaveResult.Invalid(mapOf(ProfileField.SkillName to FieldError.Duplicate)),
            useCase.addSkill(Skill(name = "kotlin")),
        )
        assertEquals(1, stored.skills.size)

        useCase.deleteSkill(stored.skills.single().id)
        assertEquals(emptyList<Skill>(), stored.skills)
    }

    @Test
    fun `preferred positions are added trimmed and removed`() = runTest {
        useCase.savePersonalInfo(PersonalInfo(fullName = "Deniz"))
        useCase.addPreferredPosition("  Android Lead ")
        assertEquals(listOf("Android Lead"), stored.personalInfo.preferredPositions)
        // Other personal info is preserved.
        assertEquals("Deniz", stored.personalInfo.fullName)

        useCase.removePreferredPosition("Android Lead")
        assertEquals(emptyList<String>(), stored.personalInfo.preferredPositions)
    }
}
