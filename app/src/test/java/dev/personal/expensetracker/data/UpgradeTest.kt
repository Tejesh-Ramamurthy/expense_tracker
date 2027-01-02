package dev.personal.expensetracker.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import dev.personal.expensetracker.ExpenseApp
import dev.personal.expensetracker.Period
import dev.personal.expensetracker.summarize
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
import java.time.LocalDate
import java.time.YearMonth

/** Fills a database the way an older app left it, updates it, and compares every row and value. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpgradeTest {
    private val app = RuntimeEnvironment.getApplication() as ExpenseApp
    private val file = app.getDatabasePath("expenses.db")
    private val december = LocalDate.of(2026, 12, 1).toEpochDay()

    @Test fun `from version 1`() = upgradeKeepsEverything(1)
    @Test fun `from version 2`() = upgradeKeepsEverything(2)
    @Test fun `from version 3`() = upgradeKeepsEverything(3)
    @Test fun `from version 4`() = upgradeKeepsEverything(4)

    private fun upgradeKeepsEverything(version: Int) {
        file.parentFile!!.mkdirs()
        val before = SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            createTables(db, version)
            fill(db, version)
            db.version = version
            contents(db)
        }
        val (spent, received) = runBlocking {
            summarize(app.categories.payments.first(), Period(YearMonth.of(2026, 12))).let { it.spentPaise to it.receivedPaise }
        }
        val after = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            assertEquals(5, db.version)
            contents(db)
        }

        assertEquals(200, before.getValue("transactions").size)
        for ((table, rows) in before) {
            val kept = after.getValue(table)
            assertEquals(table, rows, kept.map { row -> row.filterKeys { it in rows.first() } })
        }
        // Every 10th payment is money in. From version 2 on, every 25th is a card bill, which isn't counted
        // unless a category was picked for it (every 7th, from version 3 on).
        val rows = (1..200).filter { version == 1 || it % 25 != 0 || (version >= 3 && it % 7 == 0) }
        assertEquals(rows.filter { it % 10 != 0 }.sumOf { it * 101L }, spent)
        assertEquals((1..200).filter { it % 10 == 0 && it in rows }.sumOf { it * 101L }, received)
    }

    private fun createTables(db: SQLiteDatabase, version: Int) {
        val schema = JSONObject(File("schemas/${ExpenseDatabase::class.java.name}/$version.json").readText()).getJSONObject("database")
        val tables = schema.getJSONArray("entities")
        repeat(tables.length()) { i ->
            val table = tables.getJSONObject(i)
            fun run(json: JSONObject) = db.execSQL(json.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
            run(table)
            val indices = table.optJSONArray("indices")
            repeat(indices?.length() ?: 0) { run(indices!!.getJSONObject(it)) }
        }
        val setup = schema.getJSONArray("setupQueries")
        repeat(setup.length()) { db.execSQL(setup.getString(it)) }
    }

    private fun fill(db: SQLiteDatabase, version: Int) {
        for (i in 1..200) {
            val direction = if (i % 10 == 0) "IN" else "OUT"
            val merchant = if (i % 7 == 0) "NULL" else "'PLACE $i'"
            val reference = if (i % 3 == 0) "NULL" else "'${600000000000 + i}'"
            val sinceVersion2 = if (version >= 2) ", ${if (i % 25 == 0) 1 else 0}" else ""
            val sinceVersion3 = if (version >= 3) ", ${if (i % 7 == 0) "'Travel'" else "NULL"}" else ""
            val sinceVersion4 = if (version >= 4) ", 'HDFC Bank', '1234', 'UPI', NULL, '9999', 'OTHER'" else ""
            db.execSQL(
                "INSERT INTO transactions VALUES ($i, ${i * 101}, '$direction', $merchant, ${december + i % 31}, ${i * 1000}, " +
                    "$reference, 'VM-MYBANK-S', 'print$i'$sinceVersion2$sinceVersion3$sinceVersion4)",
            )
        }
        if (version >= 3) {
            db.execSQL("INSERT INTO merchant_choices VALUES ('place1', 'Food'), ('place2', 'Pets')")
            db.execSQL("INSERT INTO custom_categories VALUES (1, 'Pets'), (2, 'Gifts')")
        }
    }

    /** Every row of every table, as column name to value. */
    private fun contents(db: SQLiteDatabase): Map<String, List<Map<String, String?>>> =
        listOf("transactions", "merchant_choices", "custom_categories")
            .filter { name -> db.rawQuery("SELECT 1 FROM sqlite_master WHERE name = ?", arrayOf(name)).use(Cursor::moveToFirst) }
            .associateWith { name ->
                db.rawQuery("SELECT * FROM $name ORDER BY 1", null).use { rows ->
                    generateSequence { if (rows.moveToNext()) rows.columnNames.indices.associate { rows.getColumnName(it) to rows.getString(it) } else null }.toList()
                }
            }
}
