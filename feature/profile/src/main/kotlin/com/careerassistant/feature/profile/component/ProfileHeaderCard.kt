package com.careerassistant.feature.profile.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.InitialsAvatar
import com.careerassistant.core.designsystem.component.ProgressTrack
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.CareerTheme
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.designsystem.theme.scoreFraction
import com.careerassistant.core.domain.model.UserProfile
import com.careerassistant.feature.profile.ProfileTestTags
import com.careerassistant.feature.profile.R
import com.careerassistant.feature.profile.hintRes

@Composable
internal fun ProfileHeaderCard(
    profile: UserProfile,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val info = profile.personalInfo
    val completion = profile.completion
    CareerCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialsAvatar(name = info.fullName, size = 72.dp)
            Spacer(Modifier.width(Spacing.lg))
            Column(Modifier.weight(1f)) {
                Text(
                    text = info.fullName.ifBlank { stringResource(R.string.feature_profile_name_placeholder) },
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (info.fullName.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                if (info.headline.isNotBlank()) {
                    Text(
                        text = info.headline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (info.location.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = CareerIcons.Location,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            text = info.location,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.testTag(ProfileTestTags.EDIT_PERSONAL)) {
                Icon(imageVector = CareerIcons.Edit, contentDescription = stringResource(R.string.feature_profile_edit_personal))
            }
        }
        Spacer(Modifier.height(Spacing.xl))
        Text(
            text = stringResource(R.string.feature_profile_completion, completion),
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.height(Spacing.sm))
        ProgressTrack(
            fraction = scoreFraction(completion),
            color = if (completion == 100) CareerTheme.extendedColors.success else MaterialTheme.colorScheme.primary,
        )
        profile.missingSections.firstOrNull()?.let { next ->
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = stringResource(R.string.feature_profile_next_step, stringResource(next.hintRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
