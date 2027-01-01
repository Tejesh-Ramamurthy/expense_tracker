package dev.personal.expensetracker.data

import android.content.Context
import dev.personal.expensetracker.sms.SkipReason
import dev.personal.expensetracker.sms.SmsReader
import dev.personal.expensetracker.sms.SmsResult
import dev.personal.expensetracker.sms.mentionsMoney
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration

/** A message that mentions money but was not saved. Read from the inbox when asked for, never stored. */
data class SkippedMessage(val sender: String, val body: String, val receivedAt: Long, val reason: SkipReason) {
    /** The reader found no clear reason to skip it, so it may be a payment it missed. */
    val needsLook get() = reason == SkipReason.NOT_UNDERSTOOD || reason == SkipReason.NOT_A_TRANSACTION
}

class SkippedMessages(private val context: Context) {
    /** Newest first. Needs READ_SMS. */
    suspend fun find(): List<SkippedMessage> = withContext(Dispatchers.IO) {
        buildList {
            context.forEachInboxSms(since = System.currentTimeMillis() - HOW_FAR_BACK) { sms ->
                val reason = (SmsReader.read(sms.toSmsMessage()) as? SmsResult.Skipped)?.reason
                if (reason != null && reason != SkipReason.PHONE_NUMBER_SENDER && mentionsMoney(sms.body)) {
                    add(SkippedMessage(sms.sender, sms.body, sms.receivedAt, reason))
                }
            }
        }.sortedByDescending { it.receivedAt }
    }

    companion object {
        const val DAYS = 60L
        private val HOW_FAR_BACK = Duration.ofDays(DAYS).toMillis()
    }
}
