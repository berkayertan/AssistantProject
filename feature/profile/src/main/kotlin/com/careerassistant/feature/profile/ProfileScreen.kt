package com.careerassistant.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.core.designsystem.component.CareerTopAppBar
import com.careerassistant.core.designsystem.component.ConfirmationDialog
import com.careerassistant.core.designsystem.component.ErrorState
import com.careerassistant.core.designsystem.component.LoadingState
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.SkillLevel
import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.core.domain.model.WorkExperience
import com.careerassistant.core.ui.EducationCard
import com.careerassistant.core.ui.ExperienceCard
import com.careerassistant.core.ui.RemovableChips
import com.careerassistant.core.ui.skillChips
import com.careerassistant.feature.profile.component.ContactCard
import com.careerassistant.feature.profile.component.BackupResultDialog
import com.careerassistant.feature.profile.component.DataSection
import com.careerassistant.feature.profile.component.EmptySectionCard
import com.careerassistant.feature.profile.component.LanguageSection
import com.careerassistant.feature.profile.component.RemindersSection
import com.careerassistant.feature.profile.component.ProfileHeaderCard
import com.careerassistant.feature.profile.component.ProfileSection
import com.careerassistant.feature.profile.component.TextCard
import com.careerassistant.feature.profile.component.ThemeSection
import com.careerassistant.feature.profile.component.addLabel
import com.careerassistant.feature.profile.component.editLabel
import com.careerassistant.feature.profile.editor.ProfileEditorSheet
import java.time.LocalDate
import com.careerassistant.core.designsystem.R as DesignR

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    ProfileContent(uiState = uiState, overlay = overlay, onAction = viewModel::onAction, modifier = modifier)
}

@Composable
internal fun ProfileContent(
    uiState: ProfileUiState,
    overlay: ProfileOverlay,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { CareerTopAppBar(title = stringResource(R.string.feature_profile_title)) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (uiState) {
                ProfileUiState.Loading -> LoadingState()
                ProfileUiState.Error -> ErrorState(
                    onRetry = { onAction(ProfileAction.Retry) },
                    modifier = Modifier.align(Alignment.Center),
                )
                is ProfileUiState.Success -> ProfileSections(state = uiState, onAction = onAction)
            }
        }
    }
    ProfileEditorSheet(overlay = overlay, onAction = onAction)
    overlay.backupResult?.let { outcome -> BackupResultDialog(outcome, onDismiss = { onAction(ProfileAction.DismissBackupResult) }) }
    if (overlay.confirmDeleteAllData) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_profile_delete_all_confirm_title),
            message = stringResource(R.string.feature_profile_delete_all_confirm_message),
            confirmLabel = stringResource(DesignR.string.core_designsystem_delete),
            onConfirm = { onAction(ProfileAction.ConfirmDeleteAllData) },
            onDismiss = { onAction(ProfileAction.DismissDeleteAllData) },
            isDestructive = true,
            icon = CareerIcons.DeleteForever,
        )
    }
}

