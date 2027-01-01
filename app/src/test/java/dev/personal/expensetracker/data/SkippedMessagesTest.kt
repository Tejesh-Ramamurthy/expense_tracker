package dev.personal.expensetracker.data

import dev.personal.expensetracker.ExpenseApp
import dev.personal.expensetracker.sms.SkipReason.NOT_UNDERSTOOD
import dev.personal.expensetracker.sms.SkipReason.OTP
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SkippedMessagesTest {
    private val app = RuntimeEnvironment.getApplication() as ExpenseApp
    private val inbox = FakeInbox()
    private val day = 24 * 60 * 60_000L
    private val now = System.currentTimeMillis()

    private fun receive(body: String, daysAgo: Int = 0, sender: String = "VM-MYBANK-S") {
        inbox.messages += IncomingSms(sender, body, now - daysAgo * day)
    }

    private fun find() = runBlocking { app.skippedMessages.find() }

    @Before
    fun setUp() = ShadowContentResolver.registerProviderInternal("sms", inbox)

    @Test
    fun `lists money messages that were not saved, newest first, with the reason`() {
        receive("123456 is OTP for txn of INR 500 at SHOP.", daysAgo = 2)
        receive("USD 20.00 spent using Card XX1234 on FIGMA.", daysAgo = 1)
        receive("Rs.60 debited from A/c XX1234 at SHOP.")
        assertEquals(listOf(NOT_UNDERSTOOD, OTP), find().map { it.reason })
    }

    @Test
    fun `leaves out friends, messages without money, and old ones`() {
        receive("You owe me Rs 200", sender = "+919900000000")
        receive("Your parcel is out for delivery.")
        receive("USD 20.00 spent using Card XX1234 on FIGMA.", daysAgo = 90)
        assertEquals(emptyList<SkippedMessage>(), find())
    }

    @Test
    fun `flags the ones that may be real payments`() {
        receive("USD 20.00 spent using Card XX1234 on FIGMA.")
        receive("Thanks for shopping. Bill value Rs 900.", daysAgo = 1)
        receive("123456 is OTP for txn of INR 500 at SHOP.", daysAgo = 2)
        receive("Txn of INR 300 on Card XX1234 was declined.", daysAgo = 3)
        assertEquals(listOf(true, true, false, false), find().map { it.needsLook })
    }
}
