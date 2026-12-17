package ohi.andre.consolelauncher.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CalculatorTest {

    private fun problem(text: String) = assertThrows(IllegalArgumentException::class.java) { Calculator.calculate(text) }.message

    @Test
    fun `the examples in its help are right`() {
        assertEquals("1", Calculator.calculate("4+2-5"))
        assertEquals("16", Calculator.calculate("2 ^ (2*2)"))
        assertEquals("5", Calculator.calculate("sqrt25"))
    }

    @Test
    fun `percent is what is left after dividing`() {
        assertEquals("3", Calculator.calculate("7 % 4"))
        assertEquals("5", Calculator.calculate("2 + 7 % 4"))
    }

    @Test
    fun `decimals come out as people write them`() {
        assertEquals("0.3", Calculator.calculate("0.1+0.2"))
        assertEquals("2.5", Calculator.calculate("5/2"))
        assertEquals("3", Calculator.calculate("1,5*2"))
        assertEquals("100", Calculator.calculate("10*10"))
        assertEquals("0.5", Calculator.calculate("sin 30"))
        assertEquals("-4", Calculator.calculate("-2-2"))
    }

    @Test
    fun `mistakes are explained`() {
        assertEquals("I don't know \"abc\"", problem("abc"))
        assertEquals("Something is missing at the end", problem("4+"))
        assertEquals("I don't understand \"?\"", problem("4?"))
        assertEquals("Can't divide by zero", problem("1/0"))
        assertEquals("Can't divide by zero", problem("1%0"))
        assertEquals("\"1.2.3\" isn't a number", problem("1.2.3"))
        assertEquals("That has no answer", problem("sqrt(0-4)"))
    }
}
