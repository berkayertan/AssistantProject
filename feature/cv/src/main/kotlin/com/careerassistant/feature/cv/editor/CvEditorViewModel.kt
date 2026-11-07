package com.careerassistant.feature.cv.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.domain.model.ProfileValidator
import com.careerassistant.core.domain.model.ResumeContent
import com.careerassistant.core.domain.model.ResumeField
import com.careerassistant.core.domain.model.SaveResult
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.domain.usecase.ObserveResumeUseCase
import com.careerassistant.core.domain.usecase.UpdateResumeUseCase
import com.careerassistant.feature.cv.navigation.ARG_RESUME_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CvEditorUiState {
    data object Loading : CvEditorUiState
    data object NotFound : CvEditorUiState

    data class Editing(
        val title: String,
        val content: ResumeContent,
        val originalTitle: String,
        val originalContent: ResumeContent,
        val errors: Map<ResumeField, FieldError> = emptyMap(),
        val sheet: EntrySheet? = null,
        val isSaving: Boolean = false,
        val confirmDiscard: Boolean = false,
        val saveFailed: Boolean = false,
    ) : CvEditorUiState {
        val hasChanges: Boolean get() = title != originalTitle || content != originalContent
    }

    /** Saved or discarded: the screen closes. */
    data object Finished : CvEditorUiState
}

enum class ListKind { Projects, Certifications, Languages }

/** The entry being added or edited in a bottom sheet. [index] is null for a new entry. */
sealed interface EntrySheet {
    val errors: Map<ProfileField, FieldError>

