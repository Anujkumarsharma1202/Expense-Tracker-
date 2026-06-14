package com.example.expensetracker.data.repository

import com.example.expensetracker.data.local.dao.BudgetDao
import com.example.expensetracker.data.local.dao.ExpenseDao
import com.example.expensetracker.data.local.entity.BudgetEntity
import com.example.expensetracker.domain.model.Budget
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Implementation of BudgetRepository.
 * Combines budget limits from the budgets database with the total computed expenses
 * dynamically in memory to produce real-time budget tracking.
 */
class BudgetRepositoryImpl @Inject constructor(
    private val budgetDao: BudgetDao,
    private val expenseDao: ExpenseDao
) : BudgetRepository {

    override fun getAllBudgets(): Flow<List<Budget>> {
        // Use combine operator to merge the budget settings flow and the expenses flow.
        // Whenever either database table changes, this logic triggers automatically,
        // recalculating current spending and emitting updated domain values to the UI.
        return combine(
            budgetDao.getAllBudgets(),
            expenseDao.getAllExpenses()
        ) { budgets, expenses ->
            // Group expenses by category and sum up amounts
            val spentByCategory = expenses.groupBy { it.category }
                .mapValues { entry -> entry.value.sumOf { it.amount } }

            budgets.map { entity ->
                val currentSpent = spentByCategory[entity.category] ?: 0.0
                entity.toDomain(currentSpent)
            }
        }
    }

    override suspend fun setBudgetLimit(category: Category, limitAmount: Double) {
        budgetDao.insertBudget(BudgetEntity(category, limitAmount))
    }
}
