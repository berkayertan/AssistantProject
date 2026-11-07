package com.careerassistant.core.testing.repository

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.AiMode
import com.careerassistant.core.domain.model.AiSuggestion
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.AnswerEvaluation
import com.careerassistant.core.domain.model.AnswerEvaluationRequest
import com.careerassistant.core.domain.model.CoverLetterRequest
import com.careerassistant.core.domain.model.CvReview
import com.careerassistant.core.domain.model.CvReviewRequest
import com.careerassistant.core.domain.model.CvScoreCategory
import com.careerassistant.core.domain.model.FindingSeverity
import com.careerassistant.core.domain.model.GeneratedCoverLetter
import com.careerassistant.core.domain.model.InterviewQuestionRequest
import com.careerassistant.core.domain.model.JobMatchRequest
import com.careerassistant.core.domain.model.JobMatchReview
import com.careerassistant.core.domain.repository.AiRepository

/**
 * Answers with fixed, plausible results and records every request. Set [failWith] to
 * make the next calls fail like an unreachable or misbehaving AI service.
 */
class FakeAiRepository(override var mode: AiMode = AiMode.Demo) : AiRepository {

    val cvRequests = mutableListOf<CvReviewRequest>()
    val jobMatchRequests = mutableListOf<JobMatchRequest>()

    var failWith: AiError? = null

    var cvReview: (CvReviewRequest) -> CvReview = { request ->
        CvReview(
            overallScore = (request.onDeviceCheck.overallScore + 5).coerceAtMost(100),
            categoryScores = request.onDeviceCheck.categoryScores,
            summary = "A solid CV for a ${request.targetRole} role.",
            strengths = listOf("Clear structure"),
            suggestions = listOf(AiSuggestion(CvScoreCategory.Keywords, FindingSeverity.Medium, "Name the frameworks you used.")),
            matchedKeywords = listOf("Kotlin"),
            missingKeywords = listOf("GraphQL"),
            source = sourceForMode(),
        )
    }

    var jobMatchReview: (JobMatchRequest) -> JobMatchReview = {
        JobMatchReview(
            matchScore = 72,
            matchingSkills = listOf("Kotlin", "Jetpack Compose"),
            missingSkills = listOf("GraphQL"),
            relevantExperience = listOf("Android Developer at Acme"),
            missingQualifications = listOf("5+ years of experience"),
            recommendedImprovements = listOf("Mention GraphQL if you have used it."),
            interviewTopics = listOf("Compose state management"),
            explanation = "Your CV covers most of the required skills.",
            detectedTitle = "Senior Android Engineer",
            detectedCompany = "Northwind Labs",
            detectedLocation = "Remote",
            source = sourceForMode(),
        )
    }

    val questions = mutableListOf<String>()
    val questionRequests = mutableListOf<InterviewQuestionRequest>()
    var questionFailure: AiError? = null
    var evaluationScore = 70

    override suspend fun nextInterviewQuestion(request: InterviewQuestionRequest): String {
        questionRequests += request
        (questionFailure ?: failWith)?.let { throw AiException(it) }
        return "Question ${request.questionNumber}".also { questions += it }
    }

    override suspend fun evaluateAnswer(request: AnswerEvaluationRequest): AnswerEvaluation {
        failWith?.let { throw AiException(it) }
        return AnswerEvaluation(evaluationScore, listOf("Clear"), listOf("Add an example"), "A better answer.", sourceForMode())
    }

    override suspend fun writeCoverLetter(request: CoverLetterRequest): GeneratedCoverLetter {
        failWith?.let { throw AiException(it) }
        return GeneratedCoverLetter("Dear ${request.input.companyName} team,\n\nI am applying.", sourceForMode())
    }

    override suspend fun reviewCv(request: CvReviewRequest): CvReview {
        cvRequests += request
        failWith?.let { throw AiException(it) }
        return cvReview(request)
    }

    override suspend fun matchJob(request: JobMatchRequest): JobMatchReview {
        jobMatchRequests += request
        failWith?.let { throw AiException(it) }
        return jobMatchReview(request)
    }

    private fun sourceForMode() = if (mode == AiMode.Demo) AnalysisSource.DemoAi else AnalysisSource.Ai
}
