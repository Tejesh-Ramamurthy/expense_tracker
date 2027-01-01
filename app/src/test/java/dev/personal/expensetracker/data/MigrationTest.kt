package dev.personal.expensetracker.data

import android.database.sqlite.SQLiteDatabase
import dev.personal.expensetracker.ExpenseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** Updating the app must keep what is already on the phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MigrationTest {
    @Test
    fun `data from the step 3 app survives the update`() {
        val app = RuntimeEnvironment.getApplication() as ExpenseApp
        val schema = JSONObject(File("schemas/${ExpenseDatabase::class.java.name}/1.json").readText()).getJSONObject("database")
        val file = app.getDatabasePath("expenses.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            val table = schema.getJSONArray("entities").getJSONObject(0)
            fun sql(json: JSONObject) = json.getString("createSql").replace("\${TABLE_NAME}", "transactions")
            old.execSQL(sql(table))
            table.getJSONArray("indices").let { list -> repeat(list.length()) { old.execSQL(sql(list.getJSONObject(it))) } }
            schema.getJSONArray("setupQueries").let { list -> repeat(list.length()) { old.execSQL(list.getString(it)) } }
            old.execSQL("INSERT INTO transactions VALUES (7, 25000, 'OUT', 'CAFE', 20792, 1000, '600000000001', 'VM-MYBANK-S', 'abc')")
            old.version = 1
        }

        val kept = runBlocking { app.store.all.first() }.single()
        assertEquals(listOf<Any?>(7L, 250_00L, "CAFE", false), listOf(kept.id, kept.amountPaise, kept.merchant, kept.isCardBill))
    }
}
