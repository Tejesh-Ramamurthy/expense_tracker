package dev.personal.expensetracker.data

import android.content.Context
import android.provider.Telephony.Sms
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Duration

/**
 * Reads the phone's SMS inbox. The first run reads everything; later runs only catch up on recent
 * messages. After an app update it reads everything again, so reader fixes reach old messages.
 */
class InboxImporter(private val context: Context, private val store: TransactionStore) {
    private val progress by lazy { context.getSharedPreferences("import", Context.MODE_PRIVATE) }
    private val oneAtATime = Mutex()

    /** Needs READ_SMS. */
    suspend fun import() = withContext(Dispatchers.IO) {
        oneAtATime.withLock {
            val appUpdatedAt = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            val readBefore = progress.contains(READ_UP_TO) && progress.getLong(APP_UPDATED_AT, -1) == appUpdatedAt
            val readUpTo = if (readBefore) progress.getLong(READ_UP_TO, 0) else 0
            val newest = readSince((readUpTo - OVERLAP).coerceAtLeast(0))
            progress.edit {
                putLong(READ_UP_TO, maxOf(readUpTo, newest).coerceAtMost(System.currentTimeMillis()))
                putLong(APP_UPDATED_AT, appUpdatedAt)
            }
        }
    }

    /** Returns the arrival time of the newest message read. */
    private suspend fun readSince(since: Long): Long {
        var newest = 0L
        val batch = mutableListOf<IncomingSms>()
        context.contentResolver.query(
            Sms.Inbox.CONTENT_URI,
            arrayOf(Sms.ADDRESS, Sms.BODY, Sms.DATE),
            "${Sms.DATE} >= ?",
            arrayOf(since.toString()),
            "${Sms.DATE} ASC",
        )?.use { rows ->
            while (rows.moveToNext()) {
                val receivedAt = rows.getLong(2)
                newest = maxOf(newest, receivedAt)
                batch += IncomingSms(rows.getString(0) ?: continue, rows.getString(1) ?: continue, receivedAt)
                if (batch.size == BATCH) {
                    store.save(batch)
                    batch.clear()
                }
            }
        }
        store.save(batch)
        return newest
    }

    private companion object {
        const val READ_UP_TO = "readUpTo"
        const val APP_UPDATED_AT = "appUpdatedAt"
        const val BATCH = 500
        val OVERLAP: Long = Duration.ofDays(1).toMillis()
    }
}
