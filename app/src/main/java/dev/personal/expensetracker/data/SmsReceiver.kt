package dev.personal.expensetracker.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import dev.personal.expensetracker.ExpenseApp
import dev.personal.expensetracker.widget.updateWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Android starts this when an SMS arrives, even if the app is closed. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        // A long SMS arrives in several parts.
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)?.filterNotNull().orEmpty()
        val sms = IncomingSms(
            sender = parts.firstOrNull()?.displayOriginatingAddress ?: return,
            body = parts.joinToString("") { it.displayMessageBody.orEmpty() },
            receivedAt = System.currentTimeMillis(),
        )
        val store = (context.applicationContext as ExpenseApp).store
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                store.save(listOf(sms))
                updateWidget(context)
            } finally {
                pending.finish()
            }
        }
    }
}
