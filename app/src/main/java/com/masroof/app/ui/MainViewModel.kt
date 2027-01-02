package com.masroof.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.masroof.app.budget.Budget
import com.masroof.app.budget.BudgetStatus
import com.masroof.app.category.Category
import com.masroof.app.data.CardKey
import com.masroof.app.data.CategorySpend
import com.masroof.app.data.Repo
import com.masroof.app.data.SenderSuggestion
import com.masroof.app.data.Tx
import com.masroof.app.sms.ParsedSms
import com.masroof.app.sms.ParserConfig
import com.masroof.app.sms.SmsParser
import com.masroof.app.sms.TxType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repo.get(app)

    var setupDone by mutableStateOf(repo.prefs.setupDone)
        private set
    var status by mutableStateOf<BudgetStatus?>(null)
        private set
    var txs by mutableStateOf<List<Tx>>(emptyList())
        private set
    var categories by mutableStateOf<List<CategorySpend>>(emptyList())
        private set
    /** Every card seen so far, in the order that decides its colour. */
    var knownCards by mutableStateOf<List<CardKey>>(emptyList())
        private set
    var name by mutableStateOf(repo.prefs.name)
        private set
    var smsGranted by mutableStateOf(repo.hasSmsPermission())
        private set
    var suggestions by mutableStateOf<List<SenderSuggestion>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)

    init {
        viewModelScope.launch { Repo.version.collect { reload() } }
    }

    /** Re-reads everything; also picks up SMS that arrived while the app wasn't listening. */
    fun refresh(scanInbox: Boolean = true) {
        viewModelScope.launch {
            smsGranted = repo.hasSmsPermission()
            if (scanInbox && setupDone && smsGranted) {
                withContext(Dispatchers.IO) { repo.importInbox(repo.prefs.periodStart) }
            }
            reload()
        }
    }

    private suspend fun reload() {
        if (!repo.prefs.setupDone) return
        knownCards = withContext(Dispatchers.IO) { repo.db.cards() }
        val (s, list, cats) = withContext(Dispatchers.IO) {
            val st = repo.status()
            Triple(st, repo.db.list(repo.prefs.periodStart, repo.prefs.periodEnd), repo.categorySpending())
        }
        status = s
        txs = list
        categories = cats
    }

    fun saveName(value: String) {
        repo.prefs.name = value
        name = repo.prefs.name
    }

    fun completeSetup(untilPayday: Double, monthly: Double, payday: Int) {
        val p = repo.prefs
        val today = LocalDate.now()
        p.payday = payday
        p.periodStart = Budget.toMillis(today)
        p.periodEnd = Budget.toMillis(Budget.nextPayday(today, payday))
        p.periodBudget = untilPayday
        p.monthlyBudget = monthly
        p.setupDone = true
        setupDone = true
        repo.bump()
        refresh()
    }

    fun saveBudget(periodBudget: Double, monthly: Double, payday: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val p = repo.prefs
                p.periodBudget = periodBudget
                p.monthlyBudget = monthly
                if (payday != p.payday) {
                    p.payday = payday
                    val start = Budget.toDate(p.periodStart)
                    p.periodEnd = Budget.toMillis(Budget.nextPayday(start, payday))
                }
                repo.bump()
            }
            message = "Budget saved"
        }
    }

    fun setExcluded(tx: Tx, excluded: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { repo.db.setExcluded(tx.id, excluded); repo.bump() }
    }

    fun setType(tx: Tx, type: TxType) {
        viewModelScope.launch(Dispatchers.IO) { repo.db.setType(tx.id, type); repo.bump() }
    }

    /** With [forMerchant], also applies to this merchant's other entries and future ones. */
    fun setCategory(tx: Tx, category: Category, forMerchant: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.db.setCategory(tx.id, category)
            if (forMerchant && tx.merchant != null) repo.db.setMerchantCategory(tx.merchant, category)
            repo.bump()
        }
    }

    fun saveCategoryLimits(limits: Map<Category, Double?>) {
        limits.forEach { (c, v) -> repo.prefs.setCategoryLimit(c, v) }
        message = "Category limits saved"
        repo.bump()
    }

    fun delete(tx: Tx) {
        viewModelScope.launch(Dispatchers.IO) { repo.db.delete(tx.id); repo.bump() }
    }

    fun loadSuggestions() {
        viewModelScope.launch {
            suggestions = withContext(Dispatchers.IO) { repo.suggestSenders() }
        }
    }

    fun toggleSender(address: String, on: Boolean) {
        val key = address.trim().lowercase()
        val cur = repo.prefs.senders.toMutableSet()
        if (on) cur.add(key) else cur.removeAll { it == key || key.replace(" ", "").contains(it.replace(" ", "")) }
        repo.prefs.senders = cur
        loadSuggestions()
    }

    fun setIgnoreWords(text: String) { repo.prefs.ignoreWords = text }

    fun setNotifyEach(on: Boolean) { repo.prefs.notifyEachTx = on }

    fun setHideAmounts(on: Boolean) {
        repo.prefs.hideAmounts = on
        viewModelScope.launch(Dispatchers.IO) { repo.bump() }
    }

    fun setWarnAt(v: Float) { repo.prefs.warnAt = v }

    /** Deletes this period's SMS-based entries and reads them again with the current senders and ignore words. */
    fun rebuildFromSms() {
        viewModelScope.launch {
            busy = true
            val added = withContext(Dispatchers.IO) {
                repo.db.clearSmsSince(repo.prefs.periodStart)
                repo.importInbox(repo.prefs.periodStart)
            }
            busy = false
            message = "Re-read messages: $added transactions found"
            repo.bump()
        }
    }

    fun testParse(body: String): ParsedSms = SmsParser.parse(body, ParserConfig(repo.prefs.ignoreWordList()))
}
