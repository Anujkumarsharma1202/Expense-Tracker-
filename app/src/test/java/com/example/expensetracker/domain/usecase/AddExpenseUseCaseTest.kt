package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import com.example.expensetracker.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

/**
 * Unit test for the AddExpenseUseCase class.
 * We use a lightweight Fake implementation of the ExpenseRepository rather than
 * pulling in mocking frameworks. Fakes are extremely fast, compile-safe, and self-documenting.
 */
class AddExpenseUseCaseTest {

    private val fakeRepository = AddExpenseFakeRepository()
    private val addExpenseUseCase = AddExpenseUseCase(fakeRepository)

    @Test
    fun invoke_withValidExpense_insertsSuccessfully() = runTest {
        val expense = Expense(
            amount = 150.0,
            category = Category.FOOD,
            merchant = "McDonalds",
            date = Instant.now(),
            accountInfo = "HDFC Card"
        )

        val id = addExpenseUseCase(expense)

        // Verify that the ID returned matches the mock generated ID
        assertEquals(1L, id)
        // Verify that the expense was correctly appended to the fake repository list
        assertEquals(1, fakeRepository.insertedExpenses.size)
        assertEquals("McDonalds", fakeRepository.insertedExpenses[0].merchant)
    }

    @Test
    fun invoke_withNegativeAmount_throwsException() = runTest {
        val expense = Expense(
            amount = -10.0,
            category = Category.FOOD,
            merchant = "McDonalds",
            date = Instant.now(),
            accountInfo = "HDFC Card"
        )

        // Verify that passing a negative amount triggers the business rule exception
        try {
            addExpenseUseCase(expense)
            org.junit.Assert.fail("Expected IllegalArgumentException but no exception was thrown")
        } catch (e: IllegalArgumentException) {
            // Test passed
        }
    }

    @Test
    fun invoke_withEmptyMerchant_throwsException() = runTest {
        val expense = Expense(
            amount = 100.0,
            category = Category.FOOD,
            merchant = "   ",
            date = Instant.now(),
            accountInfo = "HDFC Card"
        )

        // Verify that passing an empty/blank merchant name triggers the validation exception
        try {
            addExpenseUseCase(expense)
            org.junit.Assert.fail("Expected IllegalArgumentException but no exception was thrown")
        } catch (e: IllegalArgumentException) {
            // Test passed
        }
    }
}

/**
 * A fake implementation of the ExpenseRepository interface for local testing.
 */
private class AddExpenseFakeRepository : ExpenseRepository {
    val insertedExpenses = mutableListOf<Expense>()

    override fun getAllExpenses(): Flow<List<Expense>> {
        return flowOf(insertedExpenses)
    }

    override suspend fun insertExpense(expense: Expense): Long {
        insertedExpenses.add(expense)
        return insertedExpenses.size.toLong()
    }

    override suspend fun deleteExpense(id: Long) {
        insertedExpenses.removeIf { it.id == id }
    }

    override suspend fun getSumOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Double? {
        return null
    }

    override suspend fun getCountOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Int {
        return 0
    }
}
