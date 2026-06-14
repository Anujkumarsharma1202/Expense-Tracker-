package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.repository.BudgetRepository
import javax.inject.Inject

/**
 * Use case to set or update budget limits for a category.
 * Validates budget limits to ensure they are non-negative.
 */
class SetBudgetLimitUseCase @Inject constructor(
    private val repository: BudgetRepository
) {
    suspend operator fun invoke(category: Category, limitAmount: Double) {
        require(limitAmount >= 0) { "Budget limit cannot be negative." }
        repository.setBudgetLimit(category, limitAmount)
    }
}
