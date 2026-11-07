package com.careerassistant.feature.profile.component

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.careerassistant.core.designsystem.component.CareerCard
import com.careerassistant.core.designsystem.component.IconBadge
import com.careerassistant.core.designsystem.component.SectionHeader
import com.careerassistant.core.designsystem.component.TertiaryButton
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.feature.profile.ProfileTestTags
import com.careerassistant.feature.profile.R

/** Turns daily reminders on or off; on Android 13+ asks for the notification permission first. */
@Composable
internal fun RemindersSection(enabled: Boolean, onSetEnabled: (Boolean) -> Unit, onCheckNow: () -> Unit) {
    val context = LocalContext.current
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) onSetEnabled(true)
    }
    val turnOn = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else onSetEnabled(true)
    }
    Column {
        SectionHeader(title = stringResource(R.string.feature_profile_reminders_title))
        Spacer(Modifier.height(Spacing.md))
        CareerCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = CareerIcons.Event, tint = MaterialTheme.colorScheme.tertiary, size = 40.dp, iconSize = 20.dp)
                Spacer(Modifier.width(Spacing.md))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.feature_profile_reminders_switch), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.feature_profile_reminders_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(Spacing.sm))
                Switch(
                    checked = enabled,
                    onCheckedChange = { checked -> if (checked) turnOn() else onSetEnabled(false) },
                    modifier = Modifier.testTag(ProfileTestTags.REMINDERS),
                )
            }
            if (permissionDenied && !enabled) {
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    stringResource(R.string.feature_profile_reminders_permission_denied),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (enabled) {
                TertiaryButton(text = stringResource(R.string.feature_profile_reminders_check_now), onClick = onCheckNow)
            }
        }
    }
}
