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
import dev.personal.expensetracker.sms.Direction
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
)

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

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [StoredTransaction::class], version = 2, autoMigrations = [AutoMigration(from = 1, to = 2)])
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun transactions(): TransactionDao
}
