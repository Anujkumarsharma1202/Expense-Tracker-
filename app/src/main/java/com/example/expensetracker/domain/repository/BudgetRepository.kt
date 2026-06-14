package com.example.expensetracker.domain.repository

import com.example.expensetracker.domain.model.Budget
import com.example.expensetracker.domain.model.Category
import kotlinx.coroutines.flow.Flow

/**
 * Interface defining operations for managing budgets.
 * Implemented in the Data layer.
 */
interface BudgetRepository {
    /**
     * Observes all budget settings.
     */
    fun getAllBudgets(): Flow<List<Budget>>

    /**
     * Sets or updates the budget limit for a specific category.
     */
    suspend fun setBudgetLimit(category: Category, limitAmount: Double)
}
