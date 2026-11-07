package com.careerassistant.core.common.result

import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs [block] and returns its result, or the exception it threw. Unlike [runCatching],
 * coroutine cancellation is never swallowed, so callers can use it inside coroutines.
 */
suspend inline fun <T> catchingFailures(crossinline block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
