package com.careerassistant.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.core.domain.model.UserPreferences
import com.careerassistant.core.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

internal class DataStoreUserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserPreferencesRepository {

    override val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            // A corrupted or unreadable file falls back to defaults instead of crashing.
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            UserPreferences(
                themePreference = preferences[Keys.THEME].toThemePreference(),
                remindersEnabled = preferences[Keys.REMINDERS] ?: false,
            )
        }
        .distinctUntilChanged()

    override suspend fun setThemePreference(themePreference: ThemePreference) {
        dataStore.edit { it[Keys.THEME] = themePreference.name }
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.REMINDERS] = enabled }
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val REMINDERS = booleanPreferencesKey("reminders_enabled")
    }
}

internal fun String?.toThemePreference(): ThemePreference =
    ThemePreference.entries.firstOrNull { it.name == this } ?: ThemePreference.System
