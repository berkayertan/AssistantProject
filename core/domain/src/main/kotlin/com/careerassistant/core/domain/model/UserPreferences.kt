package com.careerassistant.core.domain.model

data class UserPreferences(
    val themePreference: ThemePreference,
    /** Daily reminders about interviews, follow-ups and practice. Off until the user turns them on. */
    val remindersEnabled: Boolean = false,
)

enum class ThemePreference {
    System,
    Light,
    Dark,
}
