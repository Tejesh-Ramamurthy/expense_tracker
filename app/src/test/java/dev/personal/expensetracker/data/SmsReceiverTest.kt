package dev.personal.expensetracker.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Telephony
import dev.personal.expensetracker.ExpenseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SmsReceiverTest {
    private val app = RuntimeEnvironment.getApplication() as ExpenseApp

    @Test
    fun `a new message split in two parts becomes one transaction`() {
        deliver("Rs.75.00 debited from A/c XX1234 on ", "01-12-26 to VPA cafe@ybl.")

        val saved = runBlocking { withTimeout(5_000) { app.store.all.first { it.isNotEmpty() } } }.single()
        assertEquals(75_00L, saved.amountPaise)
        assertEquals("cafe", saved.merchant)
    }

    @Test
    fun `listens for new messages, and only from the phone itself`() {
        val listener = app.packageManager
            .queryBroadcastReceivers(Intent(Telephony.Sms.Intents.SMS_RECEIVED_ACTION).setPackage(app.packageName), 0)
            .single().activityInfo
        assertEquals(SmsReceiver::class.java.name, listener.name)
        assertEquals("android.permission.BROADCAST_SMS", listener.permission)
    }

    private fun deliver(vararg parts: String) {
        // Robolectric doesn't start receivers listed in the manifest, so plug it in by hand.
        app.registerReceiver(SmsReceiver(), IntentFilter(Telephony.Sms.Intents.SMS_RECEIVED_ACTION), Context.RECEIVER_EXPORTED)
        app.sendBroadcast(
            Intent(Telephony.Sms.Intents.SMS_RECEIVED_ACTION).setPackage(app.packageName)
                .putExtra("pdus", Array(parts.size) { pdu("VM-MYBANK", parts[it]) }).putExtra("format", "3gpp"),
        )
        ShadowLooper.idleMainLooper()
    }

    /** One SMS in the raw form a phone network delivers it. */
    private fun pdu(sender: String, text: String): ByteArray {
        val bits = sender.flatMap { c -> (0..6).map { c.code shr it and 1 } }
        val address = bits.chunked(8) { byte -> byte.foldIndexed(0) { i, sum, bit -> sum or (bit shl i) }.toByte() }.toByteArray()
        val body = text.toByteArray(Charsets.UTF_16BE)
        val sentAt = byteArrayOf(0x62, 0x21, 0x50, 0x21, 0x00, 0x00, 0x22)
        return byteArrayOf(0, 0x04, ((sender.length * 7 + 3) / 4).toByte(), 0xD0.toByte()) + address +
            byteArrayOf(0, 0x08) + sentAt + byteArrayOf(body.size.toByte()) + body
    }
}
