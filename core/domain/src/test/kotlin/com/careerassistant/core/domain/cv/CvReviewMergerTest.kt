package com.careerassistant.core.domain.cv

import com.careerassistant.core.domain.NOW
import com.careerassistant.core.domain.model.AiSuggestion
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvReview
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CvReviewMergerTest {

    private val ruleFinding = CvFinding(CvScoreCategory.Formatting, FindingSeverity.Medium, FindingCode.MissingSummary)
    private val check = CvAnalysis(
        id = 0,
        resumeId = 4,
        overallScore = 60,
        categoryScores = CvScoreCategory.entries.map { CvCategoryScore(it, 60) },
        targetRole = "Android Engineer",
        matchedKeywords = listOf("Kotlin", "Room"),
        missingKeywords = listOf("Compose", "Hilt"),
        findings = listOf(ruleFinding),
        source = AnalysisSource.OnDevice,
        createdAt = NOW,
    )

    private fun review(
        categories: List<CvCategoryScore> = listOf(CvCategoryScore(CvScoreCategory.Keywords, 80)),
        matched: List<String> = listOf("kotlin", "Compose"),
        missing: List<String> = listOf("Compose", "Accessibility"),
        summary: String = "Solid.",
    ) = CvReview(
        overallScore = 74,
        categoryScores = categories,
        summary = summary,
        strengths = listOf("Metrics"),
        suggestions = listOf(AiSuggestion(CvScoreCategory.Keywords, FindingSeverity.High, "Add Hilt")),
        matchedKeywords = matched,
        missingKeywords = missing,
        source = AnalysisSource.Ai,
    )

    @Test
    fun `AI scores win and skipped categories keep the rule score`() {
        val merged = CvReviewMerger.merge(check, review())
        assertEquals(74, merged.overallScore)
        assertEquals(80, merged.scoreOf(CvScoreCategory.Keywords))
        assertEquals(60, merged.scoreOf(CvScoreCategory.Formatting))
        assertEquals(CvScoreCategory.entries.size, merged.categoryScores.size)
        assertEquals(AnalysisSource.Ai, merged.source)
    }

    @Test
    fun `AI suggestions come before rule findings, which are kept`() {
        val merged = CvReviewMerger.merge(check, review())
        assertEquals(
            listOf(CvFinding(CvScoreCategory.Keywords, FindingSeverity.High, FindingCode.Custom, subject = "Add Hilt"), ruleFinding),
            merged.findings,
        )
        assertEquals("Solid.", merged.summary)
        assertEquals(listOf("Metrics"), merged.strengths)
    }

    @Test
    fun `keywords are unioned, case-insensitively, and found ones are never missing`() {
        val merged = CvReviewMerger.merge(check, review())
        assertEquals(listOf("Kotlin", "Room", "Compose"), merged.matchedKeywords)
        assertEquals(listOf("Accessibility"), merged.missingKeywords)
    }

    @Test
    fun `an empty AI keyword list falls back to the rule list and a blank summary is dropped`() {
        val merged = CvReviewMerger.merge(check, review(matched = emptyList(), missing = emptyList(), summary = " "))
        assertEquals(listOf("Compose", "Hilt"), merged.missingKeywords)
        assertNull(merged.summary)
    }
}
