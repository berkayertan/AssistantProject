package com.careerassistant.feature.dashboard.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.careerassistant.core.designsystem.component.InitialsAvatar
import com.careerassistant.core.designsystem.component.Pill
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.UserSummary
import com.careerassistant.feature.dashboard.Greeting
import com.careerassistant.feature.dashboard.R
import com.careerassistant.core.ui.R as UiR

@Composable
internal fun DashboardHeader(
    greeting: Greeting,
    user: UserSummary,
    isAiDemoMode: Boolean,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(
                text = stringResource(greeting.textRes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                // Before the user has entered a name (e.g. after deleting all data).
                text = user.firstName.ifBlank { stringResource(R.string.feature_dashboard_welcome) },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isAiDemoMode) {
            Pill(
                text = stringResource(UiR.string.core_ui_demo_ai_badge),
                color = MaterialTheme.colorScheme.tertiary,
                icon = CareerIcons.Ai,
            )
            Spacer(Modifier.width(Spacing.md))
        }
        val openProfile = stringResource(R.string.feature_dashboard_open_profile)
        InitialsAvatar(
            name = user.fullName,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenProfile)
                .clearAndSetSemantics {
                    contentDescription = openProfile
                    role = Role.Button
                },
        )
    }
}
