package com.example.expensetracker.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for the SmsParser engine.
 * Validates that debit alerts are successfully captured while credits, OTPs,
 * and non-transaction messages are ignored.
 */
class SmsParserTest {

    private val smsParser = SmsParser()

    @Test
    fun parse_validSbiDebitCardSms_parsesSuccessfully() {
        val sms = "Transaction alert: INR 350.00 spent on SBI Card xx4567 at SWIGGY."
        val result = smsParser.parse(sms)

        assertNotNull(result)
        assertEquals(350.0, result!!.amount, 0.0)
        assertEquals("SWIGGY", result.merchant)
        assertEquals("SBI xx4567", result.accountInfo)
        assertEquals(1.0, result.confidence, 0.0)
    }

    @Test
    fun parse_validHdfcSms_parsesSuccessfully() {
        val sms = "Dear Customer, Rs 1,500.00 debited from HDFC Bank Card xx12 at STAR BAZAR."
        val result = smsParser.parse(sms)

        assertNotNull(result)
        assertEquals(1500.0, result!!.amount, 0.0)
        assertEquals("STAR BAZAR", result.merchant)
        assertEquals("HDFC xx12", result.accountInfo)
        assertEquals(1.0, result.confidence, 0.0)
    }

    @Test
    fun parse_creditSms_returnsNull() {
        val sms = "Dear Customer, your A/c xx9876 has been credited with Rs 5,000.00 on 10-Jun-26. Salary."
        val result = smsParser.parse(sms)

        // Credit alerts must be skipped for user privacy (Zero-Cloud policy, tracking outflows only)
        assertNull(result)
    }

    @Test
    fun parse_nonTransactionSms_returnsNull() {
        val sms = "OTP for your transaction is 482910. Do not share this OTP."
        val result = smsParser.parse(sms)

        // OTPs must be completely ignored (No foreground readings)
        assertNull(result)
    }

    @Test
    fun parse_heuristicSms_returnsMediumConfidence() {
        val sms = "Rs 120.00 debited from card. Transaction fee."
        val result = smsParser.parse(sms)

        assertNotNull(result)
        assertEquals(120.0, result!!.amount, 0.0)
        assertEquals("Unknown Merchant", result.merchant) // No merchant extracted
        assertEquals("CARD", result.accountInfo)
        assertEquals(0.7, result.confidence, 0.0) // Confidences drops because merchant was inferred/fallback
    }

    @Test
    fun parse_merchantAtEndWithoutPunctuation_parsesSuccessfully() {
        val sms = "Transaction alert: INR 350.00 spent on SBI Card xx4567 at SWIGGY"
        val result = smsParser.parse(sms)

        assertNotNull(result)
        assertEquals(350.0, result!!.amount, 0.0)
        assertEquals("SWIGGY", result.merchant)
        assertEquals("SBI xx4567", result.accountInfo)
    }

    @Test
    fun parse_newKeywordsUsedAndTransaction_parsesSuccessfully() {
        val sms = "Your HDFC Bank Card xx12 was used for Rs 500.00 at AMAZON"
        val result = smsParser.parse(sms)

        assertNotNull(result)
        assertEquals(500.0, result!!.amount, 0.0)
        assertEquals("AMAZON", result.merchant)
        assertEquals("HDFC xx12", result.accountInfo)
    }
}
