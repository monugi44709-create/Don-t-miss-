package com.example

import com.example.data.model.CurrencyCatalog
import com.example.data.model.NumberFormatStyle
import com.example.domain.CalculatorEngine
import com.example.domain.NumberFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun calculator_evaluatesArithmeticWithPrecedence() {
        assertEquals(14.0, CalculatorEngine.evaluate("2+3×4")!!, 0.0001)
        assertEquals(25.0, CalculatorEngine.evaluate("100÷4")!!, 0.0001)
        assertEquals(0.15, CalculatorEngine.evaluate("15%")!!, 0.0001)
        assertEquals(1150.0, CalculatorEngine.evaluate("1000+150")!!, 0.0001)
        assertNull(CalculatorEngine.evaluate("10/0"))
        assertNull(CalculatorEngine.evaluate(""))
    }

    @Test
    fun calculator_formatsCleanOutput() {
        assertEquals("1250", CalculatorEngine.formatCalculatorResult(1250.0))
        assertEquals("12.5", CalculatorEngine.formatCalculatorResult(12.5000))
    }

    @Test
    fun numberFormatter_supportsAllStyles() {
        assertEquals("1,234,567.89", NumberFormatter.formatAmount(1234567.89, NumberFormatStyle.INTERNATIONAL))
        assertEquals("12,34,567.89", NumberFormatter.formatAmount(1234567.89, NumberFormatStyle.INDIAN))
        assertEquals("1.234.567,89", NumberFormatter.formatAmount(1234567.89, NumberFormatStyle.EUROPEAN))
    }

    @Test
    fun currencyCatalog_containsPopularAnd150PlusCurrencies() {
        assertTrue(CurrencyCatalog.ALL_CURRENCIES.size >= 150)
        val popular = CurrencyCatalog.popularCurrencies.map { it.code }
        assertTrue(popular.containsAll(listOf("INR", "USD", "EUR", "GBP", "AED", "JPY", "CAD", "AUD", "SAR", "CNY")))
        assertNotNull(CurrencyCatalog.get("INR").flag)
        assertNotNull(CurrencyCatalog.get("USD").symbol)
    }
}
