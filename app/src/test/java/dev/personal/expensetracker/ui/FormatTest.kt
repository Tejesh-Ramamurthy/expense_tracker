package dev.personal.expensetracker.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun `groups digits the Indian way`() {
        assertEquals("₹0", formatRupees(0))
        assertEquals("₹999", formatRupees(999_00))
        assertEquals("₹1,000", formatRupees(1_000_00))
        assertEquals("₹1,25,499", formatRupees(1_25_499_00))
        assertEquals("₹12,34,56,789", formatRupees(12_34_56_789_00))
    }

    @Test
    fun `shows paise only when there are some`() {
        assertEquals("₹120.50", formatRupees(120_50))
        assertEquals("₹0.05", formatRupees(5))
    }
}
