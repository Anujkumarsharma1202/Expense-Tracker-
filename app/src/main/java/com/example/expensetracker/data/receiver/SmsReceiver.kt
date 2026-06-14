package com.example.expensetracker.data.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.expensetracker.domain.model.PendingTransaction
import com.example.expensetracker.domain.repository.PendingTransactionRepository
import com.example.expensetracker.domain.usecase.SmsParser
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * BroadcastReceiver triggered whenever an SMS is received by the system.
 * Annotated with entry points so it can manually resolve Hilt dependencies
 * (since BroadcastReceivers are instantiated by Android OS and cannot use constructor injection).
 */
class SmsReceiver : BroadcastReceiver() {

    /**
     * Dagger-Hilt Entry Point to expose repository dependencies to this Receiver.
     */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SmsReceiverEntryPoint {
        fun pendingTransactionRepository(): PendingTransactionRepository
    }

    private val smsParser = SmsParser()
    // Define a background coroutine scope linked to the lifecycle of this receipt trigger
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        // 1. Call goAsync() to inform Android OS that we are executing asynchronous work
        // inside this receiver. This keeps our process alive for up to 10 seconds.
        val pendingResult = goAsync()

        scope.launch {
            try {
                // 2. Extract SMS message parts
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                if (messages.isNullOrEmpty()) return@launch

                val fullBody = messages.joinToString(separator = "") { it.displayMessageBody ?: "" }

                // 3. Parse the message body for transactions
                val parsedSms = smsParser.parse(fullBody)

                if (parsedSms != null) {
                    // 4. Resolve the PendingTransactionRepository via Hilt Entry Point
                    val entryPoint = EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        SmsReceiverEntryPoint::class.java
                    )
                    val repository = entryPoint.pendingTransactionRepository()

                    // Extract the SMS message date
                    val smsTimeMs = messages.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
                    val smsDate = Instant.ofEpochMilli(smsTimeMs)

                    // 5. Create and save the unconfirmed transaction
                    val pendingTransaction = PendingTransaction(
                        amount = parsedSms.amount,
                        merchant = parsedSms.merchant,
                        date = smsDate,
                        accountInfo = parsedSms.accountInfo,
                        rawSmsBody = fullBody
                    )
                    repository.insertPendingTransaction(pendingTransaction)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                // 6. Signal back to Android OS that our execution is complete
                pendingResult.finish()
            }
        }
    }
}
