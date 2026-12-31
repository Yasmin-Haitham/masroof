package com.masroof.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.masroof.app.data.Repo

/** Picks up new bank SMS as they arrive, even when the app is closed. */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        // Long SMS arrive in parts; join them per sender.
        val grouped = messages.filterNotNull().groupBy { it.originatingAddress ?: "" }
        val pending = goAsync()
        Thread {
            try {
                val repo = Repo.get(context)
                if (!repo.prefs.setupDone) return@Thread
                for ((address, parts) in grouped) {
                    if (address.isEmpty()) continue
                    val body = parts.joinToString("") { it.messageBody ?: "" }
                    repo.processSms(address, body, parts.first().timestampMillis, System.currentTimeMillis(), notify = true)
                }
            } finally {
                pending.finish()
            }
        }.start()
    }
}
