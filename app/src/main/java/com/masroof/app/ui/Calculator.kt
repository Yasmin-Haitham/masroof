package com.masroof.app.ui

import java.math.BigDecimal
import java.math.RoundingMode

/** The keypad's sum, kept as the text on screen, such as "85×2". Pure Kotlin, so it can be tested on the JVM. */
object Calculator {
    const val OPERATORS = "+−×÷"
    const val BACKSPACE = '⌫'
    private const val MAX_LENGTH = 20
    private const val MAX_DIGITS = 7

    /** The text after pressing [key]. Keys that make no sense there are ignored. */
    fun press(text: String, key: Char): String {
        val number = text.takeLastWhile { it !in OPERATORS }
        return when {
            key == BACKSPACE -> text.dropLast(1)
            text.length >= MAX_LENGTH -> text
            key in OPERATORS -> if (text.isEmpty()) text else text.trimEnd('.', *OPERATORS.toCharArray()) + key
            key == '.' -> if ('.' in number) text else if (number.isEmpty()) "${text}0." else "$text."
            number == "0" -> text.dropLast(1) + key
            '.' in number -> if (number.substringAfter('.').length < 2) text + key else text
            else -> if (number.length < MAX_DIGITS) text + key else text
        }
    }

    /** × and ÷ go first. A trailing operator is ignored. Null when empty or divided by zero. */
    fun result(text: String): Double? {
        val sum = text.trimEnd('.', *OPERATORS.toCharArray())
        if (sum.isEmpty()) return null
        val numbers = sum.split(*OPERATORS.toCharArray()).map { it.toDouble() }
        var total = 0.0
        var term = numbers[0]
        sum.filter { it in OPERATORS }.forEachIndexed { i, op ->
            val n = numbers[i + 1]
            when (op) {
                '×' -> term *= n
                '÷' -> if (n == 0.0) return null else term /= n
                else -> { total += term; term = if (op == '+') n else -n }
            }
        }
        return BigDecimal(total + term).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    /** Without needless decimals: 170, 33.33. */
    fun plain(value: Double): String =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}
