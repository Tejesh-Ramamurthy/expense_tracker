package dev.personal.expensetracker.sms

import java.time.LocalDate
import java.time.LocalDateTime

data class SmsMessage(
    val sender: String,
    val body: String,
    val receivedAt: LocalDateTime,
)

enum class Direction { OUT, IN }

data class Transaction(
    /** In paise, so totals never pick up rounding errors. */
    val amountPaise: Long,
    val direction: Direction,
    /** Null when the message doesn't say who was paid or who paid. */
    val merchant: String?,
    val date: LocalDate,
    /** The bank's reference number. Two messages about one payment share it. */
    val reference: String?,
    /** Paying off a credit card. Its purchases were already counted one by one. */
    val isCardBill: Boolean = false,
)

enum class SkipReason {
    PHONE_NUMBER_SENDER,
    OTP,
    PAYMENT_REQUEST,
    DUE_REMINDER,
    FAILED,
    OFFER,
    BILL_RECEIPT,
    NOT_A_TRANSACTION,

    /** Money seems to have moved, but the amount couldn't be read safely. */
    NOT_UNDERSTOOD,
}

sealed interface SmsResult {
    data class Found(val transaction: Transaction) : SmsResult
    data class Skipped(val reason: SkipReason) : SmsResult
}
