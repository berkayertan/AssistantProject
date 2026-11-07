package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.core.domain.model.UserPreferences
import com.careerassistant.core.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveUserPreferencesUseCase @Inject constructor(
    private val repository: UserPreferencesRepository,
) {
    operator fun invoke(): Flow<UserPreferences> = repository.userPreferences
}

class SetRemindersEnabledUseCase @Inject constructor(
    private val repository: UserPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean) = repository.setRemindersEnabled(enabled)
}

class UpdateThemePreferenceUseCase @Inject constructor(
    private val repository: UserPreferencesRepository,
) {
    suspend operator fun invoke(themePreference: ThemePreference) =
        repository.setThemePreference(themePreference)
}
