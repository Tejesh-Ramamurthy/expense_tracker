package dev.personal.expensetracker.data

import dev.personal.expensetracker.ExpenseApp
import dev.personal.expensetracker.sms.Categories
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CategoryStoreTest {
    private val app = RuntimeEnvironment.getApplication() as ExpenseApp
    private val categories = app.categories
    private val hour = 60 * 60_000L
    private var clock = 1_796_472_000_000L

    private suspend fun pay(rest: String, rupees: Int = 50) {
        clock += hour
        app.store.save(listOf(IncomingSms("VM-MYBANK-S", "Rs.$rupees debited from A/c XX1234 $rest.", clock)))
    }

    /** Newest first. */
    private suspend fun payments() = categories.payments.first()
    private suspend fun found() = payments().map { it.category }

    @Test
    fun `known merchants are sorted and unknown ones are left uncategorized`() = runBlocking {
        pay("at SWIGGY")
        pay("at CORNER STALL")
        assertEquals(listOf(null, "Food"), found())
    }

    @Test
    fun `a choice covers that merchant's past and future payments, and no one else's`() = runBlocking {
        pay("at CORNER STALL")
        pay("at OTHER STALL")
        pay("at CORNER STALL")
        categories.choose(payments().first().transaction.id, "Groceries")
        pay("at Corner Stall")
        assertEquals(listOf("Groceries", "Groceries", null, "Groceries"), found())
    }

    @Test
    fun `a choice also covers the same company spelled another way`() = runBlocking {
        pay("at CORNER STALL PVT LTD")
        pay("at CORNER STALL")
        categories.choose(payments().first().transaction.id, "Groceries")
        assertEquals(listOf("Groceries", "Groceries"), found())
        categories.choose(payments().last().transaction.id, "Food")
        assertEquals("the latest choice wins for every spelling", listOf("Food", "Food"), found())
    }

    @Test
    fun `a choice beats the automatic one and can be changed again`() = runBlocking {
        pay("at SWIGGY")
        val id = payments().single().transaction.id
        categories.choose(id, "Groceries")
        assertEquals(listOf("Groceries"), found())
        categories.choose(id, "Other")
        assertEquals(listOf("Other"), found())
    }

    @Test
    fun `with no merchant named, only that payment changes`() = runBlocking {
        pay("via UPI", rupees = 1)
        pay("via UPI", rupees = 2)
        categories.choose(payments().first().transaction.id, "Travel")
        assertEquals(listOf("Travel", null), found())
    }

    @Test
    fun `choices survive reading the inbox again`() = runBlocking {
        pay("via UPI")
        categories.choose(payments().single().transaction.id, "Travel")
        clock -= hour
        pay("via UPI")
        assertEquals(listOf("Travel"), found())
    }

    @Test
    fun `card bills start as transfers, and count once given another category`() = runBlocking {
        pay("towards Credit Card payment")
        val bill = payments().single()
        assertEquals(Categories.TRANSFERS, bill.category)
        assertFalse(bill.isCounted)
        categories.choose(bill.transaction.id, "Bills")
        assertTrue(payments().single().isCounted)
    }

    @Test
    fun `new categories join the end of the list`() = runBlocking {
        assertEquals("Pets", categories.add("  Pets "))
        assertEquals("Gifts", categories.add("Gifts"))
        assertEquals(Categories.BUILT_IN + listOf("Pets", "Gifts"), categories.names.first())
    }

    @Test
    fun `payments and the picker show the icon picked for a category`() = runBlocking {
        categories.add("Pets", CategoryIcon.PETS)
        pay("at CORNER STALL")
        categories.choose(payments().single().transaction.id, "Pets")
        assertEquals(CategoryIcon.PETS, payments().single().icon)
        assertEquals(Category("Pets", CategoryIcon.PETS), categories.all.first().last())
    }

    @Test
    fun `a category without an icon gets a plain tag, and adding it again can set one`() = runBlocking {
        categories.add("Gym")
        assertEquals(CategoryIcon.LABEL, categories.all.first().last().icon)
        categories.add("gym", CategoryIcon.FITNESS)
        assertEquals(Category("Gym", CategoryIcon.FITNESS), categories.all.first().last())
        categories.add("gym")
        assertEquals("leaves the icon alone when none is picked", CategoryIcon.FITNESS, categories.all.first().last().icon)
    }

    @Test
    fun `every built-in category has its own icon`() {
        val icons = Categories.BUILT_IN.map(CategoryIcon::of) + CategoryIcon.of(null)
        assertEquals(icons.size, icons.toSet().size)
        assertFalse(CategoryIcon.LABEL in icons)
    }

    @Test
    fun `a name that exists is reused, and a blank one is refused`() = runBlocking {
        categories.add("Pets")
        assertEquals("Pets", categories.add("pets"))
        assertEquals("Food", categories.add("FOOD"))
        assertNull(categories.add("   "))
        assertEquals(Categories.BUILT_IN + "Pets", categories.names.first())
    }
}
