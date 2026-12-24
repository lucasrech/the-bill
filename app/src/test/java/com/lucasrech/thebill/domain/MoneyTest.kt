package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {
    @Test
    fun leValoresDigitados() {
        assertEquals(123456L, Money.parse("1.234,56"))
        assertEquals(123400L, Money.parse("1.234"))
        assertEquals(1250L, Money.parse("12,5"))
        assertEquals(1250L, Money.parse("12.50"))
        assertEquals(700L, Money.parse("R$ 7"))
    }

    @Test
    fun recusaTextoInvalido() {
        assertNull(Money.parse(""))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("1,234"))
        assertNull(Money.parse("-5"))
    }

    @Test
    fun formataEmReais() {
        assertEquals("R$ 1.234.567,08", Money.format(123456708))
        assertEquals("R$ 0,05", Money.format(5))
    }
}
