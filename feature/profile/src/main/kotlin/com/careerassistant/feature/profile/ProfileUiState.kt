package com.careerassistant.feature.profile

import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.repository.BackupResult

sealed interface ProfileUiState {
    data object Loading : ProfileUiState

    data class Success(
        val profile: UserProfile,
        val themePreference: ThemePreference,
        val remindersEnabled: Boolean = false,
    ) : ProfileUiState

    data object Error : ProfileUiState
}

/**
 * Transient UI on top of the profile: the open editor sheet and confirmation dialog.
 * Kept apart from [ProfileUiState] so text fields read their value synchronously.
 */
data class ProfileOverlay(
    val editor: ProfileEditor? = null,
    val isSaving: Boolean = false,
    val confirmDeleteAllData: Boolean = false,
    /** Set when a write to storage failed; shown in the editor. */
    val saveFailed: Boolean = false,
    val backupInProgress: Boolean = false,
    /** Outcome of the last backup or restore, shown once in a dialog. */
    val backupResult: BackupOutcome? = null,
)

/** A finished backup or restore, for the result dialog. */
data class BackupOutcome(val isRestore: Boolean, val result: BackupResult)

/** The profile section being edited, holding the draft and its validation errors. */
sealed interface ProfileEditor {
    val errors: Map<ProfileField, FieldError>

    data class PersonalDetails(
        val info: PersonalInfo,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : ProfileEditor

    data class Summary(
        val info: PersonalInfo,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : ProfileEditor

    data class CareerGoals(
        val info: PersonalInfo,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : ProfileEditor

    data class Experience(
        val experience: WorkExperience,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : ProfileEditor {
        val isNew: Boolean get() = experience.id == 0L
    }

    data class EducationEntry(
        val education: Education,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : ProfileEditor {
        val isNew: Boolean get() = education.id == 0L
    }

    data class NewSkill(
        val skill: Skill,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : ProfileEditor

    data class NewPreferredPosition(
        val position: String,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : ProfileEditor
}

sealed interface ProfileAction {
    data object Retry : ProfileAction
    data class SelectTheme(val themePreference: ThemePreference) : ProfileAction
    data class SetReminders(val enabled: Boolean) : ProfileAction

    /** Runs today's reminder check right away. */
    data object CheckRemindersNow : ProfileAction

    // Opening editors
    data object EditPersonalDetails : ProfileAction
    data object EditSummary : ProfileAction
    data object EditCareerGoals : ProfileAction
    data object AddExperience : ProfileAction
    data class EditExperience(val experience: WorkExperience) : ProfileAction
    data object AddEducation : ProfileAction
    data class EditEducation(val education: Education) : ProfileAction
    data object AddSkill : ProfileAction
    data object AddPreferredPosition : ProfileAction

    // Inside an editor
    data class UpdateEditor(val editor: ProfileEditor) : ProfileAction
    data object SaveEditor : ProfileAction
    /** Deletes the experience or education entry open in the editor. */
    data object DeleteEditorEntry : ProfileAction
    data object DismissEditor : ProfileAction

    // Inline removals
    data class DeleteSkill(val id: Long) : ProfileAction
    data class RemovePreferredPosition(val position: String) : ProfileAction

    // Data management
    /** [uri] is the file the user picked in the system file picker. */
    data class ExportBackup(val uri: String) : ProfileAction
    data class RestoreBackup(val uri: String) : ProfileAction
    data object DismissBackupResult : ProfileAction

    data object RequestDeleteAllData : ProfileAction
    data object ConfirmDeleteAllData : ProfileAction
    data object DismissDeleteAllData : ProfileAction
}
