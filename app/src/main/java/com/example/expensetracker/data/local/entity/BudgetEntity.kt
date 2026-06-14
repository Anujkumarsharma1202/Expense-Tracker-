package com.example.expensetracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.expensetracker.domain.model.Budget
import com.example.expensetracker.domain.model.Category

/**
 * Database Entity representing the "budgets" table.
 * It stores the spending limit per category.
 */
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val category: Category,
    val limitAmount: Double
) {
    /**
     * Converts to the domain model by appending the calculated current spent amount.
     */
    fun toDomain(currentSpent: Double): Budget {
        return Budget(
            category = category,
            limitAmount = limitAmount,
            currentSpent = currentSpent
        )
    }
}
