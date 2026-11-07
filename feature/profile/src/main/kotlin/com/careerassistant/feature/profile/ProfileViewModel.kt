package com.careerassistant.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.common.result.DataResult
import com.careerassistant.core.common.result.asResult
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.domain.model.SaveResult
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.repository.BackupResult
import com.careerassistant.core.domain.usecase.DeleteAllUserDataUseCase
import com.careerassistant.core.domain.usecase.ExportBackupUseCase
import com.careerassistant.core.domain.usecase.RestoreBackupUseCase
import com.careerassistant.core.domain.usecase.EditProfileUseCase
import com.careerassistant.core.domain.usecase.ObserveUserPreferencesUseCase
import com.careerassistant.core.domain.usecase.ObserveUserProfileUseCase
import com.careerassistant.core.domain.repository.ReminderScheduler
import com.careerassistant.core.domain.usecase.SetRemindersEnabledUseCase
import com.careerassistant.core.domain.usecase.UpdateThemePreferenceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    observeProfile: ObserveUserProfileUseCase,
    observeUserPreferences: ObserveUserPreferencesUseCase,
    private val updateThemePreference: UpdateThemePreferenceUseCase,
    private val setRemindersEnabled: SetRemindersEnabledUseCase,
    private val reminderScheduler: ReminderScheduler,
    private val editProfile: EditProfileUseCase,
    private val deleteAllUserData: DeleteAllUserDataUseCase,
    private val exportBackup: ExportBackupUseCase,
    private val restoreBackup: RestoreBackupUseCase,
) : ViewModel() {

    /** Incremented on retry so the upstream flows are re-collected. */
    private val loadRequests = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ProfileUiState> = loadRequests
        .flatMapLatest {
            combine(observeProfile(), observeUserPreferences()) { profile, preferences ->
                ProfileUiState.Success(
                    profile = profile,
                    themePreference = preferences.themePreference,
                    remindersEnabled = preferences.remindersEnabled,
                )
            }.asResult()
        }
        .map { result ->
            when (result) {
                DataResult.Loading -> ProfileUiState.Loading
                is DataResult.Success -> result.data
                is DataResult.Error -> ProfileUiState.Error
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = ProfileUiState.Loading,
        )

    private val _overlay = MutableStateFlow(ProfileOverlay())
    val overlay: StateFlow<ProfileOverlay> = _overlay.asStateFlow()

    fun onAction(action: ProfileAction) {
        when (action) {
            ProfileAction.Retry -> loadRequests.update { it + 1 }
            is ProfileAction.SelectTheme -> viewModelScope.launch { updateThemePreference(action.themePreference) }
            is ProfileAction.SetReminders -> viewModelScope.launch {
                setRemindersEnabled(action.enabled)
                // Show today's reminders straight away, so the user sees what to expect.
                if (action.enabled) reminderScheduler.checkNow()
            }
            ProfileAction.CheckRemindersNow -> reminderScheduler.checkNow()

            ProfileAction.EditPersonalDetails -> open(ProfileEditor.PersonalDetails(currentInfo()))
            ProfileAction.EditSummary -> open(ProfileEditor.Summary(currentInfo()))
            ProfileAction.EditCareerGoals -> open(ProfileEditor.CareerGoals(currentInfo()))
            ProfileAction.AddExperience -> open(ProfileEditor.Experience(WorkExperience()))
            is ProfileAction.EditExperience -> open(ProfileEditor.Experience(action.experience))
            ProfileAction.AddEducation -> open(ProfileEditor.EducationEntry(Education()))
            is ProfileAction.EditEducation -> open(ProfileEditor.EducationEntry(action.education))
            ProfileAction.AddSkill -> open(ProfileEditor.NewSkill(Skill()))
            ProfileAction.AddPreferredPosition -> open(ProfileEditor.NewPreferredPosition(""))

            is ProfileAction.UpdateEditor -> _overlay.update {
                // Editing a field clears the errors shown for the previous attempt.
                it.copy(editor = action.editor.withoutErrors(), saveFailed = false)
            }
            ProfileAction.SaveEditor -> saveEditor()
            ProfileAction.DeleteEditorEntry -> deleteEditorEntry()
            ProfileAction.DismissEditor -> _overlay.update { it.copy(editor = null, isSaving = false, saveFailed = false) }

            is ProfileAction.DeleteSkill -> launchWrite { editProfile.deleteSkill(action.id) }
            is ProfileAction.RemovePreferredPosition -> launchWrite { editProfile.removePreferredPosition(action.position) }

            ProfileAction.RequestDeleteAllData -> _overlay.update { it.copy(confirmDeleteAllData = true) }
            ProfileAction.DismissDeleteAllData -> _overlay.update { it.copy(confirmDeleteAllData = false) }
            is ProfileAction.ExportBackup -> runBackup(isRestore = false) { exportBackup(action.uri) }
            is ProfileAction.RestoreBackup -> runBackup(isRestore = true) { restoreBackup(action.uri) }
            ProfileAction.DismissBackupResult -> _overlay.update { it.copy(backupResult = null) }
            ProfileAction.ConfirmDeleteAllData -> {
                _overlay.update { it.copy(confirmDeleteAllData = false) }
                launchWrite { deleteAllUserData() }
            }
        }
    }

    private fun runBackup(isRestore: Boolean, block: suspend () -> BackupResult) {
        if (_overlay.value.backupInProgress) return
        _overlay.update { it.copy(backupInProgress = true) }
        viewModelScope.launch {
            val result = block()
            _overlay.update { it.copy(backupInProgress = false, backupResult = BackupOutcome(isRestore, result)) }
        }
    }

    private fun currentProfile(): UserProfile =
        (uiState.value as? ProfileUiState.Success)?.profile ?: UserProfile.Empty

    private fun currentInfo(): PersonalInfo = currentProfile().personalInfo

    private fun open(editor: ProfileEditor) = _overlay.update { ProfileOverlay(editor = editor) }

    private fun saveEditor() {
        val state = _overlay.value
        val editor = state.editor ?: return
        if (state.isSaving) return
        _overlay.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val result = try {
                save(editor)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _overlay.update { it.copy(isSaving = false, saveFailed = true) }
                return@launch
            }
            _overlay.update {
                when (result) {
                    SaveResult.Saved -> ProfileOverlay()
                    is SaveResult.Invalid -> it.copy(editor = editor.withErrors(result.errors), isSaving = false)
                }
            }
        }
    }

    private suspend fun save(editor: ProfileEditor): SaveResult<ProfileField> = when (editor) {
        is ProfileEditor.PersonalDetails -> editProfile.savePersonalInfo(editor.info)
        is ProfileEditor.Summary -> editProfile.savePersonalInfo(editor.info)
        is ProfileEditor.CareerGoals -> editProfile.savePersonalInfo(editor.info)
        is ProfileEditor.Experience -> editProfile.saveExperience(editor.experience)
        is ProfileEditor.EducationEntry -> editProfile.saveEducation(editor.education)
        is ProfileEditor.NewSkill -> editProfile.addSkill(editor.skill)
        is ProfileEditor.NewPreferredPosition -> editProfile.addPreferredPosition(editor.position)
    }

    private fun deleteEditorEntry() {
        val editor = _overlay.value.editor
        _overlay.value = ProfileOverlay()
        when {
            editor is ProfileEditor.Experience && !editor.isNew ->
                launchWrite { editProfile.deleteExperience(editor.experience.id) }
            editor is ProfileEditor.EducationEntry && !editor.isNew ->
                launchWrite { editProfile.deleteEducation(editor.education.id) }
        }
    }

    /** Fire-and-forget write; the screen updates through the observed profile. */
    private fun launchWrite(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _overlay.update { it.copy(saveFailed = true) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun ProfileEditor.withoutErrors(): ProfileEditor = withErrors(emptyMap())

private fun ProfileEditor.withErrors(errors: Map<ProfileField, FieldError>): ProfileEditor =
    when (this) {
        is ProfileEditor.PersonalDetails -> copy(errors = errors)
        is ProfileEditor.Summary -> copy(errors = errors)
        is ProfileEditor.CareerGoals -> copy(errors = errors)
        is ProfileEditor.Experience -> copy(errors = errors)
        is ProfileEditor.EducationEntry -> copy(errors = errors)
        is ProfileEditor.NewSkill -> copy(errors = errors)
        is ProfileEditor.NewPreferredPosition -> copy(errors = errors)
    }
