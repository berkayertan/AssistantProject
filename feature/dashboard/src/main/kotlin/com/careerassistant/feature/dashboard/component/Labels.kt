package com.careerassistant.feature.dashboard.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.careerassistant.core.designsystem.icon.CareerIcons
import com.careerassistant.core.domain.model.Recommendation

internal val Recommendation.icon: ImageVector
    get() = when (this) {
        is Recommendation.ImproveCv -> CareerIcons.AnalyzeCv
        is Recommendation.TailorForJob -> CareerIcons.MatchJob
        is Recommendation.PrepareTopic -> CareerIcons.Interview
    }

internal val Recommendation.tint: Color
    @Composable
    @ReadOnlyComposable
    get() = when (this) {
        is Recommendation.ImproveCv -> MaterialTheme.colorScheme.primary
        is Recommendation.TailorForJob -> MaterialTheme.colorScheme.secondary
        is Recommendation.PrepareTopic -> MaterialTheme.colorScheme.tertiary
    }
