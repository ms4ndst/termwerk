package ohi.andre.consolelauncher.utils

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** `4+2*3`, `2^(1+1)`, `7 % 4`, `sqrt 25`. Angles are in degrees. Mistakes are an [IllegalArgumentException] with a text to show. */
object Calculator {

    @JvmStatic
    fun calculate(text: String): String = plain(Parser(text.replace(',', '.')).whole())

    /** 4 rather than 4.0, and 0.3 rather than 0.30000000000000004. */
    private fun plain(value: Double): String {
        require(!value.isNaN() && !value.isInfinite()) { "That has no answer" }
        if (value == 0.0) return "0"
        if (abs(value) >= 1e15 || abs(value) < 1e-6) return value.toString()
        return value.toBigDecimal().round(java.math.MathContext(15)).stripTrailingZeros().toPlainString()
    }

    private class Parser(private val text: String) {
        private var at = 0

        fun whole(): Double {
            val value = sum()
            if (peek() != null) unexpected()
            return value
        }

        private fun sum(): Double {
            var value = product()
            while (true) value = when {
                eat('+') -> value + product()
                eat('-') -> value - product()
                else -> return value
            }
        }

        private fun product(): Double {
            var value = factor()
            while (true) value = when {
                eat('*') -> value * factor()
                eat('/') -> value / notZero(factor())
                eat('%') -> value % notZero(factor())
                else -> return value
            }
        }

        private fun factor(): Double {
            if (eat('+')) return factor()
            if (eat('-')) return -factor()

            val value = when {
                eat('(') -> sum().also { eat(')') }
                peek()?.let { it in '0'..'9' || it == '.' } == true -> number()
                peek()?.let { it in 'a'..'z' } == true -> function()
                else -> unexpected()
            }
            return if (eat('^')) value.pow(factor()) else value
        }

        private fun number(): Double {
            val digits = text.drop(at).takeWhile { it in '0'..'9' || it == '.' }
            at += digits.length
            return requireNotNull(digits.toDoubleOrNull()) { "\"$digits\" isn't a number" }
        }

        private fun function(): Double {
            val name = text.drop(at).takeWhile { it in 'a'..'z' }
            val start = at
            at += name.length
            return when (name) {
                "sqrt" -> sqrt(factor())
                "sin" -> sin(Math.toRadians(factor()))
                "cos" -> cos(Math.toRadians(factor()))
                "tan" -> tan(Math.toRadians(factor()))
                else -> { at = start; throw IllegalArgumentException("I don't know \"$name\"") }
            }
        }

        private fun notZero(value: Double) = value.also { require(it != 0.0) { "Can't divide by zero" } }

        private fun peek(): Char? {
            while (text.getOrNull(at) == ' ') at++
            return text.getOrNull(at)
        }

        private fun eat(char: Char) = (peek() == char).also { if (it) at++ }

        private fun unexpected(): Nothing =
            throw IllegalArgumentException(peek()?.let { "I don't understand \"$it\"" } ?: "Something is missing at the end")
    }
}
