package com.careerassistant.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.careerassistant.core.designsystem.component.CareerDateField
import com.careerassistant.core.designsystem.component.CareerTextField
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.util.formatMonthYear
import com.careerassistant.core.domain.model.Education
import com.careerassistant.core.domain.model.FieldError
import com.careerassistant.core.domain.model.ProfileField
import com.careerassistant.core.domain.model.Skill
import com.careerassistant.core.domain.model.SkillLevel
import com.careerassistant.core.domain.model.WorkExperience
import java.time.LocalDate

/*
 * Form fields for the entries a profile and an imported CV share. Callers place them
 * in a column (e.g. a bottom sheet) and own the save button.
 */

@Composable
fun ExperienceFields(
    experience: WorkExperience,
    errors: Map<ProfileField, FieldError>,
    onChange: (WorkExperience) -> Unit,
) {
    CareerTextField(
        value = experience.title,
        onValueChange = { onChange(experience.copy(title = it)) },
        label = stringResource(R.string.core_ui_field_job_title),
        isError = errors.containsKey(ProfileField.Title),
        supportingText = errors.textFor(ProfileField.Title),
        keyboardOptions = words(),
        modifier = Modifier.testTag(EntryFormTestTags.TITLE),
    )
    CareerTextField(
        value = experience.company,
        onValueChange = { onChange(experience.copy(company = it)) },
        label = stringResource(R.string.core_ui_field_company),
        isError = errors.containsKey(ProfileField.Company),
        supportingText = errors.textFor(ProfileField.Company),
        keyboardOptions = words(),
        modifier = Modifier.testTag(EntryFormTestTags.COMPANY),
    )
    CareerTextField(
        value = experience.location,
        onValueChange = { onChange(experience.copy(location = it)) },
        label = stringResource(R.string.core_ui_field_location),
        keyboardOptions = words(),
    )
    SwitchRow(
        label = stringResource(R.string.core_ui_field_current_role),
        checked = experience.isCurrent,
        onCheckedChange = { onChange(experience.copy(isCurrent = it)) },
    )
    DateRangeFields(
        start = experience.startDate,
        end = experience.endDate,
        endEnabled = !experience.isCurrent,
        error = errors.textFor(ProfileField.Dates),
        onStartChange = { onChange(experience.copy(startDate = it)) },
        onEndChange = { onChange(experience.copy(endDate = it)) },
    )
    CareerTextField(
        value = experience.description,
        onValueChange = { onChange(experience.copy(description = it)) },
        label = stringResource(R.string.core_ui_field_description),
        placeholder = stringResource(R.string.core_ui_field_description_placeholder),
        singleLine = false,
        minLines = 4,
        keyboardOptions = sentences(),
    )
}

@Composable
fun EducationFields(
    education: Education,
    errors: Map<ProfileField, FieldError>,
    onChange: (Education) -> Unit,
) {
    CareerTextField(
        value = education.institution,
        onValueChange = { onChange(education.copy(institution = it)) },
        label = stringResource(R.string.core_ui_field_institution),
        isError = errors.containsKey(ProfileField.Institution),
        supportingText = errors.textFor(ProfileField.Institution),
        keyboardOptions = words(),
    )
    CareerTextField(
        value = education.degree,
        onValueChange = { onChange(education.copy(degree = it)) },
        label = stringResource(R.string.core_ui_field_degree),
        placeholder = stringResource(R.string.core_ui_field_degree_placeholder),
        keyboardOptions = words(),
    )
    CareerTextField(
        value = education.fieldOfStudy,
        onValueChange = { onChange(education.copy(fieldOfStudy = it)) },
        label = stringResource(R.string.core_ui_field_study),
        keyboardOptions = words(),
    )
    DateRangeFields(
        start = education.startDate,
        end = education.endDate,
        endEnabled = true,
        error = errors.textFor(ProfileField.Dates),
        onStartChange = { onChange(education.copy(startDate = it)) },
        onEndChange = { onChange(education.copy(endDate = it)) },
    )
}

@Composable
fun SkillFields(
    skill: Skill,
    errors: Map<ProfileField, FieldError>,
    onChange: (Skill) -> Unit,
) {
    CareerTextField(
        value = skill.name,
        onValueChange = { onChange(skill.copy(name = it)) },
        label = stringResource(R.string.core_ui_field_skill),
        placeholder = stringResource(R.string.core_ui_field_skill_placeholder),
        isError = errors.containsKey(ProfileField.SkillName),
        supportingText = errors.textFor(ProfileField.SkillName),
        keyboardOptions = words(),
        modifier = Modifier.testTag(EntryFormTestTags.SKILL),
    )
    Text(text = stringResource(R.string.core_ui_field_skill_level), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SkillLevel.entries.forEach { level ->
            val selected = skill.level == level
            FilterChip(
                selected = selected,
                // Tapping the selected level again clears it: the level is optional.
                onClick = { onChange(skill.copy(level = if (selected) null else level)) },
                label = { Text(stringResource(level.labelRes)) },
                shape = MaterialTheme.shapes.small,
            )
        }
    }
}

@Composable
fun DateRangeFields(
    start: LocalDate?,
    end: LocalDate?,
    endEnabled: Boolean,
    error: String?,
    onStartChange: (LocalDate?) -> Unit,
    onEndChange: (LocalDate?) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        CareerDateField(
            value = start,
            onValueChange = onStartChange,
            label = stringResource(R.string.core_ui_field_start),
            format = { formatMonthYear(it) },
            modifier = Modifier.weight(1f),
        )
        CareerDateField(
            value = if (endEnabled) end else null,
            onValueChange = onEndChange,
            label = if (endEnabled) stringResource(R.string.core_ui_field_end) else stringResource(R.string.core_ui_present),
            format = { formatMonthYear(it) },
            enabled = endEnabled,
            isError = error != null,
            supportingText = error,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
fun Map<ProfileField, FieldError>.textFor(field: ProfileField): String? =
    get(field)?.let { stringResource(it.messageRes) }

fun words() = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)

fun sentences() = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

object EntryFormTestTags {
    const val TITLE = "entry:title"
    const val COMPANY = "entry:company"
    const val SKILL = "entry:skill"
}
