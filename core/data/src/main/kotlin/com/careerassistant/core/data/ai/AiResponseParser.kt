package com.careerassistant.core.data.ai

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.AiSuggestion
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.AnswerEvaluation
import com.careerassistant.core.domain.model.CvCategoryScore
import com.careerassistant.core.domain.model.CvReview
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.GeneratedCoverLetter
import com.careerassistant.core.domain.model.JobMatchReview
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Turns a model's text answer into domain results. Models don't always follow the format
 * exactly, so this tolerates code fences and prose around the JSON, unknown fields,
 * numbers written as strings or decimals, and odd casing. It does not guess at content:
 * an answer without a score, or a match without an explanation, is rejected as
 * [AiError.InvalidResponse] (which the repository retries).
 */
internal class AiResponseParser @Inject constructor() {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun parseCvReview(text: String, source: AnalysisSource): CvReview {
        val response = decode(text, CvReviewResponse.serializer())
        val overall = response.overallScore.toScore() ?: invalid("CV review has no overall_score")
        val categories = response.categoryScores.mapNotNull { (name, value) ->
            val category = categoryFromWire(name) ?: return@mapNotNull null
            value.toScore()?.let { CvCategoryScore(category, it) }
        }.distinctBy { it.category }
        return CvReview(
            overallScore = overall,
            categoryScores = categories,
            summary = response.summary.clean(MAX_PARAGRAPH_LENGTH),
            strengths = response.strengths.cleanList(),
            suggestions = response.suggestions
                .mapNotNull { suggestion ->
                    val text = suggestion.text.clean(MAX_ITEM_LENGTH).takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    AiSuggestion(
                        category = categoryFromWire(suggestion.category) ?: DEFAULT_SUGGESTION_CATEGORY,
                        severity = severityFromWire(suggestion.severity),
                        text = text,
                    )
                }
                .distinctBy { it.text.lowercase() }
                .take(MAX_ITEMS),
            matchedKeywords = response.matchedKeywords.cleanList(MAX_KEYWORDS),
            missingKeywords = response.missingKeywords.cleanList(MAX_KEYWORDS),
            source = source,
        )
    }

    fun parseJobMatch(text: String, source: AnalysisSource): JobMatchReview {
        val response = decode(text, JobMatchResponse.serializer())
        val score = response.matchScore.toScore() ?: invalid("Job match has no match_score")
        val explanation = response.explanation.clean(MAX_PARAGRAPH_LENGTH)
        if (explanation.isEmpty()) invalid("Job match has no explanation")
        return JobMatchReview(
            matchScore = score,
            matchingSkills = response.matchingSkills.cleanList(MAX_KEYWORDS),
            missingSkills = response.missingSkills.cleanList(MAX_KEYWORDS),
            relevantExperience = response.relevantExperience.cleanList(),
            missingQualifications = response.missingQualifications.cleanList(),
            recommendedImprovements = response.recommendedImprovements.cleanList(),
            interviewTopics = response.interviewTopics.cleanList(),
            explanation = explanation,
            detectedTitle = response.jobTitle?.clean(MAX_FIELD_LENGTH)?.takeIf { it.isNotEmpty() },
            detectedCompany = response.company?.clean(MAX_FIELD_LENGTH)?.takeIf { it.isNotEmpty() },
            detectedLocation = response.location?.clean(MAX_FIELD_LENGTH)?.takeIf { it.isNotEmpty() },
            source = source,
        )
    }

    fun parseInterviewQuestion(text: String): String {
        val question = decode(text, InterviewQuestionResponse.serializer()).question.clean(MAX_QUESTION_LENGTH)
        if (question.isEmpty()) invalid("No question in the answer")
        return question
    }

