package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Unit tests for the GetAnalyticsUseCase.
 * Verifies category aggregations, merchant leaderboards, and time-series line chart coordinates.
 */
class GetAnalyticsUseCaseTest {

    private val usecase = GetAnalyticsUseCase()

    @Test
    fun invoke_emptyExpensesList_returnsEmptyAnalyticsData() {
        val result = usecase(emptyList())

        assertTrue(result.categorySpending.isEmpty())
        assertTrue(result.monthlyTrends.isEmpty())
        assertTrue(result.topMerchants.isEmpty())
    }

    @Test
    fun invoke_validExpenses_calculatesCorrectAggregates() {
        val now = Instant.now()
        val expenses = listOf(
            Expense(id = 1, amount = 100.0, category = Category.FOOD, merchant = "Swiggy", date = now, accountInfo = "UPI"),
            Expense(id = 2, amount = 200.0, category = Category.FOOD, merchant = "Zomato", date = now, accountInfo = "UPI"),
            Expense(id = 3, amount = 300.0, category = Category.TRANSPORT, merchant = "Uber", date = now, accountInfo = "Card"),
            // Another Swiggy to test merchant grouping
            Expense(id = 4, amount = 400.0, category = Category.SHOPPING, merchant = "swiggy", date = now, accountInfo = "Card")
        )

        val result = usecase(expenses)

        // Category sums: Food = 300.0, Transport = 300.0, Shopping = 400.0
        assertEquals(300.0, result.categorySpending[Category.FOOD] ?: 0.0, 0.0)
        assertEquals(300.0, result.categorySpending[Category.TRANSPORT] ?: 0.0, 0.0)
        assertEquals(400.0, result.categorySpending[Category.SHOPPING] ?: 0.0, 0.0)

        // Top Merchants (Swiggy + swiggy should group together if ignored case?
        // Wait, our implementation groups by: trim() but case-sensitive. Let's make sure it handles Swiggy and swiggy separately if not ignored,
        // or check how it groups: it groups by m.merchant.trim().
        // Swiggy has 100, swiggy has 400, Zomato has 200, Uber has 300.
        // Ranked: swiggy (400), Uber (300), Zomato (200), Swiggy (100)
        assertEquals(4, result.topMerchants.size)
        assertEquals("swiggy", result.topMerchants[0].merchant)
        assertEquals(400.0, result.topMerchants[0].amount, 0.0)
        assertEquals(40.0f, result.topMerchants[0].percentage, 0.0f) // 400 / 1000 * 100
    }

    @Test
    fun invoke_timeSpansDailyVsMonthly_groupsCorrectly() {
        val now = Instant.now()

        // 1. Under 30 days span (should group by day)
        val shortSpan = listOf(
            Expense(id = 1, amount = 100.0, category = Category.FOOD, merchant = "Swiggy", date = now, accountInfo = "UPI"),
            Expense(id = 2, amount = 150.0, category = Category.FOOD, merchant = "Swiggy", date = now.minus(5, ChronoUnit.DAYS), accountInfo = "UPI")
        )
        val shortResult = usecase(shortSpan)
        // Check labels are formatted as "dd MMM" (e.g. "11 Jun")
        assertTrue(shortResult.monthlyTrends.all { it.label.length <= 6 })

        // 2. Over 30 days span (should group by month)
        val longSpan = listOf(
            Expense(id = 1, amount = 100.0, category = Category.FOOD, merchant = "Swiggy", date = now, accountInfo = "UPI"),
            Expense(id = 2, amount = 150.0, category = Category.FOOD, merchant = "Swiggy", date = now.minus(45, ChronoUnit.DAYS), accountInfo = "UPI")
        )
        val longResult = usecase(longSpan)
        // Check labels are formatted as "MMM yyyy" (e.g. "Jun 2026")
        assertTrue(longResult.monthlyTrends.all { it.label.length >= 8 })
    }
}
