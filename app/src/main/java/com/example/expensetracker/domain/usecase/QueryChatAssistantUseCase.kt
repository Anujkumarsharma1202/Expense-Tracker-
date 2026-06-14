package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import javax.inject.Inject

/**
 * Usecase to parse natural language queries, map them to database aggregate functions (SUM/COUNT),
 * and format an appropriate conversational response.
 * Operates 100% on-device and offline.
 */
class QueryChatAssistantUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {

    suspend operator fun invoke(userQuery: String): String {
        val query = userQuery.lowercase(Locale.getDefault()).trim()

        // 1. Check for Thanks
        val isThanks = query.contains("thanks") || query.contains("thank you") || query.contains("shukriya") || query.equals("dhanyavad")
        if (isThanks) {
            return "You're welcome! Main aapka offline privacy-first expense companion hoon. Kuch aur details ya advice chahiye?"
        }

        // 2. Check for Top Spending Category
        val isHighestSpend = query.contains("highest") || query.contains("most") || query.contains("maximum") ||
                query.contains("top category") || query.contains("zyada kharch") || query.contains("sabse zyada")
        if (isHighestSpend) {
            val allExpenses = repository.getAllExpenses().first()
            if (allExpenses.isEmpty()) {
                return "Aapke pass abhi koi transactions nahi hain. Pehle ledger me transaction add karein."
            }
            val categorySums = allExpenses.groupBy { it.category }
                .mapValues { entry -> entry.value.sumOf { it.amount } }
            val highestCategoryEntry = categorySums.maxByOrNull { it.value }
            return if (highestCategoryEntry != null) {
                val catName = highestCategoryEntry.key.displayName
                val amount = String.format(Locale.getDefault(), "%,.2f", highestCategoryEntry.value)
                "Aapne sabse zyada **$catName** par kharch kiya hai: **₹$amount**."
            } else {
                "Kharchon ka data read nahi ho saka."
            }
        }

        // 3. Check for Recent Transactions
        val isRecent = query.contains("recent") || query.contains("last") || query.contains("latest") ||
                query.contains("history") || query.contains("aakhri") || query.contains("previous")
        if (isRecent) {
            val allExpenses = repository.getAllExpenses().first()
            if (allExpenses.isEmpty()) {
                return "Aapke pass abhi koi transaction history nahi hai."
            }
            val sortedExpenses = allExpenses.sortedByDescending { it.date }
            val countToTake = minOf(3, sortedExpenses.size)
            val recentList = sortedExpenses.take(countToTake)
            val sb = StringBuilder("Aapki aakhri $countToTake transactions:\n")
            val formatter = java.time.format.DateTimeFormatter.ofPattern("dd MMM")
                .withZone(ZoneId.systemDefault())
            recentList.forEachIndexed { index, exp ->
                val dateStr = formatter.format(exp.date)
                val amountStr = String.format(Locale.getDefault(), "%,.2f", exp.amount)
                sb.append("${index + 1}. **${exp.merchant}** - ₹$amountStr ($dateStr) [${exp.category.displayName}]\n")
            }
            return sb.toString()
        }

        // 4. Check for Savings Advice
        val isAdvice = query.contains("save") || query.contains("saving") || query.contains("budget") ||
                query.contains("advice") || query.contains("tip") || query.contains("savings") ||
                query.contains("paisa kaise bachaye")
        if (isAdvice) {
            val allExpenses = repository.getAllExpenses().first()
            if (allExpenses.isEmpty()) {
                return "Aapke pass koi transaction nahi hai. Kuch transaction log karne ke baad main personalized savings tips de paunga!"
            }
            val total = allExpenses.sumOf { it.amount }
            val categorySums = allExpenses.groupBy { it.category }
                .mapValues { entry -> entry.value.sumOf { it.amount } }
            
            val sb = StringBuilder("💡 **Personalized Offline Savings Advice:**\n\n")
            var addedTip = false
            
            val foodSpend = categorySums[Category.FOOD] ?: 0.0
            if (total > 0 && foodSpend / total > 0.35) {
                val pct = String.format(Locale.getDefault(), "%.1f", (foodSpend / total) * 100)
                sb.append("• **Food & Dining ($pct% of total)**: Aapka food spending normal se thoda high hai. Home cooking se aap 30% savings kar sakte hain.\n\n")
                addedTip = true
            }
            
            val shoppingSpend = categorySums[Category.SHOPPING] ?: 0.0
            if (total > 0 && shoppingSpend / total > 0.25) {
                val pct = String.format(Locale.getDefault(), "%.1f", (shoppingSpend / total) * 100)
                sb.append("• **Shopping ($pct% of total)**: Shopping par kharcha high hai. **48-Hour Rule** use karein—purchase karne se pehle wait karein.\n\n")
                addedTip = true
            }

            val entSpend = categorySums[Category.ENTERTAINMENT] ?: 0.0
            if (total > 0 && entSpend / total > 0.15) {
                val pct = String.format(Locale.getDefault(), "%.1f", (entSpend / total) * 100)
                sb.append("• **Entertainment ($pct% of total)**: Entertainment par spend high hai. Subs review aur unused memberships cancel karein.\n\n")
                addedTip = true
            }

            if (!addedTip) {
                sb.append("• **General Tip**: Aapka spending overall balanced aur badhiya hai! Budgets strict rakhein aur saving practice karte rahein.\n\n")
            }
            
            sb.append("Yeh predictions offline compute kiye gaye hain bina cloud analytics ke.")
            return sb.toString()
        }

        // 5. Check for Overall Total Spend
        val isTotalSpend = query.contains("total spending") || query.contains("total spend") || query.contains("overall spending") ||
                query.contains("total spent") || query.contains("net spent") || query.contains("total kharch") ||
                query.contains("net spend") || query.contains("overall spend") || query.contains("total kharcha")
        if (isTotalSpend) {
            val allExpenses = repository.getAllExpenses().first()
            val total = allExpenses.sumOf { it.amount }
            val formatted = String.format(Locale.getDefault(), "%,.2f", total)
            return "Aapka kul (all-time) spending **₹$formatted** hai."
        }

        // 6. Check if the query is a generic greeting or help request
        val isGreeting = query.contains("hello") || query.contains("hi ") || query.equals("hi") ||
                query.contains("hey") || query.contains("help") || query.contains("who are you") ||
                query.contains("what can you do")

        // 7. Extract category filter
        val category = when {
            query.contains("food") || query.contains("dining") || query.contains("eat") ||
                    query.contains("restaurant") || query.contains("cafe") || query.contains("swiggy") ||
                    query.contains("zomato") -> Category.FOOD
            query.contains("transport") || query.contains("travel") || query.contains("uber") ||
                    query.contains("ola") || query.contains("cab") || query.contains("taxi") ||
                    query.contains("bus") || query.contains("train") || query.contains("flight") ||
                    query.contains("petrol") || query.contains("fuel") -> Category.TRANSPORT
            query.contains("shopping") || query.contains("amazon") || query.contains("grocery") ||
                    query.contains("groceries") || query.contains("flipkart") || query.contains("mart") -> Category.SHOPPING
            query.contains("utility") || query.contains("utilities") || query.contains("bill") ||
                    query.contains("electricity") || query.contains("water") || query.contains("gas") ||
                    query.contains("recharge") || query.contains("phone") -> Category.UTILITIES
            query.contains("entertainment") || query.contains("movie") || query.contains("cinema") ||
                    query.contains("netflix") || query.contains("show") || query.contains("spotify") ||
                    query.contains("play") -> Category.ENTERTAINMENT
            query.contains("health") || query.contains("medical") || query.contains("pharmacy") ||
                    query.contains("doctor") || query.contains("medicine") || query.contains("hospital") -> Category.HEALTH
            query.contains("other") || query.contains("others") -> Category.OTHERS
            else -> null
        }

        val hasIntent = query.contains("spend") || query.contains("total") || query.contains("how") ||
                query.contains("count") || query.contains("outflow") || query.contains("cost") ||
                query.contains("many")

        if (isGreeting || (!hasIntent && category == null)) {
            return "Hey! Main aapka offline personal finance companion hoon. Main offline encrypted data par aggregates calculate kar sakta hoon.\n\nTry asking me:\n• 'Where did I spend the most?'\n• 'Show my recent transactions'\n• 'How much did I spend on food this month?'\n• 'How can I save money?'\n• 'What is my total spending today?'"
        }

        // 8. Extract intent type (Count vs Sum)
        val isCount = query.contains("how many") || query.contains("count") ||
                query.contains("number of") || query.contains("how often")

        // 9. Extract date timeframe window
        var startTime: Instant? = null
        var endTime: Instant? = null
        var timeframeLabel = "all time"

        val now = ZonedDateTime.now(ZoneId.systemDefault())

        if (query.contains("today")) {
            startTime = now.toLocalDate().atStartOfDay(now.zone).toInstant()
            endTime = now.toInstant()
            timeframeLabel = "today"
        } else if (query.contains("this month") || query.contains("month")) {
            val startOfMonth = now.withDayOfMonth(1).toLocalDate().atStartOfDay(now.zone).toInstant()
            startTime = startOfMonth
            endTime = now.toInstant()
            timeframeLabel = "this month"
        } else if (query.contains("this week") || query.contains("week")) {
            val startOfWeek = now.minusDays((now.dayOfWeek.value - 1).toLong()).toLocalDate().atStartOfDay(now.zone).toInstant()
            startTime = startOfWeek
            endTime = now.toInstant()
            timeframeLabel = "this week"
        } else if (query.contains("this year") || query.contains("year")) {
            val startOfYear = now.withDayOfYear(1).toLocalDate().atStartOfDay(now.zone).toInstant()
            startTime = startOfYear
            endTime = now.toInstant()
            timeframeLabel = "this year"
        }

        // 10. Query and formulate response
        val catLabel = category?.displayName ?: "all categories"

        return if (isCount) {
            val count = repository.getCountOfExpenses(category, startTime, endTime)
            "You logged $count transactions in $catLabel for $timeframeLabel."
        } else {
            val sum = repository.getSumOfExpenses(category, startTime, endTime) ?: 0.0
            val formattedSum = String.format(Locale.getDefault(), "%,.2f", sum)
            "You spent a total of ₹$formattedSum in $catLabel for $timeframeLabel."
        }
    }
}
