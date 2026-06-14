package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject

/**
 * Domain data model representing the calculated analytical spending statistics.
 */
data class AnalyticsData(
    val categorySpending: Map<Category, Double>,
    val monthlyTrends: List<MonthlyTrendPoint>,
    val topMerchants: List<MerchantSpend>
)

/**
 * Represents a single coordinate/point in our trend line chart.
 */
data class MonthlyTrendPoint(
    val label: String,
    val amount: Double,
    val date: Instant // used for chronological sorting
)

/**
 * Represents a ranked merchant spend element.
 */
data class MerchantSpend(
    val merchant: String,
    val amount: Double,
    val percentage: Float
)

/**
 * Core domain usecase that parses raw expenses list to generate structured analytics.
 */
class GetAnalyticsUseCase @Inject constructor() {

    private val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy")
        .withZone(ZoneId.systemDefault())

    private val dayFormatter = DateTimeFormatter.ofPattern("dd MMM")
        .withZone(ZoneId.systemDefault())

    operator fun invoke(expenses: List<Expense>): AnalyticsData {
        if (expenses.isEmpty()) {
            return AnalyticsData(emptyMap(), emptyList(), emptyList())
        }

        val totalSpent = expenses.sumOf { it.amount }

        // 1. Calculate Category spending map
        val categorySpending = expenses.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        // 2. Calculate Top 5 Merchants
        val topMerchants = expenses.groupBy { it.merchant.trim() }
            .map { (merchant, list) ->
                val merchantSum = list.sumOf { it.amount }
                val pct = if (totalSpent > 0.0) ((merchantSum / totalSpent) * 100f).toFloat() else 0f
                MerchantSpend(merchant, merchantSum, pct)
            }
            .sortedByDescending { it.amount }
            .take(5)

        // 3. Calculate Monthly / Daily trends
        val earliest = expenses.minOf { it.date }
        val latest = expenses.maxOf { it.date }
        val daysSpan = ChronoUnit.DAYS.between(earliest, latest)

        // If data spans across more than 30 days, we group by month. Otherwise, we group by day.
        val trends = if (daysSpan > 30) {
            expenses.groupBy { monthFormatter.format(it.date) }
                .map { (label, list) ->
                    val sum = list.sumOf { it.amount }
                    val representativeDate = list.first().date
                    MonthlyTrendPoint(label, sum, representativeDate)
                }
                .sortedBy { it.date }
        } else {
            expenses.groupBy { dayFormatter.format(it.date) }
                .map { (label, list) ->
                    val sum = list.sumOf { it.amount }
                    val representativeDate = list.first().date
                    MonthlyTrendPoint(label, sum, representativeDate)
                }
                .sortedBy { it.date }
        }

        return AnalyticsData(categorySpending, trends, topMerchants)
    }
}
