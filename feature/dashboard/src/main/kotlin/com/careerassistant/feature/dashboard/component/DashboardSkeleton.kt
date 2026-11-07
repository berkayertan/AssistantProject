package com.careerassistant.feature.dashboard.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.careerassistant.core.designsystem.R as DesignR
import com.careerassistant.core.designsystem.component.SkeletonBlock
import com.careerassistant.core.designsystem.theme.Spacing

/** Placeholder layout mirroring the dashboard while data loads. */
@Composable
internal fun DashboardSkeleton(modifier: Modifier = Modifier) {
    val loading = stringResource(DesignR.string.core_designsystem_loading)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.lg)
            .semantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(Spacing.xxl),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SkeletonBlock(Modifier.width(120.dp).height(18.dp))
            SkeletonBlock(Modifier.width(180.dp).height(32.dp))
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(220.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            repeat(3) { SkeletonBlock(Modifier.weight(1f).height(116.dp)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    repeat(2) { SkeletonBlock(Modifier.weight(1f).height(124.dp)) }
                }
            }
        }
    }
}
