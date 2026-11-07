package com.careerassistant.core.testing.repository

import com.careerassistant.core.domain.model.JobPosting
import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.core.domain.model.UserPreferences
import com.careerassistant.core.domain.repository.BackupRepository
import com.careerassistant.core.domain.repository.BackupResult
import com.careerassistant.core.domain.repository.ReminderScheduler
import com.careerassistant.core.domain.repository.UserDataRepository
import com.careerassistant.core.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeUserPreferencesRepository(
    initial: UserPreferences = UserPreferences(ThemePreference.System),
) : UserPreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val userPreferences: Flow<UserPreferences> = state

    override suspend fun setThemePreference(themePreference: ThemePreference) {
        state.value = state.value.copy(themePreference = themePreference)
    }

    override suspend fun setRemindersEnabled(enabled: Boolean) {
        state.value = state.value.copy(remindersEnabled = enabled)
    }
}

/** Records calls; the profile and application fakes model the data itself. */
class FakeUserDataRepository(
    private val onDeleteAll: suspend () -> Unit = {},
    private val sampleCv: String = "",
    private val sampleJob: JobPosting = JobPosting(),
) : UserDataRepository {
    var seedCalls = 0
        private set
    var deleteAllCalls = 0
        private set

    override suspend fun seedSampleDataIfFirstLaunch() {
        seedCalls++
    }

    override suspend fun deleteAllUserData() {
        deleteAllCalls++
        onDeleteAll()
    }

    override fun sampleCvText(): String = sampleCv

    override fun sampleJobPosting(): JobPosting = sampleJob
}

/** Records what the app asked the reminder scheduler to do. */
class FakeReminderScheduler : ReminderScheduler {
    var enabled = false
        private set
    var checks = 0
        private set

    override fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }

    override fun checkNow() {
        checks++
    }
}

/** Returns [result] for every export and restore and records the files used. */
class FakeBackupRepository(var result: BackupResult = BackupResult.Done(0)) : BackupRepository {
    val exported = mutableListOf<String>()
    val restored = mutableListOf<String>()

    override suspend fun export(uri: String): BackupResult = result.also { exported += uri }

    override suspend fun restore(uri: String): BackupResult = result.also { restored += uri }
}
