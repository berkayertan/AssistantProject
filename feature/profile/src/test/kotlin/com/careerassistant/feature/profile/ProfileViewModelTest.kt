package com.careerassistant.feature.profile

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.usecase.DeleteAllUserDataUseCase
import com.careerassistant.core.domain.usecase.EditProfileUseCase
import com.careerassistant.core.domain.usecase.ObserveUserPreferencesUseCase
import com.careerassistant.core.domain.usecase.ObserveUserProfileUseCase
import com.careerassistant.core.domain.repository.BackupResult
import com.careerassistant.core.domain.usecase.ExportBackupUseCase
import com.careerassistant.core.domain.usecase.RestoreBackupUseCase
import com.careerassistant.core.domain.usecase.SetRemindersEnabledUseCase
import com.careerassistant.core.domain.usecase.UpdateThemePreferenceUseCase
import com.careerassistant.core.testing.MainDispatcherRule
import com.careerassistant.core.testing.awaitSettledItem
import com.careerassistant.core.testing.repository.FakeProfileRepository
import com.careerassistant.core.testing.repository.FakeBackupRepository
import com.careerassistant.core.testing.repository.FakeReminderScheduler
import com.careerassistant.core.testing.repository.FakeUserDataRepository
import com.careerassistant.core.testing.repository.FakeUserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val experience = WorkExperience(id = 1, title = "Android Developer", company = "Fintory")
    private val profiles = FakeProfileRepository(
        UserProfile(
            personalInfo = PersonalInfo(fullName = "Deniz Kaya", preferredPositions = listOf("Android Lead")),
            experiences = listOf(experience),
            education = emptyList(),
            skills = listOf(Skill(id = 1, name = "Kotlin")),
        ),
    )
    private val preferences = FakeUserPreferencesRepository()
    private val scheduler = FakeReminderScheduler()
    private val backups = FakeBackupRepository(BackupResult.Done(12))
    private val userData = FakeUserDataRepository(onDeleteAll = { profiles.profile.value = UserProfile.Empty })

    private fun createViewModel() = ProfileViewModel(
        observeProfile = ObserveUserProfileUseCase(profiles),
        observeUserPreferences = ObserveUserPreferencesUseCase(preferences),
        updateThemePreference = UpdateThemePreferenceUseCase(preferences),
        setRemindersEnabled = SetRemindersEnabledUseCase(preferences),
        reminderScheduler = scheduler,
        editProfile = EditProfileUseCase(profiles),
        deleteAllUserData = DeleteAllUserDataUseCase(userData),
        exportBackup = ExportBackupUseCase(backups),
        restoreBackup = RestoreBackupUseCase(backups),
    )

    @Test
    fun `shows the stored profile and theme`() = runTest {
        val viewModel = createViewModel()
        assertEquals(ProfileUiState.Loading, viewModel.uiState.value)
        viewModel.uiState.test {
            val state = awaitSuccess()
            assertEquals("Deniz Kaya", state.profile.personalInfo.fullName)
            assertEquals(ThemePreference.System, state.themePreference)
        }
    }

    @Test
    fun `selecting a theme saves it and updates the state`() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onAction(ProfileAction.SelectTheme(ThemePreference.Dark))
            assertEquals(ThemePreference.Dark, awaitSuccess().themePreference)
        }
    }

    @Test
    fun `editing personal details saves and closes the sheet`() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onAction(ProfileAction.EditPersonalDetails)
            val editor = viewModel.overlay.value.editor as ProfileEditor.PersonalDetails
            assertEquals("Deniz Kaya", editor.info.fullName)

            viewModel.onAction(ProfileAction.UpdateEditor(editor.copy(info = editor.info.copy(headline = "Android Lead"))))
            viewModel.onAction(ProfileAction.SaveEditor)

            assertNull(viewModel.overlay.value.editor)
            assertEquals("Android Lead", awaitSuccess().profile.personalInfo.headline)
        }
    }

    @Test
    fun `invalid input keeps the sheet open with errors until the user edits`() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onAction(ProfileAction.AddSkill)
            viewModel.onAction(ProfileAction.UpdateEditor(ProfileEditor.NewSkill(Skill(name = "kotlin"))))
            viewModel.onAction(ProfileAction.SaveEditor)

            val editor = viewModel.overlay.value.editor as ProfileEditor.NewSkill
            assertEquals(mapOf(ProfileField.SkillName to FieldError.Duplicate), editor.errors)

            viewModel.onAction(ProfileAction.UpdateEditor(editor.copy(skill = Skill(name = "Compose"))))
            assertTrue(viewModel.overlay.value.editor!!.errors.isEmpty())
            viewModel.onAction(ProfileAction.SaveEditor)
            assertEquals(listOf("Kotlin", "Compose"), awaitSuccess().profile.skills.map { it.name })
        }
    }

    @Test
    fun `existing entries can be deleted from their editor`() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onAction(ProfileAction.EditExperience(experience))
            viewModel.onAction(ProfileAction.DeleteEditorEntry)
            assertNull(viewModel.overlay.value.editor)
            assertTrue(awaitSuccess().profile.experiences.isEmpty())
        }
    }

    @Test
    fun `chips remove skills and preferred positions`() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onAction(ProfileAction.DeleteSkill(1))
            assertTrue(awaitSuccess().profile.skills.isEmpty())
            viewModel.onAction(ProfileAction.RemovePreferredPosition("Android Lead"))
            assertTrue(awaitSuccess().profile.personalInfo.preferredPositions.isEmpty())
        }
    }

    @Test
    fun `deleting all data requires confirmation`() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitSuccess()
            viewModel.onAction(ProfileAction.RequestDeleteAllData)
            assertTrue(viewModel.overlay.value.confirmDeleteAllData)
            viewModel.onAction(ProfileAction.DismissDeleteAllData)
            assertEquals(0, userData.deleteAllCalls)

            viewModel.onAction(ProfileAction.RequestDeleteAllData)
            viewModel.onAction(ProfileAction.ConfirmDeleteAllData)
            assertEquals(1, userData.deleteAllCalls)
            assertEquals(UserProfile.Empty, awaitSuccess().profile)
        }
    }

    @Test
    fun `storage failure keeps the editor open and reports it`() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitSuccess()
            profiles.failWrites = IOException("disk full")
            viewModel.onAction(ProfileAction.EditSummary)
            viewModel.onAction(ProfileAction.SaveEditor)
            val overlay = viewModel.overlay.value
            assertTrue(overlay.saveFailed)
            assertTrue(overlay.editor is ProfileEditor.Summary)
        }
    }

    private suspend fun ReceiveTurbine<ProfileUiState>.awaitSuccess() =
        awaitSettledItem { it == ProfileUiState.Loading } as ProfileUiState.Success

    @Test
    fun `reminders can be turned on, which checks right away, and a backup reports its result`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(ProfileAction.SetReminders(true))
        assertEquals(true, preferences.userPreferences.first().remindersEnabled)
        assertEquals(1, scheduler.checks)

        viewModel.onAction(ProfileAction.ExportBackup("content://backup.json"))
        assertEquals(listOf("content://backup.json"), backups.exported)
        assertEquals(BackupOutcome(isRestore = false, result = BackupResult.Done(12)), viewModel.overlay.value.backupResult)

        viewModel.onAction(ProfileAction.DismissBackupResult)
        assertEquals(null, viewModel.overlay.value.backupResult)
    }
}
