package com.example.expensetracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.expensetracker.data.local.entity.ExpenseEntity
import com.example.expensetracker.domain.model.Category
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Data Access Object (DAO) for the expenses table.
 * Defines SQL queries and maps them to Kotlin function calls.
 */
@Dao
interface ExpenseDao {
    /**
     * Retrieves all expenses sorted by date descending.
     * Returns a cold flow which emits a new list of elements whenever the table is updated.
     */
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    /**
     * Inserts a new expense or replaces one if there's a conflict.
     * @return The row ID of the inserted item.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    /**
     * Deletes an expense by its unique ID.
     * @return The number of rows affected (should be 1 if deleted, 0 otherwise).
     */
    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpense(id: Long): Int

    /**
     * Retrieves the sum of expenses matching the specified category and date window.
     */
    @Query("SELECT SUM(amount) FROM expenses WHERE (:category IS NULL OR category = :category) AND (:startTime IS NULL OR date >= :startTime) AND (:endTime IS NULL OR date <= :endTime)")
    suspend fun getSumOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Double?

    /**
     * Retrieves the count of expenses matching the specified category and date window.
     */
    @Query("SELECT COUNT(*) FROM expenses WHERE (:category IS NULL OR category = :category) AND (:startTime IS NULL OR date >= :startTime) AND (:endTime IS NULL OR date <= :endTime)")
    suspend fun getCountOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Int
}
