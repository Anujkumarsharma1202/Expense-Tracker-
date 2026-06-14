package com.example.expensetracker.ui.expense

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensetracker.data.local.scanner.SmsInboxScanner
import com.example.expensetracker.domain.model.Budget
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import com.example.expensetracker.domain.model.PendingTransaction
import com.example.expensetracker.domain.repository.PendingTransactionRepository
import com.example.expensetracker.domain.model.ChatMessage
import com.example.expensetracker.domain.usecase.AddExpenseUseCase
import com.example.expensetracker.domain.usecase.DeleteExpenseUseCase
import com.example.expensetracker.domain.usecase.GetAnalyticsUseCase
import com.example.expensetracker.domain.usecase.AnalyticsData
import com.example.expensetracker.domain.usecase.GetBudgetsUseCase
import com.example.expensetracker.domain.usecase.GetExpensesUseCase
import com.example.expensetracker.domain.usecase.PredictCategoryUseCase
import com.example.expensetracker.domain.usecase.QueryChatAssistantUseCase
import com.example.expensetracker.domain.usecase.SetBudgetLimitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

/**
 * Screen State representing the loading/success/error statuses of the expense listing.
 */
sealed interface ExpenseListUiState {
    object Loading : ExpenseListUiState
    data class Success(val expenses: List<Expense>) : ExpenseListUiState
    data class Error(val message: String) : ExpenseListUiState
}

/**
 * ViewModel for managing expenses and budgets.
 * Exposes state flows of data to the UI using unidirectional data flow pattern (UDF).
 */
