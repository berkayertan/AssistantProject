package com.careerassistant.feature.profile.component

import java.time.LocalDate

import com.careerassistant.feature.profile.ProfileAction

import com.careerassistant.feature.profile.BackupOutcome

import com.careerassistant.core.domain.repository.BackupResult

import com.careerassistant.core.designsystem.component.ConfirmationDialog

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.activity.result.contract.ActivityResultContracts

import androidx.activity.compose.rememberLauncherForActivityResult

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.ThemePreference
import com.careerassistant.feature.profile.ProfileTestTags
import com.careerassistant.feature.profile.R

private enum class ThemeOption(
    val preference: ThemePreference,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    System(ThemePreference.System, R.string.feature_profile_theme_system, CareerIcons.ThemeSystem),
    Light(ThemePreference.Light, R.string.feature_profile_theme_light, CareerIcons.ThemeLight),
    Dark(ThemePreference.Dark, R.string.feature_profile_theme_dark, CareerIcons.ThemeDark),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThemeSection(
    selected: ThemePreference,
    onSelect: (ThemePreference) -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.feature_profile_appearance_title))
        Spacer(Modifier.height(Spacing.md))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeOption.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option.preference == selected,
                    onClick = { onSelect(option.preference) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeOption.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    icon = {
                        SegmentedButtonDefaults.Icon(active = option.preference == selected) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                modifier = Modifier.size(SegmentedButtonDefaults.IconSize),
                            )
                        }
                    },
                    modifier = Modifier.testTag(ProfileTestTags.themeOption(option.preference)),
                ) {
                    Text(stringResource(option.labelRes))
                }
            }
        }
    }
}

@Composable
internal fun LanguageSection() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(AppLanguage.current(context)) }
    val enabled = AppLanguage.isSelectable
    Column {
        SectionHeader(title = stringResource(R.string.feature_profile_language_title))
        Spacer(Modifier.height(Spacing.md))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AppLanguage.entries.forEachIndexed { index, language ->
                SegmentedButton(
                    selected = language == selected,
                    onClick = {
                        selected = language
                        AppLanguage.apply(context, language)
                    },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = AppLanguage.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag(ProfileTestTags.language(language.name)),
                ) {
                    Text(stringResource(language.labelRes), maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = stringResource(if (enabled) R.string.feature_profile_language_hint else R.string.feature_profile_language_device_only),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val AppLanguage.labelRes: Int
    get() = when (this) {
        AppLanguage.System -> R.string.feature_profile_language_system
        AppLanguage.English -> R.string.feature_profile_language_english
        AppLanguage.Turkish -> R.string.feature_profile_language_turkish
    }

@Composable
internal fun DataSection(onDeleteAllData: () -> Unit, onAction: (ProfileAction) -> Unit) {
    var confirmRestore by rememberSaveable { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
        uri?.let { onAction(ProfileAction.ExportBackup(it.toString())) }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onAction(ProfileAction.RestoreBackup(it.toString())) }
    }
    Column {
        SectionHeader(title = stringResource(R.string.feature_profile_data_title))
        Spacer(Modifier.height(Spacing.md))
        SettingRow(
            icon = CareerIcons.Ai,
            title = stringResource(R.string.feature_profile_demo_mode_title),
            subtitle = stringResource(R.string.feature_profile_demo_mode_message),
        )
        Spacer(Modifier.height(Spacing.md))
        SettingRow(
            icon = CareerIcons.Download,
            title = stringResource(R.string.feature_profile_backup_export_title),
            subtitle = stringResource(R.string.feature_profile_backup_export_subtitle),
            onClick = { exportLauncher.launch("career-assistant-backup-${LocalDate.now()}.json") },
            modifier = Modifier.testTag(ProfileTestTags.EXPORT_BACKUP),
        )
        Spacer(Modifier.height(Spacing.md))
        SettingRow(
            icon = CareerIcons.Upload,
            title = stringResource(R.string.feature_profile_backup_restore_title),
            subtitle = stringResource(R.string.feature_profile_backup_restore_subtitle),
            onClick = { confirmRestore = true },
            modifier = Modifier.testTag(ProfileTestTags.RESTORE_BACKUP),
        )
        Spacer(Modifier.height(Spacing.md))
        SettingRow(
            icon = CareerIcons.DeleteForever,
            title = stringResource(R.string.feature_profile_delete_all_title),
            subtitle = stringResource(R.string.feature_profile_delete_all_subtitle),
            tint = MaterialTheme.colorScheme.error,
            onClick = onDeleteAllData,
            modifier = Modifier.testTag(ProfileTestTags.DELETE_ALL),
        )
    }
    if (confirmRestore) {
        ConfirmationDialog(
            title = stringResource(R.string.feature_profile_backup_restore_confirm_title),
            message = stringResource(R.string.feature_profile_backup_restore_confirm_message),
            confirmLabel = stringResource(R.string.feature_profile_backup_restore_confirm),
            onConfirm = {
                confirmRestore = false
                restoreLauncher.launch(arrayOf(BACKUP_MIME_TYPE, "application/octet-stream", "text/plain"))
            },
            onDismiss = { confirmRestore = false },
            isDestructive = true,
            icon = CareerIcons.Upload,
        )
    }
}

/** What happened to the last backup or restore. */
@Composable
internal fun BackupResultDialog(outcome: BackupOutcome, onDismiss: () -> Unit) {
    val result = outcome.result
    val (title, message) = when (result) {
        is BackupResult.Done ->
            if (outcome.isRestore) {
                stringResource(R.string.feature_profile_backup_restored_title) to pluralStringResource(R.plurals.feature_profile_backup_restored_message, result.items, result.items)
            } else {
                stringResource(R.string.feature_profile_backup_exported_title) to pluralStringResource(R.plurals.feature_profile_backup_exported_message, result.items, result.items)
            }
        BackupResult.NotABackup -> stringResource(R.string.feature_profile_backup_failed_title) to stringResource(R.string.feature_profile_backup_not_a_backup)
        BackupResult.TooNew -> stringResource(R.string.feature_profile_backup_failed_title) to stringResource(R.string.feature_profile_backup_too_new)
        BackupResult.Failed -> stringResource(R.string.feature_profile_backup_failed_title) to stringResource(R.string.feature_profile_backup_failed)
    }
    ConfirmationDialog(
        title = title,
        message = message,
        confirmLabel = stringResource(R.string.feature_profile_backup_ok),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        icon = if (result is BackupResult.Done) CareerIcons.Success else CareerIcons.Warning,
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.secondary,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = icon, tint = tint, size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(Spacing.sm))
                trailing()
            }
        }
    }
}

private const val BACKUP_MIME_TYPE = "application/json"
