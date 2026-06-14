package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Expense
import com.example.expensetracker.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case to retrieve all expenses.
 *
 * We use constructor injection with @Inject so Dagger-Hilt knows how to supply
 * the ExpenseRepository implementation when this class is needed.
 */
class GetExpensesUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    /**
     * Operator function allowing us to call this use case like a function: getExpensesUseCase()
     */
    operator fun invoke(): Flow<List<Expense>> {
        return repository.getAllExpenses()
    }
}
