package com.careerassistant.feature.applications.editor

import com.careerassistant.core.domain.model.ApplicationDetails
import com.careerassistant.core.domain.model.ApplicationField
import com.careerassistant.core.domain.model.FieldError

sealed interface ApplicationEditorUiState {
    data object Loading : ApplicationEditorUiState

    /** The application was deleted elsewhere or the id is unknown. */
    data object NotFound : ApplicationEditorUiState

    data class Editing(
        val isNew: Boolean,
        val details: ApplicationDetails,
        /** What was last stored; used to detect unsaved changes. */
        val original: ApplicationDetails,
        val errors: Map<ApplicationField, FieldError> = emptyMap(),
        val isSaving: Boolean = false,
        val dialog: EditorDialog? = null,
        /** A storage error from the last save or delete attempt. */
        val failure: EditorFailure? = null,
    ) : ApplicationEditorUiState {
        val hasChanges: Boolean get() = details != original
    }

    /** Saved or deleted: the screen should close. */
    data object Finished : ApplicationEditorUiState
}

enum class EditorFailure {
    Save,
    Delete,
}

enum class EditorDialog {
    ConfirmDelete,
    ConfirmDiscard,
}

sealed interface ApplicationEditorAction {
    data class Update(val details: ApplicationDetails) : ApplicationEditorAction
    data object Save : ApplicationEditorAction
    /** Back pressed: closes, or asks first when there are unsaved changes. */
    data object Close : ApplicationEditorAction
    data object ConfirmDiscard : ApplicationEditorAction
    data object RequestDelete : ApplicationEditorAction
    data object ConfirmDelete : ApplicationEditorAction
    data object DismissDialog : ApplicationEditorAction
}
