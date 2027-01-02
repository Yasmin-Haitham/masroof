package com.masroof.app.data

import com.masroof.app.category.Category
import com.masroof.app.sms.SmsParser
import com.masroof.app.sms.TxType
import org.junit.Assert.assertEquals
import org.junit.Test

class CardsTest {
    private fun tx(amount: Double, sender: String?, card: String?, type: TxType = TxType.EXPENSE, excluded: Boolean = false) =
        Tx(0, 0, amount, type, null, sender, null, if (sender == null) "manual" else "sms", excluded, null, Category.OTHER, card)

    @Test fun readsTheCardNumber() {
        mapOf(
            "EGP 250 using your CIB credit card ending with 1234 at CARREFOUR" to "1234",
            "Your credit card **5678 was used for EGP 50" to "5678",
            "Card XXXX4321 charged EGP 50" to "4321",
            "Card no. 8765 charged EGP 50" to "8765",
            "EGP 150.00 sent from your account ending 1111" to "1111",
            "تم خصم 320 ج.م من بطاقتك رقم ***1234 لدى طلبات" to "1234",
            "تم شراء ببطاقة بنك مصر المنتهية ب ٩٨٧٦ من كارفور" to "9876",
            "Withdrawal of EGP 500, max 5000 per day" to null,
            "EGP 99 paid. Ref no. 4821" to null,
            "EGP 99 paid in tax 2026" to null,
        ).forEach { (body, card) -> assertEquals(body, card, SmsParser.cardDigits(body)) }
    }

    @Test fun groupsCountedSpendingByCard() {
        val cards = cardSpending(
            listOf(
                tx(100.0, "CIB", "1234"), tx(50.0, "cib", "1234"), tx(70.0, "CIB", "5678"), tx(30.0, "CIB", null),
                tx(20.0, null, null), tx(999.0, "CIB", "1234", TxType.INCOME), tx(999.0, "CIB", "1234", excluded = true),
            )
        )
        assertEquals(listOf(150.0, 70.0, 30.0, 20.0), cards.map { it.spent })
        assertEquals(listOf(2, 1, 1, 1), cards.map { it.count })
        assertEquals(listOf("CIB", "CIB", "CIB", "Cash"), cards.map { it.name })
        assertEquals(CardKey.CASH, cards.last().key)
    }
}
