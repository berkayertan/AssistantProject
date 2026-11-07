package com.careerassistant.core.domain.model

import java.time.Instant

/**
 * Result of the most recent AI review of the user's CV.
 * Scores are a qualitative quality signal (0-100), never a hiring probability.
 */
data class CvScoreSummary(
    val overallScore: Int,
    val categories: List<CvCategoryScore>,
    val analyzedAt: Instant,
)

data class CvCategoryScore(
    val category: CvScoreCategory,
    val score: Int,
)

enum class CvScoreCategory {
    AtsCompatibility,
    Formatting,
    Keywords,
    ExperiencePresentation,
    SkillsRelevance,
}
