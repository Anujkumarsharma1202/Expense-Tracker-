package com.example.expensetracker.data.repository

import com.example.expensetracker.data.local.dao.ExpenseDao
import com.example.expensetracker.data.local.entity.ExpenseEntity
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import com.example.expensetracker.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

/**
 * Implementation of ExpenseRepository.
 * Bridge between Domain Use Cases and the Data Layer (DAO).
 */
class ExpenseRepositoryImpl @Inject constructor(
    private val expenseDao: ExpenseDao
) : ExpenseRepository {

    override fun getAllExpenses(): Flow<List<Expense>> {
        // Map the cold stream Flow<List<ExpenseEntity>> into a Domain-friendly Flow<List<Expense>>
        return expenseDao.getAllExpenses().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun insertExpense(expense: Expense): Long {
        return expenseDao.insertExpense(ExpenseEntity.fromDomain(expense))
    }

    override suspend fun deleteExpense(id: Long) {
        expenseDao.deleteExpense(id)
    }

    override suspend fun getSumOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Double? {
        return expenseDao.getSumOfExpenses(category, startTime, endTime)
    }

    override suspend fun getCountOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Int {
        return expenseDao.getCountOfExpenses(category, startTime, endTime)
    }
}
