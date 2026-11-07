package com.careerassistant.feature.applications.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.careerassistant.core.designsystem.theme.Spacing
import com.careerassistant.core.domain.model.ApplicationStats
import com.careerassistant.core.domain.model.ApplicationStatus
import com.careerassistant.core.ui.labelRes
import com.careerassistant.feature.applications.R
import com.careerassistant.feature.applications.list.ApplicationsTestTags

/** "All" plus one chip per status, each with its count. Scrolls horizontally. */
@Composable
internal fun StatusFilterRow(
    selected: ApplicationStatus?,
    stats: ApplicationStats,
    onSelect: (ApplicationStatus?) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val options: List<ApplicationStatus?> = listOf(null) + ApplicationStatus.entries
    LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(options, key = { it?.name ?: "all" }) { status ->
            val label = if (status == null) {
                stringResource(R.string.feature_applications_filter_all)
            } else {
                stringResource(status.labelRes)
            }
            val count = status?.let(stats::countOf) ?: stats.total
            FilterChip(
                selected = selected == status,
                onClick = { onSelect(status) },
                label = { Text("$label  $count") },
                shape = MaterialTheme.shapes.small,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag(ApplicationsTestTags.filter(status)),
            )
        }
    }
}
