package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.domain.model.ProfileValidator
import com.careerassistant.core.domain.model.SaveResult
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ObserveUserProfileUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    operator fun invoke(): Flow<UserProfile> = repository.observeProfile()
}

/**
 * All edits to the profile. Each save validates first and stores trimmed values only
 * when the input is valid, so invalid data never reaches the database.
 */
class EditProfileUseCase @Inject constructor(
    private val repository: ProfileRepository,
) {
    suspend fun savePersonalInfo(info: PersonalInfo): SaveResult<ProfileField> {
        val errors = ProfileValidator.validate(info)
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        repository.savePersonalInfo(info.trimmed())
        return SaveResult.Saved
    }

    suspend fun saveExperience(experience: WorkExperience): SaveResult<ProfileField> {
        val errors = ProfileValidator.validate(experience)
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        repository.saveExperience(
            experience.copy(
                title = experience.title.trim(),
                company = experience.company.trim(),
                location = experience.location.trim(),
                description = experience.description.trim(),
                // A current role has no end date, whatever the form still holds.
                endDate = if (experience.isCurrent) null else experience.endDate,
            ),
        )
        return SaveResult.Saved
    }

    suspend fun deleteExperience(id: Long) = repository.deleteExperience(id)

    suspend fun saveEducation(education: Education): SaveResult<ProfileField> {
        val errors = ProfileValidator.validate(education)
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        repository.saveEducation(
            education.copy(
                institution = education.institution.trim(),
                degree = education.degree.trim(),
                fieldOfStudy = education.fieldOfStudy.trim(),
                description = education.description.trim(),
            ),
        )
        return SaveResult.Saved
    }

    suspend fun deleteEducation(id: Long) = repository.deleteEducation(id)

    suspend fun addSkill(skill: Skill): SaveResult<ProfileField> {
        val existing = repository.observeProfile().first().skills
        val errors = ProfileValidator.validateNewSkill(skill, existing)
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        repository.saveSkill(skill.copy(name = skill.name.trim()))
        return SaveResult.Saved
    }

    suspend fun deleteSkill(id: Long) = repository.deleteSkill(id)

    suspend fun addPreferredPosition(position: String): SaveResult<ProfileField> {
        val info = repository.observeProfile().first().personalInfo
        val errors = ProfileValidator.validateNewPosition(position, info.preferredPositions)
        if (errors.isNotEmpty()) return SaveResult.Invalid(errors)
        repository.savePersonalInfo(info.copy(preferredPositions = info.preferredPositions + position.trim()))
        return SaveResult.Saved
    }

    suspend fun removePreferredPosition(position: String) {
        val info = repository.observeProfile().first().personalInfo
        repository.savePersonalInfo(info.copy(preferredPositions = info.preferredPositions - position))
    }

    private fun PersonalInfo.trimmed() = copy(
        fullName = fullName.trim(),
        headline = headline.trim(),
        email = email.trim(),
        phone = phone.trim(),
        location = location.trim(),
        summary = summary.trim(),
        careerGoals = careerGoals.trim(),
    )
}
