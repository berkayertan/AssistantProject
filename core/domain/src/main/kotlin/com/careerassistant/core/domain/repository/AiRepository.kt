package com.careerassistant.core.domain.repository

import com.careerassistant.core.domain.model.AiMode
import com.careerassistant.core.domain.model.AnswerEvaluation
import com.careerassistant.core.domain.model.AnswerEvaluationRequest
import com.careerassistant.core.domain.model.CoverLetterRequest
import com.careerassistant.core.domain.model.CvReview
import com.careerassistant.core.domain.model.CvReviewRequest
import com.careerassistant.core.domain.model.GeneratedCoverLetter
import com.careerassistant.core.domain.model.InterviewQuestionRequest
import com.careerassistant.core.domain.model.JobMatchRequest
import com.careerassistant.core.domain.model.JobMatchReview

/**
 * AI-powered analyses. Implementations build the prompts, call the configured provider
 * (demo or backend proxy), retry recoverable failures and validate the answer, so callers
 * only ever see well-formed results or an [com.careerassistant.core.domain.model.AiException].
 */
interface AiRepository {
    val mode: AiMode

    suspend fun reviewCv(request: CvReviewRequest): CvReview

    suspend fun matchJob(request: JobMatchRequest): JobMatchReview

    /** The interviewer's next question; may follow up on earlier answers. */
    suspend fun nextInterviewQuestion(request: InterviewQuestionRequest): String

    suspend fun evaluateAnswer(request: AnswerEvaluationRequest): AnswerEvaluation

    suspend fun writeCoverLetter(request: CoverLetterRequest): GeneratedCoverLetter
}
