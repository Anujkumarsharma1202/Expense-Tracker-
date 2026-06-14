package com.example.expensetracker.domain.model

/**
 * Represents a budget limit for a specific category.
 *
 * @property category The expense category this budget applies to.
 * @property limitAmount The maximum amount allocated for this category.
 * @property currentSpent The total amount spent in this category so far.
 */
data class Budget(
    val category: Category,
    val limitAmount: Double,
    val currentSpent: Double = 0.0
) {
    /**
     * Checks if the budget has reached or exceeded a threshold percentage.
     */
    fun isThresholdExceeded(threshold: Double): Boolean {
        if (limitAmount <= 0) return false
        return (currentSpent / limitAmount) >= threshold
    }
}
