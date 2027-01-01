package dev.personal.expensetracker.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CategoriesTest {
    @Test fun `knows common merchants however the bank writes them`() {
        for ((merchant, category) in listOf(
            "SWIGGY" to "Food", "Zomato Ltd" to "Food", "chaipoint" to "Food", "BLUE CAFE" to "Food",
            "SWIGGY INSTAMART" to "Groceries", "blinkit.rzp" to "Groceries", "BIG BASKET" to "Groceries",
            "UBER INDIA" to "Transport", "OLA" to "Transport", "METRO RAIL" to "Transport",
            "AMAZONPAYINDIA" to "Shopping", "MYNTRA" to "Shopping",
            "AIRTEL" to "Bills", "LIFE INSURANCE CO" to "Bills", "JIO FIBER" to "Bills",
            "NETFLIX.COM" to "Entertainment", "Amazon Prime Video" to "Entertainment", "PVR CINEMAS" to "Entertainment",
            "City Pharmacy" to "Health", "APOLLO HOSPITAL" to "Health",
            "IRCTC" to "Travel", "MAKEMYTRIP" to "Travel",
        )) assertEquals(merchant, category, Categories.guess(merchant))
    }

    @Test fun `does not guess from people or look-alike names`() {
        for (name in listOf("DEMO PERSON", "CHAITANYA", "NICOLA", "MARTIN", "HUBERT", "FELICIA", "9900000000", "ATM withdrawal", "")) {
            assertNull(name, Categories.guess(name))
        }
    }

    @Test fun `one merchant written in different ways has one key`() {
        assertEquals(merchantKey("SWIGGY"), merchantKey("Swiggy."))
        assertEquals(merchantKey("TOM & JERRY'S"), merchantKey("tom jerrys"))
        assertNotEquals(merchantKey("SWIGGY"), merchantKey("ZOMATO"))
        assertEquals("swiggy", merchantKey("SWIGGY"))
        assertNull(merchantKey(" .-"))
    }
}
