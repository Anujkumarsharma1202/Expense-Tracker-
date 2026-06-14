package com.example.expensetracker.domain.repository

import com.example.expensetracker.domain.model.PendingTransaction
import kotlinx.coroutines.flow.Flow

/**
 * Interface contract for managing Pending Transactions.
 */
interface PendingTransactionRepository {
    /**
     * Observes the active list of unconfirmed transactions parsed from SMS.
     */
    fun getAllPendingTransactions(): Flow<List<PendingTransaction>>

    /**
     * Inserts a newly parsed pending transaction.
     * @return The row ID of the inserted transaction.
     */
    suspend fun insertPendingTransaction(transaction: PendingTransaction): Long

    /**
     * Deletes a pending transaction (invoked when confirmed or dismissed).
     */
    suspend fun deletePendingTransaction(id: Long)
}