@HiltViewModel
class ExpenseViewModel @Inject constructor(
    private val getExpensesUseCase: GetExpensesUseCase,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val deleteExpenseUseCase: DeleteExpenseUseCase,
    private val getBudgetsUseCase: GetBudgetsUseCase,
    private val setBudgetLimitUseCase: SetBudgetLimitUseCase,
    private val pendingTransactionRepository: PendingTransactionRepository,
    private val smsInboxScanner: SmsInboxScanner,
    private val predictCategoryUseCase: PredictCategoryUseCase,
    private val getAnalyticsUseCase: GetAnalyticsUseCase,
    private val queryChatAssistantUseCase: QueryChatAssistantUseCase
) : ViewModel() {

    /**
     * Hot StateFlow exposing the expenses.
     * Starts with a Loading state, maps database flows to UI states, catches any database exceptions,
     * and maintains active observation only when there are active UI subscribers (via WhileSubscribed).
     */
    val expensesState: StateFlow<ExpenseListUiState> = getExpensesUseCase()
        .map<List<Expense>, ExpenseListUiState> { ExpenseListUiState.Success(it) }
        .catch { emit(ExpenseListUiState.Error(it.localizedMessage ?: "Unknown error occurred.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ExpenseListUiState.Loading
        )

    /**
     * Hot StateFlow exposing category budgets.
     */
    val budgetsState: StateFlow<List<Budget>> = getBudgetsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Hot StateFlow exposing unconfirmed transactions mapped with their dynamically predicted categories.
     * Combines pending transaction flows and confirmed expenses flows to calculate predictions in real time.
     */
    val predictedPendingTransactionsState: StateFlow<List<Pair<PendingTransaction, Category>>> =
        combine(
            pendingTransactionRepository.getAllPendingTransactions(),
            getExpensesUseCase()
        ) { pendingList, confirmedList ->
            pendingList.map { pending ->
                val predictedCat = predictCategoryUseCase(pending.merchant, pending.rawSmsBody, confirmedList)
                Pair(pending, predictedCat)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Hot StateFlow exposing reactive aggregated analytics data.
     * Derived reactively from the flow of confirmed expenses.
     */
    val analyticsState: StateFlow<AnalyticsData?> = getExpensesUseCase()
        .map { getAnalyticsUseCase(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Hello! I am your secure, offline AI Assistant. I parse natural language queries to compute database aggregates.\n\nTry asking me:\n• 'How much did I spend on food this month?'\n• 'What is my total spending today?'\n• 'How many transactions did I log on shopping?'",
                isUser = false
            )
        )
    )
    val chatHistoryState: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    /**
     * Private mutable shared flow to emit transient events (like error messages or success alerts).
     * Exposed as a read-only SharedFlow. Unlike StateFlow, SharedFlow events are not persisted;
     * they are consumed once (perfect for Snackbars or Toast notifications).
     */
    private val _uiEvent = MutableSharedFlow<String>()
    val uiEvent: SharedFlow<String> = _uiEvent.asSharedFlow()

    /**
     * Triggers expense saving inside the coroutine scope.
     */
    fun addExpense(
        amount: Double,
        category: Category,
        merchant: String,
        date: Instant,
        accountInfo: String,
        notes: String?
    ) {
        viewModelScope.launch {
            try {
                val expense = Expense(
                    amount = amount,
                    category = category,
                    merchant = merchant,
                    date = date,
                    accountInfo = accountInfo,
                    notes = notes
                )
                addExpenseUseCase(expense)
                _uiEvent.emit("Expense added successfully.")
            } catch (e: Exception) {
                _uiEvent.emit(e.localizedMessage ?: "Failed to save expense.")
            }
        }
    }

    /**
     * Triggers expense deletion inside the coroutine scope.
     */
    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            try {
                deleteExpenseUseCase(id)
                _uiEvent.emit("Expense deleted successfully.")
            } catch (e: Exception) {
                _uiEvent.emit(e.localizedMessage ?: "Failed to delete expense.")
            }
        }
    }

    /**
     * Triggers category budget limits updates.
     */
    fun setBudgetLimit(category: Category, limit: Double) {
        viewModelScope.launch {
            try {
                setBudgetLimitUseCase(category, limit)
                _uiEvent.emit("Budget limit updated for ${category.displayName}.")
            } catch (e: Exception) {
                _uiEvent.emit(e.localizedMessage ?: "Failed to update budget.")
            }
        }
    }

    /**
     * Confirms a pending SMS transaction and saves it to the main expenses table.
     */
    fun confirmPendingTransaction(pendingId: Long, category: Category) {
        viewModelScope.launch {
            try {
                val pendingList = predictedPendingTransactionsState.value
                val pendingPair = pendingList.find { it.first.id == pendingId }
                if (pendingPair != null) {
                    val pending = pendingPair.first
                    val expense = Expense(
                        amount = pending.amount,
                        category = category,
                        merchant = pending.merchant,
                        date = pending.date,
                        accountInfo = pending.accountInfo
                    )
                    addExpenseUseCase(expense)
                    pendingTransactionRepository.deletePendingTransaction(pendingId)
                    _uiEvent.emit("Transaction confirmed successfully.")
                } else {
                    _uiEvent.emit("Transaction not found.")
                }
            } catch (e: Exception) {
                _uiEvent.emit(e.localizedMessage ?: "Failed to confirm transaction.")
            }
        }
    }

    /**
     * Dismisses (deletes) a pending transaction without adding it to expenses.
     */
    fun dismissPendingTransaction(pendingId: Long) {
        viewModelScope.launch {
            try {
                pendingTransactionRepository.deletePendingTransaction(pendingId)
                _uiEvent.emit("Transaction dismissed.")
            } catch (e: Exception) {
                _uiEvent.emit(e.localizedMessage ?: "Failed to dismiss transaction.")
            }
        }
    }

    /**
     * Triggers the foreground SMS sweep.
     */
    fun scanSmsInbox(context: Context) {
        viewModelScope.launch {
            try {
                _uiEvent.emit("Syncing SMS transactions...")
                val count = smsInboxScanner.scanInbox(context)
                if (count > 0) {
                    _uiEvent.emit("Sync complete! Imported $count new transactions.")
                } else {
                    _uiEvent.emit("Sync complete. No new transactions found.")
                }
            } catch (e: Exception) {
                _uiEvent.emit(e.localizedMessage ?: "SMS Inbox scan failed.")
            }
        }
    }

    /**
     * Sends a natural language query to the AI assistant, executing local aggregates in background.
     */
    fun sendChatMessage(userQuery: String) {
        if (userQuery.isBlank()) return
        val userMsg = ChatMessage(text = userQuery, isUser = true)
        _chatHistory.value = _chatHistory.value + userMsg

        viewModelScope.launch {
            try {
                val response = queryChatAssistantUseCase(userQuery)
                val assistantMsg = ChatMessage(text = response, isUser = false)
                _chatHistory.value = _chatHistory.value + assistantMsg
            } catch (e: Exception) {
                val errorMsg = ChatMessage(text = "Error running query: ${e.localizedMessage}", isUser = false)
                _chatHistory.value = _chatHistory.value + errorMsg
            }
        }
    }
}
