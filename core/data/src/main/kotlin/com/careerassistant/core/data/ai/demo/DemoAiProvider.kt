package com.careerassistant.core.data.ai.demo

import com.careerassistant.core.data.ai.AnswerEvaluationPayload
import com.careerassistant.core.data.ai.AnswerEvaluationResponse
import com.careerassistant.core.data.ai.CoverLetterPayload
import com.careerassistant.core.data.ai.CoverLetterResponse
import com.careerassistant.core.data.ai.CvReviewPayload
import com.careerassistant.core.data.ai.CvReviewResponse
import com.careerassistant.core.data.ai.InterviewQuestionPayload
import com.careerassistant.core.data.ai.InterviewQuestionResponse
import com.careerassistant.core.data.ai.JobMatchPayload
import com.careerassistant.core.data.ai.JobMatchResponse
import com.careerassistant.core.network.ai.AiCompletionRequest
import com.careerassistant.core.network.ai.AiProvider
import com.careerassistant.core.network.ai.AiProviderException
import com.careerassistant.core.network.ai.AiTask
import kotlinx.coroutines.delay
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * The mock AI provider: runs the app end to end without an API key or network. It reads
 * the structured payload instead of the prompt and answers with the same JSON a model is
 * asked for, so parsing, validation and storage are exercised exactly as in live mode.
 * Results are clearly labelled as simulated in the UI.
 */
internal class DemoAiProvider(
    private val clock: Clock,
    /** Short pause so the app's progress states behave as they would with a real model. */
    private val latencyMillis: Long,
) : AiProvider {

    @Inject
    constructor(clock: Clock) : this(clock, DEFAULT_LATENCY_MILLIS)

    override val isSimulated: Boolean = true

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun complete(request: AiCompletionRequest): String {
        if (latencyMillis > 0) delay(latencyMillis)
        val today = LocalDate.now(clock)
        return try {
            when (request.task) {
                AiTask.CvReview -> {
                    val input = json.decodeFromJsonElement(CvReviewPayload.serializer(), request.payload)
                    json.encodeToString(CvReviewResponse.serializer(), DemoCvReviewer.review(input, today))
                }
                AiTask.JobMatch -> {
                    val input = json.decodeFromJsonElement(JobMatchPayload.serializer(), request.payload)
                    json.encodeToString(JobMatchResponse.serializer(), DemoJobMatcher.match(input, today))
                }
                AiTask.InterviewQuestion -> {
                    val input = json.decodeFromJsonElement(InterviewQuestionPayload.serializer(), request.payload)
                    json.encodeToString(InterviewQuestionResponse.serializer(), DemoInterviewer.nextQuestion(input))
                }
                AiTask.InterviewEvaluation -> {
                    val input = json.decodeFromJsonElement(AnswerEvaluationPayload.serializer(), request.payload)
                    json.encodeToString(AnswerEvaluationResponse.serializer(), DemoInterviewer.evaluate(input))
                }
                AiTask.CoverLetter -> {
                    val input = json.decodeFromJsonElement(CoverLetterPayload.serializer(), request.payload)
                    json.encodeToString(CoverLetterResponse.serializer(), DemoCoverLetterWriter.write(input, today))
                }
            }
        } catch (e: SerializationException) {
            throw AiProviderException(AiProviderException.Kind.Rejected, "Demo provider can't read the ${request.task} payload", cause = e)
        }
    }

    companion object {
        const val DEFAULT_LATENCY_MILLIS = 1_200L
    }
}
