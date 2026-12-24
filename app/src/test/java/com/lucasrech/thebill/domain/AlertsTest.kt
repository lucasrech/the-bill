package com.lucasrech.thebill.domain

import com.lucasrech.thebill.domain.model.Alert
import com.lucasrech.thebill.domain.model.Card
import com.lucasrech.thebill.domain.model.Invoice
import com.lucasrech.thebill.domain.model.MonthForecast
import com.lucasrech.thebill.domain.usecase.Alerts
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertsTest {
    private val today = LocalDate.of(2026, 12, 24)
    private fun invoice(days: Long, total: Long = 100, paid: Long = 0) =
        today.plusDays(days).let { Invoice(1, YearMonth.from(it), it, total, paid) }

    private fun evaluate(vararg invoices: Invoice) =
        Alerts.evaluate(today, 3, listOf(Card(1, "Loja", 10, 17, 0)), invoices.toList(), emptyList())

    @Test
    fun limitesDosDias() {
        assertEquals(1, evaluate(invoice(3)).size)
        assertEquals(0, evaluate(invoice(4)).size)
        assertEquals("due-today:1:2026-12", evaluate(invoice(0)).single().key)
        assertEquals(Alert.Kind.INVOICE_OVERDUE, evaluate(invoice(-1)).single().kind)
        assertEquals(0, evaluate(invoice(-1, paid = 100)).size)
    }

    @Test
    fun mesNegativo() {
        val forecast = listOf(
            MonthForecast(YearMonth.of(2027, 2), 0, emptyMap(), 0, 0),
            MonthForecast(YearMonth.of(2027, 3), 0, emptyMap(), 0, -43_000),
        )
        val alert = Alerts.evaluate(today, 3, emptyList(), emptyList(), forecast).single()
        assertEquals("Março de 2027 fica negativo", alert.title)
        assertEquals("Faltam R$ 430,00", alert.message)
    }
}
