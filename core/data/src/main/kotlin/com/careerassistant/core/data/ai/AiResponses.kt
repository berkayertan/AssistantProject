package com.careerassistant.core.data.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

/*
 * The JSON shapes the prompts ask for. Everything has a default and scores are read as
 * raw primitives, so a slightly different answer (a missing list, "78" or 78.5 for a
 * score) is normalised by [AiResponseParser] instead of failing outright.
 */

@Serializable
internal data class CvReviewResponse(
    @SerialName("overall_score") val overallScore: JsonPrimitive? = null,
    @SerialName("category_scores") val categoryScores: Map<String, JsonPrimitive> = emptyMap(),
    val summary: String = "",
    val strengths: List<String> = emptyList(),
    val suggestions: List<SuggestionResponse> = emptyList(),
    @SerialName("matched_keywords") val matchedKeywords: List<String> = emptyList(),
    @SerialName("missing_keywords") val missingKeywords: List<String> = emptyList(),
)

@Serializable
internal data class SuggestionResponse(
    val category: String = "",
    val severity: String = "",
    val text: String = "",
)

@Serializable
internal data class JobMatchResponse(
    @SerialName("match_score") val matchScore: JsonPrimitive? = null,
    @SerialName("matching_skills") val matchingSkills: List<String> = emptyList(),
    @SerialName("missing_skills") val missingSkills: List<String> = emptyList(),
    @SerialName("relevant_experience") val relevantExperience: List<String> = emptyList(),
    @SerialName("missing_qualifications") val missingQualifications: List<String> = emptyList(),
    @SerialName("recommended_improvements") val recommendedImprovements: List<String> = emptyList(),
    @SerialName("interview_topics") val interviewTopics: List<String> = emptyList(),
    val explanation: String = "",
    @SerialName("job_title") val jobTitle: String? = null,
    val company: String? = null,
    val location: String? = null,
)

@Serializable
internal data class InterviewQuestionResponse(val question: String = "")

@Serializable
internal data class AnswerEvaluationResponse(
    val score: JsonPrimitive? = null,
    val strengths: List<String> = emptyList(),
    val weaknesses: List<String> = emptyList(),
    @SerialName("improved_answer") val improvedAnswer: String = "",
)

@Serializable
internal data class CoverLetterResponse(val letter: String = "")