    data class ExperienceEntry(
        val index: Int?,
        val value: WorkExperience,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : EntrySheet

    data class EducationEntry(
        val index: Int?,
        val value: Education,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : EntrySheet

    data class SkillEntry(
        val value: Skill,
        override val errors: Map<ProfileField, FieldError> = emptyMap(),
    ) : EntrySheet

    data class ListEntry(val kind: ListKind, val value: String) : EntrySheet {
        override val errors: Map<ProfileField, FieldError> get() = emptyMap()
    }
}

sealed interface CvEditorAction {
    data class UpdateTitle(val title: String) : CvEditorAction
    data class UpdateContent(val content: ResumeContent) : CvEditorAction

    data class OpenExperience(val index: Int?) : CvEditorAction
    data class OpenEducation(val index: Int?) : CvEditorAction
    data object OpenSkill : CvEditorAction
    data class OpenListItem(val kind: ListKind) : CvEditorAction
    data class UpdateSheet(val sheet: EntrySheet) : CvEditorAction
    data object SaveSheet : CvEditorAction
    data object DeleteSheetEntry : CvEditorAction
    data object DismissSheet : CvEditorAction

    data class RemoveSkill(val index: Int) : CvEditorAction
    data class RemoveListItem(val kind: ListKind, val index: Int) : CvEditorAction

    data object Save : CvEditorAction
    data object Close : CvEditorAction
    data object ConfirmDiscard : CvEditorAction
    data object DismissDiscard : CvEditorAction
}

/**
 * Edits a CV as a whole: entries are changed in memory and the CV is stored in one go
 * on save, so leaving without saving changes nothing.
 */
@HiltViewModel
class CvEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeResume: ObserveResumeUseCase,
    private val updateResume: UpdateResumeUseCase,
) : ViewModel() {

    private val resumeId: Long = checkNotNull(savedStateHandle.get<Long>(ARG_RESUME_ID))

    private val _uiState = MutableStateFlow<CvEditorUiState>(CvEditorUiState.Loading)
    val uiState: StateFlow<CvEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val resume = observeResume(resumeId).first()
            _uiState.value = if (resume == null) {
                CvEditorUiState.NotFound
            } else {
                CvEditorUiState.Editing(resume.title, resume.content, resume.title, resume.content)
            }
        }
    }

    fun onAction(action: CvEditorAction) {
        when (action) {
            is CvEditorAction.UpdateTitle -> edit { it.copy(title = action.title, errors = emptyMap(), saveFailed = false) }
            is CvEditorAction.UpdateContent -> edit { it.copy(content = action.content, errors = emptyMap(), saveFailed = false) }

            is CvEditorAction.OpenExperience -> edit { state ->
                val existing = action.index?.let(state.content.experiences::getOrNull)
                state.copy(sheet = EntrySheet.ExperienceEntry(action.index.takeIf { existing != null }, existing ?: WorkExperience()))
            }
            is CvEditorAction.OpenEducation -> edit { state ->
                val existing = action.index?.let(state.content.education::getOrNull)
                state.copy(sheet = EntrySheet.EducationEntry(action.index.takeIf { existing != null }, existing ?: Education()))
            }
            CvEditorAction.OpenSkill -> edit { it.copy(sheet = EntrySheet.SkillEntry(Skill())) }
            is CvEditorAction.OpenListItem -> edit { it.copy(sheet = EntrySheet.ListEntry(action.kind, "")) }
            is CvEditorAction.UpdateSheet -> edit { it.copy(sheet = action.sheet.withoutErrors()) }
            CvEditorAction.SaveSheet -> edit(::applySheet)
            CvEditorAction.DeleteSheetEntry -> edit(::deleteSheetEntry)
            CvEditorAction.DismissSheet -> edit { it.copy(sheet = null) }

            is CvEditorAction.RemoveSkill -> edit { it.copy(content = it.content.copy(skills = it.content.skills.without(action.index))) }
            is CvEditorAction.RemoveListItem -> edit { state ->
                state.copy(content = state.content.withList(action.kind, state.content.list(action.kind).without(action.index)))
            }

            CvEditorAction.Save -> save()
            CvEditorAction.Close -> {
                val state = _uiState.value
                if (state is CvEditorUiState.Editing && state.hasChanges) {
                    edit { it.copy(confirmDiscard = true) }
                } else {
                    _uiState.value = CvEditorUiState.Finished
                }
            }
            CvEditorAction.ConfirmDiscard -> _uiState.value = CvEditorUiState.Finished
            CvEditorAction.DismissDiscard -> edit { it.copy(confirmDiscard = false) }
        }
    }

    /** Validates the open sheet; on success merges it into the draft and closes it. */
    private fun applySheet(state: CvEditorUiState.Editing): CvEditorUiState.Editing {
        val content = state.content
        return when (val sheet = state.sheet ?: return state) {
            is EntrySheet.ExperienceEntry -> {
                val errors = ProfileValidator.validate(sheet.value)
                if (errors.isNotEmpty()) return state.copy(sheet = sheet.copy(errors = errors))
                val value = sheet.value.let { if (it.isCurrent) it.copy(endDate = null) else it }
                state.copy(content = content.copy(experiences = content.experiences.put(sheet.index, value)), sheet = null)
            }
            is EntrySheet.EducationEntry -> {
                val errors = ProfileValidator.validate(sheet.value)
                if (errors.isNotEmpty()) return state.copy(sheet = sheet.copy(errors = errors))
                state.copy(content = content.copy(education = content.education.put(sheet.index, sheet.value)), sheet = null)
            }
            is EntrySheet.SkillEntry -> {
                val errors = ProfileValidator.validateNewSkill(sheet.value, content.skills)
                if (errors.isNotEmpty()) return state.copy(sheet = sheet.copy(errors = errors))
                val skill = sheet.value.copy(name = sheet.value.name.trim())
                state.copy(content = content.copy(skills = content.skills + skill), sheet = null)
            }
            is EntrySheet.ListEntry -> {
                val value = sheet.value.trim()
                if (value.isEmpty()) return state.copy(sheet = null)
                state.copy(content = content.withList(sheet.kind, content.list(sheet.kind) + value), sheet = null)
            }
        }
    }

    private fun deleteSheetEntry(state: CvEditorUiState.Editing): CvEditorUiState.Editing {
        val content = state.content
        return when (val sheet = state.sheet) {
            is EntrySheet.ExperienceEntry -> sheet.index?.let {
                state.copy(content = content.copy(experiences = content.experiences.without(it)), sheet = null)
            }
            is EntrySheet.EducationEntry -> sheet.index?.let {
                state.copy(content = content.copy(education = content.education.without(it)), sheet = null)
            }
            else -> null
        } ?: state.copy(sheet = null)
    }

    private fun save() {
        val state = _uiState.value as? CvEditorUiState.Editing ?: return
        if (state.isSaving) return
        _uiState.value = state.copy(isSaving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                when (val result = updateResume(resumeId, state.title, state.content)) {
                    SaveResult.Saved -> _uiState.value = CvEditorUiState.Finished
                    is SaveResult.Invalid -> edit { it.copy(isSaving = false, errors = result.errors) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                edit { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    private inline fun edit(transform: (CvEditorUiState.Editing) -> CvEditorUiState.Editing) {
        _uiState.update { if (it is CvEditorUiState.Editing) transform(it) else it }
    }
}

private fun EntrySheet.withoutErrors(): EntrySheet = when (this) {
    is EntrySheet.ExperienceEntry -> copy(errors = emptyMap())
    is EntrySheet.EducationEntry -> copy(errors = emptyMap())
    is EntrySheet.SkillEntry -> copy(errors = emptyMap())
    is EntrySheet.ListEntry -> this
}

internal fun ResumeContent.list(kind: ListKind): List<String> = when (kind) {
    ListKind.Projects -> projects
    ListKind.Certifications -> certifications
    ListKind.Languages -> languages
}

private fun ResumeContent.withList(kind: ListKind, items: List<String>): ResumeContent = when (kind) {
    ListKind.Projects -> copy(projects = items)
    ListKind.Certifications -> copy(certifications = items)
    ListKind.Languages -> copy(languages = items)
}

/** Replaces the item at [index], or appends when [index] is null. */
private fun <T> List<T>.put(index: Int?, item: T): List<T> =
    if (index == null) this + item else mapIndexed { i, old -> if (i == index) item else old }

private fun <T> List<T>.without(index: Int): List<T> = filterIndexed { i, _ -> i != index }
