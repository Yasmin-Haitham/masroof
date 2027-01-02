package com.masroof.app.ui

import com.masroof.app.category.Category
import com.masroof.app.data.Tx
import com.masroof.app.sms.TxType
import org.junit.Assert.assertEquals
import org.junit.Test

class TxFilterTest {
    private fun tx(id: Long, type: TxType, merchant: String?, source: String = "sms", excluded: Boolean = false, category: Category = Category.OTHER) =
        Tx(id, 0, 10.0, type, merchant, "CIB", null, source, excluded, null, category, null)

    private val txs = listOf(
        tx(1, TxType.EXPENSE, "CARREFOUR", category = Category.GROCERIES),
        tx(2, TxType.EXPENSE, "قهوة", source = "manual", category = Category.DINING),
        tx(3, TxType.INCOME, null),
        tx(4, TxType.EXPENSE, "UBER", excluded = true),
    )

    private fun ids(filter: TxFilter, query: String = "") = filter.apply(txs, query).map { it.id }

    @Test fun filters() {
        assertEquals(listOf(1L, 2L, 3L, 4L), ids(TxFilter.ALL))
        assertEquals(listOf(1L, 2L), ids(TxFilter.SPENDING))
        assertEquals(listOf(2L), ids(TxFilter.CASH))
        assertEquals(listOf(3L), ids(TxFilter.MONEY_IN))
        assertEquals(listOf(3L, 4L), ids(TxFilter.NOT_COUNTED))
    }

    @Test fun searches() {
        assertEquals(listOf(1L), ids(TxFilter.ALL, " carre "))
        assertEquals(listOf(2L), ids(TxFilter.ALL, "قهوة"))
        assertEquals(listOf(1L), ids(TxFilter.ALL, "grocer"))
        assertEquals(emptyList<Long>(), ids(TxFilter.SPENDING, "uber"))
    }
}
