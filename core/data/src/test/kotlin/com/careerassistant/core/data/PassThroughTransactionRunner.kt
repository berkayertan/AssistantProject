package com.careerassistant.core.data

import com.careerassistant.core.database.transaction.TransactionRunner

/** Runs the block directly; atomicity itself is covered by the Room instrumented tests. */
internal object PassThroughTransactionRunner : TransactionRunner {
    var transactions = 0
        private set

    override suspend fun <R> invoke(block: suspend () -> R): R {
        transactions++
        return block()
    }
}
