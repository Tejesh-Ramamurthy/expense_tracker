package dev.personal.expensetracker.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import dev.personal.expensetracker.ExpenseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

/** Stands in for the phone's SMS inbox. */
class FakeInbox : ContentProvider() {
    val messages = mutableListOf<IncomingSms>()
    var blankRowAt: Long? = null
    var rowsRead = 0

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, sort: String?): Cursor {
        assertEquals("content://sms/inbox", uri.toString())
        val since = args?.single()?.toLong() ?: 0
        return MatrixCursor(projection!!).apply {
            blankRowAt?.let { at -> addRow(projection.map { if (it == "date") at else null }) }
            messages.filter { it.receivedAt >= since }.forEach { sms ->
                rowsRead++
                addRow(projection.map { mapOf("address" to sms.sender, "body" to sms.body, "date" to sms.receivedAt)[it] })
            }
        }
    }

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InboxImporterTest {
    private val app = RuntimeEnvironment.getApplication() as ExpenseApp
    private val inbox = FakeInbox()
    private val day = 24 * 60 * 60_000L
    private val now = System.currentTimeMillis()

    private fun payment(rupees: Int, at: Long) = IncomingSms("VM-MYBANK-S", "Rs.$rupees debited from A/c XX1234 at SHOP.", at)
    private fun import() = runBlocking {
        app.importer.import()
        app.store.all.first().map { it.amountPaise / 100 }
    }

    @Before
    fun setUp() = ShadowContentResolver.registerProviderInternal("sms", inbox)

    @Test
    fun `brings in past messages`() {
        inbox.messages += payment(1, now - 400 * day)
        inbox.messages += payment(2, now - day)
        inbox.messages += IncomingSms("+919900000000", "Lunch? You owe me Rs 200", now)
        assertEquals(listOf(2L, 1L), import())
    }

    @Test
    fun `importing again adds only what is new`() {
        inbox.messages += payment(1, now - 400 * day)
        inbox.messages += payment(2, now - 2 * day)
        import()
        inbox.rowsRead = 0
        inbox.messages += payment(3, now)
        assertEquals(listOf(3L, 2L, 1L), import())
        assertEquals("old messages are not read again", 2, inbox.rowsRead)
    }

    @Test
    fun `a message with no sender or text is skipped`() {
        inbox.messages += payment(5, now)
        inbox.blankRowAt = now
        assertEquals(listOf(5L), import())
    }
}
