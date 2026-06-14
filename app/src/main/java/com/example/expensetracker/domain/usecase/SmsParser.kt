package com.example.expensetracker.domain.usecase

import java.util.regex.Pattern

/**
 * Result data class returned by the SmsParser.
 */
data class ParsedSms(
    val amount: Double,
    val merchant: String,
    val accountInfo: String,
    val confidence: Double
)

/**
 * Core business use case to parse transaction details from SMS strings.
 * It uses a multi-tier logic:
 * 1. Filter out credits (deposits) to only track outflows.
 * 2. Strict amount extraction.
 * 3. Merchant extraction via regex.
 * 4. Payment account/Bank suffix detection.
 * 5. Confidence scoring.
 */
class SmsParser {

    private val amountPatterns = listOf(
        Pattern.compile("(?i)(?:rs\\.?|inr)\\s*([\\d,]+\\.\\d{2})"),
        Pattern.compile("(?i)(?:rs\\.?|inr)\\s*([\\d,]+)")
    )

    private val debitKeywords = listOf(
        "debited", "spent", "sent", "withdrawn", "charged", "transferred", "paid", "txn", "purchase",
        "debit", "transaction", "used", "payment"
    )

    private val creditKeywords = listOf(
        "credited", "refunded", "added", "received", "deposited"
    )

    // Patterns for matching merchant names: "at [Merchant] on/Ref/.", "to [Merchant] Ref/.", "info: [Merchant] ."
    // Allows matching if the merchant name is at the end of the text ($)
    private val merchantPatterns = listOf(
        Pattern.compile("(?i)at\\s+([A-Za-z0-9\\s]{3,30}?)(?:\\s+on|\\s+Ref|\\s+date|\\.|$)"),
        Pattern.compile("(?i)to\\s+([A-Za-z0-9\\s]{3,30}?)(?:\\s+Ref|\\s+from|\\s+date|\\.|$)"),
        Pattern.compile("(?i)info[:\\s]+([A-Za-z0-9\\s]{3,30}?)(?:\\s+on|\\s+Ref|\\.|$)")
    )

    // Patterns for matching Bank/Card information
    private val bankPatterns = listOf(
        Pattern.compile("(?i)(HDFC|SBI|ICICI|AXIS|KOTAK|PAYTM|UPI|CARD)\\s*(?:Bank)?\\s*(?:A/c|Card)?\\s*(?:no\\.)?\\s*x*(\\d{2,4})"),
        Pattern.compile("(?i)(HDFC|SBI|ICICI|AXIS|KOTAK|PAYTM|UPI|CARD)")
    )

    /**
     * Parses the given SMS body.
     * @return ParsedSms if it is a valid debit transaction alert, or null otherwise.
     */
    fun parse(smsBody: String): ParsedSms? {
        val lowerBody = smsBody.lowercase()

        // 1. Privacy filter: exclude credits/deposits to focus only on tracking outflows.
        val hasDebit = debitKeywords.any { lowerBody.contains(it) }
        val hasCredit = creditKeywords.any { lowerBody.contains(it) }
        if (hasCredit && !hasDebit) return null
        if (!hasDebit) return null

        // 2. Extract transaction amount.
        var amount: Double? = null
        for (pattern in amountPatterns) {
            val matcher = pattern.matcher(smsBody)
            if (matcher.find()) {
                val rawAmountStr = matcher.group(1)?.replace(",", "")
                amount = rawAmountStr?.toDoubleOrNull()
                if (amount != null) break
            }
        }
        if (amount == null || amount <= 0.0) return null

        // 3. Extract Merchant/Payee name.
        var merchant = "Unknown Merchant"
        var foundMerchant = false
        for (pattern in merchantPatterns) {
            val matcher = pattern.matcher(smsBody)
            if (matcher.find()) {
                merchant = matcher.group(1)?.trim() ?: "Unknown Merchant"
                foundMerchant = true
                break
            }
        }

        // 4. Extract Account / Card / Bank information.
        var accountInfo = "UPI/Card"
        for (pattern in bankPatterns) {
            val matcher = pattern.matcher(smsBody)
            if (matcher.find()) {
                val bankName = matcher.group(1)?.uppercase() ?: ""
                val suffix = if (matcher.groupCount() >= 2) matcher.group(2) else ""
                accountInfo = if (suffix.isNullOrBlank()) bankName else "$bankName xx$suffix"
                break
            }
        }

        // 5. Compute the confidence score of this parse.
        // High confidence (1.0) means we cleanly parsed the amount and identified the merchant.
        // Medium confidence (0.7) means we found the amount but have to infer the merchant.
        val confidence = if (foundMerchant) 1.0 else 0.7

        return ParsedSms(
            amount = amount,
            merchant = merchant,
            accountInfo = accountInfo,
            confidence = confidence
        )
    }
}
