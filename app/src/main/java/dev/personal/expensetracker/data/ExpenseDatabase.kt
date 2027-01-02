package dev.personal.expensetracker.data

import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import dev.personal.expensetracker.sms.Direction
import dev.personal.expensetracker.sms.PaymentType
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "transactions",
    indices = [Index("fingerprint"), Index("reference"), Index("epochDay")],
)
data class StoredTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountPaise: Long,
    val direction: Direction,
    val merchant: String?,
    /** The payment date, as days since 1 Jan 1970. */
    val epochDay: Long,
    /** When the SMS arrived, in milliseconds. */
    val receivedAt: Long,
    val reference: String?,
    val sender: String,
    /** Identifies the SMS. The SMS text itself is not copied here. */
    val fingerprint: String,
    /** Paying off a credit card: listed, but left out of the total. */
    @ColumnInfo(defaultValue = "0") val isCardBill: Boolean = false,
    /** Set only when the message names no merchant. Otherwise the choice is a [MerchantChoice]. */
    val category: String? = null,
    /** What the SMS says about the account used. Null when it doesn't say. */
    val bank: String? = null,
    val accountDigits: String? = null,
    val paymentType: PaymentType? = null,
    /**
     * Corrections made by hand. They win over what the SMS says, and reading it again never touches them.
     * An empty bank or account means it was corrected to unknown.
     */
    val bankFix: String? = null,
    val accountDigitsFix: String? = null,
    val paymentTypeFix: PaymentType? = null,
) {
    val knownBank: String? get() = (bankFix ?: bank)?.ifEmpty { null }
    val knownDigits: String? get() = (accountDigitsFix ?: accountDigits)?.ifEmpty { null }
    val knownType: PaymentType? get() = paymentTypeFix ?: paymentType
}

/** The category picked for a merchant. Covers its past and future payments alike. */
@Entity(tableName = "merchant_choices")
data class MerchantChoice(@PrimaryKey val merchantKey: String, val category: String)

/** A category the user added. */
@Entity(tableName = "custom_categories", indices = [Index("name", unique = true)])
data class CustomCategory(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val icon: CategoryIcon? = null)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, receivedAt DESC, id DESC")
    fun all(): Flow<List<StoredTransaction>>

    @Query("SELECT * FROM transactions WHERE fingerprint = :fingerprint AND receivedAt BETWEEN :from AND :to LIMIT 1")
    suspend fun findMessage(fingerprint: String, from: Long, to: Long): StoredTransaction?

    @Query(
        "SELECT * FROM transactions WHERE reference = :reference AND amountPaise = :amountPaise " +
            "AND direction = :direction AND receivedAt BETWEEN :from AND :to LIMIT 1",
    )
    suspend fun findPayment(reference: String, amountPaise: Long, direction: Direction, from: Long, to: Long): StoredTransaction?

    @Insert
    suspend fun insert(transaction: StoredTransaction)

    @Update
    suspend fun update(transaction: StoredTransaction)

    @Query("UPDATE transactions SET bankFix = :bank, accountDigitsFix = :digits WHERE id = :id")
    suspend fun fixAccount(id: Long, bank: String?, digits: String?)

    @Query("UPDATE transactions SET paymentTypeFix = :type WHERE id = :id")
    suspend fun fixType(id: Long, type: PaymentType?)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun find(id: Long): StoredTransaction?
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM merchant_choices")
    fun choices(): Flow<List<MerchantChoice>>

    @Upsert
    suspend fun choose(choice: MerchantChoice)

    @Query("SELECT * FROM custom_categories ORDER BY id")
    fun custom(): Flow<List<CustomCategory>>

    @Query("UPDATE custom_categories SET icon = :icon WHERE name = :name")
    suspend fun setIcon(name: String, icon: CategoryIcon)

    @Insert
    suspend fun add(category: CustomCategory)
}

@Database(
    entities = [StoredTransaction::class, MerchantChoice::class, CustomCategory::class],
    version = 5,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun transactions(): TransactionDao
    abstract fun categories(): CategoryDao
}
