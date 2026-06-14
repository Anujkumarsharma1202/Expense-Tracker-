package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/**
 * Unit tests for the PredictCategoryUseCase.
 * Validates the four-tier classification approach: MCM match, keywords, Naive Bayes, and OTHERS fallback.
 */
class PredictCategoryUseCaseTest {

    private val predictor = PredictCategoryUseCase()

    @Test
    fun invoke_exactMerchantMatchInHistory_returnsMostFrequentCategory() {
        val history = listOf(
            Expense(id = 1, amount = 100.0, category = Category.FOOD, merchant = "Swiggy", date = Instant.now(), accountInfo = "UPI"),
            Expense(id = 2, amount = 150.0, category = Category.FOOD, merchant = "Swiggy", date = Instant.now(), accountInfo = "UPI"),
            Expense(id = 3, amount = 500.0, category = Category.SHOPPING, merchant = "Swiggy", date = Instant.now(), accountInfo = "UPI"),
            Expense(id = 4, amount = 200.0, category = Category.TRANSPORT, merchant = "Uber", date = Instant.now(), accountInfo = "UPI")
        )

        // Swiggy is mapped to Category.FOOD (2 times) and Category.SHOPPING (1 time).
        // It should match Category.FOOD as it is the most frequent category.
        val result = predictor(merchant = "Swiggy", rawSmsBody = "", history = history)
        assertEquals(Category.FOOD, result)
    }

    @Test
    fun invoke_emptyHistoryWithKeywordInText_returnsHeuristicCategory() {
        val history = emptyList<Expense>()

        // "netflix" matches the ENTERTAINMENT keyword list
        val result = predictor(merchant = "Netflix Subscription", rawSmsBody = "Paid to Netflix info: sub.", history = history)
        assertEquals(Category.ENTERTAINMENT, result)
    }

    @Test
    fun invoke_unknownMerchantWithNaiveBayesContext_returnsNaiveBayesCategory() {
        val history = listOf(
            Expense(id = 1, amount = 120.0, category = Category.TRANSPORT, merchant = "Uber", date = Instant.now(), accountInfo = "Card", notes = "ride to office"),
            Expense(id = 2, amount = 80.0, category = Category.TRANSPORT, merchant = "Ola", date = Instant.now(), accountInfo = "UPI", notes = "cab trip to station"),
            Expense(id = 3, amount = 450.0, category = Category.FOOD, merchant = "HFC", date = Instant.now(), accountInfo = "UPI", notes = "burger meal with fries"),
            Expense(id = 4, amount = 300.0, category = Category.FOOD, merchant = "Diner", date = Instant.now(), accountInfo = "Card", notes = "dinner pizza plate")
        )

        // "BurgerKing" is unknown, but "meal" is associated with Category.FOOD in the training set vocabulary.
        // The classifier should predict Category.FOOD.
        val result = predictor(merchant = "BurgerKing", rawSmsBody = "Spent Rs 250 at BurgerKing for a meal.", history = history)
        assertEquals(Category.FOOD, result)
    }

    @Test
    fun invoke_noMatchesOrHistory_returnsOthersFallback() {
        val history = emptyList<Expense>()

        // No keywords, no history
        val result = predictor(merchant = "Acme Corp", rawSmsBody = "Paid Rs 1000 for standard contract.", history = history)
        assertEquals(Category.OTHERS, result)
    }
}
