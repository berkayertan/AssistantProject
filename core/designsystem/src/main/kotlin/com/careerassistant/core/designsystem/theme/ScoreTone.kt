package com.careerassistant.core.designsystem.theme

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.careerassistant.core.designsystem.R

/**
 * Qualitative band for a 0-100 AI score. Bands describe CV / answer quality, not
 * the chance of being hired, and the copy is chosen to reflect that.
 */
enum class ScoreTone(@param:StringRes val labelRes: Int) {
    Excellent(R.string.core_designsystem_score_excellent),
    Good(R.string.core_designsystem_score_good),
    Fair(R.string.core_designsystem_score_fair),
    NeedsWork(R.string.core_designsystem_score_needs_work),
    ;

    companion object {
        const val EXCELLENT_THRESHOLD = 85
        const val GOOD_THRESHOLD = 70
        const val FAIR_THRESHOLD = 50

        fun fromScore(score: Int): ScoreTone = when (score.coerceIn(0, 100)) {
            in EXCELLENT_THRESHOLD..100 -> Excellent
            in GOOD_THRESHOLD until EXCELLENT_THRESHOLD -> Good
            in FAIR_THRESHOLD until GOOD_THRESHOLD -> Fair
            else -> NeedsWork
        }
    }
}

val ScoreTone.color: Color
    @Composable
    @ReadOnlyComposable
    get() = when (this) {
        ScoreTone.Excellent -> CareerTheme.extendedColors.success
        ScoreTone.Good -> MaterialTheme.colorScheme.primary
        ScoreTone.Fair -> CareerTheme.extendedColors.warning
        ScoreTone.NeedsWork -> MaterialTheme.colorScheme.error
    }

/** Converts a 0-100 score to a 0f..1f progress fraction. */
fun scoreFraction(score: Int): Float = score.coerceIn(0, 100) / 100f
