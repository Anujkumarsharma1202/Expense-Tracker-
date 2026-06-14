package com.example.expensetracker.ui.expense

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.domain.model.Budget
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import com.example.expensetracker.domain.model.PendingTransaction
import com.example.expensetracker.domain.model.ChatMessage
import kotlinx.coroutines.flow.collectLatest
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset

/**
 * Modern Material 3 dashboard styling colors.
 * We use a dark background palette with vibrant pastel accent tones for a premium aesthetic.
 */
private val DarkBackground = Color(0xFF121212)
private val CardBackground = Color(0xFF1E1E1E)
private val PrimaryAccent = Color(0xFF81C784) // Soft green
private val WarningOrange = Color(0xFFFFB74D) // Soft warning
private val AlertRed = Color(0xFFE57373)      // Soft alert
private val TextPrimary = Color(0xFFF5F5F5)
private val TextSecondary = Color(0xFFB0BEC5)

private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
    .withZone(ZoneId.systemDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseTrackerAppScreen(
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val budgets by viewModel.budgetsState.collectAsStateWithLifecycle()
    val predictedPendingTransactions by viewModel.predictedPendingTransactionsState.collectAsStateWithLifecycle()

    var showAddSheet by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var confirmingTransactionId by remember { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableStateOf(0) }

    // Launcher for dynamic runtime permissions
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val receiveGranted = permissions[Manifest.permission.RECEIVE_SMS] ?: false
        val readGranted = permissions[Manifest.permission.READ_SMS] ?: false
        if (receiveGranted || readGranted) {
            viewModel.scanSmsInbox(context)
        }
    }

    // Listen for transient repository events (e.g. "Expense added successfully")
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddSheet = true },
                    containerColor = PrimaryAccent,
                    contentColor = DarkBackground
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Expense")
                }
            }
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Header: Screen Title, SMS Sync, & Budget management buttons (split into 2 rows to prevent squeezing)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = com.example.expensetracker.R.drawable.app_logo),
                        contentDescription = "App Logo",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Secure Wallet",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                
                Spacer(modifier = Modifier.height(10.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val receiveGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                            val readGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
                            if (receiveGranted && readGranted) {
                                viewModel.scanSmsInbox(context)
                            } else {
                                smsPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.RECEIVE_SMS,
                                        Manifest.permission.READ_SMS
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CardBackground, contentColor = PrimaryAccent),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync SMS",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync SMS", maxLines = 1)
                    }
                    Button(
                        onClick = { showBudgetDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CardBackground, contentColor = PrimaryAccent),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Set Budgets",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set Budgets", maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tab navigation selector
            val tabs = listOf("Ledger", "Analytics", "Assistant")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = DarkBackground,
                contentColor = PrimaryAccent,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = PrimaryAccent
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedTab == index) PrimaryAccent else TextSecondary
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTab) {
                0 -> {
                    // Ledger Tab View
                    when (val state = expensesState) {
                        is ExpenseListUiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = PrimaryAccent)
                            }
                        }
                        is ExpenseListUiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Error: ${state.message}", color = AlertRed)
                            }
                        }
                        is ExpenseListUiState.Success -> {
                            val expenses = state.expenses
                            val totalSpent = expenses.sumOf { it.amount }

                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                item {
                                    TotalSpentCard(totalSpent = totalSpent)
                                }

                                if (predictedPendingTransactions.isNotEmpty()) {
                                    item {
                                        PendingTransactionsSection(
                                            pendingTransactions = predictedPendingTransactions,
                                            onConfirm = { pendingId ->
                                                confirmingTransactionId = pendingId
                                            },
                                            onDismiss = { pendingId ->
                                                viewModel.dismissPendingTransaction(pendingId)
                                            }
                                        )
                                    }
                                }

                                item {
                                    BudgetProgressSection(budgets = budgets)
                                }

                                item {
                                    Text(
                                        text = "Transactions",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }

                                if (expenses.isEmpty()) {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(200.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("No transactions logged. Tap + to add.", color = TextSecondary)
                                        }
                                    }
                                } else {
                                    items(expenses, key = { it.id }) { expense ->
                                        ExpenseItemRow(
                                            expense = expense,
                                            onDelete = { viewModel.deleteExpense(expense.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Analytics Tab View
                    val analyticsData by viewModel.analyticsState.collectAsStateWithLifecycle()
                    val state = expensesState
                    if (state is ExpenseListUiState.Success && analyticsData != null) {
                        val expenses = state.expenses
                        val totalSpent = expenses.sumOf { it.amount }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item {
                                TotalSpentCard(totalSpent = totalSpent)
                            }

                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Category Breakdown", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                        Spacer(modifier = Modifier.height(16.dp))
                                        DonutChart(categorySpending = analyticsData!!.categorySpending)
                                    }
                                }
                            }

                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = CardBackground)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        TrendLineChart(trends = analyticsData!!.monthlyTrends)
                                    }
                                }
                            }

                            item {
                                TopMerchantsList(merchants = analyticsData!!.topMerchants)
                            }
                        }
                    } else if (state is ExpenseListUiState.Loading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = PrimaryAccent)
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No spending data logged. Add expenses to see analytics.", color = TextSecondary)
                        }
                    }
                }
                2 -> {
                    // Chat Assistant Tab View
                    val chatHistory by viewModel.chatHistoryState.collectAsStateWithLifecycle()
                    ChatAssistantSection(
                        chatHistory = chatHistory,
                        onSendMessage = { query -> viewModel.sendChatMessage(query) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    // Modal sheet to log an expense
    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            containerColor = CardBackground,
            dragHandle = { BottomSheetDefaults.DragHandle(color = TextSecondary) }
        ) {
            AddExpenseForm(
                onSave = { amount, category, merchant, account, notes ->
                    viewModel.addExpense(
                        amount = amount,
                        category = category,
                        merchant = merchant,
                        date = Instant.now(),
                        accountInfo = account,
                        notes = notes
                    )
                    showAddSheet = false
                },
                onCancel = { showAddSheet = false }
            )
        }
    }

    // Dialog to set budget limit
    if (showBudgetDialog) {
        SetBudgetLimitDialog(
            onSave = { category, limit ->
                viewModel.setBudgetLimit(category, limit)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    // Dialog to choose category for unconfirmed transactions
    if (confirmingTransactionId != null) {
        val selectedTransPair = predictedPendingTransactions.find { it.first.id == confirmingTransactionId }
        val selectedTrans = selectedTransPair?.first
        val suggestedCategory = selectedTransPair?.second
        QuickCategoryDialog(
            merchantName = selectedTrans?.merchant ?: "Transaction",
            suggestedCategory = suggestedCategory,
            onCategorySelected = { category ->
                confirmingTransactionId?.let { id ->
                    viewModel.confirmPendingTransaction(id, category)
                }
                confirmingTransactionId = null
            },
            onDismiss = { confirmingTransactionId = null }
        )
    }
}

@Composable
fun TotalSpentCard(totalSpent: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text("TOTAL MONTHLY OUTFLOW", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "₹${String.format(Locale.getDefault(), "%,.2f", totalSpent)}",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryAccent
            )
        }
    }
}

@Composable
fun BudgetProgressSection(budgets: List<Budget>) {
    // Filter budgets that have limit > 0
    val activeBudgets = budgets.filter { it.limitAmount > 0 }
    if (activeBudgets.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Budget Status", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                activeBudgets.forEach { budget ->
                    val ratio = (budget.currentSpent / budget.limitAmount).coerceIn(0.0, 1.0).toFloat()
                    val color = when {
                        budget.isThresholdExceeded(0.95) -> AlertRed
                        budget.isThresholdExceeded(0.80) -> WarningOrange
                        else -> PrimaryAccent
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(budget.category.displayName, fontSize = 14.sp, color = TextPrimary)
                                if (budget.isThresholdExceeded(0.80)) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = "Alert",
                                        tint = color,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                "₹${budget.currentSpent.toInt()} / ₹${budget.limitAmount.toInt()}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = color,
                            trackColor = Color.DarkGray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseItemRow(
    expense: Expense,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.merchant, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = expense.category.displayName,
                        fontSize = 12.sp,
                        color = PrimaryAccent,
                        fontWeight = FontWeight.Medium
                    )
                    Text(" • ", color = TextSecondary)
                    Text(
                        text = expense.accountInfo ?: "Cash",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dateFormatter.format(expense.date),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
                if (!expense.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = expense.notes,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "-₹${String.format(Locale.getDefault(), "%.2f", expense.amount)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AlertRed
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Expense",
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseForm(
    onSave: (amount: Double, category: Category, merchant: String, account: String, notes: String?) -> Unit,
    onCancel: () -> Unit
) {
    var amountInput by remember { mutableStateOf("") }
    var merchantInput by remember { mutableStateOf("") }
    var accountInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(Category.FOOD) }
    var expandedCategoryMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        Text("Log New Outflow", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = amountInput,
            onValueChange = { amountInput = it },
            label = { Text("Amount (₹)", color = TextSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryAccent,
                unfocusedBorderColor = TextSecondary,
                focusedLabelColor = PrimaryAccent,
                unfocusedLabelColor = TextSecondary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = merchantInput,
            onValueChange = { merchantInput = it },
            label = { Text("Merchant / Payee", color = TextSecondary) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryAccent,
                unfocusedBorderColor = TextSecondary,
                focusedLabelColor = PrimaryAccent,
                unfocusedLabelColor = TextSecondary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Category dropdown
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedCategory.displayName,
                onValueChange = {},
                readOnly = true,
                label = { Text("Category", color = TextSecondary) },
                trailingIcon = {
                    Text(
                        text = "▼",
                        modifier = Modifier
                            .clickable { expandedCategoryMenu = true }
                            .padding(8.dp),
                        color = PrimaryAccent
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryAccent,
                    unfocusedBorderColor = TextSecondary,
                    focusedLabelColor = PrimaryAccent,
                    unfocusedLabelColor = TextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedCategoryMenu = true }
            )
            DropdownMenu(
                expanded = expandedCategoryMenu,
                onDismissRequest = { expandedCategoryMenu = false },
                modifier = Modifier.background(CardBackground)
            ) {
                Category.values().forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.displayName, color = TextPrimary) },
                        onClick = {
                            selectedCategory = category
                            expandedCategoryMenu = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = accountInput,
            onValueChange = { accountInput = it },
            label = { Text("Paid From (e.g. SBI, HDFC Card)", color = TextSecondary) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryAccent,
                unfocusedBorderColor = TextSecondary,
                focusedLabelColor = PrimaryAccent,
                unfocusedLabelColor = TextSecondary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = notesInput,
            onValueChange = { notesInput = it },
            label = { Text("Optional Notes", color = TextSecondary) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryAccent,
                unfocusedBorderColor = TextSecondary,
                focusedLabelColor = PrimaryAccent,
                unfocusedLabelColor = TextSecondary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onCancel,
                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray, contentColor = TextPrimary),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val amount = amountInput.toDoubleOrNull() ?: 0.0
                    val account = if (accountInput.isBlank()) "Cash" else accountInput
                    onSave(amount, selectedCategory, merchantInput, account, notesInput.ifBlank { null })
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = DarkBackground),
                modifier = Modifier.weight(1f)
            ) {
                Text("Save")
            }
        }
    }
}

@Composable
fun SetBudgetLimitDialog(
    onSave: (category: Category, limit: Double) -> Unit,
    onDismiss: () -> Unit
) {
    var limitInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(Category.FOOD) }
    var expandedCategoryMenu by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardBackground),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Set Category Budget", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(16.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedCategory.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Category", color = TextSecondary) },
                        trailingIcon = {
                            Text(
                                text = "▼",
                                modifier = Modifier
                                    .clickable { expandedCategoryMenu = true }
                                    .padding(8.dp),
                                color = PrimaryAccent
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryAccent,
                            unfocusedBorderColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedCategoryMenu = true }
                    )
                    DropdownMenu(
                        expanded = expandedCategoryMenu,
                        onDismissRequest = { expandedCategoryMenu = false },
                        modifier = Modifier.background(CardBackground)
                    ) {
                        Category.values().forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.displayName, color = TextPrimary) },
                                onClick = {
                                    selectedCategory = category
                                    expandedCategoryMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { limitInput = it },
                    label = { Text("Budget Limit (₹)", color = TextSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryAccent,
                        unfocusedBorderColor = TextSecondary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray, contentColor = TextPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val limit = limitInput.toDoubleOrNull() ?: 0.0
                            onSave(selectedCategory, limit)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = DarkBackground),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun PendingTransactionsSection(
    pendingTransactions: List<Pair<PendingTransaction, Category>>,
    onConfirm: (Long) -> Unit,
    onDismiss: (Long) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Review Detected Expenses (${pendingTransactions.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarningOrange
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pendingTransactions.forEach { (pending, category) ->
                    var isExpanded by remember { mutableStateOf(false) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp))
                            .clickable { isExpanded = !isExpanded }
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pending.merchant,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = pending.accountInfo ?: "SMS Alert",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                    Text(" • ", color = TextSecondary)
                                    Text(
                                        text = "Suggested: ${category.displayName}",
                                        fontSize = 11.sp,
                                        color = PrimaryAccent,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Text(
                                text = "₹${pending.amount}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarningOrange
                            )
                        }

                        if (isExpanded) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = pending.rawSmsBody,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onDismiss(pending.id) },
                                colors = ButtonDefaults.textButtonColors(contentColor = AlertRed)
                            ) {
                                Text("Dismiss", fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onConfirm(pending.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = DarkBackground),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Confirm", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickCategoryDialog(
    merchantName: String,
    suggestedCategory: Category?,
    onCategorySelected: (Category) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardBackground),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Select Category",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Classify transaction for \"$merchantName\"",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Category.values().forEach { category ->
                        val isSuggested = category == suggestedCategory
                        val border = if (isSuggested) BorderStroke(1.5.dp, PrimaryAccent) else null
                        val containerColor = if (isSuggested) PrimaryAccent.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.2f)
                        val textFontWeight = if (isSuggested) FontWeight.Bold else FontWeight.Normal

                        SuggestionChip(
                            onClick = { onCategorySelected(category) },
                            label = {
                                Text(
                                    text = category.displayName,
                                    color = if (isSuggested) PrimaryAccent else TextPrimary,
                                    fontWeight = textFontWeight
                                )
                            },
                            border = border,
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = containerColor
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun DonutChart(
    categorySpending: Map<Category, Double>,
    modifier: Modifier = Modifier
) {
    val total = categorySpending.values.sum()
    if (total <= 0.0) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("No spending data available", color = TextSecondary, fontSize = 14.sp)
        }
        return
    }

    val categoryColors = mapOf(
        Category.FOOD to Color(0xFF81C784),
        Category.TRANSPORT to Color(0xFF64B5F6),
        Category.SHOPPING to Color(0xFFFFD54F),
        Category.UTILITIES to Color(0xFFFF8A65),
        Category.ENTERTAINMENT to Color(0xFFBA68C8),
        Category.HEALTH to Color(0xFF4DB6AC),
        Category.OTHERS to Color(0xFF90A4AE)
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Donut Canvas
        Canvas(modifier = modifier.size(120.dp)) {
            var startAngle = -90f
            val strokeWidth = 14.dp.toPx()

            categorySpending.forEach { (category, amount) ->
                val sweepAngle = ((amount / total) * 360f).toFloat()
                val color = categoryColors[category] ?: Color.Gray
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                startAngle += sweepAngle
            }
        }

        // Legend Column
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categorySpending.entries.sortedByDescending { it.value }.forEach { (category, amount) ->
                val color = categoryColors[category] ?: Color.Gray
                val percentage = (amount / total * 100).toInt()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color)
                    )
                    Text(
                        text = "${category.displayName}: ₹${amount.toInt()} ($percentage%)",
                        fontSize = 11.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun TrendLineChart(
    trends: List<com.example.expensetracker.domain.usecase.MonthlyTrendPoint>,
    modifier: Modifier = Modifier
) {
    if (trends.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Not enough data to render trend", color = TextSecondary, fontSize = 14.sp)
        }
        return
    }

    val maxAmount = trends.maxOf { it.amount }.coerceAtLeast(1.0)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Spending Trend", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        Canvas(modifier = modifier.fillMaxWidth().height(160.dp)) {
            val width = size.width
            val height = size.height
            val paddingLeft = 24.dp.toPx()
            val paddingRight = 24.dp.toPx()
            val paddingTop = 16.dp.toPx()
            val paddingBottom = 24.dp.toPx()

            val chartWidth = width - paddingLeft - paddingRight
            val chartHeight = height - paddingTop - paddingBottom

            val pointsCount = trends.size
            val stepX = if (pointsCount > 1) chartWidth / (pointsCount - 1) else chartWidth

            val path = Path()
            val fillPath = Path()

            // Draw grid lines
            val gridLines = 4
            for (i in 0 until gridLines) {
                val gridY = paddingTop + (chartHeight / (gridLines - 1)) * i
                drawLine(
                    color = Color.DarkGray.copy(alpha = 0.3f),
                    start = Offset(paddingLeft, gridY),
                    end = Offset(paddingLeft + chartWidth, gridY),
                    strokeWidth = 1.dp.toPx()
                )
            }

            trends.forEachIndexed { index, point ->
                val x = paddingLeft + index * stepX
                val y = paddingTop + chartHeight - ((point.amount / maxAmount) * chartHeight).toFloat()

                if (index == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }

                if (index == pointsCount - 1) {
                    fillPath.lineTo(x, paddingTop + chartHeight)
                    fillPath.lineTo(paddingLeft, paddingTop + chartHeight)
                    fillPath.close()
                }
            }

            if (pointsCount > 0) {
                // Background Shading
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(PrimaryAccent.copy(alpha = 0.25f), Color.Transparent),
                        startY = paddingTop,
                        endY = paddingTop + chartHeight
                    )
                )

                // Line Plot
                drawPath(
                    path = path,
                    color = PrimaryAccent,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Coordinate Points/Dots
                trends.forEachIndexed { index, point ->
                    val x = paddingLeft + index * stepX
                    val y = paddingTop + chartHeight - ((point.amount / maxAmount) * chartHeight).toFloat()

                    drawCircle(
                        color = PrimaryAccent,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = CardBackground,
                        radius = 1.5.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // X-Axis Labels Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            trends.forEach { point ->
                Text(
                    text = point.label,
                    fontSize = 9.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun TopMerchantsList(
    merchants: List<com.example.expensetracker.domain.usecase.MerchantSpend>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Top Spenders (Merchants)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            if (merchants.isEmpty()) {
                Text("No data available", color = TextSecondary, fontSize = 13.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    merchants.forEach { m ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(m.merchant, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                                Text("₹${m.amount.toInt()} (${m.percentage.toInt()}%)", fontSize = 13.sp, color = TextSecondary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { m.percentage / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = PrimaryAccent,
                                trackColor = Color.DarkGray
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatAssistantSection(
    chatHistory: List<ChatMessage>,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputQuery by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()

    // Auto-scroll to bottom on new messages
    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) {
            lazyListState.animateScrollToItem(chatHistory.size - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Messages list
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black.copy(alpha = 0.15f), shape = RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(chatHistory) { message ->
                val bubbleColor = if (message.isUser) PrimaryAccent.copy(alpha = 0.15f) else CardBackground
                val textAlignment = if (message.isUser) Alignment.End else Alignment.Start
                val contentColor = if (message.isUser) PrimaryAccent else TextPrimary

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Column(horizontalAlignment = textAlignment) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 12.dp,
                                topEnd = 12.dp,
                                bottomStart = if (message.isUser) 12.dp else 0.dp,
                                bottomEnd = if (message.isUser) 0.dp else 12.dp
                            ),
                            color = bubbleColor,
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Text(
                                text = message.text,
                                fontSize = 13.sp,
                                color = contentColor,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputQuery,
                onValueChange = { inputQuery = it },
                placeholder = { Text("Ask about your spending...", color = TextSecondary, fontSize = 13.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryAccent,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedLabelColor = PrimaryAccent,
                    unfocusedLabelColor = TextSecondary
                ),
                maxLines = 3,
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = {
                    if (inputQuery.isNotBlank()) {
                        onSendMessage(inputQuery)
                        inputQuery = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = DarkBackground),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(56.dp)
            ) {
                Text("Send")
            }
        }
    }
}
