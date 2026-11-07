package com.careerassistant.feature.profile.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.PersonalInfo
import com.careerassistant.feature.profile.R
import com.careerassistant.core.designsystem.R as DesignR

/** A titled profile section with an optional "Edit"/"Add" action. */
@Composable
internal fun ProfileSection(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier) {
        SectionHeader(title = title, actionLabel = actionLabel, onActionClick = onAction)
        Spacer(Modifier.height(Spacing.sm))
        content()
    }
}

/** Tappable dashed-style prompt shown while a section is empty. */
@Composable
internal fun EmptySectionCard(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = icon, tint = MaterialTheme.colorScheme.primary, size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(Spacing.md))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(imageVector = CareerIcons.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun ContactCard(info: PersonalInfo, onEdit: () -> Unit) {
    CareerCard(modifier = Modifier.fillMaxWidth(), onClick = onEdit) {
        ContactRow(CareerIcons.Email, stringResource(R.string.feature_profile_field_email), info.email)
        Spacer(Modifier.height(Spacing.md))
        ContactRow(CareerIcons.Phone, stringResource(R.string.feature_profile_field_phone), info.phone)
    }
}

@Composable
private fun ContactRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.md))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value.ifBlank { stringResource(R.string.feature_profile_not_added) },
                style = MaterialTheme.typography.bodyMedium,
                color = if (value.isBlank()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Long-form text (summary, goals) in a card that opens its editor. */
@Composable
internal fun TextCard(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    CareerCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun addLabel() = stringResource(DesignR.string.core_designsystem_add)

@Composable
internal fun editLabel() = stringResource(DesignR.string.core_designsystem_edit)
