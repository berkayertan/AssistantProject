package com.careerassistant.core.common.result

import app.cash.turbine.test
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataResultTest {

    @Test
    fun `emits loading then success for each value`() = runTest {
        flowOf(1, 2).asResult().test {
            assertEquals(DataResult.Loading, awaitItem())
            assertEquals(DataResult.Success(1), awaitItem())
            assertEquals(DataResult.Success(2), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `upstream exception becomes an error result`() = runTest {
        val failure = IllegalStateException("boom")
        flow<Int> { throw failure }.asResult().test {
            assertEquals(DataResult.Loading, awaitItem())
            val error = awaitItem()
            assertTrue(error is DataResult.Error)
            assertEquals(failure, (error as DataResult.Error).exception)
            awaitComplete()
        }
    }
}
