package com.careerassistant.core.domain.model

/** Lightweight view of the user's profile used across screens. */
data class UserSummary(
    val fullName: String,
    val headline: String,
    val location: String,
    /** 0-100: how many profile sections are filled in. */
    val profileCompletion: Int,
) {
    val firstName: String get() = fullName.trim().substringBefore(' ')
}
