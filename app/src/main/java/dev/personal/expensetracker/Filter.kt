package dev.personal.expensetracker

import dev.personal.expensetracker.data.Payment
import dev.personal.expensetracker.data.StoredTransaction
import dev.personal.expensetracker.sms.PaymentType

/** A bank account or card. Both parts are null when the message didn't say. */
data class Account(val bank: String?, val digits: String?)

val StoredTransaction.account get() = Account(knownBank, knownDigits)

/** [type] is null for payments whose type is unknown. */
data class TypeFilter(val type: PaymentType?)

/** Null means everything. */
data class Filter(val account: Account? = null, val type: TypeFilter? = null) {
    val isOn get() = account != null || type != null

    fun matches(payment: Payment): Boolean =
        (account == null || account == payment.transaction.account) &&
            (type == null || type.type == payment.transaction.knownType)
}

/** Every account seen, the most used first and the unknown one last. */
fun accountsIn(payments: List<Payment>): List<Account> =
    payments.groupingBy { it.transaction.account }.eachCount().entries
        .sortedWith(compareBy({ it.key == Account(null, null) }, { -it.value }))
        .map { it.key }
