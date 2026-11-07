package com.careerassistant.core.domain.cv

import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvReview
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingCode

/**
 * Combines the on-device check with the AI review. The AI's scores win, because it can
 * judge wording and relevance that rules can't; the rule findings stay, because they are
 * concrete and worded in the user's language. A category the AI skipped keeps its rule score.
 */
object CvReviewMerger {

    fun merge(check: CvAnalysis, review: CvReview): CvAnalysis {
        val scores = CvScoreCategory.entries.map { category ->
            val score = review.categoryScores.firstOrNull { it.category == category }?.score
                ?: check.scoreOf(category)
                ?: 0
            CvCategoryScore(category, score.coerceIn(0, 100))
        }
        val matched = (check.matchedKeywords + review.matchedKeywords).distinctBy { it.lowercase() }
        val matchedLower = matched.mapTo(HashSet()) { it.lowercase() }
        val missing = review.missingKeywords.ifEmpty { check.missingKeywords }
            .filter { it.lowercase() !in matchedLower }
            .distinctBy { it.lowercase() }
        // AI suggestions first: within the same severity they are the more specific advice.
        val aiFindings = review.suggestions.map { CvFinding(it.category, it.severity, FindingCode.Custom, subject = it.text) }
        return check.copy(
            overallScore = review.overallScore.coerceIn(0, 100),
            categoryScores = scores,
            matchedKeywords = matched,
            missingKeywords = missing,
            findings = aiFindings + check.findings,
            source = review.source,
            summary = review.summary.takeIf { it.isNotBlank() },
            strengths = review.strengths,
        )
    }
}
