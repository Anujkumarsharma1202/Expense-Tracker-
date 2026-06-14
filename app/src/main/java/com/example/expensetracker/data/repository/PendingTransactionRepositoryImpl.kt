package com.example.expensetracker.data.repository

import com.example.expensetracker.data.local.dao.PendingTransactionDao
import com.example.expensetracker.data.local.entity.PendingTransactionEntity
import com.example.expensetracker.domain.model.PendingTransaction
import com.example.expensetracker.domain.repository.PendingTransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Implementation of PendingTransactionRepository interface.
 */
class PendingTransactionRepositoryImpl @Inject constructor(
    private val pendingTransactionDao: PendingTransactionDao
) : PendingTransactionRepository {

    override fun getAllPendingTransactions(): Flow<List<PendingTransaction>> {
        return pendingTransactionDao.getAllPendingTransactions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun insertPendingTransaction(transaction: PendingTransaction): Long {
        return pendingTransactionDao.insertPendingTransaction(
            PendingTransactionEntity.fromDomain(transaction)
        )
    }

    override suspend fun deletePendingTransaction(id: Long) {
        pendingTransactionDao.deletePendingTransaction(id)
    }
}
