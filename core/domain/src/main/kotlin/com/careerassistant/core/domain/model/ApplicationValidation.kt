package com.careerassistant.core.domain.model

enum class ApplicationField {
    Company,
    Position,
    JobUrl,
}

object ApplicationValidator {

    private val URL = Regex("^(https?://)?[^\\s/$.?#]+\\.[^\\s]+$", RegexOption.IGNORE_CASE)

    fun validate(details: ApplicationDetails): Map<ApplicationField, FieldError> = buildMap {
        if (details.company.isBlank()) put(ApplicationField.Company, FieldError.Required)
        if (details.position.isBlank()) put(ApplicationField.Position, FieldError.Required)
        if (details.jobUrl.isNotBlank() && !URL.matches(details.jobUrl.trim())) {
            put(ApplicationField.JobUrl, FieldError.InvalidUrl)
        }
    }
}
