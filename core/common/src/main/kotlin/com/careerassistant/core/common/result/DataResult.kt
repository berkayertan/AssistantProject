package com.careerassistant.core.common.result

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** Loading / success / error wrapper for streams consumed by the presentation layer. */
sealed interface DataResult<out T> {
    data object Loading : DataResult<Nothing>
    data class Success<T>(val data: T) : DataResult<T>
    data class Error(val exception: Throwable) : DataResult<Nothing>
}

/**
 * Wraps each emission in [DataResult.Success], starts with [DataResult.Loading] and
 * converts an upstream failure into a terminal [DataResult.Error].
 * Cancellation is never swallowed.
 */
fun <T> Flow<T>.asResult(): Flow<DataResult<T>> =
    map<T, DataResult<T>> { DataResult.Success(it) }
        .onStart { emit(DataResult.Loading) }
        .catch { throwable ->
            if (throwable is CancellationException) throw throwable
            emit(DataResult.Error(throwable))
        }
