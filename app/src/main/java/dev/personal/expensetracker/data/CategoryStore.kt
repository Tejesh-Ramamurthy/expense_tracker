package dev.personal.expensetracker.data

import androidx.room.withTransaction
import dev.personal.expensetracker.sms.Categories
import dev.personal.expensetracker.sms.merchantKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** A transaction together with its category. */
data class Payment(
    val transaction: StoredTransaction,
    val category: String?,
    val icon: CategoryIcon = CategoryIcon.of(category),
) {
    /** Transfers, card bills included, are neither spending nor income. */
    val isCounted get() = category != Categories.TRANSFERS
}

class CategoryStore(private val database: ExpenseDatabase) {
    private val dao = database.categories()

    private val custom: Flow<List<Category>> = dao.custom().map { rows -> rows.map { Category(it.name, it.icon ?: CategoryIcon.LABEL) } }

    val all: Flow<List<Category>> = custom.map { added -> Categories.BUILT_IN.map { Category(it) } + added }
    val names: Flow<List<String>> = all.map { categories -> categories.map { it.name } }

    /** Newest first. Categories are worked out here, so one choice reaches every payment to that merchant. */
    val payments: Flow<List<Payment>> = combine(database.transactions().all(), dao.choices(), custom) { all, choices, custom ->
        val chosen = choices.associate { it.merchantKey to it.category }
        val icons = custom.associate { it.name to it.icon }
        all.map {
            val category = categoryOf(it, chosen)
            Payment(it, category, icons[category] ?: CategoryIcon.of(category))
        }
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

    /**
     * Returns the name to use: an existing category if it matches, or null if [name] is blank.
     * Picking an [icon] for a category of the user's that exists changes its icon.
     */
    suspend fun add(name: String, icon: CategoryIcon? = null): String? = database.withTransaction {
        val wanted = name.trim().replace(Regex("\\s+"), " ")
        if (wanted.isEmpty()) return@withTransaction null
        names.first().firstOrNull { it.equals(wanted, ignoreCase = true) }?.also { if (icon != null) dao.setIcon(it, icon) }
            ?: wanted.also { dao.add(CustomCategory(name = it, icon = icon)) }
    }
}
