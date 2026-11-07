package com.careerassistant.core.data.ai

import com.careerassistant.core.common.dispatchers.AppDispatcher
import com.careerassistant.core.common.dispatchers.Dispatcher
import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.AiMode
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.domain.model.AnswerEvaluation
import com.careerassistant.core.domain.model.AnswerEvaluationRequest
import com.careerassistant.core.domain.model.CoverLetterRequest
import com.careerassistant.core.domain.model.CvReview
import com.careerassistant.core.domain.model.CvReviewRequest
import com.careerassistant.core.domain.model.GeneratedCoverLetter
import com.careerassistant.core.domain.model.InterviewQuestionRequest
import com.careerassistant.core.domain.model.JobMatchRequest
import com.careerassistant.core.domain.model.JobMatchReview
import com.careerassistant.core.domain.repository.AiRepository
import com.careerassistant.core.network.ai.AiCompletionRequest
import com.careerassistant.core.network.ai.AiProvider
import com.careerassistant.core.network.ai.AiProviderException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Runs each AI task as: build prompt -> ask the provider -> parse and validate, retrying
 * the whole round when it fails in a recoverable way (including an unparseable answer,
 * since asking again usually fixes that).
 */
internal class DefaultAiRepository @Inject constructor(
    private val provider: AiProvider,
    private val parser: AiResponseParser,
    private val retryPolicy: RetryPolicy,
    private val languageProvider: AiLanguageProvider,
    @param:Dispatcher(AppDispatcher.IO) private val ioDispatcher: CoroutineDispatcher,
) : AiRepository {

    override val mode: AiMode = if (provider.isSimulated) AiMode.Demo else AiMode.Live

    private val source: AnalysisSource = if (provider.isSimulated) AnalysisSource.DemoAi else AnalysisSource.Ai

    override suspend fun reviewCv(request: CvReviewRequest): CvReview =
        run(PromptTemplates.cvReview(request, languageProvider.current())) { parser.parseCvReview(it, source) }

    override suspend fun matchJob(request: JobMatchRequest): JobMatchReview =
        run(PromptTemplates.jobMatch(request, languageProvider.current())) { parser.parseJobMatch(it, source) }

    override suspend fun nextInterviewQuestion(request: InterviewQuestionRequest): String =
        run(PromptTemplates.interviewQuestion(request, languageProvider.current())) { parser.parseInterviewQuestion(it) }

    override suspend fun evaluateAnswer(request: AnswerEvaluationRequest): AnswerEvaluation =
        run(PromptTemplates.answerEvaluation(request, languageProvider.current())) { parser.parseAnswerEvaluation(it, source) }

    override suspend fun writeCoverLetter(request: CoverLetterRequest): GeneratedCoverLetter =
        run(PromptTemplates.coverLetter(request, languageProvider.current())) { parser.parseCoverLetter(it, source) }

    private suspend fun <T> run(request: AiCompletionRequest, parse: (String) -> T): T = withContext(ioDispatcher) {
        retryPolicy.execute {
            val text = try {
                provider.complete(request)
            } catch (e: AiProviderException) {
                throw e.toAiException()
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuntimeException) {
                // A provider bug: report it like a refused request rather than crashing the screen,
                // and don't retry, since it would fail the same way.
                throw AiException(AiError.Rejected, "AI provider failed unexpectedly", e)
            }
            parse(text)
        }
    }

    private fun AiProviderException.toAiException(): AiException {
        val error = when (kind) {
            AiProviderException.Kind.Network -> AiError.Network
            AiProviderException.Kind.Timeout -> AiError.Timeout
            AiProviderException.Kind.RateLimited -> AiError.RateLimited
            AiProviderException.Kind.Server -> AiError.ServiceUnavailable
            AiProviderException.Kind.MalformedResponse -> AiError.ServiceUnavailable
            AiProviderException.Kind.Rejected -> AiError.Rejected
        }
        return AiException(error, message, cause = this, retryAfterMillis = retryAfterSeconds?.times(MILLIS_PER_SECOND))
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
