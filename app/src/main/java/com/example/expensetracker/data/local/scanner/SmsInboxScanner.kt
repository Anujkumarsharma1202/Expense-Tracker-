package com.example.expensetracker.data.local.scanner

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import com.example.expensetracker.domain.model.PendingTransaction
import com.example.expensetracker.domain.repository.ExpenseRepository
import com.example.expensetracker.domain.repository.PendingTransactionRepository
import com.example.expensetracker.domain.usecase.SmsParser
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Foreground service to query the SMS ContentProvider and pull historical transaction data.
 * Built with robust deduplication logic to prevent double logs of transactions.
 */
class SmsInboxScanner @Inject constructor(
    private val expenseRepository: ExpenseRepository,
    private val pendingTransactionRepository: PendingTransactionRepository
) {
    private val smsParser = SmsParser()

    /**
     * Scans the user's SMS inbox.
     * @param daysLimit Only scans messages from the last N days.
     * @return Number of new transactions imported.
     */
    suspend fun scanInbox(context: Context, daysLimit: Int = 7): Int {
        val resolver = context.contentResolver
        val uri = Uri.parse("content://sms/inbox")

        // 1. Gather all existing records to execute deduplication.
        // We call .first() to read the current snapshot of the database cold flows.
        val existingExpenses = expenseRepository.getAllExpenses().first()
        val existingPending = pendingTransactionRepository.getAllPendingTransactions().first()

        // Create a set of signatures to represent already saved transactions.
        val existingSignatures = mutableSetOf<String>()

        fun getSignature(amount: Double, merchant: String, date: Instant): String {
            // Round the timestamp to the nearest minute.
            // SMS timestamps can differ slightly from bank transaction times depending on delivery speeds.
            val roundedEpochMinutes = date.toEpochMilli() / 60000
            return "${amount}_${merchant.lowercase().trim()}_$roundedEpochMinutes"
        }

        existingExpenses.forEach {
            existingSignatures.add(getSignature(it.amount, it.merchant, it.date))
        }
        existingPending.forEach {
            existingSignatures.add(getSignature(it.amount, it.merchant, it.date))
        }

        // 2. Query only messages newer than our day threshold.
        val cutoffTime = Instant.now().minus(daysLimit.toLong(), ChronoUnit.DAYS).toEpochMilli()

        val projection = arrayOf(
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )

        val selection = "${Telephony.Sms.DATE} > ?"
        val selectionArgs = arrayOf(cutoffTime.toString())
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        var importedCount = 0

        resolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
            val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

            while (cursor.moveToNext()) {
                val body = cursor.getString(bodyIdx) ?: ""
                val dateMs = cursor.getLong(dateIdx)
                val date = Instant.ofEpochMilli(dateMs)

                // 3. Parse the message body
                val parsed = smsParser.parse(body)
                if (parsed != null) {
                    val signature = getSignature(parsed.amount, parsed.merchant, date)
                    
                    // 4. If this signature does not exist, insert it as a pending transaction
                    if (!existingSignatures.contains(signature)) {
                        val pending = PendingTransaction(
                            amount = parsed.amount,
                            merchant = parsed.merchant,
                            date = date,
                            accountInfo = parsed.accountInfo,
                            rawSmsBody = body
                        )
                        pendingTransactionRepository.insertPendingTransaction(pending)
                        existingSignatures.add(signature)
                        importedCount++
                    }
                }
            }
        }
        return importedCount
    }
}
