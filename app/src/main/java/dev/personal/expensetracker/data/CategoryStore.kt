package dev.personal.expensetracker.data

import androidx.room.withTransaction
import dev.personal.expensetracker.sms.Categories
import dev.personal.expensetracker.sms.merchantKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** A transaction together with its category. */
data class Payment(val transaction: StoredTransaction, val category: String?) {
    /** Transfers, card bills included, are neither spending nor income. */
    val isCounted get() = category != Categories.TRANSFERS
}

class CategoryStore(private val database: ExpenseDatabase) {
    private val dao = database.categories()

    val names: Flow<List<String>> = dao.customNames().map { Categories.BUILT_IN + it }

    /** Newest first. Categories are worked out here, so one choice reaches every payment to that merchant. */
    val payments: Flow<List<Payment>> = combine(database.transactions().all(), dao.choices()) { all, choices ->
        val chosen = choices.associate { it.merchantKey to it.category }
        all.map { Payment(it, categoryOf(it, chosen)) }
    }

    private fun categoryOf(transaction: StoredTransaction, chosen: Map<String, String>): String? {
        val merchant = transaction.merchant
        return transaction.category
            ?: merchant?.let(::merchantKey)?.let(chosen::get)
            ?: if (transaction.isCardBill) Categories.TRANSFERS else merchant?.let(Categories::guess)
    }

    suspend fun choose(transactionId: Long, category: String) = database.withTransaction {
        val transaction = database.transactions().find(transactionId) ?: return@withTransaction
        val merchant = transaction.merchant?.let(::merchantKey)
        if (merchant != null) dao.choose(MerchantChoice(merchant, category))
        database.transactions().update(transaction.copy(category = if (merchant == null) category else null))
    }

    /** Returns the name to use: an existing category if it matches, or null if [name] is blank. */
    suspend fun add(name: String): String? = database.withTransaction {
        val wanted = name.trim().replace(Regex("\\s+"), " ")
        if (wanted.isEmpty()) return@withTransaction null
        names.first().firstOrNull { it.equals(wanted, ignoreCase = true) }
            ?: wanted.also { dao.add(CustomCategory(name = it)) }
    }
}
