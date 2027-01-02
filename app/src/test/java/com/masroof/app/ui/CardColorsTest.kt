package com.masroof.app.ui

import com.masroof.app.data.CardKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CardColorsTest {
    private val cib = CardKey("cib", "1234")
    private val secondCib = CardKey("cib", "5678")
    private val misr = CardKey("banque misr", "9876")
    private val hsbc = CardKey("hsbc", "1111")

    @Test fun everyCardHasItsOwnColourAndKeepsIt() {
        val known = listOf(hsbc, cib, misr, secondCib)
        assertEquals(5, (known + CardKey.CASH).map { cardColors(it, known) }.toSet().size)
        // A card that turns up later doesn't change the others.
        val later = known + CardKey("qnb", null)
        known.forEach { assertEquals(cardColors(it, known), cardColors(it, later)) }
    }

    @Test fun aBanksFirstCardGetsTheBanksColour() {
        assertEquals(cardColors(cib, listOf(cib)), cardColors(cib, listOf(hsbc, cib, secondCib)))
        assertEquals(cardColors(misr, listOf(misr)), cardColors(CardKey("banquemisr", null), emptyList()))
        assertNotEquals(cardColors(cib, listOf(cib)), cardColors(secondCib, listOf(cib, secondCib)))
    }
}
