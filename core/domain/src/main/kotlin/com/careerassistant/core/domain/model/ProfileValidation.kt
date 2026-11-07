package com.careerassistant.core.domain.model

/** Form fields of the profile editors that can carry a validation error. */
enum class ProfileField {
    FullName,
    Email,
    Title,
    Company,
    Institution,
    Dates,
    SkillName,
    Position,
}

/** Validation rules for profile input. Pure functions so they are trivial to test. */
object ProfileValidator {

    // Deliberately permissive: one "@", something on each side and a dot in the domain.
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    const val MAX_SKILL_LENGTH = 40
    const val MAX_POSITION_LENGTH = 60

    fun validate(info: PersonalInfo): Map<ProfileField, FieldError> = buildMap {
        if (info.fullName.isBlank()) put(ProfileField.FullName, FieldError.Required)
        if (info.email.isNotBlank() && !EMAIL.matches(info.email.trim())) {
            put(ProfileField.Email, FieldError.InvalidEmail)
        }
    }

    fun validate(experience: WorkExperience): Map<ProfileField, FieldError> = buildMap {
        if (experience.title.isBlank()) put(ProfileField.Title, FieldError.Required)
        if (experience.company.isBlank()) put(ProfileField.Company, FieldError.Required)
        val start = experience.startDate
        val end = experience.endDate
        if (!experience.isCurrent && start != null && end != null && end.isBefore(start)) {
            put(ProfileField.Dates, FieldError.EndBeforeStart)
        }
    }

    fun validate(education: Education): Map<ProfileField, FieldError> = buildMap {
        if (education.institution.isBlank()) put(ProfileField.Institution, FieldError.Required)
        val start = education.startDate
        val end = education.endDate
        if (start != null && end != null && end.isBefore(start)) put(ProfileField.Dates, FieldError.EndBeforeStart)
    }

    fun validateNewSkill(skill: Skill, existing: List<Skill>): Map<ProfileField, FieldError> {
        val name = skill.name.trim()
        val error = when {
            name.isEmpty() -> FieldError.Required
            name.length > MAX_SKILL_LENGTH -> FieldError.TooLong
            // Id 0 means "not stored yet", so it never identifies the same skill.
            existing.any { (skill.id == 0L || it.id != skill.id) && it.name.trim().equals(name, ignoreCase = true) } ->
                FieldError.Duplicate
            else -> null
        }
        return error?.let { mapOf(ProfileField.SkillName to it) }.orEmpty()
    }

    fun validateNewPosition(position: String, existing: List<String>): Map<ProfileField, FieldError> {
        val value = position.trim()
        val error = when {
            value.isEmpty() -> FieldError.Required
            value.length > MAX_POSITION_LENGTH -> FieldError.TooLong
            existing.any { it.equals(value, ignoreCase = true) } -> FieldError.Duplicate
            else -> null
        }
        return error?.let { mapOf(ProfileField.Position to it) }.orEmpty()
    }
}
