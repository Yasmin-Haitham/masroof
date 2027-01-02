package com.masroof.app.data

import com.masroof.app.sms.TxType

/** A card as the bank's messages show it. [last4] is null when a message has no card number. */
data class CardKey(val bank: String, val last4: String?) {
    companion object {
        /** Entries added by hand. */
        val CASH = CardKey("", null)
    }
}

data class CardSpend(val key: CardKey, val name: String, val spent: Double, val count: Int)

val Tx.cardKey: CardKey
    get() = if (source == "manual") CardKey.CASH else CardKey(sender.orEmpty().lowercase(), card)

/** Counted spending per card, biggest first. */
fun cardSpending(txs: List<Tx>): List<CardSpend> =
    txs.filter { it.type == TxType.EXPENSE && !it.excluded }
        .groupBy { it.cardKey }
        .map { (key, list) ->
            CardSpend(key, if (key == CardKey.CASH) "Cash" else list[0].sender ?: "Bank", list.sumOf { it.amount }, list.size)
        }
        .sortedByDescending { it.spent }
