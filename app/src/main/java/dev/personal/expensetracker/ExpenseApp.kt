package dev.personal.expensetracker

import android.app.Application
import androidx.room.Room
import dev.personal.expensetracker.data.ExpenseDatabase
import dev.personal.expensetracker.data.InboxImporter
import dev.personal.expensetracker.data.TransactionStore

/** Holds the one copy of the database that the app and the SMS listener share. */
class ExpenseApp : Application() {
    val store by lazy {
        TransactionStore(Room.databaseBuilder(this, ExpenseDatabase::class.java, "expenses.db").build())
    }
    val importer by lazy { InboxImporter(this, store) }
}