@Composable
private fun ProfileSections(
    state: ProfileUiState.Success,
    onAction: (ProfileAction) -> Unit,
) {
    val profile = state.profile
    val info = profile.personalInfo
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .testTag(ProfileTestTags.CONTENT),
        contentPadding = PaddingValues(
            start = Spacing.screenHorizontal,
            end = Spacing.screenHorizontal,
            top = Spacing.sm,
            bottom = Spacing.xxxl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
    ) {
        item(key = "header") {
            ProfileHeaderCard(profile = profile, onEdit = { onAction(ProfileAction.EditPersonalDetails) })
        }
        item(key = "contact") {
            ProfileSection(
                title = stringResource(R.string.feature_profile_contact_title),
                actionLabel = editLabel(),
                onAction = { onAction(ProfileAction.EditPersonalDetails) },
            ) {
                ContactCard(info = info, onEdit = { onAction(ProfileAction.EditPersonalDetails) })
            }
        }
        item(key = "summary") {
            ProfileSection(
                title = stringResource(R.string.feature_profile_summary_title),
                actionLabel = if (info.summary.isNotBlank()) editLabel() else null,
                onAction = { onAction(ProfileAction.EditSummary) },
            ) {
                if (info.summary.isBlank()) {
                    EmptySectionCard(CareerIcons.Notes, stringResource(R.string.feature_profile_summary_empty), { onAction(ProfileAction.EditSummary) })
                } else {
                    TextCard(text = info.summary, onClick = { onAction(ProfileAction.EditSummary) })
                }
            }
        }
        item(key = "experience") {
            ProfileSection(
                title = stringResource(R.string.feature_profile_experience_title),
                actionLabel = addLabel(),
                onAction = { onAction(ProfileAction.AddExperience) },
                modifier = Modifier.testTag(ProfileTestTags.EXPERIENCE_SECTION),
            ) {
                ListOrEmpty(
                    isEmpty = profile.experiences.isEmpty(),
                    empty = {
                        EmptySectionCard(CareerIcons.Jobs, stringResource(R.string.feature_profile_experience_empty), { onAction(ProfileAction.AddExperience) })
                    },
                ) {
                    profile.experiences.forEach { exp ->
                        ExperienceCard(
                            experience = exp,
                            onClick = { onAction(ProfileAction.EditExperience(exp)) },
                            modifier = Modifier.testTag(ProfileTestTags.experience(exp.id)),
                        )
                    }
                }
            }
        }
        item(key = "education") {
            ProfileSection(
                title = stringResource(R.string.feature_profile_education_title),
                actionLabel = addLabel(),
                onAction = { onAction(ProfileAction.AddEducation) },
            ) {
                ListOrEmpty(
                    isEmpty = profile.education.isEmpty(),
                    empty = {
                        EmptySectionCard(CareerIcons.Education, stringResource(R.string.feature_profile_education_empty), { onAction(ProfileAction.AddEducation) })
                    },
                ) {
                    profile.education.forEach { edu ->
                        EducationCard(education = edu, onClick = { onAction(ProfileAction.EditEducation(edu)) })
                    }
                }
            }
        }
        item(key = "skills") {
            ProfileSection(
                title = stringResource(R.string.feature_profile_skills_title),
                actionLabel = addLabel(),
                onAction = { onAction(ProfileAction.AddSkill) },
                modifier = Modifier.testTag(ProfileTestTags.SKILLS_SECTION),
            ) {
                if (profile.skills.isEmpty()) {
                    EmptySectionCard(CareerIcons.Skill, stringResource(R.string.feature_profile_skills_empty), { onAction(ProfileAction.AddSkill) })
                } else {
                    RemovableChips(
                        items = skillChips(profile.skills),
                        onRemove = { index -> onAction(ProfileAction.DeleteSkill(profile.skills[index].id)) },
                    )
                }
            }
        }
        item(key = "positions") {
            ProfileSection(
                title = stringResource(R.string.feature_profile_positions_title),
                actionLabel = addLabel(),
                onAction = { onAction(ProfileAction.AddPreferredPosition) },
            ) {
                if (info.preferredPositions.isEmpty()) {
                    EmptySectionCard(CareerIcons.Target, stringResource(R.string.feature_profile_positions_empty), { onAction(ProfileAction.AddPreferredPosition) })
                } else {
                    RemovableChips(
                        items = info.preferredPositions.map { it to "" },
                        onRemove = { index -> onAction(ProfileAction.RemovePreferredPosition(info.preferredPositions[index])) },
                    )
                }
            }
        }
        item(key = "goals") {
            ProfileSection(
                title = stringResource(R.string.feature_profile_goals_title),
                actionLabel = if (info.careerGoals.isNotBlank()) editLabel() else null,
                onAction = { onAction(ProfileAction.EditCareerGoals) },
            ) {
                if (info.careerGoals.isBlank()) {
                    EmptySectionCard(CareerIcons.Goal, stringResource(R.string.feature_profile_goals_empty), { onAction(ProfileAction.EditCareerGoals) })
                } else {
                    TextCard(text = info.careerGoals, onClick = { onAction(ProfileAction.EditCareerGoals) })
                }
            }
        }
        item(key = "appearance") {
            ThemeSection(
                selected = state.themePreference,
                onSelect = { onAction(ProfileAction.SelectTheme(it)) },
            )
        }
        item(key = "language") { LanguageSection() }
        item(key = "reminders") {
            RemindersSection(
                enabled = state.remindersEnabled,
                onSetEnabled = { onAction(ProfileAction.SetReminders(it)) },
                onCheckNow = { onAction(ProfileAction.CheckRemindersNow) },
            )
        }
        item(key = "data") { DataSection(onDeleteAllData = { onAction(ProfileAction.RequestDeleteAllData) }, onAction = onAction) }
    }
}

@Composable
private fun ListOrEmpty(
    isEmpty: Boolean,
    empty: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    if (isEmpty) {
        empty()
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) { content() }
    }
}

object ProfileTestTags {
    const val CONTENT = "profile:content"
    const val EDIT_PERSONAL = "profile:edit-personal"
    const val EDITOR = "profile:editor"
    const val EDITOR_SAVE = "profile:editor:save"
    const val NAME_FIELD = "profile:editor:name"
    const val POSITION_FIELD = "profile:editor:position"
    const val EXPERIENCE_SECTION = "profile:experience"
    const val SKILLS_SECTION = "profile:skills"
    const val DELETE_ALL = "profile:delete-all"
    fun experience(id: Long) = "profile:experience:$id"
    fun themeOption(theme: ThemePreference) = "profile:theme:${theme.name}"
    fun language(name: String) = "profile:language:$name"
    const val REMINDERS = "profile:reminders"
    const val EXPORT_BACKUP = "profile:backup:export"
    const val RESTORE_BACKUP = "profile:backup:restore"
}

@PreviewLightDark
@Composable
private fun ProfilePreview() {
    val profile = UserProfile(
        personalInfo = PersonalInfo(
            fullName = "Deniz Kaya",
            headline = "Senior Android Developer",
            email = "deniz@example.com",
            location = "Istanbul, Türkiye",
            summary = "Android developer with 7 years of experience.",
            preferredPositions = listOf("Senior Android Engineer"),
        ),
        experiences = listOf(
            WorkExperience(id = 1, title = "Senior Android Developer", company = "Fintory", startDate = LocalDate.of(2022, 3, 1), isCurrent = true),
        ),
        education = emptyList(),
        skills = listOf(Skill(1, "Kotlin", SkillLevel.Expert), Skill(2, "Compose", SkillLevel.Advanced)),
    )
    CareerAssistantTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileContent(
                uiState = ProfileUiState.Success(profile = profile, themePreference = ThemePreference.System),
                overlay = ProfileOverlay(),
                onAction = {},
            )
        }
    }
}
