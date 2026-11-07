package com.careerassistant.core.domain.usecase

import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvAnalysis
import com.careerassistant.core.domain.model.CvFinding
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingCode
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.domain.model.Recommendation
import com.careerassistant.core.testing.TEST_NOW
import com.careerassistant.core.testing.testJobMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationPlannerTest {

    private fun finding(code: FindingCode, severity: FindingSeverity) =
        CvFinding(CvScoreCategory.Formatting, severity, code)

    private val analysis = CvAnalysis(
        resumeId = 3,
        overallScore = 70,
        categoryScores = emptyList(),
        targetRole = "Android",
        matchedKeywords = emptyList(),
        missingKeywords = emptyList(),
        findings = listOf(
            finding(FindingCode.MissingDates, FindingSeverity.Low),
            finding(FindingCode.MissingEmail, FindingSeverity.High),
            finding(FindingCode.MissingSummary, FindingSeverity.Medium),
        ),
        source = AnalysisSource.OnDevice,
        createdAt = TEST_NOW,
    )

    @Test
    fun `CV fixes come most important first`() {
        val plan = RecommendationPlanner.plan(3, analysis, latestMatch = null, limit = 3)
        assertEquals(
            listOf(FindingCode.MissingEmail, FindingCode.MissingSummary, FindingCode.MissingDates),
            plan.map { (it as Recommendation.ImproveCv).finding.code },
        )
    }

    @Test
    fun `sources are interleaved so neither crowds out the other`() {
        val match = testJobMatch(id = 9, improvements = listOf("A", "B"), topics = listOf("T1", "T2"))
        val plan = RecommendationPlanner.plan(3, analysis, match, limit = 5)
        assertEquals(
            listOf("cv", "tailor", "topic", "cv", "tailor"),
            plan.map {
                when (it) {
                    is Recommendation.ImproveCv -> "cv"
                    is Recommendation.TailorForJob -> "tailor"
                    is Recommendation.PrepareTopic -> "topic"
                }
            },
        )
    }

    @Test
    fun `a review without a primary CV is ignored and limits apply`() {
        assertTrue(RecommendationPlanner.plan(null, analysis, null, limit = 3).isEmpty())
        val match = testJobMatch(improvements = listOf("A", "B", "C", "D"), topics = emptyList())
        assertEquals(2, RecommendationPlanner.plan(null, null, match, limit = 2).size)
    }
}
