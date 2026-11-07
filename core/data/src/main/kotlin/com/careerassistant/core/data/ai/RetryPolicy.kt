package com.careerassistant.core.data.ai

import com.careerassistant.core.domain.model.AiException
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.random.Random

/**
 * Retries recoverable AI failures with exponential backoff and jitter. A server's
 * Retry-After is honoured when it is short; when it is longer than [maxDelayMillis] the
 * error is returned straight away rather than keeping the user waiting.
 */
internal class RetryPolicy(
    val maxAttempts: Int = 3,
    private val initialDelayMillis: Long = 1_000,
    private val maxDelayMillis: Long = 8_000,
    private val random: Random = Random.Default,
) {
    init {
        require(maxAttempts >= 1) { "maxAttempts must be at least 1" }
    }

    suspend fun <T> execute(block: suspend (attempt: Int) -> T): T {
        var attempt = 1
        while (true) {
            try {
                return block(attempt)
            } catch (e: AiException) {
                if (!e.error.isRecoverable || attempt >= maxAttempts) throw e
                val retryAfter = e.retryAfterMillis
                if (retryAfter != null && retryAfter > maxDelayMillis) throw e
                delay(retryAfter ?: backoffMillis(attempt))
                attempt++
            }
        }
    }

    /** "Equal jitter": half the exponential delay, plus a random part of the other half. */
    fun backoffMillis(attempt: Int): Long {
        val exponential = min(maxDelayMillis, initialDelayMillis shl (attempt - 1).coerceIn(0, 20))
        val half = exponential / 2
        return half + random.nextLong(half + 1)
    }
}
