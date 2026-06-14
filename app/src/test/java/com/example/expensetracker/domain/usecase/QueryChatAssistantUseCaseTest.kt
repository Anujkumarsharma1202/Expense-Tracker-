package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import com.example.expensetracker.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Fake implementation of the ExpenseRepository for isolated unit testing.
 */
private class ChatAssistantFakeRepository : ExpenseRepository {
    val expenses = mutableListOf<Expense>()

    override fun getAllExpenses(): Flow<List<Expense>> = flowOf(expenses)

    override suspend fun insertExpense(expense: Expense): Long {
        expenses.add(expense)
        return expenses.size.toLong()
    }

    override suspend fun deleteExpense(id: Long) {
        expenses.removeIf { it.id == id }
    }

    override suspend fun getSumOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Double? {
        return expenses.filter {
            (category == null || it.category == category) &&
                    (startTime == null || !it.date.isBefore(startTime)) &&
                    (endTime == null || !it.date.isAfter(endTime))
        }.sumOf { it.amount }
    }

    override suspend fun getCountOfExpenses(category: Category?, startTime: Instant?, endTime: Instant?): Int {
        return expenses.filter {
            (category == null || it.category == category) &&
                    (startTime == null || !it.date.isBefore(startTime)) &&
                    (endTime == null || !it.date.isAfter(endTime))
        }.size
    }
}

/**
 * Unit tests verifying natural query translation rules.
 */
class QueryChatAssistantUseCaseTest {

    private lateinit var repository: ChatAssistantFakeRepository
    private lateinit var usecase: QueryChatAssistantUseCase

    @Before
    fun setUp() {
        repository = ChatAssistantFakeRepository()
        usecase = QueryChatAssistantUseCase(repository)
    }

    @Test
    fun invoke_spendingQueryForFood_calculatesSumCorrectly() = runBlocking {
        repository.insertExpense(Expense(1, 100.0, Category.FOOD, "Swiggy", Instant.now(), "UPI"))
        repository.insertExpense(Expense(2, 200.0, Category.FOOD, "Zomato", Instant.now(), "Card"))
        repository.insertExpense(Expense(3, 400.0, Category.SHOPPING, "Amazon", Instant.now(), "Card"))

        val result = usecase("How much did I spend on food?")
        assertTrue(result.contains("spent a total of ₹300.00"))
        assertTrue(result.contains("Food & Dining"))
    }

    @Test
    fun invoke_howManyQueryForTransport_calculatesCountCorrectly() = runBlocking {
        repository.insertExpense(Expense(1, 150.0, Category.TRANSPORT, "Uber", Instant.now(), "UPI"))
        repository.insertExpense(Expense(2, 250.0, Category.TRANSPORT, "Ola", Instant.now(), "Card"))
        repository.insertExpense(Expense(3, 50.0, Category.FOOD, "Teastall", Instant.now(), "UPI"))

        val result = usecase("How many transactions did I log on transport?")
        assertTrue(result.contains("logged 2 transactions"))
        assertTrue(result.contains("Transport & Travel"))
    }

    @Test
    fun invoke_greetingQuery_returnsWelcomeGuideMessage() = runBlocking {
        val result = usecase("hello there!")
        assertTrue(result.contains("offline"))
        assertTrue(result.contains("Try asking me"))
    }

    @Test
    fun invoke_highestSpendQuery_returnsHighestSpendingCategory() = runBlocking {
        repository.insertExpense(Expense(1, 100.0, Category.FOOD, "Swiggy", Instant.now(), "UPI"))
        repository.insertExpense(Expense(2, 500.0, Category.SHOPPING, "Amazon", Instant.now(), "Card"))

        val result = usecase("Where did I spend the most?")
        assertTrue(result.contains("sabse zyada"))
        assertTrue(result.contains("Shopping"))
        assertTrue(result.contains("500.00"))
    }

    @Test
    fun invoke_recentTransactionsQuery_returnsRecentThreeTransactions() = runBlocking {
        repository.insertExpense(Expense(1, 100.0, Category.FOOD, "Swiggy", Instant.now(), "UPI"))
        repository.insertExpense(Expense(2, 200.0, Category.SHOPPING, "Amazon", Instant.now(), "Card"))

        val result = usecase("Show my recent transactions")
        assertTrue(result.contains("aakhri"))
        assertTrue(result.contains("Swiggy"))
        assertTrue(result.contains("Amazon"))
    }

    @Test
    fun invoke_savingsAdviceQuery_returnsPersonalizedTips() = runBlocking {
        repository.insertExpense(Expense(1, 400.0, Category.FOOD, "Restaurant", Instant.now(), "UPI"))
        repository.insertExpense(Expense(2, 100.0, Category.TRANSPORT, "Uber", Instant.now(), "Card"))

        // Total: 500, Food: 400 (80% of total) -> Food spend is high tip should trigger
        val result = usecase("How can I save money?")
        assertTrue(result.contains("Personalized Offline Savings Advice"))
        assertTrue(result.contains("Food & Dining"))
    }

    @Test
    fun invoke_totalSpentQuery_returnsTotalExpenditure() = runBlocking {
        repository.insertExpense(Expense(1, 100.0, Category.FOOD, "Swiggy", Instant.now(), "UPI"))
        repository.insertExpense(Expense(2, 200.0, Category.SHOPPING, "Amazon", Instant.now(), "Card"))

        val result = usecase("What is my total spending?")
        assertTrue(result.contains("spending"))
        assertTrue(result.contains("300.00"))
    }
}
