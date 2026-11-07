package com.careerassistant.core.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.cash.turbine.test
import com.careerassistant.core.domain.model.ThemePreference
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreUserPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun TestScope.createRepository() = DataStoreUserPreferencesRepository(
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.root, "user_preferences.preferences_pb") },
        ),
    )

    @Test
    fun `theme defaults to system`() = runTest {
        val repository = createRepository()
        repository.userPreferences.test {
            assertEquals(ThemePreference.System, awaitItem().themePreference)
        }
    }

    @Test
    fun `theme updates are persisted and emitted`() = runTest {
        val repository = createRepository()
        repository.userPreferences.test {
            assertEquals(ThemePreference.System, awaitItem().themePreference)
            repository.setThemePreference(ThemePreference.Dark)
            assertEquals(ThemePreference.Dark, awaitItem().themePreference)
            repository.setThemePreference(ThemePreference.Light)
            assertEquals(ThemePreference.Light, awaitItem().themePreference)
        }
    }

    @Test
    fun `unknown stored values fall back to system`() {
        assertEquals(ThemePreference.System, "Sepia".toThemePreference())
        assertEquals(ThemePreference.System, null.toThemePreference())
        assertEquals(ThemePreference.Dark, "Dark".toThemePreference())
    }
}
