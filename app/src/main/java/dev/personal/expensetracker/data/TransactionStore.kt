package dev.personal.expensetracker.data

import androidx.room.withTransaction
import dev.personal.expensetracker.Account
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.sms.PaymentType
import dev.personal.expensetracker.sms.REPEAT_WINDOW
import dev.personal.expensetracker.sms.SmsReader
import dev.personal.expensetracker.sms.SmsResult
import dev.personal.expensetracker.sms.SourceReader
import dev.personal.expensetracker.sms.fingerprint
import kotlinx.coroutines.flow.Flow
import java.time.Duration

/** Saves transactions. Safe to call with the same message any number of times. */
class TransactionStore(private val database: ExpenseDatabase) {
    internal val dao = database.transactions()

    val all: Flow<List<StoredTransaction>> = dao.all()

    suspend fun save(messages: List<IncomingSms>) = database.withTransaction {
        messages.forEach { saveOne(it) }
    }

    /** Corrects one payment's account. Null goes back to what the SMS says. */
    suspend fun fixAccount(id: Long, account: Account?) =
        dao.fixAccount(id, account?.let { it.bank.orEmpty() }, account?.let { it.digits.orEmpty() })

    /** Corrects one payment's type. Null goes back to what the SMS says. */
    suspend fun fixType(id: Long, type: PaymentType?) = dao.fixType(id, type)

    private suspend fun saveOne(incoming: IncomingSms) {
        val sms = incoming.toSmsMessage()
        val fingerprint = sms.fingerprint()
        val existing = dao.findMessage(
            fingerprint,
            from = incoming.receivedAt - REPEAT_WINDOW.toMillis(),
            to = incoming.receivedAt + REPEAT_WINDOW.toMillis(),
        )
        // Nothing saved is ever deleted, even if an improved reader would now skip its message.
        val read = (SmsReader.read(sms) as? SmsResult.Found)?.transaction ?: return
        val source = SourceReader.read(sms, read.direction)
        val samePayment = read.reference?.let { samePayment(it, read.amountPaise, read.direction, incoming.receivedAt) }
        when {
            existing != null -> dao.update(
                existing.copy(
                    amountPaise = read.amountPaise,
                    direction = read.direction,
                    merchant = read.merchant,
                    epochDay = read.date.toEpochDay(),
                    reference = read.reference,
                    isCardBill = read.isCardBill,
                    // Another message about this payment may have filled in what this one leaves out.
                    bank = source.bank ?: existing.bank,
                    accountDigits = source.accountDigits ?: existing.accountDigits,
                    paymentType = source.type ?: existing.paymentType,
                ),
            )
            samePayment != null -> dao.update(
                samePayment.copy(
                    bank = samePayment.bank ?: source.bank,
                    accountDigits = samePayment.accountDigits ?: source.accountDigits,
                    paymentType = samePayment.paymentType ?: source.type,
                ),
            )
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
                    bank = source.bank,
                    accountDigits = source.accountDigits,
                    paymentType = source.type,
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
