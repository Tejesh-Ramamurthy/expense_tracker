package dev.personal.expensetracker.data

import androidx.room.withTransaction
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.sms.REPEAT_WINDOW
import dev.personal.expensetracker.sms.SmsMessage
import dev.personal.expensetracker.sms.SmsReader
import dev.personal.expensetracker.sms.SmsResult
import dev.personal.expensetracker.sms.fingerprint
import kotlinx.coroutines.flow.Flow
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** An SMS as the phone hands it over, with the arrival time in milliseconds. */
data class IncomingSms(val sender: String, val body: String, val receivedAt: Long)

/** Saves transactions. Safe to call with the same message any number of times. */
class TransactionStore(private val database: ExpenseDatabase) {
    internal val dao = database.transactions()

    val all: Flow<List<StoredTransaction>> = dao.all()

    suspend fun save(messages: List<IncomingSms>) = database.withTransaction {
        messages.forEach { saveOne(it) }
    }

    private suspend fun saveOne(incoming: IncomingSms) {
        val arrived = Instant.ofEpochMilli(incoming.receivedAt).atZone(ZoneId.systemDefault()).toLocalDateTime()
        val sms = SmsMessage(incoming.sender, incoming.body, arrived)
        val fingerprint = sms.fingerprint()
        val existing = dao.findMessage(
            fingerprint,
            from = incoming.receivedAt - REPEAT_WINDOW.toMillis(),
            to = incoming.receivedAt + REPEAT_WINDOW.toMillis(),
        )
        val read = (SmsReader.read(sms) as? SmsResult.Found)?.transaction
        when {
            // An improved reader may no longer count a message it once did.
            read == null -> existing?.let { dao.delete(it.id) }
            existing != null -> dao.update(
                existing.copy(
                    amountPaise = read.amountPaise,
                    direction = read.direction,
                    merchant = read.merchant,
                    epochDay = read.date.toEpochDay(),
                    reference = read.reference,
                    isCardBill = read.isCardBill,
                ),
            )
            read.reference?.let { samePayment(it, read.amountPaise, read.direction, incoming.receivedAt) } != null -> Unit
            else -> dao.insert(
                StoredTransaction(
                    amountPaise = read.amountPaise,
                    direction = read.direction,
                    merchant = read.merchant,
                    epochDay = read.date.toEpochDay(),
                    receivedAt = incoming.receivedAt,
                    reference = read.reference,
                    sender = incoming.sender,
                    fingerprint = fingerprint,
                    isCardBill = read.isCardBill,
                ),
            )
        }
    }

    /** The bank and the UPI app can both text about one payment, with the same reference number. */
    private suspend fun samePayment(reference: String, amountPaise: Long, direction: Direction, at: Long) =
        dao.findPayment(reference, amountPaise, direction, at - SAME_PAYMENT_WINDOW, at + SAME_PAYMENT_WINDOW)

    private companion object {
        val SAME_PAYMENT_WINDOW: Long = Duration.ofDays(3).toMillis()
    }
}
