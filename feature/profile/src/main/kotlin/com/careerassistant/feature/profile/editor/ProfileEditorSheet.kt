package com.careerassistant.feature.profile.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.careerassistant.core.designsystem.component.CareerBottomSheet
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.component.PrimaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.ui.EducationFields
import com.careerassistant.core.ui.ExperienceFields
import com.careerassistant.core.ui.SkillFields
import com.careerassistant.core.ui.sentences
import com.careerassistant.core.ui.textFor
import com.careerassistant.core.ui.words
import com.careerassistant.feature.profile.ProfileAction
import com.careerassistant.feature.profile.ProfileEditor
import com.careerassistant.feature.profile.ProfileOverlay
import com.careerassistant.feature.profile.ProfileTestTags
import com.careerassistant.feature.profile.R
import com.careerassistant.core.designsystem.R as DesignR

/** Bottom sheet hosting the form for whichever profile section is being edited. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileEditorSheet(
    overlay: ProfileOverlay,
    onAction: (ProfileAction) -> Unit,
) {
    val editor = overlay.editor ?: return
    val update = { new: ProfileEditor -> onAction(ProfileAction.UpdateEditor(new)) }
    CareerBottomSheet(
        onDismissRequest = { onAction(ProfileAction.DismissEditor) },
        title = stringResource(editor.titleRes),
        modifier = Modifier.testTag(ProfileTestTags.EDITOR),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            when (editor) {
                is ProfileEditor.PersonalDetails -> PersonalDetailsForm(editor, update)
                is ProfileEditor.Summary -> CareerTextField(
                    value = editor.info.summary,
                    onValueChange = { update(editor.copy(info = editor.info.copy(summary = it))) },
                    label = stringResource(R.string.feature_profile_summary_title),
                    placeholder = stringResource(R.string.feature_profile_summary_placeholder),
                    singleLine = false,
                    minLines = 5,
                    keyboardOptions = sentences(),
                )
                is ProfileEditor.CareerGoals -> CareerTextField(
                    value = editor.info.careerGoals,
                    onValueChange = { update(editor.copy(info = editor.info.copy(careerGoals = it))) },
                    label = stringResource(R.string.feature_profile_goals_title),
                    placeholder = stringResource(R.string.feature_profile_goals_placeholder),
                    singleLine = false,
                    minLines = 4,
                    keyboardOptions = sentences(),
                )
                is ProfileEditor.Experience ->
                    ExperienceFields(editor.experience, editor.errors) { update(editor.copy(experience = it)) }
                is ProfileEditor.EducationEntry ->
                    EducationFields(editor.education, editor.errors) { update(editor.copy(education = it)) }
                is ProfileEditor.NewSkill ->
                    SkillFields(editor.skill, editor.errors) { update(editor.copy(skill = it)) }
                is ProfileEditor.NewPreferredPosition -> CareerTextField(
                    value = editor.position,
                    onValueChange = { update(editor.copy(position = it)) },
                    label = stringResource(R.string.feature_profile_field_position),
                    placeholder = stringResource(R.string.feature_profile_field_position_placeholder),
                    isError = editor.errors.containsKey(ProfileField.Position),
                    supportingText = editor.errors.textFor(ProfileField.Position),
                    keyboardOptions = words(),
                    modifier = Modifier.testTag(ProfileTestTags.POSITION_FIELD),
                )
            }

            if (overlay.saveFailed) {
                Text(
                    text = stringResource(R.string.feature_profile_save_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            PrimaryButton(
                text = stringResource(DesignR.string.core_designsystem_save),
                onClick = { onAction(ProfileAction.SaveEditor) },
                loading = overlay.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ProfileTestTags.EDITOR_SAVE),
            )
            if (editor.isExistingEntry) {
                TextButton(
                    onClick = { onAction(ProfileAction.DeleteEditorEntry) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.feature_profile_delete_entry),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalDetailsForm(editor: ProfileEditor.PersonalDetails, update: (ProfileEditor) -> Unit) {
    val info = editor.info
    fun set(transform: (PersonalInfo) -> PersonalInfo) = update(editor.copy(info = transform(info)))
    CareerTextField(
        value = info.fullName,
        onValueChange = { v -> set { it.copy(fullName = v) } },
        label = stringResource(R.string.feature_profile_field_name),
        isError = editor.errors.containsKey(ProfileField.FullName),
        supportingText = editor.errors.textFor(ProfileField.FullName),
        keyboardOptions = words(),
        modifier = Modifier.testTag(ProfileTestTags.NAME_FIELD),
    )
    CareerTextField(
        value = info.headline,
        onValueChange = { v -> set { it.copy(headline = v) } },
        label = stringResource(R.string.feature_profile_field_headline),
        placeholder = stringResource(R.string.feature_profile_field_headline_placeholder),
        keyboardOptions = words(),
    )
    CareerTextField(
        value = info.email,
        onValueChange = { v -> set { it.copy(email = v) } },
        label = stringResource(R.string.feature_profile_field_email),
        leadingIcon = CareerIcons.Email,
        isError = editor.errors.containsKey(ProfileField.Email),
        supportingText = editor.errors.textFor(ProfileField.Email),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
    )
    CareerTextField(
        value = info.phone,
        onValueChange = { v -> set { it.copy(phone = v) } },
        label = stringResource(R.string.feature_profile_field_phone),
        leadingIcon = CareerIcons.Phone,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
    )
    CareerTextField(
        value = info.location,
        onValueChange = { v -> set { it.copy(location = v) } },
        label = stringResource(R.string.feature_profile_field_location),
        leadingIcon = CareerIcons.Location,
        keyboardOptions = words(),
    )
}

private val ProfileEditor.isExistingEntry: Boolean
    get() = (this is ProfileEditor.Experience && !isNew) || (this is ProfileEditor.EducationEntry && !isNew)

private val ProfileEditor.titleRes: Int
    get() = when (this) {
        is ProfileEditor.PersonalDetails -> R.string.feature_profile_editor_personal
        is ProfileEditor.Summary -> R.string.feature_profile_summary_title
        is ProfileEditor.CareerGoals -> R.string.feature_profile_goals_title
        is ProfileEditor.Experience ->
            if (isNew) R.string.feature_profile_editor_add_experience else R.string.feature_profile_editor_edit_experience
        is ProfileEditor.EducationEntry ->
            if (isNew) R.string.feature_profile_editor_add_education else R.string.feature_profile_editor_edit_education
        is ProfileEditor.NewSkill -> R.string.feature_profile_editor_add_skill
        is ProfileEditor.NewPreferredPosition -> R.string.feature_profile_editor_add_position
    }
