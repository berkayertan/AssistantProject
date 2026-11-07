package com.careerassistant.core.database.transaction

import androidx.room.withTransaction
import com.careerassistant.core.database.CareerDatabase

/**
 * Runs several DAO calls atomically. Repositories depend on this interface rather than
 * on [CareerDatabase], which keeps them unit-testable with a pass-through fake.
 */
interface TransactionRunner {
    suspend operator fun <R> invoke(block: suspend () -> R): R
}

internal class RoomTransactionRunner(private val db: CareerDatabase) : TransactionRunner {
    override suspend fun <R> invoke(block: suspend () -> R): R = db.withTransaction(block)
}
