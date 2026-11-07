package com.careerassistant.core.data.ai

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AiResponseParserTest {

    private val parser = AiResponseParser()

    private fun invalid(block: () -> Unit) {
        val e = assertThrows(AiException::class.java) { block() }
        assertEquals(AiError.InvalidResponse, e.error)
    }

    @Test
    fun `a well-formed CV review is parsed`() {
        val review = parser.parseCvReview(
            """
            {
              "overall_score": 78,
              "category_scores": {"ats_compatibility": 84, "formatting": 70, "keywords": 66, "experience_presentation": 81, "skills_relevance": 88},
              "summary": "A solid CV.",
              "strengths": ["Clear metrics"],
              "suggestions": [{"category": "keywords", "severity": "high", "text": "Mention Compose."}],
              "matched_keywords": ["Kotlin"],
              "missing_keywords": ["GraphQL"]
            }
            """.trimIndent(),
            AnalysisSource.Ai,
        )
        assertEquals(78, review.overallScore)
        assertEquals(CvCategoryScore(CvScoreCategory.AtsCompatibility, 84), review.categoryScores.first())
        assertEquals(5, review.categoryScores.size)
        assertEquals("A solid CV.", review.summary)
        assertEquals(CvScoreCategory.Keywords, review.suggestions.single().category)
        assertEquals(FindingSeverity.High, review.suggestions.single().severity)
        assertEquals(AnalysisSource.Ai, review.source)
    }

    @Test
    fun `code fences, prose and loose formatting are tolerated`() {
        val review = parser.parseCvReview(
            """
            Here is my review:
            ```json
            {"overall_score": "82.6", "category_scores": {"ATS Compatibility": "90%", "Experience-Presentation": 75.4, "tone": 50},
             "suggestions": [{"category": "unknown", "severity": "CRITICAL", "text": "  Use   bullets {like this}  "}, {"text": ""}],
             "strengths": ["- Metrics", "metrics", " "], "extra_field": true}
            ```
            Let me know if you need more.
            """.trimIndent(),
            AnalysisSource.DemoAi,
        )
        assertEquals(83, review.overallScore)
        assertEquals(
            listOf(CvCategoryScore(CvScoreCategory.AtsCompatibility, 90), CvCategoryScore(CvScoreCategory.ExperiencePresentation, 75)),
            review.categoryScores,
        )
        val suggestion = review.suggestions.single()
        assertEquals("Use bullets {like this}", suggestion.text)
        assertEquals(FindingSeverity.High, suggestion.severity)
        assertEquals(CvScoreCategory.ExperiencePresentation, suggestion.category)
        assertEquals(listOf("Metrics"), review.strengths)
        assertEquals("", review.summary)
    }

    @Test
    fun `scores are clamped to 0-100`() {
        assertEquals(100, parser.parseCvReview("""{"overall_score": 140}""", AnalysisSource.Ai).overallScore)
        assertEquals(0, parser.parseCvReview("""{"overall_score": -3}""", AnalysisSource.Ai).overallScore)
    }

    @Test
    fun `answers without JSON, a score or the right shape are invalid`() {
        invalid { parser.parseCvReview("I can't help with that.", AnalysisSource.Ai) }
        invalid { parser.parseCvReview("""{"summary": "no score"}""", AnalysisSource.Ai) }
        invalid { parser.parseCvReview("""{"overall_score": "high"}""", AnalysisSource.Ai) }
        invalid { parser.parseCvReview("""{"overall_score": 70, "strengths": "not a list"}""", AnalysisSource.Ai) }
        invalid { parser.parseCvReview("""{"overall_score": 70""", AnalysisSource.Ai) }
    }

    @Test
    fun `a job match is parsed and lists are cleaned and capped`() {
        val many = (1..20).joinToString(",") { "\"Skill $it\"" }
        val review = parser.parseJobMatch(
            """
            {"match_score": 71, "matching_skills": [$many], "missing_skills": ["GraphQL", "graphql"],
             "explanation": "  Good overlap. ", "job_title": "Android Engineer", "company": " ", "location": null}
            """.trimIndent(),
            AnalysisSource.Ai,
        )
        assertEquals(71, review.matchScore)
        assertEquals(AiResponseParser.MAX_KEYWORDS, review.matchingSkills.size)
        assertEquals(listOf("GraphQL"), review.missingSkills)
        assertEquals("Good overlap.", review.explanation)
        assertEquals("Android Engineer", review.detectedTitle)
        assertNull(review.detectedCompany)
        assertNull(review.detectedLocation)
        assertTrue(review.interviewTopics.isEmpty())
    }

    @Test
    fun `a job match needs a score and an explanation`() {
        invalid { parser.parseJobMatch("""{"explanation": "Fine"}""", AnalysisSource.Ai) }
        invalid { parser.parseJobMatch("""{"match_score": 60, "explanation": " "}""", AnalysisSource.Ai) }
    }

    @Test
    fun `the first complete object is extracted, braces in strings ignored`() {
        assertEquals("""{"a": "}{"}""", AiResponseParser.extractJsonObject("""x {"a": "}{"} y {"b": 1}"""))
        assertEquals("""{"b": 1}""", AiResponseParser.extractJsonObject("""{ broken {"b": 1}"""))
        assertNull(AiResponseParser.extractJsonObject("no json"))
    }
}
