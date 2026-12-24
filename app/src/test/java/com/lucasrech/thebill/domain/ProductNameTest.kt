package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.usecase.ProductBackfill
import com.lucasrech.thebill.domain.usecase.ProductName
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductNameTest {
    @Test
    fun ignoraEspacosMaiusculasEAcentos() {
        assertEquals("acucar uniao 1kg", ProductName.key("  Açúcar   UNIÃO\u00A01kg "))
        assertEquals(ProductName.key("CAFÉ"), ProductName.key("cafe"))
    }

    @Test
    fun agrupaItensAntigosPelaCompraMaisRecente() {
        fun item(id: Long, purchase: Long, date: String, name: String, cost: Long) =
            ProductBackfill.LegacyItem(id, purchase, LocalDate.parse(date), name, cost)

        val groups = ProductBackfill.group(
            listOf(
                item(1, 2, "2026-12-10", "Café  Pilão", 1500),
                item(2, 1, "2026-11-01", "cafe pilao", 1200),
                item(3, 1, "2026-11-01", "Arroz", 2000),
            ),
        )
        assertEquals(2, groups.size)
        val coffee = groups.first { it.key == "cafe pilao" }
        assertEquals("Café Pilão", coffee.name)
        assertEquals(1500L, coffee.costCents)
        assertEquals(listOf(1L, 2L), coffee.itemIds)
    }
}
