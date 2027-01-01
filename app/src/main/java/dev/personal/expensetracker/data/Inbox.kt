package dev.personal.expensetracker.data

import android.content.Context
import android.provider.Telephony.Sms
import dev.personal.expensetracker.sms.SmsMessage
import java.time.Instant
import java.time.ZoneId

/** An SMS as the phone hands it over, with the arrival time in milliseconds. */
data class IncomingSms(val sender: String, val body: String, val receivedAt: Long) {
    fun toSmsMessage() =
        SmsMessage(sender, body, Instant.ofEpochMilli(receivedAt).atZone(ZoneId.systemDefault()).toLocalDateTime())
}

/** Goes through the phone's SMS inbox from [since] onwards, oldest first. Needs READ_SMS. */
internal inline fun Context.forEachInboxSms(since: Long, action: (IncomingSms) -> Unit) {
    contentResolver.query(
        Sms.Inbox.CONTENT_URI,
        arrayOf(Sms.ADDRESS, Sms.BODY, Sms.DATE),
        "${Sms.DATE} >= ?",
        arrayOf(since.toString()),
        "${Sms.DATE} ASC",
    )?.use { rows ->
        while (rows.moveToNext()) {
            action(IncomingSms(rows.getString(0) ?: continue, rows.getString(1) ?: continue, rows.getLong(2)))
        }
    }
}
