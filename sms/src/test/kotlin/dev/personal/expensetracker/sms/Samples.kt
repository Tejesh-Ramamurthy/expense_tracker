package dev.personal.expensetracker.sms

import java.time.LocalDateTime

// Every message in these tests is made up. Never paste a real one without removing
// names, account numbers, phone numbers, UPI IDs and reference numbers.

val RECEIVED: LocalDateTime = LocalDateTime.of(2026, 12, 5, 14, 21)

fun sms(body: String, sender: String = "VM-MYBANK-S", at: LocalDateTime = RECEIVED) =
    SmsMessage(sender, body, at)

fun found(body: String, sender: String = "VM-MYBANK-S"): Transaction =
    when (val result = SmsReader.read(sms(body, sender))) {
        is SmsResult.Found -> result.transaction
        is SmsResult.Skipped -> throw AssertionError("Skipped as ${result.reason}: $body")
    }

fun skipped(body: String, sender: String = "VM-MYBANK-S"): SkipReason =
    when (val result = SmsReader.read(sms(body, sender))) {
        is SmsResult.Found -> throw AssertionError("Read as ${result.transaction}: $body")
        is SmsResult.Skipped -> result.reason
    }
