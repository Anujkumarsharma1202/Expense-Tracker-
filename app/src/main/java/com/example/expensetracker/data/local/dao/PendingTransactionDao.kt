package com.example.expensetracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.expensetracker.data.local.entity.PendingTransactionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for the pending_transactions table.
 */
@Dao
interface PendingTransactionDao {
    @Query("SELECT * FROM pending_transactions ORDER BY date DESC")
    fun getAllPendingTransactions(): Flow<List<PendingTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingTransaction(transaction: PendingTransactionEntity): Long

    @Query("DELETE FROM pending_transactions WHERE id = :id")
    suspend fun deletePendingTransaction(id: Long): Int
}
