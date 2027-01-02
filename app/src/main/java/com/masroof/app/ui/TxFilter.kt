package com.masroof.app.ui

import com.masroof.app.data.Tx
import com.masroof.app.sms.TxType

enum class TxFilter(val label: String) {
    ALL("All"), SPENDING("Spending"), CASH("Cash I added"), MONEY_IN("Money in"), NOT_COUNTED("Not counted");

    private fun matches(tx: Tx): Boolean = when (this) {
        ALL -> true
        SPENDING -> tx.type == TxType.EXPENSE && !tx.excluded
        CASH -> tx.source == "manual"
        MONEY_IN -> tx.type == TxType.INCOME
        NOT_COUNTED -> tx.type != TxType.EXPENSE || tx.excluded
    }

    /** [query] looks in the shop, note, bank and category. */
    fun apply(txs: List<Tx>, query: String): List<Tx> {
        val q = query.trim()
        return txs.filter { tx ->
            matches(tx) && (q.isEmpty() ||
                listOfNotNull(tx.merchant, tx.note, tx.sender, tx.category.label).any { it.contains(q, ignoreCase = true) })
        }
    }
}
