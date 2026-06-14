package com.example.expensetracker.domain.model

import java.time.Instant

/**
 * Domain model representing a transaction parsed from SMS that is awaiting user confirmation.
 */
data class PendingTransaction(
    val id: Long = 0,
    val amount: Double,
    val merchant: String,
    val date: Instant,
    val accountInfo: String?,
    val rawSmsBody: String
)