    fun parseAnswerEvaluation(text: String, source: AnalysisSource): AnswerEvaluation {
        val response = decode(text, AnswerEvaluationResponse.serializer())
        val score = response.score.toScore() ?: invalid("Evaluation has no score")
        val improved = response.improvedAnswer.clean(MAX_PARAGRAPH_LENGTH)
        if (improved.isEmpty()) invalid("Evaluation has no improved answer")
        return AnswerEvaluation(
            score = score,
            strengths = response.strengths.cleanList(MAX_FEEDBACK_ITEMS),
            weaknesses = response.weaknesses.cleanList(MAX_FEEDBACK_ITEMS),
            improvedAnswer = improved,
            source = source,
        )
    }

    fun parseCoverLetter(text: String, source: AnalysisSource): GeneratedCoverLetter {
        val letter = decode(text, CoverLetterResponse.serializer()).letter
            .replace("\r\n", "\n")
            .lines().joinToString("\n") { it.trimEnd() }
            .replace(BLANK_LINES, "\n\n")
            .trim()
        if (letter.length < MIN_LETTER_LENGTH) invalid("Cover letter is missing or too short")
        return GeneratedCoverLetter(letter.take(MAX_LETTER_LENGTH), source)
    }

    private fun <T> decode(text: String, serializer: KSerializer<T>): T {
        val body = extractJsonObject(text) ?: invalid("No JSON object in the answer")
        return try {
            json.decodeFromString(serializer, body)
        } catch (e: SerializationException) {
            invalid("Answer does not match the expected JSON shape", e)
        } catch (e: IllegalArgumentException) {
            invalid("Answer does not match the expected JSON shape", e)
        }
    }

    private fun invalid(message: String, cause: Throwable? = null): Nothing =
        throw AiException(AiError.InvalidResponse, message, cause)

    companion object {
        const val MAX_ITEMS = 8
        const val MAX_KEYWORDS = 15
        const val MAX_ITEM_LENGTH = 400
        const val MAX_FIELD_LENGTH = 120
        const val MAX_PARAGRAPH_LENGTH = 1_500
        const val MAX_QUESTION_LENGTH = 600
        const val MAX_FEEDBACK_ITEMS = 4
        const val MIN_LETTER_LENGTH = 200
        const val MAX_LETTER_LENGTH = 6_000
        private val BLANK_LINES = Regex("\\n{3,}")
        private val DEFAULT_SUGGESTION_CATEGORY = CvScoreCategory.ExperiencePresentation

        /**
         * The first complete JSON object in [text], ignoring code fences or prose around
         * it. Braces inside strings are skipped. Null if there is none.
         */
        fun extractJsonObject(text: String): String? {
            var start = text.indexOf('{')
            while (start >= 0) {
                val end = matchingBrace(text, start)
                if (end != null) return text.substring(start, end + 1)
                start = text.indexOf('{', start + 1)
            }
            return null
        }

        private fun matchingBrace(text: String, start: Int): Int? {
            var depth = 0
            var inString = false
            var escaped = false
            for (i in start until text.length) {
                val c = text[i]
                when {
                    escaped -> escaped = false
                    inString && c == '\\' -> escaped = true
                    c == '"' -> inString = !inString
                    inString -> Unit
                    c == '{' -> depth++
                    c == '}' -> if (--depth == 0) return i
                }
            }
            return null
        }

        /** A 0-100 score from 78, "78", 78.4 or "78%"; null if it isn't a number. */
        fun JsonPrimitive?.toScore(): Int? {
            if (this == null) return null
            val number = doubleOrNull ?: content.trim().removeSuffix("%").trim().toDoubleOrNull() ?: return null
            if (number.isNaN()) return null
            return number.roundToInt().coerceIn(0, 100)
        }

        private val WHITESPACE = Regex("[ \\t]+")

        private fun String.clean(maxLength: Int): String =
            trim().replace(WHITESPACE, " ").let { if (it.length > maxLength) it.take(maxLength - 1).trimEnd() + "…" else it }

        private fun List<String>.cleanList(max: Int = MAX_ITEMS): List<String> =
            map { it.clean(MAX_ITEM_LENGTH).removePrefix("- ").removePrefix("• ") }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .take(max)
    }
}
