package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Money
import com.lucasrech.thebill.domain.model.ProductUnit
import com.lucasrech.thebill.domain.model.PurchaseItem
import com.lucasrech.thebill.domain.model.Quantity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuantityTest {
    @Test
    fun leQuantidadesEmMilesimos() {
        assertEquals(2000L, Quantity.parse("2", ProductUnit.UN))
        assertEquals(1500L, Quantity.parse("1,5", ProductUnit.KG))
        assertEquals(1500L, Quantity.parse("1.5", ProductUnit.M))
        assertEquals(1_000_000L, Quantity.parse("1.000", ProductUnit.UN))
        assertEquals(125L, Quantity.parse("0.125", ProductUnit.KG))
        assertEquals(0L, Quantity.parse("0", ProductUnit.UN))
    }

    @Test
    fun recusaInvalidoEFracaoDeUnidade() {
        assertNull(Quantity.parse("1,5", ProductUnit.UN))
        assertNull(Quantity.parse("1,2345", ProductUnit.KG))
        assertNull(Quantity.parse("-1", ProductUnit.UN))
        assertNull(Quantity.parse("", ProductUnit.UN))
        assertNull(Quantity.parse("1000001", ProductUnit.UN))
    }

    @Test
    fun formataEVolta() {
        assertEquals("1.000", Quantity.format(1_000_000))
        assertEquals("1,5 kg", Quantity.format(1500, ProductUnit.KG))
        assertEquals("-0,25", Quantity.format(-250))
        listOf(1L, 1500L, 1_000_000L, 1_234_567L).forEach {
            assertEquals(it, Quantity.parse(Quantity.format(it), ProductUnit.KG))
        }
    }

    @Test
    fun totalArredondaMeioCentavoParaCima() {
        assertEquals(2L, Quantity.total(500, 3))
        assertEquals(1L, Quantity.total(499, 3))
        assertEquals(1499L, Quantity.total(1500, 999))
        assertEquals(1_000_000_000_000_000_000L, Quantity.total(Quantity.MAX, 1_000_000_000_000L))
        assertEquals(600L, PurchaseItem("Arroz", 3000, 200).totalCents)
    }

    @Test
    fun valorSemCifraoParaCampos() {
        assertEquals("1.234,56", Money.plain(123456))
        assertEquals("-0,05", Money.plain(-5))
    }
}
