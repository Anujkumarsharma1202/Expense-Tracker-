package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Expense
import com.example.expensetracker.domain.repository.ExpenseRepository
import javax.inject.Inject

/**
 * Use case to log a new expense or update an existing one.
 * Contains domain validation logic (business rules).
 */
class AddExpenseUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    /**
     * Executes the use case.
     * Enforces domain validations before inserting.
     * Throws IllegalArgumentException if business rules are violated.
     */
    suspend operator fun invoke(expense: Expense): Long {
        require(expense.amount > 0) { "Amount must be greater than zero." }
        require(expense.merchant.trim().isNotEmpty()) { "Merchant name cannot be empty." }
        return repository.insertExpense(expense)
    }
}
