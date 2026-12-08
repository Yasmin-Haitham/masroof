package com.masroof.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.masroof.app.budget.Budget
import com.masroof.app.budget.BudgetStatus
import com.masroof.app.sms.ParserConfig
import com.masroof.app.sms.SmsParser
import com.masroof.app.sms.TxType
import com.masroof.app.ui.Alerts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.MessageDigest

data class SenderSuggestion(val address: String, val count: Int, val selected: Boolean)

/** Single entry point for data work. All methods block, so call them off the main thread. */
class Repo private constructor(private val context: Context) {
    val db = Db.get(context)
    val prefs = Prefs(context)

    fun hasSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun senderMatches(address: String?): Boolean {
        if (address.isNullOrBlank()) return false
        val a = address.lowercase().replace(" ", "")
        return prefs.senders.any { s ->
            val sNorm = s.replace(" ", "")
            if (sNorm.length <= 3) a == sNorm else a.contains(sNorm)
        }
    }

    private fun keyFor(address: String, body: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        val hex = md.digest((address.lowercase() + "|" + body.trim()).toByteArray()).joinToString("") { "%02x".format(it) }
        return "sms:$hex"
    }

    /**
     * Parses one SMS and stores it if it's a money message from a selected bank.
     * Returns the stored type, or null if skipped/duplicate.
     */
    fun processSms(address: String, body: String, time: Long, notify: Boolean): TxType? {
        if (!senderMatches(address)) return null
        val key = keyFor(address, body)
        if (db.exists(key)) return null
        val parsed = SmsParser.parse(body, ParserConfig(prefs.ignoreWordList()))
        if (parsed.type == TxType.IGNORED || parsed.amount == null) return null
        val id = db.insert(key, time, parsed.amount, parsed.type, parsed.merchant, address, body, "sms")
        if (id == -1L) return null
        bump()
        if (notify && parsed.type == TxType.EXPENSE) afterNewExpense(parsed.amount, parsed.merchant)
        return parsed.type
    }

    fun addManual(amount: Double, note: String?, time: Long = System.currentTimeMillis()) {
        db.insert(null, time, amount, TxType.EXPENSE, note, null, null, "manual", note)
        bump()
        afterNewExpense(amount, note)
    }

    /** Reads inbox messages since [sinceMillis]. Returns how many transactions were added. */
    fun importInbox(sinceMillis: Long): Int {
        if (!hasSmsPermission()) return 0
        var added = 0
        val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI
        context.contentResolver.query(
            uri,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            "${Telephony.Sms.DATE} >= ?",
            arrayOf(sinceMillis.toString()),
            "${Telephony.Sms.DATE} ASC"
        )?.use { c ->
            val iA = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val iB = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val iD = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
            while (c.moveToNext()) {
                val address = c.getString(iA) ?: continue
                val body = c.getString(iB) ?: continue
                if (processSms(address, body, c.getLong(iD), notify = false) != null) added++
            }
        }
        return added
    }

    /** Senders from the last 90 days whose messages contain money amounts, most frequent first. */
    fun suggestSenders(): List<SenderSuggestion> {
        if (!hasSmsPermission()) return emptyList()
        val since = System.currentTimeMillis() - 90L * 24 * 3600 * 1000
        val counts = HashMap<String, Int>()
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY),
            "${Telephony.Sms.DATE} >= ?",
            arrayOf(since.toString()),
            null
        )?.use { c ->
            val iA = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val iB = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            while (c.moveToNext()) {
                val a = c.getString(iA) ?: continue
                val b = c.getString(iB) ?: continue
                // Personal numbers are rarely banks; banks use names or short codes.
                val isPhoneNumber = a.count { it.isDigit() } >= 9
                if (!isPhoneNumber && SmsParser.looksFinancial(b)) counts[a] = (counts[a] ?: 0) + 1
            }
        }
        return counts.entries.sortedByDescending { it.value }.take(15)
            .map { SenderSuggestion(it.key, it.value, senderMatches(it.key)) }
    }

    fun status(): BudgetStatus = Budget.status(db, prefs)

    private fun afterNewExpense(amount: Double, merchant: String?) {
        val s = status()
        val day = Budget.toDate(System.currentTimeMillis()).toString()
        val period = prefs.periodStart.toString()
        val warn = prefs.warnAt

        when {
            s.remaining < 0 && !prefs.alertSent("p100-$period") -> {
                prefs.markAlert("p100-$period")
                Alerts.alert(context, "You've gone over your budget",
                    "Spent ${money(s.spentPeriod)} of ${money(s.periodBudget)} before payday. Try to keep the next ${s.daysLeft} days to essentials only.")
                return
            }
            s.periodUsedFraction >= 0.9 && !prefs.alertSent("p90-$period") -> {
                prefs.markAlert("p90-$period")
                Alerts.alert(context, "90% of your budget is used",
                    "Only ${money(s.remaining)} left for ${s.daysLeft} days (about ${money(s.remaining / s.daysLeft)} a day).")
                return
            }
            s.spentToday > s.todayAllowance && !prefs.alertSent("d100-$day") -> {
                prefs.markAlert("d100-$day")
                Alerts.alert(context, "Over today's budget",
                    "Today: ${money(s.spentToday)} of ${money(s.todayAllowance)}. Tomorrow's allowance will shrink to make up for it.")
                return
            }
            s.todayUsedFraction >= warn && !prefs.alertSent("dwarn-$day") -> {
                prefs.markAlert("dwarn-$day")
                Alerts.alert(context, "Almost at today's limit",
                    "${money(s.leftToday)} left today out of ${money(s.todayAllowance)}.")
                return
            }
        }
        if (prefs.notifyEachTx) {
            val where = merchant?.let { " at $it" } ?: ""
            Alerts.info(context, "Spent ${money(amount)}$where",
                "${money(s.leftToday)} left today · ${money(s.remaining)} until payday")
        }
    }

    companion object {
        private val _version = MutableStateFlow(0L)
        /** Bumped whenever data changes, so open screens can refresh. */
        val version: StateFlow<Long> = _version
        fun bump() { _version.value = _version.value + 1 }

        @Volatile private var instance: Repo? = null
        fun get(context: Context): Repo =
            instance ?: synchronized(this) { instance ?: Repo(context.applicationContext).also { instance = it } }

        fun money(v: Double): String {
            val rounded = Math.round(v)
            return "%,d EGP".format(rounded)
        }
    }
}
