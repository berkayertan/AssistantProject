package com.careerassistant.core.data.ai

import com.careerassistant.core.domain.model.AiError
import com.careerassistant.core.domain.model.AiException
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RetryPolicyTest {

    private val policy = RetryPolicy(maxAttempts = 3, initialDelayMillis = 1_000, maxDelayMillis = 8_000, random = Random(42))

    @Test
    fun `recoverable failures are retried until success, with backoff`() = runTest {
        var calls = 0
        val result = policy.execute { attempt ->
            calls++
            if (attempt < 3) throw AiException(AiError.Network)
            "ok"
        }
        assertEquals("ok", result)
        assertEquals(3, calls)
        // Two waits: 500-1000 ms, then 1000-2000 ms.
        assertTrue(currentTime in 1_500..3_000)
    }

    @Test
    fun `gives up after the last attempt with the last error`() = runTest {
        var calls = 0
        val e = runCatching { policy.execute<Unit> { calls++; throw AiException(AiError.InvalidResponse) } }.exceptionOrNull()
        assertEquals(AiError.InvalidResponse, (e as AiException).error)
        assertEquals(3, calls)
    }

    @Test
    fun `non-recoverable failures are not retried`() = runTest {
        var calls = 0
        runCatching { policy.execute<Unit> { calls++; throw AiException(AiError.Rejected) } }
        assertEquals(1, calls)
    }

    @Test
    fun `a short Retry-After is honoured and a long one fails fast`() = runTest {
        var calls = 0
        policy.execute { attempt ->
            calls++
            if (attempt == 1) throw AiException(AiError.RateLimited, retryAfterMillis = 2_000)
        }
        assertEquals(2, calls)
        assertEquals(2_000L, currentTime)

        calls = 0
        runCatching { policy.execute<Unit> { calls++; throw AiException(AiError.RateLimited, retryAfterMillis = 60_000) } }
        assertEquals(1, calls)
    }

    @Test
    fun `backoff grows exponentially within bounds`() {
        repeat(20) {
            assertTrue(policy.backoffMillis(1) in 500..1_000)
            assertTrue(policy.backoffMillis(2) in 1_000..2_000)
            assertTrue(policy.backoffMillis(10) in 4_000..8_000)
        }
    }

    @Test
    fun `other exceptions propagate untouched`() {
        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { policy.execute<Unit> { error("bug") } }
        }
    }
}
