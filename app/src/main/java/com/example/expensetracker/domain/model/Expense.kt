package com.example.expensetracker.domain.model

import java.time.Instant

/**
 * Represents a single expense transaction in the domain layer.
 *
 * @property id Unique identifier for the expense (0 indicates an unsaved/new expense).
 * @property amount The monetary value of the transaction.
 * @property category The category of the expense (e.g., FOOD, TRANSPORT).
 * @property merchant The merchant name or receiver of the payment.
 * @property date The exact date and time when the transaction took place.
 * @property accountInfo The bank or account name used for the payment (e.g., "SBI", "HDFC").
 * @property notes Additional optional details about the expense.
 */
data class Expense(
    val id: Long = 0,
    val amount: Double,
    val category: Category,
    val merchant: String,
    val date: Instant,
    val accountInfo: String?,
    val notes: String? = null
)
