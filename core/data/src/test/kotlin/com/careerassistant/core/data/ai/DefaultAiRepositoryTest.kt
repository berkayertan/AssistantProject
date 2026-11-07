package com.careerassistant.core.data.ai

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import com.careerassistant.core.domain.model.AiMode
import com.careerassistant.core.domain.model.AnalysisSource
import com.careerassistant.core.network.ai.AiCompletionRequest
import com.careerassistant.core.network.ai.AiProvider
import com.careerassistant.core.network.ai.AiProviderException
import com.careerassistant.core.network.ai.AiTask
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class DefaultAiRepositoryTest {

    /** Replies with the queued answers in order; a Throwable is thrown instead. */
    private class ScriptedProvider(override val isSimulated: Boolean, vararg answers: Any) : AiProvider {
        private val queue = ArrayDeque(answers.toList())
        val requests = mutableListOf<AiCompletionRequest>()

        override suspend fun complete(request: AiCompletionRequest): String {
            requests += request
            return when (val next = queue.removeFirst()) {
                is Throwable -> throw next
                else -> next as String
            }
        }
    }

    private val scope = TestScope()

    private fun repository(provider: AiProvider) = DefaultAiRepository(
        provider = provider,
        parser = AiResponseParser(),
        retryPolicy = RetryPolicy(maxAttempts = 3, random = Random(1)),
        languageProvider = AiLanguageProvider { java.util.Locale.ENGLISH },
        ioDispatcher = StandardTestDispatcher(scope.testScheduler),
    )

    private val validReview = """{"overall_score": 80, "summary": "Good."}"""
    private val validMatch = """{"match_score": 65, "explanation": "Partial overlap."}"""

    @Test
    fun `mode and source follow the provider`() = scope.runTest {
        val demo = repository(ScriptedProvider(isSimulated = true, validReview))
        assertEquals(AiMode.Demo, demo.mode)
        assertEquals(AnalysisSource.DemoAi, demo.reviewCv(AiTestData.cvReviewRequest).source)

        val live = repository(ScriptedProvider(isSimulated = false, validMatch))
        assertEquals(AiMode.Live, live.mode)
        assertEquals(AnalysisSource.Ai, live.matchJob(AiTestData.jobMatchRequest).source)
    }

    @Test
    fun `the request carries the task and the prompts`() = scope.runTest {
        val provider = ScriptedProvider(isSimulated = false, validMatch)
        repository(provider).matchJob(AiTestData.jobMatchRequest)

        val request = provider.requests.single()
        assertEquals(AiTask.JobMatch, request.task)
        assertEquals(true, "Northwind Labs" in request.userPrompt)
    }

    @Test
    fun `network errors and unreadable answers are retried`() = scope.runTest {
        val provider = ScriptedProvider(
            false,
            AiProviderException(AiProviderException.Kind.Network, "offline"),
            "Sorry, I can't produce JSON right now.",
            validReview,
        )
        assertEquals(80, repository(provider).reviewCv(AiTestData.cvReviewRequest).overallScore)
        assertEquals(3, provider.requests.size)
    }

    @Test
    fun `provider failures map to domain errors`() = scope.runTest {
        val cases = mapOf(
            AiProviderException.Kind.Timeout to AiError.Timeout,
            AiProviderException.Kind.RateLimited to AiError.RateLimited,
            AiProviderException.Kind.Server to AiError.ServiceUnavailable,
            AiProviderException.Kind.MalformedResponse to AiError.ServiceUnavailable,
            AiProviderException.Kind.Network to AiError.Network,
        )
        cases.forEach { (kind, expected) ->
            val provider = ScriptedProvider(false, *Array(3) { AiProviderException(kind, kind.name) })
            val error = runCatching { repository(provider).reviewCv(AiTestData.cvReviewRequest) }.exceptionOrNull()
            assertEquals(kind.name, expected, (error as AiException).error)
            assertEquals(3, provider.requests.size)
        }
    }

    @Test
    fun `a rejected request fails at once`() = scope.runTest {
        val provider = ScriptedProvider(false, AiProviderException(AiProviderException.Kind.Rejected, "403"))
        val error = runCatching { repository(provider).matchJob(AiTestData.jobMatchRequest) }.exceptionOrNull()
        assertEquals(AiError.Rejected, (error as AiException).error)
        assertEquals(1, provider.requests.size)
    }

    @Test
    fun `rate limits carry the server's Retry-After`() = scope.runTest {
        val provider = ScriptedProvider(
            false,
            AiProviderException(AiProviderException.Kind.RateLimited, "429", retryAfterSeconds = 120),
        )
        val error = runCatching { repository(provider).reviewCv(AiTestData.cvReviewRequest) }.exceptionOrNull() as AiException
        assertEquals(120_000L, error.retryAfterMillis)
        // Two minutes is longer than the policy will wait, so it fails without retrying.
        assertEquals(1, provider.requests.size)
    }

    @Test
    fun `a provider bug becomes a non-retried error instead of a crash`() = scope.runTest {
        val provider = ScriptedProvider(false, IllegalStateException("bug"))
        val error = runCatching { repository(provider).reviewCv(AiTestData.cvReviewRequest) }.exceptionOrNull()
        assertEquals(AiError.Rejected, (error as AiException).error)
        assertEquals(1, provider.requests.size)
    }
}
