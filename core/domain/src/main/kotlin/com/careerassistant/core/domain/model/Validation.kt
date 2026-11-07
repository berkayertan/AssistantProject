package com.careerassistant.core.domain.model

/** Why a form field was rejected. The presentation layer maps each to a message. */
enum class FieldError {
    Required,
    InvalidEmail,
    InvalidUrl,
    EndBeforeStart,
    Duplicate,
    TooLong,
    TooShort,
}

/** Outcome of saving user input: either stored, or rejected with per-field errors. */
sealed interface SaveResult<out F> {
    data object Saved : SaveResult<Nothing>
    data class Invalid<F>(val errors: Map<F, FieldError>) : SaveResult<F>
}
