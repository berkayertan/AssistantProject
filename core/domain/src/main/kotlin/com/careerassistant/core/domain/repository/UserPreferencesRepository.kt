package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.core.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val userPreferences: Flow<UserPreferences>

    suspend fun setThemePreference(themePreference: ThemePreference)

    suspend fun setRemindersEnabled(enabled: Boolean)
}
