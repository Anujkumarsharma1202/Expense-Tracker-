package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Expense
import java.util.Locale
import javax.inject.Inject

/**
 * Usecase to predict the category of an unconfirmed transaction.
 * Employs a hybrid strategy:
 * 1. Exact merchant match in historical expenses (Merchant-to-Category Map).
 * 2. Keyword-based heuristics (scans merchant name and body for common payment indicators).
 * 3. Dynamic on-device Naive Bayes Classifier trained on confirmed expenses.
 * 4. Fallback to Category.OTHERS.
 */
class PredictCategoryUseCase @Inject constructor() {

    private val categoryKeywords = mapOf(
        Category.FOOD to listOf(
            "swiggy", "zomato", "restaurant", "cafe", "food", "domino", "starbucks",
            "eats", "diner", "bakery", "kitchen", "canteen", "pizza", "burger",
            "dining", "hotel", "dhaba", "sweet", "chaat", "tea", "coffee"
        ),
        Category.TRANSPORT to listOf(
            "uber", "ola", "irctc", "metro", "cab", "taxi", "railway", "auto",
            "petrol", "fuel", "shell", "hpcl", "bpcl", "iocl", "cng", "flight",
            "airlines", "indigo", "airindia", "travel", "yatra", "makemytrip"
        ),
        Category.SHOPPING to listOf(
            "amazon", "flipkart", "myntra", "grocery", "zepto", "blinkit",
            "supermarket", "mart", "store", "retail", "decathlon", "zara",
            "h&m", "nike", "shopping", "mall", "dmart", "jiomart", "spencer",
            "reliance", "bazaar", "fashion", "clothing"
        ),
        Category.UTILITIES to listOf(
            "electricity", "power", "water", "gas", "recharge", "airtel",
            "jio", "vi", "broadband", "wifi", "bill", "insurance", "lic",
            "bescom", "tneb", "mseb", "uppcl", "mobile", "telecom", "broadband"
        ),
        Category.ENTERTAINMENT to listOf(
            "netflix", "hotstar", "spotify", "prime video", "bookmyshow",
            "pvr", "cinema", "theatre", "gaming", "steam", "playstation",
            "xbox", "club", "pub", "lounge", "movie"
        ),
        Category.HEALTH to listOf(
            "pharmacy", "medical", "hospital", "chemist", "health", "clinic",
            "lab", "apollo", "medplus", "practo", "dentist", "doctor"
        )
    )

    operator fun invoke(merchant: String, rawSmsBody: String, history: List<Expense>): Category {
        // Step 1: Merchant-to-Category Map (MCM) - Exact match from history
        val matchingExpenses = history.filter { it.merchant.equals(merchant, ignoreCase = true) }
        if (matchingExpenses.isNotEmpty()) {
            val mostFrequentCategory = matchingExpenses
                .groupBy { it.category }
                .maxByOrNull { it.value.size }
                ?.key
            if (mostFrequentCategory != null) {
                return mostFrequentCategory
            }
        }

        // Step 2: Keyword Heuristics
        val combinedText = "$merchant $rawSmsBody".lowercase(Locale.getDefault())
        for ((category, keywords) in categoryKeywords) {
            if (keywords.any { combinedText.contains(it) }) {
                return category
            }
        }

        // Step 3: Dynamic Naive Bayes Classifier
        if (history.isNotEmpty()) {
            val predicted = trainAndPredictNaiveBayes(merchant, rawSmsBody, history)
            if (predicted != null) {
                return predicted
            }
        }

        // Step 4: Default fallback
        return Category.OTHERS
    }

    /**
     * Splits a text string into lowercased alphanumeric tokens longer than 2 characters.
     */
    private fun tokenize(text: String): List<String> {
        return text.lowercase(Locale.getDefault())
            .split(Regex("[^a-zA-Z0-9]+"))
            .map { it.trim() }
            .filter { it.length > 2 }
    }

    /**
     * Trains a Naive Bayes classifier on-the-fly using the confirmed expenses list,
     * then classifies the input merchant and raw SMS body tokens.
     */
    private fun trainAndPredictNaiveBayes(merchant: String, rawSmsBody: String, history: List<Expense>): Category? {
        val totalExpenses = history.size
        val categories = Category.values()
        val numCategories = categories.size

        // Tokenize historical data
        // For historical expenses, we build training texts from merchant name and optional notes
        val trainingData = history.map { expense ->
            val trainingText = "${expense.merchant} ${expense.notes ?: ""}"
            expense.category to tokenize(trainingText)
        }

        // Compute unique vocabulary size across all training texts
        val vocabulary = mutableSetOf<String>()
        trainingData.forEach { (_, tokens) -> vocabulary.addAll(tokens) }
        val vocabularySize = vocabulary.size

        if (vocabularySize == 0) return null

        // Count training metrics per category
        val categoryExpensesCount = mutableMapOf<Category, Int>()
        val categoryTotalTokens = mutableMapOf<Category, Int>()
        val categoryWordCounts = mutableMapOf<Category, MutableMap<String, Int>>()

        // Initialize maps
        categories.forEach { cat ->
            categoryExpensesCount[cat] = 0
            categoryTotalTokens[cat] = 0
            categoryWordCounts[cat] = mutableMapOf()
        }

        trainingData.forEach { (cat, tokens) ->
            categoryExpensesCount[cat] = (categoryExpensesCount[cat] ?: 0) + 1
            categoryTotalTokens[cat] = (categoryTotalTokens[cat] ?: 0) + tokens.size
            val wordMap = categoryWordCounts[cat] ?: mutableMapOf()
            tokens.forEach { token ->
                wordMap[token] = (wordMap[token] ?: 0) + 1
            }
        }

        // Tokenize input to classify
        val inputTokens = tokenize("$merchant $rawSmsBody")
        if (inputTokens.isEmpty()) return null

        var bestCategory: Category? = null
        var maxScore = Double.NEGATIVE_INFINITY

        categories.forEach { category ->
            val categoryCount = categoryExpensesCount[category] ?: 0
            
            // Calculate prior probability P(Category) with Laplace smoothing
            val prior = Math.log((categoryCount + 1.0) / (totalExpenses + numCategories))
            
            var likelihoodSum = 0.0
            val wordMap = categoryWordCounts[category] ?: emptyMap<String, Int>()
            val totalTokensInCat = categoryTotalTokens[category] ?: 0

            inputTokens.forEach { token ->
                val count = wordMap[token] ?: 0
                // P(token | Category) with Laplace smoothing
                val tokenProb = (count + 1.0) / (totalTokensInCat + vocabularySize)
                likelihoodSum += Math.log(tokenProb)
            }

            val score = prior + likelihoodSum
            if (score > maxScore) {
                maxScore = score
                bestCategory = category
            }
        }

        return bestCategory
    }
}
