package dev.personal.expensetracker

import android.app.Application
import androidx.room.Room
import dev.personal.expensetracker.data.CategoryStore
import dev.personal.expensetracker.data.ExpenseDatabase
import dev.personal.expensetracker.data.InboxImporter
import dev.personal.expensetracker.data.SkippedMessages
import dev.personal.expensetracker.data.TransactionStore

/** Holds the one copy of the database that the app and the SMS listener share. */
class ExpenseApp : Application() {
    private val database by lazy { Room.databaseBuilder(this, ExpenseDatabase::class.java, "expenses.db").build() }
    /** Replaced in tests. */
    var authenticator: Authenticator = PhoneAuthenticator()
    val settings by lazy { Settings(this) }
    val store by lazy { TransactionStore(database) }
    val categories by lazy { CategoryStore(database) }
    val skippedMessages by lazy { SkippedMessages(this) }
    val importer by lazy { InboxImporter(this, store) }
}
