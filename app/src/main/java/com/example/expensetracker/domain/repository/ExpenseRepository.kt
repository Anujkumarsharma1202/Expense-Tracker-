package com.example.expensetracker.domain.repository

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Interface defining operations for managing expenses.
 * Implemented in the Data layer.
 */
interface ExpenseRepository {
    /**
     * Observes all expenses sorted by date descending.
     */
    fun getAllExpenses(): Flow<List<Expense>>

    /**
     * Saves a new expense or updates an existing one.
     * @return The ID of the inserted/updated expense.
     */
    suspend fun insertExpense(expense: Expense): Long

    /**
     * Deletes an expense by its unique ID.
     */
    suspend fun deleteExpense(id: Long)

    /**
     * Retrieves the sum of expenses matching the specified category and date window.
     */
    suspend fun getSumOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Double?

    /**
     * Retrieves the count of expenses matching the specified category and date window.
     */
    suspend fun getCountOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Int
}
