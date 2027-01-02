package com.masroof.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorTest {
    private fun type(keys: String) = keys.fold("", Calculator::press)

    @Test fun calculates() {
        mapOf(
            "85×2" to 170.0, "100+50×2" to 200.0, "100−30−20" to 50.0, "100÷3" to 33.33,
            "12.5+0.1+0.2" to 12.8, "10÷4×2" to 5.0, "85×" to 85.0, "7." to 7.0, "20−50" to -30.0,
        ).forEach { (sum, expected) -> assertEquals(sum, expected, Calculator.result(type(sum))!!, 0.0) }
        assertNull(Calculator.result(""))
        assertNull(Calculator.result("5÷0"))
    }

    @Test fun ignoresKeysThatMakeNoSense() {
        assertEquals("", type("×"))
        assertEquals("5", type("05"))
        assertEquals("0.5", type(".5"))
        assertEquals("1.25", type("1.2.59"))
        assertEquals("8×", type("8+−×"))
        assertEquals("8+", type("8.+"))
        assertEquals("1234567", type("123456789"))
        assertEquals("8", type("85⌫"))
        assertEquals("", type("⌫"))
    }

    @Test fun plainDropsNeedlessDecimals() {
        assertEquals("170", Calculator.plain(170.0))
        assertEquals("33.3", Calculator.plain(33.30))
    }
}
