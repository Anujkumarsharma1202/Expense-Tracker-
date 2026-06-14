package com.example.expensetracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import java.time.Instant

/**
 * Database Entity representing the "expenses" table.
 * Separating Database models from Domain models is an industry standard
 * to ensure database changes (like column renaming or indexing) do not break
 * the pure business logic of our Domain layer.
 */
@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val category: Category,
    val merchant: String,
    val date: Instant,
    val accountInfo: String?,
    val notes: String?
) {
    /**
     * Converts this database entity into a clean domain model.
     */
    fun toDomain(): Expense {
        return Expense(
            id = id,
            amount = amount,
            category = category,
            merchant = merchant,
            date = date,
            accountInfo = accountInfo,
            notes = notes
        )
    }

    companion object {
        /**
         * Creates a database entity from a domain model.
         */
        fun fromDomain(expense: Expense): ExpenseEntity {
            return ExpenseEntity(
                id = expense.id,
                amount = expense.amount,
                category = expense.category,
                merchant = expense.merchant,
                date = expense.date,
                accountInfo = expense.accountInfo,
                notes = expense.notes
            )
        }
    }
}
