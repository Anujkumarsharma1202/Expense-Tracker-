package com.example.expensetracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.expensetracker.domain.model.PendingTransaction
import java.time.Instant

/**
 * Room database Entity for unconfirmed SMS detections.
 */
@Entity(tableName = "pending_transactions")
data class PendingTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val merchant: String,
    val date: Instant,
    val accountInfo: String?,
    val rawSmsBody: String
) {
    fun toDomain(): PendingTransaction {
        return PendingTransaction(
            id = id,
            amount = amount,
            merchant = merchant,
            date = date,
            accountInfo = accountInfo,
            rawSmsBody = rawSmsBody
        )
    }

    companion object {
        fun fromDomain(transaction: PendingTransaction): PendingTransactionEntity {
            return PendingTransactionEntity(
                id = transaction.id,
                amount = transaction.amount,
                merchant = transaction.merchant,
                date = transaction.date,
                accountInfo = transaction.accountInfo,
                rawSmsBody = transaction.rawSmsBody
            )
        }
    }
}
