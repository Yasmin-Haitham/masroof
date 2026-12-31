package com.masroof.app.category

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategorizerTest {
    private fun check(expected: Category, merchant: String?, body: String? = null) =
        assertEquals("$merchant / $body", expected, Categorizer.guess(merchant, body))

    @Test fun knownMerchants() {
        check(Category.GROCERIES, "CARREFOUR MAADI")
        check(Category.TRANSPORT, "UBER EGYPT")
        check(Category.DINING, "UBER EATS")
        check(Category.DINING, "McDonald's")
        check(Category.ENTERTAINMENT, "NETFLIX.COM")
        check(Category.HEALTH, "EL EZABY PHARMACY")
        check(Category.OTHER, "SOME SHOP LTD")
    }

    @Test fun arabicNotesAndMerchants() {
        check(Category.DINING, "طلبات")
        check(Category.DINING, "قهوه")
        check(Category.HEALTH, "الصيدلية")
        check(Category.BILLS, "فاتورة الكهرباء")
        check(Category.TRANSPORT, "أوبر")
    }

    @Test fun shortNamesMatchWholeWordsOnly() {
        check(Category.BILLS, "WE")
        check(Category.OTHER, "WESTERN LTD")
        check(Category.TRANSPORT, "MOBIL MAADI")
        check(Category.OTHER, "MOBILE WORLD")
    }

    @Test fun cashAndTransfersComeFromTheMessage() {
        check(Category.CASH, "CARREFOUR MAADI", "ATM cash withdrawal of EGP 200 at CARREFOUR MAADI")
        check(Category.CASH, null, "تم سحب 500 جنيه من حسابك")
        check(Category.TRANSFERS, "MOHAMED A", "InstaPay: EGP 150.00 sent to MOHAMED A. from your account")
        check(Category.GROCERIES, "CARREFOUR", "InstaPay: EGP 150.00 sent to CARREFOUR")
    }

    @Test fun merchantKeyIgnoresCaseAndNumbers() {
        assertEquals(Categorizer.merchantKey("Shop 12"), Categorizer.merchantKey("SHOP  99"))
        assertNull(Categorizer.merchantKey("1234"))
        assertNull(Categorizer.merchantKey(null))
    }
}
